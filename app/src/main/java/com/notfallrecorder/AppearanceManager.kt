package com.notfallrecorder

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Schaltet Launcher-Icon + Name über aktivierte/deaktivierte activity-alias um.
 * Alle Varianten bleiben ehrlich als Recorder/Schutz-App erkennbar (keine Tarnung).
 */
object AppearanceManager {

    // Prefs-Wert -> Alias-Name (ohne Paketpräfix)
    private val ALIASES = mapOf(
        "default" to "AliasDefault",
        "shield" to "AliasShield",
        "alert" to "AliasAlert"
    )

    fun apply(ctx: Context, which: String) {
        val pm = ctx.packageManager
        val pkg = ctx.packageName
        val chosen = ALIASES[which] ?: "AliasDefault"

        // Erst die gewählte aktivieren, dann die übrigen deaktivieren,
        // damit nie kurzzeitig gar kein Launcher-Eintrag aktiv ist.
        setState(pm, pkg, chosen, true)
        for ((_, alias) in ALIASES) {
            if (alias != chosen) setState(pm, pkg, alias, false)
        }
    }

    private fun setState(pm: PackageManager, pkg: String, alias: String, enabled: Boolean) {
        val state = if (enabled)
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        else
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        pm.setComponentEnabledSetting(
            ComponentName(pkg, "$pkg.$alias"),
            state,
            PackageManager.DONT_KILL_APP
        )
    }
}
