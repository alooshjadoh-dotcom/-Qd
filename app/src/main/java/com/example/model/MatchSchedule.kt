package com.example.model

enum class MatchStatus(val labelAr: String) {
  LIVE("مباشر الآن"),
  UPCOMING("لم تبدأ"),
  FINISHED("انتهت"),
}

data class FootballMatch(
  val id: String,
  val leagueNameAr: String,
  val homeTeam: String,
  val awayTeam: String,
  val homeLogoUrl: String?,
  val awayLogoUrl: String?,
  val homeScore: String?,
  val awayScore: String?,
  val kickOffTimeFormatted: String,
  val kickOffEpochMs: Long,
  val status: MatchStatus,
  val statusDetailAr: String,
  val commentator: String,
  val channel: Channel?,
  val fallbackChannelName: String,
)
