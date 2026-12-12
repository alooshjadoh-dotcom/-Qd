package com.example.data

import com.example.model.Channel
import com.example.model.ChannelBrand

object M3uParser {
  private val attrRegex = Regex("""([a-zA-Z0-9_-]+)\s*=\s*"([^"]*)"""")
  private val numberRegex = Regex("""(\d+)""")

  fun parse(content: String): List<Channel> {
    val lines = content.replace("\r\n", "\n").replace("\r", "\n").lines()
    val channels = mutableListOf<Channel>()

    var pendingMeta: ExtInfMeta? = null
    for (rawLine in lines) {
      val line = rawLine.trim()
      if (line.isEmpty() || line.startsWith("#EXTM3U")) continue

      if (line.startsWith("#EXTINF:", ignoreCase = true)) {
        pendingMeta = parseExtInf(line)
      } else if (line.startsWith("#")) {
        // Ignore #EXTVLCOPT or other comments while preserving pendingMeta
        continue
      } else if (line.startsWith("http://", ignoreCase = true) ||
        line.startsWith("https://", ignoreCase = true)
      ) {
        val meta = pendingMeta
        val displayName =
          meta?.displayName?.takeIf { it.isNotBlank() }
            ?: meta?.tvgName?.takeIf { it.isNotBlank() }
            ?: "قناة ${channels.size + 1}"
        val id =
          meta?.tvgId?.takeIf { it.isNotBlank() }
            ?: "ch_${channels.size + 1}_${displayName.lowercase().replace(Regex("[^a-z0-9]"), "_")}"
        val brand = detectBrand(id, displayName)
        val number = extractChannelNumber(id, displayName, brand)
        val qualityBadge =
          when {
            line.contains("4k", ignoreCase = true) || line.contains("uhd", ignoreCase = true) ->
              "4K"
            line.contains("fhd", ignoreCase = true) || displayName.contains("fhd", ignoreCase = true) ->
              "FHD"
            else -> "HD"
          }

        channels.add(
          Channel(
            id = id,
            name = displayName,
            streamUrl = line,
            groupTitle = meta?.groupTitle?.takeIf { it.isNotBlank() } ?: "Sport",
            logoUrl = meta?.tvgLogo?.takeIf { it.isNotBlank() },
            channelNumber = number,
            brand = brand,
            qualityBadge = qualityBadge,
          )
        )
        pendingMeta = null
      }
    }
    return channels
  }

  private fun parseExtInf(line: String): ExtInfMeta {
    val commaIndex = line.lastIndexOf(',')
    val headerPart = if (commaIndex >= 0) line.substring(0, commaIndex) else line
    val displayName = if (commaIndex >= 0) line.substring(commaIndex + 1).trim() else ""

    val attrs = mutableMapOf<String, String>()
    for (match in attrRegex.findAll(headerPart)) {
      val key = match.groupValues[1].lowercase()
      val value = match.groupValues[2].trim()
      attrs[key] = value
    }

    return ExtInfMeta(
      tvgId = attrs["tvg-id"],
      tvgName = attrs["tvg-name"],
      tvgLogo = attrs["tvg-logo"],
      groupTitle = attrs["group-title"],
      displayName = displayName,
    )
  }

  private fun detectBrand(id: String, name: String): ChannelBrand {
    val combined = "$id $name".lowercase()
    return when {
      combined.contains("bein") -> ChannelBrand.BEIN_SPORTS
      combined.contains("premier") -> ChannelBrand.PREMIER_SPORTS
      else -> ChannelBrand.GENERIC_SPORT
    }
  }

  private fun extractChannelNumber(id: String, name: String, brand: ChannelBrand): Int? {
    if (brand == ChannelBrand.BEIN_SPORTS) {
      val match = numberRegex.find(name) ?: numberRegex.find(id)
      return match?.groupValues?.getOrNull(1)?.toIntOrNull()
    }
    return numberRegex.find(name)?.groupValues?.getOrNull(1)?.toIntOrNull()
  }

  private data class ExtInfMeta(
    val tvgId: String?,
    val tvgName: String?,
    val tvgLogo: String?,
    val groupTitle: String?,
    val displayName: String,
  )
}
