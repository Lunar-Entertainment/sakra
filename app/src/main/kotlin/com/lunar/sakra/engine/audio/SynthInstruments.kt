package com.lunar.sakra.engine.audio

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class DrumId {
  KICK,
  SNARE,
  CLAP,
  HIHAT_CLOSED,
  HIHAT_OPEN,
  CRASH,
  TOM_HIGH,
  TOM_MID,
  TOM_LOW,
}

enum class SynthPatch {
  REESE_BASS,
  ACID_ARP,
  NEON_LEAD,
  WARM_PAD,
  FM_BELL,
  CHORD_STAB,
}

/**
 * Pure Kotlin 44.1kHz procedural PCM synthesizer for drums, chromatic synthwave patches,
 * and crisp combat telegraphs/SFX. Zero external audio assets required.
 */
object SynthInstruments {

  const val SAMPLE_RATE = 44100

  private val drumCache: Map<DrumId, ShortArray> by lazy {
    mapOf(
        DrumId.KICK to synthKick(),
        DrumId.SNARE to synthSnare(),
        DrumId.CLAP to synthClap(),
        DrumId.HIHAT_CLOSED to synthHiHatClosed(),
        DrumId.HIHAT_OPEN to synthHiHatOpen(),
        DrumId.CRASH to synthCrash(),
        DrumId.TOM_HIGH to synthTom(195.0),
        DrumId.TOM_MID to synthTom(138.0),
        DrumId.TOM_LOW to synthTom(92.0),
    )
  }

  private val noteCache = ConcurrentHashMap<Int, ShortArray>()

  fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

  fun getDrum(id: DrumId): ShortArray = drumCache.getValue(id)

  fun getNote(patch: SynthPatch, midiNote: Int): ShortArray {
    val key = (patch.ordinal shl 8) or (midiNote and 0xFF)
    return noteCache.getOrPut(key) {
      val freq = midiToFreq(midiNote)
      when (patch) {
        SynthPatch.REESE_BASS -> synthReeseBass(freq)
        SynthPatch.ACID_ARP -> synthAcidArp(freq)
        SynthPatch.NEON_LEAD -> synthNeonLead(freq)
        SynthPatch.WARM_PAD -> synthWarmPad(freq)
        SynthPatch.FM_BELL -> synthFmBell(freq)
        SynthPatch.CHORD_STAB -> synthChordStab(freq)
      }
    }
  }

  fun prewarmNotes(pairs: Iterable<Pair<SynthPatch, Int>>) {
    for ((patch, midi) in pairs) {
      getNote(patch, midi)
    }
  }

  private fun toSample(v: Double): Short =
      (v * 32767.0).toInt().coerceIn(-32768, 32767).toShort()

  // ---------------- DRUMS ----------------

  fun synthKick(): ShortArray {
    val len = (SAMPLE_RATE * 0.165).toInt()
    val out = ShortArray(len)
    var phase = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      val freq = 44.0 + 141.0 * exp(-20.0 * t)
      val env = (1.0 - exp(-90.0 * t)) * exp(-6.2 * t)
      phase += 2.0 * PI * freq / SAMPLE_RATE
      val body = tanh(sin(phase) * 1.45)
      val click = if (i < 130) (1.0 - i / 130.0) * 0.38 else 0.0
      out[i] = toSample((body * env + click) * 0.88)
    }
    return out
  }

  fun synthSnare(): ShortArray {
    val len = (SAMPLE_RATE * 0.185).toInt()
    val out = ShortArray(len)
    val rng = Random(42)
    var phase = 0.0
    var lp = 0.0
    var hpPrev = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      val toneEnv = exp(-15.0 * t)
      val noiseEnv = exp(-7.2 * t) * (1.0 - exp(-80.0 * t))
      val gateEnv = if (t < 0.72) 1.0 else (1.0 - (t - 0.72) / 0.28).coerceAtLeast(0.0)
      phase += 2.0 * PI * (195.0 - 55.0 * t) / SAMPLE_RATE
      val body = sin(phase) * toneEnv * 0.52

      val raw = rng.nextDouble() * 2.0 - 1.0
      val hp = raw - hpPrev * 0.72
      hpPrev = raw
      lp += 0.45 * (hp - lp)

      val crisp = lp * noiseEnv * gateEnv * 0.72
      out[i] = toSample(tanh((body + crisp) * 1.15) * 0.82)
    }
    return out
  }

  fun synthClap(): ShortArray {
    val len = (SAMPLE_RATE * 0.130).toInt()
    val out = ShortArray(len)
    val rng = Random(108)
    var hpPrev = 0.0
    val tapOffsets = intArrayOf(0, 480, 960)
    for (i in 0 until len) {
      val raw = rng.nextDouble() * 2.0 - 1.0
      val hp = raw - hpPrev * 0.80
      hpPrev = raw
      var env = 0.0
      for (tap in tapOffsets) {
        if (i >= tap) {
          val dt = (i - tap).toDouble() / SAMPLE_RATE
          env += exp(-32.0 * dt) * 0.48
        }
      }
      val tail = exp(-16.0 * (i.toDouble() / SAMPLE_RATE)) * 0.35
      out[i] = toSample(tanh(hp * (env + tail)) * 0.74)
    }
    return out
  }

  fun synthHiHatClosed(): ShortArray {
    val len = (SAMPLE_RATE * 0.045).toInt()
    val out = ShortArray(len)
    val rng = Random(7)
    var prev = 0.0
    var p1 = 0.0
    var p2 = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      val raw = rng.nextDouble() * 2.0 - 1.0
      val hp = raw - prev * 0.90
      prev = raw
      p1 += 2.0 * PI * 6420.0 / SAMPLE_RATE
      p2 += 2.0 * PI * 9310.0 / SAMPLE_RATE
      val metallic = sin(p1 + sin(p2) * 1.5) * 0.28
      val env = exp(-15.5 * t)
      out[i] = toSample((hp * 0.72 + metallic) * env * 0.56)
    }
    return out
  }

  fun synthHiHatOpen(): ShortArray {
    val len = (SAMPLE_RATE * 0.180).toInt()
    val out = ShortArray(len)
    val rng = Random(77)
    var prev = 0.0
    var p1 = 0.0
    var p2 = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      val raw = rng.nextDouble() * 2.0 - 1.0
      val hp = raw - prev * 0.88
      prev = raw
      p1 += 2.0 * PI * 5890.0 / SAMPLE_RATE
      p2 += 2.0 * PI * 8640.0 / SAMPLE_RATE
      val metallic = sin(p1 + sin(p2) * 1.7) * 0.30
      val env = (1.0 - exp(-80.0 * t)) * exp(-6.2 * t)
      out[i] = toSample((hp * 0.70 + metallic) * env * 0.52)
    }
    return out
  }

  fun synthCrash(): ShortArray {
    val len = (SAMPLE_RATE * 0.70).toInt()
    val out = ShortArray(len)
    val rng = Random(303)
    var prev = 0.0
    var p1 = 0.0
    var p2 = 0.0
    var p3 = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      val raw = rng.nextDouble() * 2.0 - 1.0
      val hp = raw - prev * 0.86
      prev = raw
      p1 += 2.0 * PI * 3180.0 / SAMPLE_RATE
      p2 += 2.0 * PI * 4720.0 / SAMPLE_RATE
      p3 += 2.0 * PI * 7110.0 / SAMPLE_RATE
      val shimmer = (sin(p1) + sin(p2) + sin(p3)) * 0.14
      val env = (1.0 - exp(-65.0 * t)) * exp(-4.8 * t)
      out[i] = toSample((hp * 0.72 + shimmer) * env * 0.52)
    }
    return out
  }

  fun synthTom(startFreq: Double): ShortArray {
    val len = (SAMPLE_RATE * 0.15).toInt()
    val out = ShortArray(len)
    var phase = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      val freq = startFreq * (0.55 + 0.75 * exp(-12.0 * t))
      phase += 2.0 * PI * freq / SAMPLE_RATE
      val env = (1.0 - exp(-70.0 * t)) * exp(-7.5 * t)
      out[i] = toSample(tanh(sin(phase) * 1.25) * env * 0.75)
    }
    return out
  }

  // ---------------- MELODIC / HARMONIC SYNTH PATCHES ----------------

  private fun synthReeseBass(freq: Double): ShortArray {
    val len = (SAMPLE_RATE * 0.23).toInt()
    val out = ShortArray(len)
    var p1 = 0.0
    var p2 = 0.0
    var pSub = 0.0
    var lp = 0.0
    val f1 = freq * 0.996 // -7 cents
    val f2 = freq * 1.004 // +7 cents
    val fSub = freq * 0.5
    for (i in 0 until len) {
      val t = i.toDouble() / len
      p1 = (p1 + f1 / SAMPLE_RATE) % 1.0
      p2 = (p2 + f2 / SAMPLE_RATE) % 1.0
      pSub = (pSub + fSub / SAMPLE_RATE) % 1.0

      val saw1 = p1 * 2.0 - 1.0
      val saw2 = p2 * 2.0 - 1.0
      val sub = sin(2.0 * PI * pSub)
      val raw = (saw1 + saw2) * 0.42 + sub * 0.50

      val cutoff = 0.14 + 0.36 * exp(-6.5 * t)
      lp += cutoff * (raw - lp)
      val env = (1.0 - exp(-55.0 * t)) * exp(-4.2 * t)
      out[i] = toSample(tanh(lp * 1.25) * env * 0.72)
    }
    return out
  }

  private fun synthAcidArp(freq: Double): ShortArray {
    val len = (SAMPLE_RATE * 0.165).toInt()
    val out = ShortArray(len)
    var p1 = 0.0
    var p2 = 0.0
    var lp = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      p1 = (p1 + freq / SAMPLE_RATE) % 1.0
      p2 = (p2 + (freq * 1.005) / SAMPLE_RATE) % 1.0
      val saw = p1 * 2.0 - 1.0
      val pulse = if (p2 < 0.35) 1.0 else -1.0
      val raw = saw * 0.58 + pulse * 0.42
      val cutoff = 0.16 + 0.65 * exp(-10.5 * t)
      lp += cutoff * (raw - lp)
      val env = (1.0 - exp(-80.0 * t)) * exp(-6.2 * t)
      out[i] = toSample(lp * env * 0.62)
    }
    return out
  }

  private fun synthNeonLead(freq: Double): ShortArray {
    val len = (SAMPLE_RATE * 0.32).toInt()
    val out = ShortArray(len)
    var p1 = 0.0
    var p2 = 0.0
    var lp = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      val vibrato = 1.0 + sin(2.0 * PI * 5.5 * (t * 0.32)) * 0.004 * (t.coerceAtMost(0.4) / 0.4)
      val f1 = freq * vibrato * 0.996
      val f2 = freq * vibrato * 1.004
      p1 = (p1 + f1 / SAMPLE_RATE) % 1.0
      p2 = (p2 + f2 / SAMPLE_RATE) % 1.0
      val saw1 = p1 * 2.0 - 1.0
      val sqr2 = if (p2 < 0.5) 0.85 else -0.85
      val raw = saw1 * 0.55 + sqr2 * 0.45
      val cutoff = 0.30 + 0.45 * exp(-5.0 * t)
      lp += cutoff * (raw - lp)
      val env = (1.0 - exp(-45.0 * t)) * exp(-3.4 * t)
      out[i] = toSample(tanh(lp * 1.15) * env * 0.58)
    }
    return out
  }

  private fun synthWarmPad(freq: Double): ShortArray {
    val len = (SAMPLE_RATE * 0.95).toInt()
    val out = ShortArray(len)
    var p1 = 0.0
    var p2 = 0.0
    var p3 = 0.0
    var lp = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      p1 = (p1 + (freq * 0.995) / SAMPLE_RATE) % 1.0
      p2 = (p2 + freq / SAMPLE_RATE) % 1.0
      p3 = (p3 + (freq * 1.005) / SAMPLE_RATE) % 1.0
      val raw = ((p1 * 2.0 - 1.0) + (p2 * 2.0 - 1.0) + (p3 * 2.0 - 1.0)) / 3.0
      lp += 0.14 * (raw - lp)
      val attack = (t / 0.10).coerceIn(0.0, 1.0)
      val release = ((1.0 - t) / 0.25).coerceIn(0.0, 1.0)
      val env = attack * release
      out[i] = toSample(lp * env * 0.44)
    }
    return out
  }

  private fun synthFmBell(freq: Double): ShortArray {
    val len = (SAMPLE_RATE * 0.34).toInt()
    val out = ShortArray(len)
    var pCar = 0.0
    var pMod = 0.0
    val modFreq = freq * 2.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      pCar += 2.0 * PI * freq / SAMPLE_RATE
      pMod += 2.0 * PI * modFreq / SAMPLE_RATE
      val modIndex = 2.6 * exp(-6.5 * t)
      val bell = sin(pCar + sin(pMod) * modIndex) * 0.75 + sin(pCar * 0.5) * 0.25
      val env = (1.0 - exp(-90.0 * t)) * exp(-5.0 * t)
      out[i] = toSample(bell * env * 0.52)
    }
    return out
  }

  private fun synthChordStab(freq: Double): ShortArray {
    val len = (SAMPLE_RATE * 0.19).toInt()
    val out = ShortArray(len)
    var p1 = 0.0
    var p2 = 0.0
    var lp = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      p1 = (p1 + (freq * 0.996) / SAMPLE_RATE) % 1.0
      p2 = (p2 + (freq * 1.004) / SAMPLE_RATE) % 1.0
      val raw = ((p1 * 2.0 - 1.0) + (p2 * 2.0 - 1.0)) * 0.5
      val cutoff = 0.20 + 0.60 * exp(-9.0 * t)
      lp += cutoff * (raw - lp)
      val env = (1.0 - exp(-70.0 * t)) * exp(-5.5 * t)
      out[i] = toSample(lp * env * 0.55)
    }
    return out
  }

  // ---------------- COMBAT & UI SFX ----------------

  fun synthSweep(startFreq: Double, endFreq: Double, durationMs: Int, gain: Double): ShortArray {
    val len = (SAMPLE_RATE * durationMs) / 1000
    val out = ShortArray(len)
    var phase = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      val freq = startFreq + (endFreq - startFreq) * t
      phase += 2.0 * PI * freq / SAMPLE_RATE
      val env = (1.0 - exp(-50.0 * t)) * exp(-5.0 * t)
      out[i] = toSample(sin(phase) * env * gain)
    }
    return out
  }

  fun synthHeavyChord(durationMs: Int): ShortArray {
    val len = (SAMPLE_RATE * durationMs) / 1000
    val out = ShortArray(len)
    val freqs = doubleArrayOf(440.0, 659.25, 880.0)
    val phases = DoubleArray(freqs.size)
    for (i in 0 until len) {
      val t = i.toDouble() / len
      var sum = 0.0
      for (f in freqs.indices) {
        phases[f] += 2.0 * PI * freqs[f] / SAMPLE_RATE
        sum += sin(phases[f])
      }
      val env = (1.0 - exp(-45.0 * t)) * exp(-4.2 * t)
      out[i] = toSample((sum / freqs.size) * env * 0.78)
    }
    return out
  }

  fun synthFeintWarp(durationMs: Int): ShortArray {
    val len = (SAMPLE_RATE * durationMs) / 1000
    val out = ShortArray(len)
    var phase = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      val vibrato = sin(2.0 * PI * 28.0 * t) * 140.0
      val freq = 620.0 - 180.0 * t + vibrato
      phase += 2.0 * PI * freq / SAMPLE_RATE
      val env = (1.0 - exp(-40.0 * t)) * exp(-4.5 * t)
      out[i] = toSample(sin(phase) * env * 0.68)
    }
    return out
  }

  fun synthParryClang(durationMs: Int): ShortArray {
    val len = (SAMPLE_RATE * durationMs) / 1000
    val out = ShortArray(len)
    var p1 = 0.0
    var p2 = 0.0
    var p3 = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      p1 += 2.0 * PI * 987.77 / SAMPLE_RATE
      p2 += 2.0 * PI * 1480.0 / SAMPLE_RATE
      p3 += 2.0 * PI * 2217.46 / SAMPLE_RATE
      val mod = sin(p2) * (2.2 * exp(-8.0 * t))
      val bell = sin(p1 + mod) * 0.6 + sin(p3) * 0.4
      val env = exp(-6.2 * t)
      out[i] = toSample(bell * env * 0.86)
    }
    return out
  }

  fun synthWhoosh(durationMs: Int): ShortArray {
    val len = (SAMPLE_RATE * durationMs) / 1000
    val out = ShortArray(len)
    val rng = Random(99)
    var lp = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      val noise = rng.nextDouble() * 2.0 - 1.0
      val cutoff = 0.08 + 0.42 * sin(PI * t)
      lp += cutoff * (noise - lp)
      val env = sin(PI * t) * 0.78
      out[i] = toSample(lp * env)
    }
    return out
  }

  fun synthPlayerHit(durationMs: Int): ShortArray {
    val len = (SAMPLE_RATE * durationMs) / 1000
    val out = ShortArray(len)
    val rng = Random(13)
    var phase = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      phase += 2.0 * PI * (120.0 * exp(-4.0 * t) + 38.0) / SAMPLE_RATE
      val crunch = tanh(sin(phase) * 2.6) * 0.65 + (rng.nextDouble() * 2.0 - 1.0) * 0.35
      val env = exp(-5.0 * t)
      out[i] = toSample(crunch * env * 0.90)
    }
    return out
  }

  fun synthWaveClear(durationMs: Int): ShortArray {
    val len = (SAMPLE_RATE * durationMs) / 1000
    val out = ShortArray(len)
    val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
    var phase = 0.0
    for (i in 0 until len) {
      val t = i.toDouble() / len
      val noteIdx = (t * notes.size).toInt().coerceIn(0, notes.lastIndex)
      phase += 2.0 * PI * notes[noteIdx] / SAMPLE_RATE
      val env = exp(-2.8 * t)
      out[i] = toSample(sin(phase) * env * 0.75)
    }
    return out
  }
}
