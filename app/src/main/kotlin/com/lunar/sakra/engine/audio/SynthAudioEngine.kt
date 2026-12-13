package com.lunar.sakra.engine.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.Process
import com.lunar.sakra.model.AttackType
import com.lunar.sakra.model.UserSettings
import java.util.concurrent.Executors
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/** Abstraction over the audio playback clock for deterministic unit testing and runtime sync. */
interface AudioClockProvider {
  fun getAudioClockMs(): Long

  fun getBeatProgress(): Float

  fun getCurrentBpm(): Float
}

enum class AudioMode {
  SILENT,
  MENU_GROOVE,
  CALIBRATION,
  COMBAT,
}

enum class SoundId(val isMusic: Boolean) {
  TELEGRAPH_LEFT(false),
  TELEGRAPH_RIGHT(false),
  TELEGRAPH_HEAVY(false),
  TELEGRAPH_FEINT(false),
  PARRY_CLANG(false),
  DODGE_WHOOSH(false),
  PLAYER_HIT(false),
  WAVE_CLEAR(false),
  UI_CLICK(false),
}

/**
 * Zero-asset 44.1kHz stereo procedural synthesizer & 16th-note sequencer.
 * Features kick-triggered sidechain ducking, BPM-synced stereo ping-pong delay,
 * dynamic combo layering, and stereo-panned directional combat telegraphs.
 */
class SynthAudioEngine : AudioClockProvider {

  private val sampleRate = SynthInstruments.SAMPLE_RATE
  private val chunkFrames = 512

  private val sfxBuffers: Map<SoundId, ShortArray> = buildSfxWaveforms()

  private class ActiveVoice(
      var active: Boolean = false,
      var pcm: ShortArray = ShortArray(0),
      var pos: Int = 0,
      var delayStartFrames: Int = 0,
      var gainL: Float = 1f,
      var gainR: Float = 1f,
      var isMusic: Boolean = false,
      var sendToDelay: Boolean = false,
      var sidechained: Boolean = false,
  )

  private val maxVoices = 40
  private val voices = Array(maxVoices) { ActiveVoice() }
  private val voiceLock = Any()

  // Pre-allocated 1.0s stereo ping-pong delay lines
  private val delayBufL = FloatArray(sampleRate)
  private val delayBufR = FloatArray(sampleRate)
  private var delayWriteIdx = 0
  private var delayLpL = 0f
  private var delayLpR = 0f
  private var sidechainEnv = 1f

  @Volatile private var mode: AudioMode = AudioMode.SILENT
  @Volatile private var currentTrack: SongTrack = SongTrack.MENU_NIGHTDRIVE
  @Volatile private var bpm: Float = 105f
  @Volatile private var comboIntensity: Int = 0
  @Volatile private var masterVolume: Float = 0.85f
  @Volatile private var musicVolume: Float = 0.75f
  @Volatile private var sfxVolume: Float = 0.95f
  @Volatile private var isMuted: Boolean = false
  @Volatile private var isPaused: Boolean = false

  @Volatile private var running = true
  @Volatile private var totalFramesWritten: Long = 0L
  @Volatile private var beatAnchorFrame: Long = 0L
  @Volatile private var step16Index: Long = 0L
  @Volatile private var nextStepFrame: Long = 0L

  private val prewarmExecutor = Executors.newSingleThreadExecutor()
  private var audioTrack: AudioTrack? = null
  private val mixerThread: Thread

  init {
    prewarmTrackAsync(SongTrack.MENU_NIGHTDRIVE)
    audioTrack = createLowLatencyStereoTrack()
    mixerThread =
        Thread(::runMixerLoop, "Sakra-StereoMixer").apply {
          isDaemon = true
          start()
        }
  }

  private fun createLowLatencyStereoTrack(): AudioTrack? =
      runCatching {
            val minBufBytes =
                AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_STEREO,
                    AudioFormat.ENCODING_PCM_16BIT,
                )
            val bufferBytes = maxOf(minBufBytes, chunkFrames * 4 * 4)
            val builder =
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build())
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build())
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
              builder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            }
            val track = builder.build()
            track.play()
            track
          }
          .getOrNull()

  fun applySettings(settings: UserSettings) {
    masterVolume = settings.masterVolume
    musicVolume = settings.musicVolume
    sfxVolume = settings.sfxVolume
    isMuted = settings.isMuted
  }

  fun setAudioMode(
      newMode: AudioMode,
      newBpm: Float = this.bpm,
      track: SongTrack = this.currentTrack,
  ) {
    val safeBpm = newBpm.coerceIn(60f, 220f)
    if (this.currentTrack != track) {
      prewarmTrackAsync(track)
    }
    synchronized(voiceLock) {
      val resetPattern = this.mode != newMode || this.currentTrack != track
      this.mode = newMode
      this.currentTrack = track
      this.bpm = safeBpm
      if (resetPattern) {
        beatAnchorFrame = totalFramesWritten
        step16Index = 0L
        nextStepFrame = totalFramesWritten
        delayBufL.fill(0f)
        delayBufR.fill(0f)
        sidechainEnv = 1f
      }
    }
  }

  fun setComboIntensity(intensity: Int) {
    comboIntensity = intensity.coerceIn(0, 2)
  }

  fun getCurrentTrackName(): String = currentTrack.displayName

  /** Returns the current beat anchor timestamp in the audio clock domain. */
  fun getBeatOriginTimeMs(): Long = (beatAnchorFrame * 1000L) / sampleRate

  override fun getAudioClockMs(): Long {
    val track = audioTrack
    if (track != null && !isPaused) {
      val headFrames = track.playbackHeadPosition.toLong() and 0xFFFFFFFFL
      if (headFrames > 0L) {
        return (headFrames * 1000L) / sampleRate
      }
    }
    return (totalFramesWritten * 1000L) / sampleRate
  }

  override fun getBeatProgress(): Float {
    val beatMs = 60_000.0 / bpm.toDouble()
    val elapsedMs = (getAudioClockMs() - getBeatOriginTimeMs()).coerceAtLeast(0L).toDouble()
    return ((elapsedMs % beatMs) / beatMs).toFloat().coerceIn(0f, 1f)
  }

  override fun getCurrentBpm(): Float = bpm

  fun playSfx(id: SoundId, gain: Float = 1f, pan: Float = 0f) {
    if (isMuted || isPaused) return
    val pcm = sfxBuffers[id] ?: return
    enqueueVoice(
        pcm = pcm,
        gain = gain,
        pan = pan,
        isMusic = id.isMusic,
        delayStartFrames = 0,
        sendToDelay = false,
        sidechained = false,
    )
  }

  fun playTelegraph(type: AttackType) {
    when (type) {
      AttackType.LEFT_STRIKE -> playSfx(SoundId.TELEGRAPH_LEFT, gain = 1.05f, pan = -0.55f)
      AttackType.RIGHT_STRIKE -> playSfx(SoundId.TELEGRAPH_RIGHT, gain = 1.05f, pan = 0.55f)
      AttackType.HEAVY_CENTER -> playSfx(SoundId.TELEGRAPH_HEAVY, gain = 1.10f, pan = 0f)
      AttackType.FEINT -> playSfx(SoundId.TELEGRAPH_FEINT, gain = 1.0f, pan = 0f)
    }
  }

  private fun enqueueVoice(
      pcm: ShortArray,
      gain: Float,
      pan: Float,
      isMusic: Boolean,
      delayStartFrames: Int,
      sendToDelay: Boolean,
      sidechained: Boolean,
  ) {
    val clampedPan = pan.coerceIn(-1f, 1f)
    val theta = (clampedPan + 1f) * 0.25f * Math.PI.toFloat()
    val gainL = gain * cos(theta) * 1.414f
    val gainR = gain * sin(theta) * 1.414f

    synchronized(voiceLock) {
      for (v in voices) {
        if (!v.active) {
          v.active = true
          v.pcm = pcm
          v.pos = 0
          v.delayStartFrames = delayStartFrames
          v.gainL = gainL
          v.gainR = gainR
          v.isMusic = isMusic
          v.sendToDelay = sendToDelay
          v.sidechained = sidechained
          return
        }
      }
      // Steal oldest voice if saturated
      voices[0].apply {
        active = true
        this.pcm = pcm
        pos = 0
        this.delayStartFrames = delayStartFrames
        this.gainL = gainL
        this.gainR = gainR
        this.isMusic = isMusic
        this.sendToDelay = sendToDelay
        this.sidechained = sidechained
      }
    }
  }

  fun pause() {
    isPaused = true
    runCatching { audioTrack?.pause() }
  }

  fun resume() {
    isPaused = false
    runCatching { audioTrack?.play() }
  }

  fun release() {
    running = false
    runCatching {
      prewarmExecutor.shutdownNow()
      mixerThread.interrupt()
      audioTrack?.pause()
      audioTrack?.flush()
      audioTrack?.release()
      audioTrack = null
    }
  }

  private fun prewarmTrackAsync(track: SongTrack) {
    prewarmExecutor.execute {
      runCatching {
        SynthInstruments.getDrum(DrumId.KICK)
        SynthInstruments.prewarmNotes(CyberpunkSongLibrary.collectNotesForTrack(track))
      }
    }
  }

  private fun runMixerLoop() {
    runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO) }
    val mixL = FloatArray(chunkFrames)
    val mixR = FloatArray(chunkFrames)
    val delaySendL = FloatArray(chunkFrames)
    val delaySendR = FloatArray(chunkFrames)
    val outShort = ShortArray(chunkFrames * 2)

    while (running) {
      if (isPaused) {
        try {
          Thread.sleep(20L)
        } catch (_: InterruptedException) {
          break
        }
        continue
      }

      val currentMode = mode
      if (currentMode != AudioMode.SILENT && !isMuted) {
        val framesPerSixteenth =
            ((sampleRate * 60.0) / bpm.toDouble() * 0.25).toLong().coerceAtLeast(500L)
        val chunkEnd = totalFramesWritten + chunkFrames
        while (nextStepFrame < chunkEnd) {
          val sampleOffset = (nextStepFrame - totalFramesWritten).toInt().coerceIn(0, chunkFrames - 1)
          triggerSequencerStep16(currentMode, currentTrack, step16Index, sampleOffset)
          step16Index++
          nextStepFrame += framesPerSixteenth
        }
      }

      mixL.fill(0f)
      mixR.fill(0f)
      delaySendL.fill(0f)
      delaySendR.fill(0f)

      val effectiveMaster = if (isMuted) 0f else masterVolume

      synchronized(voiceLock) {
        for (v in voices) {
          if (!v.active) continue
          val busGain = effectiveMaster * (if (v.isMusic) musicVolume else sfxVolume)
          val gL = v.gainL * busGain
          val gR = v.gainR * busGain
          val pcm = v.pcm
          var pos = v.pos
          var i = v.delayStartFrames
          v.delayStartFrames = 0

          while (i < chunkFrames && pos < pcm.size) {
            val duck = if (v.sidechained) sidechainEnv else 1f
            val sample = (pcm[pos] / 32768f) * duck
            val sl = sample * gL
            val sr = sample * gR
            mixL[i] += sl
            mixR[i] += sr
            if (v.sendToDelay) {
              delaySendL[i] += sl * 0.34f
              delaySendR[i] += sr * 0.34f
            }
            pos++
            i++
          }
          v.pos = pos
          if (pos >= pcm.size) {
            v.active = false
          }
        }
      }

      // Apply kick sidechain recovery + BPM-synced stereo ping-pong delay
      val delayFrames =
          ((sampleRate * 60.0 / bpm.toDouble()) * 0.75).toInt().coerceIn(4000, sampleRate - 1)
      val useDelay = currentMode == AudioMode.MENU_GROOVE || currentMode == AudioMode.COMBAT

      for (i in 0 until chunkFrames) {
        // Recover sidechain envelope (~95ms pump)
        sidechainEnv += (1f - sidechainEnv) * 0.00028f

        var outL = mixL[i]
        var outR = mixR[i]

        if (useDelay) {
          val readIdx = (delayWriteIdx - delayFrames + sampleRate) % sampleRate
          val wetL = delayBufL[readIdx]
          val wetR = delayBufR[readIdx]

          outL += wetL
          outR += wetR

          // Low-pass filtered ping-pong cross-feedback
          delayLpL += 0.42f * (wetR - delayLpL)
          delayLpR += 0.42f * (wetL - delayLpR)

          delayBufL[delayWriteIdx] = delaySendL[i] + delayLpL * 0.30f
          delayBufR[delayWriteIdx] = delaySendR[i] + delayLpR * 0.30f
          delayWriteIdx = (delayWriteIdx + 1) % sampleRate
        }

        val softL = tanh(outL * 0.88).toFloat()
        val softR = tanh(outR * 0.88).toFloat()
        val sIdx = i * 2
        outShort[sIdx] = (softL * 32767f).toInt().coerceIn(-32768, 32767).toShort()
        outShort[sIdx + 1] = (softR * 32767f).toInt().coerceIn(-32768, 32767).toShort()
      }

      val track = audioTrack
      if (track != null) {
        val writtenShorts = runCatching { track.write(outShort, 0, chunkFrames * 2) }.getOrDefault(0)
        if (writtenShorts > 0) {
          totalFramesWritten += (writtenShorts / 2)
        } else {
          try {
            Thread.sleep(10L)
          } catch (_: InterruptedException) {
            break
          }
        }
      } else {
        totalFramesWritten += chunkFrames
        try {
          Thread.sleep(11L)
        } catch (_: InterruptedException) {
          break
        }
      }
    }
  }

  private fun triggerSequencerStep16(
      currentMode: AudioMode,
      track: SongTrack,
      step16: Long,
      sampleOffset: Int,
  ) {
    when (currentMode) {
      AudioMode.SILENT -> Unit
      AudioMode.CALIBRATION -> {
        if (step16 % 4L == 0L) {
          enqueueVoice(
              pcm = SynthInstruments.getDrum(DrumId.KICK),
              gain = 0.88f,
              pan = 0f,
              isMusic = true,
              delayStartFrames = sampleOffset,
              sendToDelay = false,
              sidechained = false,
          )
          sfxBuffers[SoundId.UI_CLICK]?.let { click ->
            enqueueVoice(
                pcm = click,
                gain = 0.72f,
                pan = 0f,
                isMusic = false,
                delayStartFrames = sampleOffset,
                sendToDelay = false,
                sidechained = false,
            )
          }
        }
      }
      AudioMode.MENU_GROOVE,
      AudioMode.COMBAT -> {
        val activeTrack =
            if (currentMode == AudioMode.MENU_GROOVE) SongTrack.MENU_NIGHTDRIVE else track
        val triggers = CyberpunkSongLibrary.triggersForStep(activeTrack, step16, comboIntensity)
        for (t in triggers) {
          if (t.drum != null) {
            if (t.drum == DrumId.KICK) {
              sidechainEnv = 0.36f
            }
            enqueueVoice(
                pcm = SynthInstruments.getDrum(t.drum),
                gain = t.gain,
                pan = t.pan,
                isMusic = true,
                delayStartFrames = sampleOffset,
                sendToDelay = t.sendToDelay,
                sidechained = false,
            )
          } else if (t.patch != null && t.midiNote > 0) {
            enqueueVoice(
                pcm = SynthInstruments.getNote(t.patch, t.midiNote),
                gain = t.gain,
                pan = t.pan,
                isMusic = true,
                delayStartFrames = sampleOffset,
                sendToDelay = t.sendToDelay,
                sidechained = t.sidechained,
            )
          }
        }
      }
    }
  }

  private fun buildSfxWaveforms(): Map<SoundId, ShortArray> =
      mapOf(
          SoundId.TELEGRAPH_LEFT to SynthInstruments.synthSweep(880.0, 1320.0, 95, 0.62),
          SoundId.TELEGRAPH_RIGHT to SynthInstruments.synthSweep(784.0, 523.25, 95, 0.62),
          SoundId.TELEGRAPH_HEAVY to SynthInstruments.synthHeavyChord(155),
          SoundId.TELEGRAPH_FEINT to SynthInstruments.synthFeintWarp(135),
          SoundId.PARRY_CLANG to SynthInstruments.synthParryClang(220),
          SoundId.DODGE_WHOOSH to SynthInstruments.synthWhoosh(85),
          SoundId.PLAYER_HIT to SynthInstruments.synthPlayerHit(230),
          SoundId.WAVE_CLEAR to SynthInstruments.synthWaveClear(340),
          SoundId.UI_CLICK to SynthInstruments.synthSweep(1100.0, 720.0, 35, 0.48),
      )
}
