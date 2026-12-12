package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.SpeedMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bein_live_prefs")

data class UserPreferences(
  val favoriteIds: Set<String> = emptySet(),
  val lastChannelId: String? = null,
  val speedMode: SpeedMode = SpeedMode.TURBO,
  val preferredMaxHeight: Int? = null,
  val customPlaylistRaw: String? = null,
)

class ChannelPreferencesRepository(private val context: Context) {

  private object Keys {
    val FAVORITE_IDS = stringSetPreferencesKey("favorite_ids")
    val LAST_CHANNEL_ID = stringPreferencesKey("last_channel_id")
    val SPEED_MODE = stringPreferencesKey("speed_mode")
    val PREFERRED_MAX_HEIGHT = intPreferencesKey("preferred_max_height")
    val CUSTOM_PLAYLIST_RAW = stringPreferencesKey("custom_playlist_raw")
  }

  val preferences: Flow<UserPreferences> =
    context.dataStore.data.map { prefs ->
      val speedName = prefs[Keys.SPEED_MODE] ?: SpeedMode.TURBO.name
      val speed = runCatching { SpeedMode.valueOf(speedName) }.getOrDefault(SpeedMode.TURBO)
      val maxHeight = prefs[Keys.PREFERRED_MAX_HEIGHT]?.takeIf { it > 0 }
      UserPreferences(
        favoriteIds = prefs[Keys.FAVORITE_IDS] ?: emptySet(),
        lastChannelId = prefs[Keys.LAST_CHANNEL_ID],
        speedMode = speed,
        preferredMaxHeight = maxHeight,
        customPlaylistRaw = prefs[Keys.CUSTOM_PLAYLIST_RAW],
      )
    }

  suspend fun toggleFavorite(channelId: String) {
    context.dataStore.edit { prefs ->
      val current = prefs[Keys.FAVORITE_IDS] ?: emptySet()
      prefs[Keys.FAVORITE_IDS] =
        if (channelId in current) current - channelId else current + channelId
    }
  }

  suspend fun setLastChannelId(channelId: String) {
    context.dataStore.edit { prefs -> prefs[Keys.LAST_CHANNEL_ID] = channelId }
  }

  suspend fun setSpeedMode(mode: SpeedMode) {
    context.dataStore.edit { prefs -> prefs[Keys.SPEED_MODE] = mode.name }
  }

  suspend fun setPreferredMaxHeight(maxHeight: Int?) {
    context.dataStore.edit { prefs ->
      if (maxHeight == null) {
        prefs.remove(Keys.PREFERRED_MAX_HEIGHT)
      } else {
        prefs[Keys.PREFERRED_MAX_HEIGHT] = maxHeight
      }
    }
  }

  suspend fun saveCustomPlaylist(rawContent: String?) {
    context.dataStore.edit { prefs ->
      if (rawContent.isNullOrBlank()) {
        prefs.remove(Keys.CUSTOM_PLAYLIST_RAW)
      } else {
        prefs[Keys.CUSTOM_PLAYLIST_RAW] = rawContent
      }
    }
  }
}
