package com.example

import com.example.data.M3uParser
import com.example.model.ChannelBrand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class M3uParserTest {
  private val sampleBeinM3u =
    """
    #EXTM3U

    #EXTINF:-1 tvg-id="premier_sports" tvg-name="Premier Sports" group-title="Sport",Premier Sports
    http://edge01.cdn.omxx.net/live/en/uk/unit/premier_sports/tracks-v1a1/mono.ts.m3u8

    #EXTINF:-1 tvg-id="bein1" tvg-name="beIN SPORTS 1" group-title="Sport",beIN SPORTS 1
    http://edge02.cdn.omxx.net/live/ar/qa/bein/bein_sports_fhd/tracks-v1a1/mono.ts.m3u8

    #EXTINF:-1 tvg-id="bein9" tvg-name="beIN SPORTS 9" group-title="Sport",beIN SPORTS 9
    http://edge02.cdn.omxx.net/live/ar/qa/bein/bein_sport_9_fhd/tracks-v1a1/mono.ts.m3u8
    """
      .trimIndent()

  @Test
  fun parse_extractsChannelsBrandsAndNumbers() {
    val channels = M3uParser.parse(sampleBeinM3u)
    assertEquals(3, channels.size)

    assertEquals("premier_sports", channels[0].id)
    assertEquals("Premier Sports", channels[0].name)
    assertEquals(ChannelBrand.PREMIER_SPORTS, channels[0].brand)
    assertNull(channels[0].channelNumber)

    assertEquals("bein1", channels[1].id)
    assertEquals("beIN SPORTS 1", channels[1].name)
    assertEquals(ChannelBrand.BEIN_SPORTS, channels[1].brand)
    assertEquals(1, channels[1].channelNumber)
    assertEquals("FHD", channels[1].qualityBadge)

    assertEquals("bein9", channels[2].id)
    assertEquals("beIN SPORTS 9", channels[2].name)
    assertEquals(9, channels[2].channelNumber)
  }
}
