package com.example.data

import android.content.Context
import android.net.Uri
import com.example.model.Channel
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class ChannelRepository(
  private val context: Context,
  private val httpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .followRedirects(true)
      .build(),
) {

  suspend fun loadBundledChannels(): List<Channel> =
    withContext(Dispatchers.IO) {
      val content = context.assets.open("bein_10.m3u").bufferedReader().use { it.readText() }
      M3uParser.parse(content)
    }

  suspend fun loadFromRaw(rawContent: String): List<Channel> =
    withContext(Dispatchers.Default) { M3uParser.parse(rawContent) }

  suspend fun fetchPlaylistFromUrl(url: String): Result<Pair<String, List<Channel>>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val request =
          Request.Builder()
            .url(url.trim())
            .header("User-Agent", "Mozilla/5.0 (Android) beINLive/1.0")
            .build()
        httpClient.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            error("تعذر تحميل القائمة (HTTP ${response.code})")
          }
          val body = response.body?.string().orEmpty()
          val parsed = M3uParser.parse(body)
          if (parsed.isEmpty()) {
            error("الملف لا يحتوي على روابط قنوات صالحة")
          }
          body to parsed
        }
      }
    }

  suspend fun readPlaylistFromUri(uri: Uri): Result<Pair<String, List<Channel>>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val body =
          context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("تعذر فتح الملف المحدد")
        val parsed = M3uParser.parse(body)
        if (parsed.isEmpty()) {
          error("الملف لا يحتوي على روابط قنوات صالحة")
        }
        body to parsed
      }
    }
}
