package com.example.data.repository

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.dao.ThemeDao
import com.example.data.local.entity.ThemeEntity
import com.example.data.preferences.SettingsRepository
import com.example.domain.theme.BuiltInThemes
import com.example.domain.theme.SonicThemeConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class ThemeRepository(
    private val context: Context,
    private val themeDao: ThemeDao,
    private val settingsRepo: SettingsRepository
) {
    val allThemes: Flow<List<ThemeEntity>> = themeDao.observeAll()
    val activeThemeConfig: Flow<SonicThemeConfig> = settingsRepo.activeThemeConfigFlow

    suspend fun applyTheme(themeEntity: ThemeEntity): Boolean {
        val parsed = SonicThemeConfig.fromJson(themeEntity.jsonPayload) ?: return false
        settingsRepo.setActiveThemeConfig(parsed.copy(id = themeEntity.id))
        return true
    }

    suspend fun applyThemeConfig(config: SonicThemeConfig) {
        settingsRepo.setActiveThemeConfig(config)
    }

    suspend fun updateLiveConfig(transform: (SonicThemeConfig) -> SonicThemeConfig) {
        settingsRepo.updateActiveThemeConfig(transform)
    }

    suspend fun saveCustomPreset(name: String, config: SonicThemeConfig): ThemeEntity {
        val newId = "custom_${System.currentTimeMillis()}"
        val savedConfig = config.copy(
            id = newId,
            name = name.trim().ifBlank { "Custom Preset" },
            author = "You",
            category = "Custom"
        )
        val entity = ThemeEntity(
            id = newId,
            name = savedConfig.name,
            author = savedConfig.author,
            category = savedConfig.category,
            description = savedConfig.description,
            isBuiltIn = false,
            isFavorite = true,
            isDownloaded = true,
            jsonPayload = savedConfig.toJson()
        )
        themeDao.upsert(entity)
        settingsRepo.setActiveThemeConfig(savedConfig)
        return entity
    }

    suspend fun duplicateTheme(source: ThemeEntity): ThemeEntity? {
        val parsed = SonicThemeConfig.fromJson(source.jsonPayload) ?: return null
        val newId = "copy_${System.currentTimeMillis()}"
        val dupConfig = parsed.copy(id = newId, name = "${parsed.name} Copy", category = "Custom")
        val entity = ThemeEntity(
            id = newId,
            name = dupConfig.name,
            author = dupConfig.author,
            category = dupConfig.category,
            description = dupConfig.description,
            isBuiltIn = false,
            isFavorite = false,
            isDownloaded = true,
            jsonPayload = dupConfig.toJson()
        )
        themeDao.upsert(entity)
        return entity
    }

    suspend fun markDownloaded(theme: ThemeEntity) {
        themeDao.upsert(theme.copy(isDownloaded = true, updatedAt = System.currentTimeMillis()))
    }

    suspend fun toggleFavorite(id: String, currentFavorite: Boolean) {
        themeDao.setFavorite(id, !currentFavorite)
    }

    suspend fun deleteTheme(id: String) {
        val active = settingsRepo.getThemeSnapshot()
        themeDao.deleteCustomOrImported(id)
        if (active.id == id) {
            restoreDefaultTheme()
        }
    }

    suspend fun restoreDefaultTheme() {
        settingsRepo.setActiveThemeConfig(BuiltInThemes.liquidGlassAurora)
    }

    suspend fun importSmsThemeJson(rawJson: String): Result<ThemeEntity> = withContext(Dispatchers.IO) {
        val parsed = SonicThemeConfig.fromJson(rawJson)
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid .smsTheme format"))
        val importId = "imported_${System.currentTimeMillis()}"
        val clean = parsed.copy(id = importId)
        val entity = ThemeEntity(
            id = importId,
            name = clean.name,
            author = clean.author,
            category = clean.category,
            description = clean.description,
            isBuiltIn = false,
            isFavorite = false,
            isDownloaded = true,
            jsonPayload = clean.toJson()
        )
        themeDao.upsert(entity)
        Result.success(entity)
    }

    suspend fun createShareThemeIntent(theme: SonicThemeConfig): Intent = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = theme.name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "sonic_theme" }
        val outFile = File(exportDir, "$safeName.smsTheme")
        outFile.writeText(theme.toJson())
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${theme.name} (.smsTheme)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
