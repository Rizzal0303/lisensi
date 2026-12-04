package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.LiquidGlassCapsule
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidPrimaryButton
import com.example.ui.components.formatUtcToLocal
import com.example.ui.components.liquidGlassTextFieldColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.VerifyScreenState

@Composable
fun VerifyScreen(
    state: VerifyScreenState,
    onKeyChange: (String) -> Unit,
    onHwidChange: (String) -> Unit,
    onVerifyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(state.result) {
        if (state.result != null) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LiquidGlassCard(
            accentTint = MaterialTheme.colorScheme.tertiary,
            shape = RoundedCornerShape(28.dp),
            cornerRadiusDp = 28.dp,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp),
                    )
                }
                Column {
                    Text(
                        text = "Validasi Lisensi ke Server",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Uji langsung respon endpoint verify & kecocokan HWID",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = state.keyInput,
                onValueChange = onKeyChange,
                label = { Text("Kode Lisensi") },
                placeholder = { Text("GOBIL-XXXX-XXXX-XXXX") },
                leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null) },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val text = clipboard.getText()?.text.orEmpty()
                            if (text.isNotBlank()) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onKeyChange(text)
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("paste_verify_key_button"),
                    ) {
                        Icon(Icons.Filled.ContentPaste, contentDescription = "Tempel")
                    }
                },
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                colors = liquidGlassTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("verify_key_input"),
            )

            OutlinedTextField(
                value = state.hwidInput,
                onValueChange = onHwidChange,
                label = { Text("HWID 1 Perangkat (Wajib)") },
                placeholder = { Text("Masukkan HWID mesin GoBilling yang diuji") },
                leadingIcon = { Icon(Icons.Filled.Fingerprint, contentDescription = null) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                colors = liquidGlassTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("verify_hwid_input"),
            )

            if (state.verifyError != null) {
                Text(
                    text = state.verifyError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            LiquidPrimaryButton(
                onClick = onVerifyClick,
                enabled = !state.isVerifying,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("verify_submit_button"),
            ) {
                if (state.isVerifying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Memeriksa...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Verifikasi Sekarang", fontWeight = FontWeight.Bold)
                }
            }
        }

        AnimatedVisibility(
            visible = state.result != null,
            enter = fadeIn() + scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            ),
        ) {
            state.result?.let { res ->
                val valid = res.valid
                val accent = if (valid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error

                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("verify_result_card"),
                    accentTint = accent,
                    shape = RoundedCornerShape(28.dp),
                    cornerRadiusDp = 28.dp,
                    contentPadding = PaddingValues(20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accent.copy(alpha = 0.16f),
                            ) {
                                Icon(
                                    imageVector = if (valid) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                                    contentDescription = if (valid) "Valid" else "Tidak Valid",
                                    tint = accent,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(22.dp),
                                )
                            }
                            Text(
                                text = if (valid) "LISENSI VALID" else "TIDAK VALID",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = accent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = "${state.latencyMs} ms",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    Text(
                        text = res.message,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )

                    val remainingLabel = res.remainingText?.takeIf { it.isNotBlank() }
                        ?: res.remainingDays?.let { "$it hari" }
                        ?: if (valid) "Lifetime" else null

                    if (!res.clientName.isNullOrBlank() || !remainingLabel.isNullOrBlank() || !res.expiresAt.isNullOrBlank() || !res.hwid.isNullOrBlank()) {
                        LiquidGlassCapsule(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (!res.clientName.isNullOrBlank()) {
                                    VerifyDetailRow(
                                        icon = Icons.Filled.Person,
                                        label = "Klien",
                                        value = res.clientName,
                                    )
                                }
                                if (!remainingLabel.isNullOrBlank()) {
                                    VerifyDetailRow(
                                        icon = Icons.Filled.Schedule,
                                        label = "Sisa Aktif",
                                        value = remainingLabel,
                                        highlightColor = accent,
                                    )
                                }
                                if (!res.expiresAt.isNullOrBlank()) {
                                    VerifyDetailRow(
                                        icon = Icons.Filled.Schedule,
                                        label = "Kadaluarsa",
                                        value = formatUtcToLocal(res.expiresAt),
                                    )
                                }
                                if (!res.hwid.isNullOrBlank()) {
                                    VerifyDetailRow(
                                        icon = Icons.Filled.Fingerprint,
                                        label = if (res.allowedHwids.size > 1) {
                                            "HWID Cocok (${res.allowedHwids.size} perangkat)"
                                        } else {
                                            "HWID Terikat"
                                        },
                                        value = res.hwid,
                                        monospace = true,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerifyDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    highlightColor: androidx.compose.ui.graphics.Color? = null,
    monospace: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (monospace) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
            fontWeight = FontWeight.SemiBold,
            color = highlightColor ?: MaterialTheme.colorScheme.onSurface,
        )
    }
}
