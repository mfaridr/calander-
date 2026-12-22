package com.example.ui.navigation

object AppRoutes {
    const val DASHBOARD = "dashboard"
    const val LIBRARY = "library"
    const val STUDIO = "studio"
    const val SEQUENCE_EDITOR = "sequence_editor/{sequenceId}"
    const val SCHEDULER = "scheduler"
    const val PROFILES = "profiles"
    const val HISTORY = "history"
    const val SETTINGS = "settings"

    fun sequenceEditor(sequenceId: String): String = "sequence_editor/$sequenceId"
}
