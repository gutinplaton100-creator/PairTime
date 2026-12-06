package com.pairtime

import android.content.Context

enum class PairTheme(
    val title: String,
    val background: Int,
    val surface: Int,
    val card: Int,
    val accent: Int,
    val text: Int,
    val secondary: Int,
    val outline: Int,
    val onAccent: Int
) {
    SNOW(
        "Snow",
        0xFFF5F6FA.toInt(),
        0xFFFFFFFF.toInt(),
        0xFFFFFFFF.toInt(),
        0xFF3478F6.toInt(),
        0xFF20232B.toInt(),
        0xFF747B8A.toInt(),
        0xFFE5E8EF.toInt(),
        0xFFFFFFFF.toInt()
    ),
    MIDNIGHT(
        "Midnight",
        0xFF171A24.toInt(),
        0xFF202431.toInt(),
        0xFF272D3B.toInt(),
        0xFF78A9FF.toInt(),
        0xFFF1F3F8.toInt(),
        0xFFA3ABBC.toInt(),
        0xFF343C4D.toInt(),
        0xFF101725.toInt()
    ),
    AMOLED(
        "AMOLED",
        0xFF000000.toInt(),
        0xFF090909.toInt(),
        0xFF141414.toInt(),
        0xFF9B8CFF.toInt(),
        0xFFFFFFFF.toInt(),
        0xFFAAAAAA.toInt(),
        0xFF292929.toInt(),
        0xFF000000.toInt()
    ),
    AURORA(
        "Aurora",
        0xFFF1EEFA.toInt(),
        0xFFFFFFFF.toInt(),
        0xFFF9F6FF.toInt(),
        0xFF8264D8.toInt(),
        0xFF29233B.toInt(),
        0xFF817792.toInt(),
        0xFFE5DDF4.toInt(),
        0xFFFFFFFF.toInt()
    )
}

object ThemeManager {
    private const val PREFS = "pairtime_theme"
    private const val KEY_THEME = "selected_theme"

    fun current(context: Context): PairTheme {
        val saved = context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).getString(KEY_THEME, PairTheme.SNOW.name)

        return PairTheme.entries.firstOrNull {
            it.name == saved
        } ?: PairTheme.SNOW
    }

    fun set(context: Context, theme: PairTheme) {
        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit()
            .putString(KEY_THEME, theme.name)
            .apply()
    }
}
