package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.crypto.ApiUrlValidator
import com.example.data.crypto.LicenseKeyGenerator
import com.example.data.crypto.UrlValidationResult
import com.example.data.model.CreateLicenseRequest
import com.example.data.model.DurationUnit
import com.example.data.model.LicenseRecord
import com.example.data.model.VerifyRequest
import com.example.data.model.VerifyResponse
import com.example.data.model.formatHwidList
import com.example.data.model.parseHwidList
import com.example.data.network.DynamicApiClientProvider
import com.example.data.preferences.ServerConfigStore
import com.example.data.repository.LicenseRepository
import com.example.data.repository.RepoResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ConnectionStatus {
    data object NotConfigured : ConnectionStatus
    data object Checking : ConnectionStatus
    data class Connected(val totalLicenses: Int, val latencyMs: Long) : ConnectionStatus
    data class Error(val message: String) : ConnectionStatus
}

data class LicensesScreenState(
    val generatedKey: String = LicenseKeyGenerator.generate(),
    val clientName: String = "",
    val durationUnit: DurationUnit = DurationUnit.DAYS,
    val durationValueText: String = "30",
    val deviceCount: Int = 1,
    val hwidInputs: List<String> = listOf(""),
    val isCreating: Boolean = false,
    val createError: String? = null,
    val records: List<LicenseRecord> = emptyList(),
    val searchQuery: String = "",
    val isLoadingList: Boolean = false,
    val listError: String? = null,
    val busyKey: String? = null,
)

data class VerifyScreenState(
    val keyInput: String = "",
    val hwidInput: String = "",
    val isVerifying: Boolean = false,
    val verifyError: String? = null,
    val result: VerifyResponse? = null,
    val latencyMs: Long = 0L,
)

data class ServerSheetState(
    val isOpen: Boolean = false,
    val urlInput: String = "",
    val secretInput: String = "",
    val isTesting: Boolean = false,
    val testMessage: String? = null,
    val testOk: Boolean? = null,
)

class LicenseViewModel(
    private val repository: LicenseRepository,
) : ViewModel() {

    private val _connectionStatus = MutableStateFlow<ConnectionStatus>(ConnectionStatus.NotConfigured)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _licensesState = MutableStateFlow(LicensesScreenState())
    val licensesState: StateFlow<LicensesScreenState> = _licensesState.asStateFlow()

    private val _verifyState = MutableStateFlow(VerifyScreenState())
    val verifyState: StateFlow<VerifyScreenState> = _verifyState.asStateFlow()

    private val _serverSheet = MutableStateFlow(ServerSheetState())
    val serverSheet: StateFlow<ServerSheetState> = _serverSheet.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>()
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    private var loadedInitialConfig = false

    init {
        viewModelScope.launch {
            repository.configFlow.collect { cfg ->
                if (!loadedInitialConfig) {
                    loadedInitialConfig = true
                    _serverSheet.update {
                        it.copy(urlInput = cfg.apiBaseUrl, secretInput = cfg.apiKey)
                    }
                    if (cfg.isConfigured) {
                        checkConnectionAndLoad()
                    } else {
                        _connectionStatus.value = ConnectionStatus.NotConfigured
                    }
                }
            }
        }
    }

    fun checkConnectionAndLoad() {
        viewModelScope.launch {
            val cfg = repository.configFlow.first()
            if (!cfg.isConfigured) {
                _connectionStatus.value = ConnectionStatus.NotConfigured
                return@launch
            }
            _connectionStatus.value = ConnectionStatus.Checking
            when (val res = repository.ping()) {
                is RepoResult.Success -> {
                    _connectionStatus.value = ConnectionStatus.Connected(res.data.total, res.latencyMs)
                    loadLicenses()
                }
                is RepoResult.NotConfigured -> _connectionStatus.value = ConnectionStatus.NotConfigured
                is RepoResult.Failure -> _connectionStatus.value = ConnectionStatus.Error(res.message)
            }
        }
    }

    // --- Generator & List ---

    fun regenerateKey() {
        _licensesState.update { it.copy(generatedKey = LicenseKeyGenerator.generate(), createError = null) }
    }

    fun updateClientName(v: String) = _licensesState.update { it.copy(clientName = v, createError = null) }

    fun selectDurationUnit(unit: DurationUnit) = _licensesState.update {
        it.copy(
            durationUnit = unit,
            durationValueText = if (unit == DurationUnit.LIFETIME) "0" else unit.defaultValue.toString(),
            createError = null,
        )
    }

    fun updateDurationValue(v: String) = _licensesState.update {
        it.copy(durationValueText = v.filter(Char::isDigit).take(4), createError = null)
    }

    fun selectDeviceCount(count: Int) {
        val clamped = count.coerceIn(1, 20)
        _licensesState.update { st ->
            val resized = List(clamped) { idx -> st.hwidInputs.getOrNull(idx).orEmpty() }
            st.copy(deviceCount = clamped, hwidInputs = resized, createError = null)
        }
    }

    fun updateHwidAt(index: Int, value: String) {
        _licensesState.update { st ->
            if (index !in st.hwidInputs.indices) return@update st
            val updated = st.hwidInputs.toMutableList().apply { this[index] = value }
            st.copy(hwidInputs = updated, createError = null)
        }
    }

    fun updateSearchQuery(v: String) = _licensesState.update { it.copy(searchQuery = v) }

    fun createLicense() {
        val st = _licensesState.value
        val client = st.clientName.trim()
        if (client.isEmpty()) {
            _licensesState.update { it.copy(createError = "Nama klien wajib diisi.") }
            return
        }

        val cleanedHwids = mutableListOf<String>()
        val seenUpper = HashMap<String, Int>()
        for (i in 0 until st.deviceCount) {
            val raw = st.hwidInputs.getOrNull(i)?.trim().orEmpty()
            if (raw.isEmpty()) {
                _licensesState.update { it.copy(createError = "HWID Perangkat ${i + 1} wajib diisi.") }
                return
            }
            val parsedTokens = parseHwidList(raw)
            if (parsedTokens.isEmpty()) {
                _licensesState.update { it.copy(createError = "HWID Perangkat ${i + 1} wajib diisi.") }
                return
            }
            val single = parsedTokens.first()
            val norm = single.uppercase()
            val dupIndex = seenUpper[norm]
            if (dupIndex != null) {
                _licensesState.update {
                    it.copy(createError = "HWID Perangkat ${i + 1} tidak boleh sama dengan Perangkat ${dupIndex + 1}.")
                }
                return
            }
            seenUpper[norm] = i
            cleanedHwids.add(single)
        }

        val durValue = if (st.durationUnit == DurationUnit.LIFETIME) 0 else {
            st.durationValueText.toIntOrNull()?.takeIf { it > 0 } ?: run {
                _licensesState.update { it.copy(createError = "Masukkan jumlah ${st.durationUnit.label.lowercase()} minimal 1.") }
                return
            }
        }
        viewModelScope.launch {
            _licensesState.update { it.copy(isCreating = true, createError = null) }
            val req = CreateLicenseRequest(
                licenseKey = st.generatedKey,
                clientName = client,
                durationValue = durValue,
                durationUnit = st.durationUnit.apiValue,
                hwid = formatHwidList(cleanedHwids),
            )
            when (val res = repository.createLicense(req)) {
                is RepoResult.Success -> {
                    _licensesState.update {
                        it.copy(
                            isCreating = false,
                            clientName = "",
                            hwidInputs = List(it.deviceCount) { "" },
                            generatedKey = LicenseKeyGenerator.generate(),
                            records = listOf(res.data) + it.records.filterNot { r -> r.licenseKey == res.data.licenseKey },
                        )
                    }
                    _snackbar.emit("Lisensi ${res.data.licenseKey} tersimpan (${cleanedHwids.size} perangkat)")
                }
                is RepoResult.NotConfigured -> {
                    _licensesState.update { it.copy(isCreating = false, createError = res.message) }
                    openServerSheet()
                }
                is RepoResult.Failure -> {
                    _licensesState.update { it.copy(isCreating = false, createError = res.message) }
                }
            }
        }
    }

    fun loadLicenses() {
        viewModelScope.launch {
            _licensesState.update { it.copy(isLoadingList = true, listError = null) }
            when (val res = repository.listLicenses()) {
                is RepoResult.Success -> _licensesState.update {
                    it.copy(isLoadingList = false, records = res.data, listError = null)
                }
                is RepoResult.NotConfigured -> _licensesState.update {
                    it.copy(isLoadingList = false, listError = null)
                }
                is RepoResult.Failure -> _licensesState.update {
                    it.copy(isLoadingList = false, listError = res.message)
                }
            }
        }
    }

    fun toggleLicenseStatus(record: LicenseRecord) {
        val nextStatus = if (record.status == "active") "inactive" else "active"
        viewModelScope.launch {
            _licensesState.update { it.copy(busyKey = record.licenseKey) }
            when (val res = repository.toggleStatus(record.licenseKey, nextStatus)) {
                is RepoResult.Success -> {
                    _licensesState.update { st ->
                        st.copy(
                            busyKey = null,
                            records = st.records.map { if (it.licenseKey == record.licenseKey) res.data else it },
                        )
                    }
                    _snackbar.emit(if (nextStatus == "active") "Lisensi diaktifkan" else "Lisensi dinonaktifkan")
                }
                is RepoResult.Failure -> {
                    _licensesState.update { it.copy(busyKey = null) }
                    _snackbar.emit(res.message)
                }
                is RepoResult.NotConfigured -> {
                    _licensesState.update { it.copy(busyKey = null) }
                }
            }
        }
    }

    fun extendLicense(licenseKey: String, extraValue: Int, extraUnit: DurationUnit) {
        val makeLifetime = extraUnit == DurationUnit.LIFETIME
        viewModelScope.launch {
            _licensesState.update { it.copy(busyKey = licenseKey) }
            when (val res = repository.extendLicense(licenseKey, extraValue, extraUnit.apiValue, makeLifetime)) {
                is RepoResult.Success -> {
                    _licensesState.update { st ->
                        st.copy(
                            busyKey = null,
                            records = st.records.map { if (it.licenseKey == licenseKey) res.data else it },
                        )
                    }
                    val msg = if (makeLifetime) {
                        "Lisensi diperpanjang menjadi Lifetime"
                    } else {
                        "Lisensi diperpanjang +$extraValue ${extraUnit.label.lowercase()}"
                    }
                    _snackbar.emit(msg)
                }
                is RepoResult.Failure -> {
                    _licensesState.update { it.copy(busyKey = null) }
                    _snackbar.emit(res.message)
                }
                is RepoResult.NotConfigured -> {
                    _licensesState.update { it.copy(busyKey = null) }
                }
            }
        }
    }

    fun deleteLicense(licenseKey: String) {
        viewModelScope.launch {
            _licensesState.update { it.copy(busyKey = licenseKey) }
            when (val res = repository.deleteLicense(licenseKey)) {
                is RepoResult.Success -> {
                    _licensesState.update { st ->
                        st.copy(
                            busyKey = null,
                            records = st.records.filterNot { it.licenseKey == licenseKey },
                        )
                    }
                    _snackbar.emit("Lisensi dihapus dari MySQL")
                }
                is RepoResult.Failure -> {
                    _licensesState.update { it.copy(busyKey = null) }
                    _snackbar.emit(res.message)
                }
                is RepoResult.NotConfigured -> {
                    _licensesState.update { it.copy(busyKey = null) }
                }
            }
        }
    }

    fun updateLicenseHwids(licenseKey: String, rawHwids: String) {
        val hwids = parseHwidList(rawHwids)
        if (hwids.isEmpty()) {
            viewModelScope.launch { _snackbar.emit("Minimal 1 HWID wajib diisi.") }
            return
        }
        viewModelScope.launch {
            _licensesState.update { it.copy(busyKey = licenseKey) }
            when (val res = repository.updateHwid(licenseKey, formatHwidList(hwids))) {
                is RepoResult.Success -> {
                    _licensesState.update { st ->
                        st.copy(
                            busyKey = null,
                            records = st.records.map { if (it.licenseKey == licenseKey) res.data else it },
                        )
                    }
                    _snackbar.emit("Daftar HWID diperbarui (${hwids.size} perangkat)")
                }
                is RepoResult.Failure -> {
                    _licensesState.update { it.copy(busyKey = null) }
                    _snackbar.emit(res.message)
                }
                is RepoResult.NotConfigured -> {
                    _licensesState.update { it.copy(busyKey = null) }
                }
            }
        }
    }

    // --- Verify ---

    fun updateVerifyKey(v: String) = _verifyState.update { it.copy(keyInput = v.uppercase(), verifyError = null) }
    fun updateVerifyHwid(v: String) = _verifyState.update { it.copy(hwidInput = v, verifyError = null) }

    fun prefillVerify(licenseKey: String, hwid: String?) {
        val firstHwid = parseHwidList(hwid).firstOrNull().orEmpty()
        _verifyState.update {
            it.copy(
                keyInput = LicenseKeyGenerator.normalizeKey(licenseKey),
                hwidInput = firstHwid,
                verifyError = null,
                result = null,
            )
        }
    }

    fun verifyNow() {
        val key = LicenseKeyGenerator.normalizeKey(_verifyState.value.keyInput)
        val hwid = _verifyState.value.hwidInput.trim()
        if (key.isBlank()) {
            _verifyState.update { it.copy(verifyError = "Masukkan kode lisensi.") }
            return
        }
        if (hwid.isBlank()) {
            _verifyState.update { it.copy(verifyError = "HWID perangkat wajib diisi.") }
            return
        }
        viewModelScope.launch {
            _verifyState.update { it.copy(isVerifying = true, verifyError = null, result = null) }
            when (val res = repository.verifyLicense(VerifyRequest(key, hwid))) {
                is RepoResult.Success -> _verifyState.update {
                    it.copy(isVerifying = false, result = res.data, latencyMs = res.latencyMs)
                }
                is RepoResult.NotConfigured -> {
                    _verifyState.update { it.copy(isVerifying = false, verifyError = res.message) }
                    openServerSheet()
                }
                is RepoResult.Failure -> _verifyState.update {
                    it.copy(isVerifying = false, verifyError = res.message)
                }
            }
        }
    }

    // --- Server Sheet ---

    fun openServerSheet() = _serverSheet.update { it.copy(isOpen = true, testMessage = null, testOk = null) }
    fun closeServerSheet() = _serverSheet.update { it.copy(isOpen = false) }
    fun updateServerUrl(v: String) = _serverSheet.update { it.copy(urlInput = v, testMessage = null, testOk = null) }
    fun updateServerSecret(v: String) = _serverSheet.update { it.copy(secretInput = v, testMessage = null, testOk = null) }

    fun saveAndTestServer() {
        val url = _serverSheet.value.urlInput.trim()
        val secret = _serverSheet.value.secretInput.trim()
        val validation = ApiUrlValidator.validate(url)
        if (validation is UrlValidationResult.Invalid) {
            _serverSheet.update { it.copy(testOk = false, testMessage = validation.reason) }
            return
        }
        viewModelScope.launch {
            _serverSheet.update { it.copy(isTesting = true, testMessage = null, testOk = null) }
            repository.saveConfig(url, secret)
            when (val res = repository.ping(url, secret)) {
                is RepoResult.Success -> {
                    _connectionStatus.value = ConnectionStatus.Connected(res.data.total, res.latencyMs)
                    _serverSheet.update {
                        it.copy(
                            isTesting = false,
                            testOk = true,
                            testMessage = "Terhubung ke MySQL! (${res.data.total} lisensi • ${res.latencyMs} ms)",
                        )
                    }
                    loadLicenses()
                }
                is RepoResult.Failure -> {
                    _connectionStatus.value = ConnectionStatus.Error(res.message)
                    _serverSheet.update {
                        it.copy(
                            isTesting = false,
                            testOk = false,
                            testMessage = "Tersimpan, tapi gagal konek: ${res.message}",
                        )
                    }
                }
                is RepoResult.NotConfigured -> {
                    _serverSheet.update { it.copy(isTesting = false, testOk = false, testMessage = res.message) }
                }
            }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val store = ServerConfigStore(context.applicationContext)
            val provider = DynamicApiClientProvider()
            return LicenseViewModel(LicenseRepository(store, provider)) as T
        }
    }
}
