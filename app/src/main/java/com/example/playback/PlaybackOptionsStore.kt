package com.example.playback

import android.content.Context
import android.content.SharedPreferences
import uniffi.ytm_core.AudioQualityPref

/** Audio stream/download quality preference exposed in Settings. */
enum class AudioQualityChoice(val key: String, val label: String, val pref: AudioQualityPref) {
  AUTO("auto", "Otomatis", AudioQualityPref.PLAY),
  OPUS("opus", "Opus", AudioQualityPref.OPUS),
  AAC("aac", "AAC", AudioQualityPref.AAC),
  HIGH("high", "Tinggi (256 kbps bila tersedia)", AudioQualityPref.HIGH);

  companion object {
    fun fromKey(key: String?): AudioQualityChoice = entries.firstOrNull { it.key == key } ?: AUTO
  }
}

/** Playback transition options shared by the service and the UI. */
object PlaybackOptionsStore {
  private const val PREFS = "aeri_playback_options"
  private const val KEY_CROSSFADE_MS = "crossfade_ms"
  private const val KEY_GAPLESS = "gapless"
  private const val KEY_QUALITY = "audio_quality"

  private lateinit var prefs: SharedPreferences
  private var loaded = false

  fun init(context: Context) {
    if (loaded) return
    prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    loaded = true
  }

  /** Crossfade duration in milliseconds; 0 turns it off. */
  fun crossfadeMs(): Long = if (loaded) prefs.getLong(KEY_CROSSFADE_MS, 0L) else 0L

  fun setCrossfadeMs(ms: Long) {
    if (loaded) prefs.edit().putLong(KEY_CROSSFADE_MS, ms.coerceIn(0L, 12_000L)).apply()
  }

  fun gapless(): Boolean = if (loaded) prefs.getBoolean(KEY_GAPLESS, true) else true

  fun setGapless(on: Boolean) {
    if (loaded) prefs.edit().putBoolean(KEY_GAPLESS, on).apply()
  }

  fun audioQuality(): AudioQualityChoice =
    AudioQualityChoice.fromKey(if (loaded) prefs.getString(KEY_QUALITY, AudioQualityChoice.AUTO.key) else null)

  fun setAudioQuality(choice: AudioQualityChoice) {
    if (loaded) prefs.edit().putString(KEY_QUALITY, choice.key).apply()
  }
}
