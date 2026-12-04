package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DurationUnit
import com.example.ui.components.LiquidGlassCapsule
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.LiquidPrimaryButton
import com.example.ui.components.copyToClipboard
import com.example.ui.components.liquidGlassTextFieldColors
import com.example.ui.components.previewExpiryLocal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass
import com.example.viewmodel.LicensesScreenState

@Composable
fun GeneratorGlassCard(
    state: LicensesScreenState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onRegenerateKey: () -> Unit,
    onClientNameChange: (String) -> Unit,
    onSelectDurationUnit: (DurationUnit) -> Unit,
    onDurationValueChange: (String) -> Unit,
    onSelectDeviceCount: (Int) -> Unit,
    onHwidAtChange: (Int, String) -> Unit,
    onCreateLicense: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    val haptics = LocalHapticFeedback.current
    val durationParsed = state.durationValueText.toIntOrNull() ?: 0

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentTint = MaterialTheme.colorScheme.primary,
        shape = RoundedCornerShape(28.dp),
        cornerRadiusDp = 28.dp,
    ) {
        // Collapsible Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleExpanded()
                }
                .minimumInteractiveComponentSize()
                .testTag("toggle_generator_button"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp),
                    )
                }
                Column {
                    Text(
                        text = "Buat Lisensi Baru",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (expanded) {
                            "Atur durasi & jumlah perangkat"
                        } else {
                            state.generatedKey
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = if (expanded) MaterialTheme.typography.bodySmall.fontFamily else JetBrainsMonoFontFamily,
                        color = if (expanded) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (expanded) "Tutup" else "Buat",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Ciutkan form" else "Buka form",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Key Preview Glass Capsule
                LiquidGlassCapsule(
                    shape = RoundedCornerShape(18.dp),
                    tintColor = MaterialTheme.colorScheme.primary.copy(alpha = if (glass.isDark) 0.14f else 0.09f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = state.generatedKey,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRegenerateKey()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("regenerate_key_button"),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Acak kode baru")
                        }
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                copyToClipboard(context, "GoBilling Key", state.generatedKey)
                                onShowMessage("Kode disalin")
                            },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Salin kode")
                        }
                    }
                }

                OutlinedTextField(
                    value = state.clientName,
                    onValueChange = onClientNameChange,
                    label = { Text("Nama Klien / ISP") },
                    placeholder = { Text("Contoh: Net Jaya") },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    colors = liquidGlassTextFieldColors(),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_name_input"),
                )

                LiquidGlassSegmentedControl(
                    items = DurationUnit.entries,
                    selectedItem = state.durationUnit,
                    labelOf = { it.label },
                    tagOf = { "unit_${it.apiValue}" },
                    onSelect = onSelectDurationUnit,
                )

                if (state.durationUnit != DurationUnit.LIFETIME) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = state.durationValueText,
                            onValueChange = onDurationValueChange,
                            label = { Text("Durasi (${state.durationUnit.label})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = liquidGlassTextFieldColors(),
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("duration_value_input"),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                        ) {
                            state.durationUnit.quickValues.forEach { preset ->
                                GlassPresetChip(
                                    label = "$preset",
                                    selected = state.durationValueText == preset.toString(),
                                    onClick = { onDurationValueChange(preset.toString()) },
                                )
                            }
                        }
                    }
                }

                DeviceCountSelector(
                    deviceCount = state.deviceCount,
                    onSelectCount = onSelectDeviceCount,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    for (index in 0 until state.deviceCount) {
                        OutlinedTextField(
                            value = state.hwidInputs.getOrNull(index).orEmpty(),
                            onValueChange = { onHwidAtChange(index, it) },
                            label = { Text("HWID Perangkat ${index + 1} (Wajib)") },
                            placeholder = { Text("Contoh: HW-A1B2C3D4E5F6") },
                            leadingIcon = { Icon(Icons.Filled.Memory, contentDescription = null) },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            colors = liquidGlassTextFieldColors(),
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(if (index == 0) "generator_hwid_input" else "generator_hwid_input_$index"),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = previewExpiryLocal(durationParsed, state.durationUnit),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Medium,
                    )
                }

                if (state.createError != null) {
                    Text(
                        text = state.createError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                LiquidPrimaryButton(
                    onClick = onCreateLicense,
                    enabled = !state.isCreating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generate_submit_button"),
                ) {
                    if (state.isCreating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Menyimpan...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Simpan ke MySQL", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
