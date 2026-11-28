package com.alarm.app.presentation.components

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alarm.app.domain.model.GlassStyle
import com.alarm.app.presentation.theme.TrueBlack

/**
 * Single shared monochrome ambient light layer placed behind [LiquidGlassSurface] panels.
 *
 * Because Compose's [Modifier.blur] blurs the composable's own drawn geometry, applying it once
 * to this luminous light layer creates an immediately visible, GPU-efficient backdrop blur
 * transition from sharp specular ribbons (0 dp) to deeply diffused frosted mist (40 dp).
 */
@Composable
fun LiquidGlassAmbientBackdrop(
    glassStyle: GlassStyle,
    blurDp: Float,
    modifier: Modifier = Modifier
) {
    val lightColor = when (glassStyle) {
        GlassStyle.PURE_MONOCHROME -> Color.White
        GlassStyle.FROSTED_ICE -> Color(0xFFDCE8FA)
        GlassStyle.OBSIDIAN_SMOKE -> Color(0xFF949CA8)
    }

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurDp > 0.5f) {
        Modifier
            .fillMaxSize()
            .blur(blurDp.dp)
    } else {
        Modifier.fillMaxSize()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TrueBlack)
    ) {
        Canvas(modifier = blurModifier) {
            val w = size.width
            val h = size.height

            // Top-left luminous orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        lightColor.copy(alpha = 0.28f),
                        lightColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.20f, h * 0.16f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.20f, h * 0.16f)
            )

            // Diagonal architectural light ribbon across middle/scanner region
            val ribbon = Path().apply {
                moveTo(-w * 0.1f, h * 0.48f)
                lineTo(w * 1.1f, h * 0.24f)
                lineTo(w * 1.1f, h * 0.36f)
                lineTo(-w * 0.1f, h * 0.62f)
                close()
            }
            drawPath(
                path = ribbon,
                brush = Brush.linearGradient(
                    colors = listOf(
                        lightColor.copy(alpha = 0.05f),
                        lightColor.copy(alpha = 0.22f),
                        lightColor.copy(alpha = 0.04f)
                    ),
                    start = Offset(0f, h * 0.5f),
                    end = Offset(w, h * 0.28f)
                )
            )

            // Lower-right soft counter-glow behind tap region
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        lightColor.copy(alpha = 0.24f),
                        lightColor.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.78f, h * 0.80f),
                    radius = w * 0.60f
                ),
                radius = w * 0.60f,
                center = Offset(w * 0.78f, h * 0.80f)
            )
        }
    }
}

/**
 * Optimized Liquid Glass container:
 * - Zero loud colors: pure translucent monochrome/frosted glass.
 * - Zero per-card offscreen blur passes (ambient blur is handled once by [LiquidGlassAmbientBackdrop]),
 *   keeping scrolling and moving tap-button animations locked at high framerate.
 * - Uses a diagonal specular rim border and top-sheen gradient for liquid-glass depth.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    glassStyle: GlassStyle = GlassStyle.PURE_MONOCHROME,
    glassOpacity: Float = 0.14f,
    borderGlow: Float = 0.35f,
    borderWidth: Dp = 1.25.dp,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    val baseTint = when (glassStyle) {
        GlassStyle.PURE_MONOCHROME -> Color.White
        GlassStyle.FROSTED_ICE -> Color(0xFFEAF0F8)
        GlassStyle.OBSIDIAN_SMOKE -> Color(0xFF9EA4B0)
    }

    val topAlpha = (glassOpacity * 1.25f).coerceIn(0.03f, 0.55f)
    val bottomAlpha = (glassOpacity * 0.40f).coerceIn(0.01f, 0.30f)

    val fillBrush = Brush.verticalGradient(
        colors = listOf(
            baseTint.copy(alpha = topAlpha),
            baseTint.copy(alpha = bottomAlpha)
        )
    )

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = borderGlow.coerceIn(0.05f, 0.90f)),
            Color.White.copy(alpha = (borderGlow * 0.18f).coerceIn(0.02f, 0.35f)),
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
        content()
    }
}
