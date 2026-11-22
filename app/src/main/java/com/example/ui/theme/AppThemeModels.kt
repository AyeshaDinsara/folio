package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(raw: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SYSTEM
    }
}

data class AppColorPalette(
    val id: String,
    val name: String,
    val subtitle: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val lightBackgroundHex: Long,
    val lightSurfaceHex: Long,
    val darkBackgroundHex: Long,
    val darkSurfaceHex: Long,
    val isCustom: Boolean = false,
    val preferredDarkMode: Boolean? = null,
) {
    val previewBackgroundHex: Long
        get() = if (preferredDarkMode == true) darkBackgroundHex else lightBackgroundHex

    val previewSurfaceHex: Long
        get() = if (preferredDarkMode == true) darkSurfaceHex else lightSurfaceHex
}

object BlogColorPalettes {
    val FOLIO_EMERALD = AppColorPalette(
        id = "folio_emerald",
        name = "Folio Emerald",
        subtitle = "Warm parchment & forest green",
        primaryHex = 0xFF14533C,
        secondaryHex = 0xFFB47B1B,
        lightBackgroundHex = 0xFFFAF8F4,
        lightSurfaceHex = 0xFFFFFFFF,
        darkBackgroundHex = 0xFF111412,
        darkSurfaceHex = 0xFF1A1F1C,
        preferredDarkMode = false,
    )

    // InspoAI Blog: Charcoal & Electric Blue (#0F172A, #1E293B, #3B82F6, #60A5FA)
    val CHARCOAL_ELECTRIC_BLUE = AppColorPalette(
        id = "charcoal_electric_blue",
        name = "Charcoal & Electric Blue",
        subtitle = "Dark standard • Fintech & dashboards",
        primaryHex = 0xFF3B82F6,
        secondaryHex = 0xFF60A5FA,
        lightBackgroundHex = 0xFFF1F5F9,
        lightSurfaceHex = 0xFFFFFFFF,
        darkBackgroundHex = 0xFF0F172A,
        darkSurfaceHex = 0xFF1E293B,
        preferredDarkMode = true,
    )

    // InspoAI Blog: Off-White & Vibrant Coral (#FFF7ED, #FFFFFF, #F97316, #FB923C)
    val OFFWHITE_CORAL = AppColorPalette(
        id = "offwhite_coral",
        name = "Off-White & Vibrant Coral",
        subtitle = "Fresh consumer • Warm & energetic",
        primaryHex = 0xFFF97316,
        secondaryHex = 0xFFFB923C,
        lightBackgroundHex = 0xFFFFF7ED,
        lightSurfaceHex = 0xFFFFFFFF,
        darkBackgroundHex = 0xFF1C1917,
        darkSurfaceHex = 0xFF292524,
        preferredDarkMode = false,
    )

    // InspoAI Blog: Pure White & Deep Indigo (#FFFFFF, #F8FAFC, #4F46E5, #818CF8)
    val WHITE_DEEP_INDIGO = AppColorPalette(
        id = "white_deep_indigo",
        name = "White & Deep Indigo",
        subtitle = "Enterprise & productivity • Crisp contrast",
        primaryHex = 0xFF4F46E5,
        secondaryHex = 0xFF818CF8,
        lightBackgroundHex = 0xFFFFFFFF,
        lightSurfaceHex = 0xFFF8FAFC,
        darkBackgroundHex = 0xFF0F172A,
        darkSurfaceHex = 0xFF1E293B,
        preferredDarkMode = false,
    )

    // InspoAI Blog: Sage & Soft Neutrals (#F4F7F4, #FFFFFF, #2D6A4F, #52B788)
    val SAGE_NEUTRALS = AppColorPalette(
        id = "sage_neutrals",
        name = "Sage & Soft Neutrals",
        subtitle = "Calm tracking • Soft organic balance",
        primaryHex = 0xFF2D6A4F,
        secondaryHex = 0xFF52B788,
        lightBackgroundHex = 0xFFF4F7F4,
        lightSurfaceHex = 0xFFFFFFFF,
        darkBackgroundHex = 0xFF101C16,
        darkSurfaceHex = 0xFF1B2B22,
        preferredDarkMode = false,
    )

    val all: List<AppColorPalette> = listOf(
        CHARCOAL_ELECTRIC_BLUE,
        OFFWHITE_CORAL,
        WHITE_DEEP_INDIGO,
        SAGE_NEUTRALS,
        FOLIO_EMERALD,
    )
}

data class AppThemeSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val selectedPaletteId: String = BlogColorPalettes.FOLIO_EMERALD.id,
    val customPalettes: List<AppColorPalette> = emptyList(),
) {
    val allPalettes: List<AppColorPalette>
        get() = BlogColorPalettes.all + customPalettes

    val activePalette: AppColorPalette
        get() = allPalettes.firstOrNull { it.id == selectedPaletteId }
            ?: BlogColorPalettes.FOLIO_EMERALD
}

object ThemeColorUtils {
    fun parseHexColor(raw: String): Long? {
        val cleaned = raw.trim().removePrefix("#")
        if (cleaned.length != 6 || !cleaned.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
            return null
        }
        val rgb = cleaned.toLongOrNull(16) ?: return null
        return 0xFF000000L or rgb
    }

    fun formatHex(argb: Long): String {
        val rgb = (argb and 0x00FFFFFFL).toInt()
        return String.format("#%06X", rgb)
    }

    fun relativeLuminance(argb: Long): Double {
        val r = ((argb shr 16) and 0xFF) / 255.0
        val g = ((argb shr 8) and 0xFF) / 255.0
        val b = (argb and 0xFF) / 255.0

        fun linearize(c: Double): Double =
            if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

        return 0.2126 * linearize(r) + 0.7152 * linearize(g) + 0.0722 * linearize(b)
    }

    fun isDarkColor(argb: Long): Boolean = relativeLuminance(argb) < 0.35

    fun contrastRatio(fgArgb: Long, bgArgb: Long): Double {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun bestOnColor(bgArgb: Long): Long {
        val whiteContrast = contrastRatio(0xFFFFFFFFL, bgArgb)
        val inkContrast = contrastRatio(0xFF0F172AL, bgArgb)
        return if (whiteContrast >= inkContrast) 0xFFFFFFFFL else 0xFF0F172AL
    }

    fun blendArgb(baseArgb: Long, overlayArgb: Long, fraction: Float): Long {
        val t = fraction.coerceIn(0f, 1f)
        val r1 = (baseArgb shr 16) and 0xFF
        val g1 = (baseArgb shr 8) and 0xFF
        val b1 = baseArgb and 0xFF

        val r2 = (overlayArgb shr 16) and 0xFF
        val g2 = (overlayArgb shr 8) and 0xFF
        val b2 = overlayArgb and 0xFF

        val r = (r1 + (r2 - r1) * t).roundToInt().coerceIn(0, 255)
        val g = (g1 + (g2 - g1) * t).roundToInt().coerceIn(0, 255)
        val b = (b1 + (b2 - b1) * t).roundToInt().coerceIn(0, 255)
        return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }

    fun argbToHsv(argb: Long): Triple<Float, Float, Float> {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f

        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC

        val hue = when {
            delta == 0f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val sat = if (maxC == 0f) 0f else delta / maxC
        return Triple(hue, sat, maxC)
    }

    fun hsvToArgb(hue: Float, saturation: Float, value: Float): Long {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)

        val c = v * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - c

        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }

    fun buildCustomPalette(
        id: String,
        name: String,
        primaryHex: Long,
        secondaryHex: Long,
        backgroundHex: Long,
        surfaceHex: Long,
    ): AppColorPalette {
        val darkChoice = isDarkColor(backgroundHex)
        val lightBg = if (darkChoice) blendArgb(0xFFFFFFFFL, primaryHex, 0.04f) else backgroundHex
        val lightSurf = if (darkChoice) 0xFFFFFFFFL else surfaceHex
        val darkBg = if (darkChoice) backgroundHex else blendArgb(0xFF0F172AL, primaryHex, 0.08f)
        val darkSurf = if (darkChoice) surfaceHex else blendArgb(0xFF1E293BL, primaryHex, 0.10f)

        return AppColorPalette(
            id = id,
            name = name.trim().ifBlank { "Custom Palette" }.take(32),
            subtitle = "Custom theme • ${formatHex(primaryHex)}",
            primaryHex = primaryHex,
            secondaryHex = secondaryHex,
            lightBackgroundHex = lightBg,
            lightSurfaceHex = lightSurf,
            darkBackgroundHex = darkBg,
            darkSurfaceHex = darkSurf,
            isCustom = true,
            preferredDarkMode = darkChoice,
        )
    }

    fun buildMaterialColorScheme(palette: AppColorPalette, darkTheme: Boolean): ColorScheme {
        if (!darkTheme) {
            val bg = palette.lightBackgroundHex
            val surface = palette.lightSurfaceHex
            val rawPrimary = palette.primaryHex
            val primary = if (relativeLuminance(rawPrimary) > 0.72) {
                blendArgb(rawPrimary, 0xFF0F172AL, 0.35f)
            } else rawPrimary
            val secondary = palette.secondaryHex
            val primaryContainer = blendArgb(surface, primary, 0.16f)
            val secondaryContainer = blendArgb(surface, secondary, 0.18f)
            val surfaceVariant = blendArgb(bg, primary, 0.06f)
            val surfaceHigh = blendArgb(bg, primary, 0.10f)
            val onBg = bestOnColor(bg)
            val onSurface = bestOnColor(surface)
            val onSurfaceVariant = blendArgb(onSurface, surface, 0.35f)

            return lightColorScheme(
                primary = Color(primary),
                onPrimary = Color(bestOnColor(primary)),
                primaryContainer = Color(primaryContainer),
                onPrimaryContainer = Color(bestOnColor(primaryContainer)),
                secondary = Color(secondary),
                onSecondary = Color(bestOnColor(secondary)),
                secondaryContainer = Color(secondaryContainer),
                onSecondaryContainer = Color(bestOnColor(secondaryContainer)),
                tertiary = Color(secondary),
                onTertiary = Color(bestOnColor(secondary)),
                tertiaryContainer = Color(secondaryContainer),
                onTertiaryContainer = Color(bestOnColor(secondaryContainer)),
                background = Color(bg),
                onBackground = Color(onBg),
                surface = Color(surface),
                onSurface = Color(onSurface),
                surfaceVariant = Color(surfaceVariant),
                onSurfaceVariant = Color(onSurfaceVariant),
                surfaceContainerLowest = Color(surface),
                surfaceContainerLow = Color(bg),
                surfaceContainer = Color(surfaceVariant),
                surfaceContainerHigh = Color(surfaceHigh),
                outline = Color(blendArgb(surface, onSurface, 0.22f)),
                outlineVariant = Color(blendArgb(surface, onSurface, 0.12f)),
                error = ExceededTerracottaLight,
                onError = Color.White,
                errorContainer = ExceededTerracottaContainerLight,
                onErrorContainer = Color(0xFF7F1D1D),
            )
        } else {
            val bg = palette.darkBackgroundHex
            val surface = palette.darkSurfaceHex
            val rawPrimary = palette.primaryHex
            // Lift very dark primaries so buttons & active indicators remain vivid in dark mode
            val primary = if (relativeLuminance(rawPrimary) < 0.16) {
                blendArgb(rawPrimary, 0xFFFFFFFFL, 0.42f)
            } else rawPrimary
            val rawSecondary = palette.secondaryHex
            val secondary = if (relativeLuminance(rawSecondary) < 0.16) {
                blendArgb(rawSecondary, 0xFFFFFFFFL, 0.45f)
            } else rawSecondary
            val primaryContainer = blendArgb(surface, primary, 0.28f)
            val secondaryContainer = blendArgb(surface, secondary, 0.26f)
            val surfaceVariant = blendArgb(surface, 0xFFFFFFFFL, 0.06f)
            val surfaceHigh = blendArgb(surface, 0xFFFFFFFFL, 0.10f)
            val onBg = bestOnColor(bg)
            val onSurface = bestOnColor(surface)
            val onSurfaceVariant = blendArgb(onSurface, surface, 0.30f)

            return darkColorScheme(
                primary = Color(primary),
                onPrimary = Color(bestOnColor(primary)),
                primaryContainer = Color(primaryContainer),
                onPrimaryContainer = Color(bestOnColor(primaryContainer)),
                secondary = Color(secondary),
                onSecondary = Color(bestOnColor(secondary)),
                secondaryContainer = Color(secondaryContainer),
                onSecondaryContainer = Color(bestOnColor(secondaryContainer)),
                tertiary = Color(secondary),
                onTertiary = Color(bestOnColor(secondary)),
                tertiaryContainer = Color(secondaryContainer),
                onTertiaryContainer = Color(bestOnColor(secondaryContainer)),
                background = Color(bg),
                onBackground = Color(onBg),
                surface = Color(surface),
                onSurface = Color(onSurface),
                surfaceVariant = Color(surfaceVariant),
                onSurfaceVariant = Color(onSurfaceVariant),
                surfaceContainerLowest = Color(bg),
                surfaceContainerLow = Color(surface),
                surfaceContainer = Color(surfaceVariant),
                surfaceContainerHigh = Color(surfaceHigh),
                outline = Color(blendArgb(surface, onSurface, 0.26f)),
                outlineVariant = Color(blendArgb(surface, onSurface, 0.15f)),
                error = ExceededTerracottaDark,
                onError = Color(0xFF4C1414),
                errorContainer = ExceededTerracottaContainerDark,
                onErrorContainer = Color(0xFFFECACA),
            )
        }
    }

    private fun encodeField(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            when (ch) {
                '%' -> append("%25")
                '|' -> append("%7C")
                '\n' -> append("%0A")
                '\r' -> append("%0D")
                else -> append(ch)
            }
        }
    }

    private fun decodeField(raw: String): String = buildString(raw.length) {
        var i = 0
        while (i < raw.length) {
            if (raw[i] == '%' && i + 2 < raw.length) {
                when (raw.substring(i, i + 3)) {
                    "%25" -> { append('%'); i += 3; continue }
                    "%7C" -> { append('|'); i += 3; continue }
                    "%0A" -> { append('\n'); i += 3; continue }
                    "%0D" -> { append('\r'); i += 3; continue }
                }
            }
            append(raw[i])
            i++
        }
    }

    fun serializeCustomPalettes(palettes: List<AppColorPalette>): String {
        if (palettes.isEmpty()) return ""
        return palettes.joinToString(separator = "\n") { p ->
            listOf(
                encodeField(p.id),
                encodeField(p.name),
                encodeField(p.subtitle),
                p.primaryHex.toString(16),
                p.secondaryHex.toString(16),
                p.lightBackgroundHex.toString(16),
                p.lightSurfaceHex.toString(16),
                p.darkBackgroundHex.toString(16),
                p.darkSurfaceHex.toString(16),
                (p.preferredDarkMode ?: false).toString(),
            ).joinToString(separator = "|")
        }
    }

    fun deserializeCustomPalettes(raw: String?): List<AppColorPalette> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                val parts = line.split('|')
                if (parts.size < 9) return@mapNotNull null
                val id = decodeField(parts[0]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val name = decodeField(parts[1]).ifBlank { "Custom Palette" }
                val subtitle = decodeField(parts[2]).ifBlank { "Custom theme" }
                val primary = parts[3].toLongOrNull(16) ?: return@mapNotNull null
                val secondary = parts[4].toLongOrNull(16) ?: return@mapNotNull null
                val lightBg = parts[5].toLongOrNull(16) ?: return@mapNotNull null
                val lightSurf = parts[6].toLongOrNull(16) ?: return@mapNotNull null
                val darkBg = parts[7].toLongOrNull(16) ?: return@mapNotNull null
                val darkSurf = parts[8].toLongOrNull(16) ?: return@mapNotNull null
                val prefDark = parts.getOrNull(9)?.toBooleanStrictOrNull()
                AppColorPalette(
                    id = id,
                    name = name,
                    subtitle = subtitle,
                    primaryHex = primary,
                    secondaryHex = secondary,
                    lightBackgroundHex = lightBg,
                    lightSurfaceHex = lightSurf,
                    darkBackgroundHex = darkBg,
                    darkSurfaceHex = darkSurf,
                    isCustom = true,
                    preferredDarkMode = prefDark,
                )
            }
            .toList()
    }
}

val Color.argbLong: Long
    get() = toArgb().toLong() and 0xFFFFFFFFL
