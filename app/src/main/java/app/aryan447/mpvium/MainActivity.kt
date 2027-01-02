package app.aryan447.mpvium

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.splashscreen.SplashScreenViewProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import app.aryan447.mpvium.domain.streaming.LibraryIndexRepository
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.repository.NetworkRepository
import app.aryan447.mpvium.utils.announcement.Announcement
import app.aryan447.mpvium.utils.announcement.AnnouncementDialog
import app.aryan447.mpvium.utils.announcement.AnnouncementNotificationHelper
import app.aryan447.mpvium.utils.announcement.AnnouncementRepository
import app.aryan447.mpvium.utils.announcement.EpisodeReleaseChecker
import app.aryan447.mpvium.utils.announcement.NotificationCheckInterval
import app.aryan447.mpvium.utils.announcement.NotificationItem
import app.aryan447.mpvium.utils.update.UpdateDialog
import app.aryan447.mpvium.utils.update.UpdateViewModel
import androidx.core.net.toUri
import app.aryan447.mpvium.ui.browser.MainScreen
import app.aryan447.mpvium.ui.onboarding.OnboardingScreen
import app.aryan447.mpvium.ui.splash.MpviumSplashGate
import app.aryan447.mpvium.ui.splash.drawnSplashIconSize
import app.aryan447.mpvium.ui.theme.DarkMode
import app.aryan447.mpvium.ui.theme.MpviumTheme
import app.aryan447.mpvium.ui.theme.themeGlow
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.LocalGlassBackdrop
import app.aryan447.mpvium.ui.theme.glassBackdropSource
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import app.aryan447.mpvium.ui.utils.LocalAnimatedVisibilityScope
import app.aryan447.mpvium.ui.utils.LocalBackStack
import app.aryan447.mpvium.ui.utils.LocalSharedTransitionScope
import app.aryan447.mpvium.utils.permission.PermissionUtils
import com.google.accompanist.permissions.PermissionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

/**
 * Main entry point for the application
 */
class MainActivity : AppCompatActivity() {
  private val appearancePreferences by inject<AppearancePreferences>()
  private val networkRepository by inject<NetworkRepository>()
  private val libraryIndexRepository by inject<LibraryIndexRepository>()
  private val announcementRepository by inject<AnnouncementRepository>()
  private val episodeReleaseChecker by inject<EpisodeReleaseChecker>()

  private var pendingSplashScreenView by mutableStateOf<SplashScreenViewProvider?>(null)
  private var isEnterAnimationComplete by mutableStateOf(false)
  private var systemSplashIconSizePx by mutableStateOf<Int?>(null)

  // Create a coroutine scope tied to the activity lifecycle
  private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

  // Register the ActivityResultLauncher at class level
  private val mediaAccessLauncher = registerForActivityResult(
    ActivityResultContracts.StartIntentSenderForResult()
  ) { result ->
    PermissionUtils.handleMediaAccessResult(result.resultCode)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    // Capture the exact rendered iconView dimensions from SplashScreen and hold
    // removal until the Compose splash canvas draws its first matched frame.
    val splashScreen = installSplashScreen()
    splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
      val iconView = splashScreenViewProvider.iconView
      val measuredSize = minOf(iconView.width, iconView.height).takeIf { it > 0 }
        ?: maxOf(iconView.measuredWidth, iconView.measuredHeight).takeIf { it > 0 }
      if (measuredSize != null) {
        systemSplashIconSizePx = drawnSplashIconSize(measuredSize, android.os.Build.VERSION.SDK_INT)
      }
      pendingSplashScreenView = splashScreenViewProvider
    }

    enableEdgeToEdge()
    super.onCreate(savedInstanceState)

    handleShortcutIntent(intent)

    PermissionUtils.setMediaAccessLauncher(mediaAccessLauncher)

    // Register proxy lifecycle observer for network streaming
    lifecycle.addObserver(app.aryan447.mpvium.ui.browser.networkstreaming.proxy.ProxyLifecycleObserver())

    setContent {
      // Set up theme and edge-to-edge display
      val dark by appearancePreferences.darkMode.collectAsState()
      val appTheme by appearancePreferences.appTheme.collectAsState()
      val appIcon by appearancePreferences.appIcon.collectAsState()
      val isSystemInDarkTheme = isSystemInDarkTheme()
      val isDarkMode = dark == DarkMode.Dark || (dark == DarkMode.System && isSystemInDarkTheme)
      val isGlass = appTheme == app.aryan447.mpvium.ui.theme.AppTheme.Glass
      androidx.compose.runtime.DisposableEffect(isDarkMode, isGlass) {
        val systemBarStyle = SystemBarStyle.auto(
          lightScrim = if (isGlass) Color.Transparent.toArgb() else Color.White.toArgb(),
          darkScrim = Color.Transparent.toArgb(),
        ) { isDarkMode }
        enableEdgeToEdge(
          statusBarStyle = systemBarStyle,
          navigationBarStyle = systemBarStyle,
        )
        onDispose {}
      }

      // Auto-connect to saved network connections
      LaunchedEffect(Unit) {
        autoConnectToNetworks()
      }

      val storagePermissionState = PermissionUtils.handleStoragePermission(onPermissionGranted = {})
      LaunchedEffect(storagePermissionState.status) {
        if (storagePermissionState.status is PermissionStatus.Denied) {
          requestStoragePermission(storagePermissionState::launchPermissionRequest)
        }
      }

      MpviumTheme {
        // Flat background is replaced by the theme-reactive bottom glow so every
        // tab inherits it from one layer instead of each screen painting its own.
        // The glow paints on its own layer beneath the content so Glass
        // surfaces anywhere in the app can sample it as their backdrop.
        val backgroundBackdrop = rememberGlassBackdrop()
        // Transparent has no paired content color, so name one: otherwise every
        // transparent container below (glass buttons, scaffolds) inherits black.
        Surface(
          color = Color.Transparent,
          contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            Box(
              modifier = Modifier
                .matchParentSize()
                .themeGlow()
                .glassBackdropSource(state = backgroundBackdrop, enabled = LocalGlass.current),
            )
            CompositionLocalProvider(LocalGlassBackdrop provides backgroundBackdrop) {
              val detectedLibrary by libraryIndexRepository.library.collectAsState()
              MpviumSplashGate(
                appIcon = appIcon,
                backgroundColor = colorResource(R.color.splash_background),
                systemIconSizePx = systemSplashIconSizePx,
                hasPendingSystemSplash = pendingSplashScreenView != null,
                onSystemSplashFirstFrame = {
                  pendingSplashScreenView?.remove()
                  pendingSplashScreenView = null
                },
                isContentReady = detectedLibrary != null,
                isEnterAnimationComplete = isEnterAnimationComplete,
              ) {
                Navigator()
              }
            }
          }
        }
      }
    }
  }

  override fun onEnterAnimationComplete() {
    super.onEnterAnimationComplete()
    isEnterAnimationComplete = true
  }

  override fun onDestroy() {
    pendingSplashScreenView?.remove()
    pendingSplashScreenView = null
    try {
      super.onDestroy()
    } catch (e: Exception) {
      Log.e("MainActivity", "Error during onDestroy", e)
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleShortcutIntent(intent)
  }

  private fun handleShortcutIntent(intent: Intent?) {
    if (intent?.hasExtra(EXTRA_TAB) == true) {
      val tab = intent.getStringExtra(EXTRA_TAB)?.toIntOrNull()
        ?: intent.getIntExtra(EXTRA_TAB, -1).takeIf { it >= 0 }
      if (tab != null) {
        app.aryan447.mpvium.ui.browser.MainScreen.requestTab(tab)
      }
    }
  }

  companion object {
    const val EXTRA_TAB = "extra_tab"
  }

  private fun requestStoragePermission(requestRuntimePermission: () -> Unit) {
    // Android TV ROMs often lack or display a black screen for All Files Access settings;
    // use standard runtime storage permission on TV.
    if (app.aryan447.mpvium.utils.DeviceUtils.isTv(this)) {
      requestRuntimePermission()
      return
    }
    if (!BuildConfig.SCOPED_STORAGE_ONLY && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      try {
        startActivity(
          Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
            .setData(Uri.parse("package:$packageName")),
        )
      } catch (_: Exception) {
        try {
          startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        } catch (_: Exception) {
          requestRuntimePermission()
        }
      }
    } else {
      requestRuntimePermission()
    }
  }

  /**
   * Auto-connect to network connections that are marked for auto-connection
   */
  private suspend fun autoConnectToNetworks() {
    // Delay auto-connect to let UI settle first
    kotlinx.coroutines.delay(500)

    // Use coroutineScope for properly structured concurrency
    withContext(Dispatchers.IO) {
      try {
        val autoConnectConnections = networkRepository.getAutoConnectConnections()
        autoConnectConnections.forEach { connection ->
          withContext(Dispatchers.Main) {
            Log.d("MainActivity", "Auto-connecting to: ${connection.name}")
          }
          networkRepository.connect(connection)
            .onSuccess {
              withContext(Dispatchers.Main) {
                Log.d("MainActivity", "Auto-connected successfully: ${connection.name}")
              }
            }
            .onFailure { e ->
              withContext(Dispatchers.Main) {
                Log.e("MainActivity", "Auto-connect failed for ${connection.name}: ${e.message}")
              }
            }
        }
      } catch (e: Exception) {
        withContext(Dispatchers.Main) {
          Log.e("MainActivity", "Error during auto-connect", e)
        }
      }
    }
  }

  /**
   * Navigator that handles screen transitions and provides shared states
   */
  @OptIn(ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  fun Navigator() {
    val onboardingCompleted by appearancePreferences.onboardingCompleted.collectAsState()
    val backstack = rememberNavBackStack(if (onboardingCompleted) MainScreen else OnboardingScreen)

    @Suppress("UNCHECKED_CAST")
    val typedBackstack = backstack as NavBackStack<Screen>

    val enterEffects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val exitEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val enterSpatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val exitSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    val context = LocalContext.current
    val currentVersion = BuildConfig.VERSION_NAME.replace("-dev", "")

    // Conditionally initialize update feature based on build config
    val updateViewModel: UpdateViewModel? = if (BuildConfig.ENABLE_UPDATE_FEATURE) {
      viewModel(context as ComponentActivity)
    } else {
      null
    }
    val updateState by (updateViewModel?.updateState ?: MutableStateFlow(UpdateViewModel.UpdateState.Idle)).collectAsState()
    val isDownloading by (updateViewModel?.isDownloading ?: MutableStateFlow(false)).collectAsState()
    val downloadProgress by (updateViewModel?.downloadProgress ?: MutableStateFlow(0f)).collectAsState()
    val isTv = remember { app.aryan447.mpvium.utils.DeviceUtils.isTv(context) }
    val announcementsEnabled by appearancePreferences.announcementsEnabled.collectAsState()
    val notificationInterval by appearancePreferences.notificationCheckInterval.collectAsState()
    val notificationPermissionPrompted by appearancePreferences.notificationPermissionPrompted.collectAsState()
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
      ActivityResultContracts.RequestPermission(),
    ) { _ -> }
    var pendingAnnouncements by remember { mutableStateOf<List<Announcement>>(emptyList()) }

    LaunchedEffect(onboardingCompleted, announcementsEnabled, notificationInterval, notificationPermissionPrompted) {
      if (
        onboardingCompleted &&
        !isTv &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        announcementsEnabled &&
        notificationInterval != NotificationCheckInterval.Never &&
        !notificationPermissionPrompted
      ) {
        appearancePreferences.notificationPermissionPrompted.set(true)
        if (!AnnouncementNotificationHelper.hasNotificationPermission(context)) {
          notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
      }
    }

    LaunchedEffect(onboardingCompleted, announcementsEnabled, notificationInterval) {
      if (!onboardingCompleted || !announcementsEnabled || notificationInterval == NotificationCheckInterval.Never) {
        return@LaunchedEffect
      }
      val seenIds = appearancePreferences.seenAnnouncementIds.get()
      val eligible = announcementRepository.filterEligible(
        announcements = announcementRepository.fetchAnnouncements(),
        seenIds = seenIds,
      )
      val episodeAlerts = runCatching { episodeReleaseChecker.checkForNewEpisodes() }.getOrDefault(emptyList())

      val inboxItems = eligible.map {
        NotificationItem(
          id = it.id,
          title = it.title,
          body = it.body,
          type = it.type,
          url = it.url,
        )
      } + episodeAlerts.map { it.notificationItem }

      if (inboxItems.isNotEmpty()) {
        appearancePreferences.addNotificationsToInbox(inboxItems)
      }

      val allAlerts = eligible + episodeAlerts.map { it.announcement }
      if (allAlerts.isEmpty()) return@LaunchedEffect

      if (!isTv && AnnouncementNotificationHelper.hasNotificationPermission(context)) {
        val postedAnnouncementIds = allAlerts
          .filter { AnnouncementNotificationHelper.postNotification(context, it) && it.type != NotificationItem.TYPE_EPISODE }
          .map { it.id }
          .toSet()
        if (postedAnnouncementIds.isNotEmpty()) {
          appearancePreferences.seenAnnouncementIds.set(seenIds + postedAnnouncementIds)
        }
      } else {
        pendingAnnouncements = allAlerts
      }
    }

    // Provide both LocalBackStack and the LazyList/Grid states to all screens
    @OptIn(ExperimentalSharedTransitionApi::class)
    SharedTransitionLayout {
      CompositionLocalProvider(
        app.aryan447.mpvium.ui.utils.LocalIsTv provides isTv,
        LocalBackStack provides typedBackstack,
        LocalSharedTransitionScope provides this,
      ) {
        NavDisplay(
          backStack = typedBackstack,
          onBack = {
            if (typedBackstack.size > 1) {
              typedBackstack.removeLastOrNull()
            } else {
              finish()
            }
          },
          entryProvider = { route ->
            NavEntry(route) {
              CompositionLocalProvider(LocalAnimatedVisibilityScope provides LocalNavAnimatedContentScope.current) {
                route.Content()
              }
            }
          },
        popTransitionSpec = {
          (
            fadeIn(animationSpec = enterEffects) +
              scaleIn(initialScale = 1.04f, animationSpec = enterSpatial)
            ).togetherWith(
              fadeOut(animationSpec = exitEffects) +
                scaleOut(targetScale = 0.94f, animationSpec = exitSpatial),
            )
        },
        predictivePopTransitionSpec = {
          (
            fadeIn(animationSpec = enterEffects) +
              scaleIn(initialScale = 1.04f, animationSpec = enterSpatial)
            ).togetherWith(
              fadeOut(animationSpec = exitEffects) +
                scaleOut(targetScale = 0.94f, animationSpec = exitSpatial),
            )
        },
        transitionSpec = {
          (
            fadeIn(animationSpec = enterEffects) +
              scaleIn(initialScale = 0.94f, animationSpec = enterSpatial)
            ).togetherWith(
              fadeOut(animationSpec = exitEffects) +
                scaleOut(targetScale = 1.04f, animationSpec = exitSpatial),
            )
        },
      )
      }
    }

      // Display Update Dialog when appropriate (only if update feature is enabled)
      if (BuildConfig.ENABLE_UPDATE_FEATURE && updateViewModel != null) {
        when (updateState) {
          is UpdateViewModel.UpdateState.Available -> {
            val release = (updateState as UpdateViewModel.UpdateState.Available).release
            UpdateDialog(
              release = release,
              isDownloading = isDownloading,
              progress = downloadProgress,
              actionLabel = if (isDownloading) "Downloading..." else "Download",
              currentVersion = currentVersion,
              onDismiss = { updateViewModel.dismiss() },
              onAction = { updateViewModel.downloadUpdate(release) },
              onIgnore = { updateViewModel.ignoreVersion(release.tagName.removePrefix("v")) }
            )
          }
          is UpdateViewModel.UpdateState.ReadyToInstall -> {
            val release = (updateState as UpdateViewModel.UpdateState.ReadyToInstall).release
            UpdateDialog(
              release = release,
              isDownloading = isDownloading,
              progress = downloadProgress,
              actionLabel = "Install",
              currentVersion = currentVersion,
              onDismiss = { updateViewModel.dismiss() },
              onAction = { updateViewModel.installUpdate(release) },
              onIgnore = { updateViewModel.ignoreVersion(release.tagName.removePrefix("v")) }
            )
          }
          else -> {}
        }
      }

      val activeAnnouncement = pendingAnnouncements.firstOrNull()
      val updateDialogVisible = BuildConfig.ENABLE_UPDATE_FEATURE &&
        (updateState is UpdateViewModel.UpdateState.Available ||
          updateState is UpdateViewModel.UpdateState.ReadyToInstall)
      if (activeAnnouncement != null && !updateDialogVisible) {
        val markSeenAndAdvance = {
          val seen = appearancePreferences.seenAnnouncementIds.get()
          appearancePreferences.seenAnnouncementIds.set(seen + activeAnnouncement.id)
          pendingAnnouncements = pendingAnnouncements.drop(1)
        }
        AnnouncementDialog(
          announcement = activeAnnouncement,
          onDismiss = markSeenAndAdvance,
          onOpenUrl = { url ->
            markSeenAndAdvance()
            runCatching {
              context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
            }
          },
        )
      }
  }
}
