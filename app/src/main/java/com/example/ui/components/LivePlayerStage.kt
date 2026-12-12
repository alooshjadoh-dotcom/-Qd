package com.example.ui.components

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignalWifiOff
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import com.example.model.AspectResizeMode
import com.example.model.Channel
import com.example.model.SpeedMode
import com.example.player.PlayerUiState
import com.example.ui.theme.BeinPurple
import com.example.ui.theme.BeinPurpleBright
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PremierCyan
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StadiumNight
import com.example.ui.theme.TurboGold
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun LivePlayerStage(
  player: Player?,
  activeChannel: Channel?,
  allChannels: List<Channel>,
  playerState: PlayerUiState,
  speedMode: SpeedMode,
  aspectMode: AspectResizeMode,
  isFullscreen: Boolean,
  onTogglePlayPause: () -> Unit,
  onNextChannel: () -> Unit,
  onPreviousChannel: () -> Unit,
  onSelectChannel: (Channel) -> Unit,
  onJumpToLive: () -> Unit,
  onToggleMute: () -> Unit,
  onToggleAspect: () -> Unit,
  onToggleFullscreen: () -> Unit,
  onOpenQualityPicker: () -> Unit,
  onOpenServerPicker: () -> Unit,
  onSwitchNextServer: () -> Unit,
  onOpenSpeedPicker: () -> Unit,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var controlsVisible by remember { mutableStateOf(true) }

  LaunchedEffect(controlsVisible, playerState.isPlaying, activeChannel?.id, playerState.errorMessage) {
    if (controlsVisible && playerState.isPlaying && !playerState.isBuffering && playerState.errorMessage == null) {
      delay(3500L)
      controlsVisible = false
    }
  }

  val showOverlay = controlsVisible || !playerState.isPlaying || playerState.isBuffering || playerState.errorMessage != null

  Box(
    modifier =
      modifier
        .background(Color.Black)
        .pointerInput(Unit) {
          detectTapGestures(
            onTap = { controlsVisible = !controlsVisible },
            onDoubleTap = { onToggleAspect() },
          )
        }
  ) {
    if (player != null) {
      ContentFrame(
        player = player,
        modifier = Modifier.fillMaxSize(),
        contentScale = if (aspectMode == AspectResizeMode.FILL) ContentScale.Crop else ContentScale.Fit,
      )
    }

    // Buffering indicator
    if (playerState.isBuffering && playerState.errorMessage == null) {
      Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          CircularProgressIndicator(
            color = BeinPurpleBright,
            trackColor = Color.White.copy(alpha = 0.18f),
            strokeWidth = 3.5.dp,
            modifier = Modifier.size(44.dp),
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "جاري الاتصال بالسيرفر ${playerState.activeServer?.shortTag.orEmpty()}...",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
          )
        }
      }
    }

    // Error state overlay with quick server failover
    if (playerState.errorMessage != null) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(StadiumNight.copy(alpha = 0.92f))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.SignalWifiOff,
            contentDescription = "انقطاع الاتصال بالبث",
            tint = LiveCrimson,
            modifier = Modifier.size(36.dp),
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = playerState.errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(12.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = onSwitchNextServer,
              colors = ButtonDefaults.buttonColors(containerColor = PremierCyan),
              modifier = Modifier.testTag("player_failover_server_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("تبديل السيرفر")
            }
            OutlinedButton(
              onClick = onRetry,
              colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
              modifier = Modifier.testTag("player_retry_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("إعادة")
            }
          }
        }
      }
    }

    // Broadcast HUD Controls Overlay
    AnimatedVisibility(
      visible = showOverlay && playerState.errorMessage == null,
      enter = fadeIn(tween(180)),
      exit = fadeOut(tween(220)),
      modifier = Modifier.fillMaxSize(),
    ) {
      val safeModifier =
        if (isFullscreen) {
          Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
        } else {
          Modifier.fillMaxSize()
        }

      Box(modifier = safeModifier) {
        // Top gradient scrim
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(82.dp)
              .align(Alignment.TopCenter)
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color.Black.copy(alpha = 0.80f), Color.Transparent)
                )
              )
        )

        // Bottom gradient scrim
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(if (isFullscreen) 148.dp else 90.dp)
              .align(Alignment.BottomCenter)
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                )
              )
        )

        // Top HUD row
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .align(Alignment.TopCenter)
              .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            if (activeChannel != null) {
              ChannelLogo(
                channel = activeChannel,
                width = 48.dp,
                height = 32.dp,
                isActive = true,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                  Text(
                    text = activeChannel.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  LivePulseBadge(onClick = onJumpToLive)
                  Text(
                    text = playerState.activeResolutionLabel,
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = PitchEmerald,
                  )
                  if (playerState.estimatedBandwidthMbps > 0f) {
                    Text(
                      text = String.format("• %.1f Mbps", playerState.estimatedBandwidthMbps),
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White.copy(alpha = 0.78f),
                    )
                  }
                }
              }
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onToggleMute,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("player_mute_button"),
            ) {
              Icon(
                imageVector =
                  if (playerState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                  else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = if (playerState.isMuted) "تشغيل الصوت" else "كتم الصوت",
                tint = Color.White,
              )
            }
          }
        }

        // Center Transport Controls
        Row(
          modifier = Modifier.align(Alignment.Center),
          horizontalArrangement = Arrangement.spacedBy(24.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            onClick = onPreviousChannel,
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.55f),
            modifier = Modifier.size(48.dp).testTag("player_prev_channel_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "القناة السابقة",
                tint = Color.White,
                modifier = Modifier.size(26.dp),
              )
            }
          }

          Surface(
            onClick = onTogglePlayPause,
            shape = CircleShape,
            color = BeinPurple.copy(alpha = 0.92f),
            modifier =
              Modifier.size(60.dp)
                .border(1.5.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                .testTag("player_play_pause_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector =
                  if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playerState.isPlaying) "إيقاف مؤقت" else "تشغيل",
                tint = Color.White,
                modifier = Modifier.size(34.dp),
              )
            }
          }

          Surface(
            onClick = onNextChannel,
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.55f),
            modifier = Modifier.size(48.dp).testTag("player_next_channel_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "القناة التالية",
                tint = Color.White,
                modifier = Modifier.size(26.dp),
              )
            }
          }
        }

        // Bottom Controls & Fullscreen Channel Strip
        Column(
          modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
        ) {
          if (isFullscreen && allChannels.isNotEmpty()) {
            LazyRow(
              contentPadding = PaddingValues(horizontal = 12.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            ) {
              items(allChannels, key = { it.id }) { ch ->
                val selected = ch.id == activeChannel?.id
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier =
                    Modifier.clip(RoundedCornerShape(10.dp))
                      .background(
                        if (selected) BeinPurple.copy(alpha = 0.9f)
                        else Color.Black.copy(alpha = 0.65f)
                      )
                      .border(
                        width = 1.dp,
                        color = if (selected) PitchEmerald else Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp),
                      )
                      .clickable { onSelectChannel(ch) }
                      .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                  ChannelLogo(channel = ch, width = 36.dp, height = 24.dp, isActive = selected)
                  Spacer(modifier = Modifier.width(6.dp))
                  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                      text = ch.name,
                      style = MaterialTheme.typography.labelMedium,
                      color = Color.White,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              OverlayActionChip(
                icon = Icons.Rounded.HighQuality,
                label = playerState.selectedQuality.badge,
                tint = PitchEmerald,
                onClick = onOpenQualityPicker,
                testTag = "player_quality_button",
              )

              OverlayActionChip(
                icon = Icons.Rounded.Dns,
                label = playerState.activeServer?.shortTag ?: "S1",
                tint = PremierCyan,
                onClick = onOpenServerPicker,
                testTag = "player_server_button",
              )

              OverlayActionChip(
                icon = Icons.Rounded.Bolt,
                label = speedMode.shortLabel,
                tint = TurboGold,
                onClick = onOpenSpeedPicker,
                testTag = "player_speed_button",
              )
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              IconButton(
                onClick = onToggleAspect,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("player_aspect_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.AspectRatio,
                  contentDescription = "تغيير أبعاد العرض (${aspectMode.labelAr})",
                  tint = Color.White,
                )
              }

              IconButton(
                onClick = onToggleFullscreen,
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("player_fullscreen_button"),
              ) {
                Icon(
                  imageVector =
                    if (isFullscreen) Icons.Rounded.FullscreenExit
                    else Icons.Rounded.Fullscreen,
                  contentDescription = if (isFullscreen) "تصغير الشاشة" else "ملء الشاشة",
                  tint = Color.White,
                  modifier = Modifier.size(26.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LivePulseBadge(onClick: () -> Unit) {
  val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
  val pulseAlpha by
    infiniteTransition.animateFloat(
      initialValue = 1f,
      targetValue = 0.25f,
      animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
      label = "pulse_alpha",
    )

  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      Modifier.clip(RoundedCornerShape(6.dp))
        .background(LiveCrimson.copy(alpha = 0.90f))
        .clickable(onClick = onClick)
        .padding(horizontal = 6.dp, vertical = 2.dp),
  ) {
    Box(
      modifier =
        Modifier.size(6.dp)
          .alpha(pulseAlpha)
          .clip(CircleShape)
          .background(Color.White)
    )
    Spacer(modifier = Modifier.width(4.dp))
    Text(
      text = "مباشر",
      style = MaterialTheme.typography.labelSmall,
      color = Color.White,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun OverlayActionChip(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  tint: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = Color.Black.copy(alpha = 0.68f),
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(10.dp))
        .testTag(testTag),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(15.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
      )
    }
  }
}
