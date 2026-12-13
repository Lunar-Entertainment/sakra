package com.lunar.sakra.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lunar.sakra.model.ControlMode
import com.lunar.sakra.model.PlayerProgress
import com.lunar.sakra.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sakraDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "sakra_datastore")

/**
 * Jetpack DataStore (Preferences) repository for settings, high scores, unlocked stages,
 * discovered modifiers, and local achievement state.
 */
class GameDataStore(private val context: Context) {

  val settingsFlow: Flow<UserSettings> =
      context.sakraDataStore.data.map { prefs ->
        val controlModeName = prefs[Keys.CONTROL_MODE] ?: ControlMode.BUTTONS_AND_SWIPE.name
        val controlMode =
            runCatching { ControlMode.valueOf(controlModeName) }
                .getOrDefault(ControlMode.BUTTONS_AND_SWIPE)
        UserSettings(
            latencyOffsetMs = (prefs[Keys.LATENCY_OFFSET_MS] ?: 0).coerceIn(-150, 150),
            masterVolume = (prefs[Keys.MASTER_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            musicVolume = (prefs[Keys.MUSIC_VOLUME] ?: 0.75f).coerceIn(0f, 1f),
            sfxVolume = (prefs[Keys.SFX_VOLUME] ?: 0.95f).coerceIn(0f, 1f),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            controlMode = controlMode,
            menuBeatBgEnabled = prefs[Keys.MENU_BEAT_BG] ?: true,
            isMuted = prefs[Keys.IS_MUTED] ?: false,
        )
      }

  val progressFlow: Flow<PlayerProgress> =
      context.sakraDataStore.data.map { prefs ->
        PlayerProgress(
            bestScore = prefs[Keys.BEST_SCORE] ?: 0,
            highestWave = prefs[Keys.HIGHEST_WAVE] ?: 1,
            unlockedStageMax = (prefs[Keys.UNLOCKED_STAGE_MAX] ?: 1).coerceIn(1, 5),
            discoveredModifiers = prefs[Keys.DISCOVERED_MODIFIERS] ?: emptySet(),
            unlockedAchievements = prefs[Keys.UNLOCKED_ACHIEVEMENTS] ?: emptySet(),
        )
      }

  suspend fun setLatencyOffsetMs(offsetMs: Int) {
    context.sakraDataStore.edit { it[Keys.LATENCY_OFFSET_MS] = offsetMs.coerceIn(-150, 150) }
  }

  suspend fun setMasterVolume(volume: Float) {
    context.sakraDataStore.edit { it[Keys.MASTER_VOLUME] = volume.coerceIn(0f, 1f) }
  }

  suspend fun setMusicVolume(volume: Float) {
    context.sakraDataStore.edit { it[Keys.MUSIC_VOLUME] = volume.coerceIn(0f, 1f) }
  }

  suspend fun setSfxVolume(volume: Float) {
    context.sakraDataStore.edit { it[Keys.SFX_VOLUME] = volume.coerceIn(0f, 1f) }
  }

  suspend fun setHapticsEnabled(enabled: Boolean) {
    context.sakraDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
  }

  suspend fun setControlMode(mode: ControlMode) {
    context.sakraDataStore.edit { it[Keys.CONTROL_MODE] = mode.name }
  }

  suspend fun setMenuBeatBgEnabled(enabled: Boolean) {
    context.sakraDataStore.edit { it[Keys.MENU_BEAT_BG] = enabled }
  }

  suspend fun toggleMuted() {
    context.sakraDataStore.edit { prefs ->
      val current = prefs[Keys.IS_MUTED] ?: false
      prefs[Keys.IS_MUTED] = !current
    }
  }

  suspend fun recordWaveCleared(waveCleared: Int) {
    context.sakraDataStore.edit { prefs ->
      val nextStage = (waveCleared + 1).coerceIn(1, 5)
      val currentUnlocked = prefs[Keys.UNLOCKED_STAGE_MAX] ?: 1
      if (nextStage > currentUnlocked) {
        prefs[Keys.UNLOCKED_STAGE_MAX] = nextStage
      }
      val currentHighestWave = prefs[Keys.HIGHEST_WAVE] ?: 1
      if (waveCleared > currentHighestWave) {
        prefs[Keys.HIGHEST_WAVE] = waveCleared
      }
    }
  }

  suspend fun recordModifierDiscovered(modifierId: String) {
    context.sakraDataStore.edit { prefs ->
      val current = prefs[Keys.DISCOVERED_MODIFIERS] ?: emptySet()
      if (modifierId !in current) {
        prefs[Keys.DISCOVERED_MODIFIERS] = current + modifierId
      }
    }
  }

  suspend fun recordRunFinished(score: Int, waveReached: Int): Boolean {
    var isNewBest = false
    context.sakraDataStore.edit { prefs ->
      val prevBest = prefs[Keys.BEST_SCORE] ?: 0
      if (score > prevBest && score > 0) {
        prefs[Keys.BEST_SCORE] = score
        isNewBest = true
      }
      val prevWave = prefs[Keys.HIGHEST_WAVE] ?: 1
      if (waveReached > prevWave) {
        prefs[Keys.HIGHEST_WAVE] = waveReached
      }
    }
    return isNewBest
  }

  suspend fun unlockAchievementLocal(achievementKey: String) {
    context.sakraDataStore.edit { prefs ->
      val current = prefs[Keys.UNLOCKED_ACHIEVEMENTS] ?: emptySet()
      if (achievementKey !in current) {
        prefs[Keys.UNLOCKED_ACHIEVEMENTS] = current + achievementKey
      }
    }
  }

  private object Keys {
    val LATENCY_OFFSET_MS = intPreferencesKey("latency_offset_ms")
    val MASTER_VOLUME = floatPreferencesKey("master_volume")
    val MUSIC_VOLUME = floatPreferencesKey("music_volume")
    val SFX_VOLUME = floatPreferencesKey("sfx_volume")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val CONTROL_MODE = stringPreferencesKey("control_mode")
    val MENU_BEAT_BG = booleanPreferencesKey("menu_beat_bg")
    val IS_MUTED = booleanPreferencesKey("is_muted")

    val BEST_SCORE = intPreferencesKey("best_score")
    val HIGHEST_WAVE = intPreferencesKey("highest_wave")
    val UNLOCKED_STAGE_MAX = intPreferencesKey("unlocked_stage_max")
    val DISCOVERED_MODIFIERS = stringSetPreferencesKey("discovered_modifiers")
    val UNLOCKED_ACHIEVEMENTS = stringSetPreferencesKey("unlocked_achievements")
  }
}
