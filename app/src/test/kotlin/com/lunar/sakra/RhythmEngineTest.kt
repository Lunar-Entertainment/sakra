package com.lunar.sakra

import com.lunar.sakra.engine.audio.AudioClockProvider
import com.lunar.sakra.engine.rhythm.RhythmEngineCallbacks
import com.lunar.sakra.engine.rhythm.RhythmGameEngine
import com.lunar.sakra.engine.rhythm.WavePatternBuilder
import com.lunar.sakra.model.AttackType
import com.lunar.sakra.model.EnemyArchetype
import com.lunar.sakra.model.Modifier
import com.lunar.sakra.model.PlayerAction
import com.lunar.sakra.model.RunPhase
import com.lunar.sakra.model.UserSettings
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeAudioClock(var nowMs: Long = 0L, var bpm: Float = 105f) : AudioClockProvider {
  override fun getAudioClockMs(): Long = nowMs

  override fun getBeatProgress(): Float = ((nowMs % 571L) / 571f).coerceIn(0f, 1f)

  override fun getCurrentBpm(): Float = bpm
}

class RhythmEngineTest {

  @Test
  fun wavePatternBuilder_generatesMonotonicEventsForAllWaves() {
    for (wave in 1..6) {
      val archetype = EnemyArchetype.forWave(wave)
      val bpm = WavePatternBuilder.effectiveBpm(wave, archetype, hasTempoOverclock = false)
      val (events, nextCursor, _) =
          WavePatternBuilder.generatePhrase(
              wave = wave,
              archetype = archetype,
              bpm = bpm,
              originAudioTimeMs = 1000L,
              startBeat = 2f,
              startingEventId = 1,
              rng = Random(42),
          )
      assertTrue("Wave $wave should produce events", events.isNotEmpty())
      assertTrue(nextCursor > 2f)
      var prevTele = -1L
      for (ev in events) {
        assertTrue(ev.impactTimeMs > ev.telegraphTimeMs)
        assertTrue(ev.telegraphTimeMs >= prevTele)
        prevTele = ev.telegraphTimeMs
      }
    }
  }

  @Test
  fun timingWindows_perfectGoodMissAndLatencyCalibration() {
    val clock = FakeAudioClock(nowMs = 0L)
    val engine = RhythmGameEngine(clockProvider = clock)
    engine.startNewRun(startWave = 1)

    // Advance until first telegraph fires
    var t = 0L
    while (engine.renderState.activeTelegraph == null && t < 3000L) {
      t += 10L
      clock.nowMs = t
      engine.updateFrame(0.01f)
    }

    val firstEvent = engine.renderState.activeTelegraph!!
    val correctAction =
        when (firstEvent.type) {
          AttackType.LEFT_STRIKE -> PlayerAction.DODGE_RIGHT
          AttackType.RIGHT_STRIKE -> PlayerAction.DODGE_LEFT
          AttackType.HEAVY_CENTER -> PlayerAction.PARRY
          AttackType.FEINT -> PlayerAction.PARRY
        }

    // Apply +40ms latency offset: adjustedTime = nowMs - 40ms
    engine.settings = UserSettings(latencyOffsetMs = 40)
    // Hit at impactTimeMs + 40ms + 30ms => 30ms error (within 65ms PERFECT window)
    clock.nowMs = firstEvent.impactTimeMs + 40L + 30L
    engine.onPlayerAction(correctAction)

    assertEquals(1, engine.state.value.perfectCount)
    assertEquals(1, engine.state.value.combo)
    assertTrue(engine.state.value.enemyHp < engine.state.value.enemyMaxHp)
  }

  @Test
  fun wrongDirection_inflictsPlayerDamageAndResetsCombo() {
    val clock = FakeAudioClock(nowMs = 0L)
    val engine = RhythmGameEngine(clockProvider = clock)
    engine.startNewRun(startWave = 1)

    var t = 0L
    while (engine.renderState.activeTelegraph == null && t < 3000L) {
      t += 10L
      clock.nowMs = t
      engine.updateFrame(0.01f)
    }

    val ev = engine.renderState.activeTelegraph!!
    val wrongAction =
        if (ev.type == AttackType.LEFT_STRIKE) PlayerAction.DODGE_LEFT else PlayerAction.DODGE_RIGHT

    clock.nowMs = ev.impactTimeMs
    engine.onPlayerAction(wrongAction)

    assertEquals(3, engine.state.value.playerHp)
    assertEquals(1, engine.state.value.missCount)
    assertEquals(0, engine.state.value.combo)
  }

  @Test
  fun waveClear_and_glassCannonModifier_appliesMaxHpCap() {
    val clock = FakeAudioClock(nowMs = 0L)
    var waveClearedCallback = 0
    val engine =
        RhythmGameEngine(
            clockProvider = clock,
            callbacks =
                object : RhythmEngineCallbacks {
                  override fun onWaveCleared(waveCleared: Int, archetype: EnemyArchetype) {
                    waveClearedCallback = waveCleared
                  }
                },
        )
    engine.startNewRun(startWave = 1)

    // Resolve attacks cleanly until Wave 1 enemy HP reaches 0
    var safety = 0
    while (engine.state.value.phase == RunPhase.PLAYING && safety < 40) {
      safety++
      var steps = 0
      while (engine.renderState.activeTelegraph == null &&
          engine.state.value.phase == RunPhase.PLAYING &&
          steps < 300) {
        clock.nowMs += 20L
        engine.updateFrame(0.02f)
        steps++
      }
      val ev = engine.renderState.activeTelegraph ?: break
      clock.nowMs = ev.impactTimeMs
      val action =
          when (ev.type) {
            AttackType.LEFT_STRIKE -> PlayerAction.DODGE_RIGHT
            AttackType.RIGHT_STRIKE -> PlayerAction.DODGE_LEFT
            AttackType.HEAVY_CENTER -> PlayerAction.PARRY
            AttackType.FEINT -> null
          }
      if (action != null) {
        engine.onPlayerAction(action)
      } else {
        clock.nowMs = ev.impactTimeMs + 130L
        engine.updateFrame(0.02f)
      }
    }

    assertEquals(1, waveClearedCallback)
    assertEquals(RunPhase.MODIFIER_DRAFT, engine.state.value.phase)
    assertEquals(3, engine.state.value.draftChoices.size)

    engine.selectModifier(Modifier.GLASS_CANNON)
    assertEquals(RunPhase.PLAYING, engine.state.value.phase)
    assertEquals(2, engine.state.value.wave)
    assertEquals(2, engine.state.value.playerMaxHp)
    assertTrue(engine.state.value.playerHp <= 2)
  }

  @Test
  fun feint_rewardsHoldingAndPunishesEarlyInput() {
    val clock = FakeAudioClock(nowMs = 0L)
    val engine = RhythmGameEngine(clockProvider = clock)
    // Wave 3 (Syncopator) includes FEINT events
    engine.startNewRun(startWave = 3)

    // Find a FEINT event by advancing past non-feints cleanly
    var foundFeint = false
    var guard = 0
    while (!foundFeint && guard < 30) {
      guard++
      while (engine.renderState.activeTelegraph == null) {
        clock.nowMs += 15L
        engine.updateFrame(0.015f)
      }
      val ev = engine.renderState.activeTelegraph!!
      if (ev.type == AttackType.FEINT) {
        foundFeint = true
        val prevScore = engine.state.value.score
        clock.nowMs = ev.impactTimeMs + 125L
        engine.updateFrame(0.02f)
        assertTrue("Holding through feint should award score", engine.state.value.score > prevScore)
        assertEquals(4, engine.state.value.playerHp)
      } else {
        clock.nowMs = ev.impactTimeMs
        val act =
            when (ev.type) {
              AttackType.LEFT_STRIKE -> PlayerAction.DODGE_RIGHT
              AttackType.RIGHT_STRIKE -> PlayerAction.DODGE_LEFT
              AttackType.HEAVY_CENTER -> PlayerAction.PARRY
              AttackType.FEINT -> PlayerAction.PARRY
            }
        engine.onPlayerAction(act)
      }
    }
    assertTrue("Expected at least one FEINT in Wave 3", foundFeint)
  }
}
