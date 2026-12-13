package com.lunar.sakra.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lunar.sakra.model.GameState
import com.lunar.sakra.ui.components.NeonOutlineButton
import com.lunar.sakra.ui.components.NeonPanel
import com.lunar.sakra.ui.components.NeonPrimaryButton
import com.lunar.sakra.ui.components.TrophyIcon
import com.lunar.sakra.ui.theme.CyberCard
import com.lunar.sakra.ui.theme.DeepVoid
import com.lunar.sakra.ui.theme.NeonCyan
import com.lunar.sakra.ui.theme.NeonGold
import com.lunar.sakra.ui.theme.NeonMint
import com.lunar.sakra.ui.theme.NeonRed
import com.lunar.sakra.ui.theme.TextMuted
import com.lunar.sakra.ui.theme.TextPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameOverScreen(
    state: GameState,
    onRetry: () -> Unit,
    onMainMenu: () -> Unit,
    onOpenLeaderboards: () -> Unit,
) {
  Box(
      modifier =
          Modifier.fillMaxSize().background(Color(0xE804060D)).safeDrawingPadding().padding(20.dp),
      contentAlignment = Alignment.Center,
  ) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
          text = "SIGNAL LOST",
          color = NeonRed,
          fontSize = 30.sp,
          fontWeight = FontWeight.Black,
          letterSpacing = 3.sp,
      )

      NeonPanel(accent = if (state.isNewBest) NeonGold else NeonCyan, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          if (state.isNewBest) {
            Box(
                modifier =
                    Modifier.clip(RoundedCornerShape(8.dp))
                        .background(NeonGold)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Text(
                  text = "NEW BEST SCORE!",
                  color = DeepVoid,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Black,
                  fontFamily = FontFamily.Monospace,
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
          }

          Text("FINAL SCORE", color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
          Text(
              text = state.score.toString(),
              color = NeonCyan,
              fontSize = 40.sp,
              fontWeight = FontWeight.Black,
              fontFamily = FontFamily.Monospace,
          )

          Spacer(modifier = Modifier.height(12.dp))

          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            SummaryMetric("WAVE", "${state.wave}", NeonGold)
            SummaryMetric("MAX COMBO", "${state.maxCombo}x", NeonMint)
          }

          Spacer(modifier = Modifier.height(12.dp))

          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            SummaryMetric("PERFECT", "${state.perfectCount}", NeonCyan)
            SummaryMetric("GOOD", "${state.goodCount}", NeonMint)
            SummaryMetric("MISS", "${state.missCount}", NeonRed)
          }
        }
      }

      if (state.activeModifiers.isNotEmpty()) {
        NeonPanel(accent = Color(0xFF23325B), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "ACTIVE MODIFIERS",
                color = TextMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              state.activeModifiers.forEach { mod ->
                val accent = Color(mod.accentColorHex)
                Box(
                    modifier =
                        Modifier.clip(RoundedCornerShape(8.dp))
                            .background(CyberCard)
                            .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                  Text(
                      text = mod.title,
                      color = accent,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }
      }

      NeonPrimaryButton(
          text = "RETRY",
          accent = NeonCyan,
          onClick = onRetry,
          modifier = Modifier.fillMaxWidth(),
      )

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        NeonOutlineButton(
            text = "LEADERBOARD",
            accent = NeonGold,
            onClick = onOpenLeaderboards,
            leadingIcon = { TrophyIcon(color = NeonGold, size = 18.dp) },
            modifier = Modifier.weight(1f),
        )
        NeonOutlineButton(
            text = "MAIN MENU",
            accent = NeonRed,
            onClick = onMainMenu,
            modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun SummaryMetric(label: String, value: String, color: Color) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(text = label, color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
    Text(
        text = value,
        color = color,
        fontSize = 18.sp,
        fontWeight = FontWeight.ExtraBold,
        fontFamily = FontFamily.Monospace,
    )
  }
}
