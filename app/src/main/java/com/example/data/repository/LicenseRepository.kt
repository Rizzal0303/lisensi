package com.example.data.repository

import com.example.data.model.CreateLicenseRequest
import com.example.data.model.DeleteLicenseRequest
import com.example.data.model.ExtendLicenseRequest
import com.example.data.model.LicenseRecord
import com.example.data.model.PingResponse
import com.example.data.model.ServerConfig
import com.example.data.model.ToggleStatusRequest
import com.example.data.model.UpdateHwidRequest
import com.example.data.model.VerifyRequest
import com.example.data.model.VerifyResponse
import com.example.data.network.DynamicApiClientProvider
import com.example.data.preferences.ServerConfigStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed interface RepoResult<out T> {
    data class Success<T>(val data: T, val latencyMs: Long = 0L) : RepoResult<T>
    data class NotConfigured(val message: String = "URL API PHP belum diatur.") : RepoResult<Nothing>
    data class Failure(val message: String) : RepoResult<Nothing>
}

class LicenseRepository(
    private val configStore: ServerConfigStore,
    private val clientProvider: DynamicApiClientProvider,
) {
    val configFlow: Flow<ServerConfig> = configStore.configFlow

    suspend fun saveConfig(url: String, secret: String) {
        configStore.saveConfig(url.trim(), secret.trim())
    }

    suspend fun ping(overrideUrl: String? = null, overrideSecret: String? = null): RepoResult<PingResponse> {
        val cfg = configFlow.first()
        val url = overrideUrl?.trim() ?: cfg.apiBaseUrl
        val key = overrideSecret?.trim() ?: cfg.apiKey
        if (url.isBlank()) return RepoResult.NotConfigured()

        val fullUrl = clientProvider.buildActionUrl(url, "ping")
            .getOrElse { return RepoResult.Failure(it.message ?: "URL tidak valid.") }

        val start = System.currentTimeMillis()
        return try {
            val res = clientProvider.getApi(key).ping(fullUrl)
            val latency = System.currentTimeMillis() - start
            val body = res.body()
            if (res.isSuccessful && body != null && body.ok) {
                RepoResult.Success(body, latency)
            } else {
                RepoResult.Failure(clientProvider.extractErrorMessage(res))
            }
        } catch (e: Exception) {
            RepoResult.Failure(mapError(e))
        }
    }

    suspend fun createLicense(request: CreateLicenseRequest): RepoResult<LicenseRecord> {
        val cfg = configFlow.first()
        if (!cfg.isConfigured) return RepoResult.NotConfigured()
        val fullUrl = clientProvider.buildActionUrl(cfg.apiBaseUrl, "create")
            .getOrElse { return RepoResult.Failure(it.message ?: "URL tidak valid.") }

        val start = System.currentTimeMillis()
        return try {
            val res = clientProvider.getApi(cfg.apiKey).create(fullUrl, request)
            val latency = System.currentTimeMillis() - start
            val body = res.body()
            if (res.isSuccessful && body?.data != null) {
                RepoResult.Success(body.data, latency)
            } else {
                RepoResult.Failure(body?.message ?: clientProvider.extractErrorMessage(res))
            }
        } catch (e: Exception) {
            RepoResult.Failure(mapError(e))
        }
    }

    suspend fun verifyLicense(request: VerifyRequest): RepoResult<VerifyResponse> {
        val cfg = configFlow.first()
        if (!cfg.isConfigured) return RepoResult.NotConfigured()
        val fullUrl = clientProvider.buildActionUrl(cfg.apiBaseUrl, "verify")
            .getOrElse { return RepoResult.Failure(it.message ?: "URL tidak valid.") }

        val start = System.currentTimeMillis()
        return try {
            val res = clientProvider.getApi(cfg.apiKey).verify(fullUrl, request)
            val latency = System.currentTimeMillis() - start
            val body = res.body()
            if (body != null) {
                RepoResult.Success(body, latency)
            } else {
                RepoResult.Failure(clientProvider.extractErrorMessage(res))
            }
        } catch (e: Exception) {
            RepoResult.Failure(mapError(e))
        }
    }

    suspend fun listLicenses(): RepoResult<List<LicenseRecord>> {
        val cfg = configFlow.first()
        if (!cfg.isConfigured) return RepoResult.NotConfigured()
        val fullUrl = clientProvider.buildActionUrl(cfg.apiBaseUrl, "list")
            .getOrElse { return RepoResult.Failure(it.message ?: "URL tidak valid.") }

        return try {
            val res = clientProvider.getApi(cfg.apiKey).list(fullUrl)
            val body = res.body()
            if (res.isSuccessful && body != null) {
                RepoResult.Success(body.data)
            } else {
                RepoResult.Failure(clientProvider.extractErrorMessage(res))
            }
        } catch (e: Exception) {
            RepoResult.Failure(mapError(e))
        }
    }

    suspend fun toggleStatus(licenseKey: String, newStatus: String): RepoResult<LicenseRecord> {
        val cfg = configFlow.first()
        if (!cfg.isConfigured) return RepoResult.NotConfigured()
        val fullUrl = clientProvider.buildActionUrl(cfg.apiBaseUrl, "toggle")
            .getOrElse { return RepoResult.Failure(it.message ?: "URL tidak valid.") }

        return try {
            val res = clientProvider.getApi(cfg.apiKey).toggle(fullUrl, ToggleStatusRequest(licenseKey, newStatus))
            val body = res.body()
            if (res.isSuccessful && body?.data != null) {
                RepoResult.Success(body.data)
            } else {
                RepoResult.Failure(clientProvider.extractErrorMessage(res))
            }
        } catch (e: Exception) {
            RepoResult.Failure(mapError(e))
        }
    }

    suspend fun extendLicense(
        licenseKey: String,
        extraValue: Int,
        extraUnit: String,
        makeLifetime: Boolean,
    ): RepoResult<LicenseRecord> {
        val cfg = configFlow.first()
        if (!cfg.isConfigured) return RepoResult.NotConfigured()
        val fullUrl = clientProvider.buildActionUrl(cfg.apiBaseUrl, "extend")
            .getOrElse { return RepoResult.Failure(it.message ?: "URL tidak valid.") }

        return try {
            val res = clientProvider.getApi(cfg.apiKey)
                .extend(fullUrl, ExtendLicenseRequest(licenseKey, extraValue, extraUnit, makeLifetime))
            val body = res.body()
            if (res.isSuccessful && body?.data != null) {
                RepoResult.Success(body.data)
            } else {
                RepoResult.Failure(body?.message ?: clientProvider.extractErrorMessage(res))
            }
        } catch (e: Exception) {
            RepoResult.Failure(mapError(e))
        }
    }

    suspend fun updateHwid(licenseKey: String, hwidListRaw: String): RepoResult<LicenseRecord> {
        val cfg = configFlow.first()
        if (!cfg.isConfigured) return RepoResult.NotConfigured()
        val fullUrl = clientProvider.buildActionUrl(cfg.apiBaseUrl, "update_hwid")
            .getOrElse { return RepoResult.Failure(it.message ?: "URL tidak valid.") }

        return try {
            val res = clientProvider.getApi(cfg.apiKey)
                .updateHwid(fullUrl, UpdateHwidRequest(licenseKey, hwidListRaw))
            val body = res.body()
            if (res.isSuccessful && body?.data != null) {
                RepoResult.Success(body.data)
            } else {
                RepoResult.Failure(body?.message ?: clientProvider.extractErrorMessage(res))
            }
        } catch (e: Exception) {
            RepoResult.Failure(mapError(e))
        }
    }

    suspend fun deleteLicense(licenseKey: String): RepoResult<Unit> {
        val cfg = configFlow.first()
        if (!cfg.isConfigured) return RepoResult.NotConfigured()
        val fullUrl = clientProvider.buildActionUrl(cfg.apiBaseUrl, "delete")
            .getOrElse { return RepoResult.Failure(it.message ?: "URL tidak valid.") }

        return try {
            val res = clientProvider.getApi(cfg.apiKey).delete(fullUrl, DeleteLicenseRequest(licenseKey))
            if (res.isSuccessful) {
                RepoResult.Success(Unit)
            } else {
                RepoResult.Failure(clientProvider.extractErrorMessage(res))
            }
        } catch (e: Exception) {
            RepoResult.Failure(mapError(e))
        }
    }

    private fun mapError(e: Exception): String = when (e) {
        is UnknownHostException -> "Domain server tidak ditemukan."
        is ConnectException -> "Gagal terhubung ke server PHP."
        is SocketTimeoutException -> "Koneksi timeout ke server."
        is IOException -> "Gagal jaringan: ${e.localizedMessage ?: "IO Error"}"
        else -> e.localizedMessage ?: "Kesalahan tidak diketahui."
    }
}
