package com.lunar.sakra.engine.rhythm

import com.lunar.sakra.model.AttackEvent
import com.lunar.sakra.model.AttackType
import com.lunar.sakra.model.EnemyArchetype
import kotlin.random.Random

/**
 * Generates beat-locked rhythmic attack patterns tailored to each [EnemyArchetype] and wave.
 * Pure Kotlin for deterministic unit testing and instant wave generation.
 */
object WavePatternBuilder {

  fun effectiveBpm(
      wave: Int,
      archetype: EnemyArchetype,
      hasTempoOverclock: Boolean,
      customPracticeBpm: Int? = null,
  ): Float {
    val base =
        customPracticeBpm?.toFloat()
            ?: when {
              wave <= 4 -> archetype.baseBpm.toFloat()
              else -> (140 + (wave - 5) * 4).coerceAtMost(188).toFloat()
            }
    return if (hasTempoOverclock) base * 1.10f else base
  }

  fun enemyMaxHp(wave: Int, archetype: EnemyArchetype): Int =
      if (wave <= 4) archetype.baseHp else 240 + (wave - 5) * 35

  /**
   * Appends a bar/phrase of [AttackEvent]s starting at [startBeat] anchored at [originAudioTimeMs].
   * Returns the next free beat cursor and next event ID.
   */
  fun generatePhrase(
      wave: Int,
      archetype: EnemyArchetype,
      bpm: Float,
      originAudioTimeMs: Long,
      startBeat: Float,
      startingEventId: Int,
      rng: Random = Random.Default,
  ): Triple<List<AttackEvent>, Float, Int> {
    val beatMs = 60_000.0 / bpm.toDouble()
    val events = ArrayList<AttackEvent>()
    var nextId = startingEventId
    var cursor = startBeat

    fun addAttack(type: AttackType, windupBeats: Float = 1.0f) {
      val teleBeat = cursor
      val impBeat = teleBeat + windupBeats
      events.add(
          AttackEvent(
              id = nextId++,
              type = type,
              telegraphBeat = teleBeat,
              impactBeat = impBeat,
              telegraphTimeMs = originAudioTimeMs + (teleBeat * beatMs).toLong(),
              impactTimeMs = originAudioTimeMs + (impBeat * beatMs).toLong(),
          ))
    }

    val effectiveArchetype =
        if (archetype == EnemyArchetype.ENDLESS_OVERDRIVE) {
          when ((wave - 5) % 3) {
            0 -> EnemyArchetype.NEON_RONIN
            1 -> EnemyArchetype.SYNCOPATOR
            else -> EnemyArchetype.APEX_PULSE
          }
        } else {
          archetype
        }

    when (effectiveArchetype) {
      EnemyArchetype.METRONOME -> {
        // Steady 4-strike phrase on-beat with 2-beat cadence
        repeat(4) { idx ->
          val type = if ((idx + rng.nextInt(2)) % 2 == 0) AttackType.LEFT_STRIKE else AttackType.RIGHT_STRIKE
          addAttack(type, windupBeats = 1.0f)
          cursor += 2.0f
        }
      }

      EnemyArchetype.NEON_RONIN -> {
        // 2-hit directional combos + Gold Heavy Strikes
        val roll = rng.nextInt(3)
        when (roll) {
          0 -> {
            addAttack(AttackType.LEFT_STRIKE, 1.0f)
            cursor += 1.0f
            addAttack(AttackType.RIGHT_STRIKE, 1.0f)
            cursor += 2.0f
            addAttack(AttackType.HEAVY_CENTER, 1.0f)
            cursor += 2.5f
          }
          1 -> {
            addAttack(AttackType.HEAVY_CENTER, 1.0f)
            cursor += 2.0f
            addAttack(AttackType.RIGHT_STRIKE, 1.0f)
            cursor += 1.0f
            addAttack(AttackType.LEFT_STRIKE, 1.0f)
            cursor += 2.5f
          }
          else -> {
            addAttack(AttackType.LEFT_STRIKE, 1.0f)
            cursor += 1.5f
            addAttack(AttackType.HEAVY_CENTER, 1.0f)
            cursor += 1.5f
            addAttack(AttackType.HEAVY_CENTER, 1.0f)
            cursor += 2.5f
          }
        }
      }

      EnemyArchetype.SYNCOPATOR -> {
        // Off-beat syncopation (+0.5 beat) and Purple Feints
        when (rng.nextInt(3)) {
          0 -> {
            addAttack(AttackType.FEINT, 1.0f)
            cursor += 1.5f
            addAttack(AttackType.LEFT_STRIKE, 1.0f)
            cursor += 1.5f
            addAttack(AttackType.RIGHT_STRIKE, 1.0f)
            cursor += 2.0f
          }
          1 -> {
            addAttack(AttackType.RIGHT_STRIKE, 1.0f)
            cursor += 1.5f
            addAttack(AttackType.FEINT, 1.0f)
            cursor += 1.5f
            addAttack(AttackType.HEAVY_CENTER, 1.0f)
            cursor += 2.5f
          }
          else -> {
            addAttack(AttackType.LEFT_STRIKE, 1.0f)
            cursor += 1.0f
            addAttack(AttackType.FEINT, 1.0f)
            cursor += 1.5f
            addAttack(AttackType.HEAVY_CENTER, 1.0f)
            cursor += 2.5f
          }
        }
      }

      EnemyArchetype.APEX_PULSE,
      EnemyArchetype.ENDLESS_OVERDRIVE -> {
        // Multi-hit strings mixing directional strikes, parries, and feints
        val restShrink = if (wave >= 5) ((wave - 5) * 0.08f).coerceAtMost(0.4f) else 0f
        when (rng.nextInt(3)) {
          0 -> {
            addAttack(AttackType.LEFT_STRIKE, 1.0f)
            cursor += 1.0f
            addAttack(AttackType.RIGHT_STRIKE, 1.0f)
            cursor += 1.0f
            addAttack(AttackType.HEAVY_CENTER, 1.0f)
            cursor += (2.2f - restShrink)
          }
          1 -> {
            addAttack(AttackType.FEINT, 1.0f)
            cursor += 1.25f
            addAttack(AttackType.HEAVY_CENTER, 1.0f)
            cursor += 1.25f
            addAttack(AttackType.LEFT_STRIKE, 1.0f)
            cursor += (2.2f - restShrink)
          }
          else -> {
            addAttack(AttackType.HEAVY_CENTER, 1.0f)
            cursor += 1.0f
            addAttack(AttackType.RIGHT_STRIKE, 1.0f)
            cursor += 1.25f
            addAttack(AttackType.FEINT, 1.0f)
            cursor += 1.25f
            addAttack(AttackType.HEAVY_CENTER, 1.0f)
            cursor += (2.2f - restShrink)
          }
        }
      }
    }

    return Triple(events, cursor, nextId)
  }
}
