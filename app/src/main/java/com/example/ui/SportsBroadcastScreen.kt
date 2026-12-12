package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.example.model.Channel
import com.example.player.PlayerUiState
import com.example.ui.components.AiAnalystSheet
import com.example.ui.components.ChannelLogo
import com.example.ui.components.LivePlayerStage
import com.example.ui.components.PlaylistSourceSheet
import com.example.ui.components.QualityPickerSheet
import com.example.ui.components.ServerPickerSheet
import com.example.ui.components.SpeedModeSheet
import com.example.ui.components.TodayMatchesScreen
import com.example.ui.theme.BeinPurple
import com.example.ui.theme.BeinPurpleBright
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PremierCyan
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumCard
import com.example.ui.theme.StadiumCardElevated
import com.example.ui.theme.StadiumNight
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.TurboGold

@Composable
fun SportsBroadcastScreen(viewModel: SportsViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
  val aiState by viewModel.aiState.collectAsStateWithLifecycle()
  val playerState by viewModel.playerState.collectAsStateWithLifecycle()
  val exoPlayer by viewModel.playerController.exoPlayerFlow.collectAsStateWithLifecycle()

  var showQualitySheet by remember { mutableStateOf(false) }
  var showServerSheet by remember { mutableStateOf(false) }
  var showSpeedSheet by remember { mutableStateOf(false) }
  var showPlaylistSheet by remember { mutableStateOf(false) }
  var showAiSheet by remember { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }

  val filePickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        viewModel.importPlaylistFromUri(uri)
      }
    }

  LaunchedEffect(uiState.playlistStatusMessage) {
    val msg = uiState.playlistStatusMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearPlaylistStatus()
  }

  val context = LocalContext.current
  val activity = remember(context) { context.findActivity() }

  DisposableEffect(uiState.isFullscreen, activity) {
    if (activity != null) {
      val window = activity.window
      val controller = WindowCompat.getInsetsController(window, window.decorView)
      controller.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

      if (uiState.isFullscreen) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
      } else {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        controller.show(WindowInsetsCompat.Type.systemBars())
      }
    }
    onDispose {}
  }

  BackHandler(enabled = uiState.isFullscreen) {
    viewModel.setFullscreen(false)
  }

  BackHandler(enabled = !uiState.isFullscreen && uiState.activeTab == AppTab.MATCHES) {
    viewModel.setActiveTab(AppTab.LIVE)
  }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    if (uiState.isFullscreen) {
      Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        LivePlayerStage(
          player = exoPlayer,
          activeChannel = uiState.activeChannel,
          allChannels = uiState.allChannels,
          playerState = playerState,
          speedMode = uiState.speedMode,
          aspectMode = uiState.aspectMode,
          isFullscreen = true,
          onTogglePlayPause = viewModel.playerController::togglePlayPause,
          onNextChannel = viewModel::selectNextChannel,
          onPreviousChannel = viewModel::selectPreviousChannel,
          onSelectChannel = viewModel::selectChannel,
          onJumpToLive = viewModel.playerController::jumpToLiveEdge,
          onToggleMute = viewModel.playerController::toggleMute,
          onToggleAspect = viewModel::toggleAspectMode,
          onToggleFullscreen = { viewModel.setFullscreen(false) },
          onOpenQualityPicker = { showQualitySheet = true },
          onOpenServerPicker = { showServerSheet = true },
          onSwitchNextServer = viewModel::switchToNextServer,
          onOpenSpeedPicker = { showSpeedSheet = true },
          onRetry = viewModel.playerController::retryCurrentChannel,
          modifier = Modifier.fillMaxSize(),
        )
      }
    } else {
      BoxWithConstraints(modifier = Modifier.fillMaxSize().background(StadiumNight)) {
        val isWideLayout = maxWidth >= 720.dp

        Scaffold(
          containerColor = StadiumNight,
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
          bottomBar = {
            if (!isWideLayout) {
              Column {
                if (uiState.activeTab == AppTab.MATCHES && uiState.activeChannel != null) {
                  MiniNowPlayingStrip(
                    channel = uiState.activeChannel!!,
                    isPlaying = playerState.isPlaying,
                    onTogglePlayPause = viewModel.playerController::togglePlayPause,
                    onExpandToPlayer = { viewModel.setActiveTab(AppTab.LIVE) },
                  )
                }
                BroadcastBottomBar(
                  activeTab = uiState.activeTab,
                  onSelectTab = viewModel::setActiveTab,
                )
              }
            }
          },
        ) { innerPadding ->
          Row(
            modifier =
              Modifier.fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
          ) {
            if (isWideLayout) {
              BroadcastNavRail(
                activeTab = uiState.activeTab,
                onSelectTab = viewModel::setActiveTab,
              )
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
              when (uiState.activeTab) {
                AppTab.LIVE -> {
                  if (isWideLayout) {
                    Row(modifier = Modifier.fillMaxSize()) {
                      Column(
                        modifier = Modifier.weight(1.35f).fillMaxHeight().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                      ) {
                        PlayerSection(
                          player = exoPlayer,
                          uiState = uiState,
                          playerState = playerState,
                          viewModel = viewModel,
                          onOpenQualitySheet = { showQualitySheet = true },
                          onOpenServerSheet = { showServerSheet = true },
                          onOpenSpeedSheet = { showSpeedSheet = true },
                          onOpenPlaylistSheet = { showPlaylistSheet = true },
                          onOpenAiSheet = { showAiSheet = true },
                          modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                        )
                      }
                      Column(
                        modifier =
                          Modifier.weight(1f)
                            .fillMaxHeight()
                            .background(StadiumSurface)
                            .padding(top = 12.dp),
                      ) {
                        ChannelDirectory(
                          uiState = uiState,
                          playerState = playerState,
                          onSelectChannel = viewModel::selectChannel,
                          onToggleFavorite = viewModel::toggleFavorite,
                          onFilterChange = viewModel::setFilter,
                          onSearchChange = viewModel::updateSearchQuery,
                          onOpenPlaylistSheet = { showPlaylistSheet = true },
                          modifier = Modifier.fillMaxSize(),
                        )
                      }
                    }
                  } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                      PlayerSection(
                        player = exoPlayer,
                        uiState = uiState,
                        playerState = playerState,
                        viewModel = viewModel,
                        onOpenQualitySheet = { showQualitySheet = true },
                        onOpenServerSheet = { showServerSheet = true },
                        onOpenSpeedSheet = { showSpeedSheet = true },
                        onOpenPlaylistSheet = { showPlaylistSheet = true },
                        onOpenAiSheet = { showAiSheet = true },
                        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                      )

                      ChannelDirectory(
                        uiState = uiState,
                        playerState = playerState,
                        onSelectChannel = viewModel::selectChannel,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onFilterChange = viewModel::setFilter,
                        onSearchChange = viewModel::updateSearchQuery,
                        onOpenPlaylistSheet = { showPlaylistSheet = true },
                        modifier = Modifier.fillMaxWidth().weight(1f),
                      )
                    }
                  }
                }

                AppTab.MATCHES -> {
                  TodayMatchesScreen(
                    matchesState = matchesState,
                    onSelectFilter = viewModel::setMatchFilter,
                    onRefresh = viewModel::refreshTodayMatches,
                    onWatchMatch = viewModel::watchMatch,
                    onAnalyzeMatch = { match ->
                      showAiSheet = true
                      viewModel.analyzeMatchWithAi(match)
                    },
                    onOpenAiChat = { showAiSheet = true },
                    modifier = Modifier.fillMaxSize(),
                  )
                }
              }
            }
          }
        }
      }
    }

    if (showQualitySheet) {
      QualityPickerSheet(
        playerState = playerState,
        onSelectQuality = viewModel::selectQuality,
        onDismiss = { showQualitySheet = false },
      )
    }

    if (showServerSheet) {
      ServerPickerSheet(
        playerState = playerState,
        onSelectServer = viewModel::selectServer,
        onSwitchNextServer = viewModel::switchToNextServer,
        onProbeServers = viewModel::probeServers,
        onDismiss = { showServerSheet = false },
      )
    }

    if (showSpeedSheet) {
      SpeedModeSheet(
        currentMode = uiState.speedMode,
        onSelectMode = viewModel::setSpeedMode,
        onDismiss = { showSpeedSheet = false },
      )
    }

    if (showPlaylistSheet) {
      PlaylistSourceSheet(
        isUsingCustom = uiState.isUsingCustomPlaylist,
        isImporting = uiState.isImportingPlaylist,
        onImportUrl = viewModel::importPlaylistFromUrl,
        onPickLocalFile = {
          filePickerLauncher.launch(arrayOf("audio/x-mpegurl", "application/x-mpegurl", "*/*"))
        },
        onResetDefault = viewModel::resetToDefaultPlaylist,
        onDismiss = { showPlaylistSheet = false },
      )
    }

    if (showAiSheet) {
      AiAnalystSheet(
        aiState = aiState,
        onAskQuestion = viewModel::askAiAnalyst,
        onClearChat = viewModel::clearAiChat,
        onDismiss = { showAiSheet = false },
      )
    }
  }
}

@Composable
private fun BroadcastBottomBar(
  activeTab: AppTab,
  onSelectTab: (AppTab) -> Unit,
) {
  NavigationBar(
    containerColor = StadiumSurface,
    windowInsets = WindowInsets.navigationBars,
    tonalElevation = 0.dp,
    modifier = Modifier.border(width = 0.5.dp, color = StadiumBorder),
  ) {
    NavigationBarItem(
      selected = activeTab == AppTab.LIVE,
      onClick = { onSelectTab(AppTab.LIVE) },
      icon = {
        Icon(
          imageVector =
            if (activeTab == AppTab.LIVE) Icons.Rounded.LiveTv else Icons.Outlined.LiveTv,
          contentDescription = AppTab.LIVE.labelAr,
        )
      },
      label = { Text(AppTab.LIVE.labelAr) },
      colors =
        NavigationBarItemDefaults.colors(
          selectedIconColor = Color.White,
          selectedTextColor = BeinPurpleBright,
          indicatorColor = BeinPurple,
          unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
          unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
      modifier = Modifier.testTag("nav_tab_live"),
    )

    NavigationBarItem(
      selected = activeTab == AppTab.MATCHES,
      onClick = { onSelectTab(AppTab.MATCHES) },
      icon = {
        Icon(
          imageVector =
            if (activeTab == AppTab.MATCHES) Icons.Rounded.CalendarMonth
            else Icons.Outlined.CalendarMonth,
          contentDescription = AppTab.MATCHES.labelAr,
        )
      },
      label = { Text(AppTab.MATCHES.labelAr) },
      colors =
        NavigationBarItemDefaults.colors(
          selectedIconColor = Color.White,
          selectedTextColor = BeinPurpleBright,
          indicatorColor = BeinPurple,
          unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
          unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
      modifier = Modifier.testTag("nav_tab_matches"),
    )
  }
}

@Composable
private fun BroadcastNavRail(
  activeTab: AppTab,
  onSelectTab: (AppTab) -> Unit,
) {
  NavigationRail(
    containerColor = StadiumSurface,
    modifier = Modifier.fillMaxHeight().border(width = 0.5.dp, color = StadiumBorder),
  ) {
    Spacer(modifier = Modifier.height(16.dp))
    NavigationRailItem(
      selected = activeTab == AppTab.LIVE,
      onClick = { onSelectTab(AppTab.LIVE) },
      icon = {
        Icon(
          imageVector =
            if (activeTab == AppTab.LIVE) Icons.Rounded.LiveTv else Icons.Outlined.LiveTv,
          contentDescription = AppTab.LIVE.labelAr,
        )
      },
      label = { Text(AppTab.LIVE.labelAr) },
      colors =
        NavigationRailItemDefaults.colors(
          selectedIconColor = Color.White,
          selectedTextColor = BeinPurpleBright,
          indicatorColor = BeinPurple,
          unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
          unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
    Spacer(modifier = Modifier.height(8.dp))
    NavigationRailItem(
      selected = activeTab == AppTab.MATCHES,
      onClick = { onSelectTab(AppTab.MATCHES) },
      icon = {
        Icon(
          imageVector =
            if (activeTab == AppTab.MATCHES) Icons.Rounded.CalendarMonth
            else Icons.Outlined.CalendarMonth,
          contentDescription = AppTab.MATCHES.labelAr,
        )
      },
      label = { Text(AppTab.MATCHES.labelAr) },
      colors =
        NavigationRailItemDefaults.colors(
          selectedIconColor = Color.White,
          selectedTextColor = BeinPurpleBright,
          indicatorColor = BeinPurple,
          unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
          unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
  }
}

@Composable
private fun MiniNowPlayingStrip(
  channel: Channel,
  isPlaying: Boolean,
  onTogglePlayPause: () -> Unit,
  onExpandToPlayer: () -> Unit,
) {
  Surface(
    color = StadiumCardElevated,
    modifier =
      Modifier.fillMaxWidth()
        .border(width = 0.5.dp, color = StadiumBorder)
        .clickable(onClick = onExpandToPlayer)
        .testTag("mini_player_strip"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        ChannelLogo(channel = channel, width = 44.dp, height = 28.dp, isActive = true)
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
              text = channel.name,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = "اضغط للعودة إلى شاشة البث المباشر",
            style = MaterialTheme.typography.labelSmall,
            color = PitchEmerald,
          )
        }
      }
      IconButton(
        onClick = onTogglePlayPause,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(
          imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
          tint = Color.White,
        )
      }
    }
  }
}

@Composable
private fun PlayerSection(
  player: Player?,
  uiState: SportsUiState,
  playerState: PlayerUiState,
  viewModel: SportsViewModel,
  onOpenQualitySheet: () -> Unit,
  onOpenServerSheet: () -> Unit,
  onOpenSpeedSheet: () -> Unit,
  onOpenPlaylistSheet: () -> Unit,
  onOpenAiSheet: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    LivePlayerStage(
      player = player,
      activeChannel = uiState.activeChannel,
      allChannels = uiState.allChannels,
      playerState = playerState,
      speedMode = uiState.speedMode,
      aspectMode = uiState.aspectMode,
      isFullscreen = false,
      onTogglePlayPause = viewModel.playerController::togglePlayPause,
      onNextChannel = viewModel::selectNextChannel,
      onPreviousChannel = viewModel::selectPreviousChannel,
      onSelectChannel = viewModel::selectChannel,
      onJumpToLive = viewModel.playerController::jumpToLiveEdge,
      onToggleMute = viewModel.playerController::toggleMute,
      onToggleAspect = viewModel::toggleAspectMode,
      onToggleFullscreen = { viewModel.setFullscreen(true) },
      onOpenQualityPicker = onOpenQualitySheet,
      onOpenServerPicker = onOpenServerSheet,
      onSwitchNextServer = viewModel::switchToNextServer,
      onOpenSpeedPicker = onOpenSpeedSheet,
      onRetry = viewModel.playerController::retryCurrentChannel,
      modifier = modifier,
    )

    uiState.activeChannel?.let { active ->
      Surface(
        color = StadiumSurface,
        modifier =
          Modifier.fillMaxWidth()
            .border(width = 0.5.dp, color = StadiumBorder),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f),
            ) {
              ChannelLogo(
                channel = active,
                width = 56.dp,
                height = 38.dp,
                isActive = true,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                  Text(
                    text = active.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = "بث مباشر",
                    style = MaterialTheme.typography.labelSmall,
                    color = LiveCrimson,
                  )
                  Text(
                    text = "• ${playerState.activeResolutionLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = PitchEmerald,
                  )
                  if (playerState.estimatedBandwidthMbps > 0f) {
                    Text(
                      text = String.format("• %.1f Mbps", playerState.estimatedBandwidthMbps),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = onOpenAiSheet,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("live_ai_analyst_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.AutoAwesome,
                  contentDescription = "المحلل الرياضي الذكي",
                  tint = BeinPurpleBright,
                )
              }

              IconButton(
                onClick = onOpenPlaylistSheet,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("playlist_menu_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                  contentDescription = "استيراد قائمة M3U",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          // Quick control pills: Quality (by Internet Speed) + Server Switcher + Speed Mode
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            QuickBadgeButton(
              icon = Icons.Rounded.HighQuality,
              label = "الجودة: ${playerState.selectedQuality.badge}",
              accent = PitchEmerald,
              onClick = onOpenQualitySheet,
              testTag = "banner_quality_button",
              modifier = Modifier.weight(1f),
            )
            QuickBadgeButton(
              icon = Icons.Rounded.Dns,
              label = "السيرفر: ${playerState.activeServer?.shortTag ?: "S1"}",
              accent = PremierCyan,
              onClick = onOpenServerSheet,
              testTag = "banner_server_button",
              modifier = Modifier.weight(1f),
            )
            QuickBadgeButton(
              icon = Icons.Rounded.Bolt,
              label = uiState.speedMode.shortLabel,
              accent = TurboGold,
              onClick = onOpenSpeedSheet,
              testTag = "banner_speed_button",
              modifier = Modifier.weight(0.8f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun QuickBadgeButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  accent: Color,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    color = StadiumCardElevated,
    shape = RoundedCornerShape(10.dp),
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
        .testTag(testTag),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(15.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ChannelDirectory(
  uiState: SportsUiState,
  playerState: PlayerUiState,
  onSelectChannel: (Channel) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onFilterChange: (ChannelFilter) -> Unit,
  onSearchChange: (String) -> Unit,
  onOpenPlaylistSheet: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.SportsSoccer,
            contentDescription = null,
            tint = BeinPurpleBright,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "قنوات البث المباشر (${uiState.allChannels.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Surface(
          color = BeinPurple.copy(alpha = 0.18f),
          shape = RoundedCornerShape(8.dp),
          modifier =
            Modifier.clickable(onClick = onOpenPlaylistSheet)
              .padding(horizontal = 2.dp),
        ) {
          Text(
            text = if (uiState.isUsingCustomPlaylist) "قائمة مخصصة" else "ملف beIN 10",
            style = MaterialTheme.typography.labelMedium,
            color = BeinPurpleBright,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      OutlinedTextField(
        value = uiState.searchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("ابحث باسم القناة (مثل beIN SPORTS 1)...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث") },
        trailingIcon = {
          if (uiState.searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchChange("") }) {
              Icon(Icons.Rounded.Clear, contentDescription = "مسح البحث")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedContainerColor = StadiumCard,
            unfocusedContainerColor = StadiumCard,
            focusedBorderColor = BeinPurpleBright,
            unfocusedBorderColor = StadiumBorder,
          ),
        modifier = Modifier.fillMaxWidth().testTag("channel_search_input"),
      )

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(ChannelFilter.entries) { filter ->
          val selected = uiState.selectedFilter == filter
          FilterChip(
            selected = selected,
            onClick = { onFilterChange(filter) },
            label = {
              val countSuffix =
                when (filter) {
                  ChannelFilter.ALL -> " (${uiState.allChannels.size})"
                  ChannelFilter.FAVORITES -> " (${uiState.favoriteIds.size})"
                  ChannelFilter.BEIN -> ""
                }
              Text(filter.labelAr + countSuffix)
            },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = BeinPurple,
                selectedLabelColor = Color.White,
                containerColor = StadiumCard,
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
            modifier = Modifier.testTag("filter_chip_${filter.name}"),
          )
        }
      }
    }

    if (uiState.filteredChannels.isEmpty() && !uiState.isLoading) {
      Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(
            imageVector = Icons.Rounded.SportsSoccer,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(44.dp),
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text =
              if (uiState.selectedFilter == ChannelFilter.FAVORITES)
                "لا توجد قنوات في المفضلة بعد. اضغط على القلب لإضافة قناة."
              else "لم يتم العثور على قنوات مطابقة لبحثك.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        items(uiState.filteredChannels, key = { it.id }) { channel ->
          val isActive = channel.id == uiState.activeChannel?.id
          val isFavorite = channel.id in uiState.favoriteIds
          ChannelCard(
            channel = channel,
            isActive = isActive,
            isPlaying = isActive && playerState.isPlaying,
            isFavorite = isFavorite,
            onClick = { onSelectChannel(channel) },
            onToggleFavorite = { onToggleFavorite(channel.id) },
          )
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
      }
    }
  }
}

@Composable
private fun ChannelCard(
  channel: Channel,
  isActive: Boolean,
  isPlaying: Boolean,
  isFavorite: Boolean,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
) {
  val shape = RoundedCornerShape(16.dp)
  val borderColor = if (isActive) PitchEmerald else StadiumBorder
  val cardBrush =
    if (isActive) {
      Brush.horizontalGradient(
        colors = listOf(BeinPurple.copy(alpha = 0.28f), StadiumCardElevated)
      )
    } else {
      Brush.horizontalGradient(colors = listOf(StadiumCard, StadiumCard))
    }

  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .background(cardBrush)
        .border(width = if (isActive) 1.5.dp else 1.dp, color = borderColor, shape = shape)
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 10.dp)
        .testTag("channel_card_${channel.id}"),
  ) {
    ChannelLogo(
      channel = channel,
      width = 76.dp,
      height = 50.dp,
      isActive = isActive,
    )

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
          text = channel.name,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.height(3.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          color = if (isActive) PitchEmerald.copy(alpha = 0.2f) else StadiumCardElevated,
          shape = RoundedCornerShape(6.dp),
        ) {
          Text(
            text = channel.qualityBadge,
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (isActive) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
        Text(
          text = "${channel.groupTitle} • بث مباشر",
          style = MaterialTheme.typography.bodyMedium,
          color =
            if (isActive) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    AnimatedVisibility(visible = isActive) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(end = 4.dp),
      ) {
        NowPlayingEqualizer(isPlaying = isPlaying)
        Spacer(modifier = Modifier.width(6.dp))
      }
    }

    IconButton(
      onClick = onToggleFavorite,
      modifier =
        Modifier.minimumInteractiveComponentSize().testTag("favorite_button_${channel.id}"),
    ) {
      Icon(
        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
        contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
        tint = if (isFavorite) LiveCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun NowPlayingEqualizer(isPlaying: Boolean) {
  val transition = rememberInfiniteTransition(label = "eq")
  val bar1 by
    transition.animateFloat(
      initialValue = 0.3f,
      targetValue = if (isPlaying) 1f else 0.3f,
      animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
      label = "b1",
    )
  val bar2 by
    transition.animateFloat(
      initialValue = 0.8f,
      targetValue = if (isPlaying) 0.25f else 0.4f,
      animationSpec = infiniteRepeatable(tween(340), RepeatMode.Reverse),
      label = "b2",
    )
  val bar3 by
    transition.animateFloat(
      initialValue = 0.45f,
      targetValue = if (isPlaying) 0.95f else 0.35f,
      animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
      label = "b3",
    )

  Row(
    horizontalArrangement = Arrangement.spacedBy(2.dp),
    verticalAlignment = Alignment.Bottom,
    modifier = Modifier.height(16.dp),
  ) {
    listOf(bar1, bar2, bar3).forEach { fraction ->
      Box(
        modifier =
          Modifier.width(3.dp)
            .height((16.dp * fraction).coerceAtLeast(4.dp))
            .clip(CircleShape)
            .background(PitchEmerald)
      )
    }
  }
}

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }
