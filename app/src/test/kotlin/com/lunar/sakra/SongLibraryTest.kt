package com.lunar.sakra

import com.lunar.sakra.engine.audio.CyberpunkSongLibrary
import com.lunar.sakra.engine.audio.DrumId
import com.lunar.sakra.engine.audio.SongTrack
import com.lunar.sakra.engine.audio.SynthInstruments
import com.lunar.sakra.engine.audio.SynthPatch
import com.lunar.sakra.model.EnemyArchetype
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SongLibraryTest {

  @Test
  fun synthInstruments_allDrumsAndPatchesProduceNonSilentAudio() {
    for (drum in DrumId.entries) {
      val pcm = SynthInstruments.getDrum(drum)
      assertTrue("Drum $drum should be non-empty", pcm.isNotEmpty())
      val peak = pcm.maxOf { abs(it.toInt()) }
      assertTrue("Drum $drum should be non-silent (peak=$peak)", peak > 500)
    }

    for (patch in SynthPatch.entries) {
      val pcm = SynthInstruments.getNote(patch, 60)
      assertTrue("Patch $patch should be non-empty", pcm.isNotEmpty())
      val peak = pcm.maxOf { abs(it.toInt()) }
      assertTrue("Patch $patch should be non-silent (peak=$peak)", peak > 500)
    }
  }

  @Test
  fun songLibrary_allTracksHaveRichMultiBarContentAndComboScaling() {
    for (track in SongTrack.entries) {
      var lowIntensityCount = 0
      var highIntensityCount = 0
      var hasKick = false
      var hasMelodicOrPad = false

      for (step in 0L until 128L) {
        val lowTriggers = CyberpunkSongLibrary.triggersForStep(track, step, comboIntensity = 0)
        val highTriggers = CyberpunkSongLibrary.triggersForStep(track, step, comboIntensity = 2)
        lowIntensityCount += lowTriggers.size
        highIntensityCount += highTriggers.size

        for (t in highTriggers) {
          if (t.drum == DrumId.KICK) hasKick = true
          if (t.patch != null) hasMelodicOrPad = true
        }
      }

      assertTrue("Track $track should have triggers", lowIntensityCount > 40)
      assertTrue(
          "Track $track should maintain or increase density at comboIntensity=2",
          highIntensityCount >= lowIntensityCount,
      )
      assertTrue("Track $track should have kick drums", hasKick)
      assertTrue("Track $track should have melodic/pad synths", hasMelodicOrPad)
    }
  }

  @Test
  fun songTrack_mapsEveryArchetype() {
    assertEquals(SongTrack.METRONOME_GRID, SongTrack.forArchetype(EnemyArchetype.METRONOME))
    assertEquals(SongTrack.NEON_RONIN_BLADE, SongTrack.forArchetype(EnemyArchetype.NEON_RONIN))
    assertEquals(SongTrack.SYNCOPATOR_GLITCH, SongTrack.forArchetype(EnemyArchetype.SYNCOPATOR))
    assertEquals(SongTrack.APEX_PULSE_OVERDRIVE, SongTrack.forArchetype(EnemyArchetype.APEX_PULSE))
    assertEquals(SongTrack.ENDLESS_HYPERDRIVE, SongTrack.forArchetype(EnemyArchetype.ENDLESS_OVERDRIVE))
  }
}
