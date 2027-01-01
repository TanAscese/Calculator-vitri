package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.glass.GlassVariant
import com.example.ui.glass.liquidGlass
import com.example.ui.theme.LocalGlassPalette

private val PressEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * Interactive Liquid Glass key with:
 * - scale down to 0.94f over 110ms
 * - crossfade sapphire glow over 140ms
 * - clipped ripple
 * - hardware keyboard flash support
 */
@Composable
fun GlassKeyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: GlassVariant = GlassVariant.KEY,
    cornerRadiusDp: Dp = 24.dp,
    shape: Shape = RoundedCornerShape(cornerRadiusDp),
    enabled: Boolean = true,
    externalPressed: Boolean = false,
    rootSizePx: IntSize = IntSize.Zero,
    contentDescriptionText: String? = null,
    testTag: String? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val activePressed = (isPressed || externalPressed) && enabled

    val scale by animateFloatAsState(
        targetValue = if (activePressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 110, easing = PressEasing),
        label = "key_scale"
    )
    val glowProgress by animateFloatAsState(
        targetValue = if (activePressed) 1f else 0f,
        animationSpec = tween(durationMillis = 140, easing = PressEasing),
        label = "key_glow"
    )

    val rippleColor = if (variant == GlassVariant.EQUALS) palette.equalsText else palette.accent

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.30f
            }
            .liquidGlass(
                shape = shape,
                variant = variant,
                cornerRadiusDp = cornerRadiusDp,
                pressedProgress = glowProgress,
                rootSizePx = rootSizePx
            )
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = rippleColor.copy(alpha = 0.25f)),
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                role = Role.Button
                if (contentDescriptionText != null) contentDescription = contentDescriptionText
            }
            .let { if (testTag != null) it.testTag(testTag) else it },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Custom collapsed Scientific Expand icon (24x24 stroke vector):
 * - rounded square bottom-left (x=4, y=10, w=9, h=10, rx=2)
 * - diagonal expand arrow top-right (M13 6h5v5, M18 6l-5 5)
 * - faint corner bracket top-left at 0.65f alpha
 */
@Composable
fun ScientificExpandVectorIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val stroke = Stroke(width = 1.9f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Bottom-left rounded square (x=4, y=10, w=9, h=10, rx=2)
        drawRoundRect(
            color = tint,
            topLeft = Offset(4f * sx, 10f * sy),
            size = Size(9f * sx, 10f * sy),
            cornerRadius = CornerRadius(2f * sx, 2f * sy),
            style = stroke
        )

        // Diagonal expand arrow pointing top-right
        val arrowHead = Path().apply {
            moveTo(13f * sx, 6f * sy)
            lineTo(18f * sx, 6f * sy)
            lineTo(18f * sx, 11f * sy)
        }
        drawPath(arrowHead, color = tint, style = stroke)
        drawLine(
            color = tint,
            start = Offset(18f * sx, 6f * sy),
            end = Offset(13f * sx, 11f * sy),
            strokeWidth = 1.9f * sx,
            cap = StrokeCap.Round
        )

        // Faint top-left corner bracket (alpha 0.65f)
        val bracket = Path().apply {
            moveTo(11f * sx, 6f * sy)
            lineTo(11f * sx, 5f * sy)
            quadraticTo(11f * sx, 4f * sy, 10f * sx, 4f * sy)
            lineTo(5f * sx, 4f * sy)
            quadraticTo(4f * sx, 4f * sy, 4f * sx, 5f * sy)
            lineTo(4f * sx, 8f * sy)
        }
        drawPath(bracket, color = tint.copy(alpha = 0.65f), style = stroke)
    }
}

/**
 * Custom crisp stroke operator icons matching the exact stroke weights specified.
 */
@Composable
fun OperatorGlyph(
    symbol: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val sizeDp = when (symbol) {
        "%" -> 20.dp
        else -> 28.dp
    }
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        when (symbol) {
            "÷" -> {
                val sw = 1.9.dp.toPx()
                drawLine(tint, Offset(w * 0.20f, cy), Offset(w * 0.80f, cy), sw, StrokeCap.Round)
                drawCircle(tint, radius = 2.0.dp.toPx(), center = Offset(cx, h * 0.25f))
                drawCircle(tint, radius = 2.0.dp.toPx(), center = Offset(cx, h * 0.75f))
            }
            "×" -> {
                val sw = 1.9.dp.toPx()
                val pad = w * 0.25f
                drawLine(tint, Offset(pad, pad), Offset(w - pad, h - pad), sw, StrokeCap.Round)
                drawLine(tint, Offset(w - pad, pad), Offset(pad, h - pad), sw, StrokeCap.Round)
            }
            "−" -> {
                val sw = 1.9.dp.toPx()
                drawLine(tint, Offset(w * 0.22f, cy), Offset(w * 0.78f, cy), sw, StrokeCap.Round)
            }
            "+" -> {
                val sw = 1.9.dp.toPx()
                val pad = w * 0.22f
                drawLine(tint, Offset(pad, cy), Offset(w - pad, cy), sw, StrokeCap.Round)
                drawLine(tint, Offset(cx, pad), Offset(cx, h - pad), sw, StrokeCap.Round)
            }
            "=" -> {
                val sw = 2.4.dp.toPx()
                val gap = h * 0.14f
                drawLine(tint, Offset(w * 0.20f, cy - gap), Offset(w * 0.80f, cy - gap), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.20f, cy + gap), Offset(w * 0.80f, cy + gap), sw, StrokeCap.Round)
            }
            "%" -> {
                val sw = 2.0.dp.toPx()
                drawLine(tint, Offset(w * 0.22f, h * 0.78f), Offset(w * 0.78f, h * 0.22f), sw, StrokeCap.Round)
                drawCircle(tint, radius = w * 0.14f, center = Offset(w * 0.28f, h * 0.28f), style = Stroke(sw))
                drawCircle(tint, radius = w * 0.14f, center = Offset(w * 0.72f, h * 0.72f), style = Stroke(sw))
            }
        }
    }
}

/**
 * Custom 44×24dp Liquid Glass pill toggle switch with sliding 20dp thumb.
 */
@Composable
fun GlassToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val palette = LocalGlassPalette.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.accent.copy(alpha = 0.48f) else palette.softWellFill,
        animationSpec = tween(180),
        label = "switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(180, easing = PressEasing),
        label = "switch_thumb"
    )
    val borderColor = if (checked) palette.activeRimTopLeft else palette.rimTopLeft

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            )
            .let { if (testTag != null) it.testTag(testTag) else it },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(50))
                .background(trackColor)
                .border(1.dp, borderColor, RoundedCornerShape(50)),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = 2.dp + thumbOffset)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (checked) Color.White else palette.textPrimary.copy(alpha = 0.85f))
            )
        }
    }
}
