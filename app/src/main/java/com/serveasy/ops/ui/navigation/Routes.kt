package com.serveasy.ops.ui.navigation

object Routes {
    const val LOGIN              = "login"
    const val DASHBOARD          = "dashboard"
    const val BOOKINGS           = "bookings"
    const val BOOKING_DETAIL     = "booking_detail"   // use withId() to build full path
    const val MAP                = "map"
    const val FLUTTER_CATALOGUE  = "flutter_catalogue"

    // ── Argument keys ─────────────────────────────────────────────────────────
    const val ARG_BOOKING_ID = "bookingId"

    // ── Full route builders ───────────────────────────────────────────────────
    /** Route pattern used in NavHost composable() declaration */
    val BOOKING_DETAIL_ROUTE = "$BOOKING_DETAIL/{$ARG_BOOKING_ID}"

    /** Deep-link pattern registered in the NavGraph */
    val BOOKING_DETAIL_DEEP_LINK = "serveeasy-ops://bookings/{$ARG_BOOKING_ID}"

    /** Navigation call site: navigate to a specific booking */
    fun bookingDetailPath(bookingId: String) = "$BOOKING_DETAIL/$bookingId"
}
