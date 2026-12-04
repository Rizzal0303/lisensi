package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DurationUnit
import com.example.data.model.LicenseRecord
import com.example.data.model.formatHwidList
import com.example.data.model.parseHwidList
import com.example.ui.components.LicenseStatusTag
import com.example.ui.components.LiquidGlassCapsule
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.LiquidPrimaryButton
import com.example.ui.components.RemainingSeverity
import com.example.ui.components.computeLicenseRemaining
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatUtcToLocal
import com.example.ui.components.liquidGlassTextFieldColors
import com.example.ui.components.previewExpiryLocal
import com.example.ui.components.shareText
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass

@Composable
fun GlassStatCapsule(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    LiquidGlassCapsule(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun DeviceCountSelector(
    deviceCount: Int,
    onSelectCount: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalLiquidGlass.current
    val haptics = LocalHapticFeedback.current
    val presets = listOf(1, 2, 3, 5)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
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
                    imageVector = Icons.Filled.Devices,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Jumlah Perangkat",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Surface(
                shape = CircleShape,
                color = glass.glassSubtleFill,
                border = BorderStroke(1.dp, glass.rimMid),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = {
                            if (deviceCount > 1) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectCount(deviceCount - 1)
                            }
                        },
                        enabled = deviceCount > 1,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("device_count_minus"),
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Kurangi perangkat", modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = "$deviceCount",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                    IconButton(
                        onClick = {
                            if (deviceCount < 20) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectCount(deviceCount + 1)
                            }
                        },
                        enabled = deviceCount < 20,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("device_count_plus"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Tambah perangkat", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.forEach { preset ->
                GlassPresetChip(
                    label = "$preset Perangkat",
                    selected = deviceCount == preset,
                    onClick = { onSelectCount(preset) },
                    modifier = Modifier.testTag("device_count_$preset"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiquidLicenseCard(
    item: LicenseRecord,
    isBusy: Boolean,
    onCheckInValidator: () -> Unit,
    onRequestEditHwids: () -> Unit,
    onRequestExtend: () -> Unit,
    onRequestToggle: () -> Unit,
    onRequestDelete: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    val haptics = LocalHapticFeedback.current
    val hwids = remember(item.hwid) { parseHwidList(item.hwid) }
    var showAllHwids by remember(item.licenseKey) { mutableStateOf(false) }
    var menuExpanded by remember(item.licenseKey) { mutableStateOf(false) }

    val remaining = remember(item.expiresAt, item.status) {
        computeLicenseRemaining(item.expiresAt, item.status)
    }
    val effectiveStatus = if (remaining.severity == RemainingSeverity.EXPIRED && item.status == "active") {
        "expired"
    } else {
        item.status
    }
    val remainingColor = when (remaining.severity) {
        RemainingSeverity.ACTIVE -> MaterialTheme.colorScheme.primary
        RemainingSeverity.WARNING -> AmberWarning
        RemainingSeverity.EXPIRED -> MaterialTheme.colorScheme.error
        RemainingSeverity.INACTIVE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val cardAccent = when (remaining.severity) {
        RemainingSeverity.ACTIVE -> MaterialTheme.colorScheme.primary
        RemainingSeverity.WARNING -> AmberWarning
        RemainingSeverity.EXPIRED -> MaterialTheme.colorScheme.error
        RemainingSeverity.INACTIVE -> null
    }

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("license_card_${item.licenseKey}"),
        shape = RoundedCornerShape(24.dp),
        cornerRadiusDp = 24.dp,
        accentTint = cardAccent,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.clientName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            LicenseStatusTag(status = effectiveStatus)
        }

        // Key + Remaining Countdown Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.licenseKey,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = CircleShape,
                color = remainingColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, remainingColor.copy(alpha = 0.28f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = remainingColor,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = remaining.badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = remainingColor,
                    )
                }
            }
        }

        // Expiry + Expandable Multi-HWID chips
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Exp: ${formatUtcToLocal(item.expiresAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (hwids.isNotEmpty()) {
                    Text(
                        text = "${hwids.size} Perangkat",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }

            if (hwids.isNotEmpty()) {
                val visibleHwids = if (showAllHwids || hwids.size <= 2) hwids else hwids.take(2)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    visibleHwids.forEach { hwid ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Memory,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = hwid,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                    }
                    if (hwids.size > 2) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = glass.glassSubtleFill,
                            border = BorderStroke(1.dp, glass.rimMid),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showAllHwids = !showAllHwids },
                        ) {
                            Text(
                                text = if (showAllHwids) "Tutup" else "+${hwids.size - 2} lainnya",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // Clean 3 Primary Actions + More Menu inside Frosted Capsule Dock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(glass.glassSubtleFill)
                .padding(horizontal = 6.dp, vertical = 4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DockActionPill(
                    icon = Icons.Filled.ContentCopy,
                    label = "Salin",
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        copyToClipboard(context, "GoBilling Key", item.licenseKey)
                        onShowMessage("Kode ${item.licenseKey} disalin")
                    },
                )
                DockActionPill(
                    icon = Icons.Filled.MoreTime,
                    label = "Perpanjang",
                    tint = MaterialTheme.colorScheme.secondary,
                    enabled = !isBusy,
                    onClick = onRequestExtend,
                    modifier = Modifier.testTag("extend_button_${item.licenseKey}"),
                )
                DockActionPill(
                    icon = Icons.Filled.Devices,
                    label = "HWID",
                    tint = MaterialTheme.colorScheme.tertiary,
                    enabled = !isBusy,
                    onClick = onRequestEditHwids,
                    modifier = Modifier.testTag("edit_hwid_button_${item.licenseKey}"),
                )

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        enabled = !isBusy,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("more_actions_${item.licenseKey}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Aksi lainnya",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = glass.backdropSecondary,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Bagikan Lisensi") },
                            leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                shareText(
                                    context,
                                    "Lisensi GoBilling - ${item.clientName}",
                                    "Klien: ${item.clientName}\nLisensi: ${item.licenseKey}\nHWID (${hwids.size}): ${formatHwidList(hwids)}\nBerlaku: ${formatUtcToLocal(item.expiresAt)}",
                                )
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Cek di Validator") },
                            leadingIcon = { Icon(Icons.Filled.VerifiedUser, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onCheckInValidator()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(if (item.status == "active") "Nonaktifkan" else "Aktifkan") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.PowerSettingsNew,
                                    contentDescription = null,
                                    tint = if (item.status == "active") AmberWarning else MaterialTheme.colorScheme.primary,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onRequestToggle()
                            },
                        )
                        HorizontalDivider(color = glass.rimMid)
                        DropdownMenuItem(
                            text = { Text("Hapus Lisensi", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onRequestDelete()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        )
    }
}

@Composable
fun GlassPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalLiquidGlass.current
    val haptics = LocalHapticFeedback.current
    val bg = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else glass.glassSubtleFill
    val border = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else glass.rimMid
    val fg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = modifier
            .clip(CircleShape)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .minimumInteractiveComponentSize(),
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, border),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fg,
            )
        }
    }
}

@Composable
fun EditHwidGlassDialog(
    target: LicenseRecord,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val glass = LocalLiquidGlass.current
    val initialHwids = remember(target.licenseKey) { parseHwidList(target.hwid).ifEmpty { listOf("") } }
    var deviceCount by remember(target.licenseKey) { mutableIntStateOf(initialHwids.size.coerceIn(1, 20)) }
    var hwidSlots by remember(target.licenseKey) { mutableStateOf(initialHwids) }

    val cleaned = hwidSlots.take(deviceCount).map { it.trim() }
    val allFilled = cleaned.all { it.isNotEmpty() }
    val hasDuplicates = cleaned.filter { it.isNotEmpty() }.map { it.uppercase() }.distinct().size != cleaned.count { it.isNotEmpty() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glass.backdropSecondary,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text("Kelola HWID Perangkat", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LiquidGlassCapsule(shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${target.clientName} • ${target.licenseKey}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Pilih jumlah perangkat untuk menampilkan jumlah form HWID.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                DeviceCountSelector(
                    deviceCount = deviceCount,
                    onSelectCount = { newCount ->
                        val clamped = newCount.coerceIn(1, 20)
                        deviceCount = clamped
                        hwidSlots = List(clamped) { idx -> hwidSlots.getOrNull(idx).orEmpty() }
                    },
                )

                for (i in 0 until deviceCount) {
                    OutlinedTextField(
                        value = hwidSlots.getOrNull(i).orEmpty(),
                        onValueChange = { raw ->
                            val updated = hwidSlots.toMutableList()
                            while (updated.size < deviceCount) updated.add("")
                            updated[i] = raw
                            hwidSlots = updated
                        },
                        label = { Text("HWID Perangkat ${i + 1} (Wajib)") },
                        placeholder = { Text("Contoh: HW-A1B2C3D4E5F6") },
                        leadingIcon = { Icon(Icons.Filled.Memory, contentDescription = null) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        colors = liquidGlassTextFieldColors(),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_hwid_slot_$i"),
                    )
                }

                if (!allFilled) {
                    Text(
                        text = "Semua form HWID (${deviceCount} perangkat) wajib diisi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else if (hasDuplicates) {
                    Text(
                        text = "HWID antar perangkat tidak boleh sama.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            LiquidPrimaryButton(
                onClick = { onSave(formatHwidList(cleaned)) },
                enabled = allFilled && !hasDuplicates,
            ) {
                Text("Simpan HWID", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = CircleShape) {
                Text("Batal")
            }
        },
    )
}

@Composable
fun ExtendLicenseGlassDialog(
    target: LicenseRecord,
    onDismiss: () -> Unit,
    onConfirm: (Int, DurationUnit) -> Unit,
) {
    val glass = LocalLiquidGlass.current
    var extendUnit by remember(target.licenseKey) { mutableStateOf(DurationUnit.DAYS) }
    var valueText by remember(target.licenseKey) { mutableStateOf("30") }
    val parsed = valueText.toIntOrNull() ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glass.backdropSecondary,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text("Perpanjang Lisensi", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LiquidGlassCapsule(shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "${target.clientName} • ${target.licenseKey}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Exp saat ini: ${formatUtcToLocal(target.expiresAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                LiquidGlassSegmentedControl(
                    items = DurationUnit.entries,
                    selectedItem = extendUnit,
                    labelOf = { it.label },
                    tagOf = { "extend_unit_${it.apiValue}" },
                    onSelect = { unit ->
                        extendUnit = unit
                        if (unit != DurationUnit.LIFETIME) {
                            valueText = unit.defaultValue.toString()
                        }
                    },
                )

                if (extendUnit != DurationUnit.LIFETIME) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        extendUnit.quickValues.forEach { preset ->
                            GlassPresetChip(
                                label = "+$preset ${extendUnit.label}",
                                selected = valueText == preset.toString(),
                                onClick = { valueText = preset.toString() },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = valueText,
                        onValueChange = { raw -> valueText = raw.filter(Char::isDigit).take(4) },
                        label = { Text("Tambah (${extendUnit.label})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = liquidGlassTextFieldColors(),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Text(
                    text = previewExpiryLocal(parsed, extendUnit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        confirmButton = {
            LiquidPrimaryButton(
                onClick = { onConfirm(parsed, extendUnit) },
                enabled = extendUnit == DurationUnit.LIFETIME || parsed > 0,
            ) {
                Text("Perpanjang", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = CircleShape) {
                Text("Batal")
            }
        },
    )
}

@Composable
fun ConfirmLicenseActionDialog(
    title: String,
    body: String,
    confirmLabel: String,
    isDestructive: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val glass = LocalLiquidGlass.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glass.backdropSecondary,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            if (isDestructive) {
                TextButton(onClick = onConfirm) {
                    Text(confirmLabel, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(onClick = onConfirm, shape = CircleShape) {
                    Text(confirmLabel)
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = CircleShape) {
                Text("Batal")
            }
        },
    )
}
