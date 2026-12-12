package com.example

import com.example.model.Channel
import com.example.model.ChannelBrand
import com.example.model.StreamServerBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleAndServerTest {
  @Test
  fun streamServerBuilder_generatesPrimaryAndBackupEdges() {
    val channel =
      Channel(
        id = "bein1",
        name = "beIN SPORTS 1",
        streamUrl = "http://edge02.cdn.omxx.net/live/ar/qa/bein/bein_sports_fhd/tracks-v1a1/mono.ts.m3u8",
        brand = ChannelBrand.BEIN_SPORTS,
        channelNumber = 1,
      )
    val servers = StreamServerBuilder.buildServersForChannel(channel)
    assertEquals(3, servers.size)
    assertTrue(servers[0].isPrimary)
    assertEquals(channel.streamUrl, servers[0].url)
    assertTrue(servers.any { it.url.contains("edge01.cdn.omxx.net") })
    assertTrue(servers.any { it.url.contains("edge03.cdn.omxx.net") })
  }

  @Test
  fun streamServerBuilder_addsHttpsFallbackForNonEdgeUrls() {
    val channel =
      Channel(
        id = "custom_tv",
        name = "Custom Sport",
        streamUrl = "http://stream.example.com/live/ch1.m3u8",
        brand = ChannelBrand.GENERIC_SPORT,
      )
    val servers = StreamServerBuilder.buildServersForChannel(channel)
    assertEquals(2, servers.size)
    assertEquals("http://stream.example.com/live/ch1.m3u8", servers[0].url)
    assertEquals("https://stream.example.com/live/ch1.m3u8", servers[1].url)
  }
}
