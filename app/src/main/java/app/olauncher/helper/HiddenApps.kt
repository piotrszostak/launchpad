package app.olauncher.helper

/** Hidden apps are stored as `package|user`; versions without multi-profile support stored the package alone. */
fun hiddenAppsWithUser(hiddenApps: Set<String>, user: String): MutableSet<String> =
    hiddenApps.mapTo(mutableSetOf()) { if (it.contains("|")) it else "$it|$user" }
