package com.lunar.sakra.ui

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lunar.sakra.data.GameDataStore
import com.lunar.sakra.data.PlayAchievement
import com.lunar.sakra.data.PlayGamesManager
import com.lunar.sakra.data.PlayGamesUiState
import com.lunar.sakra.engine.audio.AudioMode
import com.lunar.sakra.engine.audio.HapticsController
import com.lunar.sakra.engine.audio.SongTrack
import com.lunar.sakra.engine.audio.SoundId
import com.lunar.sakra.engine.audio.SynthAudioEngine
import com.lunar.sakra.engine.rhythm.ArenaRenderState
import com.lunar.sakra.engine.rhythm.RhythmEngineCallbacks
import com.lunar.sakra.engine.rhythm.RhythmGameEngine
import com.lunar.sakra.model.AttackType
import com.lunar.sakra.model.ControlMode
import com.lunar.sakra.model.EnemyArchetype
import com.lunar.sakra.model.GameState
import com.lunar.sakra.model.Modifier
import com.lunar.sakra.model.PlayerAction
import com.lunar.sakra.model.PlayerProgress
import com.lunar.sakra.model.RunPhase
import com.lunar.sakra.model.UserSettings
import java.lang.ref.WeakReference
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Shared ViewModel bridging the procedural [SynthAudioEngine], [RhythmGameEngine],
 * [GameDataStore], [HapticsController], and [PlayGamesManager] with Compose UI screens.
 */
class GameViewModel(application: Application) : AndroidViewModel(application) {

  val dataStore = GameDataStore(application)
  val audioEngine = SynthAudioEngine()
  val haptics = HapticsController(application)
  val playGames = PlayGamesManager(application)

  private var activityRef: WeakReference<Activity>? = null
  private var inCombatRoute = false
  private var inCalibrationMode = false

  val settings: StateFlow<UserSettings> =
      dataStore.settingsFlow.stateIn(
          scope = viewModelScope,
          started = SharingStarted.Eagerly,
          initialValue = UserSettings(),
      )

  val progress: StateFlow<PlayerProgress> =
      dataStore.progressFlow.stateIn(
          scope = viewModelScope,
          started = SharingStarted.Eagerly,
          initialValue = PlayerProgress(),
      )

  val playGamesState: StateFlow<PlayGamesUiState> = playGames.uiState

  private val engineCallbacks =
      object : RhythmEngineCallbacks {
        override fun onTelegraph(type: AttackType) {
          audioEngine.playTelegraph(type)
        }

        override fun onPlaySfx(soundId: SoundId) {
          audioEngine.playSfx(soundId)
        }

        override fun onHapticTick() {
          haptics.tick()
        }

        override fun onHapticClick() {
          haptics.click()
        }

        override fun onHapticHeavy() {
          haptics.heavyClick()
        }

        override fun onFirstParry() {
          unlockAchievement(PlayAchievement.FIRST_PARRY)
        }

        override fun onComboMilestone(combo: Int) {
          if (combo >= 30) {
            unlockAchievement(PlayAchievement.COMBO_30)
          }
        }

        override fun onWaveCleared(waveCleared: Int, archetype: EnemyArchetype) {
          audioEngine.setAudioMode(AudioMode.SILENT)
          viewModelScope.launch {
            dataStore.recordWaveCleared(waveCleared)
            when (waveCleared) {
              2 -> unlockAchievement(PlayAchievement.NEON_RONIN_CLEARED)
              3 -> unlockAchievement(PlayAchievement.SYNCOPATOR_CLEARED)
              4 -> unlockAchievement(PlayAchievement.APEX_BREAKER)
            }
          }
        }

        override fun onRunFinished(score: Int, waveReached: Int) {
          audioEngine.setAudioMode(AudioMode.SILENT)
          viewModelScope.launch {
            dataStore.recordRunFinished(score, waveReached)
            playGames.submitScoreAndWave(activityRef?.get(), score, waveReached)
          }
        }
      }

  val rhythmEngine = RhythmGameEngine(clockProvider = audioEngine, callbacks = engineCallbacks)
  val gameState: StateFlow<GameState> = rhythmEngine.state
  val renderState: ArenaRenderState
    get() = rhythmEngine.renderState

  init {
    viewModelScope.launch {
      settings.collectLatest { s ->
        audioEngine.applySettings(s)
        haptics.enabled = s.hapticsEnabled
        rhythmEngine.settings = s
        syncMenuAudioMode()
      }
    }
    viewModelScope.launch {
      progress.collectLatest { p ->
        rhythmEngine.setKnownBestScore(p.bestScore)
        if (p.discoveredModifiers.size >= 6 &&
            PlayAchievement.CODEX_HUNTER.key !in p.unlockedAchievements) {
          unlockAchievement(PlayAchievement.CODEX_HUNTER)
        }
      }
    }
    viewModelScope.launch {
      gameState
          .map { it.combo }
          .distinctUntilChanged()
          .collectLatest { combo ->
            val intensity =
                when {
                  combo >= 15 -> 2
                  combo >= 5 -> 1
                  else -> 0
                }
            audioEngine.setComboIntensity(intensity)
          }
    }
  }

  fun attachActivity(activity: Activity) {
    activityRef = WeakReference(activity)
    playGames.checkAndRefreshAuth(activity)
  }

  fun onEnterMenuRoute() {
    inCombatRoute = false
    inCalibrationMode = false
    syncMenuAudioMode()
  }

  fun onEnterCalibration(active: Boolean) {
    inCalibrationMode = active
    if (active) {
      audioEngine.setAudioMode(AudioMode.CALIBRATION, 105f)
    } else if (!inCombatRoute) {
      syncMenuAudioMode()
    }
  }

  private fun syncMenuAudioMode() {
    if (inCombatRoute || inCalibrationMode) return
    val s = settings.value
    if (s.menuBeatBgEnabled && !s.isMuted) {
      audioEngine.setAudioMode(AudioMode.MENU_GROOVE, 105f, SongTrack.MENU_NIGHTDRIVE)
    } else {
      audioEngine.setAudioMode(AudioMode.SILENT, 105f, SongTrack.MENU_NIGHTDRIVE)
    }
  }

  fun startNewRun(startWave: Int = 1, customPracticeBpm: Int? = null, isPracticeStage: Boolean = false) {
    inCombatRoute = true
    inCalibrationMode = false
    audioEngine.setComboIntensity(0)
    audioEngine.playSfx(SoundId.UI_CLICK)
    haptics.click()
    rhythmEngine.startNewRun(
        startWave = startWave,
        customPracticeBpm = customPracticeBpm,
        isPracticeStage = isPracticeStage,
    )
    val state = rhythmEngine.state.value
    audioEngine.setAudioMode(
        newMode = AudioMode.COMBAT,
        newBpm = state.effectiveBpm,
        track = SongTrack.forArchetype(state.archetype),
    )
  }

  fun onPlayerAction(action: PlayerAction) {
    rhythmEngine.onPlayerAction(action)
  }

  fun updateCombatFrame(dt: Float) {
    rhythmEngine.updateFrame(dt)
  }

  fun pauseCombat() {
    if (rhythmEngine.state.value.phase == RunPhase.PLAYING) {
      rhythmEngine.pause()
      audioEngine.setAudioMode(AudioMode.SILENT)
    }
  }

  fun resumeCombat() {
    if (rhythmEngine.state.value.phase == RunPhase.PAUSED) {
      audioEngine.playSfx(SoundId.UI_CLICK)
      haptics.click()
      val state = rhythmEngine.state.value
      audioEngine.setAudioMode(
          newMode = AudioMode.COMBAT,
          newBpm = state.effectiveBpm,
          track = SongTrack.forArchetype(state.archetype),
      )
      rhythmEngine.resume()
    }
  }

  fun selectModifier(modifier: Modifier) {
    viewModelScope.launch { dataStore.recordModifierDiscovered(modifier.id) }
    rhythmEngine.selectModifier(modifier)
    val state = rhythmEngine.state.value
    audioEngine.setAudioMode(
        newMode = AudioMode.COMBAT,
        newBpm = state.effectiveBpm,
        track = SongTrack.forArchetype(state.archetype),
    )
  }

  fun playUiClick() {
    audioEngine.playSfx(SoundId.UI_CLICK)
    haptics.click()
  }

  fun toggleMuted() {
    viewModelScope.launch { dataStore.toggleMuted() }
  }

  fun setLatencyOffsetMs(offsetMs: Int) {
    viewModelScope.launch { dataStore.setLatencyOffsetMs(offsetMs) }
  }

  fun setMasterVolume(volume: Float) {
    viewModelScope.launch { dataStore.setMasterVolume(volume) }
  }

  fun setMusicVolume(volume: Float) {
    viewModelScope.launch { dataStore.setMusicVolume(volume) }
  }

  fun setSfxVolume(volume: Float) {
    viewModelScope.launch { dataStore.setSfxVolume(volume) }
  }

  fun setHapticsEnabled(enabled: Boolean) {
    viewModelScope.launch { dataStore.setHapticsEnabled(enabled) }
  }

  fun setControlMode(mode: ControlMode) {
    viewModelScope.launch { dataStore.setControlMode(mode) }
  }

  fun setMenuBeatBgEnabled(enabled: Boolean) {
    viewModelScope.launch { dataStore.setMenuBeatBgEnabled(enabled) }
  }

  fun getAudioBeatProgress(): Float = audioEngine.getBeatProgress()

  fun getAudioClockMs(): Long = audioEngine.getAudioClockMs()

  fun getBeatOriginMs(): Long = audioEngine.getBeatOriginTimeMs()

  fun unlockAchievement(achievement: PlayAchievement) {
    playGames.unlockAchievement(activityRef?.get(), achievement) { key ->
      viewModelScope.launch { dataStore.unlockAchievementLocal(key) }
    }
  }

  fun onLifecyclePause() {
    if (inCombatRoute && rhythmEngine.state.value.phase == RunPhase.PLAYING) {
      rhythmEngine.pause()
    }
    audioEngine.pause()
  }

  fun onLifecycleResume() {
    audioEngine.resume()
    if (!inCombatRoute) {
      syncMenuAudioMode()
    }
  }

  override fun onCleared() {
    super.onCleared()
    audioEngine.release()
  }
}
