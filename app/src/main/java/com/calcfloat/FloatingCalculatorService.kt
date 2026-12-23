package com.calcfloat

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.service.quicksettings.TileService
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class FloatingCalculatorService : Service(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private lateinit var lifecycleRegistry: LifecycleRegistry
    private lateinit var savedStateRegistryController: SavedStateRegistryController
    private lateinit var windowManager: WindowManager
    private val store = ViewModelStore()

    private var overlayView: ComposeView? = null
    private var dismissZoneView: ComposeView? = null
    private lateinit var windowParams: WindowManager.LayoutParams

    private val minimizedState = mutableStateOf(false)
    private val isMaximizedState = mutableStateOf(false)
    private val isOverDismissZoneState = mutableStateOf(false)
    private val transparencyState = mutableFloatStateOf(0f)
    private val availableUpdateState = mutableStateOf<UpdateInfo?>(null)
    private val checkingUpdateState = mutableStateOf(false)
    private val downloadingUpdateState = mutableStateOf(false)
    private val installingUpdateState = mutableStateOf(false)
    private val downloadProgressState = mutableIntStateOf(0)
    private val updateFeedbackState = mutableStateOf<String?>(null)
    private val autoUpdateEnabledState = mutableStateOf(true)
    private val themeState = mutableStateOf(CalculatorThemeRepository.presets.first().config)
    private val languageState = mutableStateOf(AppLanguage.PT)

    private var savedWidth = 0
    private var savedHeight = 0
    private var preMaximizeX = 0
    private var preMaximizeY = 0
    private var preMaximizeWidth = 0
    private var preMaximizeHeight = 0

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)
        lifecycleRegistry = LifecycleRegistry(this)
        savedStateRegistryController = SavedStateRegistryController.create(this)
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED

        transparencyState.floatValue = CalculatorThemeRepository.loadTransparency(this)
        themeState.value = CalculatorThemeRepository.loadTheme(this)
        autoUpdateEnabledState.value = UpdateChecker.isAutoCheckEnabled(this)
        languageState.value = AppLocalization.loadLanguage(this)

        createNotificationChannel()
        if (runCatching { startForegroundNotification() }.isFailure) {
            stopSelf()
            return
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        showOverlay()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (overlayView == null) {
            showOverlay()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val view = overlayView ?: return
        if (!::windowParams.isInitialized) return
        if (isMaximizedState.value && !minimizedState.value) {
            windowParams.x = 0
            windowParams.y = 0
            windowParams.width = screenWidth()
            windowParams.height = screenHeight()
        } else {
            windowParams.width = min(windowParams.width, screenWidth())
            windowParams.height = min(windowParams.height, screenHeight())
            clampWindow()
        }
        safeUpdateViewLayout(view)
    }

    override fun onDestroy() {
        hideDismissZone()
        overlayView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            }
            view.disposeComposition()
        }
        overlayView = null
        if (this::lifecycleRegistry.isInitialized) {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        }
        store.clear()
        setRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun showOverlay() {
        if (overlayView != null) return
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        val screenWidth = screenWidth()
        val screenHeight = screenHeight()
        val minWidth = dp(165)
        val minHeight = dp(245)
        val width = min(dp(330), max(minWidth, screenWidth - dp(24)))
        val height = min(dp(500), max(minHeight, screenHeight - dp(72)))

        windowParams = WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = max(0, screenWidth - width - dp(12))
            y = max(dp(40), (screenHeight - height) / 3)
            alpha = 1f
            title = "CalcFloat"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
            }
        }

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@FloatingCalculatorService)
            setViewTreeViewModelStoreOwner(this@FloatingCalculatorService)
            setViewTreeSavedStateRegistryOwner(this@FloatingCalculatorService)
            setContent {
                CalcFloatTheme {
                    val service = this@FloatingCalculatorService
                    var calcState by remember { mutableStateOf(CalcState()) }
                    var copied by remember { mutableStateOf(false) }
                    var pixCopied by remember { mutableStateOf(false) }
                    var copyResetJob by remember { mutableStateOf<Job?>(null) }
                    var pixCopyResetJob by remember { mutableStateOf<Job?>(null) }
                    val scope = rememberCoroutineScope()
                    val clipboard = remember {
                        service.getSystemService(ClipboardManager::class.java)
                    }
                    val minimized by minimizedState
                    val isMaximized by isMaximizedState
                    val transparency by transparencyState
                    val availableUpdate by availableUpdateState
                    val checkingUpdate by checkingUpdateState
                    val downloadingUpdate by downloadingUpdateState
                    val installingUpdate by installingUpdateState
                    val downloadProgress by downloadProgressState
                    val updateFeedback by updateFeedbackState
                    val autoUpdateEnabled by autoUpdateEnabledState
                    val themeConfig by themeState
                    val language by languageState
                    val strings = remember(language) { AppLocalization.strings(language) }

                    LaunchedEffect(autoUpdateEnabled) {
                        if (autoUpdateEnabled && UpdateChecker.shouldAutoCheck(service)) {
                            when (val res = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME, language)) {
                                is UpdateCheckResult.Available -> {
                                    UpdateChecker.markAutoChecked(service)
                                    availableUpdateState.value = res.info
                                }
                                is UpdateCheckResult.UpToDate -> {
                                    UpdateChecker.markAutoChecked(service)
                                }
                                is UpdateCheckResult.Error -> Unit
                            }
                        }
                    }

                    LaunchedEffect(Unit) {
                        UpdateChecker.installEvents.collect { event ->
                            val currentStrings = AppLocalization.strings(languageState.value)
                            when (event) {
                                is UpdateInstallEvent.PendingUserConfirmation -> {
                                    installingUpdateState.value = false
                                    updateFeedbackState.value = currentStrings.confirmUpdatePrompt
                                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && !minimizedState.value) {
                                        minimizeWindow()
                                    }
                                }
                                is UpdateInstallEvent.Success -> {
                                    installingUpdateState.value = false
                                    availableUpdateState.value = null
                                    updateFeedbackState.value = currentStrings.updateInstalledSuccess
                                }
                                is UpdateInstallEvent.Cancelled -> {
                                    installingUpdateState.value = false
                                    updateFeedbackState.value = currentStrings.updateInstallCancelled
                                }
                                is UpdateInstallEvent.Error -> {
                                    installingUpdateState.value = false
                                    updateFeedbackState.value = event.message
                                }
                            }
                        }
                    }

                    LaunchedEffect(installingUpdate) {
                        if (installingUpdate) {
                            delay(30_000L)
                            installingUpdateState.value = false
                        }
                    }

                    FloatingCalculatorContent(
                        state = calcState,
                        themeConfig = themeConfig,
                        language = language,
                        transparency = transparency,
                        minimized = minimized,
                        isMaximized = isMaximized,
                        copied = copied,
                        pixCopied = pixCopied,
                        onDigit = { calcState = CalculatorEngine.digit(calcState, it) },
                        onDecimal = { calcState = CalculatorEngine.decimal(calcState) },
                        onOperator = { calcState = CalculatorEngine.operator(calcState, it, language) },
                        onEquals = { calcState = CalculatorEngine.equals(calcState, language) },
                        onPercent = { calcState = CalculatorEngine.percent(calcState) },
                        onToggleSign = { calcState = CalculatorEngine.toggleSign(calcState) },
                        onClear = { calcState = CalculatorEngine.clear(calcState) },
                        onClearHistory = { calcState = CalculatorEngine.clearHistory(calcState) },
                        onSelectHistoryItem = { item ->
                            calcState = CalculatorEngine.applyHistoryResult(calcState, item.result)
                        },
                        onBackspace = { calcState = CalculatorEngine.backspace(calcState) },
                        onCopy = {
                            if (!calcState.error) {
                                val textToCopy = CalculatorEngine.formatCopyText(calcState, language)
                                val ok = runCatching {
                                    clipboard?.setPrimaryClip(
                                        ClipData.newPlainText("CalcFloat", textToCopy)
                                    )
                                }.isSuccess
                                if (ok) {
                                    copied = true
                                    copyResetJob?.cancel()
                                    copyResetJob = scope.launch {
                                        delay(1300)
                                        copied = false
                                    }
                                }
                            }
                        },
                        onCopyPixKey = {
                            val ok = runCatching {
                                clipboard?.setPrimaryClip(
                                    ClipData.newPlainText("CalcFloat Pix", SUPPORT_PIX_KEY)
                                )
                            }.isSuccess
                            if (ok) {
                                pixCopied = true
                                pixCopyResetJob?.cancel()
                                pixCopyResetJob = scope.launch {
                                    delay(2000)
                                    pixCopied = false
                                }
                            }
                        },
                        onOpenMercadoPago = { openMercadoPagoLink() },
                        onDrag = ::moveBy,
                        onBubbleDragStart = ::onBubbleDragStart,
                        onBubbleDragEnd = ::onBubbleDragEnd,
                        onBubbleDragCancel = ::hideDismissZone,
                        onResize = ::resizeBy,
                        onResizeEdge = ::resizeFromEdge,
                        onToggleMaximize = ::toggleMaximize,
                        onMinimize = ::minimizeWindow,
                        onRestore = ::restoreWindow,
                        onClose = { stopSelf() },
                        availableUpdate = availableUpdate,
                        checkingUpdate = checkingUpdate,
                        downloadingUpdate = downloadingUpdate,
                        downloadProgress = downloadProgress,
                        updateFeedback = updateFeedback,
                        autoUpdateEnabled = autoUpdateEnabled,
                        onAutoUpdateEnabledChange = { enabled ->
                            autoUpdateEnabledState.value = enabled
                            UpdateChecker.setAutoCheckEnabled(service, enabled)
                        },
                        onCheckUpdate = {
                            if (!checkingUpdateState.value && !downloadingUpdateState.value && !installingUpdateState.value) {
                                scope.launch {
                                    val currentStrings = AppLocalization.strings(languageState.value)
                                    checkingUpdateState.value = true
                                    updateFeedbackState.value = currentStrings.checkingUpdatesLabel
                                    try {
                                        when (val res = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME, languageState.value)) {
                                            is UpdateCheckResult.Available -> {
                                                availableUpdateState.value = res.info
                                                updateFeedbackState.value = String.format(
                                                    currentStrings.updateAvailableFeedbackFormat,
                                                    res.info.latestVersion
                                                )
                                            }
                                            is UpdateCheckResult.UpToDate -> {
                                                availableUpdateState.value = null
                                                updateFeedbackState.value = String.format(
                                                    currentStrings.upToDateFeedbackFormat,
                                                    BuildConfig.VERSION_NAME
                                                )
                                            }
                                            is UpdateCheckResult.Error -> {
                                                updateFeedbackState.value = res.message
                                            }
                                        }
                                    } finally {
                                        checkingUpdateState.value = false
                                    }
                                }
                            }
                        },
                        onInstallUpdate = { info ->
                            if (!downloadingUpdateState.value && !installingUpdateState.value) {
                                scope.launch {
                                    val currentStrings = AppLocalization.strings(languageState.value)
                                    try {
                                        if (!UpdateChecker.canRequestPackageInstalls(service)) {
                                            UpdateChecker.requestInstallPermission(service)
                                            updateFeedbackState.value = currentStrings.unknownSourcesPermissionRequired
                                            return@launch
                                        }

                                        val cachedApk = UpdateChecker.findCachedValidApk(service, info)
                                        val apkResult = if (cachedApk != null) {
                                            Result.success(cachedApk)
                                        } else {
                                            downloadingUpdateState.value = true
                                            downloadProgressState.intValue = 0
                                            updateFeedbackState.value = String.format(
                                                currentStrings.downloadingFeedbackFormat,
                                                info.latestVersion
                                            )
                                            try {
                                                UpdateChecker.downloadApk(
                                                    context = service,
                                                    info = info,
                                                    onProgress = { pct -> downloadProgressState.intValue = pct }
                                                )
                                            } finally {
                                                downloadingUpdateState.value = false
                                            }
                                        }

                                        apkResult.fold(
                                            onSuccess = { apkFile ->
                                                installingUpdateState.value = true
                                                updateFeedbackState.value = String.format(
                                                    currentStrings.installingUpdateFormat,
                                                    info.latestVersion
                                                )
                                                when (val installRes = UpdateChecker.installApk(service, apkFile, languageState.value)) {
                                                    is ApkInstallResult.Started -> {
                                                        updateFeedbackState.value = String.format(
                                                            currentStrings.installingUpdateFormat,
                                                            info.latestVersion
                                                        )
                                                    }
                                                    is ApkInstallResult.PermissionRequired -> {
                                                        installingUpdateState.value = false
                                                        updateFeedbackState.value = currentStrings.unknownSourcesPermissionRequired
                                                    }
                                                    is ApkInstallResult.Error -> {
                                                        installingUpdateState.value = false
                                                        updateFeedbackState.value = installRes.message
                                                    }
                                                }
                                            },
                                            onFailure = { err ->
                                                installingUpdateState.value = false
                                                updateFeedbackState.value = err.message ?: currentStrings.downloadFailedError
                                            }
                                        )
                                    } finally {
                                        downloadingUpdateState.value = false
                                    }
                                }
                            }
                        },
                        onDismissUpdate = { availableUpdateState.value = null },
                        onOpenGitHub = { openGitHubRepo() },
                        onOpenPrivacyPolicy = { openPrivacyPolicy(languageState.value) },
                        onReportFeedback = { openFeedbackEmail(strings) },
                        onTransparencyChange = ::updateTransparency,
                        onThemeChange = ::updateTheme,
                        onLanguageChange = ::updateLanguage
                    )
                }
            }
        }

        try {
            windowManager.addView(view, windowParams)
        } catch (_: Exception) {
            view.disposeComposition()
            stopSelf()
            return
        }
        overlayView = view
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        setRunning(true)
    }

    private fun onBubbleDragStart() {
        if (!minimizedState.value) return
        showDismissZone()
        isOverDismissZoneState.value = isBubbleOverDismissZone()
    }

    private fun onBubbleDragEnd() {
        val shouldClose = minimizedState.value && isOverDismissZoneState.value
        hideDismissZone()
        if (shouldClose) {
            stopSelf()
        }
    }

    private fun showDismissZone() {
        if (dismissZoneView != null) return
        if (!Settings.canDrawOverlays(this)) return

        val dismissParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(36)
            title = "CalcFloatDismiss"
        }

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@FloatingCalculatorService)
            setViewTreeViewModelStoreOwner(this@FloatingCalculatorService)
            setViewTreeSavedStateRegistryOwner(this@FloatingCalculatorService)
            setContent {
                CalcFloatTheme {
                    val language by languageState
                    val highlighted by isOverDismissZoneState
                    val strings = remember(language) { AppLocalization.strings(language) }
                    BubbleDismissZone(
                        label = strings.close,
                        highlighted = highlighted
                    )
                }
            }
        }

        try {
            windowManager.addView(view, dismissParams)
            dismissZoneView = view
        } catch (_: Exception) {
            view.disposeComposition()
        }
    }

    private fun hideDismissZone() {
        isOverDismissZoneState.value = false
        dismissZoneView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            }
            view.disposeComposition()
        }
        dismissZoneView = null
    }

    private fun isBubbleOverDismissZone(): Boolean {
        if (!::windowParams.isInitialized) return false
        val bubbleCenterX = windowParams.x + windowParams.width / 2f
        val bubbleCenterY = windowParams.y + windowParams.height / 2f
        val targetCenterX = screenWidth() / 2f
        val horizontalHit = abs(bubbleCenterX - targetCenterX) <= dp(96)
        val verticalHit = bubbleCenterY >= screenHeight() - dp(136)
        return horizontalHit && verticalHit
    }

    private fun moveBy(dx: Float, dy: Float) {
        val view = overlayView ?: return
        if (!::windowParams.isInitialized) return
        val newX = (windowParams.x + dx.roundToInt())
            .coerceIn(0, max(0, screenWidth() - windowParams.width))
        val newY = (windowParams.y + dy.roundToInt())
            .coerceIn(0, max(0, screenHeight() - windowParams.height))
        if (newX != windowParams.x || newY != windowParams.y) {
            windowParams.x = newX
            windowParams.y = newY
            safeUpdateViewLayout(view)
        }
        if (minimizedState.value && dismissZoneView != null) {
            isOverDismissZoneState.value = isBubbleOverDismissZone()
        }
    }

    private fun resizeBy(dx: Float, dy: Float) {
        resizeFromEdge(dx = dx, dy = dy, fromLeft = false, fromTop = false)
    }

    private fun resizeFromEdge(
        dx: Float,
        dy: Float,
        fromLeft: Boolean,
        fromTop: Boolean
    ) {
        val view = overlayView ?: return
        if (!::windowParams.isInitialized) return
        val minWidth = dp(165)
        val minHeight = dp(245)
        val oldWidth = windowParams.width
        val oldHeight = windowParams.height

        val deltaW = if (fromLeft) -dx.roundToInt() else dx.roundToInt()
        val deltaH = if (fromTop) -dy.roundToInt() else dy.roundToInt()

        val newWidth = (oldWidth + deltaW).coerceIn(minWidth, max(minWidth, screenWidth()))
        val newHeight = (oldHeight + deltaH).coerceIn(minHeight, max(minHeight, screenHeight()))

        val appliedW = newWidth - oldWidth
        val appliedH = newHeight - oldHeight

        if (appliedW == 0 && appliedH == 0) return

        windowParams.width = newWidth
        windowParams.height = newHeight

        if (isMaximizedState.value && (newWidth < screenWidth() || newHeight < screenHeight())) {
            isMaximizedState.value = false
        }

        if (fromLeft && appliedW != 0) {
            windowParams.x = (windowParams.x - appliedW)
                .coerceIn(0, max(0, screenWidth() - newWidth))
        }
        if (fromTop && appliedH != 0) {
            windowParams.y = (windowParams.y - appliedH)
                .coerceIn(0, max(0, screenHeight() - newHeight))
        }

        clampWindow()
        safeUpdateViewLayout(view)
    }

    private fun toggleMaximize() {
        val view = overlayView ?: return
        if (!::windowParams.isInitialized || minimizedState.value) return

        if (!isMaximizedState.value) {
            preMaximizeX = windowParams.x
            preMaximizeY = windowParams.y
            preMaximizeWidth = windowParams.width
            preMaximizeHeight = windowParams.height

            isMaximizedState.value = true
            windowParams.x = 0
            windowParams.y = 0
            windowParams.width = screenWidth()
            windowParams.height = screenHeight()
            safeUpdateViewLayout(view)
        } else {
            isMaximizedState.value = false
            val minWidth = dp(165)
            val minHeight = dp(245)
            val fallbackW = min(dp(330), max(minWidth, screenWidth() - dp(24)))
            val fallbackH = min(dp(500), max(minHeight, screenHeight() - dp(72)))

            val restoredW = (if (preMaximizeWidth > 0) preMaximizeWidth else fallbackW)
                .coerceIn(minWidth, max(minWidth, screenWidth()))
            val restoredH = (if (preMaximizeHeight > 0) preMaximizeHeight else fallbackH)
                .coerceIn(minHeight, max(minHeight, screenHeight()))

            windowParams.width = restoredW
            windowParams.height = restoredH
            windowParams.x = preMaximizeX
            windowParams.y = preMaximizeY
            clampWindow()
            safeUpdateViewLayout(view)
        }
    }

    private fun minimizeWindow() {
        if (minimizedState.value) return
        val view = overlayView ?: return
        if (!::windowParams.isInitialized) return
        savedWidth = windowParams.width
        savedHeight = windowParams.height
        minimizedState.value = true
        val size = dp(64)
        windowParams.width = size
        windowParams.height = size
        clampWindow()
        safeUpdateViewLayout(view)
    }

    private fun restoreWindow() {
        if (!minimizedState.value) return
        hideDismissZone()
        val view = overlayView ?: return
        if (!::windowParams.isInitialized) return
        minimizedState.value = false
        windowParams.width = max(savedWidth, dp(165))
        windowParams.height = max(savedHeight, dp(245))
        clampWindow()
        safeUpdateViewLayout(view)
    }

    private fun updateTransparency(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        if (clamped == transparencyState.floatValue) return
        if (clamped != 0f && clamped != 1f && abs(clamped - transparencyState.floatValue) < 0.005f) return
        transparencyState.floatValue = clamped
        if (::windowParams.isInitialized && windowParams.alpha != 1f) {
            windowParams.alpha = 1f
            overlayView?.let { safeUpdateViewLayout(it) }
        }
        CalculatorThemeRepository.saveTransparency(this, clamped)
    }

    private fun updateTheme(config: CalculatorThemeConfig) {
        themeState.value = config
        CalculatorThemeRepository.saveTheme(this, config)
    }

    private fun updateLanguage(language: AppLanguage) {
        if (languageState.value == language) return
        languageState.value = language
        updateFeedbackState.value = null
        AppLocalization.saveLanguage(this, language)
    }

    private fun openGitHubRepo() {
        val repoUrl = "https://github.com/amsi72/CalcFloat"
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(repoUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun openMercadoPagoLink() {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(SUPPORT_MERCADO_PAGO_URL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun openPrivacyPolicy(language: AppLanguage) {
        val privacyUrl = AppLocalization.privacyPolicyUrl(language)
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(privacyUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun openFeedbackEmail(strings: AppStrings) {
        val subject = String.format(strings.feedbackEmailSubjectFormat, BuildConfig.VERSION_NAME)
        val mailtoUri = Uri.parse(
            "mailto:calc@111072.xyz?subject=${Uri.encode(subject)}"
        )
        try {
            val sendToIntent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(sendToIntent)
        } catch (_: Exception) {
            try {
                val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "message/rfc822"
                    putExtra(Intent.EXTRA_EMAIL, arrayOf("calc@111072.xyz"))
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(Intent.createChooser(fallbackIntent, strings.feedbackChooserTitle).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            } catch (_: Exception) {
            }
        }
    }

    private fun safeUpdateViewLayout(view: ComposeView) {
        if (!::windowParams.isInitialized || !view.isAttachedToWindow) return
        try {
            windowManager.updateViewLayout(view, windowParams)
        } catch (_: Exception) {
        }
    }

    private fun clampWindow() {
        windowParams.x = windowParams.x
            .coerceIn(0, max(0, screenWidth() - windowParams.width))
        windowParams.y = windowParams.y
            .coerceIn(0, max(0, screenHeight() - windowParams.height))
    }

    private fun screenWidth(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && ::windowManager.isInitialized) {
            windowManager.currentWindowMetrics.bounds.width().coerceAtLeast(1)
        } else {
            resources.displayMetrics.widthPixels.coerceAtLeast(1)
        }
    }

    private fun screenHeight(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && ::windowManager.isInitialized) {
            windowManager.currentWindowMetrics.bounds.height().coerceAtLeast(1)
        } else {
            resources.displayMetrics.heightPixels.coerceAtLeast(1)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_SECRET
        }
        manager.createNotificationChannel(channel)
    }

    private fun startForegroundNotification() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, FloatingCalculatorService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_calculator_tile)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .addAction(
                R.drawable.ic_calculator_tile,
                getString(R.string.notification_action_close),
                stopIntent
            )
            .build()
    }

    companion object {
        const val ACTION_STOP = "com.calcfloat.action.STOP"
        const val SUPPORT_PIX_KEY = "a21d6cf3-78a3-4f8c-9244-1500319cc4fa"
        const val SUPPORT_MERCADO_PAGO_URL = "https://link.mercadopago.com.br/calcfloat"
        private const val CHANNEL_ID = "calcfloat_overlay"
        private const val NOTIFICATION_ID = 4107

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            runCatching {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, FloatingCalculatorService::class.java)
                )
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, FloatingCalculatorService::class.java))
            }
        }

        fun toggle(context: Context) {
            if (_isRunning.value) stop(context) else start(context)
        }
    }

    private fun setRunning(running: Boolean) {
        if (_isRunning.value == running) return
        _isRunning.value = running
        try {
            TileService.requestListeningState(
                this,
                ComponentName(this, CalculatorTileService::class.java)
            )
        } catch (_: Exception) {
        }
    }
}
