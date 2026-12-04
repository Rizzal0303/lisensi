package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class DurationUnit(
    val apiValue: String,
    val label: String,
    val quickValues: List<Int>,
    val defaultValue: Int,
) {
    MINUTES("minutes", "Menit", listOf(15, 30, 60), 30),
    HOURS("hours", "Jam", listOf(1, 6, 12, 24), 6),
    DAYS("days", "Hari", listOf(7, 30, 365), 30),
    LIFETIME("lifetime", "Lifetime", emptyList(), 0),
}

fun parseHwidList(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    val seen = HashSet<String>()
    val out = mutableListOf<String>()
    raw.split(',', ';', '\n', '\r').forEach { part ->
        part.trim().split(Regex("\\s+")).forEach { token ->
            val cleaned = token.trim().take(128)
            if (cleaned.isNotEmpty() && seen.add(cleaned.uppercase())) {
                out.add(cleaned)
            }
        }
    }
    return out
}

fun formatHwidList(hwids: List<String>): String = hwids.joinToString(", ")

@JsonClass(generateAdapter = true)
data class LicenseRecord(
    @Json(name = "id") val id: Long = 0L,
    @Json(name = "license_key") val licenseKey: String = "",
    @Json(name = "client_name") val clientName: String = "",
    @Json(name = "hwid") val hwid: String? = null,
    @Json(name = "status") val status: String = "active",
    @Json(name = "expires_at") val expiresAt: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class CreateLicenseRequest(
    @Json(name = "license_key") val licenseKey: String,
    @Json(name = "client_name") val clientName: String,
    @Json(name = "duration_value") val durationValue: Int,
    @Json(name = "duration_unit") val durationUnit: String,
    @Json(name = "hwid") val hwid: String? = null,
)

@JsonClass(generateAdapter = true)
data class VerifyRequest(
    @Json(name = "license_key") val licenseKey: String,
    @Json(name = "hwid") val hwid: String = "",
)

@JsonClass(generateAdapter = true)
data class ToggleStatusRequest(
    @Json(name = "license_key") val licenseKey: String,
    @Json(name = "status") val status: String,
)

@JsonClass(generateAdapter = true)
data class ExtendLicenseRequest(
    @Json(name = "license_key") val licenseKey: String,
    @Json(name = "extra_value") val extraValue: Int,
    @Json(name = "extra_unit") val extraUnit: String,
    @Json(name = "make_lifetime") val makeLifetime: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class UpdateHwidRequest(
    @Json(name = "license_key") val licenseKey: String,
    @Json(name = "hwid") val hwid: String,
)

@JsonClass(generateAdapter = true)
data class DeleteLicenseRequest(
    @Json(name = "license_key") val licenseKey: String,
)

@JsonClass(generateAdapter = true)
data class PingResponse(
    @Json(name = "ok") val ok: Boolean = false,
    @Json(name = "message") val message: String? = null,
    @Json(name = "total") val total: Int = 0,
)

@JsonClass(generateAdapter = true)
data class CreateLicenseResponse(
    @Json(name = "ok") val ok: Boolean = false,
    @Json(name = "message") val message: String? = null,
    @Json(name = "data") val data: LicenseRecord? = null,
)

@JsonClass(generateAdapter = true)
data class VerifyResponse(
    @Json(name = "valid") val valid: Boolean = false,
    @Json(name = "status") val status: String = "invalid",
    @Json(name = "message") val message: String = "",
    @Json(name = "client_name") val clientName: String? = null,
    @Json(name = "hwid") val hwid: String? = null,
    @Json(name = "allowed_hwids") val allowedHwids: List<String> = emptyList(),
    @Json(name = "expires_at") val expiresAt: String? = null,
    @Json(name = "remaining_days") val remainingDays: Int? = null,
    @Json(name = "remaining_seconds") val remainingSeconds: Long? = null,
    @Json(name = "remaining_text") val remainingText: String? = null,
)

@JsonClass(generateAdapter = true)
data class ListLicensesResponse(
    @Json(name = "ok") val ok: Boolean = false,
    @Json(name = "data") val data: List<LicenseRecord> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class SimpleMutationResponse(
    @Json(name = "ok") val ok: Boolean = false,
    @Json(name = "message") val message: String? = null,
    @Json(name = "data") val data: LicenseRecord? = null,
)

@JsonClass(generateAdapter = true)
data class ApiErrorResponse(
    @Json(name = "ok") val ok: Boolean? = null,
    @Json(name = "message") val message: String? = null,
)

data class ServerConfig(
    val apiBaseUrl: String = "",
    val apiKey: String = "",
) {
    val isConfigured: Boolean
        get() = apiBaseUrl.isNotBlank()
}
