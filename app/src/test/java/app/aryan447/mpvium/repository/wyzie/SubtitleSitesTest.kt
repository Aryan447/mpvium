package app.aryan447.mpvium.repository.wyzie

import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleSitesTest {
  private val client = OkHttpClient()
  private val json = Json { ignoreUnknownKeys = true }

  @Test
  fun `site language codes map to ISO and back`() {
    assertEquals("pt", SubtitleSiteLanguages.fromFlag("br"))
    assertEquals("el", SubtitleSiteLanguages.fromFlag("gr"))
    assertEquals("uk", SubtitleSiteLanguages.fromFlag("ua"))
    assertEquals("zh", SubtitleSiteLanguages.fromFlag("cn"))
    assertEquals("cs", SubtitleSiteLanguages.fromFlag("cz"))
    assertEquals("pt", SubtitleSiteLanguages.fromFlag("pt-BR"))
    assertEquals("he", SubtitleSiteLanguages.fromFlag("iw"))
    assertEquals("el", SubtitleSiteLanguages.fromName("greek"))
    assertEquals("Greek", SubtitleSiteLanguages.displayName("el"))
    assertEquals("Unknown", SubtitleSiteLanguages.displayName(null))
    // Tvsubtitles labels Danish with the country code, not the language code.
    assertEquals("da", SubtitleSiteLanguages.fromFlag("dk"))
    // MySubs returns Filipino as `fil`, which must match the app's `tl`.
    assertEquals("tl", SubtitleSiteLanguages.fromLanguageCode("fil"))
    assertEquals("tl", SubtitleSiteLanguages.fromLanguageCode("tgl"))
    assertEquals("pt", SubtitleSiteLanguages.fromLanguageCode("pt-BR"))
  }

  @Test
  fun `subtitlecat fallback only accepts the requested episode`() {
    val provider = SubtitleCatProvider(client)

    assertTrue(
      provider.matchesEpisode(
        SubtitleCatProvider.SubtitleCatRelease("subs/1/Show.S05E01.720p.html", "Show S05E01 720p"),
        5,
        1,
      ),
    )
    assertTrue(
      provider.matchesEpisode(
        SubtitleCatProvider.SubtitleCatRelease("subs/2/Show.5x01.html", "Show 5x01"),
        5,
        1,
      ),
    )
    assertEquals(
      false,
      provider.matchesEpisode(
        SubtitleCatProvider.SubtitleCatRelease("subs/3/Show.S05E02.html", "Show S05E02"),
        5,
        1,
      ),
    )
    assertEquals(
      false,
      provider.matchesEpisode(
        SubtitleCatProvider.SubtitleCatRelease("subs/4/Show.S04E01.html", "Show S04E01"),
        5,
        1,
      ),
    )
    // Episode 1 must not accept episode 10 or 010.
    assertEquals(
      false,
      provider.matchesEpisode(
        SubtitleCatProvider.SubtitleCatRelease("subs/5/Show.S05E010.html", "Show S05E010"),
        5,
        1,
      ),
    )
    assertEquals(
      false,
      provider.matchesEpisode(
        SubtitleCatProvider.SubtitleCatRelease("subs/6/Show.5x010.html", "Show 5x010"),
        5,
        1,
      ),
    )
  }

  @Test
  fun `subtitlecat search results keep the newest page per release id`() {
    val html = """
      <tr>
        <td><a href="subs/639/Inception%20%2810%29.html">Inception (10)</a> (translated from English)</td>
      </tr>
      <tr>
        <td><a href="subs/639/Inception%20%2810%29%20%2B%20nickarad.eng.html">Inception (10) + nickarad.eng</a> (translated from English)</td>
      </tr>
      <tr>
        <td><a href="subs/1604/Inception.2010.html">Inception.2010</a> (translated from English)</td>
      </tr>
    """.trimIndent()

    val releases = SubtitleCatProvider(client).parseSearchResults(html)

    assertEquals(2, releases.size)
    assertEquals("Inception (10)", releases[0].title)
    assertEquals("subs/1604/Inception.2010.html", releases[1].path)
  }

  @Test
  fun `subtitlecat release page only offers languages that can be downloaded`() {
    val html = """
      <div class="sub-single">
        <span><img src="/assets/flags/nl.png" alt="nl" class="flag"></span>
        <span>Dutch</span>
        <span><a id="download_nl" onclick="log_download(1);" href="/subs/1559/Inception-en-nl.srt" class="green-link">Download</a></span>
      </div>
      <div class="sub-single">
        <span><img src="/assets/flags/dk.png" alt="da" class="flag"></span>
        <span>Danish</span>
        <span><button id="da" onclick="translate_from_server_folder('da')">Translate</button></span>
      </div>
      <div class="sub-single">
        <span><img src="/assets/flags/es.png" alt="es-419" class="flag"></span>
        <span>Spanish (Latin America)</span>
        <span><a id="download_es" href="/subs/1478/Inception-en-es-419.srt" class="green-link">Download</a></span>
      </div>
    """.trimIndent()

    val subtitles = SubtitleCatProvider(client).parseReleasePage(html, "Inception.2010.1080p")

    assertEquals(2, subtitles.size)
    assertEquals("nl", subtitles[0].language)
    assertEquals("Dutch", subtitles[0].display)
    assertEquals("subtitlecat:///subs/1559/Inception-en-nl.srt", subtitles[0].url)
    assertEquals("Inception.2010.1080p", subtitles[0].release)
    assertEquals("es", subtitles[1].language)
    assertEquals("srt", subtitles[1].format)
  }

  @Test
  fun `moviesubtitles picks the movie whose year matches`() {
    val provider = MovieSubtitlesProvider(client)
    val candidates = provider.parseSearchResults(
      """
        <a href="/movie-5012.html">Inception (2010)</a>
        <a href="/movie-9001.html">Inception (2014)</a>
      """.trimIndent(),
    )

    assertEquals("5012", provider.pickMovie(candidates, "inception", "2010")?.id)
    assertEquals("9001", provider.pickMovie(candidates, "Inception", "2014")?.id)
    assertEquals("5012", provider.pickMovie(candidates, "Inception", null)?.id)
    assertNull(provider.pickMovie(candidates, "Interstellar", null))
  }

  @Test
  fun `moviesubtitles movie page reads flag rip and release`() {
    val html = """
      <tr><td><a href="/subtitle-108914.html" title="Download greek subtitles"><div class="subtitle">
      <div><img src="images/flags/gr.gif" width="18" height="12" alt="gr" border=0 hspace=4><b>Inception 2010 greek subtitles (720p.BlueRay.NeZu)</b></div>
      <td width=45% valign="top" title="Rip"><nobr>720p.BlueRay</nobr></td>
      <td width=45% valign="top" title="release">NeZu</td>
      <td width=25% valign="top" title="downloaded">15</td>
      </div></a></td></tr>
    """.trimIndent()

    val subtitles = MovieSubtitlesProvider(client)
      .parseMoviePage(html, "Inception", "2010")

    assertEquals(1, subtitles.size)
    val subtitle = subtitles.single()
    assertEquals("moviesubtitles://108914", subtitle.url)
    assertEquals("el", subtitle.language)
    assertEquals("Greek", subtitle.display)
    assertEquals("Inception.2010.720p.BlueRay.NeZu", subtitle.release)
    assertEquals("NeZu", subtitle.origin)
    assertEquals(15, subtitle.downloadCount)
    assertEquals("Moviesubtitles.org", subtitle.source)
  }

  @Test
  fun `tvsubtitles keeps subtitle links and skips localized episode pages`() {
    val html = """
      <tr align="middle" bgcolor="#ffffff">
      <td>5x01</td>
      <td align=left style="padding: 0 4px;"><a href="episode-39971.html"><b>Live Free or Die</b></a></td>
      <td>12</td>
      <td><nobr><a href="episode-39971-en.html"><img src="images/flags/en.gif" width="18" height="12" alt="en" border=0></a>&nbsp;<a href="subtitle-225159.html"><img src="images/flags/es.gif" width="18" height="12" alt="es" border=0></a>&nbsp;<a href="subtitle-224139.html"><img src="images/flags/fr.gif" width="18" height="12" alt="fr" border=0></a>&nbsp;<a href="episode-39971-pt.html"><img src="images/flags/pt.gif" width="18" height="12" alt="pt" border=0></a></nobr></td>
      </tr>
      <tr align="middle" bgcolor="#ffffff">
      <td></td>
      <td align=left style="padding: 0 4px;"><a href="episode-133-5.html"><b>All episodes</b></a></td>
      <td>14</td>
      <td><nobr><a href="subtitle-133-5-en.html"><img src="images/flags/en.gif" width="18" height="12" alt="en" border=0></a></nobr></td>
      </tr>
    """.trimIndent()

    val provider = TvSubtitlesProvider(client)
    val subtitles = provider.parseSeasonPage(html, "Breaking Bad", 5, 1)

    assertEquals(2, subtitles.size)
    assertEquals("tvsubtitles://225159?season=5&episode=1", subtitles[0].url)
    assertEquals("es", subtitles[0].language)
    assertEquals("Breaking Bad S05E01", subtitles[0].release)
    assertEquals("Breaking Bad S05E01 Live Free or Die", subtitles[0].fileName)
    assertEquals("fr", subtitles[1].language)

    val otherEpisode = provider.parseSeasonPage(html, "Breaking Bad", 5, 2)
    assertTrue(otherEpisode.isEmpty())
  }

  @Test
  fun `tvsubtitles rebuilds the archive path from the redirect script`() {
    val html = """
      <center><br /><br /><br /><div id="linkPlace"><b>Wait: <span id="timeNumer">0</span> sec ...</b></div></center>
      <script type="text/javascript" language="JavaScript">
      var timerFIG = 1;
      var timer = setInterval("startTimer()",1000);
      function startTimer()
      {
        if(timerFIG !== 1) {
           timerFIG--;
        } else {
          var s1= 'fil';
          var s2= 'es/B';
          var s3= 're';
          var s4= 'aking Bad_5x01_HDTV.FQM.en(2).zip';
          clearInterval(timer);
          document.location = s1+s2+s3+s4;
        }
      }
      </script>
    """.trimIndent()

    assertEquals(
      "https://www.tvsubtitles.net/files/Breaking%20Bad_5x01_HDTV.FQM.en(2).zip",
      TvSubtitlesProvider(client).parseDownloadTarget(html),
    )
    assertNull(TvSubtitlesProvider(client).parseDownloadTarget("<html>nope</html>"))
  }

  @Test
  fun `tvsubtitles strips the years from show names and prefers exact matches`() {
    val provider = TvSubtitlesProvider(client)
    val shows = provider.parseSearchResults(
      """
        <a href="/tvshow-351.html">Men Behaving Badly (1992-1998)</a>
        <a href="/tvshow-133.html">Breaking Bad (2008-2013)</a>
        <a href="/tvshow-900.html">Breaking In (2011-2012)</a>
      """.trimIndent(),
    )

    assertEquals("Breaking Bad", shows[1].name)
    assertEquals("133", provider.pickShow(shows, "breaking bad")?.id)
    assertEquals("900", provider.pickShow(shows, "breaking in")?.id)
    assertNull(provider.pickShow(shows, "the wire"))
  }

  @Test
  fun `tvsubtitles prefers the show whose start year matches`() {
    val provider = TvSubtitlesProvider(client)
    val shows = provider.parseSearchResults(
      """
        <a href="/tvshow-1.html">Battlestar Galactica (1978-1979)</a>
        <a href="/tvshow-2.html">Battlestar Galactica (2004-2009)</a>
      """.trimIndent(),
    )

    assertEquals("2", provider.pickShow(shows, "Battlestar Galactica", "2004")?.id)
    assertEquals("1", provider.pickShow(shows, "Battlestar Galactica", "1978")?.id)
    assertEquals("1", provider.pickShow(shows, "Battlestar Galactica")?.id)
  }

  @Test
  fun `mysubs picks a movie and keeps its direct srt link`() {
    val provider = MySubsProvider(client, json)
    val titles = listOf(
      MySubsTitleData(slug = "inception-2010", name = "Inception", year = 2010, type = "movie"),
      MySubsTitleData(slug = "inception-2014", name = "Inception", year = 2014, type = "tv-series"),
    )

    assertEquals("inception-2010", provider.pickTitle(titles, "Inception", null, "2010")?.slug)
    assertEquals("inception-2014", provider.pickTitle(titles, "Inception", 1, null)?.slug)

    val entry = MySubsEntry(
      id = 10977,
      language = MySubsLanguage(code = "pt-BR", name = "Portuguese (Brazil)"),
      file = MySubsFile(name = "2026/05/7089/inception.en.10977.srt", format = "srt"),
      urls = MySubsUrls(srt = "https://mysubs.org/s/10977.srt"),
      downloadCount = 26,
    )
    val subtitle = provider.mapEntry(entry, titles.first())

    assertEquals("https://mysubs.org/s/10977.srt", subtitle?.url)
    assertEquals("pt", subtitle?.language)
    assertEquals("Inception 2010", subtitle?.release)
    assertEquals("MySubs", subtitle?.source)
    assertEquals(26, subtitle?.downloadCount)
  }

  @Test
  fun `mysubs derives the format from the url and rejects foreign hosts`() {
    val provider = MySubsProvider(client, json)
    val title = MySubsTitleData(slug = "inception-2010", name = "Inception", year = 2010, type = "movie")

    val vtt = provider.mapEntry(
      MySubsEntry(
        id = 7,
        language = MySubsLanguage("en", "English"),
        urls = MySubsUrls(vtt = "https://mysubs.org/s/7.vtt"),
      ),
      title,
    )
    assertEquals("vtt", vtt?.format)

    val foreign = provider.mapEntry(
      MySubsEntry(
        id = 8,
        language = MySubsLanguage("en", "English"),
        urls = MySubsUrls(srt = "http://127.0.0.1:8080/x.srt"),
      ),
      title,
    )
    assertNull(foreign)

    val filipino = provider.mapEntry(
      MySubsEntry(
        id = 9,
        language = MySubsLanguage("fil", "Filipino"),
        urls = MySubsUrls(srt = "https://mysubs.org/s/9.srt"),
      ),
      title,
    )
    assertEquals("tl", filipino?.language)
  }

  @Test
  fun `mysubs refuses a title of the opposite media type`() {
    val provider = MySubsProvider(client, json)
    val movies = listOf(
      MySubsTitleData(slug = "inception-2010", name = "Inception", year = 2010, type = "movie"),
    )
    assertNull(provider.pickTitle(movies, "Inception", season = 1, year = null))

    val shows = listOf(
      MySubsTitleData(slug = "inception-series", name = "Inception", year = 2020, type = "tv-series"),
    )
    assertNull(provider.pickTitle(shows, "Inception", season = null, year = null))
  }

  @Test
  fun `private download targets are rejected`() {
    assertTrue(SubtitleSiteText.isPrivateHost("127.0.0.1"))
    assertTrue(SubtitleSiteText.isPrivateHost("10.1.2.3"))
    assertTrue(SubtitleSiteText.isPrivateHost("192.168.1.5"))
    assertTrue(SubtitleSiteText.isPrivateHost("169.254.169.254"))
    assertTrue(SubtitleSiteText.isPrivateHost("localhost"))
    assertTrue(SubtitleSiteText.isPrivateHost("::1"))
    assertEquals(false, SubtitleSiteText.isPrivateHost("mysubs.org"))
    assertEquals(false, SubtitleSiteText.isPrivateHost("example.com"))
  }

  @Test
  fun `site handles are routed to their provider only`() {
    val sites = SubtitleSites(client, json)

    assertTrue(sites.handles("subtitlecat:///subs/1414/Inception-en-en.srt"))
    assertTrue(sites.handles("moviesubtitles://108914"))
    assertTrue(sites.handles("tvsubtitles://223782?season=5&episode=1"))
    assertTrue(sites.handles("https://mysubs.org/s/10977.srt"))
    assertEquals(false, sites.handles("https://example.com/a.srt"))
  }
}
