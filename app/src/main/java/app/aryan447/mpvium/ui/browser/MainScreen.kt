package app.aryan447.mpvium.ui.browser

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationItemColors
import androidx.compose.material3.NavigationItemIconPosition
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
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.audio.AudioRepository
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.BottomNavLabels
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.ui.audio.AudioScreen
import app.aryan447.mpvium.ui.browser.folderlist.FolderListScreen
import app.aryan447.mpvium.ui.streaming.home.StreamingHomeScreen
import app.aryan447.mpvium.ui.theme.DarkMode
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassBackdropSource
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.glassShortNavigationBarItemColors
import app.aryan447.mpvium.ui.theme.glassNavigationRailItemColors
import app.aryan447.mpvium.ui.utils.tvFocusHighlight
import app.aryan447.mpvium.ui.theme.glassRimColor
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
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
    val compactNavigationBar by appearancePreferences.compactNavigationBar.collectAsState()
    val bottomNavLabels by appearancePreferences.bottomNavLabels.collectAsState()
    val enabledBottomTabs by appearancePreferences.bottomNavTabs.collectAsState()
    val darkMode by appearancePreferences.darkMode.collectAsState()
    val isGlass = LocalGlass.current
    val systemDark = isSystemInDarkTheme()
    val isDark = when (darkMode) {
      DarkMode.Dark -> true
      DarkMode.Light -> false
      DarkMode.System -> systemDark
    }
    val glassBackdrop = rememberGlassBackdrop()
    val glassStyle = glassSurfaceStyle(isDark = isDark, kind = GlassKind.Bar)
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
    val shouldHideBottomBar = hideNavigationBar || navItems.size <= 1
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
      val maxPillWidth = (maxWidth - 32.dp).coerceAtLeast(0.dp)
      val tappableBottomPadding = WindowInsets.tappableElement.asPaddingValues().calculateBottomPadding()
      var bottomBarHeightPx by remember { mutableIntStateOf(0) }
      val density = LocalDensity.current

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
          if (!isWide) {
            AnimatedVisibility(
              visible = !shouldHideBottomBar,
              enter = slideInVertically(
                animationSpec = tween(durationMillis = 300),
                initialOffsetY = { fullHeight -> fullHeight }
              ),
              exit = slideOutVertically(
                animationSpec = tween(durationMillis = 300),
                targetOffsetY = { fullHeight -> fullHeight }
              )
            ) {
              MainBottomBar(
                navItems = navItems,
                selectedCanonicalIndex = selectedTabId,
                labelMode = bottomNavLabels,
                pillNavigationBar = pillNavigationBar,
                compactNavigationBar = compactNavigationBar,
                maxPillWidth = maxPillWidth,
                isGlass = isGlass,
                glassBackdrop = glassBackdrop,
                glassStyle = glassStyle,
                onBarHeightChanged = { bottomBarHeightPx = it },
                onSelectTab = ::selectTab,
              )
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
            AnimatedVisibility(visible = !shouldHideBottomBar) {
              NavigationRail(
                modifier = Modifier.glassChrome(
                  state = glassBackdrop,
                  style = glassSurfaceStyle(isDark = isDark, kind = GlassKind.Card),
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
                    label = if (bottomNavLabels != BottomNavLabels.Never) ({
                      Text(
                        text = stringResource(tab.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }) else null,
                    alwaysShowLabel = bottomNavLabels == BottomNavLabels.Always,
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
          Box(modifier = Modifier.fillMaxSize().weight(1f).glassBackdropSource(state = glassBackdrop, enabled = isGlass)) {
            val fallbackBottomHeight = if (
              pillNavigationBar &&
              compactNavigationBar &&
              bottomNavLabels != BottomNavLabels.Always
            ) {
              68.dp + tappableBottomPadding
            } else {
              80.dp + tappableBottomPadding
            }
            val measuredBottomHeight = if (bottomBarHeightPx > 0) {
              with(density) { bottomBarHeightPx.toDp() }
            } else {
              fallbackBottomHeight
            }
            val targetFabBottomPadding = when {
              isWide -> 24.dp
              shouldHideBottomBar -> tappableBottomPadding
              else -> measuredBottomHeight
            }
            val fabBottomPadding by animateDpAsState(
              targetValue = targetFabBottomPadding,
              animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
              label = "nav_bar_height",
            )

        val tabSaveableStateHolder = rememberSaveableStateHolder()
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
          tabSaveableStateHolder.SaveableStateProvider(targetTab) {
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
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BottomNavItems(
  navItems: List<MainTab>,
  selectedCanonicalIndex: Int,
  labelMode: BottomNavLabels,
  iconPositionForSelected: NavigationItemIconPosition = NavigationItemIconPosition.Top,
  selectedItemMaxWidth: Dp = Dp.Unspecified,
  onSelectTab: (Int) -> Unit,
) {
  navItems.forEach { tab ->
    val isSelected = selectedCanonicalIndex == tab.canonicalIndex
    val showLabel = when (labelMode) {
      BottomNavLabels.Always -> true
      BottomNavLabels.Selected -> isSelected
      BottomNavLabels.Never -> false
    }
    val itemModifier = if (isSelected && selectedItemMaxWidth != Dp.Unspecified) {
      Modifier.widthIn(max = selectedItemMaxWidth)
    } else {
      Modifier
    }
    ShortNavigationBarItem(
      icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
      label = if (showLabel) ({
        Text(
          text = stringResource(tab.labelRes),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }) else null,
      selected = isSelected,
      onClick = { onSelectTab(tab.canonicalIndex) },
      modifier = itemModifier,
      iconPosition = if (isSelected) iconPositionForSelected else NavigationItemIconPosition.Top,
      colors = glassShortNavigationBarItemColors(),
    )
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MainBottomBar(
  navItems: List<MainTab>,
  selectedCanonicalIndex: Int,
  labelMode: BottomNavLabels,
  pillNavigationBar: Boolean,
  compactNavigationBar: Boolean,
  maxPillWidth: Dp,
  isGlass: Boolean,
  glassBackdrop: app.aryan447.mpvium.ui.theme.GlassBackdrop?,
  glassStyle: app.aryan447.mpvium.ui.theme.GlassStyle?,
  onBarHeightChanged: (Int) -> Unit,
  onSelectTab: (Int) -> Unit,
) {
  if (pillNavigationBar) {
    val useCompactPill = compactNavigationBar && labelMode != BottomNavLabels.Always
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .onSizeChanged { onBarHeightChanged(it.height) }
        .windowInsetsPadding(WindowInsets.tappableElement.only(WindowInsetsSides.Bottom))
        .padding(horizontal = 16.dp)
        .padding(bottom = 16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier
          .then(
            if (maxPillWidth != Dp.Unspecified) {
              Modifier.widthIn(max = maxPillWidth)
            } else {
              Modifier
            },
          )
          .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec())
          .then(
            if (glassBackdrop != null && glassStyle != null) {
              Modifier.glassChrome(
                state = glassBackdrop,
                style = glassStyle,
                shape = CircleShape,
                enabled = isGlass,
                rim = true,
              )
            } else {
              Modifier
            },
          ),
        shape = CircleShape,
        color = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
        // Glass draws its own rim and soft shadow; an elevation shadow would
        // show through the translucent pane as a dark smudge.
        tonalElevation = if (isGlass) 0.dp else 6.dp,
        shadowElevation = if (isGlass) 0.dp else 8.dp,
        border = if (isGlass) {
          null
        } else {
          BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        },
      ) {
        if (useCompactPill) {
          val estimatedUnselectedWidth = 44.dp
          val pillHorizontalPadding = 16.dp
          val selectedMaxWidth = if (maxPillWidth != Dp.Unspecified) {
            (maxPillWidth - pillHorizontalPadding - estimatedUnselectedWidth * (navItems.size - 1).coerceAtLeast(0))
              .coerceAtLeast(88.dp)
          } else {
            Dp.Unspecified
          }
          val itemColors = glassShortNavigationBarItemColors()
          Row(
            modifier = Modifier
              .selectableGroup()
              .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            navItems.forEach { tab ->
              val isSelected = selectedCanonicalIndex == tab.canonicalIndex
              val showLabel = labelMode == BottomNavLabels.Selected && isSelected
              CompactPillNavItem(
                icon = {
                  Icon(
                    tab.icon,
                    contentDescription = stringResource(tab.labelRes),
                    modifier = Modifier.size(24.dp),
                  )
                },
                label = if (showLabel) ({
                  Text(
                    text = stringResource(tab.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }) else null,
                selected = isSelected,
                colors = itemColors,
                modifier = if (isSelected && selectedMaxWidth != Dp.Unspecified) {
                  Modifier.widthIn(max = selectedMaxWidth)
                } else {
                  Modifier
                },
                onClick = { onSelectTab(tab.canonicalIndex) },
              )
            }
          }
        } else {
          val verticalPad = if (compactNavigationBar) 4.dp else 6.dp
          ShortNavigationBar(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = verticalPad),
            containerColor = Color.Transparent,
            windowInsets = WindowInsets(0, 0, 0, 0),
            arrangement = ShortNavigationBarArrangement.EqualWeight,
          ) {
            BottomNavItems(
              navItems = navItems,
              selectedCanonicalIndex = selectedCanonicalIndex,
              labelMode = labelMode,
              iconPositionForSelected = NavigationItemIconPosition.Top,
              onSelectTab = onSelectTab,
            )
          }
        }
      }
    }
  } else {
    val classicShape = RoundedCornerShape(
      topStart = 20.dp,
      topEnd = 20.dp,
      bottomStart = 0.dp,
      bottomEnd = 0.dp,
    )
    ShortNavigationBar(
      modifier = Modifier
        .onSizeChanged { onBarHeightChanged(it.height) }
        .clip(classicShape)
        .then(
          if (glassBackdrop != null && glassStyle != null) {
            Modifier.glassChrome(
              state = glassBackdrop,
              style = glassStyle,
              shape = classicShape,
              enabled = isGlass,
            )
          } else {
            Modifier
          },
        ),
      containerColor = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
      windowInsets = WindowInsets.tappableElement.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
      arrangement = ShortNavigationBarArrangement.EqualWeight,
    ) {
      BottomNavItems(
        navItems = navItems,
        selectedCanonicalIndex = selectedCanonicalIndex,
        labelMode = labelMode,
        iconPositionForSelected = if (compactNavigationBar && labelMode == BottomNavLabels.Selected) {
          NavigationItemIconPosition.Start
        } else {
          NavigationItemIconPosition.Top
        },
        onSelectTab = onSelectTab,
      )
    }
  }
}

@Composable
private fun CompactPillNavItem(
  icon: @Composable () -> Unit,
  label: @Composable (() -> Unit)?,
  selected: Boolean,
  colors: NavigationItemColors,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val containerColor = if (selected) colors.selectedIndicatorColor else Color.Transparent
  val contentColor = if (selected) colors.selectedIconColor else colors.unselectedIconColor
  val textColor = if (selected) colors.selectedTextColorStartIconPosition else colors.unselectedTextColor
  Surface(
    modifier = modifier
      .clip(CircleShape)
      .selectable(
        selected = selected,
        onClick = onClick,
        role = Role.Tab,
        interactionSource = interactionSource,
        indication = null,
      ),
    shape = CircleShape,
    color = containerColor,
  ) {
    Row(
      modifier = Modifier.padding(
        horizontal = if (label != null) 14.dp else 10.dp,
        vertical = 8.dp,
      ),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      CompositionLocalProvider(LocalContentColor provides contentColor) {
        icon()
      }
      if (label != null) {
        Spacer(modifier = Modifier.width(6.dp))
        CompositionLocalProvider(LocalContentColor provides textColor) {
          label()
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
  labelMode: BottomNavLabels,
  pillNavigationBar: Boolean,
  compactNavigationBar: Boolean = true,
) {
  BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
    val maxPillWidth = (maxWidth - 32.dp).coerceAtLeast(0.dp)
    MainBottomBar(
      navItems = navItems,
      selectedCanonicalIndex = selectedCanonicalIndex,
      labelMode = labelMode,
      pillNavigationBar = pillNavigationBar,
      compactNavigationBar = compactNavigationBar,
      maxPillWidth = maxPillWidth,
      isGlass = false,
      glassBackdrop = null,
      glassStyle = null,
      onBarHeightChanged = {},
      onSelectTab = {},
    )
  }
}

@Preview(name = "5 Tabs - 360dp Pill Always", widthDp = 360)
@Composable
private fun MainBottomBarFiveTabsPillAlwaysPreview() {
  MaterialTheme {
    MainBottomBarPreviewLayout(
      navItems = MainTab.visibleTabs(MainTab.defaultKeys),
      selectedCanonicalIndex = 5,
      labelMode = BottomNavLabels.Always,
      pillNavigationBar = true,
    )
  }
}

@Preview(name = "5 Tabs - 360dp Pill Selected", widthDp = 360)
@Composable
private fun MainBottomBarFiveTabsPillSelectedPreview() {
  MaterialTheme {
    MainBottomBarPreviewLayout(
      navItems = MainTab.visibleTabs(MainTab.defaultKeys),
      selectedCanonicalIndex = 5,
      labelMode = BottomNavLabels.Selected,
      pillNavigationBar = true,
    )
  }
}

@Preview(name = "5 Tabs - 360dp Pill Never", widthDp = 360)
@Composable
private fun MainBottomBarFiveTabsPillNeverPreview() {
  MaterialTheme {
    MainBottomBarPreviewLayout(
      navItems = MainTab.visibleTabs(MainTab.defaultKeys),
      selectedCanonicalIndex = 5,
      labelMode = BottomNavLabels.Never,
      pillNavigationBar = true,
    )
  }
}

@Preview(name = "5 Tabs - Wide Pill Selected", widthDp = 520)
@Composable
private fun MainBottomBarFiveTabsWidePillSelectedPreview() {
  MaterialTheme {
    MainBottomBarPreviewLayout(
      navItems = MainTab.visibleTabs(MainTab.defaultKeys),
      selectedCanonicalIndex = 1,
      labelMode = BottomNavLabels.Selected,
      pillNavigationBar = true,
    )
  }
}

@Preview(name = "5 Tabs - 360dp Standard Always", widthDp = 360)
@Composable
private fun MainBottomBarFiveTabsStandardAlwaysPreview() {
  MaterialTheme {
    MainBottomBarPreviewLayout(
      navItems = MainTab.visibleTabs(MainTab.defaultKeys),
      selectedCanonicalIndex = 5,
      labelMode = BottomNavLabels.Always,
      pillNavigationBar = false,
    )
  }
}
