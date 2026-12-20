package app.aryan447.mpvium.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow

/**
 * Glass theme material kit.
 *
 * A glass surface placed over a [glassBackdropSource] samples the content
 * behind it and renders it as a thick, clear pane: light blur and boosted
 * saturation (Android 12+), edge refraction with a faint colour split
 * (Android 13+), an angled specular rim, and a soft drop shadow. Without a
 * live source behind it, or below Android 12, the surface falls back to a
 * tinted fill with a top-lip glint and gradient rim.
 *
 * A surface must never sit inside the content of the source it samples:
 * keep it a sibling (Scaffold bars, overlays drawn after the content).
 */
enum class GlassKind {
  Bar,
  Card,
  Sheet,
  Chip,
}

object GlassTokens {
  // Live-backdrop optics. Blur stays low so the pane reads as clear glass
  // rather than frosted plastic; sheets blur more to keep text legible.
  val barBlurRadius: Dp = 3.dp
  val cardBlurRadius: Dp = 6.dp
  val sheetBlurRadius: Dp = 16.dp
  val chipBlurRadius: Dp = 2.dp

  // Edge refraction: bezel width (capped at the smallest corner radius) and
  // how far content behind the rim bends.
  val refractionHeight: Dp = 20.dp
  val refractionAmount: Dp = 32.dp

  // Vibrancy applied to the backdrop before refraction.
  const val backdropSaturation: Float = 1.5f
  const val darkBackdropBrightness: Float = -0.04f
  const val lightBackdropBrightness: Float = 0.04f

  // Tint over a live backdrop: far lighter than the fallback fill because
  // the blurred, saturated backdrop already separates the pane from content.
  const val darkBarTintAlpha: Float = 0.20f
  const val lightBarTintAlpha: Float = 0.30f
  const val darkCardTintAlpha: Float = 0.24f
  const val lightCardTintAlpha: Float = 0.34f
  const val darkSheetTintAlpha: Float = 0.55f
  const val lightSheetTintAlpha: Float = 0.60f

  // Soft drop shadow under floating panes (bars, chips).
  val shadowRadius: Dp = 24.dp
  const val darkShadowAlpha: Float = 0.28f
  const val lightShadowAlpha: Float = 0.12f

  // Fallback fills (no live backdrop): deep crystal in dark, luminous in light
  const val lightSurfaceAlpha: Float = 0.32f
  const val darkSurfaceAlpha: Float = 0.28f
  const val lightCardAlpha: Float = 0.28f
  const val darkCardAlpha: Float = 0.22f
  const val lightSheetAlpha: Float = 0.72f
  const val darkSheetAlpha: Float = 0.70f

  // Specular rim alphas (directional light catch from overhead)
  const val specularRimTopDark: Float = 0.60f
  const val specularRimMidDark: Float = 0.22f
  const val specularRimBottomDark: Float = 0.06f

  const val specularRimTopLight: Float = 0.85f
  const val specularRimMidLight: Float = 0.40f
  const val specularRimBottomLight: Float = 0.10f

  // Internal specular reflection glint (refractive lip)
  const val glintTopAlphaDark: Float = 0.26f
  const val glintMidAlphaDark: Float = 0.04f
  const val glintTopAlphaLight: Float = 0.42f
  const val glintMidAlphaLight: Float = 0.08f

  val pillShape = RoundedCornerShape(32.dp)
  val cardShape = RoundedCornerShape(20.dp)
  val sheetShape = RoundedCornerShape(16.dp)
}

val LocalGlass = compositionLocalOf { false }

/**
 * Immutable appearance of a glass surface: the fallback fill colour plus the
 * theme brightness and surface kind that drive the live-backdrop optics.
 */
@Immutable
data class GlassStyle(
  val backgroundColor: Color,
  val isDark: Boolean = false,
  val kind: GlassKind = GlassKind.Bar,
)

/**
 * Shared capture of the content behind glass surfaces. Mark the content with
 * [glassBackdropSource] and pass the same instance to sibling [glassChrome]
 * surfaces. A surface whose backdrop has no attached source uses the fallback.
 */
@Stable
class GlassBackdrop internal constructor(internal val layer: LayerBackdrop) {
  internal var sourceCount by mutableIntStateOf(0)

  /** Whether a source is currently attached and capturing content. */
  val hasSource: Boolean get() = sourceCount > 0
}

@Composable
fun rememberGlassBackdrop(): GlassBackdrop {
  val layer = rememberLayerBackdrop()
  return remember(layer) { GlassBackdrop(layer) }
}

private val isLiveGlassSupported: Boolean
  get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Captures this content as the backdrop for sibling glass surfaces. A no-op
 * when glass is off or the device cannot process the capture (below
 * Android 12), so no capture cost is paid where it would not be shown.
 */
fun Modifier.glassBackdropSource(
  state: GlassBackdrop,
  enabled: Boolean,
): Modifier = if (enabled && isLiveGlassSupported) {
  this.then(GlassSourceElement(state)).layerBackdrop(state.layer)
} else {
  this
}

private class GlassSourceElement(val state: GlassBackdrop) : ModifierNodeElement<GlassSourceNode>() {
  override fun create() = GlassSourceNode(state)

  override fun update(node: GlassSourceNode) {
    if (node.state !== state) {
      if (node.isAttached) {
        node.state.sourceCount--
        state.sourceCount++
      }
      node.state = state
    }
  }

  override fun InspectorInfo.inspectableProperties() {
    name = "glassBackdropSource"
  }

  override fun equals(other: Any?): Boolean = other is GlassSourceElement && other.state === state

  override fun hashCode(): Int = System.identityHashCode(state)
}

private class GlassSourceNode(var state: GlassBackdrop) : Modifier.Node() {
  override fun onAttach() {
    state.sourceCount++
  }

  override fun onDetach() {
    state.sourceCount--
  }
}

/** Style for a glass surface of [kind] in the given theme brightness. */
@Composable
fun glassSurfaceStyle(
  isDark: Boolean,
  kind: GlassKind = GlassKind.Bar,
): GlassStyle = GlassStyle(
  backgroundColor = glassFrostColor(isDark = isDark, kind = kind),
  isDark = isDark,
  kind = kind,
)

/**
 * Glass chrome for bars, rails, cards, and panels.
 *
 * With a live source behind it (Android 12+), this renders the refracted,
 * blurred backdrop with a specular rim and soft shadow, then [style]'s live
 * tint under the content. Otherwise it draws the fallback fill with the
 * top-lip [glint] and, when [rim] is set, the gradient rim stroke.
 */
fun Modifier.glassChrome(
  state: GlassBackdrop,
  style: GlassStyle,
  shape: CornerBasedShape = GlassTokens.pillShape,
  enabled: Boolean,
  rim: Boolean = false,
  glint: Boolean = shape != RoundedCornerShape(0.dp),
): Modifier {
  if (!enabled) return this
  // Read during composition, so attaching or removing the source recomposes
  // the surface onto the right path.
  if (isLiveGlassSupported && state.hasSource) {
    return liveGlass(state = state, style = style, shape = shape)
  }
  return fallbackGlass(style = style, shape = shape, rim = rim, glint = glint)
}

private fun Modifier.liveGlass(
  state: GlassBackdrop,
  style: GlassStyle,
  shape: CornerBasedShape,
): Modifier {
  val isDark = style.isDark
  val tint = liveGlassTint(isDark = isDark, kind = style.kind)
  val floating = style.kind == GlassKind.Bar || style.kind == GlassKind.Chip
  val shadowColor = Color.Black.copy(
    alpha = if (isDark) GlassTokens.darkShadowAlpha else GlassTokens.lightShadowAlpha,
  )
  return drawBackdrop(
    backdrop = state.layer,
    shape = { shape },
    effects = {
      colorControls(
        brightness = if (isDark) GlassTokens.darkBackdropBrightness else GlassTokens.lightBackdropBrightness,
        saturation = GlassTokens.backdropSaturation,
      )
      blur(glassBlurRadius(style.kind).toPx())
      val height = minOf(GlassTokens.refractionHeight.toPx(), minCornerRadius(shape))
      if (height > 0f) {
        lens(
          refractionHeight = height,
          refractionAmount = minOf(GlassTokens.refractionAmount.toPx(), size.minDimension / 2f),
          depthEffect = true,
          chromaticAberration = true,
        )
      }
    },
    highlight = { Highlight.Default },
    shadow = if (floating) {
      { Shadow(radius = GlassTokens.shadowRadius, color = shadowColor) }
    } else {
      null
    },
    onDrawSurface = { drawRect(tint) },
  )
}

/** Smallest resolved corner radius; refraction needs a curved bezel on every corner. */
private fun BackdropEffectScope.minCornerRadius(shape: CornerBasedShape): Float {
  val maxRadius = size.minDimension / 2f
  return minOf(
    shape.topStart.toPx(size, this),
    shape.topEnd.toPx(size, this),
    shape.bottomEnd.toPx(size, this),
    shape.bottomStart.toPx(size, this),
  ).coerceIn(0f, maxRadius)
}

private fun glassBlurRadius(kind: GlassKind): Dp = when (kind) {
  GlassKind.Bar -> GlassTokens.barBlurRadius
  GlassKind.Card -> GlassTokens.cardBlurRadius
  GlassKind.Sheet -> GlassTokens.sheetBlurRadius
  GlassKind.Chip -> GlassTokens.chipBlurRadius
}

private fun liveGlassTint(isDark: Boolean, kind: GlassKind): Color {
  val alpha = when (kind) {
    GlassKind.Bar, GlassKind.Chip ->
      if (isDark) GlassTokens.darkBarTintAlpha else GlassTokens.lightBarTintAlpha
    GlassKind.Card -> if (isDark) GlassTokens.darkCardTintAlpha else GlassTokens.lightCardTintAlpha
    GlassKind.Sheet -> if (isDark) GlassTokens.darkSheetTintAlpha else GlassTokens.lightSheetTintAlpha
  }
  return if (isDark) Color(0xFF0E0E12).copy(alpha = alpha) else Color.White.copy(alpha = alpha)
}

private fun Modifier.fallbackGlass(
  style: GlassStyle,
  shape: CornerBasedShape,
  rim: Boolean,
  glint: Boolean,
): Modifier {
  val isDark = style.isDark
  return clip(shape)
    .background(style.backgroundColor, shape)
    .then(
      if (glint) {
        Modifier.drawWithContent {
          drawContent()
          // Top-lip specular reflection (light caught in curved glass edge)
          drawRect(brush = glassGlintBrush(isDark, midStop = 0.18f), size = size)
        }
      } else {
        Modifier
      },
    )
    .then(
      if (rim) {
        Modifier.border(width = 1.dp, brush = glassRimBrush(isDark), shape = shape)
      } else {
        Modifier
      },
    )
}

private fun glassGlintBrush(isDark: Boolean, midStop: Float): Brush = Brush.verticalGradient(
  0.0f to Color.White.copy(
    alpha = if (isDark) GlassTokens.glintTopAlphaDark else GlassTokens.glintTopAlphaLight,
  ),
  midStop to Color.White.copy(
    alpha = if (isDark) GlassTokens.glintMidAlphaDark else GlassTokens.glintMidAlphaLight,
  ),
  0.50f to Color.Transparent,
)

/**
 * Specular gloss overlay for glass components (buttons, icon buttons):
 * draws content first, then a delicate top-lip specular sheen clipped to [shape].
 */
fun Modifier.glassSheen(
  shape: Shape,
  enabled: Boolean,
): Modifier = composed {
  if (!enabled) return@composed this
  val isDark = isSystemInDarkTheme()
  clip(shape)
    .drawWithContent {
      drawContent()
      drawRect(brush = glassGlintBrush(isDark, midStop = 0.20f), size = size)
    }
}

/**
 * Color fill used by glass surfaces without a live backdrop:
 * In dark mode: crystal-tinted dark neutral glass (never chalky white).
 * In light mode: luminous crystal white glass.
 * Sheets stay deep smoked glass so text remains razor sharp.
 */
@Composable
fun glassFrostColor(isDark: Boolean, kind: GlassKind = GlassKind.Card): Color {
  return when (kind) {
    GlassKind.Chip -> if (isDark) {
      Color(0xFF1E1E24).copy(alpha = 0.45f)
    } else {
      Color.White.copy(alpha = 0.55f)
    }
    GlassKind.Bar -> if (isDark) {
      Color(0xFF0E0E12).copy(alpha = GlassTokens.darkSurfaceAlpha)
    } else {
      Color.White.copy(alpha = GlassTokens.lightSurfaceAlpha)
    }
    GlassKind.Card -> if (isDark) {
      Color(0xFF141418).copy(alpha = GlassTokens.darkCardAlpha)
    } else {
      Color.White.copy(alpha = GlassTokens.lightCardAlpha)
    }
    GlassKind.Sheet -> if (isDark) {
      Color(0xFF101014).copy(alpha = GlassTokens.darkSheetAlpha)
    } else {
      Color.White.copy(alpha = GlassTokens.lightSheetAlpha)
    }
  }
}

/** Directional specular gradient rim: catches ambient overhead light on top curve. */
fun glassRimBrush(isDark: Boolean): Brush {
  return Brush.verticalGradient(
    0.0f to (if (isDark) Color.White.copy(alpha = GlassTokens.specularRimTopDark)
    else Color.White.copy(alpha = GlassTokens.specularRimTopLight)),
    0.35f to (if (isDark) Color.White.copy(alpha = GlassTokens.specularRimMidDark)
    else Color.White.copy(alpha = GlassTokens.specularRimMidLight)),
    1.0f to (if (isDark) Color.White.copy(alpha = GlassTokens.specularRimBottomDark)
    else Color.Black.copy(alpha = GlassTokens.specularRimBottomLight)),
  )
}

/** Directional specular hairline rim stroke helper. */
fun glassRimStroke(isDark: Boolean, width: Dp = 1.dp): BorderStroke =
  BorderStroke(width = width, brush = glassRimBrush(isDark))

/** Neutral hairline rim color fallback. */
@Composable
fun glassRimColor(isDark: Boolean): Color =
  if (isDark) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.12f)

@Composable
fun glassCardColors(kind: GlassKind = GlassKind.Card): androidx.compose.material3.CardColors {
  val isGlass = LocalGlass.current
  val dark = isSystemInDarkTheme()
  // Non-glass themes keep their default opaque card colors.
  if (!isGlass) return androidx.compose.material3.CardDefaults.cardColors()
  val frost = glassFrostColor(isDark = dark, kind = kind)
  return androidx.compose.material3.CardDefaults.cardColors(
    containerColor = frost,
    disabledContainerColor = frost,
  )
}

/**
 * Player chrome alpha: clear (0.22) for Glass, standard (0.55)
 * otherwise. Use for control surfaces over video so the glass theme stays
 * clear everywhere without touching each call site's non-glass behavior.
 */
@Composable
fun glassPlayerAlpha(default: Float = 0.55f, glass: Float = 0.22f): Float =
  if (LocalGlass.current) glass else default

/**
 * Sheet container: fully opaque [fallback] surface in every theme, including
 * Glass. Dialogs and bottom sheets float over busy thumbnails/lists, so any
 * translucency lets background text and artwork bleed through and destroys
 * contrast (e.g. the Add-to-Playlist dialog). Glass identity lives on the
 * bars and pills, not on top of readable content.
 */
@Composable
fun glassSheetContainerColor(fallback: Color): Color = fallback

/** Dropdown/exposed-menu container: opaque [fallback] in every theme. */
@Composable
fun glassMenuContainerColor(fallback: Color): Color = fallback

/**
 * Button container: clear glass for Glass, [fallback] otherwise. Single funnel
 * for hero/detail Play + Details actions sitting over backdrop art.
 */
@Composable
fun glassButtonContainerColor(fallback: Color): Color {
  if (!LocalGlass.current) return fallback
  val dark = isSystemInDarkTheme()
  return glassFrostColor(isDark = dark, kind = GlassKind.Chip)
}

/**
 * Button content: high-contrast white/black on frost for Glass, [fallback]
 * otherwise. Needed because frost flips container luminance vs. the opaque
 * primary/tonal fills (light-mode frost + onPrimary white would be unreadable).
 */
@Composable
fun glassButtonContentColor(fallback: Color): Color {
  if (!LocalGlass.current) return fallback
  return if (androidx.compose.foundation.isSystemInDarkTheme()) Color.White else Color.Black
}

/**
 * FilterChip colors: frost container + contrast label for Glass, M3 defaults
 * (with the call site's selected colors) otherwise. Custom unselected
 * [containerColor] hues (e.g. tertiary user-preset markers) are kept at glass
 * alpha instead of frost so their meaning survives; selected fills drop to
 * glass alpha so chips read as glass without losing state affordance.
 */
@Composable
fun glassFilterChipColors(
  containerColor: Color = Color.Transparent,
  labelColor: Color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
  selectedContainerColor: Color = androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer,
  selectedLabelColor: Color = androidx.compose.material3.MaterialTheme.colorScheme.onSecondaryContainer,
): androidx.compose.material3.SelectableChipColors {
  if (!LocalGlass.current) {
    return androidx.compose.material3.FilterChipDefaults.filterChipColors(
      containerColor = containerColor,
      labelColor = labelColor,
      selectedContainerColor = selectedContainerColor,
      selectedLabelColor = selectedLabelColor,
    )
  }
  val dark = androidx.compose.foundation.isSystemInDarkTheme()
  val glassContainer = if (containerColor == Color.Transparent) {
    glassFrostColor(isDark = dark, kind = GlassKind.Chip)
  } else {
    containerColor.copy(alpha = 0.45f)
  }
  return androidx.compose.material3.FilterChipDefaults.filterChipColors(
    containerColor = glassContainer,
    labelColor = glassButtonContentColor(
      androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    ),
    selectedContainerColor = selectedContainerColor.copy(alpha = 0.55f),
    selectedLabelColor = glassButtonContentColor(selectedLabelColor),
  )
}

/**
 * AssistChip colors: frost container + contrast label for Glass, M3 defaults
 * otherwise. Single funnel for word-tap chips in player sheets.
 */
@Composable
fun glassAssistChipColors(): androidx.compose.material3.ChipColors {
  if (!LocalGlass.current) return androidx.compose.material3.AssistChipDefaults.assistChipColors()
  val dark = androidx.compose.foundation.isSystemInDarkTheme()
  return androidx.compose.material3.AssistChipDefaults.assistChipColors(
    containerColor = glassFrostColor(isDark = dark, kind = GlassKind.Chip),
    labelColor = glassButtonContentColor(
      androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
    ),
  )
}

/**
 * Expressive short-nav item colors: frost indicator pill + contrast selected
 * icon/label for Glass, M3 Expressive defaults otherwise (including the
 * expressive secondary active label).
 */
@Composable
fun glassShortNavigationBarItemColors(): androidx.compose.material3.NavigationItemColors {
  if (!LocalGlass.current) return androidx.compose.material3.ShortNavigationBarItemDefaults.colors()
  val dark = isSystemInDarkTheme()
  return androidx.compose.material3.ShortNavigationBarItemDefaults.colors(
    selectedIconColor = glassButtonContentColor(
      androidx.compose.material3.MaterialTheme.colorScheme.onSecondaryContainer,
    ),
    selectedTextColorTopIconPosition = glassButtonContentColor(
      androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
    ),
    selectedTextColorStartIconPosition = glassButtonContentColor(
      androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
    ),
    selectedIndicatorColor = if (dark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.65f),
  )
}

/** Navigation-rail item colors: same frost treatment as the dock. */
@Composable
fun glassNavigationRailItemColors(): androidx.compose.material3.NavigationRailItemColors {
  if (!LocalGlass.current) return androidx.compose.material3.NavigationRailItemDefaults.colors()
  val dark = isSystemInDarkTheme()
  return androidx.compose.material3.NavigationRailItemDefaults.colors(
    selectedIconColor = glassButtonContentColor(
      androidx.compose.material3.MaterialTheme.colorScheme.onSecondaryContainer,
    ),
    selectedTextColor = glassButtonContentColor(
      androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
    ),
    indicatorColor = if (dark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.65f),
  )
}

/**
 * Segmented-button colors: frost inactive container + translucent active fill
 * for Glass, M3 defaults otherwise. Single funnel for the sort-order selector
 * and the appearance multi-choice row.
 */
@Composable
fun glassSegmentedButtonColors(): androidx.compose.material3.SegmentedButtonColors {
  if (!LocalGlass.current) return androidx.compose.material3.SegmentedButtonDefaults.colors()
  val dark = androidx.compose.foundation.isSystemInDarkTheme()
  return androidx.compose.material3.SegmentedButtonDefaults.colors(
    activeContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer.copy(
      alpha = 0.55f,
    ),
    activeContentColor = glassButtonContentColor(
      androidx.compose.material3.MaterialTheme.colorScheme.onSecondaryContainer,
    ),
    inactiveContainerColor = glassFrostColor(isDark = dark, kind = GlassKind.Chip),
    inactiveContentColor = glassButtonContentColor(
      androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    ),
  )
}

/**
 * Expressive toggle-button colors: translucent frost for Glass, M3 defaults
 * otherwise. Used by connected button groups in settings.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun glassToggleButtonColors(): androidx.compose.material3.ToggleButtonColors {
  if (!LocalGlass.current) {
    return androidx.compose.material3.ToggleButtonDefaults.colors()
  }
  val dark = androidx.compose.foundation.isSystemInDarkTheme()
  return androidx.compose.material3.ToggleButtonDefaults.colors(
    containerColor = glassFrostColor(isDark = dark, kind = GlassKind.Chip),
    contentColor = glassButtonContentColor(
      androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    ),
    checkedContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer.copy(
      alpha = 0.55f,
    ),
    checkedContentColor = glassButtonContentColor(
      androidx.compose.material3.MaterialTheme.colorScheme.onSecondaryContainer,
    ),
  )
}

/**
 * Slider colors: translucent thumb/track for Glass, M3 defaults otherwise.
 * For grid-column sliders inside glass dialogs.
 */
@Composable
fun glassSliderColors(): androidx.compose.material3.SliderColors {
  if (!LocalGlass.current) return androidx.compose.material3.SliderDefaults.colors()
  val dark = androidx.compose.foundation.isSystemInDarkTheme()
  val content = glassButtonContentColor(
    androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
  )
  return androidx.compose.material3.SliderDefaults.colors(
    thumbColor = content,
    activeTrackColor = glassFrostColor(isDark = dark, kind = GlassKind.Chip),
    inactiveTrackColor = glassFrostColor(isDark = dark, kind = GlassKind.Chip).copy(alpha = 0.5f),
  )
}

/** SearchBar colors: clear frost for Glass, M3 defaults otherwise. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun glassSearchBarColors(): androidx.compose.material3.SearchBarColors {
  if (!LocalGlass.current) return androidx.compose.material3.SearchBarDefaults.colors()
  val dark = androidx.compose.foundation.isSystemInDarkTheme()
  return androidx.compose.material3.SearchBarDefaults.colors(
    containerColor = glassFrostColor(isDark = dark, kind = GlassKind.Bar),
  )
}
