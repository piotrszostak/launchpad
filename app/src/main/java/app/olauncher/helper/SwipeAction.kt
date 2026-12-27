package app.olauncher.helper

/** What a sideways swipe set up in Settings > Gestures does. */
enum class SwipeAction { NONE, OPEN_APP, SHOW_RECENTS, ASK_FOR_SERVICE }

/** [serviceOn]: the accessibility service, the only way to open the system's recent apps screen. */
fun swipeAction(enabled: Boolean, recents: Boolean, serviceOn: Boolean): SwipeAction = when {
    !enabled -> SwipeAction.NONE
    !recents -> SwipeAction.OPEN_APP
    serviceOn -> SwipeAction.SHOW_RECENTS
    else -> SwipeAction.ASK_FOR_SERVICE
}
