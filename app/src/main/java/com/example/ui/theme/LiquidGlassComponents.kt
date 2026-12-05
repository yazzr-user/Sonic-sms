package com.example.ui.theme

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SonicWallpaperBackground(
    modifier: Modifier = Modifier,
    wallpaperOverrideKey: String? = null,
    wallpaperOverrideUri: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val sonic = LocalSonicTheme.current
    val cfg = sonic.config
    val key = wallpaperOverrideKey?.takeIf { it != "inherit" } ?: cfg.wallpaperKey
    val customUri = wallpaperOverrideUri?.takeIf { it.isNotBlank() } ?: cfg.customWallpaperUri
    val context = LocalContext.current

    val customBitmap = produceState<ImageBitmap?>(initialValue = null, customUri, key) {
        value = if (key == "custom_uri" && customUri.isNotBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = 2
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    context.contentResolver.openInputStream(Uri.parse(customUri))?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        } else {
            null
        }
    }

    val blurModifier = if (!sonic.lowPerformanceMode && sonic.effectiveBlurDp > 2f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur((sonic.effectiveBlurDp * 0.2f).coerceAtMost(8f).dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (cfg.useGradientBackground) {
                    Brush.verticalGradient(listOf(sonic.gradientStart, sonic.gradientEnd))
                } else {
                    Brush.verticalGradient(listOf(sonic.background, sonic.background))
                }
            )
    ) {
        when (key) {
            "aurora" -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_aurora),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = if (cfg.isDark) 0.55f else 0.22f,
                    modifier = Modifier.fillMaxSize().then(blurModifier)
                )
            }
            "prism" -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_prism),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = if (cfg.isDark) 0.26f else 0.72f,
                    modifier = Modifier.fillMaxSize().then(blurModifier)
                )
            }
            "custom_uri" -> {
                customBitmap.value?.let { bmp ->
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = if (cfg.isDark) 0.5f else 0.65f,
                        modifier = Modifier.fillMaxSize().then(blurModifier)
                    )
                }
            }
        }

        // Subtle glass ambient glow when not in AMOLED/Low-Perf mode
        if (!sonic.lowPerformanceMode && cfg.baseMode != "amoled") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                sonic.primary.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        content()
    }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = LocalSonicTheme.current.config.cornerRadiusDp.dp,
    isHighlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val sonic = LocalSonicTheme.current
    val cfg = sonic.config
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    val bgBrush = remember(
        cfg.cardStyle, cfg.glassOpacity, cfg.surfaceTransparency, cfg.isDark,
        sonic.glassSurface, isHighlighted
    ) {
        when (cfg.cardStyle) {
            "flat" -> Brush.linearGradient(listOf(sonic.glassSurface, sonic.glassSurface))
            "outline" -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
            else -> {
                val topAlpha = (cfg.glassOpacity * cfg.surfaceTransparency).coerceIn(0.08f, 0.94f)
                val botAlpha = (topAlpha * 0.65f).coerceIn(0.05f, 0.90f)
                val base = if (cfg.isDark) Color(0xFF1A2844) else Color.White
                Brush.linearGradient(
                    listOf(
                        base.copy(alpha = if (isHighlighted) (topAlpha + 0.14f).coerceAtMost(0.95f) else topAlpha),
                        base.copy(alpha = botAlpha)
                    )
                )
            }
        }
    }

    val borderBrush = remember(
        isHighlighted, cfg.borderStyle, sonic.primary, sonic.secondary, sonic.glassBorder
    ) {
        if (isHighlighted) {
            Brush.linearGradient(listOf(sonic.primary.copy(alpha = 0.85f), sonic.secondary.copy(alpha = 0.55f)))
        } else if (cfg.borderStyle == "none") {
            Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        } else {
            Brush.linearGradient(
                listOf(
                    sonic.glassBorder,
                    sonic.glassBorder.copy(alpha = (sonic.glassBorder.alpha * 0.35f))
                )
            )
        }
    }

    val shadowMod = if (!sonic.lowPerformanceMode && sonic.effectiveShadowAlpha >= 0.15f && cfg.cardStyle != "flat") {
        Modifier.shadow(
            elevation = (8f * sonic.effectiveShadowAlpha).dp,
            shape = shape,
            ambientColor = sonic.primary.copy(alpha = 0.18f),
            spotColor = Color.Black.copy(alpha = 0.32f)
        )
    } else {
        Modifier
    }

    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(shadowMod)
            .clip(shape)
            .background(bgBrush)
            .border(BorderStroke(1.dp, borderBrush), shape)
            .then(clickMod),
        content = content
    )
}

data class SonicNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0
)

@Composable
fun LiquidGlassBottomNav(
    tabs: List<SonicNavTab>,
    currentRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sonic = LocalSonicTheme.current
    val isDocked = sonic.config.navigationStyle == "docked"
    val outerPadding = if (isDocked) 0.dp else 14.dp
    val corner = if (isDocked) 0.dp else 30.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = outerPadding, vertical = if (isDocked) 0.dp else 8.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            cornerRadius = corner,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val itemColor = if (selected) sonic.primary else sonic.onSurfaceMuted
                    val pillColor = if (selected) sonic.primary.copy(alpha = 0.16f) else Color.Transparent

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(pillColor)
                            .clickable { onSelect(tab.route) }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                            .testTag("nav_${tab.route}")
                    ) {
                        BadgedBox(
                            badge = {
                                if (tab.badgeCount > 0) {
                                    Badge(
                                        containerColor = sonic.primary,
                                        contentColor = Color(0xFF04101A)
                                    ) {
                                        Text(
                                            text = if (tab.badgeCount > 99) "99+" else tab.badgeCount.toString(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = itemColor,
                                modifier = Modifier.size(sonic.config.iconSizeDp.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = itemColor,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

object CategoryIconMapper {
    val availableIconKeys = listOf(
        "person", "key", "bank", "payments", "campaign", "local_offer",
        "warning", "receipt", "local_shipping", "flight", "block", "gpp_maybe",
        "help_outline", "star", "work", "bolt", "shield", "shopping_bag", "home", "school", "chat"
    )

    fun iconForKey(key: String): ImageVector {
        return when (key) {
            "person" -> Icons.Filled.Person
            "key" -> Icons.Filled.Key
            "bank" -> Icons.Filled.AccountBalance
            "payments" -> Icons.Filled.Payments
            "campaign" -> Icons.Filled.Campaign
            "local_offer" -> Icons.Filled.LocalOffer
            "warning" -> Icons.Filled.Warning
            "receipt" -> Icons.Filled.Receipt
            "local_shipping" -> Icons.Filled.LocalShipping
            "flight" -> Icons.Filled.Flight
            "block" -> Icons.Filled.Block
            "gpp_maybe" -> Icons.Filled.GppMaybe
            "help_outline" -> Icons.Filled.HelpOutline
            "star" -> Icons.Filled.Star
            "work" -> Icons.Filled.Work
            "bolt" -> Icons.Filled.Bolt
            "shield" -> Icons.Filled.Shield
            "shopping_bag" -> Icons.Filled.ShoppingBag
            "home" -> Icons.Filled.Home
            "school" -> Icons.Filled.School
            "chat" -> Icons.AutoMirrored.Filled.Chat
            else -> Icons.Filled.AutoAwesome
        }
    }
}

@Composable
fun GlassBadgeChip(
    text: String,
    color: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                color = color,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ContactAvatarBadge(
    name: String,
    accentColor: Color,
    isBlocked: Boolean = false,
    size: Dp = 46.dp
) {
    val initials = name.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "#" }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        (if (isBlocked) Color(0xFFEF4444) else accentColor).copy(alpha = 0.32f),
                        (if (isBlocked) Color(0xFF991B1B) else accentColor).copy(alpha = 0.12f)
                    )
                )
            )
            .border(1.dp, (if (isBlocked) Color(0xFFEF4444) else accentColor).copy(alpha = 0.55f), CircleShape)
    ) {
        Text(
            text = initials,
            color = if (isBlocked) Color(0xFFFCA5A5) else accentColor,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.36f).sp
        )
    }
}
