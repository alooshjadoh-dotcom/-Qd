package com.example.ai

import android.util.Log
import com.example.model.FootballMatch
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "FootballAiAnalyst"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES =
  listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
  )

data class AiChatTurn(
  val id: String,
  val isUser: Boolean,
  val text: String,
)

class FootballAiAnalyst {
  private val sharedInstruction: Content = content {
    text(
      """
      أنت محلل كرة قدم رياضي محترف ومتخصص في تغطية مباريات بي إن سبورت (beIN SPORTS) والبطولات الأوروبية والعربية.
      أجب دائماً باللغة العربية الواضحة وبأسلوب تحليلي رياضي منظم ومختصر ومفيد.
      عند تحليل مباراة، ركّز على: قراءة تكتيكية سريعة، مفاتيح اللعب وأبرز النجوم، والتوقع المتوازن.
      لا تخترع نتائج مباريات غير معروفة؛ إذا سُئلت عن معلومات غير متوفرة في السياق، وضّح ذلك بأمانة.
      """.trimIndent()
    )
  }

  private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig =
        generationConfig {
          maxOutputTokens = 2048
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
      systemInstruction = sharedInstruction,
    )

  private val primaryModel: GenerativeModel by lazy {
    createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
  }

  private val fallbackModel: GenerativeModel by lazy {
    createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  suspend fun streamMatchAnalysis(
    match: FootballMatch,
    onChunk: (String) -> Unit,
  ): String {
    val channelName = match.channel?.name ?: match.fallbackChannelName
    val scoreInfo =
      if (match.homeScore != null && match.awayScore != null) {
        "النتيجة الحالية: ${match.homeTeam} ${match.homeScore} - ${match.awayScore} ${match.awayTeam}."
      } else {
        "موعد المباراة: ${match.kickOffTimeFormatted} (${match.statusDetailAr})."
      }

    val prompt =
      """
      قدّم تحليلاً رياضياً سريعاً ومنظماً للمباراة التالية:
      - البطولة: ${match.leagueNameAr}
      - الفريقان: ${match.homeTeam} ضد ${match.awayTeam}
      - الحالة: $scoreInfo
      - القناة الناقلة: $channelName
      - المعلق: ${match.commentator}

      اذكر باختصار:
      1. طابع المواجهة والأسلوب التكتيكي المتوقع
      2. أبرز نقاط القوة واللاعبين المؤثرين
      3. التوقع الفني للمباراة
      """.trimIndent()

    return runWithFallback { model ->
      val accumulated = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          accumulated.append(delta)
          onChunk(accumulated.toString())
        }
      }
      accumulated.toString()
    }
  }

  suspend fun streamChatReply(
    historyTurns: List<AiChatTurn>,
    userMessage: String,
    contextSummary: String,
    onChunk: (String) -> Unit,
  ): String {
    val history =
      buildList {
        if (contextSummary.isNotBlank()) {
          add(content("user") { text("سياق البث والمباريات الحالية في التطبيق:\n$contextSummary") })
          add(content("model") { text("تم استلام سياق القنوات والمباريات الحالية، أنا جاهز للتحليل.") })
        }
        historyTurns.forEach { turn ->
          add(content(if (turn.isUser) "user" else "model") { text(turn.text) })
        }
      }

    return runWithFallback { model ->
      val chat = model.startChat(history = history)
      val accumulated = StringBuilder()
      chat.sendMessageStream(userMessage).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          accumulated.append(delta)
          onChunk(accumulated.toString())
        }
      }
      accumulated.toString()
    }
  }
}
