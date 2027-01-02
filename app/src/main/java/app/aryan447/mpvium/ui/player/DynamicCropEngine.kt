package app.aryan447.mpvium.ui.player

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/**
 * Pure-Kotlin state machine for automatic black-bar crop detection,
 * ported from the dynamic_crop Lua algorithm.
 *
 * Consumes `ffmpeg` `cropdetect` log lines and emits crop rectangles
 * (`WxH+X+Y`) and `cropdetect` limit updates without requiring external scripts.
 */
internal class DynamicCropEngine(
  sourceWidth: Int,
  sourceHeight: Int,
  private val detectLimit: Int = DEFAULT_DETECT_LIMIT,
  private val detectRound: Int = DEFAULT_DETECT_ROUND,
) {
  data class CropRect(
    val w: Int,
    val h: Int,
    val x: Int,
    val y: Int,
  ) {
    val key: String = "w=$w:h=$h:x=$x:y=$y"
    val mpvVideoCrop: String = "${w}x${h}+$x+$y"
  }

  sealed interface Action {
    data class ApplyCrop(val rect: CropRect, val isSource: Boolean) : Action
    data class UpdateLimit(val limit: Int) : Action
  }

  private class CropMeta(
    val rect: CropRect,
    val offsetX: Double,
    val offsetY: Double,
    val mt: Int,
    val mb: Int,
    val ml: Int,
    val mr: Int,
    val isSource: Boolean,
    val isInvalid: Boolean,
    val isLinkedToSource: Boolean,
    var isTrustedOffsets: Boolean,
    var isKnownRatio: Boolean,
  ) {
    var bufferTimeMs: Long = 0L
    var overallTimeMs: Long = 0L
    var accumulatedTimeMs: Long = 0L
    var isTrusted: Boolean = false
  }

  private data class BufferEntry(
    val meta: CropMeta,
    var elapsedMs: Long,
  )

  private data class ClosestCandidate(
    val meta: CropMeta,
    val vsCurrent: Int,
    val vsApplied: Int,
    val totalDiff: Int,
  )

  private val source: CropMeta
  private val knownWidths = HashSet<Int>()
  private val knownHeights = HashSet<Int>()

  private val bufferMap = HashMap<String, CropMeta>()
  private val bufferList = ArrayList<BufferEntry>()
  private var bufferTotalMs = 0L
  private var bufferRatioCount = 0
  private var bufferRatioMs = 0L

  private val trustedMap = HashMap<String, CropMeta>()
  private val trustedOffsetsX = mutableListOf<Double>()
  private val trustedOffsetsY = mutableListOf<Double>()
  private val candidateOffsets = HashMap<String, CropMeta>()
  private val candidateFallbacks = HashMap<String, CropMeta>()

  private var approved: CropMeta
  private var lastCurrent: CropMeta? = null
  private var lastCollected: CropMeta? = null
  private var lastTimestampMs: Long? = null

  var currentLimit: Int = detectLimit
    private set
  private var minLimit: Int = detectLimit
  private var limitTarget: Int = 0
  private var limitLastTarget: Int = 0
  private var limitTimerMs: Long = 0L
  private var lastCollectedLimit: Double? = null
  private var waitingLimitChange: Boolean = false
  private var limitChangedAtMs: Long = 0L

  @Volatile
  var isPaused: Boolean = false

  @Volatile
  var isSeeking: Boolean = false

  init {
    val sw = (sourceWidth / detectRound) * detectRound
    val sh = (sourceHeight / detectRound) * detectRound
    val sx = (sourceWidth - sw) / 2
    val sy = (sourceHeight - sh) / 2
    val sourceRect = CropRect(sw, sh, sx, sy)

    trustedOffsetsX.add(0.0)
    trustedOffsetsY.add(0.0)

    source = buildMeta(
      rect = sourceRect,
      sourceW = sw,
      sourceH = sh,
      isSourceOverride = true,
    )
    source.isTrusted = true
    trustedMap[source.rect.key] = source
    approved = source

    generateRatios(DEFAULT_RATIOS, sw, sh)
  }

  @Synchronized
  fun onSeek() {
    isSeeking = true
    lastTimestampMs = null
    limitTimerMs = 0L
    // mpv rebuilds the filter graph on seek, so a pending limit change is void.
    waitingLimitChange = false
    lastCollectedLimit = null
  }

  fun onPlaybackRestart() {
    isSeeking = false
  }

  /**
   * Parses an `ffmpeg` `cropdetect` log line and updates the crop state machine.
   * Returns any actions (`ApplyCrop` / `UpdateLimit`) that should be executed on mpv.
   */
  @Synchronized
  fun onLogLine(text: String): List<Action> {
    if (isSeeking || isPaused || !text.contains("dyn_cd:")) return emptyList()

    val w = extractInt(REGEX_W, text) ?: return emptyList()
    val h = extractInt(REGEX_H, text) ?: return emptyList()
    val x = extractInt(REGEX_X, text) ?: return emptyList()
    val y = extractInt(REGEX_Y, text) ?: return emptyList()
    // `pts` is in time base units (microseconds in mpv); `t` is always in seconds.
    val timeSec = extractDouble(REGEX_TIME, text) ?: return emptyList()
    val timestampMs = (timeSec * 1000.0).roundToLong()
    // Reported as a fraction of full scale, e.g. 26/255 -> 0.101961.
    val parsedLimit = extractDouble(REGEX_LIMIT, text)

    val prevLimit = lastCollectedLimit
    if (parsedLimit != null) {
      lastCollectedLimit = parsedLimit
    }
    if (waitingLimitChange &&
      parsedLimit != null &&
      parsedLimit == prevLimit &&
      timestampMs - limitChangedAtMs in 0L until LIMIT_TIMER_MS
    ) {
      return emptyList()
    }
    waitingLimitChange = false

    val prevTs = lastTimestampMs
    lastTimestampMs = timestampMs
    if (prevTs == null) return emptyList()

    val elapsedMs = timestampMs - prevTs
    if (elapsedMs <= 0L) return emptyList()

    val rect = CropRect(w, h, x, y)
    val collected = trustedMap[rect.key] ?: bufferMap[rect.key] ?: buildMeta(
      rect = rect,
      sourceW = source.rect.w,
      sourceH = source.rect.h,
      isSourceOverride = false,
    )
    return processMetadata(collected, timestampMs, elapsedMs, limitFollowsCommands = parsedLimit != null)
  }

  private fun processMetadata(
    collected: CropMeta,
    timestampMs: Long,
    elapsedMs: Long,
    limitFollowsCommands: Boolean,
  ): List<Action> {
    val actions = mutableListOf<Action>()

    if (!bufferMap.containsKey(collected.rect.key)) {
      bufferMap[collected.rect.key] = collected
    }

    if (bufferList.isEmpty() || bufferList.last().meta !== collected) {
      bufferList.add(BufferEntry(collected, elapsedMs))
      bufferRatioCount++
    } else if (lastCollected === collected) {
      bufferList.last().elapsedMs += elapsedMs
    }

    collected.overallTimeMs += elapsedMs
    collected.bufferTimeMs += elapsedMs
    bufferTotalMs += elapsedMs
    if (bufferRatioCount > 0) bufferRatioMs += elapsedMs

    if (!collected.isTrusted && collected.bufferTimeMs > RATIO_TIMER_MS && collected.isLinkedToSource) {
      if (!collected.isTrustedOffsets && collected.isKnownRatio && !candidateOffsets.containsKey(collected.rect.key)) {
        candidateOffsets[collected.rect.key] = collected
      } else if (!collected.isKnownRatio && !candidateOffsets.containsKey(collected.rect.key) &&
        !candidateFallbacks.containsKey(collected.rect.key)
      ) {
        candidateFallbacks[collected.rect.key] = collected
      }
    }

    if (candidateFallbacks.containsKey(collected.rect.key) && collected.bufferTimeMs >= FALLBACK_TIMER_MS) {
      addRatio(collected.rect.w.toDouble() / collected.rect.h.toDouble(), source.rect.w, source.rect.h)
      collected.isKnownRatio = true
      candidateFallbacks.remove(collected.rect.key)
    }

    if (candidateOffsets.containsKey(collected.rect.key) &&
      collected.isKnownRatio &&
      collected.isLinkedToSource &&
      collected.bufferTimeMs >= OFFSET_TIMER_MS
    ) {
      if (!isTrustedOffset(collected.offsetX, trustedOffsetsX)) trustedOffsetsX.add(collected.offsetX)
      if (!isTrustedOffset(collected.offsetY, trustedOffsetsY)) trustedOffsetsY.add(collected.offsetY)
      candidateOffsets.remove(collected.rect.key)
      collected.isTrustedOffsets = true
    }

    val newReady = !collected.isTrusted &&
      collected.isTrustedOffsets &&
      !collected.isInvalid &&
      collected.isLinkedToSource &&
      collected.isKnownRatio &&
      collected.bufferTimeMs >= RATIO_TIMER_MS

    if (newReady) {
      collected.isTrusted = true
      collected.accumulatedTimeMs = collected.bufferTimeMs
      trustedMap[collected.rect.key] = collected
    }

    var current = collected
    var correctedIsBigger = false
    var wasCorrected = false

    // Correction with trusted metadata for fast change in dark/ambiguous scenes.
    if (!current.isInvalid && trustedMap.size > 1 && !current.isTrusted) {
      correctedIsBigger = current.mt < approved.mt ||
        current.mb < approved.mb ||
        current.ml < approved.ml ||
        current.mr < approved.mr

      val margin = detectRound * LINKED_TOLERANCE
      var closest: ClosestCandidate? = null

      for (ref in trustedMap.values) {
        val dMt = current.mt - ref.mt
        val dMb = current.mb - ref.mb
        val dMl = current.ml - ref.ml
        val dMr = current.mr - ref.mr
        val isInside = !(dMt < -margin || dMb < -margin || dMl < -margin || dMr < -margin)
        if (!isInside) continue

        var vsCurrent = 0
        if (dMt > margin || dMt < -margin) vsCurrent++
        if (dMb > margin || dMb < -margin) vsCurrent++
        if (dMl > margin || dMl < -margin) vsCurrent++
        if (dMr > margin || dMr < -margin) vsCurrent++

        var vsApplied = 0
        if (ref.mt != approved.mt) vsApplied++
        if (ref.mb != approved.mb) vsApplied++
        if (ref.ml != approved.ml) vsApplied++
        if (ref.mr != approved.mr) vsApplied++

        val pattern = vsCurrent <= 1 || (vsCurrent == 2 && vsApplied <= 2) || (vsCurrent > 2 && correctedIsBigger)
        if (!pattern) continue

        val totalDiff = abs(dMt) + abs(dMb) + abs(dMl) + abs(dMr)
        val candidate = ClosestCandidate(ref, vsCurrent, vsApplied, totalDiff)
        if (closest == null ||
          candidate.vsCurrent < closest.vsCurrent ||
          (candidate.vsCurrent == closest.vsCurrent && candidate.vsApplied < closest.vsApplied) ||
          (candidate.vsCurrent == closest.vsCurrent && candidate.vsApplied == closest.vsApplied && candidate.totalDiff < closest.totalDiff)
        ) {
          closest = candidate
        }
      }

      if (closest != null) {
        current = closest.meta
        wasCorrected = true
      }
    }

    // Stabilization of odd/unstable trusted crops.
    if (detectRound <= 4 && current.isTrusted) {
      val margin = detectRound * 4
      val appliedInMargin = abs(current.rect.w - approved.rect.w) <= margin &&
        abs(current.rect.h - approved.rect.h) <= margin
      var stabilized: CropMeta? = null

      for (ref in trustedMap.values) {
        val inMargin = abs(current.rect.w - ref.rect.w) <= margin && abs(current.rect.h - ref.rect.h) <= margin
        if (!inMargin || ref === current) continue

        val gtApplied = appliedInMargin && ref !== approved && ref.overallTimeMs > approved.overallTimeMs * 2
        val appliedGt = appliedInMargin && ref === approved && ref.overallTimeMs * 2 > current.overallTimeMs
        val pattern = (!appliedInMargin && ref.overallTimeMs > current.overallTimeMs) || gtApplied || appliedGt

        if (pattern && (stabilized == null || ref.overallTimeMs > stabilized.overallTimeMs)) {
          stabilized = ref
        }
      }
      if (stabilized != null) {
        current = stabilized
      }
    }

    for (ref in trustedMap.values) {
      ref.accumulatedTimeMs = when {
        ref !== current -> 0L
        ref.accumulatedTimeMs < 0L -> elapsedMs
        !newReady -> ref.accumulatedTimeMs + elapsedMs
        else -> ref.accumulatedTimeMs
      }
    }

    val detectSource = current === lastCurrent && (current.isSource || collected.isSource) && limitTarget >= 0
    val confirmation = !current.isSource &&
      current.isTrusted &&
      current.accumulatedTimeMs >= FAST_CHANGE_TIMER_MS &&
      (!wasCorrected || current === lastCurrent)

    if (approved !== current && (confirmation || detectSource)) {
      approved = current
      if (currentLimit < minLimit) {
        minLimit = currentLimit
      }
      actions.add(Action.ApplyCrop(current.rect, current.isSource))
    }

    trimBuffers()

    // Automatic limit adjustment.
    val prevLimit = currentLimit
    if (limitFollowsCommands || timestampMs >= limitTimerMs) {
      limitLastTarget = limitTarget
      when {
        collected.isSource || current.isSource || correctedIsBigger -> {
          limitTarget = 1
          currentLimit = (currentLimit + LIMIT_STEP * LIMIT_UP).coerceAtMost(detectLimit)
        }
        !current.isInvalid && (collected.isTrustedOffsets || collected === lastCollected || current === lastCurrent) -> {
          limitTarget = 0
          if (!current.isTrustedOffsets) currentLimit = detectLimit
        }
        currentLimit > 0 -> {
          limitTarget = -1
          currentLimit = if (minLimit < currentLimit && limitLastTarget == -1) {
            minLimit
          } else {
            (currentLimit - LIMIT_STEP).coerceAtLeast(0)
          }
        }
      }
    }

    lastCurrent = current
    lastCollected = collected

    if (prevLimit != currentLimit) {
      limitTimerMs = timestampMs + LIMIT_TIMER_MS
      waitingLimitChange = true
      limitChangedAtMs = timestampMs
      actions.add(Action.UpdateLimit(currentLimit))
    }

    return actions
  }

  private fun trimBuffers() {
    while (bufferRatioMs > RATIO_TIMER_MS * (1.0 + SEGMENTATION) && bufferRatioCount > 0 && bufferList.isNotEmpty()) {
      val idx = bufferList.size - bufferRatioCount
      if (idx in bufferList.indices) {
        bufferRatioMs -= bufferList[idx].elapsedMs
      }
      bufferRatioCount--
    }

    val bufferTimerMs = when {
      candidateOffsets.isNotEmpty() -> OFFSET_TIMER_MS
      candidateFallbacks.isNotEmpty() -> FALLBACK_TIMER_MS
      else -> RATIO_TIMER_MS
    }

    while (bufferList.isNotEmpty() &&
      (bufferTotalMs > bufferTimerMs * (1.0 + SEGMENTATION) || isProactiveCleanupNeeded())
    ) {
      val entry = bufferList.removeAt(0)
      entry.meta.bufferTimeMs = (entry.meta.bufferTimeMs - entry.elapsedMs).coerceAtLeast(0L)
      if (entry.meta.bufferTimeMs == 0L) {
        bufferMap.remove(entry.meta.rect.key)
        candidateOffsets.remove(entry.meta.rect.key)
        candidateFallbacks.remove(entry.meta.rect.key)
      }
      bufferTotalMs = (bufferTotalMs - entry.elapsedMs).coerceAtLeast(0L)
      if (bufferRatioCount > bufferList.size) {
        bufferRatioCount = bufferList.size
      }
    }
  }

  private fun isProactiveCleanupNeeded(): Boolean {
    if (bufferTotalMs <= RATIO_TIMER_MS * (1.0 + SEGMENTATION)) return false
    if (candidateOffsets.isEmpty() && candidateFallbacks.isEmpty()) return false
    val threshold = bufferTotalMs * REVERSE_SEGMENTATION
    for (ref in candidateOffsets.values) {
      if (ref.bufferTimeMs > threshold) return false
    }
    for (ref in candidateFallbacks.values) {
      if (ref.bufferTimeMs > threshold) return false
    }
    return true
  }

  private fun buildMeta(
    rect: CropRect,
    sourceW: Int,
    sourceH: Int,
    isSourceOverride: Boolean,
  ): CropMeta {
    val offsetX = rect.x - (sourceW - rect.w) / 2.0
    val offsetY = rect.y - (sourceH - rect.h) / 2.0
    val mt = rect.y
    val mb = sourceH - rect.h - rect.y
    val ml = rect.x
    val mr = sourceW - rect.w - rect.x
    val isSource = isSourceOverride || rect == source.rect
    val isInvalid = rect.h <= 0 || rect.w <= 0
    val margin = detectRound * LINKED_TOLERANCE
    val isLinkedToSource = (mt <= margin && mb <= margin) || (ml <= margin && mr <= margin)
    val isKnownRatio = isLinkedToSource && !isInvalid && (knownWidths.contains(rect.w) || knownHeights.contains(rect.h))
    val isTrustedOffsets = isTrustedOffset(offsetX, trustedOffsetsX) && isTrustedOffset(offsetY, trustedOffsetsY)

    return CropMeta(
      rect = rect,
      offsetX = offsetX,
      offsetY = offsetY,
      mt = mt,
      mb = mb,
      ml = ml,
      mr = mr,
      isSource = isSource,
      isInvalid = isInvalid,
      isLinkedToSource = isLinkedToSource,
      isTrustedOffsets = isTrustedOffsets,
      isKnownRatio = isKnownRatio,
    )
  }

  private fun generateRatios(ratios: List<Double>, sourceW: Int, sourceH: Int) {
    for (ratio in ratios) {
      addRatio(ratio, sourceW, sourceH)
    }
  }

  private fun addRatio(ratio: Double, sourceW: Int, sourceH: Int) {
    if (ratio <= 0.0) return
    val targetW = floor(sourceH * ratio).toInt()
    val targetH = floor(sourceW / ratio).toInt()
    addRatioDimension(targetW, sourceW, knownWidths)
    addRatioDimension(targetH, sourceH, knownHeights)
  }

  private fun addRatioDimension(value: Int, maxDim: Int, targetSet: MutableSet<Int>) {
    if (value >= maxDim - LINKED_TOLERANCE) return
    if (value % 2 != 0) {
      targetSet.add(value + 1)
      targetSet.add(value - 1)
      if (RATIO_TOLERANCE > 0) {
        targetSet.add(value + 1 + RATIO_TOLERANCE)
        targetSet.add(value - 1 - RATIO_TOLERANCE)
      }
    } else {
      targetSet.add(value)
      if (RATIO_TOLERANCE > 0) {
        targetSet.add(value + RATIO_TOLERANCE)
        targetSet.add(value - RATIO_TOLERANCE)
      }
    }
  }

  private fun isTrustedOffset(offset: Double, trusted: List<Double>): Boolean =
    trusted.any { abs(offset - it) <= 1.0 }

  private fun extractInt(regex: Regex, text: String): Int? =
    regex.find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()

  private fun extractDouble(regex: Regex, text: String): Double? =
    regex.find(text)?.groupValues?.getOrNull(1)?.toDoubleOrNull()

  companion object {
    const val DEFAULT_DETECT_LIMIT = 26
    const val DEFAULT_DETECT_ROUND = 2
    private const val LINKED_TOLERANCE = 2
    private const val RATIO_TOLERANCE = 2
    private const val FAST_CHANGE_TIMER_MS = 200L
    private const val RATIO_TIMER_MS = 2000L
    private const val OFFSET_TIMER_MS = 20000L
    private const val FALLBACK_TIMER_MS = 40000L
    private const val LIMIT_TIMER_MS = 500L
    private const val LIMIT_STEP = 2
    private const val LIMIT_UP = 2
    private const val SEGMENTATION = 0.5
    private const val REVERSE_SEGMENTATION = 1.0 / (1.0 + SEGMENTATION)

    private val DEFAULT_RATIOS = listOf(
      2.76, 2.55, 24.0 / 9.0, 2.4, 2.39, 2.35, 2.2, 2.1, 2.0,
      1.9, 1.85, 16.0 / 9.0, 5.0 / 3.0, 1.5, 1.43, 4.0 / 3.0, 1.25, 9.0 / 16.0,
    )

    private val REGEX_W = Regex("""\bw:(\d+)""")
    private val REGEX_H = Regex("""\bh:(\d+)""")
    private val REGEX_X = Regex("""\bx:(\d+)""")
    private val REGEX_Y = Regex("""\by:(\d+)""")
    private val REGEX_TIME = Regex("""\bt:(-?\d+(?:\.\d+)?)""")
    private val REGEX_LIMIT = Regex("""\blimit:(\d+(?:\.\d+)?)""")
  }
}
