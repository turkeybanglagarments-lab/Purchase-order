package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Approval
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CompanyProfileEntity
import com.example.data.local.UiLightPreset
import com.example.data.local.UiLightSettings
import com.example.ui.components.ConfigureFullBrightnessDialogWindow
import com.example.ui.components.Futuristic3dBackground
import com.example.ui.components.Futuristic3dCard
import com.example.ui.components.NeonGlassOrbButton
import com.example.ui.components.NeonGlossyChip
import com.example.ui.components.NeonGlossyPillButton
import com.example.ui.components.NeonSettingsCapsuleField
import com.example.ui.components.ScreenBlendedNeonArtwork
import com.example.ui.components.drawMultiPassNeonGlow
import com.example.ui.theme.LocalFuturisticPalette
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    companyProfile: CompanyProfileEntity,
    isDarkMode: Boolean,
    uiLightSettings: UiLightSettings,
    onToggleDarkMode: () -> Unit,
    onUpdateUiLightSettings: (UiLightSettings) -> Unit,
    onResetUiLightSettings: () -> Unit,
    onDismiss: () -> Unit,
    onSaveProfile: (CompanyProfileEntity) -> Unit,
    onPickLogoUri: (android.net.Uri) -> Unit,
    onResetLogo: () -> Unit,
    onPickSignatureUri: (android.net.Uri) -> Unit,
    onRemoveSignature: () -> Unit,
    onPickPersonStampUri: (android.net.Uri) -> Unit,
    onRemovePersonStamp: () -> Unit,
    onPickOfficeStampUri: (android.net.Uri) -> Unit,
    onRemoveOfficeStamp: () -> Unit
) {
    val palette = LocalFuturisticPalette.current
    var lightBalanceExpanded by remember { mutableStateOf(true) }

    var companyName by remember(companyProfile) { mutableStateOf(companyProfile.companyName) }
    var tagline by remember(companyProfile) { mutableStateOf(companyProfile.tagline) }
    var address by remember(companyProfile) { mutableStateOf(companyProfile.address) }
    var phone by remember(companyProfile) { mutableStateOf(companyProfile.phone) }
    var email by remember(companyProfile) { mutableStateOf(companyProfile.email) }
    var website by remember(companyProfile) { mutableStateOf(companyProfile.website) }
    var poPrefix by remember(companyProfile) { mutableStateOf(companyProfile.poPrefix.ifBlank { "TB-PO-" }) }
    var signatoryName by remember(companyProfile) { mutableStateOf(companyProfile.signatoryName) }
    var signatoryTitle by remember(companyProfile) { mutableStateOf(companyProfile.signatoryTitle.ifBlank { "Authorized Signatory" }) }
    var stampsExpanded by remember { mutableStateOf(true) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { onPickLogoUri(it) } }
    )
    val signaturePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { onPickSignatureUri(it) } }
    )
    val personStampPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { onPickPersonStampUri(it) } }
    )
    val officeStampPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { onPickOfficeStampUri(it) } }
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureFullBrightnessDialogWindow(isDarkMode = palette.isDark)
        BackHandler { onDismiss() }

        Futuristic3dBackground(showBottomPedestal = true) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 700.dp)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    // 1. Hero Header: 3D Neon Gear (Left) + COMPANY SETTINGS Title (Center) + 3D Neon Skyscrapers & Close Orb (Right)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Left 3D Neon Gear artwork rendered with Screen blending (zero dark halo!)
                            ScreenBlendedNeonArtwork(
                                drawableRes = R.drawable.img_neon_gear,
                                contentDescription = null,
                                boostBrightness = 1.18f,
                                modifier = Modifier.size(80.dp)
                            )

                            // Center Metallic 2-Line COMPANY / SETTINGS Title
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "COMPANY",
                                    style = TextStyle(
                                        brush = Brush.verticalGradient(
                                            if (palette.isDark) {
                                                listOf(palette.whiteTint, Color(0xFFBFE9FA))
                                            } else {
                                                listOf(Color(0xFF0A1D4E), Color(0xFF0284C7))
                                            }
                                        ),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 23.sp,
                                        letterSpacing = 1.sp,
                                        shadow = if (palette.isDark) {
                                            Shadow(color = palette.glowPrimary.copy(alpha = 0.65f * palette.glowStrength), blurRadius = 12f * palette.glowStrength)
                                        } else null
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "SETTINGS",
                                    style = TextStyle(
                                        brush = Brush.verticalGradient(
                                            if (palette.isDark) {
                                                listOf(Color(0xFFA6FFFF), palette.glowPrimary, Color(0xFF0099FF))
                                            } else {
                                                listOf(Color(0xFF0284C7), Color(0xFF7C3AED))
                                            }
                                        ),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 23.sp,
                                        letterSpacing = 1.sp,
                                        shadow = if (palette.isDark) {
                                            Shadow(color = palette.glowPrimary.copy(alpha = 0.75f), blurRadius = 14f)
                                        } else null
                                    ),
                                    textAlign = TextAlign.Center
                                )
                            }

                            // Right 3D Neon Skyscrapers artwork rendered with Screen blending
                            ScreenBlendedNeonArtwork(
                                drawableRes = R.drawable.img_neon_buildings,
                                contentDescription = null,
                                boostBrightness = 1.18f,
                                modifier = Modifier.size(88.dp)
                            )
                        }

                        // Circular Glass Close 'X' Orb pinned top-right
                        NeonGlassOrbButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close Settings",
                            accentColor = palette.glowPrimary,
                            orbSize = 36.dp,
                            iconSize = 19.dp,
                            onClick = onDismiss,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .testTag("close_settings_button")
                        )
                    }

                    // Verified Permanent Storage Status Line
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = palette.success,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Stored permanently • Editable anytime",
                            color = palette.success,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // 2. Company Logo & Pad Watermark Glossy Card
                    Futuristic3dCard(
                        modifier = Modifier.fillMaxWidth(),
                        glowAccent = palette.glowPrimary,
                        secondaryAccent = palette.glowSecondary,
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF0A1432))
                                    .border(
                                        width = 1.6.dp,
                                        brush = Brush.linearGradient(
                                            listOf(palette.accentGold, palette.glowPrimary, palette.accentGoldDeep)
                                        ),
                                        shape = RoundedCornerShape(16.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                val logoFile = companyProfile.logoPath.takeIf { it.isNotBlank() }?.let { File(it) }
                                if (logoFile != null && logoFile.exists()) {
                                    AsyncImage(
                                        model = logoFile,
                                        contentDescription = "Company Logo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.po_emblem),
                                        contentDescription = "Default Logo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Company Logo & Pad Watermark",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Used in Official Pad, Money Receipt & watermark",
                                    color = palette.subtleText,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    NeonGlossyPillButton(
                                        text = "Upload Logo",
                                        icon = Icons.Rounded.CloudUpload,
                                        startColor = palette.glowPrimary,
                                        endColor = palette.glowBlue,
                                        cornerRadius = 16.dp,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pick_company_logo_button")
                                    )

                                    // Purple-rimmed glossy neon delete pill
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 58.dp, minHeight = 48.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    if (palette.isDark) {
                                                        listOf(Color(0xD93B0764), Color(0xE61B0738))
                                                    } else {
                                                        listOf(Color(0xFFFCE7F3), Color(0xFFF3E8FF))
                                                    }
                                                )
                                            )
                                            .border(
                                                width = 1.4.dp,
                                                brush = Brush.linearGradient(
                                                    listOf(
                                                        palette.whiteTint.copy(alpha = palette.borderWhiteAlpha),
                                                        palette.glowMagenta,
                                                        palette.glowSecondary
                                                    )
                                                ),
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            .clickable {
                                                if (companyProfile.logoPath.isNotBlank()) onResetLogo()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "Reset Logo",
                                            tint = Color(0xFFFF3D9A),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2B. UI LIGHT & WHITE BALANCE SETTINGS CARD
                    Futuristic3dCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ui_light_balance_card"),
                        glowAccent = palette.glowPrimary,
                        secondaryAccent = palette.accentGold,
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { lightBalanceExpanded = !lightBalanceExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = palette.glowPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "UI LIGHT & WHITE BALANCE",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.5.sp
                                    )
                                    Text(
                                        text = "${uiLightSettings.preset.label} • WB ${(uiLightSettings.whiteBalance * 100).roundToInt()}% • Glow ${(uiLightSettings.glowIntensity * 100).roundToInt()}%",
                                        color = palette.subtleText,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = onResetUiLightSettings,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("reset_light_balance_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = "Reset Light Balance",
                                        tint = palette.accentGold,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Reset",
                                        color = palette.accentGold,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Icon(
                                    imageVector = if (lightBalanceExpanded) {
                                        Icons.Rounded.KeyboardArrowDown
                                    } else {
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight
                                    },
                                    contentDescription = "Toggle UI Light Controls",
                                    tint = palette.glowPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = lightBalanceExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Theme Mode Switcher
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NeonGlossyChip(
                                        label = "Night Mode",
                                        selected = isDarkMode,
                                        showCheckmark = false,
                                        cornerRadius = 14.dp,
                                        horizontalPadding = 12.dp,
                                        verticalPadding = 6.dp,
                                        fontSize = 12.sp,
                                        minHeight = 36.dp,
                                        onClick = { if (!isDarkMode) onToggleDarkMode() },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_night_mode_chip")
                                    )
                                    NeonGlossyChip(
                                        label = "Day Mode",
                                        selected = !isDarkMode,
                                        showCheckmark = false,
                                        cornerRadius = 14.dp,
                                        horizontalPadding = 12.dp,
                                        verticalPadding = 6.dp,
                                        fontSize = 12.sp,
                                        minHeight = 36.dp,
                                        onClick = { if (isDarkMode) onToggleDarkMode() },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_day_mode_chip")
                                    )
                                }

                                // Light Balance Presets
                                Text(
                                    text = "Light Balance Presets",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    UiLightPreset.entries.forEach { preset ->
                                        NeonGlossyChip(
                                            label = preset.label,
                                            selected = uiLightSettings.preset == preset,
                                            showCheckmark = true,
                                            cornerRadius = 14.dp,
                                            horizontalPadding = 10.dp,
                                            verticalPadding = 5.dp,
                                            fontSize = 11.5.sp,
                                            minHeight = 34.dp,
                                            onClick = {
                                                onUpdateUiLightSettings(UiLightPreset.defaultsFor(preset))
                                            },
                                            modifier = Modifier.testTag("light_preset_${preset.name.lowercase()}")
                                        )
                                    }
                                }

                                // Slider 1: White Balance
                                LightBalanceSliderRow(
                                    label = "White Balance",
                                    valueText = "${(uiLightSettings.whiteBalance * 100).roundToInt()}%",
                                    value = uiLightSettings.whiteBalance,
                                    valueRange = 0.25f..1.0f,
                                    accentColor = palette.glowPrimary,
                                    onValueChange = { newVal ->
                                        onUpdateUiLightSettings(
                                            uiLightSettings.copy(whiteBalance = newVal)
                                        )
                                    },
                                    testTag = "white_balance_slider"
                                )

                                // Slider 2: Glow & Light Intensity
                                LightBalanceSliderRow(
                                    label = "Neon Glow & Light",
                                    valueText = "${(uiLightSettings.glowIntensity * 100).roundToInt()}%",
                                    value = uiLightSettings.glowIntensity,
                                    valueRange = 0.20f..1.0f,
                                    accentColor = palette.glowSecondary,
                                    onValueChange = { newVal ->
                                        onUpdateUiLightSettings(
                                            uiLightSettings.copy(glowIntensity = newVal)
                                        )
                                    },
                                    testTag = "glow_intensity_slider"
                                )

                                // Slider 3: Color Temperature / Warmth
                                val warmthLabel = when {
                                    uiLightSettings.warmth < 0.36f -> "Cool"
                                    uiLightSettings.warmth > 0.64f -> "Warm"
                                    else -> "Neutral"
                                }
                                LightBalanceSliderRow(
                                    label = "Color Temperature",
                                    valueText = "$warmthLabel (${(uiLightSettings.warmth * 100).roundToInt()}%)",
                                    value = uiLightSettings.warmth,
                                    valueRange = 0f..1f,
                                    accentColor = palette.accentGold,
                                    onValueChange = { newVal ->
                                        onUpdateUiLightSettings(
                                            uiLightSettings.copy(warmth = newVal)
                                        )
                                    },
                                    testTag = "warmth_slider"
                                )

                                // Toggle: Eye-Comfort Glare Filter
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.recessedWell.copy(alpha = 0.7f))
                                        .border(
                                            1.dp,
                                            palette.borderStroke.copy(alpha = 0.45f),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            onUpdateUiLightSettings(
                                                uiLightSettings.copy(glareReduction = !uiLightSettings.glareReduction)
                                            )
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Brightness6,
                                            contentDescription = null,
                                            tint = palette.accentGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "Eye-Comfort Glare Filter",
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (uiLightSettings.glareReduction) {
                                                    "Softens harsh white highlights & reflections"
                                                } else {
                                                    "Crisp high-contrast specular reflections"
                                                },
                                                color = palette.subtleText,
                                                fontSize = 10.5.sp
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = uiLightSettings.glareReduction,
                                        onCheckedChange = { checked ->
                                            onUpdateUiLightSettings(
                                                uiLightSettings.copy(glareReduction = checked)
                                            )
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = palette.whiteTint,
                                            checkedTrackColor = palette.glowPrimary,
                                            uncheckedThumbColor = palette.subtleText,
                                            uncheckedTrackColor = palette.recessedWell
                                        ),
                                        modifier = Modifier.testTag("glare_reduction_switch")
                                    )
                                }
                            }
                        }
                    }

                    // 3. Stacked Glossy Neon Settings Capsule Fields (exact layout of Screenshot 2)
                    NeonSettingsCapsuleField(
                        label = "Company Name *",
                        value = companyName,
                        onValueChange = { companyName = it },
                        icon = Icons.Rounded.Apartment,
                        iconTint = palette.glowPrimary,
                        placeholder = "Enter company name",
                        inputModifier = Modifier.testTag("company_name_input")
                    )

                    NeonSettingsCapsuleField(
                        label = "Tagline / Business Type",
                        value = tagline,
                        onValueChange = { tagline = it },
                        icon = Icons.Rounded.LocalOffer,
                        iconTint = palette.glowMagenta,
                        placeholder = "e.g. Quality Product and Supplier"
                    )

                    NeonSettingsCapsuleField(
                        label = "Office / Factory Address",
                        value = address,
                        onValueChange = { address = it },
                        icon = Icons.Rounded.LocationOn,
                        iconTint = palette.glowSecondary,
                        placeholder = "Enter full office or factory address",
                        singleLine = false,
                        maxLines = 3,
                        inputModifier = Modifier.testTag("company_address_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonSettingsCapsuleField(
                            label = "Phone / Hotline",
                            value = phone,
                            onValueChange = { phone = it },
                            icon = Icons.Rounded.Phone,
                            iconTint = palette.glowPrimary,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            compact = true,
                            inputModifier = Modifier.testTag("company_phone_input"),
                            modifier = Modifier.weight(1.08f)
                        )
                        NeonSettingsCapsuleField(
                            label = "PO Prefix",
                            value = poPrefix,
                            onValueChange = { poPrefix = it },
                            icon = Icons.Rounded.VerifiedUser,
                            iconTint = palette.glowBlue,
                            compact = true,
                            modifier = Modifier.weight(0.92f)
                        )
                    }

                    NeonSettingsCapsuleField(
                        label = "Official Email",
                        value = email,
                        onValueChange = { email = it },
                        icon = Icons.Rounded.Email,
                        iconTint = palette.glowPrimary,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        placeholder = "official@company.com"
                    )

                    NeonSettingsCapsuleField(
                        label = "Website",
                        value = website,
                        onValueChange = { website = it },
                        icon = Icons.Rounded.Language,
                        iconTint = palette.glowPrimary,
                        placeholder = "www.company.com"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonSettingsCapsuleField(
                            label = "Authorized Person",
                            value = signatoryName,
                            onValueChange = { signatoryName = it },
                            icon = Icons.Rounded.Badge,
                            iconTint = palette.glowPrimary,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        NeonSettingsCapsuleField(
                            label = "Designation",
                            value = signatoryTitle,
                            onValueChange = { signatoryTitle = it },
                            icon = Icons.Rounded.Work,
                            iconTint = palette.glowBlue,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // 4. Purple-Magenta Collapsible Banner: AUTHORIZED SIGNATURE & STAMPS (GALLERY)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .drawBehind {
                                if (palette.isDark) {
                                    drawMultiPassNeonGlow(
                                        primaryColor = palette.glowSecondary,
                                        secondaryColor = palette.glowMagenta,
                                        cornerRadiusPx = 26.dp.toPx(),
                                        intensity = 1.15f * palette.glowStrength
                                    )
                                }
                            }
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF6D28D9),
                                        palette.glowSecondary,
                                        palette.glowMagenta
                                    )
                                )
                            )
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        palette.whiteTint.copy(alpha = palette.borderWhiteAlpha),
                                        palette.glowMagenta,
                                        palette.whiteTint.copy(alpha = palette.borderWhiteAlpha * 0.85f)
                                    )
                                ),
                                shape = RoundedCornerShape(26.dp)
                            )
                            .drawWithContent {
                                drawContent()
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        listOf(palette.whiteTint.copy(alpha = 0.34f * palette.sheenAlphaScale), Color.Transparent)
                                    ),
                                    topLeft = Offset(8.dp.toPx(), 2.dp.toPx()),
                                    size = Size(size.width - 16.dp.toPx(), size.height * 0.42f),
                                    cornerRadius = CornerRadius(22.dp.toPx())
                                )
                            }
                            .clickable { stampsExpanded = !stampsExpanded }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = palette.whiteTint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "AUTHORIZED SIGNATURE & STAMPS\n(GALLERY)",
                                color = palette.whiteTint,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (stampsExpanded) {
                                    Icons.Rounded.KeyboardArrowDown
                                } else {
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight
                                },
                                contentDescription = "Toggle Signature and Stamps",
                                tint = palette.whiteTint,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // 5. Electric-Blue Glossy Signature & Stamp Picker Pills
                    AnimatedVisibility(visible = stampsExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlossyAssetPickerPill(
                                title = "Authorized Person Signature",
                                subtitle = "Shown above signature line on Official Pad",
                                icon = Icons.Rounded.Edit,
                                imagePath = companyProfile.signaturePath,
                                onPick = {
                                    signaturePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onRemove = onRemoveSignature,
                                testTag = "pick_signature_button"
                            )

                            GlossyAssetPickerPill(
                                title = "Authorized Person Stamp",
                                subtitle = "Placed below the Authorized Signature",
                                icon = Icons.Rounded.Verified,
                                imagePath = companyProfile.personStampPath,
                                onPick = {
                                    personStampPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onRemove = onRemovePersonStamp,
                                testTag = "pick_person_stamp_button"
                            )

                            GlossyAssetPickerPill(
                                title = "Official Office Stamp",
                                subtitle = "Placed at bottom middle of Official Pad",
                                icon = Icons.Rounded.Approval,
                                imagePath = companyProfile.officeStampPath,
                                onPick = {
                                    officeStampPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onRemove = onRemoveOfficeStamp,
                                testTag = "pick_office_stamp_button"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // 6. Save Company Details Permanently Glossy Pill
                    NeonGlossyPillButton(
                        text = "Save Company Details Permanently",
                        icon = Icons.Rounded.Save,
                        startColor = palette.accentGold,
                        endColor = palette.accentGoldDeep,
                        contentColor = Color(0xFF1A0F00),
                        cornerRadius = 24.dp,
                        onClick = {
                            onSaveProfile(
                                companyProfile.copy(
                                    companyName = companyName.trim(),
                                    tagline = tagline.trim(),
                                    address = address.trim(),
                                    phone = phone.trim(),
                                    email = email.trim(),
                                    website = website.trim(),
                                    poPrefix = poPrefix.trim().ifBlank { "TB-PO-" },
                                    signatoryName = signatoryName.trim(),
                                    signatoryTitle = signatoryTitle.trim().ifBlank { "Authorized Signatory" }
                                )
                            )
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_company_settings_button")
                    )

                    Spacer(modifier = Modifier.height(22.dp))
                }
            }
        }
    }
}

@Composable
private fun GlossyAssetPickerPill(
    title: String,
    subtitle: String,
    icon: ImageVector,
    imagePath: String,
    onPick: () -> Unit,
    onRemove: () -> Unit,
    testTag: String
) {
    val palette = LocalFuturisticPalette.current
    val file = imagePath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .drawBehind {
                if (palette.isDark) {
                    drawMultiPassNeonGlow(
                        primaryColor = palette.glowPrimary,
                        secondaryColor = palette.glowBlue,
                        cornerRadiusPx = 24.dp.toPx(),
                        intensity = 1.05f * palette.glowStrength
                    )
                }
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0EA5E9),
                        Color(0xFF1D4ED8),
                        Color(0xFF0284C7)
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    listOf(
                        palette.whiteTint.copy(alpha = palette.borderWhiteAlpha),
                        palette.glowPrimary,
                        palette.whiteTint.copy(alpha = palette.borderWhiteAlpha * 0.85f)
                    )
                ),
                shape = shape
            )
            .drawWithContent {
                drawContent()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(palette.whiteTint.copy(alpha = 0.36f * palette.sheenAlphaScale), Color.Transparent)
                    ),
                    topLeft = Offset(8.dp.toPx(), 2.dp.toPx()),
                    size = Size(size.width - 16.dp.toPx(), size.height * 0.42f),
                    cornerRadius = CornerRadius(22.dp.toPx())
                )
            }
            .clickable { onPick() }
            .padding(horizontal = 14.dp, vertical = 9.dp)
            .testTag(testTag)
    ) {
        if (file == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.whiteTint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    color = palette.whiteTint,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.whiteTint)
                        .border(1.dp, palette.glowPrimary, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = file,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            color = palette.whiteTint,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Saved",
                            tint = palette.success,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "$subtitle • Tap to change",
                        color = palette.whiteTint.copy(alpha = 0.82f),
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0x66000000))
                        .border(1.dp, Color(0xFFFF66B2), CircleShape)
                        .clickable { onRemove() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Remove $title",
                        tint = Color(0xFFFF66B2),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LightBalanceSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    val palette = LocalFuturisticPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = valueText,
                color = accentColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = palette.whiteTint,
                activeTrackColor = accentColor,
                inactiveTrackColor = palette.recessedWell
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .testTag(testTag)
        )
    }
}
