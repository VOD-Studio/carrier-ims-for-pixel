package io.github.vvb2060.ims.ui.theme

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class PrismColorStyle(val key: String) {
    VIVID("vivid"),
    TINTED("tinted"),
    SOFT("soft"),
    MONOCHROME("monochrome");

    companion object {
        fun fromKey(key: String?): PrismColorStyle = entries.firstOrNull { it.key == key } ?: VIVID
    }
}

enum class SeedPreset(
    val key: String,
    val color: Color?,
) {
    SYSTEM("system", null),
    IOS_BLUE("ios_blue", Color(0xFF007AFF)),
    FLCLASH_RED("flclash_red", Color(0xFFF44847)),
    PURPLE("purple", Color(0xFFCB30E0)),
    PINK("pink", Color(0xFFFF2D55)),
    ORANGE("orange", Color(0xFFFF8D28)),
    YELLOW("yellow", Color(0xFFFFCC00)),
    GREEN("green", Color(0xFF34C759)),
    GRAPHITE("graphite", Color(0xFF8E8E93));

    companion object {
        val FALLBACK_SEED: Color = Color(0xFF007AFF)

        fun fromKey(key: String?): SeedPreset = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class LiquidGlassLevel(val key: String) {
    NONE("none"),
    STANDARD("standard"),
    ULTRA("ultra");

    companion object {
        fun fromKey(key: String?): LiquidGlassLevel = entries.firstOrNull { it.key == key } ?: NONE
    }
}

@Immutable
data class AppearanceConfig(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val seedPreset: SeedPreset = SeedPreset.SYSTEM,
    val colorStyle: PrismColorStyle = PrismColorStyle.VIVID,
    val pureBlack: Boolean = false,
    val filledPrefixIcons: Boolean = false,
    val liquidGlass: LiquidGlassLevel = LiquidGlassLevel.NONE,
)

object AppearancePreferences {
    private const val PREFS_NAME = "prism_appearance"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_SEED_PRESET = "seed_preset"
    private const val KEY_COLOR_STYLE = "color_style"
    private const val KEY_PURE_BLACK = "pure_black"
    private const val KEY_FILLED_PREFIX_ICONS = "filled_prefix_icons"
    private const val KEY_LIQUID_GLASS = "liquid_glass"

    private val _config = MutableStateFlow(AppearanceConfig())
    val config: StateFlow<AppearanceConfig> = _config.asStateFlow()

    @Volatile
    private var initialized = false

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _config.value = AppearanceConfig(
                themeMode = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, null)),
                seedPreset = SeedPreset.fromKey(prefs.getString(KEY_SEED_PRESET, null)),
                colorStyle = PrismColorStyle.fromKey(prefs.getString(KEY_COLOR_STYLE, null)),
                pureBlack = prefs.getBoolean(KEY_PURE_BLACK, false),
                filledPrefixIcons = prefs.getBoolean(KEY_FILLED_PREFIX_ICONS, false),
                liquidGlass = LiquidGlassLevel.fromKey(prefs.getString(KEY_LIQUID_GLASS, null)),
            )
            initialized = true
        }
    }

    fun update(context: Context, transform: (AppearanceConfig) -> AppearanceConfig) {
        ensureInitialized(context)
        val updated = transform(_config.value)
        _config.value = updated
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            putString(KEY_THEME_MODE, updated.themeMode.key)
            putString(KEY_SEED_PRESET, updated.seedPreset.key)
            putString(KEY_COLOR_STYLE, updated.colorStyle.key)
            putBoolean(KEY_PURE_BLACK, updated.pureBlack)
            putBoolean(KEY_FILLED_PREFIX_ICONS, updated.filledPrefixIcons)
            putString(KEY_LIQUID_GLASS, updated.liquidGlass.key)
        }
    }
}
