package com.example.model

import java.net.URI

data class StreamServer(
  val id: String,
  val labelAr: String,
  val shortTag: String,
  val url: String,
  val descriptionAr: String,
  val isPrimary: Boolean = false,
)

enum class ServerHealthStatus {
  UNKNOWN,
  CHECKING,
  ONLINE,
  SLOW,
  OFFLINE,
}

data class ServerProbeResult(
  val status: ServerHealthStatus = ServerHealthStatus.UNKNOWN,
  val latencyMs: Long? = null,
)

object StreamServerBuilder {
  private val edgeRegex = Regex("""^(edge\d+)(\.cdn\.omxx\.net)$""", RegexOption.IGNORE_CASE)

  fun buildServersForChannel(channel: Channel): List<StreamServer> {
    val primaryUrl = channel.streamUrl.trim()
    val host = runCatching { URI(primaryUrl).host }.getOrNull().orEmpty()
    val servers = mutableListOf<StreamServer>()

    val edgeMatch = edgeRegex.find(host)
    if (edgeMatch != null) {
      val currentEdge = edgeMatch.groupValues[1].lowercase()
      val suffix = edgeMatch.groupValues[2]

      servers.add(
        StreamServer(
          id = "srv_primary_$currentEdge",
          labelAr = "السيرفر الرئيسي (${currentEdge.uppercase()})",
          shortTag = currentEdge.uppercase(),
          url = primaryUrl,
          descriptionAr = "المصدر الأساسي فائق السرعة للقناة",
          isPrimary = true,
        )
      )

      val backupEdges = listOf("edge01", "edge02", "edge03").filter { it != currentEdge }
      backupEdges.forEachIndexed { index, edge ->
        val altUrl = primaryUrl.replaceFirst("$currentEdge$suffix", "$edge$suffix", ignoreCase = true)
        servers.add(
          StreamServer(
            id = "srv_backup_$edge",
            labelAr = "سيرفر احتياطي ${index + 1} (${edge.uppercase()})",
            shortTag = edge.uppercase(),
            url = altUrl,
            descriptionAr = "خادم بديل لتفادي الضغط أو التقطيع",
            isPrimary = false,
          )
        )
      }
    } else {
      servers.add(
        StreamServer(
          id = "srv_primary",
          labelAr = "السيرفر الرئيسي",
          shortTag = "S1",
          url = primaryUrl,
          descriptionAr = "المصدر الأساسي للبث المباشر",
          isPrimary = true,
        )
      )
      if (primaryUrl.startsWith("http://", ignoreCase = true)) {
        servers.add(
          StreamServer(
            id = "srv_https_mirror",
            labelAr = "سيرفر آمن بديل (HTTPS)",
            shortTag = "S2",
            url = primaryUrl.replaceFirst("http://", "https://", ignoreCase = true),
            descriptionAr = "مسار بديل مشفر لاستقرار الاتصال",
            isPrimary = false,
          )
        )
      }
    }

    return servers
  }
}
