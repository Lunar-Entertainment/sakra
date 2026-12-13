package com.lunar.sakra.engine.audio

import com.lunar.sakra.model.EnemyArchetype

enum class SongTrack(val displayName: String, val defaultBpm: Float) {
  MENU_NIGHTDRIVE("NIGHTDRIVE", 105f),
  METRONOME_GRID("NEON GRID", 105f),
  NEON_RONIN_BLADE("RONIN BLADE", 118f),
  SYNCOPATOR_GLITCH("GLITCH FUNK", 126f),
  APEX_PULSE_OVERDRIVE("APEX OVERDRIVE", 136f),
  ENDLESS_HYPERDRIVE("HYPERDRIVE", 144f);

  companion object {
    fun forArchetype(archetype: EnemyArchetype): SongTrack =
        when (archetype) {
          EnemyArchetype.METRONOME -> METRONOME_GRID
          EnemyArchetype.NEON_RONIN -> NEON_RONIN_BLADE
          EnemyArchetype.SYNCOPATOR -> SYNCOPATOR_GLITCH
          EnemyArchetype.APEX_PULSE -> APEX_PULSE_OVERDRIVE
          EnemyArchetype.ENDLESS_OVERDRIVE -> ENDLESS_HYPERDRIVE
        }
  }
}

data class StepTrigger(
    val drum: DrumId? = null,
    val patch: SynthPatch? = null,
    val midiNote: Int = 0,
    val gain: Float = 1f,
    val pan: Float = 0f,
    val sendToDelay: Boolean = false,
    val sidechained: Boolean = false,
)

/**
 * 8-bar (128 sixteenth-note steps) multi-track cyberpunk synthwave & darksynth sequencer library.
 * Each track features distinct chord progressions, stereo pads, rolling basslines, arpeggios,
 * melodic hooks, section transitions, drum fills, and combo-adaptive layering.
 */
object CyberpunkSongLibrary {

  private data class BarHarmony(val bassRoot: Int, val chord: IntArray)

  // --- TRACK 1: NIGHTDRIVE (Menu - D Minor Outrun Synthwave, 105 BPM) ---
  // Dm9 -> Bbmaj7 -> Gm7 -> A7sus4 | Dm9 -> Fmaj7 -> Csus2 -> A7
  private val menuBars =
      arrayOf(
          BarHarmony(38, intArrayOf(62, 65, 69)), // Dm
          BarHarmony(34, intArrayOf(58, 62, 65)), // Bb
          BarHarmony(43, intArrayOf(62, 67, 70)), // Gm
          BarHarmony(45, intArrayOf(64, 69, 73)), // A
          BarHarmony(38, intArrayOf(62, 65, 69)), // Dm
          BarHarmony(41, intArrayOf(60, 65, 69)), // F
          BarHarmony(36, intArrayOf(60, 67, 72)), // Csus2
          BarHarmony(45, intArrayOf(64, 69, 73)), // A
      )
  private val menuMelodyA =
      intArrayOf(74, 0, 77, 0, 81, 0, 79, 0, 77, 0, 76, 0, 74, 0, 0, 0)
  private val menuMelodyB =
      intArrayOf(86, 0, 81, 0, 84, 0, 81, 0, 79, 0, 77, 0, 76, 0, 74, 0)

  // --- TRACK 2: NEON GRID (Wave 1 Metronome - E Minor Driving Electro, 105 BPM) ---
  // Em -> C -> D -> Bm | Em -> C -> Am -> B7
  private val metronomeBars =
      arrayOf(
          BarHarmony(40, intArrayOf(64, 67, 71)), // Em
          BarHarmony(36, intArrayOf(60, 64, 67)), // C
          BarHarmony(38, intArrayOf(62, 66, 69)), // D
          BarHarmony(35, intArrayOf(59, 62, 66)), // Bm
          BarHarmony(40, intArrayOf(64, 67, 71)), // Em
          BarHarmony(36, intArrayOf(60, 64, 67)), // C
          BarHarmony(33, intArrayOf(57, 60, 64)), // Am
          BarHarmony(35, intArrayOf(59, 63, 66)), // B
      )
  private val metronomeLeadA =
      intArrayOf(76, 0, 0, 79, 0, 0, 83, 0, 81, 0, 79, 0, 78, 0, 76, 0)
  private val metronomeLeadB =
      intArrayOf(88, 0, 86, 0, 83, 0, 79, 0, 81, 0, 83, 0, 86, 0, 83, 0)

  // --- TRACK 3: RONIN BLADE (Wave 2 Neon Ronin - F# Phrygian / Hirajoshi, 118 BPM) ---
  // F#m -> G -> F#m -> Em | F#m -> Gmaj7 -> Bm -> C#7
  private val roninBars =
      arrayOf(
          BarHarmony(42, intArrayOf(66, 69, 73)), // F#m
          BarHarmony(43, intArrayOf(67, 71, 74)), // G
          BarHarmony(42, intArrayOf(66, 69, 73)), // F#m
          BarHarmony(40, intArrayOf(64, 67, 71)), // Em
          BarHarmony(42, intArrayOf(66, 69, 73)), // F#m
          BarHarmony(43, intArrayOf(67, 71, 74)), // G
          BarHarmony(35, intArrayOf(59, 62, 66)), // Bm
          BarHarmony(37, intArrayOf(61, 65, 68)), // C#
      )
  // Exotic F# Phrygian / Hirajoshi katana motif (F#4=66, G4=67, B4=71, C#5=73, D5=74)
  private val roninLeadA =
      intArrayOf(78, 0, 79, 0, 83, 0, 85, 0, 86, 0, 85, 0, 83, 0, 79, 0)
  private val roninLeadB =
      intArrayOf(85, 0, 86, 0, 90, 0, 85, 0, 83, 0, 79, 0, 78, 0, 73, 0)

  // --- TRACK 4: GLITCH FUNK (Wave 3 Syncopator - C Minor Syncopated Electro, 126 BPM) ---
  // Cm -> Eb -> Ab -> G | Cm -> Fm -> Bb -> G7
  private val syncopatorBars =
      arrayOf(
          BarHarmony(36, intArrayOf(60, 63, 67)), // Cm
          BarHarmony(39, intArrayOf(63, 67, 70)), // Eb
          BarHarmony(44, intArrayOf(60, 63, 68)), // Ab
          BarHarmony(43, intArrayOf(59, 62, 67)), // G
          BarHarmony(36, intArrayOf(60, 63, 67)), // Cm
          BarHarmony(41, intArrayOf(60, 65, 68)), // Fm
          BarHarmony(34, intArrayOf(58, 62, 65)), // Bb
          BarHarmony(43, intArrayOf(59, 62, 67)), // G
      )
  private val syncopatorLeadA =
      intArrayOf(72, 0, 75, 0, 0, 79, 0, 77, 75, 0, 74, 0, 0, 72, 0, 0)
  private val syncopatorLeadB =
      intArrayOf(84, 0, 82, 0, 79, 0, 75, 0, 77, 0, 79, 0, 82, 0, 84, 0)

  // --- TRACK 5: APEX OVERDRIVE (Wave 4 Apex Pulse - A Minor Darksynth Boss, 136 BPM) ---
  // Am -> F -> Dm -> E | Am -> G -> F -> E7
  private val apexBars =
      arrayOf(
          BarHarmony(45, intArrayOf(69, 72, 76)), // Am
          BarHarmony(41, intArrayOf(65, 69, 72)), // F
          BarHarmony(38, intArrayOf(62, 65, 69)), // Dm
          BarHarmony(40, intArrayOf(64, 68, 71)), // E
          BarHarmony(45, intArrayOf(69, 72, 76)), // Am
          BarHarmony(43, intArrayOf(67, 71, 74)), // G
          BarHarmony(41, intArrayOf(65, 69, 72)), // F
          BarHarmony(40, intArrayOf(64, 68, 71)), // E
      )
  private val apexLeadA =
      intArrayOf(81, 0, 84, 83, 81, 0, 79, 0, 76, 0, 79, 0, 81, 0, 83, 0)
  private val apexLeadB =
      intArrayOf(93, 0, 88, 0, 89, 0, 88, 0, 84, 0, 83, 0, 81, 0, 80, 0)

  // --- TRACK 6: HYPERDRIVE (Wave 5+ Endless - G Minor Trance/Cyberpunk, 144+ BPM) ---
  // Gm -> Eb -> Bb -> F | Gm -> Cm -> Eb -> D7
  private val endlessBars =
      arrayOf(
          BarHarmony(43, intArrayOf(67, 70, 74)), // Gm
          BarHarmony(39, intArrayOf(63, 67, 70)), // Eb
          BarHarmony(34, intArrayOf(58, 62, 65)), // Bb
          BarHarmony(41, intArrayOf(65, 69, 72)), // F
          BarHarmony(43, intArrayOf(67, 70, 74)), // Gm
          BarHarmony(36, intArrayOf(60, 63, 67)), // Cm
          BarHarmony(39, intArrayOf(63, 67, 70)), // Eb
          BarHarmony(38, intArrayOf(62, 66, 69)), // D
      )
  private val endlessLeadA =
      intArrayOf(79, 0, 82, 0, 86, 0, 84, 0, 82, 0, 81, 0, 79, 0, 78, 0)
  private val endlessLeadB =
      intArrayOf(91, 0, 89, 0, 86, 0, 84, 0, 82, 0, 84, 0, 86, 0, 90, 0)

  /** Pre-computes all unique (SynthPatch, midiNote) pairs used by [track] across its 8-bar loop. */
  fun collectNotesForTrack(track: SongTrack): Set<Pair<SynthPatch, Int>> {
    val set = HashSet<Pair<SynthPatch, Int>>()
    for (step in 0L until 128L) {
      for (t in triggersForStep(track, step, comboIntensity = 2)) {
        if (t.patch != null && t.midiNote > 0) {
          set.add(t.patch to t.midiNote)
        }
      }
    }
    return set
  }

  fun triggersForStep(track: SongTrack, step16: Long, comboIntensity: Int): List<StepTrigger> {
    val bar = ((step16 / 16L) % 8L).toInt()
    val step = (step16 % 16L).toInt()
    val inSectionB = bar >= 4
    val isFillZone = (bar == 3 || bar == 7) && step >= 12
    val intensity = comboIntensity.coerceIn(0, 2)

    return when (track) {
      SongTrack.MENU_NIGHTDRIVE -> buildMenuNightdrive(bar, step, inSectionB, isFillZone)
      SongTrack.METRONOME_GRID -> buildMetronomeGrid(bar, step, inSectionB, isFillZone, intensity)
      SongTrack.NEON_RONIN_BLADE -> buildRoninBlade(bar, step, inSectionB, isFillZone, intensity)
      SongTrack.SYNCOPATOR_GLITCH -> buildSyncopatorGlitch(bar, step, inSectionB, isFillZone, intensity)
      SongTrack.APEX_PULSE_OVERDRIVE -> buildApexOverdrive(bar, step, inSectionB, isFillZone, intensity)
      SongTrack.ENDLESS_HYPERDRIVE -> buildEndlessHyperdrive(bar, step, inSectionB, isFillZone, intensity)
    }
  }

  private fun buildMenuNightdrive(
      bar: Int,
      step: Int,
      inSectionB: Boolean,
      isFillZone: Boolean,
  ): List<StepTrigger> {
    val out = ArrayList<StepTrigger>(10)
    val harmony = menuBars[bar]

    // Crash on section downbeats
    if (step == 0 && (bar == 0 || bar == 4)) {
      out.add(StepTrigger(drum = DrumId.CRASH, gain = 0.36f, pan = 0.25f))
    }

    // Laid-back outrun half-time / four-on-floor drums
    if (step % 4 == 0) {
      out.add(StepTrigger(drum = DrumId.KICK, gain = 0.72f))
    }
    if (step == 4 || step == 12) {
      out.add(StepTrigger(drum = DrumId.SNARE, gain = 0.50f, pan = -0.05f, sendToDelay = true))
    }
    if (step % 2 == 1) {
      out.add(StepTrigger(drum = DrumId.HIHAT_CLOSED, gain = 0.24f, pan = 0.22f))
    } else if (step == 14) {
      out.add(StepTrigger(drum = DrumId.HIHAT_OPEN, gain = 0.28f, pan = -0.25f))
    }
    if (isFillZone) {
      addTomFill(out, step, gain = 0.45f)
    }

    // Lush sidechained chord pad on bar downbeat
    if (step == 0) {
      addChordPad(out, harmony.chord, SynthPatch.WARM_PAD, gain = 0.28f)
    }

    // Rolling 8th-note outrun octave bass
    if (step % 2 == 0) {
      val octave = if (step % 4 == 2) 12 else 0
      out.add(
          StepTrigger(
              patch = SynthPatch.REESE_BASS,
              midiNote = harmony.bassRoot + octave,
              gain = if (octave == 0) 0.44f else 0.34f,
              sidechained = true,
          ))
    }

    // Shimmering stereo FM bell arp
    val arpNote = harmony.chord[step % harmony.chord.size] + if (step >= 8) 12 else 0
    if (step % 2 == 0) {
      out.add(
          StepTrigger(
              patch = SynthPatch.FM_BELL,
              midiNote = arpNote,
              gain = 0.22f,
              pan = if (step % 4 == 0) -0.45f else 0.45f,
              sendToDelay = true,
              sidechained = true,
          ))
    }

    // Section B dreamy lead melody
    val mel = if (inSectionB) menuMelodyB[step] else menuMelodyA[step]
    if (mel > 0 && (inSectionB || bar % 2 == 1)) {
      out.add(
          StepTrigger(
              patch = SynthPatch.NEON_LEAD,
              midiNote = mel,
              gain = 0.24f,
              pan = 0.12f,
              sendToDelay = true,
          ))
    }
    return out
  }

  private fun buildMetronomeGrid(
      bar: Int,
      step: Int,
      inSectionB: Boolean,
      isFillZone: Boolean,
      intensity: Int,
  ): List<StepTrigger> {
    val out = ArrayList<StepTrigger>(10)
    val harmony = metronomeBars[bar]

    if (step == 0 && (bar == 0 || bar == 4)) {
      out.add(StepTrigger(drum = DrumId.CRASH, gain = 0.42f, pan = -0.3f))
    }
    if (step % 4 == 0) {
      out.add(StepTrigger(drum = DrumId.KICK, gain = 0.86f))
    }
    if (step == 4 || step == 12) {
      out.add(StepTrigger(drum = DrumId.SNARE, gain = 0.68f))
      if (intensity >= 1) {
        out.add(StepTrigger(drum = DrumId.CLAP, gain = 0.44f, pan = 0.15f))
      }
    }
    if (step % 2 == 1) {
      out.add(StepTrigger(drum = DrumId.HIHAT_CLOSED, gain = 0.34f, pan = 0.28f))
    } else if (intensity >= 2 && step % 4 == 2) {
      out.add(StepTrigger(drum = DrumId.HIHAT_OPEN, gain = 0.30f, pan = -0.28f))
    }
    if (isFillZone) addTomFill(out, step, gain = 0.56f)

    // Wide chord pad
    if (step == 0) {
      addChordPad(out, harmony.chord, SynthPatch.WARM_PAD, gain = 0.25f)
    }

    // Driving 8th-note bass
    if (step % 2 == 0) {
      val oct = if (step % 4 == 2) 12 else 0
      out.add(
          StepTrigger(
              patch = SynthPatch.REESE_BASS,
              midiNote = harmony.bassRoot + oct,
              gain = 0.48f,
              sidechained = true,
          ))
    }

    // Acid arp on 16ths when combo >= 1 or section B
    if (intensity >= 1 || inSectionB) {
      val arpNote = harmony.chord[(step / 2) % harmony.chord.size] + if (step % 4 == 3) 12 else 0
      out.add(
          StepTrigger(
              patch = SynthPatch.ACID_ARP,
              midiNote = arpNote,
              gain = if (step % 2 == 0) 0.26f else 0.18f,
              pan = if (step % 2 == 0) -0.45f else 0.45f,
              sendToDelay = true,
              sidechained = true,
          ))
    }

    // Lead hook
    val leadNote = if (inSectionB) metronomeLeadB[step] else metronomeLeadA[step]
    if (leadNote > 0 && (inSectionB || intensity >= 1 || bar % 2 == 0)) {
      out.add(
          StepTrigger(
              patch = if (intensity >= 2) SynthPatch.NEON_LEAD else SynthPatch.FM_BELL,
              midiNote = leadNote,
              gain = if (intensity >= 2) 0.34f else 0.28f,
              pan = -0.10f,
              sendToDelay = true,
          ))
    }
    return out
  }

  private fun buildRoninBlade(
      bar: Int,
      step: Int,
      inSectionB: Boolean,
      isFillZone: Boolean,
      intensity: Int,
  ): List<StepTrigger> {
    val out = ArrayList<StepTrigger>(10)
    val harmony = roninBars[bar]

    if (step == 0 && (bar == 0 || bar == 4)) {
      out.add(StepTrigger(drum = DrumId.CRASH, gain = 0.46f, pan = 0.32f))
    }
    if (step % 4 == 0 || (inSectionB && step == 14)) {
      out.add(StepTrigger(drum = DrumId.KICK, gain = 0.88f))
    }
    if (step == 4 || step == 12) {
      out.add(StepTrigger(drum = DrumId.SNARE, gain = 0.72f))
      out.add(StepTrigger(drum = DrumId.CLAP, gain = 0.38f, pan = -0.18f))
    }
    if (step % 2 == 0) {
      out.add(StepTrigger(drum = DrumId.HIHAT_CLOSED, gain = 0.24f, pan = -0.25f))
    } else {
      out.add(StepTrigger(drum = DrumId.HIHAT_CLOSED, gain = 0.36f, pan = 0.25f))
    }
    if (isFillZone) addTomFill(out, step, gain = 0.60f)

    // Punchy chord stabs on beat 1 and offbeat 2-and
    if (step == 0 || step == 6) {
      addChordPad(out, harmony.chord, SynthPatch.CHORD_STAB, gain = 0.22f)
    }

    // Galloping cyberpunk bass (16th-note double-pick)
    if (step % 4 == 0 || step % 4 == 2 || step % 4 == 3) {
      val oct = if (step % 4 == 2) 12 else 0
      out.add(
          StepTrigger(
              patch = SynthPatch.REESE_BASS,
              midiNote = harmony.bassRoot + oct,
              gain = if (step % 4 == 0) 0.50f else 0.38f,
              sidechained = true,
          ))
    }

    // Arpeggio
    if (intensity >= 1 || inSectionB) {
      val arpNote = harmony.chord[step % 3] + 12
      out.add(
          StepTrigger(
              patch = SynthPatch.ACID_ARP,
              midiNote = arpNote,
              gain = 0.22f,
              pan = if (step % 2 == 0) -0.50f else 0.50f,
              sendToDelay = true,
              sidechained = true,
          ))
    }

    // Phrygian Katana Lead
    val lead = if (inSectionB) roninLeadB[step] else roninLeadA[step]
    if (lead > 0) {
      out.add(
          StepTrigger(
              patch = SynthPatch.NEON_LEAD,
              midiNote = lead,
              gain = if (intensity >= 2) 0.38f else 0.30f,
              pan = 0.08f,
              sendToDelay = true,
          ))
    }
    return out
  }

  private fun buildSyncopatorGlitch(
      bar: Int,
      step: Int,
      inSectionB: Boolean,
      isFillZone: Boolean,
      intensity: Int,
  ): List<StepTrigger> {
    val out = ArrayList<StepTrigger>(10)
    val harmony = syncopatorBars[bar]

    if (step == 0 && (bar == 0 || bar == 4)) {
      out.add(StepTrigger(drum = DrumId.CRASH, gain = 0.44f, pan = -0.35f))
    }
    // Syncopated electro-break kick pattern
    if (step == 0 || step == 3 || step == 6 || step == 10 || (inSectionB && step == 14)) {
      out.add(StepTrigger(drum = DrumId.KICK, gain = 0.88f))
    }
    if (step == 4 || step == 12 || (bar % 2 == 1 && step == 15)) {
      out.add(StepTrigger(drum = DrumId.SNARE, gain = 0.72f))
    }
    if (step == 4 || step == 12) {
      out.add(StepTrigger(drum = DrumId.CLAP, gain = 0.42f, pan = 0.20f))
    }
    if (step % 2 == 1 || (intensity >= 1 && step % 4 == 2)) {
      out.add(
          StepTrigger(
              drum = if (step == 14) DrumId.HIHAT_OPEN else DrumId.HIHAT_CLOSED,
              gain = 0.32f,
              pan = if (step % 4 == 1) -0.32f else 0.32f,
          ))
    }
    if (isFillZone) addTomFill(out, step, gain = 0.62f)

    // Syncopated chord stabs
    if (step == 0 || step == 6 || step == 10) {
      addChordPad(out, harmony.chord, SynthPatch.CHORD_STAB, gain = 0.23f)
    }

    // Funky slap-style octave bass
    if (step == 0 || step == 2 || step == 3 || step == 6 || step == 8 || step == 10 || step == 11 || step == 14) {
      val oct = if (step == 2 || step == 6 || step == 11) 12 else 0
      out.add(
          StepTrigger(
              patch = SynthPatch.REESE_BASS,
              midiNote = harmony.bassRoot + oct,
              gain = 0.48f,
              sidechained = true,
          ))
    }

    if (intensity >= 1) {
      val arpNote = harmony.chord[step % 3] + if (step % 3 == 0) 12 else 0
      if (step % 2 == 0) {
        out.add(
            StepTrigger(
                patch = SynthPatch.ACID_ARP,
                midiNote = arpNote,
                gain = 0.25f,
                pan = if (step % 4 == 0) -0.48f else 0.48f,
                sendToDelay = true,
            ))
      }
    }

    val lead = if (inSectionB) syncopatorLeadB[step] else syncopatorLeadA[step]
    if (lead > 0) {
      out.add(
          StepTrigger(
              patch = if (intensity >= 2) SynthPatch.NEON_LEAD else SynthPatch.FM_BELL,
              midiNote = lead,
              gain = if (intensity >= 2) 0.36f else 0.30f,
              sendToDelay = true,
          ))
    }
    return out
  }

  private fun buildApexOverdrive(
      bar: Int,
      step: Int,
      inSectionB: Boolean,
      isFillZone: Boolean,
      intensity: Int,
  ): List<StepTrigger> {
    val out = ArrayList<StepTrigger>(10)
    val harmony = apexBars[bar]

    if (step == 0 && (bar == 0 || bar == 4)) {
      out.add(StepTrigger(drum = DrumId.CRASH, gain = 0.50f))
    }
    if (step % 4 == 0) {
      out.add(StepTrigger(drum = DrumId.KICK, gain = 0.92f))
    }
    if (step == 4 || step == 12) {
      out.add(StepTrigger(drum = DrumId.SNARE, gain = 0.78f))
      out.add(StepTrigger(drum = DrumId.CLAP, gain = 0.48f, pan = 0.16f))
    }
    out.add(
        StepTrigger(
            drum = if (step % 4 == 2 && intensity >= 1) DrumId.HIHAT_OPEN else DrumId.HIHAT_CLOSED,
            gain = if (step % 2 == 1) 0.36f else 0.18f,
            pan = if (step % 2 == 0) -0.30f else 0.30f,
        ))
    if (isFillZone) addTomFill(out, step, gain = 0.65f)

    // Power pads on beat 1
    if (step == 0) {
      addChordPad(out, harmony.chord, SynthPatch.WARM_PAD, gain = 0.28f)
    }

    // Relentless 16th-note darksynth rolling bassline
    val bassNote = harmony.bassRoot + if (step % 4 == 2) 12 else 0
    out.add(
        StepTrigger(
            patch = SynthPatch.REESE_BASS,
            midiNote = bassNote,
            gain = if (step % 4 == 0) 0.50f else 0.34f,
            sidechained = true,
        ))

    // Stereo acid arpeggios
    if (intensity >= 1 || inSectionB) {
      val arpNote = harmony.chord[step % 3] + if (step >= 8) 12 else 0
      out.add(
          StepTrigger(
              patch = SynthPatch.ACID_ARP,
              midiNote = arpNote,
              gain = 0.23f,
              pan = if (step % 2 == 0) -0.52f else 0.52f,
              sendToDelay = true,
              sidechained = true,
          ))
    }

    // Soaring boss lead
    val lead = if (inSectionB) apexLeadB[step] else apexLeadA[step]
    if (lead > 0) {
      out.add(
          StepTrigger(
              patch = SynthPatch.NEON_LEAD,
              midiNote = lead,
              gain = if (intensity >= 2) 0.40f else 0.32f,
              sendToDelay = true,
          ))
    }
    return out
  }

  private fun buildEndlessHyperdrive(
      bar: Int,
      step: Int,
      inSectionB: Boolean,
      isFillZone: Boolean,
      intensity: Int,
  ): List<StepTrigger> {
    val out = ArrayList<StepTrigger>(10)
    val harmony = endlessBars[bar]

    if (step == 0 && (bar == 0 || bar == 4)) {
      out.add(StepTrigger(drum = DrumId.CRASH, gain = 0.50f))
    }
    if (step % 4 == 0) {
      out.add(StepTrigger(drum = DrumId.KICK, gain = 0.94f))
    }
    if (step == 4 || step == 12) {
      out.add(StepTrigger(drum = DrumId.SNARE, gain = 0.78f))
      out.add(StepTrigger(drum = DrumId.CLAP, gain = 0.50f))
    }
    if (step % 2 == 1) {
      out.add(StepTrigger(drum = DrumId.HIHAT_OPEN, gain = 0.32f, pan = 0.26f))
    } else {
      out.add(StepTrigger(drum = DrumId.HIHAT_CLOSED, gain = 0.22f, pan = -0.26f))
    }
    if (isFillZone) addTomFill(out, step, gain = 0.65f)

    if (step == 0 || step == 8) {
      addChordPad(out, harmony.chord, SynthPatch.CHORD_STAB, gain = 0.22f)
    }

    // Euphoric offbeat trance bass + octave root
    val bassNote = harmony.bassRoot + if (step % 2 == 1) 12 else 0
    out.add(
        StepTrigger(
            patch = SynthPatch.REESE_BASS,
            midiNote = bassNote,
            gain = if (step % 4 == 0) 0.48f else 0.38f,
            sidechained = true,
        ))

    // Always-on stereo 16th-note hyperdrive arp
    val arpNote = harmony.chord[step % 3] + 12
    out.add(
        StepTrigger(
            patch = SynthPatch.ACID_ARP,
            midiNote = arpNote,
            gain = if (intensity >= 1) 0.26f else 0.20f,
            pan = if (step % 2 == 0) -0.55f else 0.55f,
            sendToDelay = true,
            sidechained = true,
        ))

    val lead = if (inSectionB) endlessLeadB[step] else endlessLeadA[step]
    if (lead > 0) {
      out.add(
          StepTrigger(
              patch = SynthPatch.NEON_LEAD,
              midiNote = lead,
              gain = if (intensity >= 2) 0.40f else 0.30f,
              sendToDelay = true,
          ))
      if (intensity >= 2) {
        out.add(
            StepTrigger(
                patch = SynthPatch.FM_BELL,
                midiNote = lead + 12,
                gain = 0.16f,
                pan = 0.35f,
                sendToDelay = true,
            ))
      }
    }
    return out
  }

  private fun addChordPad(
      out: MutableList<StepTrigger>,
      chord: IntArray,
      patch: SynthPatch,
      gain: Float,
  ) {
    val pans = floatArrayOf(-0.36f, 0f, 0.36f)
    for (i in chord.indices) {
      out.add(
          StepTrigger(
              patch = patch,
              midiNote = chord[i],
              gain = gain,
              pan = pans[i % pans.size],
              sidechained = true,
          ))
    }
  }

  private fun addTomFill(out: MutableList<StepTrigger>, step: Int, gain: Float) {
    when (step) {
      12 -> out.add(StepTrigger(drum = DrumId.TOM_HIGH, gain = gain, pan = -0.38f))
      13 -> out.add(StepTrigger(drum = DrumId.TOM_HIGH, gain = gain * 0.9f, pan = -0.18f))
      14 -> out.add(StepTrigger(drum = DrumId.TOM_MID, gain = gain, pan = 0.18f))
      15 -> out.add(StepTrigger(drum = DrumId.TOM_LOW, gain = gain * 1.05f, pan = 0.38f))
    }
  }
}
