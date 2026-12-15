package com.example.ui.components

import android.graphics.Color as AndroidColor
import android.os.Build
import android.view.WindowManager
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.ui.theme.LocalFuturisticPalette
import kotlin.math.roundToInt

/**
 * Removes Android Dialog's default dark dim scrim and enforces transparent full-brightness
 * status/navigation bars + wide color gamut so full-screen dialogs render at 100% vivid brightness in APKs.
 */
@Composable
fun ConfigureFullBrightnessDialogWindow(isDarkMode: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, isDarkMode) {
        val window = (view.parent as? DialogWindowProvider)?.window
        if (window != null) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            window.setDimAmount(0f)
            @Suppress("DEPRECATION")
            window.statusBarColor = AndroidColor.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor = AndroidColor.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
                window.isStatusBarContrastEnforced = false
            }
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDarkMode
            controller.isAppearanceLightNavigationBars = !isDarkMode
        }
        onDispose {}
    }
}

/**
 * Renders 3D neon artwork with hardware BlendMode.Screen in Night Mode so dark JPEG backgrounds
 * become 100% optically transparent and ONLY the bright luminous neon 3D artwork glows over the glass.
 */
@Composable
fun ScreenBlendedNeonArtwork(
    @DrawableRes drawableRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    boostBrightness: Float = 1.14f,
    dayModeAlpha: Float = 0.92f,
    cropSquareCenter: Boolean = true
) {
    val palette = LocalFuturisticPalette.current
    if (!palette.isDark) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.graphicsLayer { alpha = dayModeAlpha }
        )
        return
    }

    val resources = LocalContext.current.resources
    val bitmap by produceState<ImageBitmap?>(initialValue = null, drawableRes, resources) {
        value = withContext(Dispatchers.IO) {
            runCatching { ImageBitmap.imageResource(res = resources, id = drawableRes) }.getOrNull()
        }
    }
    val vividFilter = remember(boostBrightness) {
        // Slight contrast/brightness curve pushes near-black pixels to pure 0 (100% invisible under Screen)
        // while boosting bright cyan/gold/white neon highlights for real OLED/LCD brilliance.
        val c = boostBrightness
        val offset = -14f
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, offset,
                    0f, c, 0f, 0f, offset,
                    0f, 0f, c, 0f, offset,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    Canvas(modifier = modifier) {
        val loadedBitmap = bitmap ?: return@Canvas
        val dstW = size.width.roundToInt().coerceAtLeast(1)
        val dstH = size.height.roundToInt().coerceAtLeast(1)
        val srcW = loadedBitmap.width
        val srcH = loadedBitmap.height
        val targetAspect = dstW.toFloat() / dstH.toFloat()
        val srcAspect = srcW.toFloat() / srcH.toFloat()

        val (cropX, cropY, cropW, cropH) = if (cropSquareCenter && srcAspect > targetAspect) {
            val w = (srcH * targetAspect).roundToInt().coerceIn(1, srcW)
            listOf((srcW - w) / 2, 0, w, srcH)
        } else if (cropSquareCenter && srcAspect < targetAspect) {
            val h = (srcW / targetAspect).roundToInt().coerceIn(1, srcH)
            listOf(0, (srcH - h) / 2, srcW, h)
        } else {
            listOf(0, 0, srcW, srcH)
        }

        drawImage(
            image = loadedBitmap,
            srcOffset = IntOffset(cropX, cropY),
            srcSize = IntSize(cropW, cropH),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(dstW, dstH),
            colorFilter = vividFilter,
            blendMode = BlendMode.Screen
        )
    }
}

/**
 * Hardware-accelerated multi-pass GPU neon glow without expensive BlurMaskFilter offscreen buffers.
 * Renders outer bloom + inner core halo directly on the GPU for 60-120fps scrolling performance.
 */
internal fun DrawScope.drawMultiPassNeonGlow(
    primaryColor: Color,
    secondaryColor: Color,
    cornerRadiusPx: Float,
    intensity: Float = 1f
) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return

    val safeIntensity = intensity.coerceIn(0.15f, 1.5f)
    val outerSpread = (3.5.dp.toPx() * safeIntensity).coerceAtLeast(1.5f)
    val midSpread = (1.5.dp.toPx() * safeIntensity).coerceAtLeast(1f)
    val brush = Brush.linearGradient(
        colors = listOf(primaryColor, secondaryColor, primaryColor),
        start = Offset.Zero,
        end = Offset(w, h)
    )

    // Pass 1: Wide soft outer optical bloom
    drawRoundRect(
        brush = brush,
        topLeft = Offset(-outerSpread, -outerSpread),
        size = Size(w + outerSpread * 2f, h + outerSpread * 2f),
        cornerRadius = CornerRadius(cornerRadiusPx + outerSpread),
        style = Stroke(width = (7.dp.toPx() * safeIntensity).coerceAtLeast(2f)),
        alpha = (0.14f * safeIntensity).coerceIn(0.03f, 0.28f)
    )

    // Pass 2: Medium halo
    drawRoundRect(
        brush = brush,
        topLeft = Offset(-midSpread, -midSpread),
        size = Size(w + midSpread * 2f, h + midSpread * 2f),
        cornerRadius = CornerRadius(cornerRadiusPx + midSpread),
        style = Stroke(width = (3.4.dp.toPx() * safeIntensity).coerceAtLeast(1.5f)),
        alpha = (0.28f * safeIntensity).coerceIn(0.05f, 0.45f)
    )
}

/**
 * Hardware-accelerated circular radial neon bloom for orbs and glowing icon badges.
 */
internal fun DrawScope.drawGaussianNeonCircle(
    color: Color,
    radiusPx: Float,
    center: Offset = Offset(size.width / 2f, size.height / 2f),
    blurRadiusDp: Dp = 10.dp,
    alpha: Float = 0.85f
) {
    if (radiusPx <= 1f) return
    val bloomRadius = radiusPx + blurRadiusDp.toPx() * 0.95f
    val clampedAlpha = alpha.coerceIn(0f, 1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = clampedAlpha * 0.72f),
                color.copy(alpha = clampedAlpha * 0.28f),
                Color.Transparent
            ),
            center = center,
            radius = bloomRadius
        ),
        radius = bloomRadius,
        center = center
    )
}

/**
 * Hardware-accelerated neon light beam for cyberpunk diagonal background rays.
 */
internal fun DrawScope.drawGaussianNeonLine(
    start: Offset,
    end: Offset,
    color: Color,
    alphaScale: Float = 1f,
    coreWidthDp: Dp = 2.6.dp
) {
    val safeAlpha = alphaScale.coerceIn(0f, 1.2f)
    val glowBrush = Brush.linearGradient(
        colors = listOf(
            Color.Transparent,
            color.copy(alpha = (0.22f * safeAlpha).coerceIn(0f, 1f)),
            color.copy(alpha = (0.22f * safeAlpha).coerceIn(0f, 1f)),
            Color.Transparent
        ),
        start = start,
        end = end
    )
    val midBrush = Brush.linearGradient(
        colors = listOf(
            Color.Transparent,
            color.copy(alpha = (0.48f * safeAlpha).coerceIn(0f, 1f)),
            Color.Transparent
        ),
        start = start,
        end = end
    )
    val coreBrush = Brush.linearGradient(
        colors = listOf(
            Color.Transparent,
            Color.White.copy(alpha = (0.85f * safeAlpha).coerceIn(0f, 1f)),
            Color.Transparent
        ),
        start = start,
        end = end
    )
    drawLine(brush = glowBrush, start = start, end = end, strokeWidth = 18.dp.toPx(), cap = StrokeCap.Round)
    drawLine(brush = midBrush, start = start, end = end, strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
    drawLine(brush = coreBrush, start = start, end = end, strokeWidth = coreWidthDp.toPx(), cap = StrokeCap.Round)
}

/**
 * 3D Glossy Isometric Cube matching Quick Select Product & Qty icons in Screenshot 1.
 */
@Composable
fun IsometricCube3dIcon(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    val palette = LocalFuturisticPalette.current
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val topY = h * 0.08f
        val midY = h * 0.36f
        val centerY = h * 0.50f
        val botY = h * 0.92f
        val leftX = w * 0.10f
        val rightX = w * 0.90f

        if (palette.isDark) {
            drawGaussianNeonCircle(
                color = palette.glowPrimary,
                radiusPx = w * 0.36f,
                blurRadiusDp = 6.dp,
                alpha = 0.65f
            )
        }

        // Top bright white-ice facet
        val topFace = Path().apply {
            moveTo(cx, topY)
            lineTo(rightX, midY)
            lineTo(cx, centerY)
            lineTo(leftX, midY)
            close()
        }
        drawPath(
            path = topFace,
            brush = Brush.linearGradient(
                listOf(Color.White, Color(0xFFD6F5FF))
            )
        )

        // Left sky-cyan facet
        val leftFace = Path().apply {
            moveTo(leftX, midY)
            lineTo(cx, centerY)
            lineTo(cx, botY)
            lineTo(leftX, h * 0.72f)
            close()
        }
        drawPath(
            path = leftFace,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF93E5FF), Color(0xFF2563EB))
            )
        )

        // Right deeper royal-indigo facet
        val rightFace = Path().apply {
            moveTo(cx, centerY)
            lineTo(rightX, midY)
            lineTo(rightX, h * 0.72f)
            lineTo(cx, botY)
            close()
        }
        drawPath(
            path = rightFace,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF4CC9FF), Color(0xFF1D4ED8))
            )
        )

        // Crisp glowing edges
        drawPath(topFace, Color.White, style = Stroke(width = 1.1.dp.toPx()))
        drawPath(leftFace, Color(0xFFB3E5FC), style = Stroke(width = 0.95.dp.toPx()))
        drawPath(rightFace, Color(0xFF7DD3FC), style = Stroke(width = 0.95.dp.toPx()))
    }
}

/**
 * Circular glossy neon purple-magenta 3D orb with glowing multi-point stars (for ADD PRODUCT ITEM).
 */
@Composable
fun SparkleCluster3dOrb(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val palette = LocalFuturisticPalette.current
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(r, r)

        // True Gaussian neon purple-magenta aura
        drawGaussianNeonCircle(
            color = palette.glowMagenta,
            radiusPx = r * 0.95f,
            center = c,
            blurRadiusDp = 10.dp,
            alpha = 0.85f
        )

        // Glossy 3D orb body
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFF066FF), Color(0xFF9333EA), Color(0xFF4C1D95)),
                center = Offset(r * 0.72f, r * 0.62f),
                radius = r * 1.15f
            ),
            radius = r * 0.96f,
            center = c
        )

        // Bright pure-white & lavender glass rim
        drawCircle(
            brush = Brush.linearGradient(
                listOf(Color.White, Color(0xFFF5D0FE), palette.glowPrimary, Color(0xFFE879F9))
            ),
            radius = r * 0.94f,
            center = c,
            style = Stroke(width = 1.9.dp.toPx())
        )

        // Glossy top crescent highlight
        drawOval(
            brush = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.68f), Color.Transparent)
            ),
            topLeft = Offset(r * 0.26f, r * 0.12f),
            size = Size(r * 1.48f, r * 0.74f)
        )

        // Draw 3 crisp pure-white 4-point stars
        drawFourPointStar(Offset(r * 1.18f, r * 0.72f), r * 0.46f)
        drawFourPointStar(Offset(r * 0.64f, r * 0.62f), r * 0.30f)
        drawFourPointStar(Offset(r * 0.88f, r * 1.28f), r * 0.25f)
    }
}

private fun DrawScope.drawFourPointStar(center: Offset, radius: Float) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path, Color.White)
}

/**
 * Volumetric 3D Glossy Weather Icon (Blue-white glowing cloud + cyan raindrops / golden sun / storm)
 * matching Screenshot 1's Telemetry Card weather graphic.
 */
@Composable
fun Weather3dGlossyIcon(
    weatherCode: Int,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp
) {
    val palette = LocalFuturisticPalette.current
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val glowColor = when (weatherCode) {
            0 -> if (isDay) Color(0xFFFFD84A) else Color(0xFF60A5FA)
            95, 96, 99 -> Color(0xFFFFC107)
            else -> palette.glowPrimary
        }
        drawGaussianNeonCircle(
            color = glowColor,
            radiusPx = w * 0.36f,
            center = Offset(w * 0.5f, h * 0.44f),
            blurRadiusDp = 9.dp,
            alpha = 0.72f
        )

        if (weatherCode == 0 && isDay) {
            val c = Offset(w * 0.5f, h * 0.5f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFFBE0), Color(0xFFFFD43B), Color(0xFFF97316)),
                    center = Offset(w * 0.42f, h * 0.40f),
                    radius = w * 0.34f
                ),
                radius = w * 0.30f,
                center = c
            )
            for (i in 0 until 8) {
                val angle = i * (Math.PI / 4.0)
                val sx = c.x + (kotlin.math.cos(angle) * w * 0.35f).toFloat()
                val sy = c.y + (kotlin.math.sin(angle) * w * 0.35f).toFloat()
                val ex = c.x + (kotlin.math.cos(angle) * w * 0.47f).toFloat()
                val ey = c.y + (kotlin.math.sin(angle) * w * 0.47f).toFloat()
                drawLine(Color(0xFFFFEB80), Offset(sx, sy), Offset(ex, ey), strokeWidth = 2.8.dp.toPx(), cap = StrokeCap.Round)
            }
        } else {
            val cloudBrush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFF7AE8FF), Color(0xFF2563EB))
            )
            drawCircle(brush = cloudBrush, radius = w * 0.23f, center = Offset(w * 0.34f, h * 0.38f))
            drawCircle(brush = cloudBrush, radius = w * 0.28f, center = Offset(w * 0.54f, h * 0.29f))
            drawCircle(brush = cloudBrush, radius = w * 0.21f, center = Offset(w * 0.72f, h * 0.42f))
            drawRoundRect(
                brush = cloudBrush,
                topLeft = Offset(w * 0.15f, h * 0.34f),
                size = Size(w * 0.74f, h * 0.29f),
                cornerRadius = CornerRadius(h * 0.16f)
            )
            // Bright glossy specular dome highlight on cloud top
            drawOval(
                brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.95f), Color.Transparent)),
                topLeft = Offset(w * 0.34f, h * 0.08f),
                size = Size(w * 0.38f, h * 0.20f)
            )

            val isRain = weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99) || weatherCode !in listOf(0, 1, 2, 3, 45, 48, 66, 67, 71, 73, 75)
            if (isRain) {
                val drops = listOf(
                    Offset(w * 0.28f, h * 0.73f),
                    Offset(w * 0.48f, h * 0.75f),
                    Offset(w * 0.68f, h * 0.73f),
                    Offset(w * 0.38f, h * 0.89f),
                    Offset(w * 0.58f, h * 0.89f)
                )
                drops.forEach { d ->
                    val dropPath = Path().apply {
                        moveTo(d.x, d.y - h * 0.085f)
                        lineTo(d.x + w * 0.06f, d.y + h * 0.03f)
                        lineTo(d.x, d.y + h * 0.075f)
                        lineTo(d.x - w * 0.06f, d.y + h * 0.03f)
                        close()
                    }
                    drawPath(
                        path = dropPath,
                        brush = Brush.verticalGradient(listOf(Color.White, Color(0xFF18FFFF), Color(0xFF0284C7)))
                    )
                }
            }
            if (weatherCode in listOf(95, 96, 99)) {
                val bolt = Path().apply {
                    moveTo(w * 0.55f, h * 0.54f)
                    lineTo(w * 0.44f, h * 0.74f)
                    lineTo(w * 0.53f, h * 0.74f)
                    lineTo(w * 0.46f, h * 0.94f)
                    lineTo(w * 0.64f, h * 0.68f)
                    lineTo(w * 0.54f, h * 0.68f)
                    close()
                }
                drawPath(bolt, Color(0xFFFFD84A))
            }
        }
    }
}

/**
 * Square glossy 3D neon glass icon tile matching the glowing icons beside form fields in Screenshot 1.
 */
@Composable
fun NeonGlossyIconTile(
    icon: ImageVector,
    contentDescription: String?,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 24.dp,
    filledNeonBody: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalFuturisticPalette.current
    val shape = remember(14.dp) { RoundedCornerShape(14.dp) }

    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                if (palette.isDark) {
                    drawMultiPassNeonGlow(
                        primaryColor = accentColor,
                        secondaryColor = if (filledNeonBody) Color(0xFFFF66FF) else palette.glowPrimary,
                        cornerRadiusPx = 14.dp.toPx(),
                        intensity = (if (filledNeonBody) 1.35f else 1.0f) * palette.glowStrength
                    )
                }
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (palette.isDark) {
                        if (filledNeonBody) {
                            listOf(
                                Color(0xFFF055FF),
                                Color(0xFF9333EA),
                                Color(0xFFD946EF)
                            )
                        } else {
                            listOf(
                                accentColor.copy(alpha = 0.62f),
                                Color(0xEB0B215C),
                                accentColor.copy(alpha = 0.42f)
                            )
                        }
                    } else {
                        listOf(palette.glassCardTop, accentColor.copy(alpha = 0.18f))
                    }
                )
            )
            .border(
                width = if (filledNeonBody) 1.9.dp else 1.6.dp,
                brush = Brush.linearGradient(
                    listOf(
                        palette.whiteTint.copy(alpha = palette.borderWhiteAlpha),
                        accentColor,
                        palette.whiteTint.copy(alpha = palette.borderWhiteAlpha * 0.8f)
                    )
                ),
                shape = shape
            )
            .drawWithContent {
                drawContent()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            palette.whiteTint.copy(alpha = (if (filledNeonBody) 0.42f else 0.34f) * palette.sheenAlphaScale),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset(3f, 2f),
                    size = Size(this.size.width - 6f, this.size.height * 0.45f),
                    cornerRadius = CornerRadius(11.dp.toPx())
                )
            }
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (palette.isDark) palette.whiteTint else accentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Glossy 3D neon pill chip used for Quick Select Product and Colour/Size presets.
 */
@Composable
fun NeonGlossyChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showCheckmark: Boolean = false,
    accentColor: Color? = null,
    cornerRadius: Dp = 14.dp,
    horizontalPadding: Dp = 13.dp,
    verticalPadding: Dp = 7.dp,
    fontSize: TextUnit = 12.5.sp,
    minHeight: Dp = 36.dp
) {
    val palette = LocalFuturisticPalette.current
    val accent = accentColor ?: palette.glowPrimary
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .drawBehind {
                if (palette.isDark) {
                    drawMultiPassNeonGlow(
                        primaryColor = if (selected) accent else palette.glowBlue,
                        secondaryColor = if (selected) palette.whiteTint else accent,
                        cornerRadiusPx = cornerRadius.toPx(),
                        intensity = (if (selected) 1.35f else 0.55f) * palette.glowStrength
                    )
                }
            }
            .clip(shape)
            .background(
                if (selected) {
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF38C9E8),
                            Color(0xFF008CE0),
                            Color(0xFF1BB8D8)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        if (palette.isDark) {
                            listOf(Color(0xEB103078), Color(0xF2051234), Color(0xEB0C2562))
                        } else {
                            listOf(palette.glassCardTop, palette.glassCardBottom)
                        }
                    )
                }
            )
            .border(
                width = if (selected) 1.8.dp else 1.3.dp,
                brush = Brush.linearGradient(
                    if (selected) {
                        listOf(palette.whiteTint.copy(alpha = palette.borderWhiteAlpha), accent, palette.whiteTint.copy(alpha = palette.borderWhiteAlpha))
                    } else {
                        listOf(palette.whiteTint.copy(alpha = 0.52f * palette.borderWhiteAlpha), accent.copy(alpha = 0.85f), palette.glowBlue.copy(alpha = 0.78f))
                    }
                ),
                shape = shape
            )
            .drawWithContent {
                drawContent()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            palette.whiteTint.copy(alpha = (if (selected) 0.36f else 0.22f) * palette.sheenAlphaScale),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset(3f, 1.5f),
                    size = Size(this.size.width - 6f, this.size.height * 0.44f),
                    cornerRadius = CornerRadius(cornerRadius.toPx())
                )
            }
            .clickable { onClick() }
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (selected && showCheckmark) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = palette.whiteTint,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                color = if (selected || palette.isDark) palette.whiteTint else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                fontSize = fontSize,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Recessed dark glass input pill with glowing Gaussian electric cyan border and bottom specular flare.
 */
@Composable
fun NeonRecessedInputPill(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 3,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    accentColor: Color? = null,
    showDropdownChevron: Boolean = false,
    horizontalPadding: Dp = 11.dp,
    minHeight: Dp = 44.dp,
    fontSize: TextUnit = 14.5.sp,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalFuturisticPalette.current
    val accent = accentColor ?: palette.glowPrimary
    val shape = remember { RoundedCornerShape(13.dp) }

    val textStyle = TextStyle(
        color = if (palette.isDark) palette.whiteTint else MaterialTheme.colorScheme.onSurface,
        fontSize = fontSize,
        fontWeight = FontWeight.Bold
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .drawBehind {
                if (palette.isDark) {
                    drawMultiPassNeonGlow(
                        primaryColor = accent,
                        secondaryColor = palette.glowBlue,
                        cornerRadiusPx = 13.dp.toPx(),
                        intensity = 0.72f * palette.glowStrength
                    )
                }
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (palette.isDark) {
                        listOf(Color(0xF5030D29), Color(0xF5071847), Color(0xF0051238))
                    } else {
                        listOf(palette.glassCardTop, palette.recessedWell)
                    }
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    listOf(
                        palette.whiteTint.copy(alpha = palette.borderWhiteAlpha * 0.85f),
                        accent,
                        palette.glowBlue,
                        accent
                    )
                ),
                shape = shape
            )
            .drawWithContent {
                drawContent()
                if (palette.isDark) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                palette.whiteTint.copy(alpha = palette.sheenAlphaScale),
                                accent,
                                palette.whiteTint.copy(alpha = palette.sheenAlphaScale),
                                Color.Transparent
                            )
                        ),
                        start = Offset(size.width * 0.12f, size.height - 1.dp.toPx()),
                        end = Offset(size.width * 0.88f, size.height - 1.dp.toPx()),
                        strokeWidth = 1.8.dp.toPx()
                    )
                }
            }
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = horizontalPadding, vertical = 9.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        color = palette.subtleText.copy(alpha = 0.78f),
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (readOnly) {
                    Text(
                        text = value,
                        style = textStyle,
                        maxLines = maxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = singleLine,
                        maxLines = maxLines,
                        textStyle = textStyle,
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = keyboardOptions,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (showDropdownChevron) {
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (palette.isDark) Color.White else accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Full luminous electric-blue liquid-glass capsule field matching every row of the Company Settings screenshot.
 */
@Composable
fun NeonSettingsCapsuleField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    inputModifier: Modifier = Modifier,
    iconTint: Color? = null,
    placeholder: String = "",
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 3,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    compact: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val palette = LocalFuturisticPalette.current
    val resolvedIconAccent = iconTint ?: palette.glowPrimary
    val outerShape = remember { RoundedCornerShape(20.dp) }

    Box(
        modifier = modifier
            .drawBehind {
                if (palette.isDark) {
                    drawMultiPassNeonGlow(
                        primaryColor = palette.glowPrimary,
                        secondaryColor = palette.glowBlue,
                        cornerRadiusPx = 20.dp.toPx(),
                        intensity = 0.92f * palette.glowStrength
                    )
                }
            }
            .clip(outerShape)
            .background(
                Brush.verticalGradient(
                    if (palette.isDark) {
                        listOf(
                            Color(0xEB154DB4),
                            Color(0xF0081E5A),
                            Color(0xEB0E3894)
                        )
                    } else {
                        listOf(palette.glassCardTop, palette.glassCardBottom)
                    }
                )
            )
            .border(
                width = 1.6.dp,
                brush = Brush.linearGradient(
                    listOf(
                        palette.whiteTint.copy(alpha = palette.borderWhiteAlpha),
                        palette.glowPrimary,
                        palette.whiteTint.copy(alpha = palette.borderWhiteAlpha * 0.85f),
                        palette.glowBlue,
                        palette.glowPrimary
                    )
                ),
                shape = outerShape
            )
            .drawWithContent {
                drawContent()
                // Soft glossy top glass highlight sheen modulated by light balance
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            palette.whiteTint.copy(alpha = (if (palette.isDark) 0.34f else 0.44f) * palette.sheenAlphaScale),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset(5.dp.toPx(), 1.5.dp.toPx()),
                    size = Size(size.width - 10.dp.toPx(), size.height * 0.34f),
                    cornerRadius = CornerRadius(17.dp.toPx())
                )
                if (palette.isDark) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                palette.glowPrimary,
                                palette.whiteTint.copy(alpha = palette.sheenAlphaScale),
                                palette.glowPrimary,
                                Color.Transparent
                            )
                        ),
                        start = Offset(size.width * 0.14f, size.height - 1.dp.toPx()),
                        end = Offset(size.width * 0.86f, size.height - 1.dp.toPx()),
                        strokeWidth = 1.6.dp.toPx()
                    )
                }
            }
            .padding(horizontal = if (compact) 10.dp else 13.dp, vertical = if (compact) 9.dp else 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 38.dp else 44.dp)
                    .drawBehind {
                        if (palette.isDark) {
                            drawGaussianNeonCircle(
                                color = resolvedIconAccent,
                                radiusPx = size.minDimension * 0.42f,
                                blurRadiusDp = 9.dp,
                                alpha = 0.82f * palette.glowStrength
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (palette.isDark) palette.whiteTint else resolvedIconAccent,
                    modifier = Modifier.size(if (compact) 26.dp else 31.dp)
                )
            }

            Spacer(modifier = Modifier.width(if (compact) 8.dp else 10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    color = if (palette.isDark) palette.glowPrimary else palette.glowPrimary,
                    fontSize = if (compact) 11.5.sp else 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = inputModifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            if (palette.isDark) Color(0xF2041030) else palette.recessedWell
                        )
                        .border(
                            1.1.dp,
                            if (palette.isDark) palette.glowPrimary.copy(alpha = 0.65f) else palette.glowPrimary.copy(alpha = 0.45f),
                            RoundedCornerShape(11.dp)
                        )
                        .padding(start = 10.dp, end = if (trailingContent != null) 4.dp else 10.dp, top = 7.5.dp, bottom = 7.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (value.isEmpty() && placeholder.isNotEmpty()) {
                            Text(
                                text = placeholder,
                                color = palette.subtleText.copy(alpha = 0.72f),
                                fontSize = if (compact) 12.5.sp else 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = onValueChange,
                            singleLine = singleLine,
                            maxLines = maxLines,
                            keyboardOptions = keyboardOptions,
                            keyboardActions = keyboardActions,
                            cursorBrush = SolidColor(palette.glowPrimary),
                            textStyle = TextStyle(
                                color = if (palette.isDark) palette.whiteTint else MaterialTheme.colorScheme.onSurface,
                                fontSize = if (compact) 13.5.sp else 14.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (trailingContent != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        trailingContent()
                    }
                }
            }
        }
    }
}

/**
 * Glossy 3D neon pill action button (electric blue-cyan, purple-magenta, or metallic gold).
 */
@Composable
fun NeonGlossyPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    startColor: Color? = null,
    endColor: Color? = null,
    borderColor: Color? = null,
    contentColor: Color = Color.White,
    enabled: Boolean = true,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
) {
    val palette = LocalFuturisticPalette.current
    val c1 = startColor ?: palette.glowPrimary
    val c2 = endColor ?: palette.glowBlue
    val rim = borderColor ?: palette.whiteTint.copy(alpha = palette.borderWhiteAlpha)
    val resolvedContentColor = if (contentColor == Color.White) palette.whiteTint else contentColor
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .drawBehind {
                if (enabled && palette.isDark) {
                    drawMultiPassNeonGlow(
                        primaryColor = c1,
                        secondaryColor = c2,
                        cornerRadiusPx = cornerRadius.toPx(),
                        intensity = 1.15f * palette.glowStrength
                    )
                }
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (enabled) {
                        listOf(
                            c1,
                            c2,
                            c1.copy(alpha = 0.88f)
                        )
                    } else {
                        listOf(Color.Gray.copy(alpha = 0.4f), Color.DarkGray.copy(alpha = 0.4f))
                    }
                )
            )
            .border(
                width = 1.7.dp,
                brush = Brush.linearGradient(
                    listOf(rim, c1, rim.copy(alpha = 0.88f))
                ),
                shape = shape
            )
            .drawWithContent {
                drawContent()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            palette.whiteTint.copy(alpha = 0.42f * palette.sheenAlphaScale),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset(5.dp.toPx(), 2.dp.toPx()),
                    size = Size(size.width - 10.dp.toPx(), size.height * 0.44f),
                    cornerRadius = CornerRadius(cornerRadius.toPx())
                )
            }
            .then(if (enabled) Modifier.clickable { onClick() } else Modifier)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedContentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = resolvedContentColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = resolvedContentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Glowing 3D glass circular orb button used in the Header (Sun, Purple Storefront with red badge, Cyan Gear).
 */
@Composable
fun NeonGlassOrbButton(
    icon: ImageVector,
    contentDescription: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 42.dp,
    iconSize: Dp = 22.dp,
    iconTint: Color? = null,
    orbFillColor: Color? = null,
    badgeCount: Int = 0,
    iconRotationZ: Float = 0f
) {
    val palette = LocalFuturisticPalette.current

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(orbSize)
                    .drawBehind {
                        if (palette.isDark) {
                            drawGaussianNeonCircle(
                                color = accentColor,
                                radiusPx = size.minDimension * 0.52f,
                                blurRadiusDp = 9.dp,
                                alpha = 0.90f * palette.glowStrength
                            )
                        }
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            if (palette.isDark) {
                                if (orbFillColor != null) {
                                    listOf(
                                        Color(0xFFC026D3),
                                        orbFillColor,
                                        Color(0xFF2E1065)
                                    )
                                } else {
                                    listOf(
                                        accentColor.copy(alpha = 0.45f),
                                        Color(0xF0081B4D),
                                        accentColor.copy(alpha = 0.35f)
                                    )
                                }
                            } else {
                                listOf(palette.glassCardTop, accentColor.copy(alpha = 0.22f))
                            }
                        )
                    )
                    .border(
                        width = 1.8.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                palette.whiteTint.copy(alpha = palette.borderWhiteAlpha),
                                accentColor,
                                palette.whiteTint.copy(alpha = palette.borderWhiteAlpha * 0.8f),
                                accentColor
                            )
                        ),
                        shape = CircleShape
                    )
                    .drawWithContent {
                        drawContent()
                        drawCircle(
                            color = accentColor.copy(alpha = 0.55f),
                            radius = size.minDimension * 0.42f,
                            style = Stroke(width = 1.1.dp.toPx())
                        )
                        drawArc(
                            color = palette.whiteTint.copy(alpha = 0.72f * palette.sheenAlphaScale),
                            startAngle = 212f,
                            sweepAngle = 116f,
                            useCenter = false,
                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                            topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                            size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx())
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint ?: if (palette.isDark) palette.whiteTint else accentColor,
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer { rotationZ = iconRotationZ }
                )
            }

            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFF1744),
                    border = BorderStroke(1.4.dp, Color.White),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (badgeCount > 99) "99" else "$badgeCount",
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
