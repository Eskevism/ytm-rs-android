package com.example.ui.theme

import android.content.Context
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Line weight override (upstream `preset::Weight`). DEFAULT keeps the theme's own weights.
 */
enum class LyricWeight(val key: String, val label: String, val weight: androidx.compose.ui.text.font.FontWeight?) {
  DEFAULT("default", "Ikuti Tema", null),
  LIGHT("light", "Ringan", androidx.compose.ui.text.font.FontWeight.Light),
  REGULAR("regular", "Normal", androidx.compose.ui.text.font.FontWeight.Normal),
  MEDIUM("medium", "Sedang", androidx.compose.ui.text.font.FontWeight.Medium),
  SEMIBOLD("semibold", "Semibold", androidx.compose.ui.text.font.FontWeight.SemiBold),
  BOLD("bold", "Tebal", androidx.compose.ui.text.font.FontWeight.Bold),
  EXTRABOLD("extra_bold", "Ekstra Tebal", androidx.compose.ui.text.font.FontWeight.ExtraBold);

  companion object {
    fun fromKey(key: String?): LyricWeight = entries.firstOrNull { it.key == key } ?: DEFAULT
  }
}

/**
 * How the active line fills (upstream `preset::Fill`):
 * SWEEP = per-word sweep, WORD = each word lights when it starts, LINE = whole line at once.
 */
enum class LyricFill(val key: String, val label: String) {
  SWEEP("sweep", "Sapu per kata"),
  WORD("word", "Kata per kata"),
  LINE("line", "Per baris");

  companion object {
    fun fromKey(key: String?): LyricFill = entries.firstOrNull { it.key == key } ?: SWEEP
  }
}

enum class LyricAlign(val key: String, val label: String, val textAlign: TextAlign) {
  LEFT("left", "Kiri", TextAlign.Start),
  CENTER("center", "Tengah", TextAlign.Center),
  RIGHT("right", "Kanan", TextAlign.End);

  companion object {
    fun fromKey(key: String?): LyricAlign = entries.firstOrNull { it.key == key } ?: LEFT
  }
}

enum class LyricHighlight(val key: String, val label: String, val argb: Long?) {
  ACCENT("accent", "Aksen", null),
  WHITE("white", "Putih", 0xFFFFFFFF),
  GOLD("gold", "Emas", 0xFFFFD166),
  MINT("mint", "Mint", 0xFF6EE7B7);

  companion object {
    fun fromKey(key: String?): LyricHighlight = entries.firstOrNull { it.key == key } ?: ACCENT
  }
}

/** Lyrics font choice, kept separate from the UI font (`ThemeStore.font`). */
enum class LyricFont(val key: String, val label: String) {
  INHERIT("inherit", "Ikuti Tema"),
  SYSTEM("system", "Sistem"),
  POPPINS("poppins", "Poppins"),
  BEBAS("bebas", "Bebas Neue"),
  SERIF("serif", "Serif"),
  MONO("mono", "Monospace");

  companion object {
    fun fromKey(key: String?): LyricFont = entries.firstOrNull { it.key == key } ?: INHERIT
  }
}

/** Translation target language (upstream `Prefs.target` / `lyric_lang`). */
enum class TranslationLanguage(val key: String, val label: String) {
  DEVICE("device", "Ikuti Perangkat"),
  INDONESIAN("id", "Indonesia"),
  ENGLISH("en", "English"),
  JAPANESE("ja", "日本語"),
  KOREAN("ko", "한국어"),
  CHINESE("zh", "中文"),
  SPANISH("es", "Español"),
  PORTUGUESE("pt", "Português"),
  FRENCH("fr", "Français"),
  GERMAN("de", "Deutsch"),
  ARABIC("ar", "العربية"),
  RUSSIAN("ru", "Русский"),
  HINDI("hi", "हिन्दी"),
  THAI("th", "ไทย"),
  VIETNAMESE("vi", "Tiếng Việt"),
  TURKISH("tr", "Türkçe"),
  MALAY("ms", "Melayu");

  companion object {
    fun fromKey(key: String?): TranslationLanguage = entries.firstOrNull { it.key == key } ?: DEVICE
  }
}

fun lyricFontFamily(choice: LyricFont, uiFont: FontChoice): FontFamily = when (choice) {
  LyricFont.INHERIT -> fontFamilyFor(uiFont)
  LyricFont.SYSTEM -> FontFamily.Default
  LyricFont.POPPINS -> fontFamilyFor(FontChoice.POPPINS)
  LyricFont.BEBAS -> fontFamilyFor(FontChoice.BEBAS)
  LyricFont.SERIF -> FontFamily.Serif
  LyricFont.MONO -> FontFamily.Monospace
}

/** User lyric look settings, ported from upstream `ui/lyric_prefs.rs` (text scale, weight, deco scale). */
data class LyricStyleSettings(
  val textScale: Float = 1.0f,
  val decoScale: Float = 1.0f,
  val weight: LyricWeight = LyricWeight.DEFAULT,
  val fill: LyricFill = LyricFill.SWEEP,
  val align: LyricAlign = LyricAlign.LEFT,
  val highlight: LyricHighlight = LyricHighlight.ACCENT,
  val karaoke: Boolean = true,
  val font: LyricFont = LyricFont.INHERIT,
  val translationLang: TranslationLanguage = TranslationLanguage.DEVICE,
  /** Seconds taken off the lyrics clock: positive shows lyrics later (upstream `global_offset`). */
  val globalOffsetSec: Float = 0.0f,
  /** Extra offset for word-synced lyrics (upstream `word_trim`). */
  val wordTrimSec: Float = 0.0f,
  /** Extra offset for line-synced lyrics (upstream `line_trim`). */
  val lineTrimSec: Float = 0.0f,
)

object LyricStyleStore {
  private const val PREFS_NAME = "aeri_lyrics"
  private const val KEY_TEXT_SCALE = "lyric_scale"
  private const val KEY_DECO_SCALE = "lyric_deco_scale"
  private const val KEY_WEIGHT = "lyric_weight"
  private const val KEY_FILL = "lyric_fill"
  private const val KEY_ALIGN = "lyric_align"
  private const val KEY_HIGHLIGHT = "lyric_highlight"
  private const val KEY_KARAOKE = "lyric_karaoke"
  private const val KEY_FONT = "lyric_font"
  private const val KEY_LANG = "lyric_lang"
  private const val KEY_OFFSET = "lyric_offset"
  private const val KEY_TRIM_WORD = "lyric_trim_word"
  private const val KEY_TRIM_LINE = "lyric_trim_line"

  /** Upstream `TEXT_SCALE` (min, max, step). */
  const val TEXT_SCALE_MIN = 0.6f
  const val TEXT_SCALE_MAX = 1.8f
  const val TEXT_SCALE_STEP = 0.1f
  const val TEXT_SCALE_STEPS = 11

  /** Upstream `DECO_SCALE` (min, max, step): translations' and romanizations' own size. */
  const val DECO_SCALE_MIN = 0.6f
  const val DECO_SCALE_MAX = 2.0f
  const val DECO_SCALE_STEP = 0.1f
  const val DECO_SCALE_STEPS = 13

  /** Offset/trim range and step (seconds), matching upstream ±0.1 s buttons. */
  const val OFFSET_MIN = -15.0f
  const val OFFSET_MAX = 15.0f
  const val TRIM_MIN = -3.0f
  const val TRIM_MAX = 3.0f
  const val OFFSET_STEP = 0.1f

  private val _settings = MutableStateFlow(LyricStyleSettings())
  val settings: StateFlow<LyricStyleSettings> = _settings.asStateFlow()

  @Volatile
  private var appContext: Context? = null

  fun init(context: Context) {
    if (appContext != null) return
    val ctx = context.applicationContext
    appContext = ctx
    val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    _settings.value = LyricStyleSettings(
      textScale = snap(prefs.getFloat(KEY_TEXT_SCALE, 1.0f), TEXT_SCALE_MIN, TEXT_SCALE_MAX),
      decoScale = snap(prefs.getFloat(KEY_DECO_SCALE, 1.0f), DECO_SCALE_MIN, DECO_SCALE_MAX),
      weight = LyricWeight.fromKey(prefs.getString(KEY_WEIGHT, LyricWeight.DEFAULT.key)),
      fill = LyricFill.fromKey(prefs.getString(KEY_FILL, LyricFill.SWEEP.key)),
      align = LyricAlign.fromKey(prefs.getString(KEY_ALIGN, LyricAlign.LEFT.key)),
      highlight = LyricHighlight.fromKey(prefs.getString(KEY_HIGHLIGHT, LyricHighlight.ACCENT.key)),
      karaoke = prefs.getBoolean(KEY_KARAOKE, true),
      font = LyricFont.fromKey(prefs.getString(KEY_FONT, LyricFont.INHERIT.key)),
      translationLang = TranslationLanguage.fromKey(prefs.getString(KEY_LANG, TranslationLanguage.DEVICE.key)),
      globalOffsetSec = snap(prefs.getFloat(KEY_OFFSET, 0.0f), OFFSET_MIN, OFFSET_MAX),
      wordTrimSec = snap(prefs.getFloat(KEY_TRIM_WORD, 0.0f), TRIM_MIN, TRIM_MAX),
      lineTrimSec = snap(prefs.getFloat(KEY_TRIM_LINE, 0.0f), TRIM_MIN, TRIM_MAX),
    )
  }

  fun update(transform: (LyricStyleSettings) -> LyricStyleSettings) {
    val next = transform(_settings.value).let { s ->
      s.copy(
        textScale = snap(s.textScale, TEXT_SCALE_MIN, TEXT_SCALE_MAX),
        decoScale = snap(s.decoScale, DECO_SCALE_MIN, DECO_SCALE_MAX),
        globalOffsetSec = snap(s.globalOffsetSec, OFFSET_MIN, OFFSET_MAX),
        wordTrimSec = snap(s.wordTrimSec, TRIM_MIN, TRIM_MAX),
        lineTrimSec = snap(s.lineTrimSec, TRIM_MIN, TRIM_MAX),
      )
    }
    _settings.value = next
    persist(next)
  }

  fun setTextScale(scale: Float) = update { it.copy(textScale = scale) }
  fun setDecoScale(scale: Float) = update { it.copy(decoScale = scale) }
  fun setWeight(weight: LyricWeight) = update { it.copy(weight = weight) }
  fun setFill(fill: LyricFill) = update { it.copy(fill = fill) }
  fun setAlign(align: LyricAlign) = update { it.copy(align = align) }
  fun setHighlight(highlight: LyricHighlight) = update { it.copy(highlight = highlight) }
  fun setKaraoke(enabled: Boolean) = update { it.copy(karaoke = enabled) }
  fun setFont(font: LyricFont) = update { it.copy(font = font) }
  fun setTranslationLang(lang: TranslationLanguage) = update { it.copy(translationLang = lang) }
  fun setGlobalOffsetSec(sec: Float) = update { it.copy(globalOffsetSec = sec) }
  fun setWordTrimSec(sec: Float) = update { it.copy(wordTrimSec = sec) }
  fun setLineTrimSec(sec: Float) = update { it.copy(lineTrimSec = sec) }
  fun nudgeGlobalOffset(delta: Float) = update { it.copy(globalOffsetSec = it.globalOffsetSec + delta) }
  fun nudgeWordTrim(delta: Float) = update { it.copy(wordTrimSec = it.wordTrimSec + delta) }
  fun nudgeLineTrim(delta: Float) = update { it.copy(lineTrimSec = it.lineTrimSec + delta) }
  fun reset() = update { LyricStyleSettings() }

  private fun snap(value: Float, min: Float, max: Float): Float {
    if (value.isNaN() || value.isInfinite()) return 0.0f
    return (value.coerceIn(min, max) * 10f).roundToInt() / 10f
  }

  private fun persist(s: LyricStyleSettings) {
    val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
    prefs.edit()
      .putFloat(KEY_TEXT_SCALE, s.textScale)
      .putFloat(KEY_DECO_SCALE, s.decoScale)
      .putString(KEY_WEIGHT, s.weight.key)
      .putString(KEY_FILL, s.fill.key)
      .putString(KEY_ALIGN, s.align.key)
      .putString(KEY_HIGHLIGHT, s.highlight.key)
      .putBoolean(KEY_KARAOKE, s.karaoke)
      .putString(KEY_FONT, s.font.key)
      .putString(KEY_LANG, s.translationLang.key)
      .putFloat(KEY_OFFSET, s.globalOffsetSec)
      .putFloat(KEY_TRIM_WORD, s.wordTrimSec)
      .putFloat(KEY_TRIM_LINE, s.lineTrimSec)
      .apply()
  }
}
