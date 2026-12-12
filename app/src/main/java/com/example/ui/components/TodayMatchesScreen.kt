package com.example.ui.components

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.model.FootballMatch
import com.example.model.MatchStatus
import com.example.ui.MatchFilter
import com.example.ui.MatchesUiState
import com.example.ui.theme.BeinPurple
import com.example.ui.theme.BeinPurpleBright
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumCard
import com.example.ui.theme.StadiumCardElevated
import com.example.ui.theme.StadiumNight
import com.example.ui.theme.TurboGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TodayMatchesScreen(
  matchesState: MatchesUiState,
  onSelectFilter: (MatchFilter) -> Unit,
  onRefresh: () -> Unit,
  onWatchMatch: (FootballMatch) -> Unit,
  onAnalyzeMatch: (FootballMatch) -> Unit,
  onOpenAiChat: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val todayFormatted = remember {
    SimpleDateFormat("EEEE • d MMMM yyyy", Locale.forLanguageTag("ar")).format(Date())
  }

  Column(modifier = modifier.fillMaxSize().background(StadiumNight)) {
    // Header & Filter Bar
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.CalendarToday,
              contentDescription = null,
              tint = BeinPurpleBright,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "جدول مباريات اليوم",
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          Text(
            text = todayFormatted,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(
            onClick = onOpenAiChat,
            color = BeinPurple.copy(alpha = 0.22f),
            shape = RoundedCornerShape(10.dp),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .border(1.dp, BeinPurpleBright.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .testTag("matches_ai_analyst_button"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = BeinPurpleBright,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = "المحلل الذكي",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
            }
          }
          Spacer(modifier = Modifier.width(4.dp))
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("refresh_matches_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "تحديث جدول المباريات",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(MatchFilter.entries) { filter ->
          val count =
            when (filter) {
              MatchFilter.ALL -> matchesState.allMatches.size
              MatchFilter.LIVE -> matchesState.allMatches.count { it.status == MatchStatus.LIVE }
              MatchFilter.UPCOMING ->
                matchesState.allMatches.count { it.status == MatchStatus.UPCOMING }
              MatchFilter.FINISHED ->
                matchesState.allMatches.count { it.status == MatchStatus.FINISHED }
            }
          val selected = matchesState.selectedFilter == filter
          FilterChip(
            selected = selected,
            onClick = { onSelectFilter(filter) },
            label = { Text("${filter.labelAr} ($count)") },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = BeinPurple,
                selectedLabelColor = Color.White,
                containerColor = StadiumCard,
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
            modifier = Modifier.testTag("match_filter_${filter.name}"),
          )
        }
      }
    }

    when {
      matchesState.isLoading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = BeinPurpleBright)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "جاري تحميل جدول مباريات اليوم...",
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      matchesState.errorMessage != null && matchesState.allMatches.isEmpty() -> {
        Box(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = Icons.Rounded.SportsSoccer,
              contentDescription = null,
              tint = LiveCrimson,
              modifier = Modifier.size(44.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = matchesState.errorMessage,
              style = MaterialTheme.typography.bodyLarge,
              textAlign = TextAlign.Center,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
              onClick = onRefresh,
              colors = ButtonDefaults.buttonColors(containerColor = BeinPurple),
            ) {
              Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("إعادة المحاولة")
            }
          }
        }
      }

      matchesState.filteredMatches.isEmpty() -> {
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
              text = "لا توجد مباريات في هذا التصنيف اليوم.",
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      else -> {
        LazyColumn(
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(matchesState.filteredMatches, key = { it.id }) { match ->
            MatchScheduleCard(
              match = match,
              onWatchClick = { onWatchMatch(match) },
              onAnalyzeClick = { onAnalyzeMatch(match) },
            )
          }
          item { Spacer(modifier = Modifier.height(16.dp)) }
        }
      }
    }
  }
}

@Composable
private fun MatchScheduleCard(
  match: FootballMatch,
  onWatchClick: () -> Unit,
  onAnalyzeClick: () -> Unit,
) {
  val isLive = match.status == MatchStatus.LIVE
  val shape = RoundedCornerShape(18.dp)
  val borderColor = if (isLive) LiveCrimson.copy(alpha = 0.7f) else StadiumBorder

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .background(
          if (isLive) {
            Brush.verticalGradient(
              colors = listOf(BeinPurple.copy(alpha = 0.22f), StadiumCard)
            )
          } else {
            Brush.verticalGradient(colors = listOf(StadiumCard, StadiumCard))
          }
        )
        .border(width = if (isLive) 1.5.dp else 1.dp, color = borderColor, shape = shape)
        .clickable(onClick = onWatchClick)
        .padding(14.dp)
        .testTag("match_card_${match.id}"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Top row: League + Status / Time badge
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Surface(
        color = StadiumCardElevated,
        shape = RoundedCornerShape(8.dp),
      ) {
        Text(
          text = match.leagueNameAr,
          style = MaterialTheme.typography.labelMedium,
          color = BeinPurpleBright,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }

      MatchStatusBadge(match = match)
    }

    // Center row: Home Team vs Kickoff/Score vs Away Team
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      TeamBadgeColumn(
        teamName = match.homeTeam,
        logoUrl = match.homeLogoUrl,
        modifier = Modifier.weight(1f),
      )

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 10.dp),
      ) {
        if (match.status == MatchStatus.UPCOMING) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = null,
              tint = PitchEmerald,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = match.kickOffTimeFormatted,
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 18.sp,
              color = Color.White,
            )
          }
          Text(
            text = "بتوقيتك المحلي",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
              text = "${match.homeScore ?: "0"} - ${match.awayScore ?: "0"}",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Black,
              fontSize = 22.sp,
              color = if (isLive) PitchEmerald else Color.White,
            )
          }
          Text(
            text = match.kickOffTimeFormatted,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      TeamBadgeColumn(
        teamName = match.awayTeam,
        logoUrl = match.awayLogoUrl,
        modifier = Modifier.weight(1f),
      )
    }

    HorizontalDivider(color = StadiumBorder, thickness = 0.8.dp)

    // Bottom row: Commentator + Broadcasting Channel Logo & Name + Watch button
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.weight(1f),
      ) {
        // Commentator
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = "المعلق الصوتي",
            tint = TurboGold,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = "المعلق: ${match.commentator}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        // Broadcasting channel with ChannelLogo + Name
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (match.channel != null) {
            ChannelLogo(
              channel = match.channel,
              width = 40.dp,
              height = 26.dp,
              isActive = isLive,
            )
            Spacer(modifier = Modifier.width(7.dp))
          }
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
              text = match.channel?.name ?: match.fallbackChannelName,
              style = MaterialTheme.typography.labelLarge,
              color = PitchEmerald,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          onClick = onAnalyzeClick,
          color = StadiumCardElevated,
          shape = RoundedCornerShape(10.dp),
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .border(1.dp, BeinPurpleBright.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
              .testTag("analyze_match_${match.id}"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = "تحليل المباراة بالذكاء الاصطناعي",
              tint = BeinPurpleBright,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "تحليل",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
            )
          }
        }

        Surface(
          onClick = onWatchClick,
          color = if (isLive) LiveCrimson else BeinPurple,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("watch_match_${match.id}"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (isLive) "شاهد" else "القناة",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TeamBadgeColumn(
  teamName: String,
  logoUrl: String?,
  modifier: Modifier = Modifier,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
    modifier = modifier,
  ) {
    Box(
      modifier =
        Modifier.size(44.dp)
          .clip(CircleShape)
          .background(StadiumCardElevated)
          .border(1.dp, StadiumBorder, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      if (!logoUrl.isNullOrBlank()) {
        SubcomposeAsyncImage(
          model = logoUrl,
          contentDescription = teamName,
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(30.dp),
          error = {
            Icon(
              imageVector = Icons.Rounded.Shield,
              contentDescription = null,
              tint = BeinPurpleBright,
              modifier = Modifier.size(22.dp),
            )
          },
        )
      } else {
        Icon(
          imageVector = Icons.Rounded.Shield,
          contentDescription = null,
          tint = BeinPurpleBright,
          modifier = Modifier.size(22.dp),
        )
      }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
      Text(
        text = teamName,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun MatchStatusBadge(match: FootballMatch) {
  when (match.status) {
    MatchStatus.LIVE -> {
      val transition = rememberInfiniteTransition(label = "match_live")
      val alpha by
        transition.animateFloat(
          initialValue = 1f,
          targetValue = 0.25f,
          animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
          label = "match_live_alpha",
        )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
          Modifier.clip(RoundedCornerShape(8.dp))
            .background(LiveCrimson.copy(alpha = 0.20f))
            .border(1.dp, LiveCrimson.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
      ) {
        Box(
          modifier =
            Modifier.size(7.dp)
              .alpha(alpha)
              .clip(CircleShape)
              .background(LiveCrimson)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
          text = match.statusDetailAr,
          style = MaterialTheme.typography.labelSmall,
          color = LiveCrimson,
        )
      }
    }
    MatchStatus.UPCOMING -> {
      Surface(
        color = PitchEmerald.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp),
      ) {
        Text(
          text = match.statusDetailAr,
          style = MaterialTheme.typography.labelSmall,
          color = PitchEmerald,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }
    MatchStatus.FINISHED -> {
      Surface(
        color = StadiumCardElevated,
        shape = RoundedCornerShape(8.dp),
      ) {
        Text(
          text = match.statusDetailAr,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }
  }
}
