package app.olauncher.data

/**
 * What the app drawer shows; [apps] is null until the first load, [privateSpace] when there is none.
 * Not a data class on purpose: StateFlow drops equal values, but a reload with the same apps
 * must still rebind the rows (e.g. to close the edit options of the row just changed).
 */
class AppListState(val apps: List<AppModel>? = null, val privateSpace: PrivateSpace? = null) {

    fun with(apps: List<AppModel>) = AppListState(apps, privateSpace)

    fun with(privateSpace: PrivateSpace?) = AppListState(apps, privateSpace)

    /** The rows in order; null while there is nothing to show yet. */
    fun rows(showPrivateSpace: Boolean): List<AppModel>? {
        val space = privateSpace?.takeIf { showPrivateSpace } ?: return apps
        return apps?.let {
            it + AppModel.PrivateSpaceHeader(isLocked = space.locked) +
                if (space.locked) emptyList() else space.apps
        }
    }
}

class PrivateSpace(val locked: Boolean, val apps: List<AppModel>)
