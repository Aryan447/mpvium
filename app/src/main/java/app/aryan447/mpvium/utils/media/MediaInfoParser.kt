package app.aryan447.mpvium.utils.media

/**
 * High-accuracy media filename parser inspired by kahari-parser (GizmoH2o/kahari-parser).
 *
 * Extracts structured metadata from messy release filenames:
 * - Title (cleaned and normalized)
 * - Season number
 * - Episode number
 * - Episode title
 * - Year
 * - Media type (tv / movie)
 *
 * Handles:
 * - Regular TV series:     Dexter.S01E02.1080p.BluRay.mkv → "Dexter" S01E02
 * - Regular movies:        The.Dark.Knight.2008.1080p.BluRay.mkv → "The Dark Knight" (2008)
 * - Scene release formats: Jujutsu.Kaisen.S02E05.1080p.WEBRip.x265-PSA.mkv → "Jujutsu Kaisen" S02E05
 * - Anime naming:          [SubsPlease] Frieren - 01 (1080p) [ABCD1234].mkv → "Frieren" E01
 * - Japanese seasons:      San no Shou → Season 3
 * - Multi-episode:         S01E01E02 or S01E01-E03 → S01E01
 * - Episode with title:    Breaking.Bad.S05E16.Felina.720p.mkv → "Breaking Bad" S05E16 "Felina"
 * - Cross-format episode:  1x02, EP05, Episode 5, #05 patterns
 */

data class ParsedMediaInfo(
    val title: String,
    val year: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val episodeTitle: String? = null,
    val type: String // "movie" or "tv"
)

object MediaInfoParser {

    // ── Japanese season numbers ──────────────────────────────────────────────────
    private val JAPANESE_NUMBERS = mapOf(
        "ichi" to 1, "ni" to 2, "san" to 3, "yon" to 4, "shi" to 4,
        "go" to 5, "roku" to 6, "nana" to 7, "shichi" to 7,
        "hachi" to 8, "kyuu" to 9, "ku" to 9, "juu" to 10
    )

    // ── Known release groups ─────────────────────────────────────────────────────
    internal val RELEASE_GROUPS = setOf(
        "YTS", "RARBG", "EVO", "iExTV", "FGT", "PSA", "Batch",
        "HorribleSubs", "SubsPlease", "Erai-raws", "ASW", "Judas",
        "EMBER", "GHOSTS", "ION10", "SPARKS", "AMIABLE", "GECKOS",
        "YIFY", "ShAaNiG", "USURY", "STUTTERSHIT", "DDR", "QxR",
        "NTb", "NTG", "CAKES", "FLUX", "MZABI", "EDITH",
        "GalaxyRG", "MkvCage", "Joy", "BonsaiHD", "TrollHD",
        "NOGRP", "Pahe", "Tigole", "PHOCiS", "RUSTED", "DSNP",
        "PECULATE", "SuccessfulCrab", "PLAY", "HONE", "KOGI",
        "DEMAND", "RARBG", "SPARKS", "AMIABLE", "FGT", "ROVERS",
        "Raizel", "Commie", "Coalgirls", "Dame-Desu", "GJM", "MTBB", "Beatrice-Raws", "VCB-Studio"
    )

    // ── Metadata keywords (noise) ────────────────────────────────────────────────
    private val VIDEO_CODECS = setOf(
        "h264", "h265", "x264", "x265", "hevc", "av1", "avc", "mpeg4",
        "divx", "xvid", "vp9", "vp8"
    )

    private val AUDIO_CODECS = setOf(
        "aac", "flac", "mp3", "opus", "ac3", "dts", "eac3", "truehd",
        "atmos", "lpcm", "pcm", "vorbis", "ogg", "ch", "channels", "6ch", "2ch", "8ch"
    )

    private val SOURCE_TAGS = setOf(
        "bluray", "bdrip", "brrip", "dvdrip", "hdrip", "webdl",
        "webrip", "hdtv", "cam", "tc", "hdcam",
        "hdts", "dvdscr", "dvdr", "pdtv", "sdtv", "tvrip", "r5",
        "amzn", "nf", "hulu", "atvp", "pcok", "hmax",
        "crater", "hbo", "stan", "pmtp"
    )

    private val RESOLUTION_TAGS = setOf(
        "480p", "480i", "576p", "576i", "720p", "720i",
        "1080p", "1080i", "2160p", "4k", "8k", "uhd"
    )

    private val SCENE_TAGS = setOf(
        "proper", "repack", "remux", "extended", "unrated", "imax",
        "theatrical", "directors", "internal", "limited",
        "remastered", "uncut", "complete"
    )

    private val LANGUAGE_TAGS = setOf(
        "english", "french", "german", "spanish", "hindi",
        "multi", "dual", "dubbed", "subbed", "engsub", "vostfr",
        "vf", "ita", "jpn", "kor", "chi", "rus", "ara",
        "por", "pol", "tur", "dut", "swe", "nor", "dan", "fin",
        "hun", "cze", "gre", "rom", "heb", "tha", "ind", "vie"
    )

    private val MISC_NOISE = setOf(
        "10bit", "8bit", "hdr", "hdr10", "dolby",
        "vision", "sdr", "bt709", "bt2020", "hlg", "pq",
        "batch", "dvd", "uncensored", "censored",
        "horriblesubs", "subsplease", "audio", "dualaudio", "dual-audio",
        "esub", "esubs", "msub", "msubs"
    )

    private val FILE_EXTENSIONS = setOf(
        "mkv", "mp4", "avi", "mov", "wmv", "flv", "webm", "m4v",
        "mpg", "mpeg", "m2ts", "vob", "ogm", "rmvb",
        "srt", "zip", "rar", "7z"
    )

    // Combine all noise into one set for quick lookup
    private val ALL_NOISE: Set<String> by lazy {
        (VIDEO_CODECS + AUDIO_CODECS + SOURCE_TAGS + RESOLUTION_TAGS +
                SCENE_TAGS + LANGUAGE_TAGS + MISC_NOISE + FILE_EXTENSIONS)
    }

    // ── Regex patterns ───────────────────────────────────────────────────────────

    // Season-Episode: S01E02, S1E2, s01e02, S01 E02 — also captures multi-episode S01E01E02, S01E01-E02, S01E01-02
    private val SEASON_EPISODE_REGEX = Regex(
        """[Ss](\d{1,2})[\s._-]*[Ee](\d{1,4})(?:(?:[\s._-]*[Ee]|\b[Xx]\b|-)\s*(?!480|576|720|1080|2160|\d{3,4}[pPiI]|19\d\d|20\d\d)\d{1,4})*"""
    )

    // Cross-format: 1x02 format — also captures multi-episode 1x01-02, 1x01x02
    private val CROSS_FORMAT_REGEX = Regex(
        """\b(\d{1,2})[xX](\d{1,4})(?:(?:[xX]|-)\s*(?!480|576|720|1080|2160|\d{3,4}[pPiI]|19\d\d|20\d\d)(?:\d{1,2}[xX])?\d{1,4})*\b"""
    )

    // EP marker: EP05, Ep 5, Ep.05, Ep_05 — with word boundary to avoid matching inside words
    private val EP_MARKER_REGEX = Regex("""\b[Ee][Pp][\s._-]*(\d{1,4})\b""")

    // Episode word: Episode 5, Episode.05, EPISODE_05
    private val EPISODE_WORD_REGEX = Regex("""\b[Ee]pisode[\s._-]*(\d{1,4})\b""")

    // Season word: Season 3, Season.3, SEASON_3
    private val SEASON_WORD_REGEX = Regex("""\b[Ss]eason[\s._-]*(\d{1,2})\b""")

    // Standalone zero-padded/multi-digit episode marker without season: E01, E02, E12
    private val STANDALONE_E_REGEX = Regex("""(?:^|[\s._-])[Ee](\d{2,3})\b""")

    // Four-digit year (19xx / 20xx). A movie title can itself contain a
    // year-like number (1917, 2012, Blade Runner 2049), so candidates are
    // filtered and the last plausible release year is chosen below.
    private val YEAR_REGEX = Regex("""\b(19|20)\d{2}\b""")

    // Release years in the future are almost always title numbers (2049),
    // not the year the file was released. Allow a small look-ahead for
    // upcoming titles announced with a year.
    private val MAX_RELEASE_YEAR = java.time.Year.now().value + 2

    // Hash episode: #05
    private val HASH_EPISODE_REGEX = Regex("""#(\d{1,4})""")

    // File size: 700MB, 1.2 GB
    private val FILESIZE_REGEX = Regex("""\b\d+\.?\d*\s*[MmGg][Bb]\b""")

    // Bitrate: 4500kbps
    private val BITRATE_REGEX = Regex("""\b\d+\s*[KkMm]bps\b""")

    // Audio channels: 5.1, 7.1, 2.0 — also DDP5.1, DD5.1, AAC2.0, 5 1
    private val AUDIO_CHANNEL_REGEX = Regex("""\b(?:DDP?|AAC|DD\+?)?[ ._]?([257])[ ._]([01])\b""", RegexOption.IGNORE_CASE)

    // Resolution number: 1080p, 720p
    private val RESOLUTION_NUM_REGEX = Regex("""\b\d{3,4}[pPiI]\b""")

    // Japanese season: San no Shou
    private val JAPANESE_SEASON_REGEX = Regex("""(\w+)\s+no\s+[Ss]hou""", RegexOption.IGNORE_CASE)

    // WEB-DL special pattern (common in scene releases)
    private val WEB_DL_REGEX = Regex("""\bWEB[-.]?DL\b""", RegexOption.IGNORE_CASE)

    // H.264 / H.265 with dot notation
    private val H_CODEC_REGEX = Regex("""\b[Hh]\.?26[45]\b""")

    // DTS-HD MA and similar compound audio tags
    private val COMPOUND_AUDIO_REGEX = Regex("""\b(?:DTS[-.]?HD(?:[-.]?MA)?|TrueHD|DD\+?|DDP)\b""", RegexOption.IGNORE_CASE)

    // Used by parse()/parseWithPath() on every library file: compile once.
    private val SEASON_FOLDER_REGEX = Regex("""\b(?:Season|Series|Specials|S)[\s._-]*(\d{1,2})\b""", RegexOption.IGNORE_CASE)
    private val SHORT_NUMBER_REGEX = Regex("""\d{1,3}""")
    private val LEADING_EPISODE_REGEX = Regex("""^(\d{1,4})\s*[-._]\s*(.+)$""")
    private val GENERIC_LEAF_TITLES = setOf("movie", "video", "film", "sample")
    private val RESOLUTION_EPISODE_NUMBERS = setOf(360, 480, 576, 720, 1080, 2160)

    // cleanRawTitle/finalCleanup run 1-4 times per parsed filename. These used
    // to be compiled inline on every call, including one regex per noise tag
    // and per release group (~200 per call). Same text, flags and order.
    private val PERCENT_BRACKET_REGEX = Regex("""%5B.*?%5D""", RegexOption.IGNORE_CASE)
    private val SQUARE_BRACKET_REGEX = Regex("""\[.*?]""")
    private val ROUND_BRACKET_REGEX = Regex("""\(.*?\)""")
    private val LENTICULAR_BRACKET_REGEX = Regex("""【.*?】""")
    private val FULLWIDTH_PAREN_REGEX = Regex("""（.*?）""")
    private val CURLY_BRACKET_REGEX = Regex("""\{.*?\}""")
    private val FILE_EXTENSION_SUFFIX_REGEX = Regex("""\.(${FILE_EXTENSIONS.joinToString("|")})$""", RegexOption.IGNORE_CASE)
    private val TELEGRAM_LINK_REGEX = Regex("""(?:https?://)?\bt\.me/[A-Za-z0-9_/+]+""", RegexOption.IGNORE_CASE)
    private val CHANNEL_HANDLE_REGEX = Regex("""@[A-Za-z0-9]{2,}""")
    private val DELIMITER_REGEX = Regex("""[._]""")
    private val VERSION_SUFFIX_REGEX = Regex("""\b[Vv]\d+\b""")
    private val TRAILING_DASH_GROUP_REGEX = Regex("""\s*-\s*[A-Z0-9]{2,10}$""")
    private val TRAILING_GROUP_SUFFIX_REGEX = Regex("""\s+-[A-Za-z0-9][A-Za-z0-9._-]{1,29}$""")
    private val CRC32_REGEX = Regex("""\b[A-Fa-f0-9]{8}\b""")
    private val UNMATCHED_BRACKET_REGEX = Regex("""[\[\]\(\)\{\}【】（）]""")
    private val WHITESPACE_RUN_REGEX = Regex("""\s+""")
    private val LEADING_SEPARATORS_REGEX = Regex("""^[\s\-_.\)\]\}]+""")
    private val TRAILING_SEPARATORS_REGEX = Regex("""[\s\-_.\(\[\{]+$""")
    private val TRAILING_DASH_REGEX = Regex("""\s*-\s*$""")
    private val JAPANESE_SEASON_PHRASE_REGEX = Regex("""\w+\s+no\s+[Ss]hou""", RegexOption.IGNORE_CASE)
    private val SEASON_LABEL_REGEX = Regex("""\b[Ss]eason\s*\d+\b""")
    private val BARE_YEAR_REGEX = Regex("""^(?:19|20)\d{2}$""")
    private val BARE_NUMBER_REGEX = Regex("""^(\d{1,3})$""")
    private val DASH_EPISODE_REGEX = Regex("""[\s_]+-[\s_]+(\d{1,4})(?:[vV]\d+)?(?:\s*-\s*\d{1,4})?(?:[\s_]*-(?:[\s_]*(.+))?)?""")
    private val DASH_TITLE_BOUNDARY_REGEX = Regex("""[\s_]+-[\s_]+\d{1,4}""")

    // Pre-built "\btag\b" patterns, kept in the sets' iteration order. Each is
    // only run when the title contains its tag (ignoring case): a regex hit
    // implies that substring, so skipping the others cannot change the result.
    private val NOISE_TAG_PATTERNS: List<Pair<String, Regex>> by lazy {
        ALL_NOISE.map { tag -> tag to Regex("""\b${Regex.escape(tag)}\b""", RegexOption.IGNORE_CASE) }
    }
    private val RELEASE_GROUP_PATTERNS: List<Pair<String, Regex>> by lazy {
        RELEASE_GROUPS.map { group -> group to Regex("""\b${Regex.escape(group)}\b""", RegexOption.IGNORE_CASE) }
    }

    // ── Main parse function ──────────────────────────────────────────────────────

    fun parse(fileName: String): ParsedMediaInfo {
        if (fileName.isBlank()) {
            return ParsedMediaInfo(title = "", type = "movie")
        }

        // If a path was passed (contains '/' or '\'), decompose into folders and filename
        if (fileName.contains('/') || fileName.contains('\\')) {
            val normalized = fileName.replace('\\', '/')
            val segments = normalized.split('/').filter { it.isNotBlank() }
            if (segments.size > 1) {
                val leafFile = segments.last()
                val parentFolder = segments[segments.size - 2]
                val grandParentFolder = if (segments.size > 2) segments[segments.size - 3] else null

                val leafParsed = parse(leafFile)

                val seasonMatch = SEASON_FOLDER_REGEX.find(parentFolder)
                val folderSeason = seasonMatch?.groupValues?.getOrNull(1)?.toIntOrNull()

                val showFolder = if (folderSeason != null && grandParentFolder != null) grandParentFolder else parentFolder

                val isGenericOrEmptyTitle = leafParsed.title.isBlank() ||
                        leafParsed.title.lowercase(java.util.Locale.ROOT) in GENERIC_LEAF_TITLES ||
                        leafParsed.title.matches(SHORT_NUMBER_REGEX)

                if (isGenericOrEmptyTitle) {
                    val folderParsed = parse(showFolder)
                    val effectiveTitle = folderParsed.title.ifBlank { showFolder }
                    val effectiveYear = leafParsed.year ?: folderParsed.year
                    val effectiveSeason = folderSeason ?: leafParsed.season ?: folderParsed.season
                    val isTv = leafParsed.type == "tv" || folderSeason != null || effectiveSeason != null || leafParsed.episode != null

                    return leafParsed.copy(
                        title = effectiveTitle,
                        year = effectiveYear,
                        season = if (isTv) (effectiveSeason ?: 1) else null,
                        type = if (isTv) "tv" else "movie"
                    )
                } else if (folderSeason != null && (leafParsed.type == "tv" || leafParsed.episode != null)) {
                    return leafParsed.copy(
                        season = folderSeason
                    )
                }
            }
        }

        // Step 1: Extract S01E02 / 1x02 patterns before any modification
        val seMatch = SEASON_EPISODE_REGEX.find(fileName)
        val crossMatch = CROSS_FORMAT_REGEX.find(fileName)
        val epWordMatch = EPISODE_WORD_REGEX.find(fileName)
        val seasonWordMatch = SEASON_WORD_REGEX.find(fileName)
        val epMarkerMatch = EP_MARKER_REGEX.find(fileName)
        val standaloneEMatch = STANDALONE_E_REGEX.find(fileName)

        var season: Int? = null
        var episode: Int? = null

        // Priority 1: S01E02 format (handles regular TV like Dexter.S01E02 and anime alike)
        if (seMatch != null) {
            season = seMatch.groupValues[1].toIntOrNull()
            episode = seMatch.groupValues[2].toIntOrNull()
        }
        // Priority 2: 1x02 format
        else if (crossMatch != null) {
            season = crossMatch.groupValues[1].toIntOrNull()
            episode = crossMatch.groupValues[2].toIntOrNull()
        }
        // Priority 3: "Episode 5" format
        else if (epWordMatch != null) {
            episode = epWordMatch.groupValues[1].toIntOrNull()
        }
        // Priority 4: EP05 format
        else if (epMarkerMatch != null) {
            episode = epMarkerMatch.groupValues[1].toIntOrNull()
        }
        // Priority 5: Standalone E02 format
        else if (standaloneEMatch != null) {
            episode = standaloneEMatch.groupValues[1].toIntOrNull()
        }

        // Season from "Season X" format (e.g., "Attack on Titan Season 3 Episode 12")
        if (season == null && seasonWordMatch != null) {
            season = seasonWordMatch.groupValues[1].toIntOrNull()
        }

        // Step 2: Extract year (from original filename)
        // Be careful not to grab episode numbers as years — skip if year is part of S01E2020 etc.
        val yearMatch = findYear(
            fileName, seMatch, crossMatch, epWordMatch, seasonWordMatch, epMarkerMatch, standaloneEMatch
        )
        val year = yearMatch?.value

        // Step 3: Japanese season detection
        if (season == null) {
            season = extractJapaneseSeason(fileName)
        }

        // Step 4: Determine the title boundary
        // For S01E02 / 1x02 / Episode X patterns: title is everything before the marker
        // For movies: title is everything before the year
        val titleBoundary = findTitleBoundary(
            fileName, seMatch, crossMatch, epWordMatch,
            seasonWordMatch, epMarkerMatch, standaloneEMatch, yearMatch
        )

        // Step 5: Extract and clean the title
        var cleanTitle = if (titleBoundary != null && titleBoundary > 0) {
            val prefix = fileName.substring(0, titleBoundary)
            cleanRawTitle(prefix, yearToRemove = year)
        } else {
            cleanRawTitle(stripBracketsAndExtension(fileName), yearToRemove = year)
        }

        // Step 6: Attempt to extract episode title (text after episode marker)
        // e.g., "Breaking.Bad.S05E16.Felina.720p.mkv" → episodeTitle = "Felina"
        var episodeTitle: String? = null
        val episodeEndIndex = getEpisodeEndIndex(seMatch, crossMatch, epWordMatch, epMarkerMatch, standaloneEMatch)
        if (episodeEndIndex != null && episodeEndIndex < fileName.length) {
            val afterEpisode = fileName.substring(episodeEndIndex)
            val candidateEpTitle = cleanRawTitle(afterEpisode, yearToRemove = year)
            if (candidateEpTitle.isNotBlank() && candidateEpTitle != cleanTitle) {
                episodeTitle = candidateEpTitle
            }
        }

        // Step 7: Try to detect dash-separated episode for anime-style naming
        // Pattern: "Title - 08" or "Title - 08 - Episode Name"
        if (episode == null) {
            val dashEpResult = detectDashEpisode(fileName, yearMatch)
            if (dashEpResult != null) {
                episode = dashEpResult.first
                if (season == null) season = 1
                if (dashEpResult.second != null) {
                    val candidate = cleanRawTitle(dashEpResult.second!!, yearToRemove = year)
                    if (candidate.isNotBlank() && candidate != cleanTitle) {
                        episodeTitle = candidate
                    }
                }
                // Recalculate the title as the part before the dash-episode
                val dashTitleResult = detectDashTitleBoundary(fileName)
                if (dashTitleResult != null && dashTitleResult.isNotBlank()) {
                    val candidateTitle = cleanRawTitle(dashTitleResult, yearToRemove = year)
                    if (candidateTitle.isNotBlank()) {
                        cleanTitle = candidateTitle
                    }
                }
            }
        }

        // Step 7b: Detect anime episode numbering without dash separator
        // Examples: [Raizel]Blue_Exorcist_11(1080p_Dual_Audio_FLAC)_(C4329D88), [SubsPlease] Bleach 366 (1080p), Title_01.mkv
        if (episode == null) {
            val animeEpResult = detectAnimeEpisode(fileName, yearMatch)
            if (animeEpResult != null) {
                episode = animeEpResult.first
                if (season == null) season = 1
                if (animeEpResult.second != null) {
                    val candidate = cleanRawTitle(animeEpResult.second!!, yearToRemove = year)
                    if (candidate.isNotBlank() && candidate != cleanTitle) {
                        episodeTitle = candidate
                    }
                }
                val candidateTitle = cleanRawTitle(animeEpResult.third, yearToRemove = year)
                if (candidateTitle.isNotBlank()) {
                    cleanTitle = candidateTitle
                }
            }
        }

        // Step 7c: Leading episode pattern (e.g. "01 - Title.mkv" or "01.mkv")
        if (episode == null) {
            val stripped = stripBracketsAndExtension(fileName).trim()
            val leadingMatch = LEADING_EPISODE_REGEX.find(stripped)
            if (leadingMatch != null) {
                val ep = leadingMatch.groupValues[1].toIntOrNull()
                if (ep != null && ep !in RESOLUTION_EPISODE_NUMBERS && ep !in 1900..2100 && ep < 2000) {
                    episode = ep
                    if (season == null) season = 1
                    val epTitle = cleanRawTitle(leadingMatch.groupValues[2], yearToRemove = year)
                    if (epTitle.isNotBlank()) {
                        episodeTitle = epTitle
                    }
                    cleanTitle = ""
                }
            } else {
                val bareNumMatch = BARE_NUMBER_REGEX.find(stripped)
                if (bareNumMatch != null) {
                    val ep = bareNumMatch.groupValues[1].toIntOrNull()
                    if (ep != null) {
                        episode = ep
                        if (season == null) season = 1
                        cleanTitle = ""
                    }
                }
            }
        }

        // Step 8: Default season to 1 if episode is found but no season
        if (episode != null && season == null) {
            season = 1
        }

        // Step 9: Remove Japanese season phrase from title if season was extracted
        if (season != null) {
            cleanTitle = cleanTitle
                .replace(JAPANESE_SEASON_PHRASE_REGEX, "")
                .replace(WHITESPACE_RUN_REGEX, " ")
                .trim()
        }

        // Step 10: Remove "Season X" from the title if season was already extracted
        if (season != null) {
            cleanTitle = cleanTitle
                .replace(SEASON_LABEL_REGEX, "")
                .replace(WHITESPACE_RUN_REGEX, " ")
                .trim()
        }

        // Step 11: Final cleanup
        cleanTitle = finalCleanup(cleanTitle)

        // Never return a bare year as title
        var finalYear = year
        if (cleanTitle.matches(BARE_YEAR_REGEX)) {
            if (finalYear == null || finalYear == cleanTitle) {
                finalYear = cleanTitle
                cleanTitle = ""
            }
        }

        // Step 12: Determine type
        val type = when {
            season != null || episode != null -> "tv"
            else -> "movie"
        }

        return ParsedMediaInfo(
            title = cleanTitle,
            year = finalYear,
            season = season,
            episode = episode,
            episodeTitle = episodeTitle,
            type = type
        )
    }

    // ── Helper: Find year without matching inside episode patterns ────────────────

    private fun findYear(
        fileName: String,
        seMatch: MatchResult?,
        crossMatch: MatchResult?,
        epWordMatch: MatchResult?,
        seasonWordMatch: MatchResult?,
        epMarkerMatch: MatchResult?,
        standaloneEMatch: MatchResult?
    ): MatchResult? {
        val markerStart = listOfNotNull(
            seMatch?.range?.first,
            crossMatch?.range?.first,
            epWordMatch?.range?.first,
            epMarkerMatch?.range?.first,
            standaloneEMatch?.range?.first,
            seasonWordMatch?.range?.first
        ).minOrNull()

        // Filter out years that overlap episode markers and years that are
        // implausible as release years (e.g. "2049" in Blade Runner 2049).
        val excludeRanges = listOfNotNull(
            seMatch?.range,
            crossMatch?.range,
            epWordMatch?.range,
            epMarkerMatch?.range,
            standaloneEMatch?.range,
            seasonWordMatch?.range
        )
        val candidates = YEAR_REGEX.findAll(fileName)
            .filter { match ->
                val overlapsMarker = excludeRanges.any {
                    match.range.first in it || match.range.last in it
                }
                val value = match.value.toIntOrNull() ?: return@filter false
                !overlapsMarker && value <= MAX_RELEASE_YEAR
            }
            .toList()
        if (candidates.isEmpty()) return null

        // If any candidate is enclosed in parentheses/brackets (e.g. "(2019)" or "[2019]"),
        // that is explicitly the release year rather than a title number (e.g. 1917, 2012, 2049).
        val parenthesised = candidates.filter { match ->
            val start = match.range.first
            val end = match.range.last
            (start > 0 && (fileName[start - 1] == '(' || fileName[start - 1] == '[' || fileName[start - 1] == '【')) &&
            (end + 1 < fileName.length && (fileName[end + 1] == ')' || fileName[end + 1] == ']' || fileName[end + 1] == '】'))
        }
        if (parenthesised.isNotEmpty()) {
            val beforeMarker = markerStart?.let { marker ->
                parenthesised.filter { it.range.first < marker }
            }.orEmpty()
            return (beforeMarker.ifEmpty { parenthesised }).last()
        }

        // The release year follows the title, so when several year-like
        // numbers exist ("1917.2019", "Blade.Runner.2049.2017") the last one
        // is the release year and earlier ones belong to the title.
        // For TV files, only consider years before the episode marker so an
        // episode air year after S01E01 cannot win.
        val beforeMarker = markerStart?.let { marker ->
            candidates.filter { it.range.first < marker }
        }.orEmpty()
        return (beforeMarker.ifEmpty { candidates }).last()
    }

    // ── Helper: Detect "Title - 08 - Episode Name" anime pattern ─────────────────

    private fun detectDashEpisode(fileName: String, yearMatch: MatchResult? = null): Pair<Int, String?>? {
        // Match: " - 08 - " or " - 08." or " - 08 (" or "_-_08" or multi-ep " - 01-02" or " - 01v2"
        val match = DASH_EPISODE_REGEX.find(fileName) ?: return null
        val rawEp = match.groupValues[1]
        val ep = rawEp.toIntOrNull() ?: return null

        // Guard: don't match resolution/year-like numbers
        if (ep in RESOLUTION_EPISODE_NUMBERS) return null
        if (ep in 1900..2100) return null
        if (ep > 1999) return null

        // Guard: if year is present and dash number is before the year,
        // keep real movies safe (e.g. "District - 9 (2009)" or "Movie - 2 (2020)")
        // unless it has a leading zero ("Show - 01 (2020)") or an episode title.
        if (yearMatch != null && match.range.first < yearMatch.range.first) {
            val hasLeadingZero = rawEp.length > 1 && rawEp.startsWith("0")
            val hasEpTitle = match.groupValues.getOrNull(2)?.isNotBlank() == true
            if (!hasLeadingZero && !hasEpTitle) {
                return null
            }
        }

        val epTitle = match.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() }
        return ep to epTitle
    }

    private fun detectDashTitleBoundary(fileName: String): String? {
        val match = DASH_TITLE_BOUNDARY_REGEX.find(fileName) ?: return null
        return if (match.range.first > 0) fileName.substring(0, match.range.first) else null
    }

    // ── Helper: Detect anime episode numbering without a dash separator ─────────

    private val LEADING_BRACKET_GROUP_REGEX = Regex("""^\s*(?:\[[^]]+]|【[^】]+】|\([^)]+\))\s*""")
    private val ANIME_EPISODE_TRAILING_METADATA_REGEX = Regex(
        """^[\s_]*(?:[\[\(\{【（]|(?:\d{3,4}[pPiI]|[48][kK]|bluray|bdrip|webrip|web-dl|x264|x265|hevc|flac|aac|dual|multi)\b)""",
        RegexOption.IGNORE_CASE
    )
    private val ANIME_EPISODE_REGEX by lazy {
        Regex(
            """[\s_]+(\d{1,4})(?:[vV]\d+)?(?:\s*-\s*\d{1,4})?(?:[\s_]*-(?:[\s_]*(.+?))?)?(?=[\s_]*[\[\(\{【（]|[\s_]+(?:\d{3,4}[pPiI]|[48][kK]|bluray|bdrip|webrip|web-dl|x264|x265|hevc|flac|aac|dual|multi)\b|[\s_]*(?:\.(?:${FILE_EXTENSIONS.joinToString("|")})|$))""",
            RegexOption.IGNORE_CASE
        )
    }

    private fun detectAnimeEpisode(fileName: String, yearMatch: MatchResult? = null): Triple<Int, String?, String>? {
        val matches = ANIME_EPISODE_REGEX.findAll(fileName).toList()
        if (matches.isEmpty()) return null

        for (match in matches.reversed()) {
            val rawEp = match.groupValues[1]
            val ep = rawEp.toIntOrNull() ?: continue

            // Guard: don't match resolution or release year-like numbers
            if (ep in RESOLUTION_EPISODE_NUMBERS) continue
            if (ep in 1900..2100 || ep > 1999) continue

            val hasLeadingGroup = LEADING_BRACKET_GROUP_REGEX.containsMatchIn(fileName)
            val hasLeadingZero = rawEp.length > 1 && rawEp.startsWith("0")
            val epTitle = match.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() }

            if (yearMatch != null) {
                if (ep.toString() == yearMatch.value) continue
                if (match.range.first < yearMatch.range.first) {
                    if (!hasLeadingZero && !hasLeadingGroup && epTitle == null) continue
                }
            }

            val afterEp = fileName.substring(match.range.last + 1)
            val hasMetadataAfter = ANIME_EPISODE_TRAILING_METADATA_REGEX.containsMatchIn(afterEp)
            // Guard: numbers without leading brackets or leading zeros must have at least 2 digits
            // and trailing metadata (or an explicit episode title) to avoid misclassifying movie sequels
            // like "Avatar 2 1080p" or "Iron Man 2" as TV series episodes (issue #226).
            if (!hasLeadingGroup && !hasLeadingZero && (rawEp.length < 2 || !hasMetadataAfter) && epTitle == null) {
                continue
            }

            val titlePrefix = fileName.substring(0, match.range.first)
            return Triple(ep, epTitle, titlePrefix)
        }
        return null
    }

    // ── Helper: Japanese season extraction ───────────────────────────────────────

    private fun extractJapaneseSeason(text: String): Int? {
        val match = JAPANESE_SEASON_REGEX.find(text) ?: return null
        val word = match.groupValues[1].lowercase()
        return JAPANESE_NUMBERS[word]
    }

    // ── Helper: Find title boundary ──────────────────────────────────────────────

    private fun findTitleBoundary(
        fileName: String,
        seMatch: MatchResult?,
        crossMatch: MatchResult?,
        epWordMatch: MatchResult?,
        seasonWordMatch: MatchResult?,
        epMarkerMatch: MatchResult?,
        standaloneEMatch: MatchResult?,
        yearMatch: MatchResult?
    ): Int? {
        // For TV shows: title ends at the earliest season/episode marker
        // For movies: title ends at the year
        val candidates = mutableListOf<Int>()

        // Episode/season markers (highest priority for boundary)
        seMatch?.range?.first?.let { candidates.add(it) }
        crossMatch?.range?.first?.let { candidates.add(it) }
        epWordMatch?.range?.first?.let { candidates.add(it) }
        epMarkerMatch?.range?.first?.let { candidates.add(it) }
        standaloneEMatch?.range?.first?.let { candidates.add(it) }

        // If season word comes before episode word, use season as boundary
        seasonWordMatch?.range?.first?.let { seasonStart ->
            // Only use season as boundary if no earlier episode marker exists
            if (candidates.isEmpty() || seasonStart < (candidates.minOrNull() ?: Int.MAX_VALUE)) {
                candidates.add(seasonStart)
            }
        }

        // Year as boundary — only if no episode/season markers found,
        // or if year comes after the title but before metadata
        if (candidates.isEmpty() && yearMatch != null) {
            val start = yearMatch.range.first
            val adjustedStart = if (start > 0 && (fileName[start - 1] == '(' || fileName[start - 1] == '[' || fileName[start - 1] == '【')) {
                start - 1
            } else {
                start
            }
            candidates.add(adjustedStart)
        }

        return candidates.minOrNull()
    }

    // ── Helper: Get end index of episode marker ──────────────────────────────────

    private fun getEpisodeEndIndex(
        seMatch: MatchResult?,
        crossMatch: MatchResult?,
        epWordMatch: MatchResult?,
        epMarkerMatch: MatchResult?,
        standaloneEMatch: MatchResult?
    ): Int? {
        // Pick the one that was actually used for episode detection (highest priority first)
        return when {
            seMatch != null -> seMatch.range.last + 1
            crossMatch != null -> crossMatch.range.last + 1
            epWordMatch != null -> epWordMatch.range.last + 1
            epMarkerMatch != null -> epMarkerMatch.range.last + 1
            standaloneEMatch != null -> standaloneEMatch.range.last + 1
            else -> null
        }
    }

    // ── Helper: Strip brackets and extension ─────────────────────────────────────

    private fun stripBracketsAndExtension(text: String): String {
        return text
            .replace(PERCENT_BRACKET_REGEX, " ")
            .replace(SQUARE_BRACKET_REGEX, " ")
            .replace(ROUND_BRACKET_REGEX, " ")
            .replace(LENTICULAR_BRACKET_REGEX, " ")
            .replace(FULLWIDTH_PAREN_REGEX, " ")
            .replace(CURLY_BRACKET_REGEX, " ")
            .replace(FILE_EXTENSION_SUFFIX_REGEX, "")
    }

    // ── Helper: Clean raw title string ───────────────────────────────────────────

    private fun cleanRawTitle(raw: String, yearToRemove: String? = null): String {
        var title = raw
            // Remove Telegram links and @channel handles (stop at underscores/dots/spaces so underscore-delimited titles stay intact)
            .replace(TELEGRAM_LINK_REGEX, " ")
            .replace(CHANNEL_HANDLE_REGEX, " ")
            // Remove brackets and their content
            .replace(PERCENT_BRACKET_REGEX, " ")
            .replace(SQUARE_BRACKET_REGEX, " ")
            .replace(ROUND_BRACKET_REGEX, " ")
            .replace(LENTICULAR_BRACKET_REGEX, " ")
            .replace(FULLWIDTH_PAREN_REGEX, " ")
            .replace(CURLY_BRACKET_REGEX, " ")
            // Remove file extension
            .replace(FILE_EXTENSION_SUFFIX_REGEX, "")
            // Remove audio channel patterns (5.1, 7.1, DDP5.1, DD5.1) before delimiter replacement
            .replace(AUDIO_CHANNEL_REGEX, " ")
            // Remove compound audio tags (DTS-HD MA, TrueHD, DD+, DDP)
            .replace(COMPOUND_AUDIO_REGEX, " ")
            // Remove H.264 / H.265 with dot
            .replace(H_CODEC_REGEX, " ")
            // Remove WEB-DL pattern
            .replace(WEB_DL_REGEX, " ")
            // Replace delimiters (dots & underscores → spaces, preserve hyphens for now)
            .replace(DELIMITER_REGEX, " ")
            // Remove version suffixes (v2, v3, etc.)
            .replace(VERSION_SUFFIX_REGEX, " ")
            // Remove file size patterns (700MB, 1.2 GB)
            .replace(FILESIZE_REGEX, " ")
            // Remove bitrate patterns (4500kbps)
            .replace(BITRATE_REGEX, " ")
            // Remove audio channel patterns again if spaced (5 1, 7 1)
            .replace(AUDIO_CHANNEL_REGEX, " ")

        // Remove only the detected release year. Other year-like numbers are
        // part of the title (1917, 2012, Blade Runner 2049).
        if (yearToRemove != null) {
            title = title.replace(
                Regex("""\b${Regex.escape(yearToRemove)}\b"""),
                " "
            )
        }

        // Remove all noise tags (with word boundaries)
        for ((tag, pattern) in NOISE_TAG_PATTERNS) {
            if (title.contains(tag, ignoreCase = true)) title = title.replace(pattern, " ")
        }

        // Remove S01E02 patterns from title
        title = title.replace(SEASON_EPISODE_REGEX, " ")

        // Remove cross-format episode patterns (1x02)
        title = title.replace(CROSS_FORMAT_REGEX, " ")

        // Remove EP marker patterns
        title = title.replace(EP_MARKER_REGEX, " ")

        // Remove standalone E02 patterns
        title = title.replace(STANDALONE_E_REGEX, " ")

        // Remove episode word patterns
        title = title.replace(EPISODE_WORD_REGEX, " ")

        // Remove season word patterns
        title = title.replace(SEASON_WORD_REGEX, " ")

        // Remove release groups
        for ((group, pattern) in RELEASE_GROUP_PATTERNS) {
            if (title.contains(group, ignoreCase = true)) title = title.replace(pattern, " ")
        }

        // Remove trailing group after dash (e.g., "-PSA", "-DEMAND")
        title = title.replace(TRAILING_DASH_GROUP_REGEX, " ")

        // Remove a lowercase/underscored release-group suffix left behind after
        // metadata removal (e.g. "...[x265]-edge2020.mkv" -> "... -edge2020").
        title = title.replace(TRAILING_GROUP_SUFFIX_REGEX, " ")
        // Remove CRC32 hashes (8-char hex)
        title = title.replace(CRC32_REGEX, " ")

        // Remove standalone resolution numbers (1080p, 720p)
        title = title.replace(RESOLUTION_NUM_REGEX, " ")

        // Remove hash episode markers
        title = title.replace(HASH_EPISODE_REGEX, " ")

        // Final cleanup
        return finalCleanup(title)
    }

    // ── Helper: Final cleanup ────────────────────────────────────────────────────

    private fun finalCleanup(title: String): String {
        return title
            // Drop unmatched brackets left behind by partial bracket removal
            .replace(UNMATCHED_BRACKET_REGEX, " ")
            // Collapse multiple spaces
            .replace(WHITESPACE_RUN_REGEX, " ")
            // Remove leading/trailing separators, whitespace, and unmatched brackets
            .replace(LEADING_SEPARATORS_REGEX, "")
            .replace(TRAILING_SEPARATORS_REGEX, "")
            // Remove trailing dash left over from group removal
            .replace(TRAILING_DASH_REGEX, "")
            .trim()
    }
}
