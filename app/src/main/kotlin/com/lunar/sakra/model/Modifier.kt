package com.lunar.sakra.model

/** Roguelite modifiers drafted between waves. */
enum class Modifier(
    val id: String,
    val title: String,
    val description: String,
    val accentColorHex: Long,
) {
  SHOCKWAVE_PARRY(
      id = "shockwave_parry",
      title = "Shockwave Parry",
      description = "Perfect parries deal +18 bonus AoE stun damage.",
      accentColorHex = 0xFFFFD000,
  ),
  PHANTOM_STEP(
      id = "phantom_step",
      title = "Phantom Step",
      description = "Wider dodge timing window (+25ms) & brief invulnerability.",
      accentColorHex = 0xFF00F0FF,
  ),
  TEMPO_OVERCLOCK(
      id = "tempo_overclock",
      title = "Tempo Overclock",
      description = "+10% BPM speed, +35% score & counter damage.",
      accentColorHex = 0xFFFF1E8A,
  ),
  VAMPIRIC_RHYTHM(
      id = "vampiric_rhythm",
      title = "Vampiric Rhythm",
      description = "Every 15-hit combo restores 1 HP.",
      accentColorHex = 0xFF00FF9D,
  ),
  WIDE_GUARD(
      id = "wide_guard",
      title = "Wide Guard",
      description = "Parries also deflect directional Left/Right strikes.",
      accentColorHex = 0xFF38BDF8,
  ),
  GLASS_CANNON(
      id = "glass_cannon",
      title = "Glass Cannon",
      description = "Double counter damage, but max HP is capped at 2.",
      accentColorHex = 0xFFFF2A54,
  ),
  RESONANT_CORE(
      id = "resonant_core",
      title = "Resonant Core",
      description = "+1 Max HP (unless Glass Cannon) & restore 1 HP immediately.",
      accentColorHex = 0xFF60A5FA,
  ),
  COMBO_SURGE(
      id = "combo_surge",
      title = "Combo Surge",
      description = "Double combo score scaling & +15% parry damage.",
      accentColorHex = 0xFFB537F2,
  ),
}
