package com.example.ui.glass

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AtmosphereTheme
import com.example.ui.theme.LocalGlassPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Holds pre-rendered blurred + saturated backdrop bitmaps matching the exact screen canvas
 * so every Liquid Glass surface can sample true frosted refraction at 60/120fps on API 24+.
 */
@Immutable
data class GlassBackdropState(
    val sourceBitmap: ImageBitmap? = null,
    val blurred160: ImageBitmap? = null,
    val blurred180: ImageBitmap? = null,
    val isWideLayout: Boolean = false
)

val LocalGlassBackdrop = staticCompositionLocalOf { GlassBackdropState() }

/**
 * Loads either the user's custom gallery wallpaper or the bundled midnight botanical artwork,
 * and computes downsampled stack-blurred + saturation-boosted bitmaps for true backdrop refraction.
 */
@Composable
fun rememberGlassBackdrop(
    theme: AtmosphereTheme,
    customWallpaperPath: String?,
    isWideLayout: Boolean
): GlassBackdropState {
    val context = LocalContext.current
    var state by remember { mutableStateOf(GlassBackdropState(isWideLayout = isWideLayout)) }

    LaunchedEffect(theme, customWallpaperPath, isWideLayout) {
        val loaded = withContext(Dispatchers.Default) {
            val shouldUseImage = theme == AtmosphereTheme.MIDNIGHT || customWallpaperPath != null
            if (!shouldUseImage) {
                return@withContext GlassBackdropState(isWideLayout = isWideLayout)
            }
            val raw = loadWallpaperBitmap(context, customWallpaperPath)
                ?: return@withContext GlassBackdropState(isWideLayout = isWideLayout)

            // Downsample for fast, velvety smooth frosted glass blur
            val smallW = 160
            val smallH = max(1, (raw.height.toFloat() / raw.width.toFloat() * smallW).roundToInt())
            val small = Bitmap.createScaledBitmap(raw, smallW, smallH, true)

            val blurredBase = fastStackBlur(small, radius = 9)
            val sat160 = applySaturation(blurredBase, 1.60f)
            val sat180 = applySaturation(blurredBase, 1.80f)
            if (small !== raw && small !== blurredBase) small.recycle()
            if (blurredBase !== sat160 && blurredBase !== sat180) blurredBase.recycle()

            GlassBackdropState(
                sourceBitmap = raw.asImageBitmap(),
                blurred160 = sat160.asImageBitmap(),
                blurred180 = sat180.asImageBitmap(),
                isWideLayout = isWideLayout
            )
        }
        state = loaded
    }

    return state
}

private fun loadWallpaperBitmap(context: Context, customPath: String?): Bitmap? {
    return try {
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = if (!customPath.isNullOrBlank()) {
            BitmapFactory.decodeFile(customPath, opts)
        } else {
            BitmapFactory.decodeResource(context.resources, R.drawable.bg_midnight_floral, opts)
        } ?: return null

        // Clamp max dimension to keep GPU texture memory crisp and bounded
        val maxDim = 1600
        if (decoded.width > maxDim || decoded.height > maxDim) {
            val scale = min(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height)
            val w = max(1, (decoded.width * scale).roundToInt())
            val h = max(1, (decoded.height * scale).roundToInt())
            val scaled = Bitmap.createScaledBitmap(decoded, w, h, true)
            if (scaled !== decoded) decoded.recycle()
            scaled
        } else {
            decoded
        }
    } catch (_: Exception) {
        null
    }
}

private fun applySaturation(src: Bitmap, saturation: Float): Bitmap {
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val cm = ColorMatrix().apply { setSaturation(saturation) }
    paint.colorFilter = ColorMatrixColorFilter(cm)
    canvas.drawBitmap(src, 0f, 0f, paint)
    return out
}

/**
 * Lightweight 2-pass separable box blur for smooth Gaussian-like frosted glass on all API levels.
 */
private fun fastStackBlur(sentBitmap: Bitmap, radius: Int): Bitmap {
    val bitmap = sentBitmap.copy(Bitmap.Config.ARGB_8888, true)
    if (radius < 1) return bitmap

    val w = bitmap.width
    val h = bitmap.height
    val pix = IntArray(w * h)
    bitmap.getPixels(pix, 0, w, 0, 0, w, h)
    val tmp = IntArray(w * h)

    repeat(2) {
        // Horizontal pass
        for (y in 0 until h) {
            val rowOffset = y * w
            var rSum = 0
            var gSum = 0
            var bSum = 0
            val count = radius * 2 + 1
            for (k in -radius..radius) {
                val c = pix[rowOffset + k.coerceIn(0, w - 1)]
                rSum += (c shr 16) and 0xFF
                gSum += (c shr 8) and 0xFF
                bSum += c and 0xFF
            }
            for (x in 0 until w) {
                tmp[rowOffset + x] = (0xFF shl 24) or
                    ((rSum / count) shl 16) or
                    ((gSum / count) shl 8) or
                    (bSum / count)
                val outC = pix[rowOffset + (x - radius).coerceIn(0, w - 1)]
                val inC = pix[rowOffset + (x + radius + 1).coerceIn(0, w - 1)]
                rSum += ((inC shr 16) and 0xFF) - ((outC shr 16) and 0xFF)
                gSum += ((inC shr 8) and 0xFF) - ((outC shr 8) and 0xFF)
                bSum += (inC and 0xFF) - (outC and 0xFF)
            }
        }
        // Vertical pass
        for (x in 0 until w) {
            var rSum = 0
            var gSum = 0
            var bSum = 0
            val count = radius * 2 + 1
            for (k in -radius..radius) {
                val c = tmp[k.coerceIn(0, h - 1) * w + x]
                rSum += (c shr 16) and 0xFF
                gSum += (c shr 8) and 0xFF
                bSum += c and 0xFF
            }
            for (y in 0 until h) {
                pix[y * w + x] = (0xFF shl 24) or
                    ((rSum / count) shl 16) or
                    ((gSum / count) shl 8) or
                    (bSum / count)
                val outC = tmp[(y - radius).coerceIn(0, h - 1) * w + x]
                val inC = tmp[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                rSum += ((inC shr 16) and 0xFF) - ((outC shr 16) and 0xFF)
                gSum += ((inC shr 8) and 0xFF) - ((outC shr 8) and 0xFF)
                bSum += (inC and 0xFF) - (outC and 0xFF)
            }
        }
    }

    bitmap.setPixels(pix, 0, w, 0, 0, w, h)
    return bitmap
}

/**
 * Computes left-anchored ContentScale.Crop destination rect matching the wallpaper layering rules.
 */
fun computeLeftCropRect(
    imgW: Int,
    imgH: Int,
    canvasW: Float,
    canvasH: Float,
    extraScale: Float = 1f,
    centerHorizontally: Boolean = false
): Pair<IntOffset, IntSize> {
    if (imgW <= 0 || imgH <= 0 || canvasW <= 0f || canvasH <= 0f) {
        return IntOffset.Zero to IntSize(1, 1)
    }
    val scale = max(canvasW / imgW, canvasH / imgH) * extraScale
    val drawW = (imgW * scale).roundToInt()
    val drawH = (imgH * scale).roundToInt()
    val offsetX = if (centerHorizontally) ((canvasW - drawW) / 2f).roundToInt() else 0
    val offsetY = ((canvasH - drawH) / 2f).roundToInt()
    return IntOffset(offsetX, offsetY) to IntSize(drawW, drawH)
}

/**
 * Full-bleed edge-to-edge wallpaper & radial atmosphere canvas.
 * - Portrait/Phone: left-anchored crop + subtle horizontal scrim so left sapphire petals glow.
 * - Wide/Tablet (>= 1024dp): blurred ambient full-bleed copy behind a left-anchored crisp copy
 *   fading horizontally from 100% (0-50%) -> 42% (78%) -> 0% (100%).
 */
@Composable
fun AtmosphericWallpaperLayer(
    backdrop: GlassBackdropState,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 1024.dp || (maxWidth > maxHeight && maxWidth >= 840.dp)
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Solid base + radial atmospheric gradient fallback
            drawRect(color = palette.baseBackground)
            val radialRadius = max(size.width, size.height) * 0.92f
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to palette.radialCenter,
                        0.55f to palette.radialMid,
                        1.0f to palette.radialOuter
                    ),
                    center = Offset(size.width * 0.18f, size.height * 0.50f),
                    radius = radialRadius
                )
            )

            val crisp = backdrop.sourceBitmap
            val blurred = backdrop.blurred160
            if (crisp != null) {
                if (isWide) {
                    // Ambient blurred full-bleed duplicate (alpha 0.35, scale 1.10)
                    val ambient = blurred ?: crisp
                    val (ambOffset, ambSize) = computeLeftCropRect(
                        ambient.width, ambient.height, size.width, size.height,
                        extraScale = 1.10f, centerHorizontally = true
                    )
                    drawImage(
                        image = ambient,
                        dstOffset = ambOffset,
                        dstSize = ambSize,
                        alpha = 0.35f
                    )

                    // Left-anchored crisp copy fading out horizontally
                    val crispDrawW = size.width * 0.72f
                    val aspect = crisp.width.toFloat() / crisp.height.toFloat()
                    val scale = max(crispDrawW / crisp.width, size.height / crisp.height)
                    val drawW = (crisp.width * scale).roundToInt()
                    val drawH = (crisp.height * scale).roundToInt()
                    val offsetY = ((size.height - drawH) / 2f).roundToInt()
                    drawImage(
                        image = crisp,
                        dstOffset = IntOffset(0, offsetY),
                        dstSize = IntSize(drawW, drawH),
                        alpha = if (aspect > 0f) 1f else 1f
                    )

                    // Horizontal mask fade so crisp image dissolves smoothly into baseBackground
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.50f to Color.Transparent,
                                0.78f to palette.baseBackground.copy(alpha = 0.58f),
                                1.0f to palette.baseBackground.copy(alpha = 0.96f)
                            )
                        )
                    )
                } else {
                    // Phone / Portrait: left-anchored crop
                    val (offset, drawSize) = computeLeftCropRect(
                        crisp.width, crisp.height, size.width, size.height,
                        extraScale = 1f, centerHorizontally = false
                    )
                    drawImage(
                        image = crisp,
                        dstOffset = offset,
                        dstSize = drawSize,
                        alpha = if (palette.isLight) 0.32f else 1f
                    )

                    // Horizontal scrim gradient: transparent -> 15% -> 55% right edge
                    if (!palette.isLight) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.45f to palette.baseBackground.copy(alpha = 0.15f),
                                    1.0f to palette.baseBackground.copy(alpha = 0.55f)
                                )
                            )
                        )
                    } else {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to palette.baseBackground.copy(alpha = 0.30f),
                                    1.0f to palette.baseBackground.copy(alpha = 0.65f)
                                )
                            )
                        )
                    }
                }
            }
        }
    }
}
