package app.aryan447.mpvium.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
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
 * Every glass surface is a clear pane with an angled specular rim and, when
 * it floats, a soft drop shadow. What it shows through depends on what it can
 * sample:
 * - Over a [glassBackdropSource] (scrolling content) it refracts that content
 *   on top of the app background: light blur and boosted saturation
 *   (Android 12+), edge refraction with a faint colour split (Android 13+).
 * - Anywhere else in an Activity that provides [LocalGlassBackdrop], it
 *   refracts the app background without the blur.
 * - With nothing to sample (the player, whose video lives on a separate
 *   surface the app cannot capture; other windows; below Android 12) it is a
 *   tinted pane with the same rim and shadow.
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

  // Tint over a live backdrop: far lighter than the unsampled fill because
  // the refracted, saturated backdrop already separates the pane.
  const val darkBarTintAlpha: Float = 0.20f
  const val lightBarTintAlpha: Float = 0.30f
  const val darkCardTintAlpha: Float = 0.24f
  const val lightCardTintAlpha: Float = 0.34f
  const val darkSheetTintAlpha: Float = 0.55f
  const val lightSheetTintAlpha: Float = 0.60f

  // Player chrome over video: no backdrop can be sampled there, so the tint
  // carries legibility for white glyphs over bright scenes.
  val playerTint: Color = Color(0xFF16181D)
  // There is no vignette behind it either, so the tint alone has to keep
  // white glyphs above 3:1 on a pure white frame.
  const val playerTintAlpha: Float = 0.50f
  const val playerAmoledTintAlpha: Float = 0.60f

  // Light caught inside a player pane: a soft top lip and a faint bottom
  // bounce stand in for the refraction video cannot provide.
  const val playerSheenTopAlpha: Float = 0.16f
  const val playerSheenMidAlpha: Float = 0.03f
  const val playerSheenBottomAlpha: Float = 0.07f

  // Soft drop shadow under floating panes (bars, chips).
  val shadowRadius: Dp = 24.dp
  const val darkShadowAlpha: Float = 0.28f
  const val lightShadowAlpha: Float = 0.12f

  // Unsampled fills: deep crystal in dark, luminous in light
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
 * App-background backdrop for the current Activity. Glass surfaces whose own
 * backdrop has no source sample this instead, and bars over content sample
 * it underneath that content.
 */
val LocalGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

/**
 * Whether the resolved colour scheme is dark. Honours the app's Light/Dark
 * and AMOLED choice, unlike the OS-only `isSystemInDarkTheme`.
 */
@Composable
@ReadOnlyComposable
fun glassIsDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * Immutable appearance of a glass surface: the unsampled fill colour plus the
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
 * surfaces. [parent] is the app-background backdrop captured when this one
 * was remembered.
 */
@Stable
class GlassBackdrop internal constructor(
  internal val layer: LayerBackdrop,
  internal val parent: GlassBackdrop?,
) {
  internal var sourceCount by mutableIntStateOf(0)

  /** Whether a source is currently attached and capturing content. */
  val hasSource: Boolean get() = sourceCount > 0

  /** This content drawn over the app background, for bars over content. */
  internal val withParent: Backdrop by lazy {
    parent?.let { StackedBackdrop(below = it.layer, above = layer) } ?: layer
  }
}

/** Draws [below] then [above], so refraction sees content over the background. */
private class StackedBackdrop(
  private val below: Backdrop,
  private val above: Backdrop,
) : Backdrop {
  override val isCoordinatesDependent: Boolean = true

  override fun DrawScope.drawBackdrop(
    density: Density,
    coordinates: LayoutCoordinates?,
    layerBlock: (GraphicsLayerScope.() -> Unit)?,
  ) {
    with(below) { drawBackdrop(density, coordinates, layerBlock) }
    with(above) { drawBackdrop(density, coordinates, layerBlock) }
  }
}

@Composable
fun rememberGlassBackdrop(): GlassBackdrop {
  val parent = LocalGlassBackdrop.current
  val layer = rememberLayerBackdrop()
  return remember(layer, parent) { GlassBackdrop(layer, parent) }
}

private val isLiveGlassSupported: Boolean
  get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

// Hardware blur mask filters (shadow falloff) need Android 9.
private val isGlassShadowSupported: Boolean
  get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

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
 * Glass chrome for bars, rails, cards, tiles, and panels.
 *
 * Samples [state]'s content over the app background when [state] has a
 * source, the app background alone otherwise, or nothing (tinted pane).
 * The specular rim is drawn when the shape is rounded ([glint]) or [rim] is
 * set; floating kinds (bars, chips) with a rounded shape also cast a shadow.
 * Bars attached to a screen edge pass `glint = false`: a rim there reads as an
 * outline around the status bar. [sheen] is painted over the tint.
 */
fun Modifier.glassChrome(
  state: GlassBackdrop?,
  style: GlassStyle,
  shape: CornerBasedShape = GlassTokens.pillShape,
  enabled: Boolean,
  rim: Boolean = false,
  glint: Boolean = shape != RoundedCornerShape(0.dp),
  sheen: Brush? = null,
): Modifier {
  if (!enabled) return this
  // Read during composition, so attaching or removing a source recomposes
  // the surface onto the right backdrop.
  val own = state?.takeIf { it.hasSource }
  val parent = state?.parent?.takeIf { it.hasSource }
  val backdrop: Backdrop? = when {
    !isLiveGlassSupported -> null
    own != null && parent != null -> own.withParent
    own != null -> own.layer
    parent != null -> parent.layer
    else -> null
  }
  return glassSurface(
    backdrop = backdrop,
    blurContent = own != null,
    style = style,
    shape = shape,
    highlight = rim || glint,
    floating = glint && (style.kind == GlassKind.Bar || style.kind == GlassKind.Chip),
    sheen = sheen,
  )
}

/** Tint for player glass over video; AMOLED keeps a deeper pane. */
fun playerGlassTint(amoled: Boolean): Color = GlassTokens.playerTint.copy(
  alpha = if (amoled) GlassTokens.playerAmoledTintAlpha else GlassTokens.playerTintAlpha,
)

/** Theme-resolved tint for player glass over video. */
@Composable
@ReadOnlyComposable
fun playerGlassTint(): Color = playerGlassTint(
  amoled = MaterialTheme.colorScheme.background == Color.Black,
)

/**
 * Player chrome over video. The video renders on its own surface, which the
 * app cannot sample, so this is a clear [tint]ed pane with the glass rim, an
 * inner sheen, and a shadow rather than refraction. It clips its content.
 * Pair it with a transparent container.
 */
fun Modifier.playerGlass(
  shape: CornerBasedShape,
  enabled: Boolean,
  tint: Color,
): Modifier = glassChrome(
  state = null,
  style = GlassStyle(backgroundColor = tint, isDark = true, kind = GlassKind.Chip),
  shape = shape,
  enabled = enabled,
  rim = true,
  sheen = playerSheenBrush,
)

private val playerSheenBrush: Brush = Brush.verticalGradient(
  0.0f to Color.White.copy(alpha = GlassTokens.playerSheenTopAlpha),
  0.35f to Color.White.copy(alpha = GlassTokens.playerSheenMidAlpha),
  0.70f to Color.Transparent,
  1.0f to Color.White.copy(alpha = GlassTokens.playerSheenBottomAlpha),
)

private fun Modifier.glassSurface(
  backdrop: Backdrop?,
  blurContent: Boolean,
  style: GlassStyle,
  shape: CornerBasedShape,
  highlight: Boolean,
  floating: Boolean,
  sheen: Brush?,
): Modifier {
  val isDark = style.isDark
  val tint = if (backdrop != null) liveGlassTint(isDark = isDark, kind = style.kind) else style.backgroundColor
  val shadowColor = Color.Black.copy(
    alpha = if (isDark) GlassTokens.darkShadowAlpha else GlassTokens.lightShadowAlpha,
  )
  return drawBackdrop(
    backdrop = backdrop ?: emptyBackdrop(),
    shape = { shape },
    effects = {
      if (backdrop != null) {
        colorControls(
          brightness = if (isDark) GlassTokens.darkBackdropBrightness else GlassTokens.lightBackdropBrightness,
          saturation = GlassTokens.backdropSaturation,
        )
        // The app background is flat; blurring it costs GPU time for no
        // visible change, so only sampled content is blurred.
        if (blurContent) blur(glassBlurRadius(style.kind).toPx())
        val height = minOf(GlassTokens.refractionHeight.toPx(), minCornerRadius(shape))
        if (height > 0f) {
          lens(
            refractionHeight = height,
            refractionAmount = minOf(GlassTokens.refractionAmount.toPx(), size.minDimension / 2f),
            depthEffect = true,
            chromaticAberration = true,
          )
        }
      }
    },
    highlight = if (highlight) {
      { Highlight.Default }
    } else {
      null
    },
    shadow = if (floating && isGlassShadowSupported) {
      { Shadow(radius = GlassTokens.shadowRadius, color = shadowColor) }
    } else {
      null
    },
    onDrawSurface = {
      drawRect(tint)
      if (sheen != null) drawRect(sheen)
    },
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
  val isDark = glassIsDark()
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
  val dark = glassIsDark()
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
  val dark = glassIsDark()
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
  return if (glassIsDark()) Color.White else Color.Black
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
  val dark = glassIsDark()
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
  val dark = glassIsDark()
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
  val dark = glassIsDark()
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
  val dark = glassIsDark()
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
  val dark = glassIsDark()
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
  val dark = glassIsDark()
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
  val dark = glassIsDark()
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
  val dark = glassIsDark()
  return androidx.compose.material3.SearchBarDefaults.colors(
    containerColor = glassFrostColor(isDark = dark, kind = GlassKind.Bar),
  )
}
