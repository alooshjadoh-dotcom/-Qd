package com.example.model

enum class ChannelBrand {
  BEIN_SPORTS,
  PREMIER_SPORTS,
  GENERIC_SPORT,
}

data class Channel(
  val id: String,
  val name: String,
  val streamUrl: String,
  val groupTitle: String = "Sport",
  val logoUrl: String? = null,
  val channelNumber: Int? = null,
  val brand: ChannelBrand = ChannelBrand.GENERIC_SPORT,
  val qualityBadge: String = "FHD",
)
