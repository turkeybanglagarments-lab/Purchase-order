package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CompanyProfileEntity
import com.example.data.remote.WeatherUiState
import com.example.data.remote.formatAccuracyLabel
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.LocalFuturisticPalette
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.OfficialPadMode
import com.example.util.StackedDateInfo
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.util.Locale

private fun DrawScope.drawNeonBeam(
    start: Offset,
    end: Offset,
    color: Color,
    alphaScale: Float
) {
    drawGaussianNeonLine(
        start = start,
        end = end,
        color = color,
        alphaScale = alphaScale,
        coreWidthDp = 3.dp
    )
}

@Composable
fun Futuristic3dBackground(
    modifier: Modifier = Modifier,
    showBottomPedestal: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = LocalFuturisticPalette.current
    val bgTop by animateColorAsState(
        targetValue = palette.bgTop,
        animationSpec = tween(350),
        label = "bgTop"
    )
    val bgBottom by animateColorAsState(
        targetValue = palette.bgBottom,
        animationSpec = tween(350),
        label = "bgBottom"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom, bgTop)))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val glowScale = (if (palette.isDark) 1f else 0.28f) * palette.glowStrength

                    val topPillarBrush = Brush.radialGradient(
                        colors = listOf(
                            palette.whiteTint.copy(alpha = 0.34f * glowScale),
                            palette.glowPrimary.copy(alpha = 0.28f * glowScale),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.03f),
                        radius = (w * 0.52f).coerceAtLeast(1f)
                    )
                    val centerBeamBrush = if (palette.isDark) {
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                palette.whiteTint.copy(alpha = 0.55f * glowScale),
                                palette.glowPrimary.copy(alpha = 0.85f * glowScale),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = h * 0.14f
                        )
                    } else null

                    val leftCenter = Offset(w * 0.02f, h * 0.26f)
                    val leftBloomBrush = Brush.radialGradient(
                        colors = listOf(
                            palette.glowPrimary.copy(alpha = 0.45f * glowScale),
                            palette.glowBlue.copy(alpha = 0.25f * glowScale),
                            Color.Transparent
                        ),
                        center = leftCenter,
                        radius = (w * 0.62f).coerceAtLeast(1f)
                    )

                    val rightCenter = Offset(w * 0.98f, h * 0.24f)
                    val rightBloomBrush = Brush.radialGradient(
                        colors = listOf(
                            palette.glowMagenta.copy(alpha = 0.52f * glowScale),
                            palette.glowSecondary.copy(alpha = 0.30f * glowScale),
                            Color.Transparent
                        ),
                        center = rightCenter,
                        radius = (w * 0.65f).coerceAtLeast(1f)
                    )

                    val midRightCenter = Offset(w * 0.98f, h * 0.64f)
                    val midRightBrush = Brush.radialGradient(
                        colors = listOf(
                            palette.glowMagenta.copy(alpha = 0.45f * glowScale),
                            Color.Transparent
                        ),
                        center = midRightCenter,
                        radius = (w * 0.52f).coerceAtLeast(1f)
                    )

                    val midLeftCenter = Offset(w * 0.02f, h * 0.66f)
                    val midLeftBrush = Brush.radialGradient(
                        colors = listOf(
                            palette.glowPrimary.copy(alpha = 0.36f * glowScale),
                            Color.Transparent
                        ),
                        center = midLeftCenter,
                        radius = (w * 0.48f).coerceAtLeast(1f)
                    )

                    val ringWidth = w * 0.88f
                    val ringHeight = 32.dp.toPx()
                    val ringLeft = (w - ringWidth) / 2f
                    val ringTop = h - ringHeight - 4.dp.toPx()
                    val ringFillBrush = if (showBottomPedestal) {
                        Brush.radialGradient(
                            colors = listOf(
                                palette.whiteTint.copy(alpha = 0.55f * glowScale),
                                palette.glowPrimary.copy(alpha = 0.60f * glowScale),
                                palette.glowSecondary.copy(alpha = 0.28f * glowScale),
                                Color.Transparent
                            ),
                            center = Offset(w / 2f, ringTop + ringHeight * 0.35f),
                            radius = (ringWidth * 0.56f).coerceAtLeast(1f)
                        )
                    } else null
                    val ringStrokeBrush = if (showBottomPedestal) {
                        Brush.horizontalGradient(
                            listOf(
                                palette.glowSecondary.copy(alpha = 0.90f * glowScale),
                                palette.whiteTint.copy(alpha = 0.85f * glowScale),
                                palette.glowPrimary.copy(alpha = 0.92f * glowScale),
                                palette.whiteTint.copy(alpha = 0.85f * glowScale),
                                palette.glowMagenta.copy(alpha = 0.90f * glowScale)
                            )
                        )
                    } else null

                    onDrawBehind {
                        drawRect(
                            brush = topPillarBrush,
                            topLeft = Offset.Zero,
                            size = Size(w, h * 0.25f)
                        )
                        if (centerBeamBrush != null) {
                            drawLine(
                                brush = centerBeamBrush,
                                start = Offset(w * 0.5f, 0f),
                                end = Offset(w * 0.5f, h * 0.14f),
                                strokeWidth = 4.dp.toPx()
                            )
                        }

                        drawCircle(brush = leftBloomBrush, center = leftCenter, radius = w * 0.62f)
                        drawCircle(brush = rightBloomBrush, center = rightCenter, radius = w * 0.65f)
                        drawCircle(brush = midRightBrush, center = midRightCenter, radius = w * 0.52f)
                        drawCircle(brush = midLeftBrush, center = midLeftCenter, radius = w * 0.48f)

                        val beamAlpha = glowScale * 0.92f
                        drawNeonBeam(Offset(-w * 0.05f, h * 0.01f), Offset(w * 0.22f, h * 0.17f), palette.glowPrimary, beamAlpha)
                        drawNeonBeam(Offset(w * 1.05f, h * 0.02f), Offset(w * 0.74f, h * 0.22f), palette.glowMagenta, beamAlpha)
                        drawNeonBeam(Offset(-w * 0.05f, h * 0.25f), Offset(w * 0.20f, h * 0.39f), palette.accentGold, beamAlpha * 0.9f)
                        drawNeonBeam(Offset(w * 1.05f, h * 0.26f), Offset(w * 0.76f, h * 0.42f), palette.glowMagenta, beamAlpha)
                        drawNeonBeam(Offset(-w * 0.04f, h * 0.78f), Offset(w * 0.24f, h * 0.94f), palette.glowPrimary, beamAlpha * 0.85f)
                        drawNeonBeam(Offset(w * 1.04f, h * 0.76f), Offset(w * 0.76f, h * 0.94f), palette.glowMagenta, beamAlpha * 0.85f)

                        for (i in 0 until 18) {
                            val px = ((i * 67 + 11) % 100) / 100f * w
                            val py = (((i * 43 + 9) % 100) / 100f) * h
                            val r = 2.2f + (i % 3) * 1.6f
                            val pColor = when (i % 3) {
                                0 -> palette.glowPrimary
                                1 -> palette.glowMagenta
                                else -> Color.White
                            }
                            drawCircle(
                                color = pColor.copy(alpha = 0.42f * glowScale),
                                radius = r,
                                center = Offset(px, py)
                            )
                        }

                        if (showBottomPedestal && ringFillBrush != null && ringStrokeBrush != null) {
                            drawOval(
                                brush = ringFillBrush,
                                topLeft = Offset(ringLeft - 18.dp.toPx(), ringTop - 18.dp.toPx()),
                                size = Size(ringWidth + 36.dp.toPx(), ringHeight + 36.dp.toPx())
                            )
                            drawOval(
                                color = palette.glowPrimary.copy(alpha = (0.34f * glowScale).coerceIn(0f, 1f)),
                                topLeft = Offset(ringLeft, ringTop),
                                size = Size(ringWidth, ringHeight),
                                style = Stroke(width = 8.dp.toPx())
                            )
                            drawOval(
                                brush = ringStrokeBrush,
                                topLeft = Offset(ringLeft, ringTop),
                                size = Size(ringWidth, ringHeight),
                                style = Stroke(width = 2.6.dp.toPx())
                            )
                        }
                    }
                }
        )
        content()
    }
}

@Composable
fun Futuristic3dCard(
    modifier: Modifier = Modifier,
    enableIdleFloat: Boolean = false,
    enablePressTilt: Boolean = false,
    glowAccent: Color? = null,
    secondaryAccent: Color? = null,
    cornerRadius: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalFuturisticPalette.current
    val accent = glowAccent ?: palette.glowPrimary
    val accent2 = secondaryAccent ?: palette.glowSecondary
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    val motionModifier = if (enablePressTilt || enableIdleFloat) {
        val density = LocalDensity.current.density
        var isPressed by remember { mutableStateOf(false) }
        var tiltX by remember { mutableStateOf(0f) }
        var tiltY by remember { mutableStateOf(0f) }

        val animRotX by animateFloatAsState(
            targetValue = if (isPressed) tiltX else 0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            label = "rotX"
        )
        val animRotY by animateFloatAsState(
            targetValue = if (isPressed) tiltY else 0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            label = "rotY"
        )
        val animScale by animateFloatAsState(
            targetValue = if (isPressed) 0.988f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "scale"
        )
        val floatOffset = if (enableIdleFloat) {
            val infinite = rememberInfiniteTransition(label = "floatCard")
            val y by infinite.animateFloat(
                initialValue = -1.8f,
                targetValue = 1.8f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2800, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "floatY"
            )
            y
        } else 0f

        Modifier
            .graphicsLayer {
                rotationX = animRotX
                rotationY = animRotY
                scaleX = animScale
                scaleY = animScale
                translationY = floatOffset
                cameraDistance = 14f * density
            }
            .then(
                if (enablePressTilt && onClick == null) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = { offset ->
                                val nx = ((offset.x / size.width.coerceAtLeast(1)) - 0.5f) * 2f
                                val ny = ((offset.y / size.height.coerceAtLeast(1)) - 0.5f) * 2f
                                tiltY = nx * 3.5f
                                tiltX = -ny * 3.5f
                                isPressed = true
                                tryAwaitRelease()
                                isPressed = false
                            }
                        )
                    }
                } else Modifier
            )
    } else Modifier

    val borderBrush = remember(palette.whiteTint, palette.borderWhiteAlpha, accent, accent2) {
        Brush.linearGradient(
            colors = listOf(
                palette.whiteTint.copy(alpha = palette.borderWhiteAlpha),
                accent,
                accent2,
                accent,
                palette.whiteTint.copy(alpha = palette.borderWhiteAlpha * 0.85f)
            )
        )
    }

    val bgBrush = remember(palette.isDark, palette.glassCardTop, palette.glassCardBottom, palette.glassCard, accent, accent2) {
        Brush.verticalGradient(
            if (palette.isDark) {
                listOf(
                    accent.copy(alpha = 0.22f).compositeOverSafe(palette.glassCardTop),
                    palette.glassCardBottom,
                    accent2.copy(alpha = 0.18f).compositeOverSafe(palette.glassCard)
                )
            } else {
                listOf(palette.glassCardTop, palette.glassCardBottom)
            }
        )
    }

    Box(
        modifier = modifier
            .then(motionModifier)
            .drawBehind {
                if (palette.isDark) {
                    drawMultiPassNeonGlow(
                        primaryColor = accent,
                        secondaryColor = accent2,
                        cornerRadiusPx = cornerRadius.toPx(),
                        intensity = 1.05f * palette.glowStrength
                    )
                }
            }
            .clip(shape)
            .background(bgBrush)
            .border(width = 1.7.dp, brush = borderBrush, shape = shape)
            .drawWithContent {
                drawContent()
                val inset = 2.2.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            palette.whiteTint.copy(alpha = (if (palette.isDark) 0.36f else 0.45f) * palette.sheenAlphaScale),
                            accent.copy(alpha = 0.20f),
                            accent2.copy(alpha = 0.32f)
                        )
                    ),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius((cornerRadius - 2.dp).toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            palette.whiteTint.copy(alpha = (if (palette.isDark) 0.24f else 0.38f) * palette.sheenAlphaScale),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset(8.dp.toPx(), 1.5.dp.toPx()),
                    size = Size(size.width - 16.dp.toPx(), 20.dp.toPx()),
                    cornerRadius = CornerRadius(cornerRadius.toPx())
                )
                if (palette.isDark) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                accent,
                                palette.whiteTint.copy(alpha = palette.sheenAlphaScale),
                                accent,
                                Color.Transparent
                            )
                        ),
                        start = Offset(size.width * 0.22f, size.height - 1.dp.toPx()),
                        end = Offset(size.width * 0.78f, size.height - 1.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

private fun Color.compositeOverSafe(base: Color): Color {
    val a = this.alpha
    return Color(
        red = (this.red * a + base.red * (1f - a)).coerceIn(0f, 1f),
        green = (this.green * a + base.green * (1f - a)).coerceIn(0f, 1f),
        blue = (this.blue * a + base.blue * (1f - a)).coerceIn(0f, 1f),
        alpha = base.alpha
    )
}

@Composable
fun FuturisticHeader(
    companyProfile: CompanyProfileEntity,
    supplierCount: Int,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSuppliers: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalFuturisticPalette.current

    Futuristic3dCard(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 9.dp, vertical = 5.dp),
        glowAccent = palette.glowPrimary,
        secondaryAccent = palette.glowSecondary,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Floating 3D Neon Shopping Cart (blended seamlessly with NO square frame)
            // or uploaded Company Logo
            val customLogoFile by produceState<File?>(initialValue = null, companyProfile.logoPath) {
                value = withContext(Dispatchers.IO) {
                    companyProfile.logoPath
                        .takeIf { it.isNotBlank() }
                        ?.let { File(it) }
                        ?.takeIf { it.exists() }
                }
            }
            if (customLogoFile != null) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            width = 1.4.dp,
                            brush = Brush.linearGradient(listOf(palette.glowPrimary, palette.glowSecondary)),
                            shape = RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = customLogoFile,
                        contentDescription = "Company Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                ScreenBlendedNeonArtwork(
                    drawableRes = R.drawable.img_neon_cart,
                    contentDescription = "Purchase Order Emblem",
                    boostBrightness = 1.18f,
                    modifier = Modifier.size(56.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Purchase Order",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = companyProfile.companyName.ifBlank { "Tap Settings to add Company" },
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.glowPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 1. Gold Sun / Night Orb
            NeonGlassOrbButton(
                icon = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = if (isDarkMode) "Switch to Day Mode" else "Switch to Night Mode",
                accentColor = palette.accentGold,
                iconTint = palette.accentGold,
                orbSize = 42.dp,
                iconSize = 23.dp,
                onClick = onToggleTheme,
                modifier = Modifier.testTag("day_night_toggle_button")
            )

            // 2. Vivid Luminous Purple Storefront Orb with Red Badge
            NeonGlassOrbButton(
                icon = Icons.Rounded.Storefront,
                contentDescription = "Supplier Module",
                accentColor = palette.glowMagenta,
                orbFillColor = palette.glowSecondary,
                iconTint = Color.White,
                orbSize = 42.dp,
                iconSize = 22.dp,
                badgeCount = supplierCount,
                onClick = onOpenSuppliers,
                modifier = Modifier.testTag("header_supplier_button")
            )

            // 3. Electric Cyan Settings Gear Orb
            NeonGlassOrbButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "Company Settings",
                accentColor = palette.glowPrimary,
                iconTint = palette.glowPrimary,
                orbSize = 42.dp,
                iconSize = 23.dp,
                onClick = onOpenSettings,
                modifier = Modifier.testTag("header_settings_button")
            )
        }
    }
}

@Composable
fun LiveTelemetry3dPanel(
    dateInfoFlow: StateFlow<StackedDateInfo>,
    weatherState: WeatherUiState,
    onRefreshWeather: () -> Unit,
    onRequestLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFuturisticPalette.current
    var forecastExpanded by remember { mutableStateOf(false) }

    Futuristic3dCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 9.dp),
        enableIdleFloat = false,
        glowAccent = palette.glowPrimary,
        secondaryAccent = palette.glowMagenta,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Futuristic Glowing Blue & Gold City Skyline rising cleanly at center-bottom with zero dark smudge
            ScreenBlendedNeonArtwork(
                drawableRes = R.drawable.img_neon_skyline,
                contentDescription = null,
                boostBrightness = 1.22f,
                dayModeAlpha = 0.16f,
                cropSquareCenter = false,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(0.76f)
                    .height(124.dp)
            )

            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    // Left: Isolated 1-second clock & stacked date collector so rest of app never recomposes every second
                    LiveTelemetryDateColumn(
                        dateInfoFlow = dateInfoFlow,
                        modifier = Modifier.weight(1.26f)
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    // Right: Volumetric 3D Weather + Temp + Location + 3 Mini Glass Orbs
                    Column(
                        modifier = Modifier.weight(0.95f),
                        horizontalAlignment = Alignment.End
                    ) {
                        when (weatherState) {
                            is WeatherUiState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = palette.glowPrimary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Syncing...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.subtleText
                                    )
                                }
                            }

                            is WeatherUiState.Error -> {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Weather Offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    IconButton(
                                        onClick = onRefreshWeather,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Retry Weather",
                                            tint = palette.glowPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            is WeatherUiState.Success -> {
                                val info = weatherState.data
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { forecastExpanded = !forecastExpanded }
                                        .padding(horizontal = 2.dp)
                                ) {
                                    Weather3dGlossyIcon(
                                        weatherCode = info.weatherCode,
                                        isDay = info.isDayTime,
                                        size = 44.dp
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = String.format(Locale.ENGLISH, "%.0f°C", info.temperatureC),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 23.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Text(
                                    text = info.conditionText,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.glowPrimary,
                                    maxLines = 1
                                )

                                Spacer(modifier = Modifier.height(3.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onRequestLocation() }
                                        .padding(horizontal = 3.dp, vertical = 1.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (info.isGpsResolved) palette.success else palette.glowMagenta)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (info.isGpsResolved) {
                                            formatAccuracyLabel(info.accuracyMeters)
                                        } else {
                                            "TAP FOR LIVE GPS"
                                        },
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (info.isGpsResolved) palette.success else palette.accentGold
                                    )
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onRequestLocation() }
                                        .padding(horizontal = 2.dp, vertical = 1.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = "Exact Live Location",
                                        tint = if (info.isGpsResolved) palette.success else palette.glowMagenta,
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = info.locationName,
                                        fontSize = 10.5.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.End,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TelemetryMiniOrb(
                                        icon = Icons.Rounded.MyLocation,
                                        contentDescription = "Use GPS Location",
                                        tint = if (info.isGpsResolved) palette.success else Color.White,
                                        borderColor = palette.glowPrimary,
                                        onClick = onRequestLocation,
                                        modifier = Modifier.testTag("gps_location_button")
                                    )
                                    TelemetryMiniOrb(
                                        icon = Icons.Rounded.Refresh,
                                        contentDescription = "Refresh Weather",
                                        tint = palette.glowPrimary,
                                        borderColor = palette.glowPrimary,
                                        onClick = onRefreshWeather,
                                        modifier = Modifier.testTag("refresh_weather_button")
                                    )
                                    TelemetryMiniOrb(
                                        icon = if (forecastExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "Toggle Forecast",
                                        tint = Color.White,
                                        borderColor = palette.glowSecondary,
                                        onClick = { forecastExpanded = !forecastExpanded }
                                    )
                                }
                            }
                        }
                    }
                }

                // Expandable Live Weather Forecast Strip
                AnimatedVisibility(
                    visible = forecastExpanded && weatherState is WeatherUiState.Success,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    val info = (weatherState as? WeatherUiState.Success)?.data
                    if (info != null) {
                        Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.recessedWell)
                                    .border(0.9.dp, palette.glowPrimary.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = if (info.isGpsResolved) palette.success else palette.glowMagenta, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (info.isGpsResolved) {
                                            "${formatAccuracyLabel(info.accuracyMeters)}: ${info.locationName}"
                                        } else {
                                            "Area (GPS Off): ${info.locationName}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = String.format(Locale.ENGLISH, "%.5f°, %.5f°", info.latitude, info.longitude),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.glowPrimary
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.recessedWell)
                                    .border(0.9.dp, palette.glowPrimary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = palette.glowPrimary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Humidity ${info.humidityPercent}%", style = MaterialTheme.typography.labelSmall)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Air, contentDescription = null, tint = palette.glowSecondary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Wind ${info.windSpeedKmh} km/h", style = MaterialTheme.typography.labelSmall)
                                }
                                Text(
                                    text = String.format(Locale.ENGLISH, "Feels %.0f°C", info.feelsLikeC),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentGold
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(info.forecast) { day ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.recessedWell,
                                        border = BorderStroke(1.dp, palette.glowPrimary.copy(alpha = 0.5f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(day.dateLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Icon(
                                                imageVector = weatherIcon(day.weatherCode, true),
                                                contentDescription = day.condition,
                                                tint = palette.accentGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = String.format(Locale.ENGLISH, "%.0f° / %.0f°", day.maxTempC, day.minTempC),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.glowPrimary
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
    }
}

@Composable
private fun LiveTelemetryDateColumn(
    dateInfoFlow: StateFlow<StackedDateInfo>,
    modifier: Modifier = Modifier
) {
    val palette = LocalFuturisticPalette.current
    val dateInfo by dateInfoFlow.collectAsStateWithLifecycle()

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(modifier = Modifier.size(13.dp)) {
                val r = size.minDimension / 2f
                drawGaussianNeonCircle(
                    color = palette.success,
                    radiusPx = r * 1.15f,
                    blurRadiusDp = 5.dp,
                    alpha = 0.85f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFC8FFD4), palette.success, Color(0xFF0A8F35)),
                        center = Offset(r * 0.7f, r * 0.65f),
                        radius = r * 1.1f
                    ),
                    radius = r * 0.95f
                )
            }
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = dateInfo.liveTime,
                style = TextStyle(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    color = palette.glowPrimary,
                    letterSpacing = 0.3.sp,
                    shadow = if (palette.isDark) {
                        Shadow(color = palette.glowPrimary.copy(alpha = 0.8f), blurRadius = 14f)
                    } else null
                )
            )
        }

        Spacer(modifier = Modifier.height(5.dp))

        // 1. English Date
        Text(
            text = dateInfo.englishDate,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))

        // 2. Bangla Date with Glowing Golden Icon
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = palette.accentGold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = dateInfo.banglaDate,
                fontFamily = BengaliFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = palette.accentGold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))

        // 3. Bangla-script Hijri Date with Glowing Purple-Magenta Calendar Icon
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = palette.glowMagenta,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = dateInfo.hijriDateBangla,
                fontFamily = BengaliFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = if (palette.isDark) Color(0xFFF5D0FE) else palette.glowSecondary
            )
        }
    }
}

@Composable
private fun TelemetryMiniOrb(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFuturisticPalette.current
    Box(
        modifier = modifier
            .size(28.dp)
            .drawBehind {
                if (palette.isDark) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(borderColor.copy(alpha = 0.55f), Color.Transparent)
                        ),
                        radius = size.maxDimension * 0.72f
                    )
                }
            }
            .clip(CircleShape)
            .background(if (palette.isDark) Color(0xEB041030) else Color.White)
            .border(1.3.dp, borderColor.copy(alpha = 0.85f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (palette.isDark) tint else borderColor,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * Glossy 3D Double-Beveled Neon Glass Bottom Dock matching Screenshot 1 pixel-for-pixel.
 */
@Composable
fun NeonBottomDock(
    activeScreen: AppScreen,
    officialPadMode: OfficialPadMode = OfficialPadMode.PURCHASE_ORDER,
    showQrScanner: Boolean,
    stockCount: Int,
    historyCount: Int,
    onSelectWorkspace: () -> Unit,
    onSelectOfficialPad: () -> Unit,
    onSelectMoneyReceipt: () -> Unit = {},
    onSelectStock: () -> Unit,
    onSelectHistory: () -> Unit,
    onSelectScanQr: () -> Unit
) {
    val palette = LocalFuturisticPalette.current
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 9.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .height(68.dp)
                .drawBehind {
                    if (palette.isDark) {
                        drawMultiPassNeonGlow(
                            primaryColor = palette.glowPrimary,
                            secondaryColor = palette.glowBlue,
                            cornerRadiusPx = 22.dp.toPx(),
                            intensity = 1.2f * palette.glowStrength
                        )
                    }
                }
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        if (palette.isDark) {
                            listOf(Color(0xEB103888), Color(0xF5040E2B), Color(0xF0081F56))
                        } else {
                            listOf(palette.glassCardTop, palette.glassCardBottom)
                        }
                    )
                )
                .border(
                    width = 1.7.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            palette.whiteTint.copy(alpha = palette.borderWhiteAlpha),
                            palette.glowPrimary,
                            palette.glowBlue,
                            palette.glowPrimary,
                            palette.whiteTint.copy(alpha = palette.borderWhiteAlpha * 0.85f)
                        )
                    ),
                    shape = shape
                )
                .drawWithContent {
                    drawContent()
                    val inset = 2.dp.toPx()
                    drawRoundRect(
                        color = palette.whiteTint.copy(alpha = (if (palette.isDark) 0.30f else 0.42f) * palette.sheenAlphaScale),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius(20.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                palette.whiteTint.copy(alpha = (if (palette.isDark) 0.28f else 0.40f) * palette.sheenAlphaScale),
                                Color.Transparent
                            )
                        ),
                        topLeft = Offset(8.dp.toPx(), 1.5.dp.toPx()),
                        size = Size(size.width - 16.dp.toPx(), 16.dp.toPx()),
                        cornerRadius = CornerRadius(18.dp.toPx())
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
                            start = Offset(size.width * 0.12f, size.height - 1.dp.toPx()),
                            end = Offset(size.width * 0.88f, size.height - 1.dp.toPx()),
                            strokeWidth = 2.2.dp.toPx()
                        )
                    }
                }
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockTabItem(
                    label = "Create PO",
                    icon = Icons.Rounded.EditNote,
                    selected = !showQrScanner && activeScreen == AppScreen.WORKSPACE,
                    onClick = onSelectWorkspace,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_workspace")
                )
                DockDivider()
                DockTabItem(
                    label = "PO Pad",
                    icon = Icons.Rounded.Description,
                    selected = !showQrScanner && activeScreen == AppScreen.OFFICIAL_PAD && officialPadMode == OfficialPadMode.PURCHASE_ORDER,
                    onClick = onSelectOfficialPad,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_official_pad")
                )
                DockDivider()
                DockTabItem(
                    label = "Receipt",
                    icon = Icons.Rounded.Payments,
                    selected = !showQrScanner && activeScreen == AppScreen.OFFICIAL_PAD && officialPadMode == OfficialPadMode.MONEY_RECEIPT,
                    onClick = onSelectMoneyReceipt,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_money_receipt")
                )
                DockDivider()
                DockTabItem(
                    label = if (stockCount > 0) "Stock ($stockCount)" else "Stock",
                    icon = Icons.Rounded.Inventory2,
                    selected = !showQrScanner && activeScreen == AppScreen.STOCK,
                    onClick = onSelectStock,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_stock")
                )
                DockDivider()
                DockTabItem(
                    label = "History ($historyCount)",
                    icon = Icons.Rounded.History,
                    selected = !showQrScanner && activeScreen == AppScreen.HISTORY,
                    onClick = onSelectHistory,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_history")
                )
                DockDivider()
                DockTabItem(
                    label = "Scan QR",
                    icon = Icons.Rounded.QrCodeScanner,
                    selected = showQrScanner,
                    onClick = onSelectScanQr,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_scan_qr")
                )
            }
        }
    }
}

@Composable
private fun DockDivider() {
    val palette = LocalFuturisticPalette.current
    Box(
        modifier = Modifier
            .width(1.2.dp)
            .fillMaxHeight(0.66f)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        palette.whiteTint.copy(alpha = 0.58f * palette.borderWhiteAlpha),
                        palette.glowPrimary.copy(alpha = 0.70f),
                        Color.Transparent
                    )
                )
            )
    )
}

@Composable
private fun DockTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFuturisticPalette.current
    val activeTint = palette.glowPrimary
    val inactiveTint = if (palette.isDark) palette.whiteTint else MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier
            .fillMaxHeight()
            .then(
                if (selected) {
                    Modifier.background(
                        Brush.radialGradient(
                            colors = listOf(
                                activeTint.copy(alpha = if (palette.isDark) 0.45f else 0.22f),
                                palette.glowBlue.copy(alpha = if (palette.isDark) 0.18f else 0.08f),
                                Color.Transparent
                            )
                        )
                    )
                } else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) activeTint else inactiveTint,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                fontSize = 9.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                color = if (selected) activeTint else inactiveTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun weatherIcon(code: Int, isDay: Boolean): ImageVector = when (code) {
    0 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
    1, 2, 3, 45, 48 -> Icons.Rounded.Cloud
    51, 53, 55, 61, 63, 65, 80, 81, 82 -> Icons.Rounded.WaterDrop
    66, 67, 71, 73, 75 -> Icons.Rounded.AcUnit
    95, 96, 99 -> Icons.Rounded.Thunderstorm
    else -> Icons.Rounded.WbSunny
}
