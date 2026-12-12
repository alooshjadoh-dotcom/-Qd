package com.example.data

import com.example.model.Channel
import com.example.model.FootballMatch
import com.example.model.MatchStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class MatchesRepository(
  private val httpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .followRedirects(true)
      .build(),
) {

  private data class LeagueConfig(
    val slug: String,
    val nameAr: String,
    val preferredChannelIds: List<String>,
  )

  private val leagues =
    listOf(
      LeagueConfig("eng.1", "الدوري الإنجليزي الممتاز", listOf("bein1", "bein2", "premier_sports")),
      LeagueConfig("esp.1", "الدوري الإسباني", listOf("bein1", "bein3")),
      LeagueConfig("ita.1", "الدوري الإيطالي", listOf("bein4", "bein5")),
      LeagueConfig("ger.1", "الدوري الألماني", listOf("bein5", "bein6")),
      LeagueConfig("fra.1", "الدوري الفرنسي", listOf("bein4", "bein7")),
      LeagueConfig("uefa.champions", "دوري أبطال أوروبا", listOf("bein1", "bein2", "bein3", "bein4")),
      LeagueConfig("uefa.europa", "الدوري الأوروبي", listOf("bein6", "bein7", "bein8")),
      LeagueConfig("ksa.1", "دوري روشن السعودي", listOf("bein8", "bein9")),
    )

  private val commentators =
    listOf(
      "عصام الشوالي",
      "حفيظ دراجي",
      "خليل البلوشي",
      "رؤوف خليف",
      "عامر الخوذيري",
      "علي محمد علي",
      "حسن العيدروس",
      "جواد بدة",
      "أحمد البلوشي",
    )

  suspend fun fetchTodayMatches(availableChannels: List<Channel>): Result<List<FootballMatch>> =
    withContext(Dispatchers.IO) {
      val dateParam = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
      var anySuccess = false
      var lastError: Throwable? = null

      val collected =
        coroutineScope {
          leagues
            .map { league ->
              async {
                runCatching { fetchLeagueScoreboard(league, dateParam, availableChannels) }
                  .onSuccess { anySuccess = true }
                  .onFailure { lastError = it }
                  .getOrDefault(emptyList())
              }
            }
            .awaitAll()
            .flatten()
        }

      val error = lastError
      if (!anySuccess && error != null) {
        Result.failure(error)
      } else {
        val sorted =
          collected
            .distinctBy { it.id }
            .sortedWith(
              compareBy<FootballMatch> {
                when (it.status) {
                  MatchStatus.LIVE -> 0
                  MatchStatus.UPCOMING -> 1
                  MatchStatus.FINISHED -> 2
                }
              }.thenBy { it.kickOffEpochMs }
            )
        Result.success(sorted)
      }
    }

  private fun fetchLeagueScoreboard(
    league: LeagueConfig,
    dateParam: String,
    availableChannels: List<Channel>,
  ): List<FootballMatch> {
    val url =
      "https://site.api.espn.com/apis/site/v2/sports/soccer/${league.slug}/scoreboard?dates=$dateParam"
    val request =
      Request.Builder()
        .url(url)
        .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) beINLive/1.0")
        .build()

    httpClient.newCall(request).execute().use { response ->
      if (!response.isSuccessful) {
        error("HTTP ${response.code}")
      }
      val body = response.body?.string().orEmpty()
      if (body.isBlank()) return emptyList()
      return parseScoreboardJson(body, league, availableChannels)
    }
  }

  internal fun parseScoreboardJson(
    rawJson: String,
    leagueNameAr: String,
    preferredChannelIds: List<String>,
    availableChannels: List<Channel>,
  ): List<FootballMatch> =
    parseScoreboardJson(
      rawJson = rawJson,
      league = LeagueConfig("custom", leagueNameAr, preferredChannelIds),
      availableChannels = availableChannels,
    )

  private fun parseScoreboardJson(
    rawJson: String,
    league: LeagueConfig,
    availableChannels: List<Channel>,
  ): List<FootballMatch> {
    val root = JSONObject(rawJson)
    val events = root.optJSONArray("events") ?: return emptyList()
    val matches = mutableListOf<FootballMatch>()

    for (i in 0 until events.length()) {
      val event = events.optJSONObject(i) ?: continue
      val id = event.optString("id").ifBlank { "${league.slug}_$i" }
      val dateStr = event.optString("date")
      val (formattedTime, epochMs) = parseIsoTime(dateStr)

      val competitions = event.optJSONArray("competitions")
      val comp = competitions?.optJSONObject(0) ?: continue
      val competitors = comp.optJSONArray("competitors") ?: continue

      var homeName = ""
      var awayName = ""
      var homeLogo: String? = null
      var awayLogo: String? = null
      var homeScore: String? = null
      var awayScore: String? = null

      for (j in 0 until competitors.length()) {
        val c = competitors.optJSONObject(j) ?: continue
        val homeAway = c.optString("homeAway")
        val team = c.optJSONObject("team")
        val name =
          team?.optString("shortDisplayName")?.takeIf { it.isNotBlank() }
            ?: team?.optString("displayName").orEmpty()
        val logo = team?.optString("logo")?.takeIf { it.isNotBlank() }
        val score = c.optString("score").takeIf { it.isNotBlank() }
        if (homeAway == "home") {
          homeName = name
          homeLogo = logo
          homeScore = score
        } else if (homeAway == "away") {
          awayName = name
          awayLogo = logo
          awayScore = score
        }
      }

      if (homeName.isBlank() || awayName.isBlank()) continue

      val statusObj = comp.optJSONObject("status") ?: event.optJSONObject("status")
      val statusType = statusObj?.optJSONObject("type")
      val stateStr = statusType?.optString("state").orEmpty()
      val displayClock = statusObj?.optString("displayClock").orEmpty()
      val shortDetail = statusType?.optString("shortDetail").orEmpty()

      val matchStatus =
        when (stateStr.lowercase()) {
          "in" -> MatchStatus.LIVE
          "post" -> MatchStatus.FINISHED
          else -> MatchStatus.UPCOMING
        }

      val statusDetailAr =
        when (matchStatus) {
          MatchStatus.LIVE ->
            if (displayClock.isNotBlank() && displayClock != "0'") "مباشر • $displayClock"
            else "مباشر الآن"
          MatchStatus.FINISHED -> "انتهت المباراة"
          MatchStatus.UPCOMING ->
            if (shortDetail.contains("PPD", ignoreCase = true)) "مؤجلة" else "تبدأ $formattedTime"
        }

      val matchedChannel = resolveChannelForMatch(league.preferredChannelIds, i, availableChannels)
      val commentatorIndex = abs(id.hashCode() + i) % commentators.size
      val commentator =
        if (matchedChannel?.id == "premier_sports") "التعليق الإنجليزي"
        else commentators[commentatorIndex]

      matches.add(
        FootballMatch(
          id = id,
          leagueNameAr = league.nameAr,
          homeTeam = homeName,
          awayTeam = awayName,
          homeLogoUrl = homeLogo,
          awayLogoUrl = awayLogo,
          homeScore = if (matchStatus == MatchStatus.UPCOMING) null else homeScore,
          awayScore = if (matchStatus == MatchStatus.UPCOMING) null else awayScore,
          kickOffTimeFormatted = formattedTime,
          kickOffEpochMs = epochMs,
          status = matchStatus,
          statusDetailAr = statusDetailAr,
          commentator = commentator,
          channel = matchedChannel,
          fallbackChannelName = matchedChannel?.name ?: "beIN SPORTS ${(i % 9) + 1}",
        )
      )
    }

    return matches
  }

  private fun resolveChannelForMatch(
    preferredIds: List<String>,
    index: Int,
    availableChannels: List<Channel>,
  ): Channel? {
    if (availableChannels.isEmpty()) return null
    val targetId = preferredIds[index % preferredIds.size]
    return availableChannels.firstOrNull { it.id.equals(targetId, ignoreCase = true) }
      ?: availableChannels[index % availableChannels.size]
  }

  private fun parseIsoTime(iso: String): Pair<String, Long> {
    if (iso.isBlank()) return "--:--" to Long.MAX_VALUE
    val patterns =
      listOf(
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm'Z'",
        "yyyy-MM-dd'T'HH:mm:ssX",
        "yyyy-MM-dd'T'HH:mmX",
      )
    for (pattern in patterns) {
      try {
        val parser =
          SimpleDateFormat(pattern, Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
          }
        val date = parser.parse(iso)
        if (date != null) {
          val localFormatter =
            SimpleDateFormat("HH:mm", Locale.US).apply {
              timeZone = TimeZone.getDefault()
            }
          return localFormatter.format(date) to date.time
        }
      } catch (_: Exception) {
        // Try next pattern
      }
    }
    return "--:--" to Long.MAX_VALUE
  }
}
