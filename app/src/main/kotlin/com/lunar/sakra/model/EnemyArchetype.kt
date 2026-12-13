package com.lunar.sakra.model

/** Enemy archetypes defining BPM, HP scaling, and rhythmic pattern identity. */
enum class EnemyArchetype(
    val stageNumber: Int,
    val title: String,
    val subtitle: String,
    val baseBpm: Int,
    val baseHp: Int,
    val primaryColorHex: Long,
) {
  METRONOME(
      stageNumber = 1,
      title = "METRONOME",
      subtitle = "Steady On-Beat Strikes",
      baseBpm = 105,
      baseHp = 110,
      primaryColorHex = 0xFF00F0FF,
  ),
  NEON_RONIN(
      stageNumber = 2,
      title = "NEON RONIN",
      subtitle = "Twin Combos & Heavy Parries",
      baseBpm = 118,
      baseHp = 145,
      primaryColorHex = 0xFFFF1E8A,
  ),
  SYNCOPATOR(
      stageNumber = 3,
      title = "SYNCOPATOR",
      subtitle = "Off-Beat Syncopation & Feints",
      baseBpm = 126,
      baseHp = 175,
      primaryColorHex = 0xFFB537F2,
  ),
  APEX_PULSE(
      stageNumber = 4,
      title = "APEX PULSE",
      subtitle = "Relentless Multi-Hit Strings",
      baseBpm = 136,
      baseHp = 215,
      primaryColorHex = 0xFFFFD000,
  ),
  ENDLESS_OVERDRIVE(
      stageNumber = 5,
      title = "ENDLESS OVERDRIVE",
      subtitle = "+4 BPM Per Wave Overclock",
      baseBpm = 140,
      baseHp = 240,
      primaryColorHex = 0xFF00FF9D,
  );

  companion object {
    fun forWave(wave: Int): EnemyArchetype =
        when (wave) {
          1 -> METRONOME
          2 -> NEON_RONIN
          3 -> SYNCOPATOR
          4 -> APEX_PULSE
          else -> ENDLESS_OVERDRIVE
        }
  }
}
