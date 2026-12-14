package com.shadowvault.core.disguise

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

enum class Disguise(val aliasName: String, val label: String) {
    CALCULATOR("CalculatorAlias", "Hesap Makinesi"),
    NOTES("NotesAlias", "Notlar"),
    CLOCK("ClockAlias", "Saat")
}

/** Launcher ikonunu/adını activity-alias'ları açıp kapatarak değiştirir. Önce yenisi açılır, sonra diğerleri kapanır. */
object AliasSwitcher {
    private fun cn(ctx: Context, d: Disguise) = ComponentName(ctx.packageName, "com.shadowvault.alias.${d.aliasName}")

    fun apply(ctx: Context, target: Disguise) {
        val pm = ctx.packageManager
        pm.setComponentEnabledSetting(cn(ctx, target), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        Disguise.values().filter { it != target }.forEach {
            pm.setComponentEnabledSetting(cn(ctx, it), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        }
    }

    fun current(ctx: Context): Disguise {
        val pm = ctx.packageManager
        return Disguise.values().firstOrNull {
            val s = pm.getComponentEnabledSetting(cn(ctx, it))
            s == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (s == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && it == Disguise.CALCULATOR)
        } ?: Disguise.CALCULATOR
    }
}
