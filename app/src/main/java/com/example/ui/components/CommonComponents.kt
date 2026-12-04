package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.DurationUnit
import com.example.ui.theme.AmberVibrant
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass
import com.example.viewmodel.ConnectionStatus
import com.example.viewmodel.ServerSheetState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class RemainingSeverity { ACTIVE, WARNING, EXPIRED, INACTIVE }

data class LicenseRemainingInfo(
    val badgeText: String,
    val severity: RemainingSeverity,
)

fun parseUtcMillis(utcTimestamp: String?): Long? {
    if (utcTimestamp.isNullOrBlank()) return null
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        parser.parse(utcTimestamp.trim())?.time
    } catch (_: Exception) {
        null
    }
}

fun formatUtcToLocal(utcTimestamp: String?): String {
    if (utcTimestamp.isNullOrBlank()) return "Lifetime"
    val millis = parseUtcMillis(utcTimestamp) ?: return "$utcTimestamp UTC"
    val out = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale("id", "ID")).apply {
        timeZone = TimeZone.getDefault()
    }
    return out.format(Date(millis))
}

fun previewExpiryLocal(value: Int, unit: DurationUnit): String {
    if (unit == DurationUnit.LIFETIME) return "Tidak pernah kadaluarsa (Lifetime)"
    if (value <= 0) return "Masukkan durasi minimal 1"
    val addMillis = when (unit) {
        DurationUnit.MINUTES -> value * 60_000L
        DurationUnit.HOURS -> value * 3_600_000L
        DurationUnit.DAYS -> value * 86_400_000L
        DurationUnit.LIFETIME -> 0L
    }
    val out = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).apply {
        timeZone = TimeZone.getDefault()
    }
    return "Berlaku s/d ${out.format(Date(System.currentTimeMillis() + addMillis))}"
}

fun computeLicenseRemaining(utcTimestamp: String?, status: String): LicenseRemainingInfo {
    val normalizedStatus = status.lowercase()
    if (normalizedStatus == "inactive" || normalizedStatus == "suspended") {
        return LicenseRemainingInfo("Nonaktif", RemainingSeverity.INACTIVE)
    }
    if (utcTimestamp.isNullOrBlank()) {
        return if (normalizedStatus == "expired") {
            LicenseRemainingInfo("Kadaluarsa", RemainingSeverity.EXPIRED)
        } else {
            LicenseRemainingInfo("Lifetime", RemainingSeverity.ACTIVE)
        }
    }
    val expMillis = parseUtcMillis(utcTimestamp)
        ?: return LicenseRemainingInfo("Aktif", RemainingSeverity.ACTIVE)
    val diffSec = (expMillis - System.currentTimeMillis()) / 1000L
    if (diffSec <= 0L || normalizedStatus == "expired") {
        return LicenseRemainingInfo("Kadaluarsa", RemainingSeverity.EXPIRED)
    }
    val days = diffSec / 86400L
    val hours = (diffSec % 86400L) / 3600L
    val minutes = (diffSec % 3600L) / 60L
    val text = when {
        days >= 1L -> if (hours > 0) "Sisa ${days}h ${hours}j" else "Sisa $days hari"
        hours >= 1L -> if (minutes > 0) "Sisa ${hours}j ${minutes}m" else "Sisa $hours jam"
        minutes >= 1L -> "Sisa $minutes menit"
        else -> "Sisa ${diffSec} detik"
    }
    val severity = if (diffSec < 86400L) RemainingSeverity.WARNING else RemainingSeverity.ACTIVE
    return LicenseRemainingInfo(text, severity)
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun shareText(context: Context, subject: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, subject))
}

@Composable
fun ConnectionPill(
    status: ConnectionStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalLiquidGlass.current
    val (color, label) = when (status) {
        is ConnectionStatus.Connected -> EmeraldPrimary to "Terhubung"
        is ConnectionStatus.Checking -> MaterialTheme.colorScheme.tertiary to "Cek..."
        is ConnectionStatus.Error -> CrimsonError to "Offline"
        is ConnectionStatus.NotConfigured -> AmberWarning to "Atur API"
    }
    val pulseTransition = rememberInfiniteTransition(label = "conn_pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "dot_alpha",
    )

    Surface(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("connection_status_pill"),
        shape = CircleShape,
        color = color.copy(alpha = if (glass.isDark) 0.18f else 0.13f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(color.copy(alpha = 0.55f), glass.rimBright.copy(alpha = 0.45f)),
            ),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(if (status is ConnectionStatus.Connected || status is ConnectionStatus.Checking) dotAlpha else 1f)
                    .clip(CircleShape)
                    .background(color),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun LicenseStatusTag(status: String, modifier: Modifier = Modifier) {
    val glass = LocalLiquidGlass.current
    val (bg, fg, label) = when (status.lowercase()) {
        "active" -> Triple(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f), MaterialTheme.colorScheme.onPrimaryContainer, "AKTIF")
        "inactive", "suspended" -> Triple(AmberVibrant.copy(alpha = 0.22f), AmberWarning, "NONAKTIF")
        "expired" -> Triple(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f), MaterialTheme.colorScheme.onErrorContainer, "EXPIRED")
        else -> Triple(glass.glassSubtleFill, MaterialTheme.colorScheme.onSurfaceVariant, status.uppercase())
    }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerSettingsSheet(
    state: ServerSheetState,
    onDismiss: () -> Unit,
    onUrlChange: (String) -> Unit,
    onSecretChange: (String) -> Unit,
    onSaveAndTest: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    if (!state.isOpen) return
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    var showSecret by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glass.backdropSecondary,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Koneksi Server PHP & MySQL",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "Masukkan URL file api.php dan API_SECRET dari server Anda.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = state.urlInput,
                onValueChange = onUrlChange,
                label = { Text("URL API PHP") },
                placeholder = { Text("https://domainanda.com/api.php") },
                leadingIcon = { Icon(Icons.Filled.Api, contentDescription = null) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                colors = liquidGlassTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("server_api_url_input"),
            )

            OutlinedTextField(
                value = state.secretInput,
                onValueChange = onSecretChange,
                label = { Text("API Secret") },
                placeholder = { Text("Sama dengan API_SECRET di .env") },
                leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null) },
                trailingIcon = {
                    IconButton(
                        onClick = { showSecret = !showSecret },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = if (showSecret) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (showSecret) "Sembunyikan secret" else "Tampilkan secret",
                        )
                    }
                },
                visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                colors = liquidGlassTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("server_api_key_input"),
            )

            if (state.testMessage != null) {
                val ok = state.testOk == true
                LiquidGlassCapsule(
                    tintColor = if (ok) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = state.testMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (ok) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }

            LiquidPrimaryButton(
                onClick = onSaveAndTest,
                enabled = !state.isTesting,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_and_test_api_button"),
            ) {
                if (state.isTesting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Menghubungkan...", fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Filled.CloudDone, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Simpan & Tes Koneksi", fontWeight = FontWeight.SemiBold)
                }
            }

            HorizontalDivider(color = glass.rimMid)

            Text(
                text = "File server & client lengkap tersedia di folder backend-php/ dan gobilling-client/.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = {
                    copyToClipboard(context, "schema.sql", QUICK_SCHEMA_SQL)
                    onShowMessage("SQL schema disalin ke clipboard")
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("copy_sql_button"),
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Salin Query SQL (schema.sql)")
            }
            OutlinedButton(
                onClick = {
                    copyToClipboard(context, "license.go", QUICK_GO_CLIENT)
                    onShowMessage("Kode GoBilling license.go disalin")
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("copy_go_client_button"),
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Salin Middleware GoBilling (license.go)")
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

private const val QUICK_SCHEMA_SQL = """CREATE DATABASE IF NOT EXISTS gobilling_license CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE gobilling_license;
CREATE TABLE IF NOT EXISTS licenses (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  license_key VARCHAR(32) NOT NULL UNIQUE,
  client_name VARCHAR(120) NOT NULL,
  hwid TEXT NOT NULL,
  status ENUM('active', 'inactive', 'expired') NOT NULL DEFAULT 'active',
  expires_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- Migrasi tabel lama: ALTER TABLE licenses MODIFY hwid TEXT NOT NULL;"""

private const val QUICK_GO_CLIENT = """// Pasang di GoBilling: router = license.Middleware(apiURL, key, router)
package license

import (
  "bytes"
  "crypto/sha256"
  "encoding/hex"
  "encoding/json"
  "errors"
  "net"
  "net/http"
  "os"
  "strings"
  "sync"
  "time"
)

type VerifyResult struct {
  Valid            bool   `json:"valid"`
  Status           string `json:"status"`
  Message          string `json:"message"`
  RemainingSeconds *int64 `json:"remaining_seconds"`
  RemainingText    string `json:"remaining_text"`
}

func MachineHWID() string {
  host, _ := os.Hostname()
  mac := ""
  if ifaces, err := net.Interfaces(); err == nil {
    for _, iface := range ifaces {
      if len(iface.HardwareAddr) > 0 && (iface.Flags&net.FlagLoopback) == 0 {
        mac = iface.HardwareAddr.String()
        break
      }
    }
  }
  sum := sha256.Sum256([]byte(host + "|" + mac))
  return "HW-" + strings.ToUpper(hex.EncodeToString(sum[:6]))
}

func Verify(apiPHPUrl, licenseKey string) (*VerifyResult, error) {
  sep := "?"; if strings.Contains(apiPHPUrl, "?") { sep = "&" }
  body, _ := json.Marshal(map[string]string{"license_key": licenseKey, "hwid": MachineHWID()})
  resp, err := (&http.Client{Timeout: 10 * time.Second}).Post(apiPHPUrl+sep+"action=verify", "application/json", bytes.NewReader(body))
  if err != nil { return nil, err }
  defer resp.Body.Close()
  var out VerifyResult
  if err := json.NewDecoder(resp.Body).Decode(&out); err != nil { return nil, err }
  if !out.Valid { return &out, errors.New(out.Message) }
  return &out, nil
}

func Middleware(apiPHPUrl, licenseKey string, next http.Handler) http.Handler {
  var mu sync.RWMutex; var cached *VerifyResult; var cacheUntil time.Time
  return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
    mu.RLock(); fresh := cached != nil && cached.Valid && time.Now().Before(cacheUntil); mu.RUnlock()
    if !fresh {
      res, err := Verify(apiPHPUrl, licenseKey)
      ttl := 60 * time.Second
      if res != nil && res.RemainingSeconds != nil && *res.RemainingSeconds < 60 {
        ttl = time.Duration(*res.RemainingSeconds) * time.Second
      }
      mu.Lock(); cached = res; cacheUntil = time.Now().Add(ttl); mu.Unlock()
      if err != nil || res == nil || !res.Valid {
        w.Header().Set("Content-Type", "application/json"); w.WriteHeader(http.StatusPaymentRequired)
        _ = json.NewEncoder(w).Encode(map[string]any{"ok": false, "message": "Lisensi tidak valid"})
        return
      }
    }
    next.ServeHTTP(w, r)
  })
}"""
