package com.example

import com.example.data.crypto.ApiUrlValidator
import com.example.data.crypto.LicenseKeyGenerator
import com.example.data.crypto.UrlValidationResult
import com.example.data.model.DurationUnit
import com.example.data.model.formatHwidList
import com.example.data.model.parseHwidList
import com.example.ui.components.RemainingSeverity
import com.example.ui.components.computeLicenseRemaining
import com.example.ui.components.formatUtcToLocal
import com.example.ui.components.previewExpiryLocal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class LicenseKeyGeneratorTest {

    @Test
    fun `generated key matches compact format and passes checksum`() {
        val key = LicenseKeyGenerator.generate("GOBIL")
        assertTrue(LicenseKeyGenerator.isStandardFormat(key))
        assertTrue(LicenseKeyGenerator.verifyChecksum(key))
        assertTrue(key.startsWith("GOBIL-"))
    }

    @Test
    fun `tampered key fails checksum`() {
        val key = LicenseKeyGenerator.generate("GOBIL")
        val lastChar = key.last()
        val replacement = if (lastChar == '2') '3' else '2'
        val tampered = key.dropLast(1) + replacement
        assertFalse(LicenseKeyGenerator.verifyChecksum(tampered))
    }

    @Test
    fun `url validator preserves php endpoint and rejects invalid schemes`() {
        val valid = ApiUrlValidator.validate("https://license.gobilling.id/api.php")
        assertTrue(valid is UrlValidationResult.Valid)
        assertEquals("https://license.gobilling.id/api.php", (valid as UrlValidationResult.Valid).endpointUrl)
        assertTrue(valid.isHttps)

        val invalid = ApiUrlValidator.validate("javascript:alert(1)")
        assertTrue(invalid is UrlValidationResult.Invalid)
    }

    @Test
    fun `remaining helper classifies lifetime, warning, expired, and inactive states`() {
        val lifetime = computeLicenseRemaining(null, "active")
        assertEquals("Lifetime", lifetime.badgeText)
        assertEquals(RemainingSeverity.ACTIVE, lifetime.severity)

        val inactive = computeLicenseRemaining(null, "inactive")
        assertEquals(RemainingSeverity.INACTIVE, inactive.severity)

        val past = computeLicenseRemaining("2020-01-01 00:00:00", "active")
        assertEquals("Kadaluarsa", past.badgeText)
        assertEquals(RemainingSeverity.EXPIRED, past.severity)

        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val inTwoHours = fmt.format(Date(System.currentTimeMillis() + 2 * 3_600_000L + 120_000L))
        val soon = computeLicenseRemaining(inTwoHours, "active")
        assertEquals(RemainingSeverity.WARNING, soon.severity)
        assertTrue(soon.badgeText.startsWith("Sisa "))
    }

    @Test
    fun `expiry preview and utc formatter return expected Indonesian labels`() {
        assertEquals("Lifetime", formatUtcToLocal(null))
        assertEquals("Tidak pernah kadaluarsa (Lifetime)", previewExpiryLocal(0, DurationUnit.LIFETIME))
        assertTrue(previewExpiryLocal(30, DurationUnit.MINUTES).startsWith("Berlaku s/d "))
    }

    @Test
    fun `parseHwidList splits commas and newlines and deduplicates`() {
        val parsed = parseHwidList("HW-AAA111, HW-BBB222\nhw-aaa111 ; HW-CCC333 ")
        assertEquals(listOf("HW-AAA111", "HW-BBB222", "HW-CCC333"), parsed)
        assertEquals("HW-AAA111, HW-BBB222, HW-CCC333", formatHwidList(parsed))
    }
}
