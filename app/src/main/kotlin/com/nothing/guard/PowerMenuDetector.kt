package com.nothing.guard

import java.util.Locale

internal object PowerMenuDetector {
    fun namedMenu(className: String): Boolean {
        val name = className.lowercase(Locale.ROOT)
        return listOf("globalactions", "global_actions", "powermenu", "powerdialog", "shutdownview").any(name::contains)
    }

    fun matches(
        trustedSystemPackage: Boolean,
        classes: List<String>,
        viewIds: List<String>,
        labels: List<String>,
        powerLabels: Set<String>,
        restartLabels: Set<String>
    ): Boolean {
        if (!trustedSystemPackage) return false
        if (classes.any(::namedMenu)) return true
        val ids = viewIds.map { it.substringAfter(":id/").lowercase(Locale.ROOT) }
        if (ids.any { it in setOf("global_actions_grid", "global_actions_view", "global_actions_layout", "sec_global_actions", "power_menu", "shutdown_view") }) return true
        // Require both action identifiers; a single power icon can belong to Quick Settings.
        if (ids.any { it in setOf("power_off", "poweroff", "shutdown") } &&
            ids.any { it in setOf("restart", "reboot") }) return true
        val text = labels.map(::normalize).toSet()
        return powerLabels.any { normalize(it) in text } && restartLabels.any { normalize(it) in text }
    }

    private fun normalize(text: String) = text.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
}
