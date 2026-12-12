package com.example.model

sealed interface QualityOption {
  val id: String
  val label: String
  val badge: String
  val subtitle: String
  val speedHint: String
  val minRecommendedMbps: Float

  data object Auto : QualityOption {
    override val id: String = "auto"
    override val label: String = "تلقائي ذكي (حسب سرعة الإنترنت)"
    override val badge: String = "AUTO"
    override val subtitle: String = "يختار الدقة الأنسب تلقائياً لمنع التقطيع"
    override val speedHint: String = "كل السرعات"
    override val minRecommendedMbps: Float = 0f
  }

  data class HlsVariant(
    val groupIndex: Int,
    val trackIndex: Int,
    val width: Int,
    val height: Int,
    val bitrateBps: Int,
  ) : QualityOption {
    override val id: String = "variant_${groupIndex}_${trackIndex}_${height}"
    override val badge: String =
      when {
        height >= 1080 -> "1080p"
        height >= 720 -> "720p"
        height >= 480 -> "480p"
        height > 0 -> "${height}p"
        else -> "HD"
      }
    override val label: String =
      when {
        height >= 1080 -> "فائقة Full HD 1080p"
        height >= 720 -> "عالية HD 720p"
        height >= 480 -> "متوسطة SD 480p"
        height > 0 -> "جودة ${height}p"
        else -> "بث مباشر"
      }
    override val minRecommendedMbps: Float =
      if (bitrateBps > 0) (bitrateBps / 1_000_000f) * 1.25f
      else when {
        height >= 1080 -> 6.0f
        height >= 720 -> 2.5f
        height >= 480 -> 1.2f
        else -> 0.5f
      }
    override val speedHint: String =
      when {
        minRecommendedMbps >= 5.5f -> "إنترنت سريع (+6 Mbps)"
        minRecommendedMbps >= 2.2f -> "إنترنت متوسط (2.5–6 Mbps)"
        minRecommendedMbps >= 1.0f -> "إنترنت بطيء (1–2.5 Mbps)"
        else -> "إنترنت ضعيف (< 1 Mbps)"
      }
    override val subtitle: String = buildString {
      if (width > 0 && height > 0) append("${width}×${height}")
      if (bitrateBps > 0) {
        if (isNotEmpty()) append(" • ")
        val mbps = bitrateBps / 1_000_000f
        if (mbps >= 1f) {
          append(String.format("%.1f Mbps", mbps))
        } else {
          append("${bitrateBps / 1000} Kbps")
        }
      }
      if (isNotEmpty()) append(" • ")
      append(speedHint)
    }
  }

  data class ResolutionCap(
    val maxHeight: Int,
    val maxBitrateBps: Int,
    override val label: String,
    override val badge: String,
    override val subtitle: String,
    override val speedHint: String,
    override val minRecommendedMbps: Float,
  ) : QualityOption {
    override val id: String = "cap_$maxHeight"
  }
}

enum class SpeedMode(
  val titleAr: String,
  val subtitleAr: String,
  val shortLabel: String,
  val minBufferMs: Int,
  val maxBufferMs: Int,
  val bufferForPlaybackMs: Int,
  val bufferForPlaybackAfterRebufferMs: Int,
  val targetLiveOffsetMs: Long,
  val maxPlaybackSpeed: Float,
) {
  TURBO(
    titleAr = "سرعة قصوى (مباشر فوري)",
    subtitleAr = "أقل تأخير وتشغيل سريع جداً للقنوات",
    shortLabel = "سريع جداً",
    minBufferMs = 2500,
    maxBufferMs = 15000,
    bufferForPlaybackMs = 650,
    bufferForPlaybackAfterRebufferMs = 1200,
    targetLiveOffsetMs = 2500L,
    maxPlaybackSpeed = 1.05f,
  ),
  BALANCED(
    titleAr = "توازن ذكي",
    subtitleAr = "توازن مثالي بين سرعة الفتح وثبات الصورة",
    shortLabel = "متوازن",
    minBufferMs = 5000,
    maxBufferMs = 25000,
    bufferForPlaybackMs = 1500,
    bufferForPlaybackAfterRebufferMs = 2500,
    targetLiveOffsetMs = 4500L,
    maxPlaybackSpeed = 1.03f,
  ),
  STABLE(
    titleAr = "ثبات عالٍ",
    subtitleAr = "تخزين مؤقت أكبر لمنع التقطيع في الشبكات الضعيفة",
    shortLabel = "مستقر",
    minBufferMs = 10000,
    maxBufferMs = 45000,
    bufferForPlaybackMs = 2500,
    bufferForPlaybackAfterRebufferMs = 5000,
    targetLiveOffsetMs = 7000L,
    maxPlaybackSpeed = 1.02f,
  ),
}

enum class AspectResizeMode(val labelAr: String) {
  FIT("ملاءمة"),
  FILL("ملء الشاشة"),
}

val DefaultPresetCaps: List<QualityOption.ResolutionCap> =
  listOf(
    QualityOption.ResolutionCap(
      maxHeight = 1080,
      maxBitrateBps = 8_000_000,
      label = "فائقة Full HD 1080p",
      badge = "1080p",
      subtitle = "مناسب للإنترنت السريع (+6 Mbps)",
      speedHint = "إنترنت سريع (+6 Mbps)",
      minRecommendedMbps = 6.0f,
    ),
    QualityOption.ResolutionCap(
      maxHeight = 720,
      maxBitrateBps = 3_500_000,
      label = "عالية HD 720p",
      badge = "720p",
      subtitle = "مناسب للإنترنت المتوسط (2.5–6 Mbps)",
      speedHint = "إنترنت متوسط (2.5–6 Mbps)",
      minRecommendedMbps = 2.5f,
    ),
    QualityOption.ResolutionCap(
      maxHeight = 480,
      maxBitrateBps = 1_500_000,
      label = "متوسطة SD 480p",
      badge = "480p",
      subtitle = "مناسب لبيانات الهاتف والإنترنت البطيء",
      speedHint = "إنترنت بطيء (1–2.5 Mbps)",
      minRecommendedMbps = 1.0f,
    ),
    QualityOption.ResolutionCap(
      maxHeight = 360,
      maxBitrateBps = 750_000,
      label = "منخفضة 360p (توفير البيانات)",
      badge = "360p",
      subtitle = "تشغيل مستقر للإنترنت الضعيف (< 1 Mbps)",
      speedHint = "إنترنت ضعيف (< 1 Mbps)",
      minRecommendedMbps = 0.4f,
    ),
  )
