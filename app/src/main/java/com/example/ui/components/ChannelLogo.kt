package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.model.Channel
import com.example.model.ChannelBrand
import com.example.ui.theme.BeinPurple
import com.example.ui.theme.BeinPurpleBright
import com.example.ui.theme.BeinPurpleDeep
import com.example.ui.theme.BeinPurpleGlow
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PremierCyan
import com.example.ui.theme.PremierNavy
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StadiumCardElevated

@Composable
fun ChannelLogo(
  channel: Channel,
  modifier: Modifier = Modifier,
  width: Dp = 68.dp,
  height: Dp = 46.dp,
  isActive: Boolean = false,
) {
  val shape = RoundedCornerShape(12.dp)
  val borderColor =
    if (isActive) PitchEmerald else Color.White.copy(alpha = 0.14f)

  // Force LTR inside channel logos so "beIN 1" / "PS" marks never mirror in RTL Arabic layout
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Box(
      modifier =
        modifier
          .size(width = width, height = height)
          .clip(shape)
          .border(width = if (isActive) 1.5.dp else 1.dp, color = borderColor, shape = shape),
      contentAlignment = Alignment.Center,
    ) {
      if (!channel.logoUrl.isNullOrBlank()) {
        SubcomposeAsyncImage(
          model = channel.logoUrl,
          contentDescription = "شعار ${channel.name}",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().background(StadiumCardElevated),
          error = { BrandLogoVector(channel = channel) },
          loading = { BrandLogoVector(channel = channel) },
        )
      } else {
        BrandLogoVector(channel = channel)
      }
    }
  }
}

@Composable
private fun BrandLogoVector(channel: Channel) {
  when (channel.brand) {
    ChannelBrand.BEIN_SPORTS -> BeinSportsLogoBadge(channelNumber = channel.channelNumber)
    ChannelBrand.PREMIER_SPORTS -> PremierSportsLogoBadge()
    ChannelBrand.GENERIC_SPORT -> GenericSportLogoBadge(name = channel.name)
  }
}

@Composable
private fun BeinSportsLogoBadge(channelNumber: Int?) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.linearGradient(
            colors = listOf(BeinPurpleBright, BeinPurple, BeinPurpleDeep),
            start = Offset(0f, 0f),
            end = Offset(220f, 160f),
          )
        )
  ) {
    // Subtle diagonal broadcast ribbon highlight
    Canvas(modifier = Modifier.fillMaxSize()) {
      val path =
        Path().apply {
          moveTo(size.width * 0.58f, 0f)
          lineTo(size.width, 0f)
          lineTo(size.width, size.height)
          lineTo(size.width * 0.42f, size.height)
          close()
        }
      drawPath(path = path, color = Color.White.copy(alpha = 0.10f))
      drawCircle(
        color = BeinPurpleGlow.copy(alpha = 0.18f),
        radius = size.minDimension * 0.55f,
        center = Offset(size.width * 0.15f, size.height * 0.15f),
      )
    }

    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(verticalArrangement = Arrangement.Center) {
        Text(
          text = "beIN",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 13.sp,
          lineHeight = 13.sp,
          color = Color.White,
          maxLines = 1,
        )
        Box(
          modifier =
            Modifier.padding(top = 1.dp)
              .clip(RoundedCornerShape(3.dp))
              .background(Color.White.copy(alpha = 0.22f))
              .padding(horizontal = 3.dp, vertical = 0.5.dp)
        ) {
          Text(
            text = "SPORTS",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 6.5.sp,
            lineHeight = 7.sp,
            color = Color.White,
            letterSpacing = 0.4.sp,
            maxLines = 1,
          )
        }
      }

      if (channelNumber != null) {
        Box(
          modifier =
            Modifier.size(22.dp)
              .clip(RoundedCornerShape(7.dp))
              .background(Color.White),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = channelNumber.toString(),
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 13.sp,
            color = BeinPurpleDeep,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun PremierSportsLogoBadge() {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.linearGradient(
            colors = listOf(PremierCyan, PremierNavy, Color(0xFF06102A)),
            start = Offset(0f, 0f),
            end = Offset(220f, 160f),
          )
        ),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawLine(
        color = Color.White.copy(alpha = 0.16f),
        start = Offset(0f, size.height * 0.85f),
        end = Offset(size.width, size.height * 0.2f),
        strokeWidth = 3f,
      )
    }
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = "P",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Black,
          fontSize = 15.sp,
          color = Color.White,
        )
        Spacer(modifier = Modifier.width(1.dp))
        Text(
          text = "S",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Black,
          fontSize = 15.sp,
          color = Color(0xFF7DD3FC),
        )
      }
      Text(
        text = "PREMIER",
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 6.5.sp,
        lineHeight = 7.sp,
        color = Color.White.copy(alpha = 0.9f),
        letterSpacing = 0.6.sp,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun GenericSportLogoBadge(name: String) {
  val initials =
    name
      .split(" ")
      .filter { it.isNotBlank() }
      .take(2)
      .joinToString("") { it.first().uppercaseChar().toString() }
      .ifBlank { "TV" }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.linearGradient(
            colors = listOf(Color(0xFF1E293B), Color(0xFF0F172A)),
          )
        ),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 4.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.LiveTv,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = initials,
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Clip,
      )
    }
  }
}
