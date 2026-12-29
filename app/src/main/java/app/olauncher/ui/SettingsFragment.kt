package app.olauncher.ui

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.DocumentsContract
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.SeekBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.net.toUri
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import app.olauncher.BuildConfig
import app.olauncher.MainViewModel
import app.olauncher.NoteViewModel
import app.olauncher.R
import app.olauncher.ScreenEvent
import app.olauncher.SyncStatus
import app.olauncher.data.Constants
import app.olauncher.data.DEFAULT_LINK_COLOR
import app.olauncher.data.MAX_HOME_APPS
import app.olauncher.data.MAX_TEXT_SCALE
import app.olauncher.data.Prefs
import app.olauncher.databinding.FragmentSettingsBinding
import app.olauncher.helper.Backup
import app.olauncher.helper.HOME_ZONE_STEPS
import app.olauncher.helper.SyncError
import app.olauncher.helper.collectWhileStarted
import app.olauncher.helper.getColorFromAttr
import app.olauncher.helper.homeZonePercent
import app.olauncher.helper.homeZoneStep
import app.olauncher.helper.isAccessServiceEnabled
import app.olauncher.helper.isTablet
import app.olauncher.helper.openAppInfo
import app.olauncher.helper.openUrl
import app.olauncher.helper.percentStep
import app.olauncher.helper.percentSteps
import app.olauncher.helper.rateApp
import app.olauncher.helper.scalePercent
import app.olauncher.helper.shareApp
import app.olauncher.helper.showToast
import app.olauncher.helper.stepPercent
import app.olauncher.helper.syncFolderName
import app.olauncher.listener.DeviceAdmin
import java.util.Date
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SettingsFragment :
    BaseFragment(),
    View.OnClickListener,
    View.OnLongClickListener {

    private lateinit var prefs: Prefs
    private lateinit var viewModel: MainViewModel
    private val noteViewModel: NoteViewModel by activityViewModels()
    private lateinit var deviceManager: DevicePolicyManager
    private lateinit var componentName: ComponentName

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root.also(::padForSystemBars)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = Prefs(requireContext())
        viewModel = activity?.run {
            ViewModelProvider(this)[MainViewModel::class.java]
        } ?: throw Exception("Invalid Activity")
        viewModel.isOlauncherDefault()

        deviceManager =
            requireContext().getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        componentName = ComponentName(requireContext(), DeviceAdmin::class.java)
        checkAdminPermission()

        binding.homeAppsNumBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                if (fromUser && value != prefs.homeAppsNum) updateHomeAppsNum(value)
            }
            override fun onStartTrackingTouch(bar: SeekBar?) = Unit
            override fun onStopTrackingTouch(bar: SeekBar?) = Unit
        })
        updateHomeAppsNum(prefs.homeAppsNum, save = false)
        binding.homeZoneBar.max = HOME_ZONE_STEPS
        binding.homeZoneBar.progress = homeZoneStep(prefs.homeZonePercent)
        binding.homeZoneBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                if (!fromUser) return
                prefs.homeZonePercent = homeZonePercent(value)
                populateLayoutSettings()
            }
            override fun onStartTrackingTouch(bar: SeekBar?) = Unit
            override fun onStopTrackingTouch(bar: SeekBar?) = Unit
        })
        populateKeyboardText()
        populateScratchpadOptions()
        populateTextColour()
        binding.appIcons.isChecked = prefs.showAppIcons
        populateLockSettings()
        initTextSizes()
        populateScratchpadSize()
        populateLayoutSettings()
        populateAlignment()
        populateStatusBar()
        populateDateTime()
        populateSwipeApps()
        populateSwipeDownAction()
        binding.appVersion.text = "${getString(R.string.app_name)} ${BuildConfig.VERSION_NAME}"
        initClickListeners()
        initObservers()
    }

    private val exportScratchpad =
        registerForActivityResult(
            ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            viewModel.isPickingDocument = false
            uri ?: return@registerForActivityResult
            val backup = Backup.encode(prefs.allSettings, noteViewModel.text.value)
            val ok = runCatching {
                requireContext().contentResolver.openOutputStream(uri, "wt")!!.use {
                    it.write(backup.toByteArray())
                }
            }.isSuccess
            requireContext().showToast(
                getString(if (ok) R.string.backup_saved else R.string.backup_failed)
            )
        }

    private val importScratchpad =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            viewModel.isPickingDocument = false
            uri ?: return@registerForActivityResult
            val context = requireContext()
            // Strict UTF-8 decode and a size cap reject binaries and huge files before they replace the note.
            val text = runCatching {
                val buf = ByteArray(MAX_RESTORE_BYTES + 1)
                val size = context.contentResolver.openInputStream(uri)!!.use { input ->
                    var n = 0
                    while (n <
                        buf.size
                    ) {
                        n += input.read(buf, n, buf.size - n).takeIf { it >= 0 } ?: break
                    }
                    n
                }
                require(size <= MAX_RESTORE_BYTES)
                Charsets.UTF_8.newDecoder().decode(
                    java.nio.ByteBuffer.wrap(buf, 0, size)
                ).toString().removePrefix("\uFEFF").also {
                    require('\u0000' !in it)
                }
            }.getOrNull()
            // A full backup restores settings and apps too; any other text file (e.g. an old scratchpad.md backup) is just the note.
            val backup = text?.let { runCatching { Backup.decode(it) } }
            if (text == null ||
                backup?.isFailure == true
            ) {
                return@registerForActivityResult context.showToast(
                    getString(R.string.restore_failed)
                )
            }
            val full = backup?.getOrNull()
            restoreDialog = AlertDialog.Builder(context)
                .setMessage(
                    if (full !=
                        null
                    ) {
                        R.string.restore_full_confirmation
                    } else {
                        R.string.restore_confirmation
                    }
                )
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.restore_scratchpad) { _, _ ->
                    // Synced on the next resume of the home screen, as an edit made on the phone.
                    noteViewModel.replace(full?.note ?: text)
                    if (full != null) {
                        prefs.replaceSettings(full.settings)
                        requireActivity().recreate()
                    }
                }
                .show()
        }

    // Dismissed with the view: left open over the home screen, its restore would be overwritten by the old note.
    private var restoreDialog: AlertDialog? = null

    private val pickSyncFolder =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            viewModel.isPickingDocument = false
            uri ?: return@registerForActivityResult
            requireContext().contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            noteViewModel.syncWith(uri)
            requireContext().showToast(getString(R.string.sync_folder_set))
        }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.hiddenApps -> showHiddenApps()

            R.id.appInfo -> openAppInfo(
                requireContext(),
                Process.myUserHandle(),
                BuildConfig.APPLICATION_ID
            )

            R.id.setLauncher -> viewModel.send(ScreenEvent.ChooseLauncher)

            R.id.toggleLock -> toggleLockMode()

            R.id.autoShowKeyboard -> toggleKeyboardText()

            R.id.autoLaunchSingle -> {
                prefs.autoLaunchSingleResult = !prefs.autoLaunchSingleResult
                populateKeyboardText()
            }

            R.id.scratchpadFont -> pick(
                R.string.scratchpad_font,
                SCRATCHPAD_FONTS.map {
                    getString(it.value) to
                        it.key
                },
                prefs.scratchpadFont
            ) {
                prefs.scratchpadFont = it
                populateScratchpadOptions()
            }

            R.id.scratchpadAccent -> {
                showColorPicker(prefs.scratchpadAccent, DEFAULT_LINK_COLOR) {
                    prefs.scratchpadAccent = it
                    populateScratchpadOptions()
                }
            }

            R.id.textColour -> {
                val theme = requireContext().getColorFromAttr(R.attr.primaryColor)
                showColorPicker(
                    prefs.homeTextColor.takeIf { it != 0 } ?: theme,
                    0,
                    R.string.text_colour,
                    R.string.text_colour_preview,
                    underline = false
                ) {
                    prefs.homeTextColor = it
                    populateTextColour()
                }
            }

            R.id.appIcons -> {
                prefs.showAppIcons = !prefs.showAppIcons
                binding.appIcons.isChecked = prefs.showAppIcons
            }

            R.id.formatToolbarToggle -> {
                prefs.formatToolbar = !prefs.formatToolbar
                populateScratchpadOptions()
            }

            R.id.alignment -> pick(
                R.string.home_layout_alignment,
                listOf(
                    getString(R.string.left) to Gravity.START,
                    getString(R.string.center) to Gravity.CENTER,
                    getString(R.string.right) to Gravity.END
                ),
                prefs.homeAlignment
            ) {
                prefs.homeAlignment = it
                populateAlignment()
            }

            R.id.statusBar -> toggleStatusBar()

            R.id.dateTime -> pick(
                R.string.show_date_time,
                listOf(
                    getString(R.string.on) to Constants.DateTime.ON,
                    getString(R.string.off) to Constants.DateTime.OFF,
                    getString(R.string.date_only) to Constants.DateTime.DATE_ONLY
                ),
                prefs.dateTimeVisibility
            ) { toggleDateTime(it) }

            R.id.clockAppearance -> findNavController().navigate(
                R.id.action_settingsFragment_to_clockAppearanceFragment
            )

            R.id.toolbarButtons -> findNavController().navigate(
                R.id.action_settingsFragment_to_noteToolsFragment
            )

            R.id.scratchpadLineSpacing -> pick(
                R.string.scratchpad_line_height,
                (10..20).map {
                    String.format(
                        "%.1f",
                        it / 10f
                    ) to
                        it / 10f
                },
                prefs.scratchpadLineSpacing
            ) {
                prefs.scratchpadLineSpacing = it
                populateScratchpadSize()
            }

            R.id.appSpacingValue -> pick(R.string.app_spacing, scales(2.0f), prefs.appSpacing) {
                prefs.appSpacing =
                    it
                populateLayoutSettings()
            }

            R.id.homeBottomMarginValue -> pick(
                R.string.home_bottom_margin,
                listOf(320, 240, 160, 120, 80, 56, 40, 24, 12, 0).map {
                    "$it dp" to
                        it
                },
                prefs.homeBottomMargin
            ) {
                prefs.homeBottomMargin = it
                populateLayoutSettings()
            }

            R.id.homeColumnsValue -> pick(
                R.string.home_columns,
                (1..2).map {
                    "$it" to it
                },
                prefs.homeColumns
            ) {
                prefs.homeColumns = it
                populateLayoutSettings()
            }

            R.id.dateTimeTop -> {
                prefs.dateTimeTop = !prefs.dateTimeTop
                populateLayoutSettings()
            }

            R.id.swipeLeftApp -> pickSwipeAction(isLeft = true)

            R.id.swipeRightApp -> pickSwipeAction(isLeft = false)

            R.id.swipeDownAction -> pick(
                R.string.swipe_down_for,
                listOf(
                    getString(R.string.notifications) to Constants.SwipeDownAction.NOTIFICATIONS,
                    getString(R.string.search) to Constants.SwipeDownAction.SEARCH
                ),
                prefs.swipeDownAction
            ) { updateSwipeDownAction(it) }

            R.id.share -> requireActivity().shareApp()

            R.id.syncFolder ->
                noteViewModel.syncStatus.value.error?.let(::showSyncError)
                    ?: launchSyncFolderPicker()

            R.id.backupScratchpad -> {
                viewModel.isPickingDocument = true
                exportScratchpad.launch(Backup.fileName(Date()))
            }

            R.id.restoreScratchpad -> {
                viewModel.isPickingDocument = true
                importScratchpad.launch(arrayOf("*/*"))
            }

            R.id.rate -> {
                requireActivity().rateApp()
            }

            R.id.github -> requireContext().openUrl(Constants.URL_GITHUB)

            R.id.privacy -> requireContext().openUrl(Constants.URL_PRIVACY)
        }
    }

    override fun onLongClick(view: View): Boolean {
        when (view.id) {
            R.id.alignment -> {
                prefs.appLabelAlignment = prefs.homeAlignment
                findNavController().navigate(R.id.action_settingsFragment_to_appListFragment)
                requireContext().showToast(getString(R.string.alignment_changed))
            }

            R.id.swipeLeftApp -> toggleSwipeLeft()

            R.id.swipeRightApp -> toggleSwipeRight()

            R.id.toggleLock -> startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

            R.id.syncFolder -> {
                noteViewModel.stopSync()
                requireContext().showToast(getString(R.string.sync_folder_cleared))
            }
        }
        return true
    }

    private fun initClickListeners() {
        binding.hiddenApps.setOnClickListener(this)
        binding.scrollLayout.setOnClickListener(this)
        binding.appInfo.setOnClickListener(this)
        binding.setLauncher.setOnClickListener(this)
        // Rows are tapped as a whole; the value view inside keeps the id onClick dispatches on.
        listOf(
            binding.autoShowKeyboard, binding.autoLaunchSingle, binding.scratchpadFont,
            binding.scratchpadAccent, binding.formatToolbarToggle,
            binding.toggleLock, binding.alignment, binding.statusBar,
            binding.dateTime, binding.swipeLeftApp, binding.swipeRightApp, binding.swipeDownAction,
            binding.scratchpadLineSpacing,
            binding.textColour, binding.appIcons, binding.appSpacingValue,
            binding.homeBottomMarginValue,
            binding.homeColumnsValue, binding.dateTimeTop, binding.syncFolder
        ).forEach { v -> (v.parent as View).setOnClickListener { onClick(v) } }
        listOf(
            binding.alignment,
            binding.swipeLeftApp,
            binding.swipeRightApp,
            binding.toggleLock,
            binding.syncFolder
        ).forEach { v -> (v.parent as View).setOnLongClickListener { onLongClick(v) } }
        binding.clockAppearance.setOnClickListener(this)
        binding.toolbarButtons.setOnClickListener(this)

        binding.backupScratchpad.setOnClickListener(this)
        binding.restoreScratchpad.setOnClickListener(this)
        binding.share.setOnClickListener(this)
        binding.rate.setOnClickListener(this)
        binding.github.setOnClickListener(this)
        binding.privacy.setOnClickListener(this)
    }

    private fun initObservers() {
        if (prefs.firstSettingsOpen) {
            viewModel.send(ScreenEvent.ShowDialog(Constants.Dialog.ABOUT))
            prefs.firstSettingsOpen = false
        }
        noteViewModel.syncStatus.collectWhileStarted(viewLifecycleOwner, ::populateSyncStatus)
        keepSyncing()
        viewModel.isOlauncherDefault.collectWhileStarted(viewLifecycleOwner) {
            if (it == true) {
                binding.setLauncher.text = getString(R.string.change_default_launcher)
            }
        }
    }

    /** The home screen, which syncs otherwise, is gone while this one is open. */
    private fun keepSyncing() {
        val owner = viewLifecycleOwner
        owner.lifecycleScope.launch {
            owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    noteViewModel.sync(ifChanged = true)
                    delay(3000)
                }
            }
        }
    }

    private fun populateSyncStatus(status: SyncStatus) {
        binding.syncFolder.text = when {
            status.folder.isEmpty() -> getString(R.string.sync_off)

            status.error != null -> getString(status.error.label())

            else -> {
                val folder = status.folder.toUri()
                syncFolderName(folder.authority, DocumentsContract.getTreeDocumentId(folder))
                    ?: "scratchpad.md"
            }
        }
    }

    private fun showSyncError(error: SyncError) {
        AlertDialog.Builder(requireContext())
            .setTitle(error.label())
            .setMessage(R.string.sync_error_message)
            .setPositiveButton(R.string.sync_pick_folder) { _, _ -> launchSyncFolderPicker() }
            .setNeutralButton(R.string.sync_retry) { _, _ -> retrySync() }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
            .dismissWithView(this)
    }

    private fun retrySync() {
        viewLifecycleOwner.lifecycleScope.launch {
            noteViewModel.sync().join()
            val error = noteViewModel.syncStatus.value.error
            requireContext().showToast(getString(error?.label() ?: R.string.sync_folder_set))
        }
    }

    private fun launchSyncFolderPicker() {
        viewModel.isPickingDocument = true
        pickSyncFolder.launch(null)
    }

    private fun toggleSwipeLeft() {
        prefs.swipeLeftEnabled = !prefs.swipeLeftEnabled
        populateSwipeApps()
        requireContext().showToast(
            getString(
                if (prefs.swipeLeftEnabled) {
                    R.string.swipe_left_app_enabled
                } else {
                    R.string.swipe_left_app_disabled
                }
            )
        )
    }

    private fun toggleSwipeRight() {
        prefs.swipeRightEnabled = !prefs.swipeRightEnabled
        populateSwipeApps()
        requireContext().showToast(
            getString(
                if (prefs.swipeRightEnabled) {
                    R.string.swipe_right_app_enabled
                } else {
                    R.string.swipe_right_app_disabled
                }
            )
        )
    }

    private fun toggleStatusBar() {
        prefs.showStatusBar = !prefs.showStatusBar
        populateStatusBar()
    }

    private fun populateStatusBar() {
        if (prefs.showStatusBar) showStatusBar() else hideStatusBar()
        binding.statusBar.isChecked = prefs.showStatusBar
    }

    private fun toggleDateTime(selected: Int) {
        prefs.dateTimeVisibility = selected
        populateDateTime()
    }

    private fun populateDateTime() {
        binding.dateTime.text = getString(
            when (prefs.dateTimeVisibility) {
                Constants.DateTime.DATE_ONLY -> R.string.date
                Constants.DateTime.ON -> R.string.on
                else -> R.string.off
            }
        )
    }

    // Through decorView: a rebuilt screen gets here before its window has one, and asking the window crashes.
    private fun showStatusBar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            requireActivity().window.decorView.windowInsetsController?.show(
                WindowInsets.Type.statusBars()
            )
        } else {
            @Suppress("DEPRECATION", "InlinedApi")
            requireActivity().window.decorView.apply {
                systemUiVisibility =
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            }
        }
    }

    private fun hideStatusBar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            requireActivity().window.decorView.windowInsetsController?.hide(
                WindowInsets.Type.statusBars()
            )
        } else {
            @Suppress("DEPRECATION")
            requireActivity().window.decorView.apply {
                systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE or View.SYSTEM_UI_FLAG_FULLSCREEN
            }
        }
    }

    private fun showHiddenApps() {
        if (prefs.hiddenApps.isEmpty()) {
            requireContext().showToast(getString(R.string.no_hidden_apps))
            return
        }
        viewModel.getHiddenApps()
        findNavController().navigate(
            R.id.action_settingsFragment_to_appListFragment,
            bundleOf(Constants.Key.FLAG to Constants.FLAG_HIDDEN_APPS)
        )
    }

    private fun checkAdminPermission() {
        val isAdmin: Boolean = deviceManager.isAdminActive(componentName)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            prefs.lockModeOn = isAdmin
        }
    }

    private fun toggleLockMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (!isAccessServiceEnabled(requireContext())) {
                requireContext().showAccessibilityDisclosure { prefs.lockModeOn = true }
                return
            }
            prefs.lockModeOn = !prefs.lockModeOn
        } else {
            val isAdmin: Boolean = deviceManager.isAdminActive(componentName)
            if (isAdmin) {
                removeActiveAdmin("Admin permission removed.")
                prefs.lockModeOn = false
            } else {
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, componentName)
                intent.putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    getString(R.string.admin_permission_message)
                )
                requireActivity().startActivityForResult(
                    intent,
                    Constants.REQUEST_CODE_ENABLE_ADMIN
                )
            }
        }
        populateLockSettings()
    }

    private fun removeActiveAdmin(toastMessage: String? = null) {
        try {
            deviceManager.removeActiveAdmin(componentName) // for backward compatibility
            requireContext().showToast(toastMessage)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun updateHomeAppsNum(num: Int, save: Boolean = true) {
        binding.homeAppsNum.text = num.coerceAtMost(MAX_HOME_APPS).toString()
        binding.homeAppsNumBar.max = MAX_HOME_APPS
        binding.homeAppsNumBar.progress = num
        if (!save) return
        prefs.homeAppsNum = num
    }

    private fun <T> pick(
        title: Int,
        options: List<Pair<String, T>>,
        current: T,
        onPick: (T) -> Unit
    ) = showChoices(getString(title), options, current, onPick)

    /** 0.5 up to [max] in 0.1 steps, labelled like the row summary. */
    private fun scales(max: Float) = (5..Math.round(max * 10)).map {
        String.format("%.1f", it / 10f) to
            it / 10f
    }

    private fun populateLayoutSettings() {
        binding.appSpacingValue.text = String.format("%.1f", prefs.appSpacing)
        binding.homeBottomMarginValue.text = "${prefs.homeBottomMargin} dp"
        binding.homeZoneValue.text = prefs.homeZonePercent.let {
            if (it == 0) getString(R.string.home_zone_auto) else "$it%"
        }
        binding.homeColumnsValue.text = "${prefs.homeColumns}"
        binding.dateTimeTop.isChecked = prefs.dateTimeTop
    }

    private fun toggleKeyboardText() {
        if (prefs.autoShowKeyboard && prefs.keyboardMessageShown.not()) {
            viewModel.send(ScreenEvent.ShowDialog(Constants.Dialog.KEYBOARD))
            prefs.keyboardMessageShown = true
        } else {
            prefs.autoShowKeyboard = !prefs.autoShowKeyboard
            populateKeyboardText()
        }
    }

    private fun populateScratchpadSize() {
        binding.scratchpadLineSpacing.text = String.format("%.1f", prefs.scratchpadLineSpacing)
    }

    private fun initTextSizes() {
        bindTextSize(
            binding.textSizeValue,
            binding.textSizeBar,
            R.string.text_size,
            50..if (isTablet(requireContext())) 200 else 150,
            prefs.textSizeScale
        ) {
            prefs.textSizeScale = it
            viewModel.isResizingText = true
            requireActivity().recreate()
        }
        // These two apply when the home view is rebuilt on return, so no activity recreate needed.
        bindTextSize(
            binding.appTextScaleValue,
            binding.appTextScaleBar,
            R.string.app_text_size,
            50..scalePercent(MAX_TEXT_SCALE),
            prefs.appTextScale
        ) { prefs.appTextScale = it }
        bindTextSize(
            binding.scratchpadSizeValue,
            binding.scratchpadSizeBar,
            R.string.scratchpad_text_size,
            50..scalePercent(MAX_TEXT_SCALE),
            prefs.scratchpadTextScale
        ) { prefs.scratchpadTextScale = it }
    }

    /** A slider in coarse steps; tapping the row types an exact percent. */
    private fun bindTextSize(
        value: TextView,
        bar: SeekBar,
        title: Int,
        range: IntRange,
        scale: Float,
        save: (Float) -> Unit
    ) {
        var percent = scalePercent(scale)
        fun commit(picked: Int) {
            value.text = "$picked%"
            if (picked == percent) return
            percent = picked
            save(picked / 100f)
        }
        // A rebuilt screen would otherwise get the old bar position back over the saved size.
        bar.isSaveEnabled = false
        value.text = "$percent%"
        bar.max = percentSteps(range)
        bar.progress = percentStep(percent, range)
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            private var dragging = false
            private var moved = false

            override fun onProgressChanged(bar: SeekBar, step: Int, fromUser: Boolean) {
                if (!fromUser) return
                val picked = stepPercent(step, range)
                // Keys and screen readers move the bar without a drag, so nothing would save it later.
                if (!dragging) return commit(picked)
                moved = true
                value.text = "$picked%"
            }
            override fun onStartTrackingTouch(bar: SeekBar) {
                dragging = true
                moved = false
            }
            override fun onStopTrackingTouch(bar: SeekBar) {
                dragging = false
                // An untouched bar keeps a typed size that falls between two steps.
                if (moved) commit(stepPercent(bar.progress, range))
            }
        })
        (value.parent as View).setOnClickListener {
            showPercentInput(getString(title), percent, range) {
                bar.progress = percentStep(it, range)
                commit(it)
            }
        }
    }

    private fun populateScratchpadOptions() {
        binding.scratchpadFont.setText(SCRATCHPAD_FONTS[prefs.scratchpadFont] ?: R.string.font_sans)
        binding.scratchpadAccent.text = String.format("#%06X", prefs.scratchpadAccent and 0xFFFFFF)
        binding.scratchpadAccent.setTextColor(prefs.scratchpadAccent)
        binding.formatToolbarToggle.isChecked = prefs.formatToolbar
        binding.toolbarButtons.isVisible = prefs.formatToolbar
    }

    private fun populateTextColour() {
        val color = prefs.homeTextColor
        binding.textColour.text =
            if (color ==
                0
            ) {
                getString(R.string.accent_default)
            } else {
                String.format("#%06X", color and 0xFFFFFF)
            }
        binding.textColour.setTextColor(
            if (color ==
                0
            ) {
                requireContext().getColorFromAttr(R.attr.primaryColorTrans80)
            } else {
                color
            }
        )
    }

    private fun populateKeyboardText() {
        binding.autoShowKeyboard.isChecked = prefs.autoShowKeyboard
        binding.autoLaunchSingle.isChecked = prefs.autoLaunchSingleResult
    }

    private fun populateAlignment() {
        when (prefs.homeAlignment) {
            Gravity.START -> binding.alignment.text = getString(R.string.left)
            Gravity.CENTER -> binding.alignment.text = getString(R.string.center)
            Gravity.END -> binding.alignment.text = getString(R.string.right)
        }
    }

    private fun populateLockSettings() {
        binding.toggleLock.isChecked = prefs.lockModeOn &&
            (
                Build.VERSION.SDK_INT < Build.VERSION_CODES.P ||
                    isAccessServiceEnabled(requireContext())
                )
    }

    private fun populateSwipeDownAction() {
        binding.swipeDownAction.text = when (prefs.swipeDownAction) {
            Constants.SwipeDownAction.NOTIFICATIONS -> getString(R.string.notifications)
            else -> getString(R.string.search)
        }
    }

    private fun updateSwipeDownAction(swipeDownFor: Int) {
        prefs.swipeDownAction = swipeDownFor
        populateSwipeDownAction()
    }

    private fun populateSwipeApps() {
        val recents = getString(R.string.recent_apps)
        // Until an app is chosen the saved names are English defaults.
        binding.swipeLeftApp.text = when {
            prefs.swipeLeftRecents -> recents
            prefs.appPackageSwipeLeft.isEmpty() -> getString(R.string.swipe_default_camera)
            else -> prefs.appNameSwipeLeft
        }
        binding.swipeRightApp.text = when {
            prefs.swipeRightRecents -> recents
            prefs.appPackageSwipeRight.isEmpty() -> getString(R.string.swipe_default_phone)
            else -> prefs.appNameSwipeRight
        }
        binding.swipeLeftApp.alpha = if (prefs.swipeLeftEnabled) 1f else 0.5f
        binding.swipeRightApp.alpha = if (prefs.swipeRightEnabled) 1f else 0.5f
    }

    private fun pickSwipeAction(isLeft: Boolean) {
        if (!(if (isLeft) prefs.swipeLeftEnabled else prefs.swipeRightEnabled)) {
            requireContext().showToast(getString(R.string.long_press_to_enable))
            return
        }
        val flag =
            if (isLeft) Constants.FLAG_SET_SWIPE_LEFT_APP else Constants.FLAG_SET_SWIPE_RIGHT_APP
        val recents = if (isLeft) prefs.swipeLeftRecents else prefs.swipeRightRecents
        // An app already in use isn't pre-selected: picking the same entry again must open the list.
        showChoices(
            getString(if (isLeft) R.string.swipe_left_app else R.string.swipe_right_app),
            listOf(getString(R.string.recent_apps), getString(R.string.choose_app)),
            if (recents) 0 else -1
        ) { choice ->
            if (choice == 0) {
                setSwipeRecents(isLeft)
            } else {
                showAppList(flag)
            }
        }
    }

    private fun setSwipeRecents(isLeft: Boolean) {
        if (isLeft) prefs.swipeLeftRecents = true else prefs.swipeRightRecents = true
        populateSwipeApps()
        if (!isAccessServiceEnabled(requireContext())) {
            requireContext().showAccessibilityDisclosure()
        }
    }

    private fun showAppList(flag: Int) {
        viewModel.getAppList(true)
        findNavController().navigate(
            R.id.action_settingsFragment_to_appListFragment,
            bundleOf(Constants.Key.FLAG to flag)
        )
    }

    override fun onDestroyView() {
        restoreDialog?.dismiss()
        super.onDestroyView()
        _binding = null
    }

    override fun onDestroy() {
        viewModel.send(ScreenEvent.CheckForMessages)
        super.onDestroy()
    }
}
private const val MAX_RESTORE_BYTES = 1024 * 1024

private fun SyncError.label() = when (this) {
    SyncError.NO_ACCESS -> R.string.sync_no_access
    SyncError.UNREADABLE -> R.string.sync_unreadable
    SyncError.WRITE_FAILED -> R.string.sync_write_failed
}

/** Typeface family -> label, in cycle order. */
private val SCRATCHPAD_FONTS = linkedMapOf(
    "sans-serif" to R.string.font_sans,
    "serif" to R.string.font_serif,
    "monospace" to R.string.font_mono
)
