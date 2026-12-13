package com.lunar.sakra.ui.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import com.lunar.sakra.engine.rhythm.ArenaRenderState
import com.lunar.sakra.model.AttackType
import com.lunar.sakra.model.ControlMode
import com.lunar.sakra.model.EnemyArchetype
import com.lunar.sakra.model.PlayerAction
import com.lunar.sakra.ui.theme.NeonCyan
import com.lunar.sakra.ui.theme.NeonGold
import com.lunar.sakra.ui.theme.NeonMagenta
import com.lunar.sakra.ui.theme.NeonPurple
import com.lunar.sakra.ui.theme.NeonRed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * 60/120fps Compose [Canvas] rendering the beat-synced arena, enemy telegraphs, player core,
 * afterimages, particles, screen shake, and floating judgment popups.
 */
@Composable
fun ArenaCanvas(
    renderState: ArenaRenderState,
    archetype: EnemyArchetype,
    frameTick: Long,
    controlMode: ControlMode,
    onSwipeAction: (PlayerAction) -> Unit,
    modifier: Modifier = Modifier,
) {
  val popupPaint = remember {
    Paint().apply {
      isAntiAlias = true
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
  }
  val hintPaint = remember {
    Paint().apply {
      isAntiAlias = true
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
  }

  val swipeMod =
      if (controlMode == ControlMode.BUTTONS_AND_SWIPE) {
        modifier.pointerInput(Unit) {
          var dragAccum = 0f
          var triggered = false
          detectHorizontalDragGestures(
              onDragStart = {
                dragAccum = 0f
                triggered = false
              },
              onHorizontalDrag = { _, dragAmount ->
                dragAccum += dragAmount
                if (!triggered && kotlin.math.abs(dragAccum) > 48f) {
                  triggered = true
                  if (dragAccum < 0f) {
                    onSwipeAction(PlayerAction.DODGE_LEFT)
                  } else {
                    onSwipeAction(PlayerAction.DODGE_RIGHT)
                  }
                }
              },
          )
        }
      } else {
        modifier
      }

  Canvas(modifier = swipeMod) {
    @Suppress("UNUSED_VARIABLE") val tick = frameTick
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@Canvas

    val trauma = renderState.screenShakeTrauma
    val shakeMag = trauma * trauma * 26f
    val shakeX = if (shakeMag > 0.2f) (Random.nextFloat() * 2f - 1f) * shakeMag else 0f
    val shakeY = if (shakeMag > 0.2f) (Random.nextFloat() * 2f - 1f) * shakeMag else 0f

    withTransform({ translate(left = shakeX, top = shakeY) }) {
      val arenaCenter = Offset(w * 0.5f, h * 0.48f)
      val enemyCenter = Offset(w * 0.5f, h * 0.27f)
      val playerBaseY = h * 0.74f
      val dashDistance = w * 0.24f
      val playerPos = Offset(w * 0.5f + renderState.playerOffsetX * dashDistance, playerBaseY)

      val beatPulse = exp(-renderState.beatProgress * 4.5f)
      val enemyColor = Color(archetype.primaryColorHex)

      // 1. Deep cyber gradient backdrop
      drawRect(
          brush =
              Brush.verticalGradient(
                  colors = listOf(Color(0xFF04060D), Color(0xFF0A1024), Color(0xFF05070F))))

      // 2. Radiating beat-sync rings
      for (i in 0..2) {
        val phase = (renderState.beatProgress + i * 0.33f) % 1f
        val ringR = w * 0.12f + phase * w * 0.56f
        val alpha = (1f - phase) * (0.16f + 0.18f * beatPulse)
        drawCircle(
            color = enemyColor.copy(alpha = alpha),
            radius = ringR,
            center = arenaCenter,
            style = Stroke(width = 2.2f),
        )
      }

      // 3. Shockwaves from parries & wave clears
      for (ring in renderState.shockwaves) {
        val alpha = (ring.life / ring.maxLife).coerceIn(0f, 1f)
        drawCircle(
            color = Color(ring.colorHex).copy(alpha = alpha * 0.85f),
            radius = ring.radiusFraction * w,
            center = arenaCenter,
            style = Stroke(width = 5f * alpha + 1.5f),
        )
      }

      // 4. Active Enemy Telegraph Zone + Timing Closing Ring
      val activeTele = renderState.activeTelegraph
      if (activeTele != null) {
        drawTelegraphVisual(
            type = activeTele.type,
            progress = renderState.enemyWindupProgress,
            w = w,
            h = h,
            enemyCenter = enemyCenter,
            playerBaseY = playerBaseY,
            hintPaint = hintPaint,
        )
      }

      // 5. Geometric Neon Enemy Avatar
      drawEnemyAvatar(
          archetype = archetype,
          center = enemyCenter,
          beatPulse = beatPulse,
          windupType = renderState.enemyWindupType,
          windupProgress = renderState.enemyWindupProgress,
          hitFlash = renderState.enemyHitFlashTimer > 0f,
      )

      // 6. Enemy Slash Arc on resolution
      if (renderState.enemySlashTimer > 0f && renderState.enemySlashType != null) {
        val t = (renderState.enemySlashTimer / 0.22f).coerceIn(0f, 1f)
        val slashColor = Color(renderState.enemySlashType!!.colorHex).copy(alpha = t)
        val startX =
            when (renderState.enemySlashType) {
              AttackType.LEFT_STRIKE -> w * 0.15f
              AttackType.RIGHT_STRIKE -> w * 0.85f
              else -> w * 0.25f
            }
        val endX =
            when (renderState.enemySlashType) {
              AttackType.LEFT_STRIKE -> w * 0.60f
              AttackType.RIGHT_STRIKE -> w * 0.40f
              else -> w * 0.75f
            }
        drawLine(
            color = slashColor,
            start = Offset(startX, h * 0.35f),
            end = Offset(endX, h * 0.80f),
            strokeWidth = 10f * t,
            cap = StrokeCap.Round,
        )
      }

      // 7. Player Afterimages during dashes
      for (img in renderState.afterImages) {
        val alpha = (img.life / img.maxLife).coerceIn(0f, 1f) * 0.45f
        val pos = Offset(w * 0.5f + img.offsetX * dashDistance, playerBaseY)
        drawPlayerCore(center = pos, alpha = alpha, parryActive = false, scale = 0.88f)
      }

      // 8. Player Core Avatar
      drawPlayerCore(
          center = playerPos,
          alpha = 1f,
          parryActive = renderState.parryShieldTimer > 0f,
          scale = 1f + beatPulse * 0.06f,
      )

      // 9. Particles
      for (p in renderState.particles) {
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        drawCircle(
            color = Color(p.colorHex).copy(alpha = alpha),
            radius = p.radius * (0.4f + 0.6f * alpha),
            center = Offset(p.x * w, p.y * h),
        )
      }

      // 10. Floating Judgment Popups
      for (pop in renderState.popups) {
        val alpha = (pop.life / pop.maxLife).coerceIn(0f, 1f)
        popupPaint.color = Color(pop.colorHex).copy(alpha = alpha).toArgb()
        popupPaint.textSize = w * 0.068f
        drawContext.canvas.nativeCanvas.drawText(
            pop.text,
            pop.x * w,
            pop.y * h,
            popupPaint,
        )
      }
    }

    // 11. Red Damage Vignette Flash (drawn unshaken over edges)
    if (renderState.damageFlashAlpha > 0.01f) {
      drawRect(
          brush =
              Brush.radialGradient(
                  colors =
                      listOf(
                          Color.Transparent,
                          NeonRed.copy(alpha = renderState.damageFlashAlpha * 0.65f),
                      ),
                  center = Offset(w * 0.5f, h * 0.5f),
                  radius = h * 0.62f,
              ),
      )
    }
  }
}

private fun DrawScope.drawTelegraphVisual(
    type: AttackType,
    progress: Float,
    w: Float,
    h: Float,
    enemyCenter: Offset,
    playerBaseY: Float,
    hintPaint: Paint,
) {
  val color = Color(type.colorHex)
  val clamped = progress.coerceIn(0f, 1f)

  // Highlight strike lane
  when (type) {
    AttackType.LEFT_STRIKE -> {
      drawRect(
          brush =
              Brush.horizontalGradient(
                  colors = listOf(NeonCyan.copy(alpha = 0.22f * clamped), Color.Transparent),
                  startX = 0f,
                  endX = w * 0.56f,
              ),
          topLeft = Offset(0f, h * 0.34f),
          size = Size(w * 0.56f, h * 0.52f),
      )
      drawLaneChevron(center = Offset(w * 0.25f, h * 0.52f), pointRight = true, color = NeonCyan)
    }
    AttackType.RIGHT_STRIKE -> {
      drawRect(
          brush =
              Brush.horizontalGradient(
                  colors = listOf(Color.Transparent, NeonMagenta.copy(alpha = 0.22f * clamped)),
                  startX = w * 0.44f,
                  endX = w,
              ),
          topLeft = Offset(w * 0.44f, h * 0.34f),
          size = Size(w * 0.56f, h * 0.52f),
      )
      drawLaneChevron(center = Offset(w * 0.75f, h * 0.52f), pointRight = false, color = NeonMagenta)
    }
    AttackType.HEAVY_CENTER -> {
      drawCircle(
          brush =
              Brush.radialGradient(
                  colors = listOf(NeonGold.copy(alpha = 0.28f * clamped), Color.Transparent),
                  center = Offset(w * 0.5f, playerBaseY),
                  radius = w * 0.30f,
              ),
          radius = w * 0.30f,
          center = Offset(w * 0.5f, playerBaseY),
      )
      drawCircle(
          color = NeonGold.copy(alpha = 0.85f),
          radius = w * (0.26f - 0.16f * clamped),
          center = Offset(w * 0.5f, playerBaseY),
          style = Stroke(width = 4.5f),
      )
    }
    AttackType.FEINT -> {
      val jitter = sin(clamped * 32f) * 6f
      val c = Offset(w * 0.5f + jitter, h * 0.50f)
      val r = w * 0.11f
      val diamond =
          Path().apply {
            moveTo(c.x, c.y - r)
            lineTo(c.x + r, c.y)
            lineTo(c.x, c.y + r)
            lineTo(c.x - r, c.y)
            close()
          }
      drawPath(diamond, color = NeonPurple.copy(alpha = 0.20f))
      drawPath(diamond, color = NeonPurple, style = Stroke(width = 4f))
    }
  }

  // Closing timing ring around enemy core so player sees exact beat impact
  val targetR = w * 0.13f
  val approachR = targetR + (1f - clamped) * w * 0.20f
  drawCircle(
      color = color.copy(alpha = 0.35f + 0.6f * clamped),
      radius = approachR,
      center = enemyCenter,
      style = Stroke(width = 4f),
  )

  hintPaint.color = color.toArgb()
  hintPaint.textSize = w * 0.042f
  drawContext.canvas.nativeCanvas.drawText(type.counterHint, w * 0.5f, h * 0.41f, hintPaint)
}

private fun DrawScope.drawLaneChevron(center: Offset, pointRight: Boolean, color: Color) {
  val dir = if (pointRight) 1f else -1f
  val s = size.width * 0.045f
  val path =
      Path().apply {
        moveTo(center.x - s * dir, center.y - s)
        lineTo(center.x + s * dir, center.y)
        lineTo(center.x - s * dir, center.y + s)
      }
  drawPath(
      path = path,
      color = color.copy(alpha = 0.9f),
      style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
  )
}

private fun DrawScope.drawEnemyAvatar(
    archetype: EnemyArchetype,
    center: Offset,
    beatPulse: Float,
    windupType: AttackType?,
    windupProgress: Float,
    hitFlash: Boolean,
) {
  val baseColor = if (hitFlash) Color.White else Color(archetype.primaryColorHex)
  val windupShiftX =
      when (windupType) {
        AttackType.LEFT_STRIKE -> -26f * windupProgress.coerceIn(0f, 1f)
        AttackType.RIGHT_STRIKE -> 26f * windupProgress.coerceIn(0f, 1f)
        else -> 0f
      }
  val windupShiftY =
      when (windupType) {
        AttackType.HEAVY_CENTER -> -18f * windupProgress.coerceIn(0f, 1f)
        else -> 0f
      }
  val pos = Offset(center.x + windupShiftX, center.y + windupShiftY)
  val r = size.width * (0.115f + 0.015f * beatPulse)

  // Outer glow
  drawCircle(
      brush =
          Brush.radialGradient(
              colors = listOf(baseColor.copy(alpha = 0.36f), Color.Transparent),
              center = pos,
              radius = r * 2.1f,
          ),
      radius = r * 2.1f,
      center = pos,
  )

  val sides =
      when (archetype) {
        EnemyArchetype.METRONOME -> 4
        EnemyArchetype.NEON_RONIN -> 3
        EnemyArchetype.SYNCOPATOR -> 5
        EnemyArchetype.APEX_PULSE -> 6
        EnemyArchetype.ENDLESS_OVERDRIVE -> 8
      }
  val rotationOffset =
      when (archetype) {
        EnemyArchetype.METRONOME -> PI / 4.0
        EnemyArchetype.NEON_RONIN -> PI / 2.0
        else -> -PI / 2.0
      }

  val poly = Path()
  for (i in 0 until sides) {
    val angle = rotationOffset + (2.0 * PI * i) / sides
    val px = pos.x + (cos(angle) * r).toFloat()
    val py = pos.y + (sin(angle) * r).toFloat()
    if (i == 0) poly.moveTo(px, py) else poly.lineTo(px, py)
  }
  poly.close()

  drawPath(poly, color = baseColor.copy(alpha = 0.22f))
  drawPath(poly, color = baseColor, style = Stroke(width = 5f, join = StrokeJoin.Round))

  // Inner core eye
  drawCircle(color = if (hitFlash) NeonCyan else baseColor, radius = r * 0.28f, center = pos)
}

private fun DrawScope.drawPlayerCore(
    center: Offset,
    alpha: Float,
    parryActive: Boolean,
    scale: Float,
) {
  val r = size.width * 0.068f * scale
  val coreColor = if (parryActive) NeonGold else NeonCyan

  drawCircle(
      brush =
          Brush.radialGradient(
              colors = listOf(coreColor.copy(alpha = 0.42f * alpha), Color.Transparent),
              center = center,
              radius = r * 2.2f,
          ),
      radius = r * 2.2f,
      center = center,
  )

  // Diamond cyber-ship silhouette
  val ship =
      Path().apply {
        moveTo(center.x, center.y - r * 1.25f)
        lineTo(center.x + r, center.y + r * 0.4f)
        lineTo(center.x, center.y + r * 0.95f)
        lineTo(center.x - r, center.y + r * 0.4f)
        close()
      }
  drawPath(ship, color = coreColor.copy(alpha = 0.25f * alpha))
  drawPath(ship, color = coreColor.copy(alpha = alpha), style = Stroke(width = 4.5f, join = StrokeJoin.Round))
  drawCircle(color = Color.White.copy(alpha = alpha), radius = r * 0.25f, center = center)

  // Hexagonal parry barrier when parrying
  if (parryActive) {
    val shieldR = r * 1.85f
    val hex = Path()
    for (i in 0 until 6) {
      val angle = (PI / 3.0) * i - PI / 6.0
      val px = center.x + (cos(angle) * shieldR).toFloat()
      val py = center.y + (sin(angle) * shieldR).toFloat()
      if (i == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
    }
    hex.close()
    drawPath(hex, color = NeonGold.copy(alpha = 0.22f))
    drawPath(hex, color = NeonGold, style = Stroke(width = 5.5f, join = StrokeJoin.Round))
  }
}
