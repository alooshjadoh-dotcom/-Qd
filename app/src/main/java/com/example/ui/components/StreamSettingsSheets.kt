package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.QualityOption
import com.example.model.ServerHealthStatus
import com.example.model.SpeedMode
import com.example.model.StreamServer
import com.example.player.PlayerUiState
import com.example.ui.theme.BeinPurple
import com.example.ui.theme.BeinPurpleBright
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PremierCyan
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumCard
import com.example.ui.theme.StadiumCardElevated
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.TurboGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QualityPickerSheet(
  playerState: PlayerUiState,
  onSelectQuality: (QualityOption) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = StadiumSurface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.HighQuality,
            contentDescription = null,
            tint = PitchEmerald,
            modifier = Modifier.size(24.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "اختيار الجودة حسب سرعة الإنترنت",
            style = MaterialTheme.typography.titleLarge,
          )
        }
      }

      // Live Internet Speed Banner
      Surface(
        color = StadiumCardElevated,
        shape = RoundedCornerShape(12.dp),
        modifier =
          Modifier.fillMaxWidth()
            .border(1.dp, PitchEmerald.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Rounded.NetworkCheck,
              contentDescription = null,
              tint = PitchEmerald,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = playerState.speedTierSummaryAr,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          if (playerState.videoHeight > 0) {
            Surface(
              color = PitchEmerald.copy(alpha = 0.16f),
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = playerState.activeResolutionLabel,
                style = MaterialTheme.typography.labelSmall,
                color = PitchEmerald,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(2.dp))

      val recommendedId = playerState.recommendedQualityId

      playerState.availableQualities.forEach { option ->
        val isSelected = option.id == playerState.selectedQuality.id
        val isRecommended = option.id == recommendedId && option.id != QualityOption.Auto.id
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(if (isSelected) PitchEmerald.copy(alpha = 0.10f) else StadiumCard)
              .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) PitchEmerald else StadiumBorder,
                shape = RoundedCornerShape(14.dp),
              )
              .clickable {
                onSelectQuality(option)
                onDismiss()
              }
              .padding(horizontal = 14.dp, vertical = 12.dp)
              .testTag("quality_option_${option.id}"),
        ) {
          Surface(
            color = if (isSelected) PitchEmerald.copy(alpha = 0.22f) else StadiumCardElevated,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = option.badge,
              style = MaterialTheme.typography.labelMedium,
              color = if (isSelected) PitchEmerald else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = option.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              if (isRecommended) {
                Surface(
                  color = TurboGold.copy(alpha = 0.20f),
                  shape = RoundedCornerShape(6.dp),
                ) {
                  Text(
                    text = "مناسب لسرعتك",
                    style = MaterialTheme.typography.labelSmall,
                    color = TurboGold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
            }
            Text(
              text = option.subtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Icon(
            imageVector =
              if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isSelected) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerPickerSheet(
  playerState: PlayerUiState,
  onSelectServer: (StreamServer) -> Unit,
  onSwitchNextServer: () -> Unit,
  onProbeServers: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  LaunchedEffect(Unit) {
    if (playerState.serverProbes.isEmpty()) {
      onProbeServers()
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = StadiumSurface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Dns,
            contentDescription = null,
            tint = PremierCyan,
            modifier = Modifier.size(24.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "التبديل السريع بين السيرفرات",
            style = MaterialTheme.typography.titleLarge,
          )
        }
        TextButton(
          onClick = onProbeServers,
          modifier = Modifier.testTag("probe_servers_button"),
        ) {
          Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("فحص السرعة")
        }
      }

      Text(
        text = "إذا واجهت تقطيعاً أثناء المباراة، بدّل فوراً إلى سيرفر احتياطي لضمان ثبات البث.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      playerState.availableServers.forEach { server ->
        val isSelected = server.id == playerState.activeServer?.id
        val probe = playerState.serverProbes[server.id]

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(if (isSelected) PremierCyan.copy(alpha = 0.14f) else StadiumCard)
              .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) PremierCyan else StadiumBorder,
                shape = RoundedCornerShape(14.dp),
              )
              .clickable {
                onSelectServer(server)
                onDismiss()
              }
              .padding(horizontal = 14.dp, vertical = 12.dp)
              .testTag("server_option_${server.id}"),
        ) {
          Surface(
            color = if (isSelected) PremierCyan.copy(alpha = 0.25f) else StadiumCardElevated,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = server.shortTag,
              style = MaterialTheme.typography.labelMedium,
              color = if (isSelected) PremierCyan else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }

          Spacer(modifier = Modifier.width(12.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = server.labelAr,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = server.descriptionAr,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (probe != null) {
              Spacer(modifier = Modifier.height(4.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                when (probe.status) {
                  ServerHealthStatus.CHECKING -> {
                    CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.8.dp)
                    Text(
                      text = "جاري فحص الاستجابة...",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  ServerHealthStatus.ONLINE -> {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(PitchEmerald))
                    Text(
                      text = "متاح • استجابة ${probe.latencyMs ?: 0} ms",
                      style = MaterialTheme.typography.labelSmall,
                      color = PitchEmerald,
                    )
                  }
                  ServerHealthStatus.SLOW -> {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(TurboGold))
                    Text(
                      text = "بطيء نسبياً • ${probe.latencyMs ?: 0} ms",
                      style = MaterialTheme.typography.labelSmall,
                      color = TurboGold,
                    )
                  }
                  ServerHealthStatus.OFFLINE -> {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(LiveCrimson))
                    Text(
                      text = "غير متاح حالياً",
                      style = MaterialTheme.typography.labelSmall,
                      color = LiveCrimson,
                    )
                  }
                  ServerHealthStatus.UNKNOWN -> Unit
                }
              }
            }
          }

          Icon(
            imageVector =
              if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isSelected) PremierCyan else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (playerState.availableServers.size > 1) {
        Button(
          onClick = {
            onSwitchNextServer()
            onDismiss()
          },
          colors = ButtonDefaults.buttonColors(containerColor = BeinPurple),
          modifier = Modifier.fillMaxWidth().testTag("quick_switch_next_server_button"),
        ) {
          Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("تبديل سريع للسيرفر التالي")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedModeSheet(
  currentMode: SpeedMode,
  onSelectMode: (SpeedMode) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = StadiumSurface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.Bolt,
          contentDescription = null,
          tint = TurboGold,
          modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "إعدادات السرعة وزمن التأخير",
          style = MaterialTheme.typography.titleLarge,
        )
      }

      Text(
        text = "تحكم في سرعة استجابة المشغل وحجم التخزين المؤقت للبث المباشر.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(modifier = Modifier.height(4.dp))

      SpeedMode.entries.forEach { mode ->
        val isSelected = mode == currentMode
        Surface(
          color = if (isSelected) BeinPurple.copy(alpha = 0.22f) else StadiumCard,
          shape = RoundedCornerShape(14.dp),
          modifier =
            Modifier.fillMaxWidth()
              .border(
                width = 1.dp,
                color = if (isSelected) BeinPurpleBright else StadiumBorder,
                shape = RoundedCornerShape(14.dp),
              )
              .clickable {
                onSelectMode(mode)
                onDismiss()
              }
              .testTag("speed_mode_${mode.name}"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = mode.titleAr,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = mode.subtitleAr,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
              imageVector =
                if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
              contentDescription = null,
              tint = if (isSelected) BeinPurpleBright else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistSourceSheet(
  isUsingCustom: Boolean,
  isImporting: Boolean,
  onImportUrl: (String) -> Unit,
  onPickLocalFile: () -> Unit,
  onResetDefault: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var urlInput by remember { mutableStateOf("") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = StadiumSurface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "إدارة قائمة القنوات (M3U)",
        style = MaterialTheme.typography.titleLarge,
      )
      Text(
        text = "القائمة المدمجة لقنوات بي ان سبورت جاهزة وتعمل تلقائياً. يمكنك أيضاً استيراد ملف M3U إضافي.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      OutlinedTextField(
        value = urlInput,
        onValueChange = { urlInput = it },
        label = { Text("رابط قائمة M3U") },
        placeholder = { Text("https://example.com/channels.m3u") },
        singleLine = true,
        leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
        modifier = Modifier.fillMaxWidth().testTag("playlist_url_input"),
      )

      Button(
        onClick = {
          onImportUrl(urlInput)
          onDismiss()
        },
        enabled = urlInput.isNotBlank() && !isImporting,
        colors = ButtonDefaults.buttonColors(containerColor = BeinPurple),
        modifier = Modifier.fillMaxWidth().testTag("import_url_button"),
      ) {
        if (isImporting) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        } else {
          Text("تحميل القائمة من الرابط")
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = {
            onDismiss()
            onPickLocalFile()
          },
          modifier = Modifier.weight(1f).testTag("pick_m3u_file_button"),
        ) {
          Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("اختيار ملف M3U")
        }

        if (isUsingCustom) {
          OutlinedButton(
            onClick = {
              onResetDefault()
              onDismiss()
            },
            modifier = Modifier.weight(1f).testTag("reset_default_playlist_button"),
          ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("القائمة الأصلية")
          }
        }
      }
    }
  }
}
