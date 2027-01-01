package com.example.ui.glass

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassPalette
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class GlassVariant {
    PANEL,
    STRONG_BAR,
    SOFT_WELL,
    KEY,
    FN_KEY,
    OP_KEY,
    EQUALS,
    ACTIVE_PILL
}

/**
 * Applies authentic Liquid Glass optics:
 * 1. Viewport-aligned frosted + saturated blurred wallpaper backdrop refraction
 * 2. Translucent tinted smoked glass fill
 * 3. Diagonal inner sheen overlay (138° panels / 145° keys)
 * 4. Top specular inset glow & bottom inner shadow
 * 5. Asymmetric 1dp specular rim border (moonlit top-left, dim right, dark bottom)
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    variant: GlassVariant = GlassVariant.KEY,
    cornerRadiusDp: Dp = 24.dp,
    pressedProgress: Float = 0f,
    focused: Boolean = false,
    elevationDp: Dp = when (variant) {
        GlassVariant.PANEL, GlassVariant.STRONG_BAR -> 16.dp
        GlassVariant.EQUALS, GlassVariant.ACTIVE_PILL -> 10.dp
        GlassVariant.SOFT_WELL -> 0.dp
        else -> 6.dp
    },
    rootSizePx: IntSize = IntSize.Zero
): Modifier {
    val palette = LocalGlassPalette.current
    val backdrop = LocalGlassBackdrop.current
    val density = LocalDensity.current
    var positionInRoot by remember { mutableStateOf(Offset.Zero) }

    val baseFill = when (variant) {
        GlassVariant.PANEL -> palette.panelFill
        GlassVariant.STRONG_BAR -> palette.strongBarFill
        GlassVariant.SOFT_WELL -> palette.softWellFill
        GlassVariant.KEY -> lerpColor(palette.keyFill, palette.keyPressedFill, pressedProgress)
        GlassVariant.FN_KEY -> lerpColor(palette.fnKeyFill, palette.keyPressedFill, pressedProgress)
        GlassVariant.OP_KEY -> lerpColor(palette.opKeyFill, palette.keyPressedFill, pressedProgress)
        GlassVariant.EQUALS -> lerpColor(palette.equalsFill, palette.equalsPressedFill, pressedProgress)
        GlassVariant.ACTIVE_PILL -> palette.activePillFill
    }

    val sheenColors = when (variant) {
        GlassVariant.PANEL, GlassVariant.STRONG_BAR, GlassVariant.SOFT_WELL ->
            Triple(palette.panelSheenStart, palette.panelSheenMid, palette.panelSheenEnd)
        GlassVariant.EQUALS ->
            Triple(palette.equalsSheenStart, palette.equalsSheenMid, palette.equalsSheenEnd)
        else ->
            Triple(palette.keySheenStart, palette.keySheenMid, palette.keySheenEnd)
    }

    val sheenAngleDeg = when (variant) {
        GlassVariant.PANEL, GlassVariant.STRONG_BAR, GlassVariant.SOFT_WELL -> 138f
        else -> 145f
    }

    val rimTopLeft = when {
        focused -> palette.focusedBorder
        variant == GlassVariant.EQUALS -> palette.equalsRimTopLeft
        variant == GlassVariant.ACTIVE_PILL -> palette.activeRimTopLeft
        else -> palette.rimTopLeft
    }
    val rimRight = when (variant) {
        GlassVariant.EQUALS -> palette.equalsRimRight
        GlassVariant.ACTIVE_PILL -> palette.activeRimRight
        else -> palette.rimRight
    }
    val rimBottom = when (variant) {
        GlassVariant.EQUALS -> palette.equalsRimBottom
        GlassVariant.ACTIVE_PILL -> palette.activeRimBottom
        else -> palette.rimBottom
    }

    val shadowColor = when (variant) {
        GlassVariant.EQUALS -> palette.equalsAmbientGlow
        GlassVariant.ACTIVE_PILL -> palette.activePillOuterGlow
        else -> palette.outerShadow
    }

    val topGlow = when {
        variant == GlassVariant.EQUALS -> palette.equalsTopInset
        variant == GlassVariant.ACTIVE_PILL -> palette.activePillTopInset
        pressedProgress > 0.01f -> lerpColor(palette.topInsetGlow, palette.pressedTopInset, pressedProgress)
        else -> palette.topInsetGlow
    }

    val innerGlow = when {
        variant == GlassVariant.EQUALS -> palette.equalsInnerGlow
        variant == GlassVariant.ACTIVE_PILL -> palette.activePillInnerGlow
        pressedProgress > 0.01f -> palette.pressedInnerGlow.copy(alpha = palette.pressedInnerGlow.alpha * pressedProgress)
        else -> Color.Transparent
    }

    val blurImage = if (variant == GlassVariant.EQUALS) backdrop.blurred180 else backdrop.blurred160
    val strokePx = with(density) { 1.dp.toPx() }
    val radiusPx = with(density) { cornerRadiusDp.toPx() }

    val baseModifier = if (elevationDp > 0.dp) {
        this.shadow(
            elevation = elevationDp,
            shape = shape,
            ambientColor = shadowColor,
            spotColor = shadowColor,
            clip = false
        )
    } else this

    return baseModifier
        .onGloballyPositioned { coords ->
            positionInRoot = coords.positionInRoot()
        }
        .clip(shape)
        .drawWithContent {
            // 1. Real blurred wallpaper refraction slice aligned to screen coordinates
            if (blurImage != null && rootSizePx.width > 0 && rootSizePx.height > 0) {
                val (dstOffset, dstSize) = computeLeftCropRect(
                    imgW = blurImage.width,
                    imgH = blurImage.height,
                    canvasW = rootSizePx.width.toFloat(),
                    canvasH = rootSizePx.height.toFloat(),
                    extraScale = 1f,
                    centerHorizontally = backdrop.isWideLayout
                )
                translate(left = -positionInRoot.x, top = -positionInRoot.y) {
                    drawImage(
                        image = blurImage,
                        dstOffset = dstOffset,
                        dstSize = dstSize,
                        alpha = if (palette.isLight) 0.45f else 0.72f
                    )
                }
            }

            // 2. Smoked glass fill
            drawRect(color = baseFill)

            // 3. Inner diagonal sheen overlay
            val sheenBrush = angledLinearBrush(
                angleDeg = sheenAngleDeg,
                size = size,
                colorStops = arrayOf(
                    0.0f to sheenColors.first,
                    (if (variant == GlassVariant.EQUALS) 0.48f else 0.36f) to sheenColors.second,
                    1.0f to sheenColors.third
                )
            )
            drawRect(brush = sheenBrush)

            // 4. Inner ambient glow (equals / active pill / pressed)
            if (innerGlow.alpha > 0.005f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(innerGlow, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.42f),
                        radius = size.maxDimension * 0.75f
                    )
                )
            }

            // 5. Top inset highlight & bottom inset shadow
            val insetH = with(density) { 2.dp.toPx() }
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(topGlow, Color.Transparent),
                    startY = 0f,
                    endY = insetH * 2.5f
                ),
                size = Size(size.width, insetH * 2.5f)
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, palette.bottomInsetShadow),
                    startY = (size.height - insetH * 3f).coerceAtLeast(0f),
                    endY = size.height
                ),
                topLeft = Offset(0f, (size.height - insetH * 3f).coerceAtLeast(0f)),
                size = Size(size.width, insetH * 3f)
            )

            // Draw key/panel child content cleanly above glass refraction & sheen
            drawContent()

            // 6. Asymmetric 1dp specular rim border
            drawAsymmetricSpecularRim(
                cornerRadiusPx = radiusPx.coerceAtMost(size.minDimension / 2f),
                strokePx = strokePx,
                topLeftColor = rimTopLeft,
                rightColor = rimRight,
                bottomColor = rimBottom
            )
        }
}

private fun DrawScope.drawAsymmetricSpecularRim(
    cornerRadiusPx: Float,
    strokePx: Float,
    topLeftColor: Color,
    rightColor: Color,
    bottomColor: Color
) {
    val half = strokePx / 2f
    val rect = Rect(half, half, size.width - half, size.height - half)
    val rr = RoundRect(rect, CornerRadius(cornerRadiusPx, cornerRadiusPx))
    val path = Path().apply { addRoundRect(rr) }

    // Diagonal sweep approximating crisp top+left rim, subtle right rim, dark bottom rim
    val rimBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to topLeftColor,
            0.42f to topLeftColor.copy(alpha = topLeftColor.alpha * 0.72f),
            0.68f to rightColor,
            1.0f to bottomColor
        ),
        start = Offset(0f, 0f),
        end = Offset(size.width, size.height)
    )
    drawPath(
        path = path,
        brush = rimBrush,
        style = Stroke(width = strokePx)
    )

    // Extra crisp top hairline catchlight
    clipPath(path) {
        drawLine(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to topLeftColor,
                    0.7f to topLeftColor.copy(alpha = topLeftColor.alpha * 0.45f),
                    1.0f to Color.Transparent
                )
            ),
            start = Offset(cornerRadiusPx * 0.4f, half),
            end = Offset(size.width - cornerRadiusPx * 0.4f, half),
            strokeWidth = strokePx
        )
    }
}

private fun angledLinearBrush(
    angleDeg: Float,
    size: Size,
    colorStops: Array<Pair<Float, Color>>
): Brush {
    val rad = Math.toRadians(angleDeg.toDouble())
    val dx = cos(rad).toFloat()
    val dy = sin(rad).toFloat()
    val cx = size.width / 2f
    val cy = size.height / 2f
    val halfDiag = (size.width + size.height) * 0.35f
    return Brush.linearGradient(
        colorStops = colorStops,
        start = Offset(cx - dx * halfDiag, cy - dy * halfDiag),
        end = Offset(cx + dx * halfDiag, cy + dy * halfDiag)
    )
}

private fun lerpColor(start: Color, stop: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (stop.red - start.red) * t,
        green = start.green + (stop.green - start.green) * t,
        blue = start.blue + (stop.blue - start.blue) * t,
        alpha = start.alpha + (stop.alpha - start.alpha) * t
    )
}
