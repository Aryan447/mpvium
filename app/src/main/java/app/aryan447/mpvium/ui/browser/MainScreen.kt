package app.aryan447.mpvium.ui.browser

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarArrangement
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.audio.AudioRepository
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.ui.audio.AudioScreen
import app.aryan447.mpvium.ui.browser.folderlist.FolderListScreen
import app.aryan447.mpvium.ui.streaming.home.StreamingHomeScreen
import app.aryan447.mpvium.ui.theme.DarkMode
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassBackdrop
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassHazeStyle
import app.aryan447.mpvium.ui.theme.glassShortNavigationBarItemColors
import app.aryan447.mpvium.ui.theme.glassNavigationRailItemColors
import app.aryan447.mpvium.ui.utils.tvFocusHighlight
import app.aryan447.mpvium.ui.theme.glassRimBrush
import app.aryan447.mpvium.ui.theme.glassRimColor
import app.aryan447.mpvium.ui.theme.rememberGlassHazeState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import app.aryan447.mpvium.ui.browser.playlist.PlaylistScreen
import app.aryan447.mpvium.ui.streaming.more.MoreLibraryScreen
import app.aryan447.mpvium.ui.streaming.movies.MoviesGridScreen
import app.aryan447.mpvium.ui.streaming.series.SeriesGridScreen
import app.aryan447.mpvium.ui.streaming.titles.TitlesScreen
import app.aryan447.mpvium.ui.streaming.titles.TitlesTypeFilter
import app.aryan447.mpvium.ui.utils.LocalBackStack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

@Serializable
object MainScreen : Screen {
  // Use a companion object to store state more persistently
  private var persistentSelectedTab: Int = 0

  // Reactive shared state so observers recompose on change instead of polling.
  // This avoids a wake-every-frame loop that would keep the CPU awake and
  // drain battery while MainScreen is composed.
  private val _hideNavigationBar = MutableStateFlow(false)
  val hideNavigationBarFlow: StateFlow<Boolean> = _hideNavigationBar.asStateFlow()

  private val _isPermissionDenied = MutableStateFlow(false)
  val isPermissionDeniedFlow: StateFlow<Boolean> = _isPermissionDenied.asStateFlow()

  private val _tabRequest = MutableStateFlow<Int?>(null)

  /**
   * Request a tab switch from outside composition (e.g. launcher shortcuts).
   * Persisted so it survives process recreation, and consumed by [Content].
   * Historical index 2 (Movies) maps to canonical index 1 (Titles) with the
   * Movies filter preselected.
   */
  fun requestTab(index: Int) {
    val clamped = index.coerceIn(0, 5)
    persistentSelectedTab = clamped
    _tabRequest.value = clamped
  }

  /**
   * Update selection state and navigation bar visibility
   * This method should be called whenever selection changes
   */
  fun updateSelectionState(
    isInSelectionMode: Boolean,
    isOnlyVideosSelected: Boolean,
    selectionManager: Any?
  ) {
    // Only hide navigation bar when videos are selected AND in selection mode.
    // selectionManager is intentionally untracked: MainScreen never reads it,
    // keeping the parameter only for API compatibility with callers.
    _hideNavigationBar.value = isInSelectionMode && isOnlyVideosSelected
  }

  /**
   * Update permission state to control FAB visibility
   */
  fun updatePermissionState(isDenied: Boolean) {
    _isPermissionDenied.value = isDenied
  }

  /**
   * Get current permission denied state
   */
  fun getPermissionDeniedState(): Boolean = _isPermissionDenied.value

  /**
   * Update bottom navigation bar visibility based on floating bottom bar state
   */
  fun updateBottomBarVisibility(shouldShow: Boolean) {
    _hideNavigationBar.value = !shouldShow
  }

  @Composable
  private fun BottomNavItems(
    navItems: List<MainTab>,
    selectedCanonicalIndex: Int,
    showLabels: Boolean,
    onSelectTab: (Int) -> Unit,
  ) {
    navItems.forEach { tab ->
      ShortNavigationBarItem(
        icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
        label = if (showLabels) ({
          Text(
            text = stringResource(tab.labelRes),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }) else null,
        selected = selectedCanonicalIndex == tab.canonicalIndex,
        onClick = { onSelectTab(tab.canonicalIndex) },
        colors = glassShortNavigationBarItemColors(),
      )
    }
  }

  @OptIn(ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
  override fun Content() {
    // Canonical 0..5 tab id (matches launcher shortcuts). The visible list
    // below may hide tabs, so selection is always stored canonically.
    var selectedTabId by rememberSaveable {
      mutableIntStateOf(persistentSelectedTab)
    }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val backstack = LocalBackStack.current
    val enterEffects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val exitEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val enterSpatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val exitSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    val appearancePreferences = koinInject<AppearancePreferences>()
    val pillNavigationBar by appearancePreferences.pillNavigationBar.collectAsState()
    val showBottomNavLabels by appearancePreferences.showBottomNavLabels.collectAsState()
    val enabledBottomTabs by appearancePreferences.bottomNavTabs.collectAsState()
    val darkMode by appearancePreferences.darkMode.collectAsState()
    val isGlass = LocalGlass.current
    val systemDark = isSystemInDarkTheme()
    val isDark = when (darkMode) {
      DarkMode.Dark -> true
      DarkMode.Light -> false
      DarkMode.System -> systemDark
    }
    val glassHaze = rememberGlassHazeState()
    val glassStyle = glassHazeStyle(isDark = isDark, kind = GlassKind.Bar)
    val audioRepository = koinInject<AudioRepository>()
    val hasAudio by audioRepository.hasAudio.collectAsState()
    LaunchedEffect(Unit) {
      audioRepository.checkHasAudio()
    }
    val navItems = remember(enabledBottomTabs, hasAudio) {
      MainTab.visibleTabs(enabledBottomTabs, hasAudio)
    }

    fun selectTab(index: Int) {
      if (selectedTabId != index) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        selectedTabId = index
      }
    }

    // If the selected tab was hidden in settings, fall back to the first
    // visible tab so content and the indicator never disagree.
    LaunchedEffect(navItems, selectedTabId) {
      if (navItems.none { it.canonicalIndex == selectedTabId }) {
        selectedTabId = navItems.first().canonicalIndex
      }
    }

    // Double-press back to exit at the tab root. Deeper screens handle
    // their own back presses with higher-priority BackHandlers.
    var lastBackPress by remember { mutableLongStateOf(0L) }
    BackHandler(enabled = backstack.size == 1) {
      val now = System.currentTimeMillis()
      if (now - lastBackPress < 2000) {
        (context as? android.app.Activity)?.finish()
      } else {
        lastBackPress = now
        android.widget.Toast.makeText(
          context,
          context.getString(R.string.press_back_again_to_exit),
          android.widget.Toast.LENGTH_SHORT,
        ).show()
      }
    }

    // Reactive navigation-bar visibility shared with browser screens.
    // Previously this was synced via a 16ms polling loop; collecting the
    // flow suspends until a real change, using zero CPU while idle.
    val hideNavigationBar by hideNavigationBarFlow.collectAsState()
    val tabRequest by _tabRequest.collectAsState()

    // Consume any pending external tab request (e.g. launcher shortcut).
    // Historical index 2 opens Titles with Movies filter preselected when
    // unified Titles tab is active, or the separate Movies tab if enabled.
    // A hidden tab falls back to the first visible tab so the bar always
    // shows a selected indicator.
    LaunchedEffect(tabRequest, navItems) {
      tabRequest?.let { requested ->
        _tabRequest.value = null
        val target =
          if (requested == 2 && navItems.none { it == MainTab.MOVIES }) {
            TitlesScreen.preselectFilter(TitlesTypeFilter.MOVIES)
            1
          } else if (navItems.any { it.canonicalIndex == requested }) {
            requested
          } else {
            navItems.first().canonicalIndex
          }
        if (selectedTabId != target) {
          selectedTabId = target
        }
      }
    }

    // Update persistent state whenever tab changes
    LaunchedEffect(selectedTabId) {
      persistentSelectedTab = selectedTabId
    }

    // Adaptive navigation: rail on tablets / wide screens, bar on phones.
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWide = maxWidth >= 600.dp
      val tappableBottomPadding = WindowInsets.tappableElement.asPaddingValues().calculateBottomPadding()

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
          if (!isWide) {
            AnimatedVisibility(
              visible = !hideNavigationBar,
              enter = slideInVertically(
                animationSpec = tween(durationMillis = 300),
                initialOffsetY = { fullHeight -> fullHeight }
              ),
              exit = slideOutVertically(
                animationSpec = tween(durationMillis = 300),
                targetOffsetY = { fullHeight -> fullHeight }
              )
            ) {
              if (pillNavigationBar) {
                // Floating pill bar: detached from screen edges, fully
                // rounded, with a soft shadow. The capsule Surface owns the
                // background + shadow while the inner bar stays transparent
                // with real content padding, so edge items and their
                // indicator pills never collide with the curved corners.
                // Window insets are disabled on the bar itself; the outer
                // padding clears the gesture navigation area, while
                // tappable element insets keep it safely above 3-button navigation.
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.tappableElement.only(WindowInsetsSides.Bottom))
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Surface(
                    modifier = Modifier.glassChrome(
                      state = glassHaze,
                      style = glassStyle,
                      shape = RoundedCornerShape(32.dp),
                      enabled = isGlass,
                    ),
                    shape = CircleShape,
                    color = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    border = if (isGlass) {
                      BorderStroke(1.dp, glassRimBrush(isDark))
                    } else {
                      BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    },
                  ) {
                    ShortNavigationBar(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                      containerColor = Color.Transparent,
                      windowInsets = WindowInsets(0, 0, 0, 0),
                      arrangement = ShortNavigationBarArrangement.EqualWeight,
                    ) {
                      BottomNavItems(
                        navItems = navItems,
                        selectedCanonicalIndex = selectedTabId,
                        showLabels = showBottomNavLabels,
                        onSelectTab = ::selectTab,
                      )
                    }
                  }
                }
              } else {
                ShortNavigationBar(
                  modifier = Modifier
                    .clip(
                      RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = 0.dp,
                        bottomEnd = 0.dp
                      )
                    )
                    .glassChrome(
                      state = glassHaze,
                      style = glassStyle,
                      shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = 0.dp,
                        bottomEnd = 0.dp
                      ),
                      enabled = isGlass,
                    ),
                  containerColor = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
                  windowInsets = WindowInsets.tappableElement.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                  arrangement = ShortNavigationBarArrangement.EqualWeight,
                ) {
                  BottomNavItems(
                    navItems = navItems,
                    selectedCanonicalIndex = selectedTabId,
                    showLabels = showBottomNavLabels,
                    onSelectTab = ::selectTab,
                  )
                }
              }
            }
          }
        }
      ) { _ ->
        // NOTE: Scaffold padding is intentionally ignored here (as before):
        // screens draw edge-to-edge and handle status/navigation insets
        // themselves, including the manual bottom offset via
        // LocalNavigationBarHeight.
        Row(modifier = Modifier.fillMaxSize()) {
          if (isWide) {
            AnimatedVisibility(visible = !hideNavigationBar) {
              NavigationRail(
                modifier = Modifier.glassChrome(
                  state = glassHaze,
                  style = glassHazeStyle(isDark = isDark, kind = GlassKind.Card),
                  shape = RoundedCornerShape(24.dp),
                  enabled = isGlass,
                  rim = true,
                ),
                containerColor = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.surface,
              ) {
                val isTv = app.aryan447.mpvium.ui.utils.LocalIsTv.current
                navItems.forEach { tab ->
                  val navInteraction = remember(tab) { androidx.compose.foundation.interaction.MutableInteractionSource() }
                  NavigationRailItem(
                    icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                    label = if (showBottomNavLabels) ({
                      Text(
                        text = stringResource(tab.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }) else null,
                    alwaysShowLabel = showBottomNavLabels,
                    selected = selectedTabId == tab.canonicalIndex,
                    onClick = { selectTab(tab.canonicalIndex) },
                    interactionSource = navInteraction,
                    modifier = if (isTv) {
                      Modifier.tvFocusHighlight(
                        shape = RoundedCornerShape(16.dp),
                        interactionSource = navInteraction,
                        scale = 1.06f,
                        borderWidth = 2.5.dp,
                      )
                    } else {
                      Modifier
                    },
                    colors = glassNavigationRailItemColors(),
                  )
                }
              }
            }
          }
          Box(modifier = Modifier.fillMaxSize().weight(1f).glassBackdrop(state = glassHaze, enabled = isGlass)) {
            val fabBottomPadding = if (isWide) 24.dp else 80.dp + tappableBottomPadding

        AnimatedContent(
          targetState = selectedTabId,
          transitionSpec = {
            if (targetState > initialState) {
              (
                fadeIn(animationSpec = enterEffects) +
                  scaleIn(initialScale = 0.94f, animationSpec = enterSpatial)
                ).togetherWith(
                  fadeOut(animationSpec = exitEffects) +
                    scaleOut(targetScale = 1.04f, animationSpec = exitSpatial),
                )
            } else {
              (
                fadeIn(animationSpec = enterEffects) +
                  scaleIn(initialScale = 1.04f, animationSpec = enterSpatial)
                ).togetherWith(
                  fadeOut(animationSpec = exitEffects) +
                    scaleOut(targetScale = 0.94f, animationSpec = exitSpatial),
                )
            }
          },
          label = "tab_animation"
        ) { targetTab ->
          CompositionLocalProvider(
            LocalNavigationBarHeight provides fabBottomPadding
          ) {
            when (targetTab) {
              0 -> StreamingHomeScreen.Content()
              1 -> if (navItems.any { it == MainTab.SHOWS }) SeriesGridScreen.Content() else TitlesScreen().Content()
              2 -> if (navItems.any { it == MainTab.MOVIES }) MoviesGridScreen.Content() else TitlesScreen(TitlesTypeFilter.MOVIES).Content()
              3 -> FolderListScreen.Content()
              4 -> MoreLibraryScreen.Content()
              5 -> PlaylistScreen.Content()
              6 -> AudioScreen.Content()
              else -> TitlesScreen().Content()
            }
          }
        }
          }
      }
    }
  }
}
}

// CompositionLocal for navigation bar height
val LocalNavigationBarHeight = compositionLocalOf { 0.dp }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MainBottomBarPreviewLayout(
  navItems: List<MainTab>,
  selectedCanonicalIndex: Int,
  showLabels: Boolean,
  pillNavigationBar: Boolean,
) {
  if (pillNavigationBar) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.tappableElement.only(WindowInsetsSides.Bottom))
        .padding(horizontal = 16.dp)
        .padding(bottom = 16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
      ) {
        ShortNavigationBar(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          containerColor = Color.Transparent,
          windowInsets = WindowInsets(0, 0, 0, 0),
          arrangement = ShortNavigationBarArrangement.EqualWeight,
        ) {
          navItems.forEach { tab ->
            ShortNavigationBarItem(
              icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
              label = if (showLabels) ({
                Text(
                  text = stringResource(tab.labelRes),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }) else null,
              selected = selectedCanonicalIndex == tab.canonicalIndex,
              onClick = {},
            )
          }
        }
      }
    }
  } else {
    ShortNavigationBar(
      modifier = Modifier.clip(
        RoundedCornerShape(
          topStart = 20.dp,
          topEnd = 20.dp,
          bottomStart = 0.dp,
          bottomEnd = 0.dp,
        )
      ),
      containerColor = MaterialTheme.colorScheme.surfaceContainer,
      windowInsets = WindowInsets.tappableElement.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
      arrangement = ShortNavigationBarArrangement.EqualWeight,
    ) {
      navItems.forEach { tab ->
        ShortNavigationBarItem(
          icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
          label = if (showLabels) ({
            Text(
              text = stringResource(tab.labelRes),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }) else null,
          selected = selectedCanonicalIndex == tab.canonicalIndex,
          onClick = {},
        )
      }
    }
  }
}

@Preview(name = "5 Tabs - 360dp Pill with Labels", widthDp = 360)
@Composable
private fun MainBottomBarFiveTabsPillWithLabelsPreview() {
  MaterialTheme {
    MainBottomBarPreviewLayout(
      navItems = MainTab.visibleTabs(MainTab.defaultKeys),
      selectedCanonicalIndex = 5,
      showLabels = true,
      pillNavigationBar = true,
    )
  }
}

@Preview(name = "5 Tabs - 360dp Pill without Labels", widthDp = 360)
@Composable
private fun MainBottomBarFiveTabsPillNoLabelsPreview() {
  MaterialTheme {
    MainBottomBarPreviewLayout(
      navItems = MainTab.visibleTabs(MainTab.defaultKeys),
      selectedCanonicalIndex = 5,
      showLabels = false,
      pillNavigationBar = true,
    )
  }
}

@Preview(name = "4 Tabs - 360dp Pill with Labels", widthDp = 360)
@Composable
private fun MainBottomBarFourTabsPillWithLabelsPreview() {
  MaterialTheme {
    MainBottomBarPreviewLayout(
      navItems = MainTab.visibleTabs(setOf("HOME", "TITLES", "FOLDERS", "LIBRARY")),
      selectedCanonicalIndex = 0,
      showLabels = true,
      pillNavigationBar = true,
    )
  }
}

@Preview(name = "5 Tabs - 360dp Standard with Labels", widthDp = 360)
@Composable
private fun MainBottomBarFiveTabsStandardWithLabelsPreview() {
  MaterialTheme {
    MainBottomBarPreviewLayout(
      navItems = MainTab.visibleTabs(MainTab.defaultKeys),
      selectedCanonicalIndex = 5,
      showLabels = true,
      pillNavigationBar = false,
    )
  }
}
