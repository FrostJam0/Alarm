package com.alarm.app.presentation.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alarm.app.domain.model.GlassStyle

/**
 * Optimized Liquid Glass container:
 * - Zero loud colors: purely monochrome/frosted translucent glass.
 * - Renders an optional blurred frosted backing layer (API 31+) while keeping foreground
 *   content (text, CameraX preview, controls) razor sharp.
 * - Uses a diagonal specular rim border to give subtle liquid-glass depth.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    glassStyle: GlassStyle = GlassStyle.PURE_MONOCHROME,
    glassOpacity: Float = 0.14f,
    borderGlow: Float = 0.35f,
    blurDp: Float = 20f,
    borderWidth: Dp = 1.25.dp,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    val baseTint = when (glassStyle) {
        GlassStyle.PURE_MONOCHROME -> Color.White
        GlassStyle.FROSTED_ICE -> Color(0xFFEAF0F8)
        GlassStyle.OBSIDIAN_SMOKE -> Color(0xFF9EA4B0)
    }

    val topAlpha = (glassOpacity * 1.15f).coerceIn(0.02f, 0.55f)
    val bottomAlpha = (glassOpacity * 0.45f).coerceIn(0.01f, 0.35f)
    val backingAlpha = (glassOpacity * 0.65f).coerceIn(0.02f, 0.35f)

    val fillBrush = Brush.verticalGradient(
        colors = listOf(
            baseTint.copy(alpha = topAlpha),
            baseTint.copy(alpha = bottomAlpha)
        )
    )

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = borderGlow.coerceIn(0.05f, 0.90f)),
            Color.White.copy(alpha = (borderGlow * 0.22f).coerceIn(0.02f, 0.35f)),
            Color.White.copy(alpha = (borderGlow * 0.55f).coerceIn(0.04f, 0.65f))
        )
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(width = borderWidth, brush = borderBrush, shape = shape),
        contentAlignment = contentAlignment
    ) {
        val backingModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurDp > 0.5f) {
            Modifier
                .matchParentSize()
                .blur(blurDp.dp)
                .background(baseTint.copy(alpha = backingAlpha))
        } else {
            Modifier
                .matchParentSize()
                .background(baseTint.copy(alpha = backingAlpha))
        }
        Box(modifier = backingModifier)
        content()
    }
}
