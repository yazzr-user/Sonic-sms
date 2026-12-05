package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.theme.SonicThemeConfig
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalSonicTheme
import com.example.ui.theme.SonicFonts
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.SonicViewModel

@Composable
fun CustomizationEngineScreen(
    initialTab: Int = 0,
    viewModel: SonicViewModel,
    onBack: () -> Unit
) {
    val sonic = LocalSonicTheme.current
    val cfg by viewModel.themeConfig.collectAsStateWithLifecycle()
    var activeTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 4)) }

    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.updateThemeConfig {
                it.copy(wallpaperKey = "custom_uri", customWallpaperUri = uri.toString())
            }
        }
    }

    val chatWallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.updateThemeConfig {
                it.copy(chatWallpaperKey = "custom_uri", chatWallpaperUri = uri.toString())
            }
        }
    }

    val tabs = listOf("Glass & Colors", "Typography", "Layout & Icons", "Chat Bubbles", "Animations")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .widthIn(max = 760.dp)
            .padding(horizontal = 14.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        LiquidGlassSurface(cornerRadius = 22.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = sonic.onSurface)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("A–Z Customization", style = MaterialTheme.typography.titleLarge, color = sonic.onSurface)
                    Text("Every change updates live", fontSize = 11.sp, color = sonic.primary)
                }
                IconButton(onClick = { viewModel.restoreDefaultTheme() }) {
                    Icon(Icons.Filled.Restore, contentDescription = "Reset theme", tint = sonic.onSurface)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Live Interactive Preview Card
        LiquidGlassSurface(isHighlighted = true) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("LIVE PREVIEW", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = sonic.primary)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                    Surface(
                        color = sonic.receivedBubble,
                        shape = RoundedCornerShape(cfg.bubbleRadiusDp.dp),
                        border = BorderStroke(0.8.dp, sonic.glassBorder)
                    ) {
                        Text(
                            text = "Hey! Liquid Glass looks crisp.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = sonic.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Surface(
                        color = sonic.sentBubble,
                        shape = RoundedCornerShape(cfg.bubbleRadiusDp.dp)
                    ) {
                        Text(
                            text = "OTP 482910 • Instant & Smooth",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            items(tabs.size) { idx ->
                FilterChip(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    label = { Text(tabs[idx], fontSize = 12.sp) },
                    modifier = Modifier.testTag("customizer_tab_$idx")
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            when (activeTab) {
                0 -> {
                    item {
                        HexPaletteSection(
                            label = "Primary Accent HEX",
                            currentHex = cfg.primaryHex,
                            onHexChange = { hex -> viewModel.updateThemeConfig { it.copy(primaryHex = hex, baseMode = "custom") } }
                        )
                    }
                    item {
                        HexPaletteSection(
                            label = "Secondary HEX",
                            currentHex = cfg.secondaryHex,
                            onHexChange = { hex -> viewModel.updateThemeConfig { it.copy(secondaryHex = hex, baseMode = "custom") } }
                        )
                    }
                    item {
                        HexPaletteSection(
                            label = "Background / Gradient Start HEX",
                            currentHex = cfg.gradientStartHex,
                            onHexChange = { hex -> viewModel.updateThemeConfig { it.copy(gradientStartHex = hex, backgroundHex = hex) } }
                        )
                    }
                    item {
                        LiquidGlassSurface {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ToggleRow("Dark Theme Palette", cfg.isDark) { d ->
                                    viewModel.updateThemeConfig {
                                        it.copy(
                                            isDark = d,
                                            fontColorHex = if (d) "#F8FAFC" else "#0F172A",
                                            backgroundHex = if (d) "#070B14" else "#F1F5F9"
                                        )
                                    }
                                }
                                ToggleRow("Use Gradient Background", cfg.useGradientBackground) { g ->
                                    viewModel.updateThemeConfig { it.copy(useGradientBackground = g) }
                                }
                                Text("Wallpaper Style", fontWeight = FontWeight.SemiBold, color = sonic.onSurface)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf("aurora" to "Aurora", "prism" to "Prism", "none" to "Solid")) { (k, label) ->
                                        FilterChip(
                                            selected = cfg.wallpaperKey == k,
                                            onClick = { viewModel.updateThemeConfig { it.copy(wallpaperKey = k) } },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.PhotoLibrary, null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick Custom Wallpaper Photo")
                                }
                            }
                        }
                    }
                    item {
                        LiquidGlassSurface {
                            Column(modifier = Modifier.padding(14.dp)) {
                                SliderControl("Surface Transparency", cfg.surfaceTransparency, 0.08f..0.95f) { v ->
                                    viewModel.updateThemeConfig { it.copy(surfaceTransparency = v) }
                                }
                                SliderControl("Glass Opacity", cfg.glassOpacity, 0.2f..1.0f) { v ->
                                    viewModel.updateThemeConfig { it.copy(glassOpacity = v) }
                                }
                                SliderControl("Background Blur Intensity", cfg.blurIntensity, 0f..40f) { v ->
                                    viewModel.updateThemeConfig { it.copy(blurIntensity = v) }
                                }
                                SliderControl("Corner Radius (${cfg.cornerRadiusDp.toInt()}dp)", cfg.cornerRadiusDp, 4f..36f) { v ->
                                    viewModel.updateThemeConfig { it.copy(cornerRadiusDp = v) }
                                }
                                SliderControl("Shadow Intensity", cfg.shadowIntensity, 0f..1f) { v ->
                                    viewModel.updateThemeConfig { it.copy(shadowIntensity = v) }
                                }
                                Text("Border Style", fontWeight = FontWeight.SemiBold, color = sonic.onSurface)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf("luminous", "subtle", "crisp", "none")) { style ->
                                        FilterChip(
                                            selected = cfg.borderStyle == style,
                                            onClick = { viewModel.updateThemeConfig { it.copy(borderStyle = style) } },
                                            label = { Text(style.replaceFirstChar { it.uppercase() }) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        LiquidGlassSurface {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("App Font Family", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(SonicFonts.availableFonts) { (key, label) ->
                                        FilterChip(
                                            selected = cfg.fontFamilyKey == key,
                                            onClick = { viewModel.updateThemeConfig { it.copy(fontFamilyKey = key) } },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                Text("Message Font", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(SonicFonts.availableFonts) { (key, label) ->
                                        FilterChip(
                                            selected = cfg.messageFontKey == key,
                                            onClick = { viewModel.updateThemeConfig { it.copy(messageFontKey = key) } },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                Text("Conversation Title Font", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(SonicFonts.availableFonts) { (key, label) ->
                                        FilterChip(
                                            selected = cfg.conversationFontKey == key,
                                            onClick = { viewModel.updateThemeConfig { it.copy(conversationFontKey = key) } },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                Text("Timestamp Font", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(SonicFonts.availableFonts) { (key, label) ->
                                        FilterChip(
                                            selected = cfg.timestampFontKey == key,
                                            onClick = { viewModel.updateThemeConfig { it.copy(timestampFontKey = key) } },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                SliderControl("Font Size Scale (${String.format("%.2fx", cfg.fontScale)})", cfg.fontScale, 0.8f..1.35f) { v ->
                                    viewModel.updateThemeConfig { it.copy(fontScale = v) }
                                }
                                Text("Font Weight", fontWeight = FontWeight.SemiBold, color = sonic.onSurface)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(400 to "Regular", 500 to "Medium", 600 to "SemiBold", 700 to "Bold").forEach { (w, lbl) ->
                                        FilterChip(
                                            selected = cfg.fontWeightLevel == w,
                                            onClick = { viewModel.updateThemeConfig { it.copy(fontWeightLevel = w) } },
                                            label = { Text(lbl, fontSize = 11.sp) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        HexPaletteSection(
                            label = "Text Color HEX",
                            currentHex = cfg.fontColorHex,
                            onHexChange = { hex -> viewModel.updateThemeConfig { it.copy(fontColorHex = hex) } }
                        )
                    }
                }

                2 -> {
                    item {
                        LiquidGlassSurface {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OptionChipGroup("Inbox Layout", listOf("cards", "list", "split"), cfg.inboxLayout) { v ->
                                    viewModel.updateThemeConfig { it.copy(inboxLayout = v) }
                                }
                                OptionChipGroup("Card Style", listOf("frosted", "elevated", "outline", "flat"), cfg.cardStyle) { v ->
                                    viewModel.updateThemeConfig { it.copy(cardStyle = v) }
                                }
                                OptionChipGroup("Navigation Style", listOf("floating_glass", "docked", "rail"), cfg.navigationStyle) { v ->
                                    viewModel.updateThemeConfig { it.copy(navigationStyle = v) }
                                }
                                OptionChipGroup("Conversation Density", listOf("compact", "comfortable", "spacious"), cfg.conversationDensity) { v ->
                                    viewModel.updateThemeConfig { it.copy(conversationDensity = v) }
                                }
                                OptionChipGroup("Icon Pack Style", listOf("filled", "outlined", "rounded"), cfg.iconPackStyle) { v ->
                                    viewModel.updateThemeConfig { it.copy(iconPackStyle = v) }
                                }
                                SliderControl("Icon Size (${cfg.iconSizeDp.toInt()}dp)", cfg.iconSizeDp, 18f..28f) { v ->
                                    viewModel.updateThemeConfig { it.copy(iconSizeDp = v) }
                                }
                                ToggleRow("Compact Inbox Mode", cfg.compactMode) { c ->
                                    viewModel.updateThemeConfig { it.copy(compactMode = c) }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        HexPaletteSection(
                            label = "Sent Bubble Color HEX",
                            currentHex = cfg.sentBubbleColorHex,
                            onHexChange = { hex -> viewModel.updateThemeConfig { it.copy(sentBubbleColorHex = hex) } }
                        )
                    }
                    item {
                        HexPaletteSection(
                            label = "Received Bubble Color HEX",
                            currentHex = cfg.receivedBubbleColorHex,
                            onHexChange = { hex -> viewModel.updateThemeConfig { it.copy(receivedBubbleColorHex = hex) } }
                        )
                    }
                    item {
                        LiquidGlassSurface {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OptionChipGroup("Bubble Shape", listOf("ios_tail", "pill", "rounded", "sharp"), cfg.bubbleShape) { v ->
                                    viewModel.updateThemeConfig { it.copy(bubbleShape = v) }
                                }
                                OptionChipGroup("Timestamp Position", listOf("below", "inline", "hidden"), cfg.timestampPosition) { v ->
                                    viewModel.updateThemeConfig { it.copy(timestampPosition = v) }
                                }
                                SliderControl("Bubble Transparency", cfg.bubbleTransparency, 0.3f..1.0f) { v ->
                                    viewModel.updateThemeConfig { it.copy(bubbleTransparency = v) }
                                }
                                SliderControl("Bubble Radius (${cfg.bubbleRadiusDp.toInt()}dp)", cfg.bubbleRadiusDp, 4f..28f) { v ->
                                    viewModel.updateThemeConfig { it.copy(bubbleRadiusDp = v) }
                                }
                                SliderControl("Message Spacing (${cfg.bubbleSpacingDp.toInt()}dp)", cfg.bubbleSpacingDp, 2f..20f) { v ->
                                    viewModel.updateThemeConfig { it.copy(bubbleSpacingDp = v) }
                                }
                                ToggleRow("Show Delivery / Read Indicators", cfg.showReadIndicators) { s ->
                                    viewModel.updateThemeConfig { it.copy(showReadIndicators = s) }
                                }
                                OutlinedButton(
                                    onClick = {
                                        chatWallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.PhotoLibrary, null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Set Chat Wallpaper Photo")
                                }
                            }
                        }
                    }
                }

                4 -> {
                    item {
                        LiquidGlassSurface {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SliderControl("Animation Speed (${String.format("%.1fx", cfg.animationSpeed)})", cfg.animationSpeed, 0.5f..2.0f) { v ->
                                    viewModel.updateThemeConfig { it.copy(animationSpeed = v) }
                                }
                                OptionChipGroup("Transition Effect", listOf("spring", "fade", "slide", "none"), cfg.transitionEffect) { v ->
                                    viewModel.updateThemeConfig { it.copy(transitionEffect = v) }
                                }
                                ToggleRow("Button Animations", cfg.buttonAnimations) { v ->
                                    viewModel.updateThemeConfig { it.copy(buttonAnimations = v) }
                                }
                                ToggleRow("Page Transitions", cfg.pageAnimations) { v ->
                                    viewModel.updateThemeConfig { it.copy(pageAnimations = v) }
                                }
                                ToggleRow("Reduce Motion", cfg.reduceMotion) { v ->
                                    viewModel.updateThemeConfig { it.copy(reduceMotion = v) }
                                }
                                ToggleRow("Disable All Animations", cfg.disableAllAnimations) { v ->
                                    viewModel.updateThemeConfig { it.copy(disableAllAnimations = v) }
                                }
                                Button(
                                    onClick = { viewModel.restoreDefaultTheme() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Reset Entire Theme to Default")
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
private fun HexPaletteSection(
    label: String,
    currentHex: String,
    onHexChange: (String) -> Unit
) {
    val sonic = LocalSonicTheme.current
    var hexText by remember(currentHex) { mutableStateOf(currentHex) }
    val presets = listOf("#00E5FF", "#3B82F6", "#10B981", "#A855F7", "#EC4899", "#F59E0B", "#070B14", "#000000", "#F8FAFC")

    LiquidGlassSurface {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, fontWeight = FontWeight.SemiBold, color = sonic.onSurface)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presets) { preset ->
                    val c = parseHexColor(preset, sonic.primary)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                width = if (currentHex.equals(preset, ignoreCase = true)) 2.5.dp else 1.dp,
                                color = if (currentHex.equals(preset, ignoreCase = true)) Color.White else sonic.glassBorder,
                                shape = CircleShape
                            )
                            .clickable {
                                hexText = preset
                                onHexChange(preset)
                            }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = hexText,
                    onValueChange = {
                        hexText = it
                        if (Regex("^#[0-9A-Fa-f]{6}$").matches(it.trim())) {
                            onHexChange(it.trim())
                        }
                    },
                    label = { Text("Custom HEX (#RRGGBB)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(parseHexColor(currentHex, sonic.primary))
                )
            }
        }
    }
}

@Composable
private fun SliderControl(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val sonic = LocalSonicTheme.current
    Column {
        Text(label, fontSize = 13.sp, color = sonic.onSurface)
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val sonic = LocalSonicTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = sonic.onSurface, fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun OptionChipGroup(title: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    val sonic = LocalSonicTheme.current
    Column {
        Text(title, fontWeight = FontWeight.SemiBold, color = sonic.onSurface, fontSize = 13.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(options) { opt ->
                FilterChip(
                    selected = selected == opt,
                    onClick = { onSelect(opt) },
                    label = { Text(opt.replace('_', ' ').replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                )
            }
        }
    }
}
