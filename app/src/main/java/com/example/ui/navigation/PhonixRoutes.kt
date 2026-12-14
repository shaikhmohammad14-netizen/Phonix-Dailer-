package com.example.ui.navigation

object PhonixRoutes {
    const val ROUTE_RECENTS = "recents"
    const val ROUTE_CONTACTS = "contacts"
    const val ROUTE_KEYPAD = "keypad"
    const val ROUTE_FAVORITES = "favorites"
    const val ROUTE_CONTACT_DETAILS = "contact_details"
    const val ROUTE_CONTACT_DETAILS_PATTERN = "contact_details/{contactId}"
    const val ROUTE_CALL_HISTORY = "call_history"
    const val ROUTE_INCOMING_CALL = "incoming_call"
    const val ROUTE_OUTGOING_CALL = "outgoing_call"
    const val ROUTE_ACTIVE_CALL = "active_call"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_SIM_SELECTION = "sim_selection"
    const val ROUTE_THEME_SELECTION = "theme_selection"
    const val ROUTE_CALL_SCREEN_PREVIEW = "call_screen_preview"

    fun contactDetailsRoute(contactId: Long): String = "$ROUTE_CONTACT_DETAILS/$contactId"

    val primaryTabRoutes: Set<String> = setOf(
        ROUTE_RECENTS,
        ROUTE_CONTACTS,
        ROUTE_KEYPAD,
        ROUTE_FAVORITES,
    )

    val allRoutes: List<String> = listOf(
        ROUTE_RECENTS,
        ROUTE_CONTACTS,
        ROUTE_KEYPAD,
        ROUTE_FAVORITES,
        ROUTE_CONTACT_DETAILS,
        ROUTE_CALL_HISTORY,
        ROUTE_INCOMING_CALL,
        ROUTE_OUTGOING_CALL,
        ROUTE_ACTIVE_CALL,
        ROUTE_SETTINGS,
        ROUTE_SIM_SELECTION,
        ROUTE_THEME_SELECTION,
        ROUTE_CALL_SCREEN_PREVIEW,
    )
}
