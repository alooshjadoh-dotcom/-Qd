package com.example.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultLivePlaybackSpeedControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import com.example.model.Channel
import com.example.model.DefaultPresetCaps
import com.example.model.QualityOption
import com.example.model.ServerHealthStatus
import com.example.model.ServerProbeResult
import com.example.model.SpeedMode
import com.example.model.StreamServer
import com.example.model.StreamServerBuilder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request

data class PlayerUiState(
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val isMuted: Boolean = false,
  val isLive: Boolean = true,
  val liveOffsetMs: Long = 0L,
  val videoWidth: Int = 0,
  val videoHeight: Int = 0,
  val activeBitrateBps: Int = 0,
  val estimatedBandwidthMbps: Float = 0f,
  val availableQualities: List<QualityOption> = listOf(QualityOption.Auto) + DefaultPresetCaps,
  val selectedQuality: QualityOption = QualityOption.Auto,
  val availableServers: List<StreamServer> = emptyList(),
  val activeServer: StreamServer? = null,
  val serverProbes: Map<String, ServerProbeResult> = emptyMap(),
  val errorMessage: String? = null,
) {
  val activeResolutionLabel: String
    get() =
      when {
        videoHeight >= 2160 -> "4K"
        videoHeight >= 1080 -> "1080p FHD"
        videoHeight >= 720 -> "720p HD"
        videoHeight >= 480 -> "480p SD"
        videoHeight > 0 -> "${videoHeight}p"
        else -> selectedQuality.badge
      }

  val recommendedQualityId: String
    get() {
      val mbps = estimatedBandwidthMbps
      if (mbps <= 0f) return QualityOption.Auto.id
      val candidates = availableQualities.filter { it.id != QualityOption.Auto.id }
      val bestFit =
        candidates
          .filter { it.minRecommendedMbps <= mbps }
          .maxByOrNull { it.minRecommendedMbps }
      return bestFit?.id ?: candidates.minByOrNull { it.minRecommendedMbps }?.id ?: QualityOption.Auto.id
    }

  val speedTierSummaryAr: String
    get() {
      val mbps = estimatedBandwidthMbps
      if (mbps <= 0f) return "تقدير السرعة قيد القياس..."
      val formatted = String.format("%.1f Mbps", mbps)
      val tier =
        when {
          mbps >= 6.0f -> "ممتاز لـ FHD 1080p"
          mbps >= 2.5f -> "مناسب لـ HD 720p"
          mbps >= 1.0f -> "مناسب لـ SD 480p"
          else -> "ضعيف — يفضل 360p"
        }
      return "سرعة اتصالك: $formatted ($tier)"
    }
}

@OptIn(UnstableApi::class)
class LivePlayerController(
  private val context: Context,
  private val scope: CoroutineScope,
) {
  private val okHttpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .writeTimeout(8, TimeUnit.SECONDS)
      .retryOnConnectionFailure(true)
      .followRedirects(true)
      .followSslRedirects(true)
      .connectionPool(ConnectionPool(6, 2, TimeUnit.MINUTES))
      .build()

  private val bandwidthMeter: DefaultBandwidthMeter by lazy {
    DefaultBandwidthMeter.Builder(context).build()
  }

  private val dataSourceFactory =
    OkHttpDataSource.Factory(okHttpClient)
      .setUserAgent(
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
      )

  private val _playerState = MutableStateFlow(PlayerUiState())
  val playerState: StateFlow<PlayerUiState> = _playerState.asStateFlow()

  private val _exoPlayerFlow = MutableStateFlow<ExoPlayer?>(null)
  val exoPlayerFlow: StateFlow<ExoPlayer?> = _exoPlayerFlow.asStateFlow()

  private var exoPlayer: ExoPlayer? = null
  private var trackSelector: DefaultTrackSelector? = null
  private var currentChannel: Channel? = null
  private var currentSpeedMode: SpeedMode = SpeedMode.TURBO
  private var preferredMaxHeight: Int? = null
  private var telemetryJob: Job? = null
  private var probeJob: Job? = null
  private var currentTracksSnapshot: Tracks = Tracks.EMPTY

  private val listener =
    object : Player.Listener {
      override fun onPlaybackStateChanged(playbackState: Int) {
        val player = exoPlayer ?: return
        _playerState.update {
          it.copy(
            isBuffering = playbackState == Player.STATE_BUFFERING,
            isPlaying = player.isPlaying,
            errorMessage = if (playbackState == Player.STATE_READY) null else it.errorMessage,
          )
        }
      }

      override fun onIsPlayingChanged(isPlaying: Boolean) {
        _playerState.update { it.copy(isPlaying = isPlaying) }
      }

      override fun onVideoSizeChanged(videoSize: VideoSize) {
        if (videoSize.width > 0 && videoSize.height > 0) {
          _playerState.update {
            it.copy(videoWidth = videoSize.width, videoHeight = videoSize.height)
          }
        }
      }

      override fun onTracksChanged(tracks: Tracks) {
        currentTracksSnapshot = tracks
        updateQualityOptionsFromTracks(tracks)
      }

      override fun onPlayerError(error: PlaybackException) {
        val player = exoPlayer ?: return
        if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
          player.seekToDefaultPosition()
          player.prepare()
          player.play()
          return
        }
        val arabicMessage =
          when (error.errorCode) {
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
              "تعذر الاتصال بالسيرفر الحالي. جرّب التبديل السريع إلى سيرفر احتياطي."
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
              "السيرفر الحالي متوقف مؤقتاً. بدّل إلى السيرفر التالي أو أعد المحاولة."
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ->
              "تعذر قراءة البث على هذا السيرفر. جرّب سيرفر آخر."
            else -> "حدث انقطاع في البث المباشر (${error.errorCodeName})."
          }
        _playerState.update {
          it.copy(isBuffering = false, isPlaying = false, errorMessage = arabicMessage)
        }
      }
    }

  fun initialize(speedMode: SpeedMode, initialMaxHeight: Int?) {
    currentSpeedMode = speedMode
    preferredMaxHeight = initialMaxHeight
    if (exoPlayer == null) {
      createPlayer(speedMode, initialMaxHeight)
    }
  }

  private fun createPlayer(speedMode: SpeedMode, maxHeight: Int?) {
    releaseInternal()

    val selector =
      DefaultTrackSelector(context).apply {
        parameters =
          buildUponParameters()
            .setAllowVideoMixedMimeTypeAdaptiveness(true)
            .setAllowVideoNonSeamlessAdaptiveness(true)
            .apply {
              if (maxHeight != null) {
                setMaxVideoSize(Int.MAX_VALUE, maxHeight)
              }
            }
            .build()
      }
    trackSelector = selector

    val loadControl =
      DefaultLoadControl.Builder()
        .setBufferDurationsMs(
          speedMode.minBufferMs,
          speedMode.maxBufferMs,
          speedMode.bufferForPlaybackMs,
          speedMode.bufferForPlaybackAfterRebufferMs,
        )
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()

    val liveSpeedControl =
      DefaultLivePlaybackSpeedControl.Builder()
        .setFallbackMaxPlaybackSpeed(speedMode.maxPlaybackSpeed)
        .build()

    val hlsFactory = HlsMediaSource.Factory(dataSourceFactory).setAllowChunklessPreparation(true)

    val player =
      ExoPlayer.Builder(context)
        .setTrackSelector(selector)
        .setLoadControl(loadControl)
        .setBandwidthMeter(bandwidthMeter)
        .setMediaSourceFactory(hlsFactory)
        .setLivePlaybackSpeedControl(liveSpeedControl)
        .build()
        .apply {
          addListener(listener)
          playWhenReady = true
          volume = if (_playerState.value.isMuted) 0f else 1f
        }

    exoPlayer = player
    _exoPlayerFlow.value = player
    startTelemetryLoop()
  }

  private fun startTelemetryLoop() {
    telemetryJob?.cancel()
    telemetryJob =
      scope.launch(Dispatchers.Main) {
        while (isActive) {
          val player = exoPlayer
          val estimatedBps = bandwidthMeter.bitrateEstimate
          val estimatedMbps = if (estimatedBps > 0) estimatedBps / 1_000_000f else 0f
          if (player != null && player.playbackState != Player.STATE_IDLE) {
            val offset = player.currentLiveOffset
            val bitrate = player.videoFormat?.bitrate?.takeIf { it > 0 } ?: 0
            val w = player.videoFormat?.width?.takeIf { it > 0 } ?: _playerState.value.videoWidth
            val h = player.videoFormat?.height?.takeIf { it > 0 } ?: _playerState.value.videoHeight
            _playerState.update {
              it.copy(
                isLive = player.isCurrentMediaItemLive || offset != C.TIME_UNSET,
                liveOffsetMs = if (offset == C.TIME_UNSET) 0L else offset.coerceAtLeast(0L),
                activeBitrateBps = bitrate,
                estimatedBandwidthMbps = estimatedMbps,
                videoWidth = w,
                videoHeight = h,
              )
            }
          } else if (estimatedMbps > 0f) {
            _playerState.update { it.copy(estimatedBandwidthMbps = estimatedMbps) }
          }
          delay(1000L)
        }
      }
  }

  fun playChannel(channel: Channel) {
    currentChannel = channel
    val servers = StreamServerBuilder.buildServersForChannel(channel)
    val initialServer = servers.firstOrNull() ?: return
    _playerState.update {
      it.copy(
        availableServers = servers,
        activeServer = initialServer,
        serverProbes = emptyMap(),
      )
    }
    playFromServer(initialServer)
  }

  fun selectServer(server: StreamServer) {
    _playerState.update { it.copy(activeServer = server) }
    playFromServer(server)
  }

  fun switchToNextServer() {
    val servers = _playerState.value.availableServers
    if (servers.isEmpty()) return
    val currentId = _playerState.value.activeServer?.id
    val currentIndex = servers.indexOfFirst { it.id == currentId }
    val nextServer = servers[(currentIndex + 1) % servers.size]
    selectServer(nextServer)
  }

  fun probeAllServers() {
    val servers = _playerState.value.availableServers
    if (servers.isEmpty()) return
    probeJob?.cancel()
    probeJob =
      scope.launch(Dispatchers.IO) {
        _playerState.update { state ->
          state.copy(
            serverProbes =
              servers.associate { it.id to ServerProbeResult(ServerHealthStatus.CHECKING) }
          )
        }
        val results =
          servers
            .map { server ->
              async {
                val probe = probeSingleServer(server)
                server.id to probe
              }
            }
            .awaitAll()
            .toMap()

        _playerState.update { it.copy(serverProbes = results) }
      }
  }

  private fun probeSingleServer(server: StreamServer): ServerProbeResult {
    val start = System.currentTimeMillis()
    return try {
      val request =
        Request.Builder()
          .url(server.url)
          .head()
          .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) beINLive/1.0")
          .build()
      okHttpClient.newCall(request).execute().use { response ->
        val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
        val status =
          when {
            !response.isSuccessful && response.code != 405 -> ServerHealthStatus.OFFLINE
            elapsed > 1500L -> ServerHealthStatus.SLOW
            else -> ServerHealthStatus.ONLINE
          }
        ServerProbeResult(status = status, latencyMs = elapsed)
      }
    } catch (_: Exception) {
      ServerProbeResult(status = ServerHealthStatus.OFFLINE, latencyMs = null)
    }
  }

  private fun playFromServer(server: StreamServer) {
    if (exoPlayer == null) {
      createPlayer(currentSpeedMode, preferredMaxHeight)
    }
    val player = exoPlayer ?: return
    _playerState.update {
      it.copy(
        isBuffering = true,
        errorMessage = null,
        videoWidth = 0,
        videoHeight = 0,
        activeBitrateBps = 0,
      )
    }

    val mediaItem =
      MediaItem.Builder()
        .setUri(server.url)
        .setMimeType(MimeTypes.APPLICATION_M3U8)
        .setLiveConfiguration(
          MediaItem.LiveConfiguration.Builder()
            .setTargetOffsetMs(currentSpeedMode.targetLiveOffsetMs)
            .setMaxPlaybackSpeed(currentSpeedMode.maxPlaybackSpeed)
            .build()
        )
        .build()

    player.setMediaItem(mediaItem)
    player.prepare()
    player.play()
  }

  fun retryCurrentChannel() {
    val active = _playerState.value.activeServer
    if (active != null) {
      playFromServer(active)
    } else {
      currentChannel?.let(::playChannel)
    }
  }

  fun togglePlayPause() {
    val player = exoPlayer ?: return
    if (player.isPlaying) {
      player.pause()
    } else {
      if (player.playbackState == Player.STATE_IDLE || _playerState.value.errorMessage != null) {
        retryCurrentChannel()
      } else {
        player.play()
      }
    }
  }

  fun jumpToLiveEdge() {
    val player = exoPlayer ?: return
    player.seekToDefaultPosition()
    if (!player.isPlaying) {
      player.play()
    }
  }

  fun toggleMute() {
    val player = exoPlayer ?: return
    val nextMuted = !_playerState.value.isMuted
    player.volume = if (nextMuted) 0f else 1f
    _playerState.update { it.copy(isMuted = nextMuted) }
  }

  fun setSpeedMode(mode: SpeedMode) {
    if (currentSpeedMode == mode && exoPlayer != null) return
    currentSpeedMode = mode
    val activeServer = _playerState.value.activeServer
    createPlayer(mode, preferredMaxHeight)
    if (activeServer != null) {
      playFromServer(activeServer)
    } else {
      currentChannel?.let(::playChannel)
    }
  }

  fun selectQuality(option: QualityOption) {
    val player = exoPlayer ?: return
    val builder = player.trackSelectionParameters.buildUpon()
    builder.clearOverridesOfType(C.TRACK_TYPE_VIDEO)

    when (option) {
      is QualityOption.Auto -> {
        preferredMaxHeight = null
        builder.setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
        builder.setMaxVideoBitrate(Int.MAX_VALUE)
      }
      is QualityOption.HlsVariant -> {
        preferredMaxHeight = option.height.takeIf { it > 0 }
        builder.setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
        builder.setMaxVideoBitrate(Int.MAX_VALUE)
        val group =
          currentTracksSnapshot.groups.getOrNull(option.groupIndex)?.takeIf {
            it.type == C.TRACK_TYPE_VIDEO
          }
        if (group != null) {
          builder.setOverrideForType(
            TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex)
          )
        }
      }
      is QualityOption.ResolutionCap -> {
        preferredMaxHeight = option.maxHeight
        builder.setMaxVideoSize(Int.MAX_VALUE, option.maxHeight)
        builder.setMaxVideoBitrate(option.maxBitrateBps)
      }
    }

    player.trackSelectionParameters = builder.build()
    _playerState.update { it.copy(selectedQuality = option) }
  }

  private fun updateQualityOptionsFromTracks(tracks: Tracks) {
    val variants = mutableListOf<QualityOption.HlsVariant>()
    var activeSelected: QualityOption? = null

    tracks.groups.forEachIndexed { groupIndex, group ->
      if (group.type == C.TRACK_TYPE_VIDEO) {
        for (trackIndex in 0 until group.length) {
          if (group.isTrackSupported(trackIndex)) {
            val format = group.getTrackFormat(trackIndex)
            if (format.height > 0 || format.bitrate > 0) {
              val variant =
                QualityOption.HlsVariant(
                  groupIndex = groupIndex,
                  trackIndex = trackIndex,
                  width = format.width.coerceAtLeast(0),
                  height = format.height.coerceAtLeast(0),
                  bitrateBps = format.bitrate.coerceAtLeast(0),
                )
              variants.add(variant)
              if (group.isTrackSelected(trackIndex) &&
                _playerState.value.selectedQuality is QualityOption.HlsVariant
              ) {
                activeSelected = variant
              }
            }
          }
        }
      }
    }

    val deduplicatedVariants =
      variants
        .sortedWith(
          compareByDescending<QualityOption.HlsVariant> { it.height }.thenByDescending { it.bitrateBps }
        )
        .distinctBy { "${it.height}_${it.bitrateBps}" }

    val options: List<QualityOption> =
      if (deduplicatedVariants.size >= 2) {
        listOf(QualityOption.Auto) + deduplicatedVariants
      } else {
        listOf(QualityOption.Auto) + DefaultPresetCaps
      }

    val currentSelection = _playerState.value.selectedQuality
    val resolvedSelection =
      when {
        activeSelected != null -> activeSelected
        currentSelection is QualityOption.ResolutionCap &&
          options.any { it.id == currentSelection.id } -> currentSelection
        currentSelection is QualityOption.HlsVariant &&
          options.any { it.id == currentSelection.id } -> currentSelection
        preferredMaxHeight != null -> {
          options.filterIsInstance<QualityOption.HlsVariant>().firstOrNull {
            it.height <= preferredMaxHeight!!
          }
            ?: options.filterIsInstance<QualityOption.ResolutionCap>().firstOrNull {
              it.maxHeight == preferredMaxHeight
            }
            ?: QualityOption.Auto
        }
        else -> QualityOption.Auto
      }

    _playerState.update {
      it.copy(availableQualities = options, selectedQuality = resolvedSelection)
    }
  }

  fun onPauseLifecycle() {
    exoPlayer?.pause()
  }

  fun onResumeLifecycle() {
    val player = exoPlayer ?: return
    if (currentChannel != null && _playerState.value.errorMessage == null) {
      player.play()
    }
  }

  private fun releaseInternal() {
    telemetryJob?.cancel()
    telemetryJob = null
    probeJob?.cancel()
    probeJob = null
    exoPlayer?.removeListener(listener)
    exoPlayer?.release()
    exoPlayer = null
    trackSelector = null
    _exoPlayerFlow.value = null
  }

  fun release() {
    releaseInternal()
  }
}
