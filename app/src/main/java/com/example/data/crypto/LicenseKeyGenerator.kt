package com.example.data.crypto

import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

object LicenseKeyGenerator {
    private const val ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"
    private val secureRandom = SecureRandom()

    /**
     * Format ringkas: GOBIL-XXXX-XXXX-CCCC (segmen terakhir checksum SHA-256).
     */
    fun generate(prefix: String = "GOBIL"): String {
        val cleanPrefix = prefix.uppercase(Locale.US).filter { it in 'A'..'Z' || it in '0'..'9' }
            .ifBlank { "GOBIL" }
        val payload = "$cleanPrefix-${randomSegment(4)}-${randomSegment(4)}"
        return "$payload-${checksum(payload)}"
    }

    fun normalizeKey(raw: String): String = raw.trim().uppercase(Locale.US).replace(" ", "")

    fun verifyChecksum(rawKey: String): Boolean {
        val parts = normalizeKey(rawKey).split("-")
        if (parts.size != 4) return false
        val payload = parts.take(3).joinToString("-")
        return parts[3] == checksum(payload)
    }

    fun isStandardFormat(rawKey: String): Boolean {
        return Regex("^[A-Z0-9]{2,8}-[A-Z0-9]{4}-[A-Z0-9]{4}-[A-Z0-9]{4}$")
            .matches(normalizeKey(rawKey))
    }

    private fun randomSegment(length: Int): String = buildString(length) {
        repeat(length) { append(ALPHABET[secureRandom.nextInt(ALPHABET.length)]) }
    }

    private fun checksum(payload: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("GoBilling::$payload".toByteArray(Charsets.UTF_8))
        return buildString(4) {
            for (i in 0 until 4) {
                append(ALPHABET[(digest[i].toInt() and 0xFF) % ALPHABET.length])
            }
        }
    }
}

sealed interface UrlValidationResult {
    data class Valid(val endpointUrl: String, val isHttps: Boolean, val isLocalHost: Boolean) : UrlValidationResult
    data class Invalid(val reason: String) : UrlValidationResult
}

object ApiUrlValidator {
    fun validate(rawUrl: String): UrlValidationResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return UrlValidationResult.Invalid("URL API tidak boleh kosong.")
        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return UrlValidationResult.Invalid("Format URL tidak valid.")
        }
        val scheme = uri.scheme?.lowercase(Locale.US)
        if (scheme != "http" && scheme != "https") {
            return UrlValidationResult.Invalid("Gunakan URL dengan awalan https:// atau http://.")
        }
        val host = uri.host?.lowercase(Locale.US)
        if (host.isNullOrBlank()) {
            return UrlValidationResult.Invalid("Nama domain atau IP server tidak ditemukan.")
        }
        val isLocal = host == "localhost" ||
            host == "127.0.0.1" ||
            host == "10.0.2.2" ||
            host.startsWith("192.168.") ||
            host.startsWith("10.")

        return UrlValidationResult.Valid(
            endpointUrl = trimmed,
            isHttps = scheme == "https",
            isLocalHost = isLocal,
        )
    }
}
