package com.lunar.sakra.ui.menu

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lunar.sakra.ui.GameViewModel
import com.lunar.sakra.ui.components.MedalIcon
import com.lunar.sakra.ui.components.NeonOutlineButton
import com.lunar.sakra.ui.components.NeonPrimaryButton
import com.lunar.sakra.ui.components.SpeakerIcon
import com.lunar.sakra.ui.components.TrophyIcon
import com.lunar.sakra.ui.theme.CyberBorder
import com.lunar.sakra.ui.theme.CyberCard
import com.lunar.sakra.ui.theme.DeepVoid
import com.lunar.sakra.ui.theme.NeonCyan
import com.lunar.sakra.ui.theme.NeonGold
import com.lunar.sakra.ui.theme.NeonMagenta
import com.lunar.sakra.ui.theme.NeonMint
import com.lunar.sakra.ui.theme.NeonPurple
import com.lunar.sakra.ui.theme.TextMuted
import com.lunar.sakra.ui.theme.TextPrimary
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    viewModel: GameViewModel,
    onPlayClick: () -> Unit,
    onStageSelectClick: () -> Unit,
    onCodexClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val progress by viewModel.progress.collectAsStateWithLifecycle()
  val playGamesState by viewModel.playGamesState.collectAsStateWithLifecycle()
  val activity = LocalContext.current as? Activity

  var showPlayGamesHub by remember { mutableStateOf(false) }
  var beatPhase by remember { mutableFloatStateOf(0f) }
  var animTime by remember { mutableLongStateOf(0L) }

  LaunchedEffect(Unit) { viewModel.onEnterMenuRoute() }

  // Drive live 105 BPM beat-synced background at 60/120fps
  LaunchedEffect(settings.menuBeatBgEnabled) {
    while (true) {
      withFrameNanos { nanos ->
        animTime = nanos
        beatPhase =
            if (settings.menuBeatBgEnabled) {
              viewModel.getAudioBeatProgress()
            } else {
              0.5f
            }
      }
    }
  }

  val pulseAmount =
      if (settings.menuBeatBgEnabled) exp(-beatPhase * 4.5f) else 0.15f
  val glitchJitterX =
      if (settings.menuBeatBgEnabled && beatPhase < 0.09f) {
        (sin(animTime / 1_000_000.0) * 3.5).roundToInt()
      } else {
        0
      }

  Box(modifier = Modifier.fillMaxSize().background(DeepVoid)) {
    // Live Beat-Synced Neon Grid & Pulse Rings
    Canvas(modifier = Modifier.fillMaxSize()) {
      @Suppress("UNUSED_VARIABLE") val tick = animTime
      val w = size.width
      val h = size.height

      drawRect(
          brush =
              Brush.verticalGradient(
                  colors = listOf(Color(0xFF04060E), Color(0xFF0B1126), Color(0xFF05070F))))

      // Perspective neon horizon grid
      val horizonY = h * 0.44f
      val gridAlpha = 0.12f + 0.16f * pulseAmount
      val vanishX = w * 0.5f
      val cols = 10
      for (i in -cols..cols) {
        val bottomX = vanishX + i * (w * 0.16f)
        drawLine(
            color = NeonCyan.copy(alpha = gridAlpha),
            start = Offset(vanishX + i * 16f, horizonY),
            end = Offset(bottomX, h),
            strokeWidth = 1.6f,
        )
      }

      val scroll = if (settings.menuBeatBgEnabled) beatPhase else 0f
      val rows = 8
      for (r in 0..rows) {
        val t = ((r + scroll) / rows).coerceIn(0f, 1f)
        val y = horizonY + (t * t) * (h - horizonY)
        drawLine(
            color = NeonMagenta.copy(alpha = gridAlpha * t),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.5f,
        )
      }

      // Radiating beat-synced rings
      val ringCenter = Offset(w * 0.5f, h * 0.25f)
      val maxRadius = w * 0.55f
      for (ringIdx in 0..2) {
        val phase = (beatPhase + ringIdx * 0.33f) % 1f
        val radius = 50f + phase * maxRadius
        val alpha = (1f - phase) * (0.28f + 0.25f * pulseAmount)
        drawCircle(
            color = (if (ringIdx % 2 == 0) NeonCyan else NeonMagenta).copy(alpha = alpha),
            radius = radius,
            center = ringCenter,
            style = Stroke(width = 2.6f),
        )
      }
    }

    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top Utility Bar: Play Games Pill + Quick Mute Toggle
      Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
            modifier =
                Modifier.clip(RoundedCornerShape(24.dp))
                    .background(CyberCard.copy(alpha = 0.88f))
                    .border(
                        1.2.dp,
                        if (playGamesState.isAuthenticated) NeonMint.copy(alpha = 0.7f)
                        else CyberBorder,
                        RoundedCornerShape(24.dp),
                    )
                    .clickable {
                      viewModel.playUiClick()
                      if (activity != null && playGamesState.isCloudConfigured && !playGamesState.isAuthenticated) {
                        viewModel.playGames.requestSignIn(activity) { showPlayGamesHub = true }
                      } else {
                        showPlayGamesHub = true
                      }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
              modifier =
                  Modifier.size(9.dp)
                      .clip(CircleShape)
                      .background(if (playGamesState.isAuthenticated) NeonMint else NeonGold))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
              text = playGamesState.playerDisplayName ?: "PLAY GAMES",
              color = TextPrimary,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              fontFamily = FontFamily.Monospace,
          )
        }

        Box(
            modifier =
                Modifier.size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CyberCard.copy(alpha = 0.9f))
                    .border(
                        1.2.dp,
                        if (settings.isMuted) NeonMagenta.copy(alpha = 0.8f) else NeonCyan.copy(alpha = 0.7f),
                        RoundedCornerShape(12.dp),
                    )
                    .clickable {
                      viewModel.toggleMuted()
                      viewModel.haptics.tick()
                    },
            contentAlignment = Alignment.Center,
        ) {
          SpeakerIcon(
              isMuted = settings.isMuted,
              color = if (settings.isMuted) NeonMagenta else NeonCyan,
              size = 22.dp,
          )
        }
      }

      Spacer(modifier = Modifier.weight(0.65f))

      // Stylized Glitch / Beat-Pulsing Title Header
      Box(contentAlignment = Alignment.Center) {
        // Chromatic aberration glitch layer
        if (glitchJitterX != 0) {
          Text(
              text = "SAKRA",
              color = NeonMagenta.copy(alpha = 0.75f),
              fontSize = 54.sp,
              fontWeight = FontWeight.Black,
              letterSpacing = 9.sp,
              modifier = Modifier.offset { IntOffset(glitchJitterX * 2, -2) },
          )
        }
        Text(
            text = "SAKRA",
            color = NeonCyan,
            fontSize = 54.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 9.sp,
        )
      }

      Spacer(modifier = Modifier.height(4.dp))

      Text(
          text = "♫ NIGHTDRIVE // 105 BPM SYNTHWAVE",
          color = NeonMagenta,
          fontSize = 11.sp,
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          letterSpacing = 2.sp,
      )

      Spacer(modifier = Modifier.height(18.dp))

      // Best Score & Highest Wave Badge
      Row(
          modifier =
              Modifier.clip(RoundedCornerShape(14.dp))
                  .background(CyberCard.copy(alpha = 0.9f))
                  .border(1.3.dp, NeonCyan.copy(alpha = 0.45f + 0.35f * pulseAmount), RoundedCornerShape(14.dp))
                  .padding(horizontal = 20.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(24.dp),
          verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text("BEST SCORE", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
          Text(
              text = progress.bestScore.toString(),
              color = NeonCyan,
              fontSize = 20.sp,
              fontWeight = FontWeight.Black,
              fontFamily = FontFamily.Monospace,
          )
        }
        Box(modifier = Modifier.width(1.dp).height(28.dp).background(CyberBorder))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text("HIGHEST WAVE", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
          Text(
              text = "WAVE ${progress.highestWave}",
              color = NeonGold,
              fontSize = 20.sp,
              fontWeight = FontWeight.Black,
              fontFamily = FontFamily.Monospace,
          )
        }
      }

      Spacer(modifier = Modifier.weight(0.75f))

      // Primary & Secondary Menu Actions
      Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        NeonPrimaryButton(
            text = "PLAY",
            accent = NeonCyan,
            onClick = onPlayClick,
            modifier = Modifier.fillMaxWidth(),
        )

        NeonOutlineButton(
            text = "STAGE SELECT",
            accent = NeonMagenta,
            onClick = {
              viewModel.playUiClick()
              onStageSelectClick()
            },
            modifier = Modifier.fillMaxWidth(),
        )

        NeonOutlineButton(
            text = "MODIFIER CODEX (${progress.discoveredModifiers.size}/8)",
            accent = NeonPurple,
            onClick = {
              viewModel.playUiClick()
              onCodexClick()
            },
            modifier = Modifier.fillMaxWidth(),
        )

        NeonOutlineButton(
            text = "SETTINGS & CALIBRATION",
            accent = NeonGold,
            onClick = {
              viewModel.playUiClick()
              onSettingsClick()
            },
            modifier = Modifier.fillMaxWidth(),
        )

        // Play Games Leaderboards & Achievements Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          NeonOutlineButton(
              text = "LEADERBOARDS",
              accent = NeonGold,
              onClick = {
                viewModel.playUiClick()
                if (activity != null) {
                  viewModel.playGames.showLeaderboards(activity) { showPlayGamesHub = true }
                } else {
                  showPlayGamesHub = true
                }
              },
              leadingIcon = { TrophyIcon(color = NeonGold, size = 18.dp) },
              modifier = Modifier.weight(1f),
          )
          NeonOutlineButton(
              text = "TROPHIES",
              accent = NeonMint,
              onClick = {
                viewModel.playUiClick()
                if (activity != null) {
                  viewModel.playGames.showAchievements(activity) { showPlayGamesHub = true }
                } else {
                  showPlayGamesHub = true
                }
              },
              leadingIcon = { MedalIcon(color = NeonMint, size = 18.dp) },
              modifier = Modifier.weight(1f),
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }

  if (showPlayGamesHub) {
    PlayGamesHubDialog(
        playGamesState = playGamesState,
        progress = progress,
        onRequestSignIn = {
          if (activity != null) {
            viewModel.playGames.requestSignIn(activity) {}
          }
        },
        onDismiss = { showPlayGamesHub = false },
    )
  }
}
