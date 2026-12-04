package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DurationUnit
import com.example.data.model.LicenseRecord
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassSkeletonCard
import com.example.ui.components.RemainingSeverity
import com.example.ui.components.computeLicenseRemaining
import com.example.ui.components.liquidGlassTextFieldColors
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.LocalLiquidGlass
import com.example.viewmodel.ConnectionStatus
import com.example.viewmodel.LicensesScreenState

private enum class LicenseStatusFilter(val label: String) {
    ALL("Semua"),
    ACTIVE("Aktif"),
    EXPIRED("Expired"),
    INACTIVE("Nonaktif"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesScreen(
    state: LicensesScreenState,
    connectionStatus: ConnectionStatus,
    onRegenerateKey: () -> Unit,
    onClientNameChange: (String) -> Unit,
    onSelectDurationUnit: (DurationUnit) -> Unit,
    onDurationValueChange: (String) -> Unit,
    onSelectDeviceCount: (Int) -> Unit,
    onHwidAtChange: (Int, String) -> Unit,
    onCreateLicense: () -> Unit,
    onSearchChange: (String) -> Unit,
    onRefreshList: () -> Unit,
    onToggleStatus: (LicenseRecord) -> Unit,
    onUpdateHwids: (String, String) -> Unit,
    onExtendLicense: (String, Int, DurationUnit) -> Unit,
    onDeleteLicense: (String) -> Unit,
    onCheckInValidator: (LicenseRecord) -> Unit,
    onOpenServerSettings: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalLiquidGlass.current
    val haptics = LocalHapticFeedback.current

    var isGeneratorExpanded by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<LicenseRecord?>(null) }
    var pendingDeactivate by remember { mutableStateOf<LicenseRecord?>(null) }
    var pendingExtend by remember { mutableStateOf<LicenseRecord?>(null) }
    var pendingEditHwid by remember { mutableStateOf<LicenseRecord?>(null) }
    var statusFilter by remember { mutableStateOf(LicenseStatusFilter.ALL) }

    LaunchedEffect(state.createError) {
        if (state.createError != null) {
            isGeneratorExpanded = true
        }
    }

    val stats = remember(state.records) {
        var active = 0
        var attention = 0
        state.records.forEach { rec ->
            when (computeLicenseRemaining(rec.expiresAt, rec.status).severity) {
                RemainingSeverity.ACTIVE -> active++
                RemainingSeverity.WARNING -> {
                    active++
                    attention++
                }
                RemainingSeverity.EXPIRED, RemainingSeverity.INACTIVE -> attention++
            }
        }
        Triple(state.records.size, active, attention)
    }

    val filteredRecords = remember(state.records, state.searchQuery, statusFilter) {
        val q = state.searchQuery.trim()
        state.records.filter { rec ->
            val rem = computeLicenseRemaining(rec.expiresAt, rec.status)
            val matchesFilter = when (statusFilter) {
                LicenseStatusFilter.ALL -> true
                LicenseStatusFilter.ACTIVE -> rem.severity == RemainingSeverity.ACTIVE || rem.severity == RemainingSeverity.WARNING
                LicenseStatusFilter.EXPIRED -> rem.severity == RemainingSeverity.EXPIRED
                LicenseStatusFilter.INACTIVE -> rem.severity == RemainingSeverity.INACTIVE
            }
            val matchesQuery = q.isEmpty() ||
                rec.clientName.contains(q, ignoreCase = true) ||
                rec.licenseKey.contains(q, ignoreCase = true) ||
                (rec.hwid?.contains(q, ignoreCase = true) == true)
            matchesFilter && matchesQuery
        }
    }

    PullToRefreshBox(
        isRefreshing = state.isLoadingList,
        onRefresh = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onRefreshList()
        },
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (connectionStatus is ConnectionStatus.NotConfigured) {
                item {
                    LiquidGlassCard(
                        accentTint = AmberWarning,
                        shape = RoundedCornerShape(24.dp),
                        cornerRadiusDp = 24.dp,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Server API belum diatur", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "Hubungkan ke api.php & MySQL untuk menyimpan lisensi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = onOpenServerSettings,
                                shape = CircleShape,
                                modifier = Modifier.testTag("setup_api_cta"),
                            ) {
                                Text("Atur URL")
                            }
                        }
                    }
                }
            }

            if (state.records.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassStatCapsule(
                            label = "Total Key",
                            value = stats.first.toString(),
                            accent = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f),
                        )
                        GlassStatCapsule(
                            label = "Aktif",
                            value = stats.second.toString(),
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        GlassStatCapsule(
                            label = "Perlu Cek",
                            value = stats.third.toString(),
                            accent = if (stats.third > 0) AmberWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Collapsible Generator Glass Card
            item {
                GeneratorGlassCard(
                    state = state,
                    expanded = isGeneratorExpanded,
                    onToggleExpanded = { isGeneratorExpanded = !isGeneratorExpanded },
                    onRegenerateKey = onRegenerateKey,
                    onClientNameChange = onClientNameChange,
                    onSelectDurationUnit = onSelectDurationUnit,
                    onDurationValueChange = onDurationValueChange,
                    onSelectDeviceCount = onSelectDeviceCount,
                    onHwidAtChange = onHwidAtChange,
                    onCreateLicense = onCreateLicense,
                    onShowMessage = onShowMessage,
                )
            }

            // List Header + Status Filter Pills + Search
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Daftar Lisensi (${filteredRecords.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Surface(
                        shape = CircleShape,
                        color = glass.glassSubtleFill,
                        border = BorderStroke(1.dp, glass.rimMid),
                    ) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRefreshList()
                            },
                            enabled = !state.isLoadingList,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("refresh_registry_button"),
                        ) {
                            if (state.isLoadingList) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.Refresh, contentDescription = "Muat ulang daftar")
                            }
                        }
                    }
                }
            }

            if (state.records.isNotEmpty() || state.searchQuery.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LicenseStatusFilter.entries.forEach { filter ->
                                GlassPresetChip(
                                    label = filter.label,
                                    selected = statusFilter == filter,
                                    onClick = { statusFilter = filter },
                                )
                            }
                        }

                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("Cari nama klien, kode, atau HWID...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            colors = liquidGlassTextFieldColors(),
                            shape = RoundedCornerShape(18.dp),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("registry_search_input"),
                        )
                    }
                }
            }

            if (state.listError != null) {
                item {
                    LiquidGlassCard(
                        accentTint = MaterialTheme.colorScheme.error,
                        shape = RoundedCornerShape(18.dp),
                        cornerRadiusDp = 18.dp,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text(
                            text = state.listError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            if (state.isLoadingList && state.records.isEmpty()) {
                items(3) {
                    LiquidGlassSkeletonCard()
                }
            } else if (filteredRecords.isEmpty()) {
                item {
                    LiquidGlassCard(
                        shape = RoundedCornerShape(24.dp),
                        cornerRadiusDp = 24.dp,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_license_hero),
                            contentDescription = "Ilustrasi lisensi GoBilling",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .clip(RoundedCornerShape(16.dp)),
                        )
                        Text(
                            text = when {
                                state.records.isNotEmpty() -> "Tidak ada lisensi yang cocok dengan filter atau pencarian."
                                connectionStatus is ConnectionStatus.Connected -> "Belum ada lisensi di MySQL. Ketuk 'Buat Lisensi Baru' di atas untuk membuat lisensi pertama."
                                else -> "Hubungkan server PHP & MySQL Anda lewat tombol 'Atur API' di pojok kanan atas."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(filteredRecords, key = { it.licenseKey }) { item ->
                    LiquidLicenseCard(
                        item = item,
                        isBusy = state.busyKey == item.licenseKey,
                        onCheckInValidator = { onCheckInValidator(item) },
                        onRequestEditHwids = { pendingEditHwid = item },
                        onRequestExtend = { pendingExtend = item },
                        onRequestToggle = {
                            if (item.status == "active") {
                                pendingDeactivate = item
                            } else {
                                onToggleStatus(item)
                            }
                        },
                        onRequestDelete = { pendingDelete = item },
                        onShowMessage = onShowMessage,
                    )
                }
            }
        }
    }

    pendingEditHwid?.let { target ->
        EditHwidGlassDialog(
            target = target,
            onDismiss = { pendingEditHwid = null },
            onSave = { updatedHwids ->
                onUpdateHwids(target.licenseKey, updatedHwids)
                pendingEditHwid = null
            },
        )
    }

    pendingExtend?.let { target ->
        ExtendLicenseGlassDialog(
            target = target,
            onDismiss = { pendingExtend = null },
            onConfirm = { extraVal, unit ->
                onExtendLicense(target.licenseKey, extraVal, unit)
                pendingExtend = null
            },
        )
    }

    pendingDeactivate?.let { target ->
        ConfirmLicenseActionDialog(
            title = "Nonaktifkan Lisensi?",
            body = "Server GoBilling milik ${target.clientName} (${target.licenseKey}) akan langsung terblokir pada pengecekan berikutnya.",
            confirmLabel = "Nonaktifkan",
            isDestructive = false,
            onDismiss = { pendingDeactivate = null },
            onConfirm = {
                onToggleStatus(target)
                pendingDeactivate = null
            },
        )
    }

    pendingDelete?.let { target ->
        ConfirmLicenseActionDialog(
            title = "Hapus Lisensi?",
            body = "Lisensi ${target.licenseKey} milik ${target.clientName} akan dihapus permanen dari MySQL.",
            confirmLabel = "Hapus",
            isDestructive = true,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                onDeleteLicense(target.licenseKey)
                pendingDelete = null
            },
        )
    }
}
