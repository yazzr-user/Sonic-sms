package com.example.domain.theme

import androidx.compose.runtime.Immutable
import com.example.data.local.entity.ThemeEntity
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class SonicThemeConfig(
    // Metadata
    val id: String = "liquid_glass_aurora",
    val name: String = "Liquid Aurora",
    val author: String = "Sonic Studio",
    val category: String = "Liquid Glass",
    val description: String = "Translucent iOS-inspired frosted sapphire glass with glowing cyan accents.",
    val baseMode: String = "liquid_glass", // liquid_glass, dark, amoled, light, custom
    val isDark: Boolean = true,

    // Colors & Gradients
    val primaryHex: String = "#00E5FF",
    val secondaryHex: String = "#3B82F6",
    val accentHex: String = "#38BDF8",
    val backgroundHex: String = "#070B14",
    val gradientStartHex: String = "#0B162C",
    val gradientEndHex: String = "#050811",
    val useGradientBackground: Boolean = true,
    val wallpaperKey: String = "aurora", // none, aurora, prism, custom_uri
    val customWallpaperUri: String = "",

    // Glass & Surfaces
    val surfaceTransparency: Float = 0.24f, // 0.08..0.95
    val blurIntensity: Float = 22f,         // 0..40 dp
    val glassOpacity: Float = 0.68f,        // 0.2..1.0
    val cornerRadiusDp: Float = 24f,        // 4..36 dp
    val shadowIntensity: Float = 0.45f,     // 0.0..1.0
    val borderStyle: String = "luminous",   // luminous, subtle, crisp, none

    // Typography
    val fontFamilyKey: String = "plus_jakarta_sans", // plus_jakarta_sans, outfit, inter, jetbrains_mono, playfair_display, system
    val messageFontKey: String = "inter",
    val conversationFontKey: String = "plus_jakarta_sans",
    val timestampFontKey: String = "jetbrains_mono",
    val fontScale: Float = 1.0f,            // 0.85..1.35
    val fontWeightLevel: Int = 500,         // 400, 500, 600, 700
    val fontColorHex: String = "#F8FAFC",

    // Layout & Icons
    val inboxLayout: String = "cards",      // cards, list, split
    val conversationLayout: String = "standard", // standard, compact, airy
    val cardStyle: String = "frosted",      // frosted, elevated, outline, flat
    val bubbleShape: String = "ios_tail",   // ios_tail, pill, rounded, sharp
    val bubbleSpacingDp: Float = 8f,        // 2..20
    val navigationStyle: String = "floating_glass", // floating_glass, docked, rail
    val tabPosition: String = "bottom",     // bottom, top
    val iconSizeDp: Float = 22f,            // 18..28
    val conversationDensity: String = "comfortable", // compact, comfortable, spacious
    val compactMode: Boolean = false,
    val iconPackStyle: String = "filled",   // filled, outlined, rounded

    // Chat Customization
    val sentBubbleColorHex: String = "#0EA5E9",
    val receivedBubbleColorHex: String = "#162033",
    val bubbleTransparency: Float = 0.86f,  // 0.3..1.0
    val bubbleRadiusDp: Float = 20f,        // 4..28
    val chatWallpaperKey: String = "inherit", // inherit, none, aurora, prism, custom_uri
    val chatWallpaperUri: String = "",
    val timestampPosition: String = "below", // below, inline, hidden
    val showReadIndicators: Boolean = true,

    // Animations
    val animationSpeed: Float = 1.0f,       // 0.5..2.0 (higher = faster)
    val transitionEffect: String = "spring", // spring, fade, slide, none
    val buttonAnimations: Boolean = true,
    val pageAnimations: Boolean = true,
    val reduceMotion: Boolean = false,
    val disableAllAnimations: Boolean = false,

    // Custom Category Colors override map
    val categoryColorOverrides: Map<String, String> = emptyMap()
) {
    fun toJson(): String {
        val overridesObj = JSONObject()
        categoryColorOverrides.forEach { (k, v) -> overridesObj.put(k, v) }
        return JSONObject().apply {
            put("schemaVersion", 1)
            put("id", id)
            put("name", name)
            put("author", author)
            put("category", category)
            put("description", description)
            put("baseMode", baseMode)
            put("isDark", isDark)
            put("primaryHex", primaryHex)
            put("secondaryHex", secondaryHex)
            put("accentHex", accentHex)
            put("backgroundHex", backgroundHex)
            put("gradientStartHex", gradientStartHex)
            put("gradientEndHex", gradientEndHex)
            put("useGradientBackground", useGradientBackground)
            put("wallpaperKey", wallpaperKey)
            put("customWallpaperUri", customWallpaperUri)
            put("surfaceTransparency", surfaceTransparency.toDouble())
            put("blurIntensity", blurIntensity.toDouble())
            put("glassOpacity", glassOpacity.toDouble())
            put("cornerRadiusDp", cornerRadiusDp.toDouble())
            put("shadowIntensity", shadowIntensity.toDouble())
            put("borderStyle", borderStyle)
            put("fontFamilyKey", fontFamilyKey)
            put("messageFontKey", messageFontKey)
            put("conversationFontKey", conversationFontKey)
            put("timestampFontKey", timestampFontKey)
            put("fontScale", fontScale.toDouble())
            put("fontWeightLevel", fontWeightLevel)
            put("fontColorHex", fontColorHex)
            put("inboxLayout", inboxLayout)
            put("conversationLayout", conversationLayout)
            put("cardStyle", cardStyle)
            put("bubbleShape", bubbleShape)
            put("bubbleSpacingDp", bubbleSpacingDp.toDouble())
            put("navigationStyle", navigationStyle)
            put("tabPosition", tabPosition)
            put("iconSizeDp", iconSizeDp.toDouble())
            put("conversationDensity", conversationDensity)
            put("compactMode", compactMode)
            put("iconPackStyle", iconPackStyle)
            put("sentBubbleColorHex", sentBubbleColorHex)
            put("receivedBubbleColorHex", receivedBubbleColorHex)
            put("bubbleTransparency", bubbleTransparency.toDouble())
            put("bubbleRadiusDp", bubbleRadiusDp.toDouble())
            put("chatWallpaperKey", chatWallpaperKey)
            put("chatWallpaperUri", chatWallpaperUri)
            put("timestampPosition", timestampPosition)
            put("showReadIndicators", showReadIndicators)
            put("animationSpeed", animationSpeed.toDouble())
            put("transitionEffect", transitionEffect)
            put("buttonAnimations", buttonAnimations)
            put("pageAnimations", pageAnimations)
            put("reduceMotion", reduceMotion)
            put("disableAllAnimations", disableAllAnimations)
            put("categoryColorOverrides", overridesObj)
        }.toString(2)
    }

    companion object {
        private val HEX_REGEX = Regex("^#[0-9A-Fa-f]{6,8}$")

        fun sanitizeHex(hex: String?, fallback: String): String {
            return if (hex != null && HEX_REGEX.matches(hex.trim())) hex.trim() else fallback
        }

        fun fromJson(raw: String): SonicThemeConfig? {
            return try {
                val obj = JSONObject(raw)
                // Security validation: reject unexpected script payloads or excessively huge files
                if (raw.length > 150_000) return null
                val name = obj.optString("name", "").trim()
                if (name.isBlank()) return null
                val d = SonicThemeConfig()

                val overrides = mutableMapOf<String, String>()
                val overridesJson = obj.optJSONObject("categoryColorOverrides")
                if (overridesJson != null) {
                    val keys = overridesJson.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = overridesJson.optString(k)
                        if (HEX_REGEX.matches(v)) overrides[k] = v
                    }
                }

                SonicThemeConfig(
                    id = obj.optString("id", "imported_${System.currentTimeMillis()}").take(64),
                    name = name.take(48),
                    author = obj.optString("author", "Community").take(48),
                    category = obj.optString("category", "Custom").take(32),
                    description = obj.optString("description", "Custom Sonic SMS theme").take(180),
                    baseMode = obj.optString("baseMode", d.baseMode),
                    isDark = obj.optBoolean("isDark", d.isDark),
                    primaryHex = sanitizeHex(obj.optString("primaryHex"), d.primaryHex),
                    secondaryHex = sanitizeHex(obj.optString("secondaryHex"), d.secondaryHex),
                    accentHex = sanitizeHex(obj.optString("accentHex"), d.accentHex),
                    backgroundHex = sanitizeHex(obj.optString("backgroundHex"), d.backgroundHex),
                    gradientStartHex = sanitizeHex(obj.optString("gradientStartHex"), d.gradientStartHex),
                    gradientEndHex = sanitizeHex(obj.optString("gradientEndHex"), d.gradientEndHex),
                    useGradientBackground = obj.optBoolean("useGradientBackground", d.useGradientBackground),
                    wallpaperKey = obj.optString("wallpaperKey", d.wallpaperKey),
                    customWallpaperUri = obj.optString("customWallpaperUri", ""),
                    surfaceTransparency = obj.optDouble("surfaceTransparency", d.surfaceTransparency.toDouble()).toFloat().coerceIn(0.05f, 0.98f),
                    blurIntensity = obj.optDouble("blurIntensity", d.blurIntensity.toDouble()).toFloat().coerceIn(0f, 40f),
                    glassOpacity = obj.optDouble("glassOpacity", d.glassOpacity.toDouble()).toFloat().coerceIn(0.15f, 1.0f),
                    cornerRadiusDp = obj.optDouble("cornerRadiusDp", d.cornerRadiusDp.toDouble()).toFloat().coerceIn(4f, 36f),
                    shadowIntensity = obj.optDouble("shadowIntensity", d.shadowIntensity.toDouble()).toFloat().coerceIn(0f, 1f),
                    borderStyle = obj.optString("borderStyle", d.borderStyle),
                    fontFamilyKey = obj.optString("fontFamilyKey", d.fontFamilyKey),
                    messageFontKey = obj.optString("messageFontKey", d.messageFontKey),
                    conversationFontKey = obj.optString("conversationFontKey", d.conversationFontKey),
                    timestampFontKey = obj.optString("timestampFontKey", d.timestampFontKey),
                    fontScale = obj.optDouble("fontScale", d.fontScale.toDouble()).toFloat().coerceIn(0.8f, 1.4f),
                    fontWeightLevel = obj.optInt("fontWeightLevel", d.fontWeightLevel).coerceIn(300, 800),
                    fontColorHex = sanitizeHex(obj.optString("fontColorHex"), d.fontColorHex),
                    inboxLayout = obj.optString("inboxLayout", d.inboxLayout),
                    conversationLayout = obj.optString("conversationLayout", d.conversationLayout),
                    cardStyle = obj.optString("cardStyle", d.cardStyle),
                    bubbleShape = obj.optString("bubbleShape", d.bubbleShape),
                    bubbleSpacingDp = obj.optDouble("bubbleSpacingDp", d.bubbleSpacingDp.toDouble()).toFloat().coerceIn(2f, 24f),
                    navigationStyle = obj.optString("navigationStyle", d.navigationStyle),
                    tabPosition = obj.optString("tabPosition", d.tabPosition),
                    iconSizeDp = obj.optDouble("iconSizeDp", d.iconSizeDp.toDouble()).toFloat().coerceIn(16f, 32f),
                    conversationDensity = obj.optString("conversationDensity", d.conversationDensity),
                    compactMode = obj.optBoolean("compactMode", d.compactMode),
                    iconPackStyle = obj.optString("iconPackStyle", d.iconPackStyle),
                    sentBubbleColorHex = sanitizeHex(obj.optString("sentBubbleColorHex"), d.sentBubbleColorHex),
                    receivedBubbleColorHex = sanitizeHex(obj.optString("receivedBubbleColorHex"), d.receivedBubbleColorHex),
                    bubbleTransparency = obj.optDouble("bubbleTransparency", d.bubbleTransparency.toDouble()).toFloat().coerceIn(0.2f, 1.0f),
                    bubbleRadiusDp = obj.optDouble("bubbleRadiusDp", d.bubbleRadiusDp.toDouble()).toFloat().coerceIn(4f, 32f),
                    chatWallpaperKey = obj.optString("chatWallpaperKey", d.chatWallpaperKey),
                    chatWallpaperUri = obj.optString("chatWallpaperUri", ""),
                    timestampPosition = obj.optString("timestampPosition", d.timestampPosition),
                    showReadIndicators = obj.optBoolean("showReadIndicators", d.showReadIndicators),
                    animationSpeed = obj.optDouble("animationSpeed", d.animationSpeed.toDouble()).toFloat().coerceIn(0.5f, 2.5f),
                    transitionEffect = obj.optString("transitionEffect", d.transitionEffect),
                    buttonAnimations = obj.optBoolean("buttonAnimations", d.buttonAnimations),
                    pageAnimations = obj.optBoolean("pageAnimations", d.pageAnimations),
                    reduceMotion = obj.optBoolean("reduceMotion", d.reduceMotion),
                    disableAllAnimations = obj.optBoolean("disableAllAnimations", d.disableAllAnimations),
                    categoryColorOverrides = overrides
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}

object BuiltInThemes {
    val liquidGlassAurora = SonicThemeConfig()

    val frostedPrismLight = SonicThemeConfig(
        id = "frosted_prism_light",
        name = "Frosted Prism",
        author = "Sonic Studio",
        category = "Light",
        description = "Luminous daylight frosted glass with pastel cyan refraction and crisp slate ink.",
        baseMode = "light",
        isDark = false,
        primaryHex = "#0284C7",
        secondaryHex = "#6366F1",
        accentHex = "#0EA5E9",
        backgroundHex = "#F1F5F9",
        gradientStartHex = "#E0F2FE",
        gradientEndHex = "#F8FAFC",
        wallpaperKey = "prism",
        surfaceTransparency = 0.72f,
        blurIntensity = 20f,
        glassOpacity = 0.78f,
        fontColorHex = "#0F172A",
        sentBubbleColorHex = "#0284C7",
        receivedBubbleColorHex = "#FFFFFF",
        borderStyle = "luminous"
    )

    val amoledObsidian = SonicThemeConfig(
        id = "amoled_obsidian",
        name = "Obsidian OLED",
        author = "Sonic Studio",
        category = "AMOLED",
        description = "True #000000 pixel-off AMOLED canvas with razor-sharp electric cyan accents.",
        baseMode = "amoled",
        isDark = true,
        primaryHex = "#00E5FF",
        secondaryHex = "#22D3EE",
        accentHex = "#38BDF8",
        backgroundHex = "#000000",
        gradientStartHex = "#000000",
        gradientEndHex = "#000000",
        useGradientBackground = false,
        wallpaperKey = "none",
        surfaceTransparency = 0.14f,
        blurIntensity = 12f,
        glassOpacity = 0.85f,
        shadowIntensity = 0f,
        borderStyle = "subtle",
        fontColorHex = "#F8FAFC",
        sentBubbleColorHex = "#0891B2",
        receivedBubbleColorHex = "#111318"
    )

    val midnightCarbon = SonicThemeConfig(
        id = "midnight_carbon",
        name = "Midnight Carbon",
        author = "Sonic Studio",
        category = "Minimal",
        description = "Clean matte slate dark mode engineered for zero distraction and instant clarity.",
        baseMode = "dark",
        isDark = true,
        primaryHex = "#60A5FA",
        secondaryHex = "#818CF8",
        accentHex = "#38BDF8",
        backgroundHex = "#0F172A",
        gradientStartHex = "#1E293B",
        gradientEndHex = "#0F172A",
        wallpaperKey = "none",
        surfaceTransparency = 0.35f,
        blurIntensity = 10f,
        glassOpacity = 0.90f,
        fontFamilyKey = "inter",
        fontColorHex = "#F1F5F9",
        sentBubbleColorHex = "#2563EB",
        receivedBubbleColorHex = "#1E293B"
    )

    val neonCyberGlass = SonicThemeConfig(
        id = "neon_cyber_glass",
        name = "Cyber Pulse",
        author = "Sonic Studio",
        category = "Neon",
        description = "Vibrant ultraviolet & emerald glass surfaces with geometric Outfit typography.",
        baseMode = "liquid_glass",
        isDark = true,
        primaryHex = "#10B981",
        secondaryHex = "#A855F7",
        accentHex = "#34D399",
        backgroundHex = "#090714",
        gradientStartHex = "#180B33",
        gradientEndHex = "#051412",
        wallpaperKey = "aurora",
        fontFamilyKey = "outfit",
        conversationFontKey = "outfit",
        fontColorHex = "#ECFDF5",
        sentBubbleColorHex = "#059669",
        receivedBubbleColorHex = "#1E1633"
    )

    // Offline-available downloadable gallery catalog (validated JSON, zero executable code)
    val downloadableGallery: List<SonicThemeConfig> = listOf(
        SonicThemeConfig(
            id = "gallery_nordic_ice",
            name = "Nordic Ice",
            author = "Vero Glassworks",
            category = "Liquid Glass",
            description = "Cool arctic mist gradients with ultra-rounded pill message bubbles.",
            baseMode = "light",
            isDark = false,
            primaryHex = "#0369A1",
            secondaryHex = "#0D9488",
            accentHex = "#0284C7",
            backgroundHex = "#ECFDF5",
            gradientStartHex = "#E0F2FE",
            gradientEndHex = "#CCFBF1",
            wallpaperKey = "prism",
            bubbleShape = "pill",
            bubbleRadiusDp = 26f,
            fontColorHex = "#0F172A",
            sentBubbleColorHex = "#0369A1",
            receivedBubbleColorHex = "#FFFFFF"
        ),
        SonicThemeConfig(
            id = "gallery_solar_amber",
            name = "Solar Amber",
            author = "Helios UI",
            category = "Minimal",
            description = "Warm sunset gold accents on deep espresso glass with editorial serif titles.",
            baseMode = "dark",
            isDark = true,
            primaryHex = "#F59E0B",
            secondaryHex = "#FB7185",
            accentHex = "#FBBF24",
            backgroundHex = "#120D09",
            gradientStartHex = "#29180B",
            gradientEndHex = "#0C0907",
            wallpaperKey = "none",
            fontFamilyKey = "playfair_display",
            messageFontKey = "inter",
            fontColorHex = "#FEF3C7",
            sentBubbleColorHex = "#D97706",
            receivedBubbleColorHex = "#241911"
        ),
        SonicThemeConfig(
            id = "gallery_terminal_mono",
            name = "Terminal Mono",
            author = "Kernel Lab",
            category = "AMOLED",
            description = "Developer-grade monospace typography on pure black with sharp corners.",
            baseMode = "amoled",
            isDark = true,
            primaryHex = "#22C55E",
            secondaryHex = "#14B8A6",
            accentHex = "#4ADE80",
            backgroundHex = "#000000",
            gradientStartHex = "#000000",
            gradientEndHex = "#000000",
            useGradientBackground = false,
            wallpaperKey = "none",
            cornerRadiusDp = 8f,
            bubbleRadiusDp = 8f,
            bubbleShape = "sharp",
            fontFamilyKey = "jetbrains_mono",
            messageFontKey = "jetbrains_mono",
            conversationFontKey = "jetbrains_mono",
            fontColorHex = "#DCFCE7",
            sentBubbleColorHex = "#15803D",
            receivedBubbleColorHex = "#0A140D"
        )
    )

    val allBuiltIn: List<SonicThemeConfig> = listOf(
        liquidGlassAurora,
        frostedPrismLight,
        amoledObsidian,
        midnightCarbon,
        neonCyberGlass
    )

    fun allEntities(): List<ThemeEntity> {
        return allBuiltIn.map { cfg ->
            ThemeEntity(
                id = cfg.id,
                name = cfg.name,
                author = cfg.author,
                category = cfg.category,
                description = cfg.description,
                isBuiltIn = true,
                isFavorite = cfg.id == liquidGlassAurora.id,
                isDownloaded = true,
                jsonPayload = cfg.toJson()
            )
        } + downloadableGallery.map { cfg ->
            ThemeEntity(
                id = cfg.id,
                name = cfg.name,
                author = cfg.author,
                category = cfg.category,
                description = cfg.description,
                isBuiltIn = false,
                isFavorite = false,
                isDownloaded = false,
                jsonPayload = cfg.toJson()
            )
        }
    }
}
