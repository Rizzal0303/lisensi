package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLiquidGlass

/**
 * Latar belakang mesh atmosferik dengan orb cahaya lembut yang bergerak halus
 * agar efek refraksi dan kilau Liquid Glass terlihat hidup di tema terang maupun gelap.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val glass = LocalLiquidGlass.current
    val transition = rememberInfiniteTransition(label = "liquid_mesh")
    val driftX by transition.animateFloat(
        initialValue = -0.06f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "drift_x",
    )
    val driftY by transition.animateFloat(
        initialValue = -0.05f,
        targetValue = 0.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "drift_y",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(glass.backdropBase, glass.backdropSecondary, glass.backdropBase),
                ),
            ),
    ) {
        val orbModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier
                .fillMaxSize()
                .blur(radius = 52.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
        } else {
            Modifier.fillMaxSize()
        }
        Canvas(modifier = orbModifier) {
            val w = size.width
            val h = size.height

            // Top-right Emerald Aurora Orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glass.orbPrimary, Color.Transparent),
                    center = Offset(w * (0.82f + driftX), h * (0.14f + driftY)),
                    radius = w * 0.72f,
                ),
                center = Offset(w * (0.82f + driftX), h * (0.14f + driftY)),
                radius = w * 0.72f,
            )

            // Mid-left Cyan Refraction Orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glass.orbSecondary, Color.Transparent),
                    center = Offset(w * (0.14f - driftX), h * (0.44f - driftY)),
                    radius = w * 0.76f,
                ),
                center = Offset(w * (0.14f - driftX), h * (0.44f - driftY)),
                radius = w * 0.76f,
            )

            // Bottom Indigo Depth Orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glass.orbTertiary, Color.Transparent),
                    center = Offset(w * (0.68f - driftY), h * (0.84f + driftX)),
                    radius = w * 0.80f,
                ),
                center = Offset(w * (0.68f - driftY), h * (0.84f + driftX)),
                radius = w * 0.80f,
            )
        }

        content()
    }
}

/**
 * Kontainer kaca cair bergaya iOS 27 dengan gradasi translusen, specular rim lighting,
 * dan kilau cahaya tipis di sisi atas.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    cornerRadiusDp: Dp = 26.dp,
    accentTint: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = LocalLiquidGlass.current
    val fillTop = if (accentTint != null) {
        Color(
            red = (glass.glassFillTop.red * 0.82f + accentTint.red * 0.18f),
            green = (glass.glassFillTop.green * 0.82f + accentTint.green * 0.18f),
            blue = (glass.glassFillTop.blue * 0.82f + accentTint.blue * 0.18f),
            alpha = glass.glassFillTop.alpha,
        )
    } else glass.glassFillTop

    val fillBottom = if (accentTint != null) {
        Color(
            red = (glass.glassFillBottom.red * 0.88f + accentTint.red * 0.12f),
            green = (glass.glassFillBottom.green * 0.88f + accentTint.green * 0.12f),
            blue = (glass.glassFillBottom.blue * 0.88f + accentTint.blue * 0.12f),
            alpha = glass.glassFillBottom.alpha,
        )
    } else glass.glassFillBottom

    val rimBrush = Brush.linearGradient(
        colors = listOf(
            accentTint?.copy(alpha = 0.65f) ?: glass.rimBright,
            glass.rimMid,
            glass.rimSoft,
            accentTint?.copy(alpha = 0.25f) ?: glass.rimMid,
        ),
        start = Offset.Zero,
        end = Offset(900f, 900f),
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = if (glass.isDark) 14.dp else 10.dp,
                shape = shape,
                ambientColor = (accentTint ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.22f),
                spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.45f else 0.12f),
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(listOf(fillTop, fillBottom)),
                shape = shape,
            )
            .drawBehind {
                val radiusPx = cornerRadiusDp.toPx()
                // Subtle top specular highlight arc inside the glass
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(glass.innerSheen, Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.28f,
                    ),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
            .border(width = 1.15.dp, brush = rimBrush, shape = shape),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

/**
 * Kapsul kaca kecil untuk stat, badge, atau kontainer key monospace.
 */
@Composable
fun LiquidGlassCapsule(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    tintColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val glass = LocalLiquidGlass.current
    val bgColor = tintColor ?: glass.glassSubtleFill
    Surface(
        modifier = modifier,
        shape = shape,
        color = bgColor,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(listOf(glass.rimBright, glass.rimSoft)),
        ),
    ) {
        content()
    }
}

/**
 * Kontrol segmen kapsul bergaya iOS 27 dengan animasi transisi pegas pada pill aktif.
 */
@Composable
fun <T> LiquidGlassSegmentedControl(
    items: List<T>,
    selectedItem: T,
    labelOf: (T) -> String,
    tagOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalLiquidGlass.current
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(glass.glassSubtleFill)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(glass.rimMid, glass.rimSoft)),
                shape = CircleShape,
            )
            .padding(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val selected = item == selectedItem
                val pillColor by animateColorAsState(
                    targetValue = if (selected) glass.activeCapsuleFill else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "seg_bg",
                )
                val textColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "seg_text",
                )
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1f else 0.96f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "seg_scale",
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(pillColor)
                        .then(
                            if (selected) {
                                Modifier.border(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(listOf(glass.rimBright, glass.rimSoft)),
                                    shape = CircleShape,
                                )
                            } else Modifier
                        )
                        .clickable {
                            if (!selected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSelect(item)
                        }
                        .minimumInteractiveComponentSize()
                        .testTag(tagOf(item))
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labelOf(item),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Tombol utama bergaya Liquid Glass dengan gradien bercahaya & rim specular.
 */
@Composable
fun LiquidPrimaryButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val glass = LocalLiquidGlass.current
    val haptics = LocalHapticFeedback.current

    Button(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        contentPadding = PaddingValues(0.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        modifier = modifier
            .height(52.dp)
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = CircleShape,
                ambientColor = primary.copy(alpha = 0.45f),
                spotColor = primary.copy(alpha = 0.45f),
            )
            .clip(CircleShape)
            .background(
                brush = if (enabled) {
                    Brush.horizontalGradient(listOf(primary, tertiary))
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        ),
                    )
                },
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(glass.rimBright.copy(alpha = 0.6f), Color.Transparent)),
                shape = CircleShape,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            content()
        }
    }
}

/**
 * Kartu skeleton berkilau saat data lisensi sedang dimuat dari MySQL.
 */
@Composable
fun LiquidGlassSkeletonCard(modifier: Modifier = Modifier) {
    val glass = LocalLiquidGlass.current
    val transition = rememberInfiniteTransition(label = "glass_shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_shift",
    )
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            glass.glassSubtleFill.copy(alpha = 0.4f),
            glass.rimBright.copy(alpha = if (glass.isDark) 0.22f else 0.55f),
            glass.glassSubtleFill.copy(alpha = 0.4f),
        ),
        start = Offset(shift, 0f),
        end = Offset(shift + 320f, 180f),
    )

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        cornerRadiusDp = 24.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.48f)
                    .height(18.dp)
                    .clip(CircleShape)
                    .background(shimmerBrush),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.28f)
                    .height(22.dp)
                    .clip(CircleShape)
                    .background(shimmerBrush),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .height(16.dp)
                .clip(CircleShape)
                .background(shimmerBrush),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(CircleShape)
                .background(shimmerBrush),
        )
    }
}

/**
 * Warna OutlinedTextField yang menyatu dengan material kaca cair.
 */
@Composable
fun liquidGlassTextFieldColors(): TextFieldColors {
    val glass = LocalLiquidGlass.current
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = glass.fieldFill,
        unfocusedContainerColor = glass.fieldFill.copy(alpha = 0.72f),
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = glass.rimMid,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
