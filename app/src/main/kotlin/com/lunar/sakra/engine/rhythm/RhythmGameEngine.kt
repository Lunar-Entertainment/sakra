package com.lunar.sakra.engine.rhythm

import com.lunar.sakra.engine.audio.AudioClockProvider
import com.lunar.sakra.engine.audio.SoundId
import com.lunar.sakra.model.AttackEvent
import com.lunar.sakra.model.AttackType
import com.lunar.sakra.model.EnemyArchetype
import com.lunar.sakra.model.GameState
import com.lunar.sakra.model.Modifier
import com.lunar.sakra.model.PlayerAction
import com.lunar.sakra.model.RunPhase
import com.lunar.sakra.model.TimingJudgment
import com.lunar.sakra.model.UserSettings
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface RhythmEngineCallbacks {
  fun onTelegraph(type: AttackType) {}

  fun onPlaySfx(soundId: SoundId) {}

  fun onHapticTick() {}

  fun onHapticClick() {}

  fun onHapticHeavy() {}

  fun onWaveCleared(waveCleared: Int, archetype: EnemyArchetype) {}

  fun onFirstParry() {}

  fun onComboMilestone(combo: Int) {}

  fun onRunFinished(score: Int, waveReached: Int) {}
}

/** Mutable high-frequency visual data read directly by [ArenaCanvas] at 60/120fps. */
class ArenaRenderState {
  data class Particle(
      var x: Float,
      var y: Float,
      var vx: Float,
      var vy: Float,
      var radius: Float,
      var colorHex: Long,
      var life: Float,
      val maxLife: Float,
  )

  data class FloatingPopup(
      val text: String,
      val colorHex: Long,
      var x: Float,
      var y: Float,
      var life: Float,
      val maxLife: Float,
  )

  data class ShockwaveRing(
      var radiusFraction: Float,
      var colorHex: Long,
      var life: Float,
      val maxLife: Float,
  )

  data class AfterImage(
      val offsetX: Float,
      var life: Float,
      val maxLife: Float,
  )

  var beatProgress: Float = 0f
  var playerOffsetX: Float = 0f // -1f (left), 0f (center), +1f (right)
  var targetOffsetX: Float = 0f
  var parryShieldTimer: Float = 0f
  var enemyWindupType: AttackType? = null
  var enemyWindupProgress: Float = 0f // 0..1 approaching impact
  var enemyHitFlashTimer: Float = 0f
  var enemySlashTimer: Float = 0f
  var enemySlashType: AttackType? = null
  var screenShakeTrauma: Float = 0f
  var damageFlashAlpha: Float = 0f
  var activeTelegraph: AttackEvent? = null

  val particles = ArrayList<Particle>(160)
  val popups = ArrayList<FloatingPopup>(12)
  val shockwaves = ArrayList<ShockwaveRing>(12)
  val afterImages = ArrayList<AfterImage>(10)

  fun resetVisuals() {
    playerOffsetX = 0f
    targetOffsetX = 0f
    parryShieldTimer = 0f
    enemyWindupType = null
    enemyWindupProgress = 0f
    enemyHitFlashTimer = 0f
    enemySlashTimer = 0f
    enemySlashType = null
    screenShakeTrauma = 0f
    damageFlashAlpha = 0f
    activeTelegraph = null
    particles.clear()
    popups.clear()
    shockwaves.clear()
    afterImages.clear()
  }
}

/**
 * Core beat-synchronized combat engine handling wave generation, latency-compensated timing
 * evaluation, roguelite modifier math, and high-frequency arena physics.
 */
class RhythmGameEngine(
    private val clockProvider: AudioClockProvider,
    private val callbacks: RhythmEngineCallbacks = object : RhythmEngineCallbacks {},
) {
  companion object {
    const val PERFECT_WINDOW_MS = 65L
    const val GOOD_WINDOW_MS = 125L
    const val FEINT_BAIT_WINDOW_MS = 155L
    const val HIT_STOP_PARRY_MS = 40L
    const val PHANTOM_STEP_BONUS_MS = 25L
    const val PHANTOM_INVULN_MS = 320L
  }

  private val _state = MutableStateFlow(GameState())
  val state: StateFlow<GameState> = _state.asStateFlow()

  val renderState = ArenaRenderState()

  @Volatile var settings: UserSettings = UserSettings()

  private var bestScoreRecord: Int = 0
  private var practiceCustomBpm: Int? = null

  private val eventQueue = ArrayList<AttackEvent>()
  private var waveStartAudioMs: Long = 0L
  private var nextBeatCursor: Float = 2f
  private var nextEventId: Int = 1
  private var hitStopUntilMs: Long = 0L
  private var invulnerableUntilMs: Long = 0L
  private var firstParryReported = false
  private var combo30Reported = false
  private var playerDashResetTimer = 0f

  fun setKnownBestScore(bestScore: Int) {
    bestScoreRecord = bestScore
  }

  fun startNewRun(
      startWave: Int = 1,
      customPracticeBpm: Int? = null,
      isPracticeStage: Boolean = false,
  ) {
    practiceCustomBpm = customPracticeBpm
    firstParryReported = false
    combo30Reported = false
    hitStopUntilMs = 0L
    invulnerableUntilMs = 0L
    renderState.resetVisuals()

    val archetype = EnemyArchetype.forWave(startWave)
    val bpm =
        WavePatternBuilder.effectiveBpm(
            wave = startWave,
            archetype = archetype,
            hasTempoOverclock = false,
            customPracticeBpm = customPracticeBpm,
        )
    val enemyHp = WavePatternBuilder.enemyMaxHp(startWave, archetype)

    _state.value =
        GameState(
            phase = RunPhase.PLAYING,
            wave = startWave,
            archetype = archetype,
            effectiveBpm = bpm,
            playerHp = 4,
            playerMaxHp = 4,
            enemyHp = enemyHp,
            enemyMaxHp = enemyHp,
            score = 0,
            isNewBest = false,
            combo = 0,
            maxCombo = 0,
            perfectCount = 0,
            goodCount = 0,
            missCount = 0,
            activeModifiers = emptyList(),
            draftChoices = emptyList(),
            isPracticeStage = isPracticeStage,
        )

    prepareWaveEvents(startWave, archetype, bpm)
  }

  private fun prepareWaveEvents(wave: Int, archetype: EnemyArchetype, bpm: Float) {
    eventQueue.clear()
    waveStartAudioMs = clockProvider.getAudioClockMs()
    nextBeatCursor = 2.0f
    nextEventId = 1
    appendMoreEventsIfNeeded(wave, archetype, bpm)
  }

  private fun appendMoreEventsIfNeeded(wave: Int, archetype: EnemyArchetype, bpm: Float) {
    while (eventQueue.count { !it.resolved } < 6) {
      val (newEvents, nextCursor, nextId) =
          WavePatternBuilder.generatePhrase(
              wave = wave,
              archetype = archetype,
              bpm = bpm,
              originAudioTimeMs = waveStartAudioMs,
              startBeat = nextBeatCursor,
              startingEventId = nextEventId,
          )
      eventQueue.addAll(newEvents)
      nextBeatCursor = nextCursor
      nextEventId = nextId
    }
  }

  fun pause() {
    val cur = _state.value
    if (cur.phase == RunPhase.PLAYING) {
      _state.value = cur.copy(phase = RunPhase.PAUSED)
    }
  }

  fun resume() {
    val cur = _state.value
    if (cur.phase == RunPhase.PAUSED) {
      // Shift remaining unresolved events slightly forward so resuming feels fair
      val now = clockProvider.getAudioClockMs()
      val beatMs = (60_000.0 / cur.effectiveBpm.toDouble()).toLong()
      val earliestAllowed = now + beatMs
      val firstPending = eventQueue.firstOrNull { !it.resolved }
      if (firstPending != null && firstPending.impactTimeMs < earliestAllowed) {
        val shift = earliestAllowed - firstPending.impactTimeMs
        waveStartAudioMs += shift
        for (i in eventQueue.indices) {
          val e = eventQueue[i]
          if (!e.resolved) {
            eventQueue[i] =
                e.copy(
                    telegraphTimeMs = e.telegraphTimeMs + shift,
                    impactTimeMs = e.impactTimeMs + shift,
                )
          }
        }
      }
      _state.value = cur.copy(phase = RunPhase.PLAYING)
    }
  }

  /** Advances frame visuals, fires telegraphs, and resolves expired beats/feints. */
  fun updateFrame(dt: Float) {
    val cur = _state.value
    renderState.beatProgress = clockProvider.getBeatProgress()

    val clampedDt = dt.coerceIn(0f, 0.05f)
    updateVisualParticlesAndDecay(clampedDt)

    if (cur.phase != RunPhase.PLAYING) return

    val rawNowMs = clockProvider.getAudioClockMs()
    if (rawNowMs < hitStopUntilMs) {
      // Brief 40ms hit-stop freezes combat simulation while keeping particles/shake alive
      return
    }

    val adjustedNowMs = rawNowMs - settings.latencyOffsetMs
    val goodWindow = getGoodWindowMs(isDirectionalDodge = false)

    for (ev in eventQueue) {
      if (ev.resolved) continue

      // 1. Trigger audio + visual telegraph when telegraphTimeMs arrives
      if (!ev.telegraphFired && adjustedNowMs >= ev.telegraphTimeMs) {
        ev.telegraphFired = true
        callbacks.onTelegraph(ev.type)
      }

      // 2. Check expiration past impact window
      if (ev.type == AttackType.FEINT) {
        if (adjustedNowMs > ev.impactTimeMs + 115L) {
          ev.resolved = true
          resolveFeintRead()
        }
      } else {
        val window =
            getGoodWindowMs(
                isDirectionalDodge =
                    ev.type == AttackType.LEFT_STRIKE || ev.type == AttackType.RIGHT_STRIKE)
        if (adjustedNowMs > ev.impactTimeMs + window) {
          ev.resolved = true
          triggerEnemySlashVisual(ev.type)
          applyPlayerDamage("MISS")
        }
      }
    }

    // Update active wind-up visual for the nearest upcoming unresolved event
    val upcoming = eventQueue.firstOrNull { !it.resolved && it.telegraphFired }
    if (upcoming != null) {
      renderState.activeTelegraph = upcoming
      renderState.enemyWindupType = upcoming.type
      val span = (upcoming.impactTimeMs - upcoming.telegraphTimeMs).coerceAtLeast(1L).toFloat()
      renderState.enemyWindupProgress =
          ((adjustedNowMs - upcoming.telegraphTimeMs).toFloat() / span).coerceIn(0f, 1.15f)
    } else {
      renderState.activeTelegraph = null
      renderState.enemyWindupType = null
      renderState.enemyWindupProgress = 0f
    }

    // Keep queue topped up while enemy is still alive
    if (_state.value.phase == RunPhase.PLAYING && _state.value.enemyHp > 0) {
      appendMoreEventsIfNeeded(cur.wave, cur.archetype, cur.effectiveBpm)
    }
  }

  /** Processes player input (DODGE_LEFT, PARRY, DODGE_RIGHT) against the audio clock. */
  fun onPlayerAction(action: PlayerAction) {
    val cur = _state.value
    if (cur.phase != RunPhase.PLAYING) return

    val rawNowMs = clockProvider.getAudioClockMs()
    val adjustedNowMs = rawNowMs - settings.latencyOffsetMs

    // Perform player movement/shield animation immediately for snappy game feel
    animatePlayerAction(action)

    // Find closest unresolved event
    val candidate =
        eventQueue
            .filter { !it.resolved }
            .minByOrNull { abs(adjustedNowMs - it.impactTimeMs) }

    if (candidate == null) {
      return
    }

    val deltaMs = abs(adjustedNowMs - candidate.impactTimeMs)

    // Check if the player got baited by a Purple Feint!
    if (candidate.type == AttackType.FEINT) {
      if (deltaMs <= FEINT_BAIT_WINDOW_MS || adjustedNowMs >= candidate.telegraphTimeMs) {
        candidate.resolved = true
        if (renderState.activeTelegraph?.id == candidate.id) {
          renderState.activeTelegraph = null
          renderState.enemyWindupType = null
        }
        triggerEnemySlashVisual(AttackType.FEINT)
        applyPlayerDamage("BAITED!")
      }
      return
    }

    val isDirectional =
        candidate.type == AttackType.LEFT_STRIKE || candidate.type == AttackType.RIGHT_STRIKE
    val maxWindow = getGoodWindowMs(isDirectional)

    // Ignore inputs way outside any active beat window (prevents premature whiff penalty from far away)
    if (deltaMs > maxWindow + 75L) {
      return
    }

    val hasWideGuard = Modifier.WIDE_GUARD in cur.activeModifiers
    val actionMatches =
        when (candidate.type) {
          AttackType.LEFT_STRIKE ->
              action == PlayerAction.DODGE_RIGHT || (hasWideGuard && action == PlayerAction.PARRY)
          AttackType.RIGHT_STRIKE ->
              action == PlayerAction.DODGE_LEFT || (hasWideGuard && action == PlayerAction.PARRY)
          AttackType.HEAVY_CENTER -> action == PlayerAction.PARRY
          AttackType.FEINT -> false
        }

    candidate.resolved = true
    if (renderState.activeTelegraph?.id == candidate.id) {
      renderState.activeTelegraph = null
      renderState.enemyWindupType = null
    }
    triggerEnemySlashVisual(candidate.type)

    if (!actionMatches || deltaMs > maxWindow) {
      applyPlayerDamage("MISS")
      return
    }

    val perfectWindow = getPerfectWindowMs(isDirectional)
    val isPerfect = deltaMs <= perfectWindow
    val isParry = action == PlayerAction.PARRY

    resolveSuccessfulCounter(
        isPerfect = isPerfect,
        isParry = isParry,
        isDirectional = isDirectional,
        rawNowMs = rawNowMs,
    )
  }

  private fun getPerfectWindowMs(isDirectionalDodge: Boolean): Long {
    val hasPhantom = Modifier.PHANTOM_STEP in _state.value.activeModifiers
    return if (isDirectionalDodge && hasPhantom) {
      PERFECT_WINDOW_MS + PHANTOM_STEP_BONUS_MS
    } else {
      PERFECT_WINDOW_MS
    }
  }

  private fun getGoodWindowMs(isDirectionalDodge: Boolean): Long {
    val hasPhantom = Modifier.PHANTOM_STEP in _state.value.activeModifiers
    return if (isDirectionalDodge && hasPhantom) {
      GOOD_WINDOW_MS + PHANTOM_STEP_BONUS_MS
    } else {
      GOOD_WINDOW_MS
    }
  }

  private fun animatePlayerAction(action: PlayerAction) {
    when (action) {
      PlayerAction.DODGE_LEFT -> {
        renderState.targetOffsetX = -1f
        playerDashResetTimer = 0.24f
        repeat(3) { idx ->
          renderState.afterImages.add(
              ArenaRenderState.AfterImage(
                  offsetX = -0.3f * (idx + 1),
                  life = 0.22f,
                  maxLife = 0.22f,
              ))
        }
      }
      PlayerAction.DODGE_RIGHT -> {
        renderState.targetOffsetX = 1f
        playerDashResetTimer = 0.24f
        repeat(3) { idx ->
          renderState.afterImages.add(
              ArenaRenderState.AfterImage(
                  offsetX = 0.3f * (idx + 1),
                  life = 0.22f,
                  maxLife = 0.22f,
              ))
        }
      }
      PlayerAction.PARRY -> {
        renderState.targetOffsetX = 0f
        renderState.parryShieldTimer = 0.24f
      }
    }
  }

  private fun resolveSuccessfulCounter(
      isPerfect: Boolean,
      isParry: Boolean,
      isDirectional: Boolean,
      rawNowMs: Long,
  ) {
    val cur = _state.value
    val mods = cur.activeModifiers

    var damage =
        when {
          isParry && isPerfect -> 28
          isParry -> 18
          isPerfect -> 20
          else -> 12
        }

    if (isParry && isPerfect && Modifier.SHOCKWAVE_PARRY in mods) {
      damage += 18
      renderState.shockwaves.add(ArenaRenderState.ShockwaveRing(0.15f, 0xFFFFD000, 0.42f, 0.42f))
    }
    if (isParry && Modifier.COMBO_SURGE in mods) {
      damage = (damage * 1.15f).toInt()
    }
    if (Modifier.TEMPO_OVERCLOCK in mods) {
      damage = (damage * 1.35f).toInt()
    }
    if (Modifier.GLASS_CANNON in mods) {
      damage *= 2
    }

    val comboGain = if (isParry && isPerfect) 2 else 1
    val newCombo = cur.combo + comboGain
    val newMaxCombo = maxOf(cur.maxCombo, newCombo)

    // Vampiric Rhythm heals 1 HP on every 15-hit combo threshold
    var healedHp = cur.playerHp
    if (Modifier.VAMPIRIC_RHYTHM in mods && newCombo / 15 > cur.combo / 15) {
      healedHp = (cur.playerHp + 1).coerceAtMost(cur.playerMaxHp)
      spawnPopup("HP +1", 0xFF00FF9D, y = 0.62f)
    }

    // Score calculation
    val basePoints = if (isPerfect) 150 else 85
    val comboScale = if (Modifier.COMBO_SURGE in mods) 20 else 10
    val overclockMult = if (Modifier.TEMPO_OVERCLOCK in mods) 1.35f else 1f
    val pointsEarned = ((basePoints + newCombo * comboScale) * overclockMult).toInt()
    val newScore = cur.score + pointsEarned

    val newEnemyHp = (cur.enemyHp - damage).coerceAtLeast(0)

    // Feedback: SFX, Haptics, Hit-Stop, Particles
    if (isParry) {
      callbacks.onPlaySfx(SoundId.PARRY_CLANG)
      if (!firstParryReported) {
        firstParryReported = true
        callbacks.onFirstParry()
      }
      if (isPerfect) {
        hitStopUntilMs = rawNowMs + HIT_STOP_PARRY_MS
        callbacks.onHapticHeavy()
        renderState.screenShakeTrauma = (renderState.screenShakeTrauma + 0.45f).coerceAtMost(1f)
      } else {
        callbacks.onHapticClick()
      }
      spawnPopup(if (isPerfect) TimingJudgment.PARRY.label else TimingJudgment.GOOD.label, 0xFFFFD000)
      spawnBurst(0.5f, 0.30f, 0xFFFFD000, count = if (isPerfect) 22 else 12)
    } else {
      callbacks.onPlaySfx(SoundId.DODGE_WHOOSH)
      if (isPerfect) {
        callbacks.onHapticHeavy()
        if (isDirectional && Modifier.PHANTOM_STEP in mods) {
          invulnerableUntilMs = rawNowMs + PHANTOM_INVULN_MS
        }
        spawnPopup(TimingJudgment.PERFECT.label, TimingJudgment.PERFECT.colorHex)
        spawnBurst(0.5f, 0.30f, 0xFF00F0FF, count = 16)
      } else {
        callbacks.onHapticTick()
        spawnPopup(TimingJudgment.GOOD.label, TimingJudgment.GOOD.colorHex)
        spawnBurst(0.5f, 0.30f, 0xFF00FF9D, count = 10)
      }
    }

    renderState.enemyHitFlashTimer = 0.14f
    renderState.shockwaves.add(
        ArenaRenderState.ShockwaveRing(
            radiusFraction = 0.08f,
            colorHex = if (isParry) 0xFFFFD000 else 0xFF00F0FF,
            life = 0.30f,
            maxLife = 0.30f,
        ))

    if (!combo30Reported && newCombo >= 30) {
      combo30Reported = true
      callbacks.onComboMilestone(newCombo)
    }

    _state.value =
        cur.copy(
            playerHp = healedHp,
            enemyHp = newEnemyHp,
            score = newScore,
            isNewBest = newScore > bestScoreRecord && newScore > 0,
            combo = newCombo,
            maxCombo = newMaxCombo,
            perfectCount = cur.perfectCount + if (isPerfect) 1 else 0,
            goodCount = cur.goodCount + if (!isPerfect) 1 else 0,
        )

    if (newEnemyHp <= 0) {
      handleWaveCleared()
    }
  }

  private fun resolveFeintRead() {
    val cur = _state.value
    val newCombo = cur.combo + 1
    val newMaxCombo = maxOf(cur.maxCombo, newCombo)
    val points = if (Modifier.TEMPO_OVERCLOCK in cur.activeModifiers) 100 else 75
    val newScore = cur.score + points

    callbacks.onPlaySfx(SoundId.UI_CLICK)
    callbacks.onHapticTick()
    spawnPopup(TimingJudgment.FEINT_READ.label, TimingJudgment.FEINT_READ.colorHex)
    spawnBurst(0.5f, 0.32f, TimingJudgment.FEINT_READ.colorHex, count = 12)

    if (!combo30Reported && newCombo >= 30) {
      combo30Reported = true
      callbacks.onComboMilestone(newCombo)
    }

    _state.value =
        cur.copy(
            score = newScore,
            isNewBest = newScore > bestScoreRecord && newScore > 0,
            combo = newCombo,
            maxCombo = newMaxCombo,
            perfectCount = cur.perfectCount + 1,
        )
  }

  private fun applyPlayerDamage(label: String) {
    val rawNowMs = clockProvider.getAudioClockMs()
    if (rawNowMs < invulnerableUntilMs) {
      spawnPopup("PHANTOM!", 0xFF00F0FF)
      return
    }

    val cur = _state.value
    val newHp = (cur.playerHp - 1).coerceAtLeast(0)
    callbacks.onPlaySfx(SoundId.PLAYER_HIT)
    callbacks.onHapticHeavy()
    renderState.screenShakeTrauma = 0.9f
    renderState.damageFlashAlpha = 0.78f
    spawnPopup(label, TimingJudgment.MISS.colorHex, y = 0.68f)
    spawnBurst(0.5f + renderState.playerOffsetX * 0.22f, 0.74f, TimingJudgment.MISS.colorHex, count = 20)

    if (newHp <= 0) {
      _state.value =
          cur.copy(
              playerHp = 0,
              combo = 0,
              missCount = cur.missCount + 1,
              phase = RunPhase.GAME_OVER,
          )
      callbacks.onRunFinished(cur.score, cur.wave)
    } else {
      _state.value =
          cur.copy(
              playerHp = newHp,
              combo = 0,
              missCount = cur.missCount + 1,
          )
    }
  }

  private fun handleWaveCleared() {
    val cur = _state.value
    callbacks.onPlaySfx(SoundId.WAVE_CLEAR)
    callbacks.onHapticHeavy()
    callbacks.onWaveCleared(cur.wave, cur.archetype)
    spawnBurst(0.5f, 0.28f, cur.archetype.primaryColorHex, count = 36)
    renderState.shockwaves.add(
        ArenaRenderState.ShockwaveRing(0.1f, cur.archetype.primaryColorHex, 0.55f, 0.55f))

    val available =
        Modifier.entries.filter { it !in cur.activeModifiers }.ifEmpty { Modifier.entries.toList() }
    val choices = available.shuffled().take(3)

    _state.value =
        cur.copy(
            phase = RunPhase.MODIFIER_DRAFT,
            draftChoices = choices,
            score = cur.score + 250 * cur.wave,
        )
  }

  fun selectModifier(modifier: Modifier) {
    val cur = _state.value
    if (cur.phase != RunPhase.MODIFIER_DRAFT) return

    callbacks.onPlaySfx(SoundId.UI_CLICK)
    callbacks.onHapticClick()

    val updatedMods = (cur.activeModifiers + modifier).distinct()
    var maxHp = cur.playerMaxHp
    var hp = cur.playerHp

    if (modifier == Modifier.RESONANT_CORE) {
      if (Modifier.GLASS_CANNON !in updatedMods) {
        maxHp += 1
        hp = (hp + 1).coerceAtMost(maxHp)
      }
    }
    if (modifier == Modifier.GLASS_CANNON) {
      maxHp = 2
      hp = hp.coerceAtMost(2)
    }

    val nextWave = cur.wave + 1
    val nextArchetype = EnemyArchetype.forWave(nextWave)
    val nextBpm =
        WavePatternBuilder.effectiveBpm(
            wave = nextWave,
            archetype = nextArchetype,
            hasTempoOverclock = Modifier.TEMPO_OVERCLOCK in updatedMods,
            customPracticeBpm = practiceCustomBpm,
        )
    val nextEnemyHp = WavePatternBuilder.enemyMaxHp(nextWave, nextArchetype)

    renderState.activeTelegraph = null
    renderState.enemyWindupType = null
    renderState.enemyWindupProgress = 0f

    _state.value =
        cur.copy(
            phase = RunPhase.PLAYING,
            wave = nextWave,
            archetype = nextArchetype,
            effectiveBpm = nextBpm,
            playerHp = hp,
            playerMaxHp = maxHp,
            enemyHp = nextEnemyHp,
            enemyMaxHp = nextEnemyHp,
            activeModifiers = updatedMods,
            draftChoices = emptyList(),
        )

    prepareWaveEvents(nextWave, nextArchetype, nextBpm)
  }

  private fun triggerEnemySlashVisual(type: AttackType) {
    renderState.enemySlashType = type
    renderState.enemySlashTimer = 0.22f
  }

  private fun spawnPopup(text: String, colorHex: Long, x: Float = 0.5f, y: Float = 0.48f) {
    renderState.popups.add(
        ArenaRenderState.FloatingPopup(
            text = text,
            colorHex = colorHex,
            x = x,
            y = y,
            life = 0.65f,
            maxLife = 0.65f,
        ))
  }

  private fun spawnBurst(nx: Float, ny: Float, colorHex: Long, count: Int) {
    repeat(count) {
      if (renderState.particles.size >= 160) {
        renderState.particles.removeAt(0)
      }
      val angle = Random.nextFloat() * 6.2831855f
      val speed = 0.25f + Random.nextFloat() * 0.85f
      val life = 0.32f + Random.nextFloat() * 0.28f
      renderState.particles.add(
          ArenaRenderState.Particle(
              x = nx,
              y = ny,
              vx = cos(angle) * speed,
              vy = sin(angle) * speed,
              radius = 3.5f + Random.nextFloat() * 6f,
              colorHex = colorHex,
              life = life,
              maxLife = life,
          ))
    }
  }

  private fun updateVisualParticlesAndDecay(dt: Float) {
    if (playerDashResetTimer > 0f) {
      playerDashResetTimer -= dt
      if (playerDashResetTimer <= 0f) {
        renderState.targetOffsetX = 0f
      }
    }
    renderState.playerOffsetX += (renderState.targetOffsetX - renderState.playerOffsetX) * (dt * 20f).coerceAtMost(1f)

    if (renderState.parryShieldTimer > 0f) {
      renderState.parryShieldTimer = (renderState.parryShieldTimer - dt).coerceAtLeast(0f)
    }
    if (renderState.enemyHitFlashTimer > 0f) {
      renderState.enemyHitFlashTimer = (renderState.enemyHitFlashTimer - dt).coerceAtLeast(0f)
    }
    if (renderState.enemySlashTimer > 0f) {
      renderState.enemySlashTimer = (renderState.enemySlashTimer - dt).coerceAtLeast(0f)
    }
    if (renderState.screenShakeTrauma > 0f) {
      renderState.screenShakeTrauma = (renderState.screenShakeTrauma - dt * 2.8f).coerceAtLeast(0f)
    }
    if (renderState.damageFlashAlpha > 0f) {
      renderState.damageFlashAlpha = (renderState.damageFlashAlpha - dt * 2.6f).coerceAtLeast(0f)
    }

    var pIdx = renderState.particles.size - 1
    while (pIdx >= 0) {
      val p = renderState.particles[pIdx]
      p.life -= dt
      if (p.life <= 0f) {
        renderState.particles.removeAt(pIdx)
      } else {
        p.x += p.vx * dt
        p.y += p.vy * dt
        p.vx *= 0.94f
        p.vy *= 0.94f
      }
      pIdx--
    }

    var popIdx = renderState.popups.size - 1
    while (popIdx >= 0) {
      val pop = renderState.popups[popIdx]
      pop.life -= dt
      if (pop.life <= 0f) {
        renderState.popups.removeAt(popIdx)
      } else {
        pop.y -= dt * 0.14f
      }
      popIdx--
    }

    var ringIdx = renderState.shockwaves.size - 1
    while (ringIdx >= 0) {
      val ring = renderState.shockwaves[ringIdx]
      ring.life -= dt
      if (ring.life <= 0f) {
        renderState.shockwaves.removeAt(ringIdx)
      } else {
        ring.radiusFraction += dt * 1.15f
      }
      ringIdx--
    }

    var imgIdx = renderState.afterImages.size - 1
    while (imgIdx >= 0) {
      val img = renderState.afterImages[imgIdx]
      img.life -= dt
      if (img.life <= 0f) {
        renderState.afterImages.removeAt(imgIdx)
      }
      imgIdx--
    }
  }
}
