package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiChatTurn
import com.example.ai.FootballAiAnalyst
import com.example.data.ChannelPreferencesRepository
import com.example.data.ChannelRepository
import com.example.data.MatchesRepository
import com.example.model.AspectResizeMode
import com.example.model.Channel
import com.example.model.ChannelBrand
import com.example.model.FootballMatch
import com.example.model.MatchStatus
import com.example.model.QualityOption
import com.example.model.SpeedMode
import com.example.model.StreamServer
import com.example.player.LivePlayerController
import com.example.player.PlayerUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val labelAr: String) {
  LIVE("البث المباشر"),
  MATCHES("مباريات اليوم"),
}

enum class ChannelFilter(val labelAr: String) {
  ALL("جميع القنوات"),
  BEIN("beIN SPORTS"),
  FAVORITES("المفضلة"),
}

enum class MatchFilter(val labelAr: String) {
  ALL("الكل"),
  LIVE("مباشر الآن"),
  UPCOMING("القادمة"),
  FINISHED("المنتهية"),
}

data class MatchesUiState(
  val isLoading: Boolean = false,
  val allMatches: List<FootballMatch> = emptyList(),
  val selectedFilter: MatchFilter = MatchFilter.ALL,
  val errorMessage: String? = null,
) {
  val filteredMatches: List<FootballMatch>
    get() =
      when (selectedFilter) {
        MatchFilter.ALL -> allMatches
        MatchFilter.LIVE -> allMatches.filter { it.status == MatchStatus.LIVE }
        MatchFilter.UPCOMING -> allMatches.filter { it.status == MatchStatus.UPCOMING }
        MatchFilter.FINISHED -> allMatches.filter { it.status == MatchStatus.FINISHED }
      }
}

data class SportsUiState(
  val isLoading: Boolean = true,
  val activeTab: AppTab = AppTab.LIVE,
  val allChannels: List<Channel> = emptyList(),
  val filteredChannels: List<Channel> = emptyList(),
  val activeChannel: Channel? = null,
  val favoriteIds: Set<String> = emptySet(),
  val selectedFilter: ChannelFilter = ChannelFilter.ALL,
  val searchQuery: String = "",
  val speedMode: SpeedMode = SpeedMode.TURBO,
  val aspectMode: AspectResizeMode = AspectResizeMode.FIT,
  val isFullscreen: Boolean = false,
  val isUsingCustomPlaylist: Boolean = false,
  val playlistStatusMessage: String? = null,
  val isImportingPlaylist: Boolean = false,
)

sealed interface AiInferenceState {
  data object Idle : AiInferenceState
  data object Loading : AiInferenceState
  data class Streaming(val text: String) : AiInferenceState
  data class Success(val text: String) : AiInferenceState
  data class Error(val message: String) : AiInferenceState
}

data class AiAnalystUiState(
  val turns: List<AiChatTurn> = emptyList(),
  val inferenceState: AiInferenceState = AiInferenceState.Idle,
  val focusedMatch: FootballMatch? = null,
)

class SportsViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = ChannelRepository(application)
  private val prefsRepository = ChannelPreferencesRepository(application)
  private val matchesRepository = MatchesRepository()
  private val aiAnalyst = FootballAiAnalyst()
  val playerController = LivePlayerController(application, viewModelScope)

  private val _aiState = MutableStateFlow(AiAnalystUiState())
  val aiState: StateFlow<AiAnalystUiState> = _aiState.asStateFlow()
  private var aiJob: Job? = null

  private val _channels = MutableStateFlow<List<Channel>>(emptyList())
  private val _activeChannel = MutableStateFlow<Channel?>(null)
  private val _activeTab = MutableStateFlow(AppTab.LIVE)
  private val _selectedFilter = MutableStateFlow(ChannelFilter.ALL)
  private val _searchQuery = MutableStateFlow("")
  private val _aspectMode = MutableStateFlow(AspectResizeMode.FIT)
  private val _isFullscreen = MutableStateFlow(false)
  private val _isLoading = MutableStateFlow(true)
  private val _isUsingCustom = MutableStateFlow(false)
  private val _playlistStatus = MutableStateFlow<String?>(null)
  private val _isImporting = MutableStateFlow(false)

  private val _matchesState = MutableStateFlow(MatchesUiState(isLoading = true))
  val matchesState: StateFlow<MatchesUiState> = _matchesState.asStateFlow()

  val playerState: StateFlow<PlayerUiState> = playerController.playerState

  val uiState: StateFlow<SportsUiState> =
    combine(
        _channels,
        _activeChannel,
        prefsRepository.preferences,
        _selectedFilter,
        _searchQuery,
      ) { channels, active, prefs, filter, query ->
        val filtered =
          channels.filter { channel ->
            val matchesFilter =
              when (filter) {
                ChannelFilter.ALL -> true
                ChannelFilter.BEIN -> channel.brand == ChannelBrand.BEIN_SPORTS
                ChannelFilter.FAVORITES -> channel.id in prefs.favoriteIds
              }
            val matchesQuery =
              query.isBlank() ||
                channel.name.contains(query.trim(), ignoreCase = true) ||
                channel.groupTitle.contains(query.trim(), ignoreCase = true)
            matchesFilter && matchesQuery
          }
        SportsUiState(
          isLoading = _isLoading.value,
          allChannels = channels,
          filteredChannels = filtered,
          activeChannel = active,
          favoriteIds = prefs.favoriteIds,
          selectedFilter = filter,
          searchQuery = query,
          speedMode = prefs.speedMode,
        )
      }
      .combine(_activeTab) { state, tab -> state.copy(activeTab = tab) }
      .combine(_aspectMode) { state, aspect -> state.copy(aspectMode = aspect) }
      .combine(_isFullscreen) { state, fullscreen -> state.copy(isFullscreen = fullscreen) }
      .combine(_isUsingCustom) { state, custom -> state.copy(isUsingCustomPlaylist = custom) }
      .combine(_playlistStatus) { state, msg -> state.copy(playlistStatusMessage = msg) }
      .combine(_isImporting) { state, importing -> state.copy(isImportingPlaylist = importing) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SportsUiState())

  init {
    viewModelScope.launch {
      val prefs = prefsRepository.preferences.first()
      playerController.initialize(prefs.speedMode, prefs.preferredMaxHeight)

      val loaded =
        if (!prefs.customPlaylistRaw.isNullOrBlank()) {
          val parsed = repository.loadFromRaw(prefs.customPlaylistRaw)
          if (parsed.isNotEmpty()) {
            _isUsingCustom.value = true
            parsed
          } else {
            repository.loadBundledChannels()
          }
        } else {
          repository.loadBundledChannels()
        }

      _channels.value = loaded
      _isLoading.value = false

      val initialChannel =
        loaded.firstOrNull { it.id == prefs.lastChannelId }
          ?: loaded.firstOrNull { it.brand == ChannelBrand.BEIN_SPORTS }
          ?: loaded.firstOrNull()

      if (initialChannel != null) {
        selectChannel(initialChannel)
      }

      refreshTodayMatches()
    }
  }

  fun setActiveTab(tab: AppTab) {
    _activeTab.value = tab
    if (tab == AppTab.MATCHES && _matchesState.value.allMatches.isEmpty() && !_matchesState.value.isLoading) {
      refreshTodayMatches()
    }
  }

  fun setMatchFilter(filter: MatchFilter) {
    _matchesState.update { it.copy(selectedFilter = filter) }
  }

  fun refreshTodayMatches() {
    viewModelScope.launch {
      _matchesState.update { it.copy(isLoading = true, errorMessage = null) }
      matchesRepository
        .fetchTodayMatches(_channels.value)
        .onSuccess { matches ->
          _matchesState.update {
            it.copy(isLoading = false, allMatches = matches, errorMessage = null)
          }
        }
        .onFailure { err ->
          _matchesState.update {
            it.copy(
              isLoading = false,
              errorMessage = "تعذر تحميل جدول مباريات اليوم. تحقق من الاتصال ثم أعد المحاولة (${err.localizedMessage ?: "خطأ شبكة"}).",
            )
          }
        }
    }
  }

  fun watchMatch(match: FootballMatch) {
    val targetChannel = match.channel ?: _channels.value.firstOrNull() ?: return
    selectChannel(targetChannel)
    _activeTab.value = AppTab.LIVE
  }

  fun selectChannel(channel: Channel) {
    _activeChannel.value = channel
    playerController.playChannel(channel)
    viewModelScope.launch { prefsRepository.setLastChannelId(channel.id) }
  }

  fun selectServer(server: StreamServer) {
    playerController.selectServer(server)
  }

  fun switchToNextServer() {
    playerController.switchToNextServer()
  }

  fun probeServers() {
    playerController.probeAllServers()
  }

  fun selectNextChannel() {
    val list = _channels.value
    if (list.isEmpty()) return
    val currentIndex = list.indexOfFirst { it.id == _activeChannel.value?.id }
    val nextIndex = if (currentIndex < 0) 0 else (currentIndex + 1) % list.size
    selectChannel(list[nextIndex])
  }

  fun selectPreviousChannel() {
    val list = _channels.value
    if (list.isEmpty()) return
    val currentIndex = list.indexOfFirst { it.id == _activeChannel.value?.id }
    val prevIndex = if (currentIndex <= 0) list.lastIndex else currentIndex - 1
    selectChannel(list[prevIndex])
  }

  fun toggleFavorite(channelId: String) {
    viewModelScope.launch { prefsRepository.toggleFavorite(channelId) }
  }

  fun setFilter(filter: ChannelFilter) {
    _selectedFilter.value = filter
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun setSpeedMode(mode: SpeedMode) {
    playerController.setSpeedMode(mode)
    viewModelScope.launch { prefsRepository.setSpeedMode(mode) }
  }

  fun selectQuality(option: QualityOption) {
    playerController.selectQuality(option)
    val maxHeight =
      when (option) {
        is QualityOption.Auto -> null
        is QualityOption.HlsVariant -> option.height.takeIf { it > 0 }
        is QualityOption.ResolutionCap -> option.maxHeight
      }
    viewModelScope.launch { prefsRepository.setPreferredMaxHeight(maxHeight) }
  }

  fun toggleAspectMode() {
    _aspectMode.update {
      if (it == AspectResizeMode.FIT) AspectResizeMode.FILL else AspectResizeMode.FIT
    }
  }

  fun setFullscreen(fullscreen: Boolean) {
    _isFullscreen.value = fullscreen
  }

  fun importPlaylistFromUrl(url: String) {
    if (url.isBlank()) return
    viewModelScope.launch {
      _isImporting.value = true
      _playlistStatus.value = null
      repository
        .fetchPlaylistFromUrl(url)
        .onSuccess { (raw, parsed) ->
          prefsRepository.saveCustomPlaylist(raw)
          _channels.value = parsed
          _isUsingCustom.value = true
          _playlistStatus.value = "تم تحميل ${parsed.size} قناة بنجاح"
          parsed.firstOrNull()?.let { selectChannel(it) }
          refreshTodayMatches()
        }
        .onFailure { err ->
          _playlistStatus.value = err.message ?: "تعذر تحميل ملف القنوات"
        }
      _isImporting.value = false
    }
  }

  fun importPlaylistFromUri(uri: Uri) {
    viewModelScope.launch {
      _isImporting.value = true
      _playlistStatus.value = null
      repository
        .readPlaylistFromUri(uri)
        .onSuccess { (raw, parsed) ->
          prefsRepository.saveCustomPlaylist(raw)
          _channels.value = parsed
          _isUsingCustom.value = true
          _playlistStatus.value = "تم استيراد ${parsed.size} قناة من الملف"
          parsed.firstOrNull()?.let { selectChannel(it) }
          refreshTodayMatches()
        }
        .onFailure { err ->
          _playlistStatus.value = err.message ?: "تعذر قراءة ملف M3U"
        }
      _isImporting.value = false
    }
  }

  fun resetToDefaultPlaylist() {
    viewModelScope.launch {
      prefsRepository.saveCustomPlaylist(null)
      val bundled = repository.loadBundledChannels()
      _channels.value = bundled
      _isUsingCustom.value = false
      _playlistStatus.value = "تمت استعادة قائمة قنوات beIN الأصلية (${bundled.size} قنوات)"
      bundled.firstOrNull { it.brand == ChannelBrand.BEIN_SPORTS }?.let { selectChannel(it) }
        ?: bundled.firstOrNull()?.let { selectChannel(it) }
      refreshTodayMatches()
    }
  }

  fun clearPlaylistStatus() {
    _playlistStatus.value = null
  }

  fun analyzeMatchWithAi(match: FootballMatch) {
    aiJob?.cancel()
    val userPromptLabel = "تحليل مباراة ${match.homeTeam} ضد ${match.awayTeam} (${match.leagueNameAr})"
    val userTurn = AiChatTurn(id = "u_${System.currentTimeMillis()}", isUser = true, text = userPromptLabel)

    _aiState.update {
      it.copy(
        focusedMatch = match,
        turns = it.turns + userTurn,
        inferenceState = AiInferenceState.Loading,
      )
    }

    aiJob =
      viewModelScope.launch {
        try {
          val fullReply =
            aiAnalyst.streamMatchAnalysis(match) { partial ->
              _aiState.update { it.copy(inferenceState = AiInferenceState.Streaming(partial)) }
            }
          if (fullReply.isNotBlank()) {
            val modelTurn =
              AiChatTurn(id = "m_${System.currentTimeMillis()}", isUser = false, text = fullReply)
            _aiState.update {
              it.copy(
                turns = it.turns + modelTurn,
                inferenceState = AiInferenceState.Success(fullReply),
              )
            }
          } else {
            _aiState.update {
              it.copy(inferenceState = AiInferenceState.Error("لم يُرجع المحلل الذكي أي نص. أعد المحاولة."))
            }
          }
        } catch (e: TimeoutCancellationException) {
          Log.e("SportsViewModel", "AI match analysis timed out", e)
          _aiState.update {
            it.copy(
              inferenceState =
                AiInferenceState.Error("انتهت مهلة الاتصال بخدمة Gemini. يرجى المحاولة مرة أخرى.")
            )
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.e("SportsViewModel", "AI match analysis failed", e)
          _aiState.update {
            it.copy(
              inferenceState =
                AiInferenceState.Error(
                  e.localizedMessage ?: "تعذر إتمام التحليل عبر Gemini AI."
                )
            )
          }
        }
      }
  }

  fun askAiAnalyst(question: String) {
    val trimmed = question.trim()
    if (trimmed.isEmpty()) return
    aiJob?.cancel()

    val priorTurns = _aiState.value.turns
    val userTurn = AiChatTurn(id = "u_${System.currentTimeMillis()}", isUser = true, text = trimmed)

    _aiState.update {
      it.copy(
        turns = priorTurns + userTurn,
        inferenceState = AiInferenceState.Loading,
      )
    }

    val contextSummary = buildAiContextSummary()

    aiJob =
      viewModelScope.launch {
        try {
          val fullReply =
            aiAnalyst.streamChatReply(
              historyTurns = priorTurns,
              userMessage = trimmed,
              contextSummary = contextSummary,
            ) { partial ->
              _aiState.update { it.copy(inferenceState = AiInferenceState.Streaming(partial)) }
            }
          if (fullReply.isNotBlank()) {
            val modelTurn =
              AiChatTurn(id = "m_${System.currentTimeMillis()}", isUser = false, text = fullReply)
            _aiState.update {
              it.copy(
                turns = it.turns + modelTurn,
                inferenceState = AiInferenceState.Success(fullReply),
              )
            }
          } else {
            _aiState.update {
              it.copy(inferenceState = AiInferenceState.Error("لم يُرجع النموذج أي استجابة."))
            }
          }
        } catch (e: TimeoutCancellationException) {
          Log.e("SportsViewModel", "AI chat timed out", e)
          _aiState.update {
            it.copy(
              inferenceState =
                AiInferenceState.Error("استغرق الرد وقتاً أطول من المعتاد. حاول مجدداً.")
            )
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.e("SportsViewModel", "AI chat failed", e)
          _aiState.update {
            it.copy(
              inferenceState =
                AiInferenceState.Error(e.localizedMessage ?: "تعذر الاتصال بـ Gemini AI.")
            )
          }
        }
      }
  }

  fun clearAiChat() {
    aiJob?.cancel()
    _aiState.value = AiAnalystUiState()
  }

  private fun buildAiContextSummary(): String {
    val active = _activeChannel.value?.name ?: "غير محدد"
    val speedMbps = playerState.value.estimatedBandwidthMbps
    val matchesPreview =
      _matchesState.value.allMatches.take(8).joinToString("\n") { m ->
        "- ${m.homeTeam} × ${m.awayTeam} (${m.leagueNameAr}) | ${m.statusDetailAr} | القناة: ${m.channel?.name ?: m.fallbackChannelName} | المعلق: ${m.commentator}"
      }
    return buildString {
      appendLine("القناة المشغلة حالياً: $active")
      if (speedMbps > 0f) {
        appendLine("سرعة الإنترنت المقاسة: ${String.format("%.1f", speedMbps)} Mbps")
      }
      if (matchesPreview.isNotBlank()) {
        appendLine("أبرز مباريات اليوم:")
        append(matchesPreview)
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    aiJob?.cancel()
    playerController.release()
  }
}
