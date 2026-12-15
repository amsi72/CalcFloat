package com.calcfloat

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

@Immutable
data class CalculatorThemeConfig(
    val background: Color,
    val header: Color,
    val display: Color,
    val displayText: Color,
    val keyNumber: Color,
    val keyNumberText: Color,
    val keyFunction: Color,
    val keyFunctionText: Color,
    val keyOperator: Color,
    val keyOperatorText: Color,
    val keyAccent: Color,
    val keyAccentText: Color
)

@Immutable
data class CalculatorThemePreset(
    val id: String,
    val name: String,
    val config: CalculatorThemeConfig
)

object CalculatorThemeRepository {
    private const val PREFS_NAME = "calcfloat_prefs"
    private const val KEY_TRANSPARENCY = "window_transparency"
    private const val KEY_BG = "theme_background"
    private const val KEY_HEADER = "theme_header"
    private const val KEY_DISPLAY = "theme_display"
    private const val KEY_DISPLAY_TEXT = "theme_display_text"
    private const val KEY_NUMBER = "theme_key_number"
    private const val KEY_NUMBER_TEXT = "theme_key_number_text"
    private const val KEY_FUNCTION = "theme_key_function"
    private const val KEY_FUNCTION_TEXT = "theme_key_function_text"
    private const val KEY_OPERATOR = "theme_key_operator"
    private const val KEY_OPERATOR_TEXT = "theme_key_operator_text"
    private const val KEY_ACCENT = "theme_key_accent"
    private const val KEY_ACCENT_TEXT = "theme_key_accent_text"

    val backgroundSwatches: List<Color> = listOf(
        Color(0xFF000000),
        Color(0xFF1A1D24),
        Color(0xFF162133),
        Color(0xFF10221E),
        Color(0xFF231932),
        Color(0xFF251E19),
        Color(0xFFF0F2F6),
        Color(0xFFFFFFFF)
    )

    val displaySwatches: List<Color> = listOf(
        Color(0xFF000000),
        Color(0xFF12141A),
        Color(0xFF23303D),
        Color(0xFF0A1714),
        Color(0xFF122C39),
        Color(0xFFFFFFFF),
        Color(0xFFFFF8E7),
        Color(0xFFEAF7EE)
    )

    val numberKeySwatches: List<Color> = listOf(
        Color(0xFF121418),
        Color(0xFF282D38),
        Color(0xFF394756),
        Color(0xFF1E3F66),
        Color(0xFF1A3F36),
        Color(0xFF34294F),
        Color(0xFFFFFFFF),
        Color(0xFFE6E9EF)
    )

    val functionKeySwatches: List<Color> = listOf(
        Color(0xFF252F3E),
        Color(0xFF56606E),
        Color(0xFFD5DCE4),
        Color(0xFF335975),
        Color(0xFF155E4B),
        Color(0xFF5A254B),
        Color(0xFF6E5A4F),
        Color(0xFFEBD9FA)
    )

    val operatorKeySwatches: List<Color> = listOf(
        Color(0xFF1A6BFF),
        Color(0xFF0097A7),
        Color(0xFF00C875),
        Color(0xFFFFA000),
        Color(0xFFFF5700),
        Color(0xFFFF1744),
        Color(0xFF8E5BFF),
        Color(0xFF52B700)
    )

    val accentKeySwatches: List<Color> = listOf(
        Color(0xFF1A6BFF),
        Color(0xFF0D8A6A),
        Color(0xFF00C875),
        Color(0xFFD9A441),
        Color(0xFFE53935),
        Color(0xFFFF006E),
        Color(0xFF8E5BFF),
        Color(0xFF162133)
    )

    val presets: List<CalculatorThemePreset> = listOf(
        CalculatorThemePreset(
            id = "saturno_orbita",
            name = "Saturno Órbita",
            config = CalculatorThemeConfig(
                background = Color(0xFF23303D),
                header = Color(0xFF1B2631),
                display = Color(0xFFCBD4CC),
                displayText = Color(0xFF1B242B),
                keyNumber = Color(0xFFEAE8E1),
                keyNumberText = Color(0xFF1F2A33),
                keyFunction = Color(0xFF6E5A4F),
                keyFunctionText = Color(0xFFF7F6F1),
                keyOperator = Color(0xFF4F6B7A),
                keyOperatorText = Color(0xFFF7F6F1),
                keyAccent = Color(0xFFD9A441),
                keyAccentText = Color(0xFF1B242B)
            )
        ),
        CalculatorThemePreset(
            id = "grafite",
            name = "Grafite",
            config = CalculatorThemeConfig(
                background = Color(0xFF1A1D24),
                header = Color(0xFF14171D),
                display = Color(0xFF12141A),
                displayText = Color(0xFFF4F6FA),
                keyNumber = Color(0xFF282D38),
                keyNumberText = Color(0xFFF4F6FA),
                keyFunction = Color(0xFF252F3E),
                keyFunctionText = Color(0xFFF4F6FA),
                keyOperator = Color(0xFF1A6BFF),
                keyOperatorText = Color(0xFFFFFFFF),
                keyAccent = Color(0xFF1A6BFF),
                keyAccentText = Color(0xFFFFFFFF)
            )
        ),
        CalculatorThemePreset(
            id = "amoled",
            name = "AMOLED",
            config = CalculatorThemeConfig(
                background = Color(0xFF000000),
                header = Color(0xFF000000),
                display = Color(0xFF000000),
                displayText = Color(0xFFFFFFFF),
                keyNumber = Color(0xFF121418),
                keyNumberText = Color(0xFFFFFFFF),
                keyFunction = Color(0xFF252F3E),
                keyFunctionText = Color(0xFFFFFFFF),
                keyOperator = Color(0xFF00C875),
                keyOperatorText = Color(0xFF000000),
                keyAccent = Color(0xFF00C875),
                keyAccentText = Color(0xFF000000)
            )
        ),
        CalculatorThemePreset(
            id = "claro",
            name = "Claro",
            config = CalculatorThemeConfig(
                background = Color(0xFFF0F2F6),
                header = Color(0xFFE6E9EF),
                display = Color(0xFFFFFFFF),
                displayText = Color(0xFF181C22),
                keyNumber = Color(0xFFE6E9EF),
                keyNumberText = Color(0xFF181C22),
                keyFunction = Color(0xFFD5DCE4),
                keyFunctionText = Color(0xFF181C22),
                keyOperator = Color(0xFF1A6BFF),
                keyOperatorText = Color(0xFFFFFFFF),
                keyAccent = Color(0xFF1A6BFF),
                keyAccentText = Color(0xFFFFFFFF)
            )
        ),
        CalculatorThemePreset(
            id = "esmeralda",
            name = "Esmeralda",
            config = CalculatorThemeConfig(
                background = Color(0xFF10221E),
                header = Color(0xFF0C1A17),
                display = Color(0xFF0A1714),
                displayText = Color(0xFFE6F4F1),
                keyNumber = Color(0xFF1A3F36),
                keyNumberText = Color(0xFFE6F4F1),
                keyFunction = Color(0xFF155E4B),
                keyFunctionText = Color(0xFFE6F4F1),
                keyOperator = Color(0xFF00C875),
                keyOperatorText = Color(0xFF071915),
                keyAccent = Color(0xFF0D8A6A),
                keyAccentText = Color(0xFFFFFFFF)
            )
        ),
        CalculatorThemePreset(
            id = "ambar",
            name = "Âmbar",
            config = CalculatorThemeConfig(
                background = Color(0xFF251E19),
                header = Color(0xFF1D1713),
                display = Color(0xFF1A1410),
                displayText = Color(0xFFFFF8E7),
                keyNumber = Color(0xFF342A23),
                keyNumberText = Color(0xFFFFF8E7),
                keyFunction = Color(0xFF6E5A4F),
                keyFunctionText = Color(0xFFFFF8E7),
                keyOperator = Color(0xFFFFA000),
                keyOperatorText = Color(0xFF1B140E),
                keyAccent = Color(0xFFD9A441),
                keyAccentText = Color(0xFF1B140E)
            )
        )
    )

    fun loadTransparency(context: Context): Float {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getFloat(KEY_TRANSPARENCY, 0.04f).coerceIn(0f, 1f)
    }

    fun saveTransparency(context: Context, transparency: Float) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_TRANSPARENCY, transparency.coerceIn(0f, 1f))
            .apply()
    }

    fun loadTheme(context: Context): CalculatorThemeConfig {
        val default = presets.first().config
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_BG)) return default
        return CalculatorThemeConfig(
            background = Color(prefs.getInt(KEY_BG, default.background.toArgb())),
            header = Color(prefs.getInt(KEY_HEADER, default.header.toArgb())),
            display = Color(prefs.getInt(KEY_DISPLAY, default.display.toArgb())),
            displayText = Color(prefs.getInt(KEY_DISPLAY_TEXT, default.displayText.toArgb())),
            keyNumber = Color(prefs.getInt(KEY_NUMBER, default.keyNumber.toArgb())),
            keyNumberText = Color(prefs.getInt(KEY_NUMBER_TEXT, default.keyNumberText.toArgb())),
            keyFunction = Color(prefs.getInt(KEY_FUNCTION, default.keyFunction.toArgb())),
            keyFunctionText = Color(prefs.getInt(KEY_FUNCTION_TEXT, default.keyFunctionText.toArgb())),
            keyOperator = Color(prefs.getInt(KEY_OPERATOR, default.keyOperator.toArgb())),
            keyOperatorText = Color(prefs.getInt(KEY_OPERATOR_TEXT, default.keyOperatorText.toArgb())),
            keyAccent = Color(prefs.getInt(KEY_ACCENT, default.keyAccent.toArgb())),
            keyAccentText = Color(prefs.getInt(KEY_ACCENT_TEXT, default.keyAccentText.toArgb()))
        )
    }

    fun saveTheme(context: Context, config: CalculatorThemeConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_BG, config.background.toArgb())
            .putInt(KEY_HEADER, config.header.toArgb())
            .putInt(KEY_DISPLAY, config.display.toArgb())
            .putInt(KEY_DISPLAY_TEXT, config.displayText.toArgb())
            .putInt(KEY_NUMBER, config.keyNumber.toArgb())
            .putInt(KEY_NUMBER_TEXT, config.keyNumberText.toArgb())
            .putInt(KEY_FUNCTION, config.keyFunction.toArgb())
            .putInt(KEY_FUNCTION_TEXT, config.keyFunctionText.toArgb())
            .putInt(KEY_OPERATOR, config.keyOperator.toArgb())
            .putInt(KEY_OPERATOR_TEXT, config.keyOperatorText.toArgb())
            .putInt(KEY_ACCENT, config.keyAccent.toArgb())
            .putInt(KEY_ACCENT_TEXT, config.keyAccentText.toArgb())
            .apply()
    }
}
