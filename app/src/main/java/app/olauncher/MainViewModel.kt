package app.olauncher

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Build
import android.os.UserHandle
import android.os.UserManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.olauncher.data.AppListState
import app.olauncher.data.AppModel
import app.olauncher.data.Constants
import app.olauncher.data.Prefs
import app.olauncher.data.PrivateSpace
import app.olauncher.helper.RecentApp
import app.olauncher.helper.RecentApps
import app.olauncher.helper.formattedTimeSpent
import app.olauncher.helper.getAppsList
import app.olauncher.helper.getPrivateSpaceApps
import app.olauncher.helper.getPrivateSpaceUserHandle
import app.olauncher.helper.hasBeenMinutes
import app.olauncher.helper.isOlauncherDefault
import app.olauncher.helper.isPackageInstalled
import app.olauncher.helper.isPrivateSpaceLocked
import app.olauncher.helper.showToast
import app.olauncher.helper.usageStats.getScreenTime
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Slots 1-4 stay pinned while recent apps fill 5-8. */
const val PINNED_WITH_RECENTS = 4
const val RECENT_APPS = 4

/** What a screen asks the activity to do. */
sealed interface ScreenEvent {
    /** [dialog] is one of [Constants.Dialog]. */
    data class ShowDialog(val dialog: String) : ScreenEvent
    data object CheckForMessages : ScreenEvent
    data object ChooseLauncher : ScreenEvent
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext by lazy { application.applicationContext }
    private val prefs = Prefs(appContext)

    private val _appList = MutableStateFlow(AppListState())
    val appList = _appList.asStateFlow()
    private var appListJob: Job? = null
    private val _hiddenApps = MutableStateFlow<List<AppModel>?>(null)
    val hiddenApps = _hiddenApps.asStateFlow()

    /** Null until first checked. */
    private val _isOlauncherDefault = MutableStateFlow<Boolean?>(null)
    val isOlauncherDefault = _isOlauncherDefault.asStateFlow()

    /** Null until first counted. */
    private val _screenTime = MutableStateFlow<String?>(null)
    val screenTime = _screenTime.asStateFlow()
    private var screenTimeJob: Job? = null

    private val _recentApps = MutableStateFlow<List<RecentApp>>(emptyList())
    val recentApps = _recentApps.asStateFlow()
    private var recentAppsJob: Job? = null

    // Suppress backToHomeScreen during Private Space lock/unlock auth
    var isPrivateSpaceToggling = false

    // Suppress backToHomeScreen while the sync folder picker (a separate task) is in front
    var isPickingDocument = false

    // Each event is handled once; those sent while the activity is away wait for it
    private val _events = Channel<ScreenEvent>(Channel.UNLIMITED)
    val events = _events.receiveAsFlow()

    fun send(event: ScreenEvent) {
        _events.trySend(event)
    }

    fun selectedApp(appModel: AppModel, flag: Int) {
        if (appModel is AppModel.PrivateSpaceHeader) return
        when (flag) {
            Constants.FLAG_LAUNCH_APP -> {
                when (appModel) {
                    is AppModel.PinnedShortcut -> launchShortcut(appModel)

                    is AppModel.App ->
                        launchApp(appModel.appPackage, appModel.activityClassName, appModel.user)

                    else -> {}
                }
            }

            Constants.FLAG_HIDDEN_APPS -> {
                if (appModel is AppModel.App) {
                    launchApp(appModel.appPackage, appModel.activityClassName, appModel.user)
                }
            }

            in 1..8, in 209..215 -> saveHomeApp(appModel, Constants.homeSlot(flag)!!)

            Constants.FLAG_SET_SWIPE_LEFT_APP -> saveSwipeApp(appModel, isLeft = true)

            Constants.FLAG_SET_SWIPE_RIGHT_APP -> saveSwipeApp(appModel, isLeft = false)

            Constants.FLAG_SET_CLOCK_APP -> saveClockApp(appModel)

            Constants.FLAG_SET_CALENDAR_APP -> saveCalendarApp(appModel)

            Constants.FLAG_SET_SCREEN_TIME_APP -> saveScreenTimeApp(appModel)
        }
    }

    private fun launchShortcut(appModel: AppModel.PinnedShortcut) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return
        val launcher = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(appModel.appPackage)
            setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
        }
        try {
            val shortcut = launcher.getShortcuts(query, appModel.user)
                ?.find { it.id == appModel.shortcutId }
            if (shortcut == null) {
                appContext.showToast(R.string.shortcut_not_found)
                return
            }
            launcher.startShortcut(shortcut, null, null)
        } catch (_: Exception) {
            appContext.showToast(R.string.unable_to_open_shortcut)
        }
    }

    private fun saveHomeApp(appModel: AppModel, location: Int) {
        when (appModel) {
            is AppModel.PrivateSpaceHeader -> return

            is AppModel.App -> prefs.setHomeApp(
                location,
                appModel.appLabel,
                appModel.appPackage,
                appModel.user.toString(),
                appModel.activityClassName,
                null
            )

            is AppModel.PinnedShortcut -> prefs.setHomeApp(
                location,
                appModel.appLabel,
                appModel.appPackage,
                appModel.user.toString(),
                null,
                appModel.shortcutId
            )
        }
    }

    private fun saveSwipeApp(appModel: AppModel, isLeft: Boolean) {
        when (appModel) {
            is AppModel.PrivateSpaceHeader -> return

            is AppModel.App -> {
                if (isLeft) {
                    prefs.appNameSwipeLeft = appModel.appLabel
                    prefs.appPackageSwipeLeft = appModel.appPackage
                    prefs.appUserSwipeLeft = appModel.user.toString()
                    prefs.appActivityClassNameSwipeLeft = appModel.activityClassName
                    prefs.isShortcutSwipeLeft = false
                    prefs.shortcutIdSwipeLeft = ""
                } else {
                    prefs.appNameSwipeRight = appModel.appLabel
                    prefs.appPackageSwipeRight = appModel.appPackage
                    prefs.appUserSwipeRight = appModel.user.toString()
                    prefs.appActivityClassNameRight = appModel.activityClassName
                    prefs.isShortcutSwipeRight = false
                    prefs.shortcutIdSwipeRight = ""
                }
            }

            is AppModel.PinnedShortcut -> {
                if (isLeft) {
                    prefs.appNameSwipeLeft = appModel.appLabel
                    prefs.appPackageSwipeLeft = appModel.appPackage
                    prefs.appUserSwipeLeft = appModel.user.toString()
                    prefs.appActivityClassNameSwipeLeft = null
                    prefs.isShortcutSwipeLeft = true
                    prefs.shortcutIdSwipeLeft = appModel.shortcutId
                } else {
                    prefs.appNameSwipeRight = appModel.appLabel
                    prefs.appPackageSwipeRight = appModel.appPackage
                    prefs.appUserSwipeRight = appModel.user.toString()
                    prefs.appActivityClassNameRight = null
                    prefs.isShortcutSwipeRight = true
                    prefs.shortcutIdSwipeRight = appModel.shortcutId
                }
            }
        }
        if (isLeft) prefs.swipeLeftRecents = false else prefs.swipeRightRecents = false
    }

    private fun saveClockApp(appModel: AppModel) {
        if (appModel is AppModel.App) {
            prefs.clockAppPackage = appModel.appPackage
            prefs.clockAppUser = appModel.user.toString()
            prefs.clockAppClassName = appModel.activityClassName
        }
    }

    private fun saveCalendarApp(appModel: AppModel) {
        if (appModel is AppModel.App) {
            prefs.calendarAppPackage = appModel.appPackage
            prefs.calendarAppUser = appModel.user.toString()
            prefs.calendarAppClassName = appModel.activityClassName
        }
    }

    private fun saveScreenTimeApp(appModel: AppModel) {
        if (appModel is AppModel.App) {
            prefs.screenTimeAppPackage = appModel.appPackage
            prefs.screenTimeAppUser = appModel.user.toString()
            prefs.screenTimeAppClassName = appModel.activityClassName
        }
    }

    private fun launchApp(packageName: String, activityClassName: String?, userHandle: UserHandle) {
        val launcher = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val activityInfo = launcher.getActivityList(packageName, userHandle)

        val isActivityValid = activityClassName.isNullOrBlank().not() &&
            activityInfo.any { it.componentName.className == activityClassName }

        val component = if (isActivityValid) {
            ComponentName(packageName, activityClassName)
        } else {
            when (activityInfo.size) {
                0 -> {
                    appContext.showToast(appContext.getString(R.string.app_not_found))
                    return
                }

                1 -> ComponentName(packageName, activityInfo[0].name)

                else -> ComponentName(packageName, activityInfo[activityInfo.size - 1].name)
            }.also { prefs.updateAppActivityClassName(packageName, it.className) }
        }

        try {
            launcher.startMainActivity(component, userHandle, null, null)
        } catch (e: SecurityException) {
            try {
                launcher.startMainActivity(component, android.os.Process.myUserHandle(), null, null)
            } catch (e: Exception) {
                appContext.showToast(appContext.getString(R.string.unable_to_open_app))
            }
        } catch (e: Exception) {
            appContext.showToast(appContext.getString(R.string.unable_to_open_app))
        }
    }

    fun getAppList(includeHiddenApps: Boolean = false) {
        // Only the latest request counts: an older, slower one must not overwrite it
        appListJob?.cancel()
        appListJob = viewModelScope.launch {
            val apps = getAppsList(appContext, prefs, includeRegularApps = true, includeHiddenApps)
            _appList.update { it.with(apps) }
        }
        getPrivateSpaceAppList()
    }

    fun getHiddenApps() {
        viewModelScope.launch {
            _hiddenApps.value =
                getAppsList(appContext, prefs, includeRegularApps = false, includeHiddenApps = true)
        }
    }

    fun isOlauncherDefault() {
        _isOlauncherDefault.value = isOlauncherDefault(appContext)
    }

    /** Apps already pinned to the home screen and hidden ones are left out. */
    fun getRecentApps() {
        val pinned = (1..prefs.homeAppsNum.coerceAtMost(PINNED_WITH_RECENTS))
            .map { prefs.getAppPackage(it) }
        val exclude = pinned.toSet() + prefs.hiddenApps.map { it.substringBefore('|') }
        val showIcons = prefs.showAppIcons
        recentAppsJob?.cancel()
        recentAppsJob = viewModelScope.launch {
            _recentApps.value = withContext(Dispatchers.IO) {
                runCatching { RecentApps.query(appContext, exclude, RECENT_APPS) }
                    .getOrDefault(emptyList())
                    .map { RecentApp(it, if (showIcons) it.getBadgedIcon(0) else null) }
            }
        }
    }

    fun getTodaysScreenTime() {
        // Skip the once-a-minute limit when there's nothing to show yet, e.g. after a process restart
        if (_screenTime.value != null &&
            prefs.screenTimeLastUpdated.hasBeenMinutes(1).not()
        ) {
            return
        }
        if (screenTimeJob?.isActive == true) return

        screenTimeJob = viewModelScope.launch {
            // Start of today in millis
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startTime = calendar.timeInMillis
            val endTime = System.currentTimeMillis()

            // Querying a whole day of usage events is slow, so keep it off the main thread
            val timeSpent = withContext(Dispatchers.IO) {
                getScreenTime(appContext, startTime, endTime)
            }
            _screenTime.value = appContext.formattedTimeSpent(timeSpent)
            prefs.screenTimeLastUpdated = endTime
        }
    }

    fun getPrivateSpaceAppList() {
        viewModelScope.launch {
            val handle = getPrivateSpaceUserHandle(appContext)
            val space = handle?.let {
                PrivateSpace(
                    isPrivateSpaceLocked(appContext, it),
                    getPrivateSpaceApps(appContext, prefs)
                )
            }
            _appList.update { it.with(space) }
        }
    }

    fun openPrivateSpaceSettings() {
        try {
            val intent = Intent("android.settings.PRIVATE_SPACE_SETTINGS")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
        } catch (_: Exception) {
            try {
                val intent = Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(intent)
            } catch (_: Exception) {
                appContext.showToast(appContext.getString(R.string.unable_to_open_app))
            }
        }
    }

    fun togglePrivateSpaceLock() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val handle = getPrivateSpaceUserHandle(appContext) ?: return
        try {
            isPrivateSpaceToggling = true
            val userManager = appContext.getSystemService(Context.USER_SERVICE) as UserManager
            val currentlyLocked = userManager.isQuietModeEnabled(handle)
            userManager.requestQuietModeEnabled(!currentlyLocked, handle)
        } catch (e: Exception) {
            isPrivateSpaceToggling = false
            e.printStackTrace()
        }
    }

    fun setDefaultClockApp() {
        viewModelScope.launch {
            try {
                Constants.CLOCK_APP_PACKAGES.firstOrNull {
                    appContext.isPackageInstalled(it)
                }?.let { packageName ->
                    appContext.packageManager.getLaunchIntentForPackage(
                        packageName
                    )?.component?.className?.let {
                        prefs.clockAppPackage = packageName
                        prefs.clockAppClassName = it
                        prefs.clockAppUser = android.os.Process.myUserHandle().toString()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
