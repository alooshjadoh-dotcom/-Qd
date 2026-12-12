package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.AiAnalystUiState
import com.example.ui.AiInferenceState
import com.example.ui.theme.BeinPurple
import com.example.ui.theme.BeinPurpleBright
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumCard
import com.example.ui.theme.StadiumCardElevated
import com.example.ui.theme.StadiumSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAnalystSheet(
  aiState: AiAnalystUiState,
  onAskQuestion: (String) -> Unit,
  onClearChat: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var promptInput by remember { mutableStateOf("") }
  val listState = rememberLazyListState()

  val quickPrompts = remember {
    listOf(
      "ما هي أقوى مباريات اليوم؟",
      "اقترح لي جودة البث الأنسب لسرعتي",
      "تحليل سريع لدوري أبطال أوروبا",
    )
  }

  LaunchedEffect(aiState.turns.size, aiState.inferenceState) {
    val totalItems = aiState.turns.size + if (aiState.inferenceState !is AiInferenceState.Idle) 1 else 0
    if (totalItems > 0) {
      listState.animateScrollToItem(totalItems - 1)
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
          .fillMaxHeight(0.84f)
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 16.dp)
          .padding(bottom = 12.dp),
    ) {
      // Sheet Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(BeinPurple.copy(alpha = 0.25f))
                .border(1.dp, BeinPurpleBright.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = BeinPurpleBright,
              modifier = Modifier.size(20.dp),
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = "المحلل الرياضي الذكي",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "تحليلات المباريات وتوصيات البث المباشر",
              style = MaterialTheme.typography.labelSmall,
              color = PitchEmerald,
            )
          }
        }

        if (aiState.turns.isNotEmpty()) {
          IconButton(
            onClick = onClearChat,
            modifier = Modifier.testTag("ai_clear_chat_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "مسح المحادثة",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Quick Suggestions when idle or empty
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        items(quickPrompts) { suggestion ->
          Surface(
            color = StadiumCardElevated,
            shape = RoundedCornerShape(10.dp),
            modifier =
              Modifier.border(1.dp, StadiumBorder, RoundedCornerShape(10.dp))
                .clickable { onAskQuestion(suggestion) },
          ) {
            Text(
              text = suggestion,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Messages List
      LazyColumn(
        state = listState,
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f).fillMaxWidth(),
      ) {
        if (aiState.turns.isEmpty() && aiState.inferenceState is AiInferenceState.Idle) {
          item {
            Surface(
              color = StadiumCard,
              shape = RoundedCornerShape(14.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .border(1.dp, StadiumBorder, RoundedCornerShape(14.dp)),
            ) {
              Text(
                text =
                  "مرحباً! يمكنك سؤالي عن تحليل أي مباراة اليوم، التشكيلات المتوقعة، أبرز اللاعبين، أو اختيار جودة البث الأنسب لاتصالك.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(14.dp),
              )
            }
          }
        }

        items(aiState.turns, key = { it.id }) { turn ->
          AiTurnBubble(isUser = turn.isUser, text = turn.text)
        }

        when (val inf = aiState.inferenceState) {
          is AiInferenceState.Loading -> {
            item {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                  Modifier.clip(RoundedCornerShape(14.dp))
                    .background(StadiumCard)
                    .border(1.dp, StadiumBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
              ) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.2.dp,
                  color = BeinPurpleBright,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = "جاري إعداد التحليل الرياضي...",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
          is AiInferenceState.Streaming -> {
            item {
              AiTurnBubble(isUser = false, text = inf.text)
            }
          }
          is AiInferenceState.Error -> {
            item {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(LiveCrimson.copy(alpha = 0.14f))
                    .border(1.dp, LiveCrimson.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ErrorOutline,
                  contentDescription = null,
                  tint = LiveCrimson,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = inf.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White,
                )
              }
            }
          }
          else -> Unit
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Input Bar
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        OutlinedTextField(
          value = promptInput,
          onValueChange = { promptInput = it },
          placeholder = { Text("اسأل المحلل الرياضي...") },
          maxLines = 3,
          shape = RoundedCornerShape(14.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = StadiumCard,
              unfocusedContainerColor = StadiumCard,
              focusedBorderColor = BeinPurpleBright,
              unfocusedBorderColor = StadiumBorder,
            ),
          modifier = Modifier.weight(1f).testTag("ai_prompt_input"),
        )

        val isBusy =
          aiState.inferenceState is AiInferenceState.Loading ||
            aiState.inferenceState is AiInferenceState.Streaming

        Surface(
          onClick = {
            if (promptInput.isNotBlank() && !isBusy) {
              val q = promptInput
              promptInput = ""
              onAskQuestion(q)
            }
          },
          shape = RoundedCornerShape(14.dp),
          color = if (promptInput.isNotBlank() && !isBusy) BeinPurple else StadiumCardElevated,
          modifier = Modifier.size(52.dp).testTag("ai_send_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Send,
              contentDescription = "إرسال",
              tint = if (promptInput.isNotBlank() && !isBusy) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AiTurnBubble(isUser: Boolean, text: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
  ) {
    Surface(
      color = if (isUser) BeinPurple.copy(alpha = 0.28f) else StadiumCard,
      shape = RoundedCornerShape(14.dp),
      modifier =
        Modifier.fillMaxWidth(if (isUser) 0.86f else 0.96f)
          .border(
            width = 1.dp,
            color = if (isUser) BeinPurpleBright.copy(alpha = 0.5f) else StadiumBorder,
            shape = RoundedCornerShape(14.dp),
          ),
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(12.dp),
      )
    }
  }
}
