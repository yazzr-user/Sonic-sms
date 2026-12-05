package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.ThemeEntity
import com.example.domain.theme.SonicThemeConfig
import com.example.ui.theme.GlassBadgeChip
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalSonicTheme
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.SonicViewModel

@Composable
fun ThemeStoreScreen(
    viewModel: SonicViewModel,
    onBack: () -> Unit,
    onOpenCustomizer: () -> Unit
) {
    val sonic = LocalSonicTheme.current
    val context = LocalContext.current
    val themes by viewModel.themes.collectAsStateWithLifecycle()
    val activeConfig by viewModel.themeConfig.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var showSavePresetDialog by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (raw != null) viewModel.importThemeJson(raw) else viewModel.showMessage("Could not read theme file")
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(activeConfig.toJson().toByteArray(Charsets.UTF_8))
                }
                viewModel.showMessage("Exported .smsTheme file")
            }.onFailure {
                viewModel.showMessage("Export failed")
            }
        }
    }

    val filterChips = listOf("All", "Liquid Glass", "Light", "AMOLED", "Minimal", "Neon", "Custom", "Favorites")
    val filtered = remember(themes, searchQuery, selectedFilter) {
        themes.filter { t ->
            val matchesQuery = searchQuery.isBlank() ||
                t.name.contains(searchQuery, ignoreCase = true) ||
                t.author.contains(searchQuery, ignoreCase = true) ||
                t.description.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                "All" -> true
                "Favorites" -> t.isFavorite
                else -> t.category.equals(selectedFilter, ignoreCase = true)
            }
            matchesQuery && matchesFilter
        }
    }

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
                    Text("Theme Store", style = MaterialTheme.typography.titleLarge, color = sonic.onSurface)
                    Text(".smsTheme Gallery & Presets", fontSize = 11.sp, color = sonic.primary)
                }
                IconButton(onClick = { viewModel.restoreDefaultTheme() }) {
                    Icon(Icons.Filled.Restore, contentDescription = "Restore default theme", tint = sonic.onSurface)
                }
                IconButton(onClick = { viewModel.shareActiveTheme { context.startActivity(it) } }) {
                    Icon(Icons.Filled.Share, contentDescription = "Share .smsTheme", tint = sonic.primary)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Import / Export / Save Preset Action Bar
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("*/*")) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f).testTag("import_smstheme_btn")
            ) {
                Icon(Icons.Filled.FileOpen, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = {
                    val safeName = activeConfig.name.replace(Regex("[^A-Za-z0-9_-]"), "_")
                    exportLauncher.launch("$safeName.smsTheme")
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Save, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Export", fontSize = 12.sp)
            }
            Button(
                onClick = { showSavePresetDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = sonic.primary),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Add, null, tint = Color(0xFF04101A), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Preset", fontSize = 12.sp, color = Color(0xFF04101A), fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search themes...") },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = sonic.primary) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            items(filterChips) { chip ->
                FilterChip(
                    selected = selectedFilter == chip,
                    onClick = { selectedFilter = chip },
                    label = { Text(chip, fontSize = 12.sp) }
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.id }) { item ->
                ThemeCatalogCard(
                    entity = item,
                    isActive = activeConfig.id == item.id,
                    onApply = {
                        if (!item.isDownloaded) viewModel.downloadGalleryTheme(item)
                        else viewModel.applyTheme(item)
                    },
                    onFavorite = { viewModel.toggleFavoriteTheme(item) },
                    onDuplicate = { viewModel.duplicateTheme(item) },
                    onDelete = if (!item.isBuiltIn && item.isDownloaded) {
                        { viewModel.deleteTheme(item.id) }
                    } else null,
                    onCustomize = onOpenCustomizer
                )
            }
        }
    }

    if (showSavePresetDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text("Save Current Customization") },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Preset Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (presetName.isNotBlank()) {
                        viewModel.saveCustomThemePreset(presetName)
                        showSavePresetDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ThemeCatalogCard(
    entity: ThemeEntity,
    isActive: Boolean,
    onApply: () -> Unit,
    onFavorite: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: (() -> Unit)?,
    onCustomize: () -> Unit
) {
    val sonic = LocalSonicTheme.current
    val parsed = remember(entity.jsonPayload) { SonicThemeConfig.fromJson(entity.jsonPayload) ?: SonicThemeConfig() }
    val pColor = parseHexColor(parsed.primaryHex, Color.Cyan)
    val sColor = parseHexColor(parsed.secondaryHex, Color.Blue)
    val gStart = parseHexColor(parsed.gradientStartHex, Color.Black)
    val gEnd = parseHexColor(parsed.gradientEndHex, Color.DarkGray)

    LiquidGlassSurface(isHighlighted = isActive) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(entity.name, fontWeight = FontWeight.Bold, color = sonic.onSurface, fontSize = 16.sp)
                        GlassBadgeChip(text = entity.category, color = pColor)
                    }
                    Text("by ${entity.author}", fontSize = 11.sp, color = sonic.onSurfaceMuted)
                }
                IconButton(onClick = onFavorite) {
                    Icon(
                        imageVector = if (entity.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (entity.isFavorite) Color(0xFFEC4899) else sonic.onSurfaceMuted
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Live Theme Swatch Preview Strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, pColor.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .background(Brush.horizontalGradient(listOf(gStart, gEnd)))
                        .padding(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(18.dp).clip(CircleShape).background(pColor))
                        Box(Modifier.size(18.dp).clip(CircleShape).background(sColor))
                        Box(Modifier.size(18.dp).clip(CircleShape).background(parseHexColor(parsed.sentBubbleColorHex, pColor)))
                    }
                    Text(
                        text = "Sample SMS Bubble",
                        color = parseHexColor(parsed.fontColorHex, Color.White),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(entity.description, fontSize = 12.sp, color = sonic.onSurfaceMuted)
            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onApply,
                    colors = ButtonDefaults.buttonColors(containerColor = if (isActive) Color(0xFF10B981) else sonic.primary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("apply_theme_${entity.id}")
                ) {
                    Icon(
                        imageVector = when {
                            isActive -> Icons.Filled.Check
                            !entity.isDownloaded -> Icons.Filled.Download
                            else -> Icons.Filled.Check
                        },
                        contentDescription = null,
                        tint = Color(0xFF04101A),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = when {
                            isActive -> "Active"
                            !entity.isDownloaded -> "Download"
                            else -> "Apply"
                        },
                        color = Color(0xFF04101A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                if (isActive) {
                    OutlinedButton(
                        onClick = onCustomize,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Tweak", fontSize = 12.sp)
                    }
                }

                IconButton(onClick = onDuplicate) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate theme", tint = sonic.onSurfaceMuted)
                }

                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete theme", tint = Color(0xFFEF4444))
                    }
                }
            }
        }
    }
}
