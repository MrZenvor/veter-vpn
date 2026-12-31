package com.veter.vpn

import android.content.Context

object Prefs {
    const val PRESET_STANDARD = "Стандартный"
    const val PRESET_AUTO = "Авто-подбор"
    const val PRESET_SOFT = "Мягкий"
    const val PRESET_FAKE = "Fake"
    const val PRESET_CUSTOM = "Свой"

    val presets = linkedMapOf(
        PRESET_STANDARD to "-s1 -q1 -Y",
        PRESET_AUTO to "-s1 -At -d1 -As -f-1 -t8 -r1+s",
        PRESET_SOFT to "-s1",
        PRESET_FAKE to "-f-1 -t8"
    )

    private fun sp(ctx: Context) = ctx.getSharedPreferences("veter", Context.MODE_PRIVATE)

    fun preset(ctx: Context): String = sp(ctx).getString("preset", PRESET_STANDARD) ?: PRESET_STANDARD
    fun setPreset(ctx: Context, v: String) = sp(ctx).edit().putString("preset", v).apply()

    fun customArgs(ctx: Context): String = sp(ctx).getString("custom", "-f-1 -t8") ?: "-f-1 -t8"
    fun setCustomArgs(ctx: Context, v: String) = sp(ctx).edit().putString("custom", v).apply()

    fun autoStart(ctx: Context): Boolean = sp(ctx).getBoolean("autostart", false)
    fun setAutoStart(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("autostart", v).apply()

    fun byedpiArgs(ctx: Context): List<String> {
        val p = preset(ctx)
        val line = if (p == PRESET_CUSTOM) customArgs(ctx) else presets[p] ?: presets[PRESET_STANDARD]!!
        return line.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    }
}
