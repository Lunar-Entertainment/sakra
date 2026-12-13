package com.lunar.sakra.model

/** Enemy strike telegraphs color-coded in the arena. */
enum class AttackType(
    val colorHex: Long,
    val label: String,
    val counterHint: String,
) {
  LEFT_STRIKE(0xFF00F0FF, "LEFT STRIKE", "DODGE RIGHT"),
  RIGHT_STRIKE(0xFFFF1E8A, "RIGHT STRIKE", "DODGE LEFT"),
  HEAVY_CENTER(0xFFFFD000, "HEAVY STRIKE", "PARRY!"),
  FEINT(0xFFB537F2, "FEINT", "HOLD!"),
}

/** Player defensive/counter actions triggered via buttons or swipes. */
enum class PlayerAction {
  DODGE_LEFT,
  PARRY,
  DODGE_RIGHT,
}

/** A single scheduled beat-locked enemy strike event. */
data class AttackEvent(
    val id: Int,
    val type: AttackType,
    val telegraphBeat: Float,
    val impactBeat: Float,
    val telegraphTimeMs: Long,
    val impactTimeMs: Long,
    var telegraphFired: Boolean = false,
    var resolved: Boolean = false,
)
