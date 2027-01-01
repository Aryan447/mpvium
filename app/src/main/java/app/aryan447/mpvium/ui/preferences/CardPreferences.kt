package app.aryan447.mpvium.ui.preferences

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import app.aryan447.mpvium.ui.utils.LocalBackStack
import app.aryan447.mpvium.ui.utils.tvFocusHighlight

val SettingsCardShape = RoundedCornerShape(28.dp)
val SettingsTileCorner = 24.dp
val SettingsTilePressedCorner = 32.dp
val SettingsTileShape = RoundedCornerShape(SettingsTileCorner)
val SettingsIconBoxCorner = 18.dp
private val IconBoxShape = RoundedCornerShape(SettingsIconBoxCorner)

/**
 * Premium card container for grouped preferences.
 * Constrained on wide screens and TV displays so controls remain easy
 * to navigate and comfortable to read.
 * Non-glass theme gets a hairline outline + soft tonal fill so groups
 * read as layered surfaces; glass theme keeps its specular treatment.
 */
@Composable
fun PreferenceCard(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  val isGlass = LocalGlass.current
  val glassBackdrop = rememberGlassBackdrop()
  val glassStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Card)
  Box(
    modifier = Modifier.fillMaxWidth(),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier = modifier
        .fillMaxWidth()
        .widthIn(max = 880.dp)
        .padding(horizontal = 16.dp, vertical = 8.dp)
        .glassChrome(
          state = glassBackdrop,
          style = glassStyle,
          shape = SettingsCardShape,
          enabled = isGlass,
          rim = true,
        ),
      shape = SettingsCardShape,
      colors = CardDefaults.cardColors(
        containerColor = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
      ),
      border = if (isGlass) null else BorderStroke(
        1.dp,
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
      ),
      elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
      Column(
        modifier = Modifier.padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
      ) {
        content()
      }
    }
  }
}

/**
 * A divider to separate preferences within a card.
 */
@Composable
fun PreferenceDivider(
  modifier: Modifier = Modifier,
) {
  HorizontalDivider(
    modifier = modifier.padding(horizontal = 20.dp),
    thickness = 0.75.dp,
    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
  )
}

/**
 * Premium eyebrow section header: uppercase kickers with letterspacing
 * plus an optional count pill, used by the dashboard and sub-screens.
 */
@Composable
fun PreferenceSectionHeader(
  title: String,
  modifier: Modifier = Modifier,
  count: Int? = null,
) {
  Box(
    modifier = Modifier.fillMaxWidth(),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier = modifier
        .fillMaxWidth()
        .widthIn(max = 880.dp)
        .padding(horizontal = 24.dp)
        .padding(top = 20.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.4.sp),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
      if (count != null && count > 0) {
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
          )
        }
      }
    }
  }
}

/**
 * Circular back affordance shared by the settings top bars.
 */
@Composable
private fun SettingsBackButton(onBack: (() -> Unit)?) {
  val backstack = if (onBack == null) LocalBackStack.current else null
  var isFocused by remember { mutableStateOf(false) }
  val primary = MaterialTheme.colorScheme.primary
  IconButton(
    onClick = { onBack?.invoke() ?: backstack?.removeLastOrNull() },
    modifier = Modifier.onFocusChanged { isFocused = it.isFocused || it.hasFocus },
  ) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        .then(
          if (isFocused) {
            Modifier.border(BorderStroke(2.dp, primary), CircleShape)
          } else {
            Modifier
          }
        )
        .padding(8.dp),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        Icons.AutoMirrored.Outlined.ArrowBack,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

/**
 * Shared top app bar for all settings screens: bold title, circular back button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTopBar(
  title: String,
  modifier: Modifier = Modifier,
  scrollBehavior: TopAppBarScrollBehavior? = null,
  actions: @Composable () -> Unit = {},
  onBack: (() -> Unit)? = null,
) {
  val isGlass = LocalGlass.current
  val glassBackdrop = rememberGlassBackdrop()
  val glassStyle = glassSurfaceStyle(
    isDark = androidx.compose.foundation.isSystemInDarkTheme(),
    kind = GlassKind.Bar,
  )
  TopAppBar(
    modifier = modifier.glassChrome(
      state = glassBackdrop,
      style = glassStyle,
      shape = RoundedCornerShape(0.dp),
      enabled = isGlass,
    ),
    colors = TopAppBarDefaults.topAppBarColors(
      containerColor = if (isGlass) Color.Transparent
      else MaterialTheme.colorScheme.surface,
    ),
    title = {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    },
    navigationIcon = { SettingsBackButton(onBack) },
    actions = { actions() },
    scrollBehavior = scrollBehavior,
  )
}

/**
 * Expressive hero top bar for the settings dashboard: title and subtitle
 * collapse into the small bar while the content scrolls.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsFlexibleTopBar(
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  scrollBehavior: TopAppBarScrollBehavior? = null,
  onBack: (() -> Unit)? = null,
) {
  val isGlass = LocalGlass.current
  val glassBackdrop = rememberGlassBackdrop()
  val glassStyle = glassSurfaceStyle(
    isDark = androidx.compose.foundation.isSystemInDarkTheme(),
    kind = GlassKind.Bar,
  )
  MediumFlexibleTopAppBar(
    modifier = modifier.glassChrome(
      state = glassBackdrop,
      style = glassStyle,
      shape = RoundedCornerShape(0.dp),
      enabled = isGlass,
    ),
    colors = TopAppBarDefaults.topAppBarColors(
      containerColor = if (isGlass) Color.Transparent
      else MaterialTheme.colorScheme.surface,
      scrolledContainerColor = if (isGlass) Color.Transparent
      else MaterialTheme.colorScheme.surface,
      titleContentColor = MaterialTheme.colorScheme.onSurface,
      subtitleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ),
    title = {
      Text(
        text = title,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    },
    subtitle = {
      Text(
        text = subtitle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    },
    navigationIcon = { SettingsBackButton(onBack) },
    scrollBehavior = scrollBehavior,
  )
}

/**
 * Premium tonal icon box with a soft vertical gradient sheen.
 * Pass custom [container] / [content] colors for dashboard tiles; defaults
 * keep every sub-screen on the primary tonal treatment.
 */
@Composable
fun PreferenceIconBox(
  icon: ImageVector,
  modifier: Modifier = Modifier,
  contentDescription: String? = null,
  container: Color? = null,
  content: Color? = null,
  boxSize: androidx.compose.ui.unit.Dp = 44.dp,
  iconSize: androidx.compose.ui.unit.Dp = 24.dp,
  shape: Shape = IconBoxShape,
) {
  val scheme = MaterialTheme.colorScheme
  val base = container ?: scheme.primaryContainer
  Box(
    modifier =
      modifier
        .size(boxSize)
        .clip(shape)
        .background(
          Brush.verticalGradient(
            colors = listOf(base, base.copy(alpha = 0.72f)),
          ),
        )
        .padding(0.dp),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      icon,
      contentDescription = contentDescription,
      tint = content ?: scheme.onPrimaryContainer,
      modifier = Modifier.size(iconSize),
    )
  }
}

/**
 * Icon for library-preference rows: the tonal [PreferenceIconBox] plus a
 * guaranteed 16.dp trailing gap. The preference library lays its `icon`
 * slot out with no gap, so a bare [PreferenceIconBox] collides with the
 * title text — always use this wrapper in `icon = { ... }` slots.
 * Custom-built rows (which manage their own Row + Spacer) keep using
 * [PreferenceIconBox] directly.
 */
@Composable
fun PreferenceRowIcon(
  icon: ImageVector,
  modifier: Modifier = Modifier,
  contentDescription: String? = null,
  container: Color? = null,
  content: Color? = null,
  boxSize: androidx.compose.ui.unit.Dp = 44.dp,
  iconSize: androidx.compose.ui.unit.Dp = 24.dp,
) {
  PreferenceIconBox(
    icon = icon,
    modifier = modifier.padding(end = 16.dp),
    contentDescription = contentDescription,
    container = container,
    content = content,
    boxSize = boxSize,
    iconSize = iconSize,
  )
}

/**
 * Focus highlight for preference rows inside [PreferenceCard].
 * Highlights the row with a rounded border and subtle primary tint when
 * focused by D-pad or keyboard navigation on TV and desktop.
 */
@Composable
fun Modifier.preferenceItemFocusHighlight(
  shape: Shape = RoundedCornerShape(16.dp),
): Modifier = composed {
  var isFocused by remember { mutableStateOf(false) }
  val focusBorderAlpha by animateFloatAsState(
    targetValue = if (isFocused) 1f else 0f,
    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
    label = "prefItemBorder",
  )
  val focusBgAlpha by animateFloatAsState(
    targetValue = if (isFocused) 0.12f else 0f,
    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
    label = "prefItemBg",
  )
  val primary = MaterialTheme.colorScheme.primary

  this
    .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
    .clip(shape)
    .background(primary.copy(alpha = focusBgAlpha))
    .then(
      if (focusBorderAlpha > 0f) {
        Modifier.border(
          BorderStroke(2.dp, primary.copy(alpha = focusBorderAlpha)),
          shape = shape,
        )
      } else {
        Modifier
      }
    )
}

/**
 * A switch preference row that plays a haptic tick on toggle.
 * Same API as the underlying library switch.
 */
@Composable
fun HapticSwitchPreference(
  value: Boolean,
  onValueChange: (Boolean) -> Unit,
  title: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  summary: @Composable (() -> Unit)? = null,
  icon: @Composable (() -> Unit)? = null,
) {
  val haptic = LocalHapticFeedback.current
  me.zhanghai.compose.preference.SwitchPreference(
    value = value,
    onValueChange = {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      onValueChange(it)
    },
    title = title,
    modifier = modifier.preferenceItemFocusHighlight(),
    enabled = enabled,
    summary = summary,
    icon = icon,
  )
}

/**
 * A navigation row for settings: gradient tonal icon, title, summary,
 * and a chevron in a subtle circular affordance.
 */
@Composable
fun SettingsPreferenceRow(
  title: String,
  summary: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  container: Color? = null,
  content: Color? = null,
  onClick: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .tvFocusHighlight(
          shape = SettingsTileShape,
          interactionSource = interactionSource,
          scale = 1.02f,
        )
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
          },
        )
        .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    PreferenceIconBox(icon = icon, container = container, content = content)
    Spacer(modifier = Modifier.width(16.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = summary,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Spacer(modifier = Modifier.width(8.dp))
    Box(
      modifier = Modifier
        .size(28.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

/**
 * Small category pill used by embedded + standalone search results.
 */
@Composable
fun SettingsCategoryPill(
  text: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = CircleShape,
    color = MaterialTheme.colorScheme.secondaryContainer,
  ) {
    Text(
      text = text.uppercase(),
      style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSecondaryContainer,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

/**
 * Shared search result row used by the dashboard embedded search and the
 * standalone search screen: tonal Surface card, tonal icon, title, summary,
 * and a category pill.
 */
@Composable
fun SettingsSearchResultRow(
  preference: SearchablePreference,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scheme = MaterialTheme.colorScheme
  var isFocused by remember { mutableStateOf(false) }
  val titleText = preference.titleRes?.let { stringResource(it) } ?: preference.title.orEmpty()
  val summaryText = preference.summaryRes?.let { stringResource(it) } ?: preference.summary
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 4.dp)
      .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
      .clip(SettingsCardShape)
      .clickable(onClick = onClick),
    shape = SettingsCardShape,
    color = if (isFocused) scheme.surfaceContainerHighest else scheme.surfaceContainer,
    border = if (isFocused) {
      BorderStroke(2.dp, scheme.primary)
    } else {
      BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.4f))
    },
    shadowElevation = if (isFocused) 6.dp else 0.dp,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      PreferenceIconBox(icon = Icons.Outlined.Settings)
      Spacer(modifier = Modifier.width(16.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = titleText,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!summaryText.isNullOrBlank()) {
          Text(
            text = summaryText,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        SettingsCategoryPill(text = preference.category)
      }
    }
  }
}
