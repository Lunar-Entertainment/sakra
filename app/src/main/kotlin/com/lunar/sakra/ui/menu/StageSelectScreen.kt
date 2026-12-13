package com.lunar.sakra.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lunar.sakra.model.EnemyArchetype
import com.lunar.sakra.ui.GameViewModel
import com.lunar.sakra.ui.components.NeonPanel
import com.lunar.sakra.ui.components.NeonPrimaryButton
import com.lunar.sakra.ui.components.ScreenTopBar
import com.lunar.sakra.ui.theme.CyberBorder
import com.lunar.sakra.ui.theme.CyberCard
import com.lunar.sakra.ui.theme.DeepVoid
import com.lunar.sakra.ui.theme.NeonCyan
import com.lunar.sakra.ui.theme.NeonMagenta
import com.lunar.sakra.ui.theme.TextMuted
import com.lunar.sakra.ui.theme.TextPrimary

@Composable
fun StageSelectScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit,
    onLaunchStage: (startWave: Int, customBpm: Int?) -> Unit,
) {
  val progress by viewModel.progress.collectAsStateWithLifecycle()
  val practiceBpms = listOf<Int?>(null, 95, 110, 125, 140, 155)
  var selectedPracticeBpm by remember { mutableStateOf<Int?>(null) }

  LaunchedEffect(Unit) { viewModel.onEnterMenuRoute() }

  Column(
      modifier =
          Modifier.fillMaxSize().background(DeepVoid).safeDrawingPadding().padding(horizontal = 20.dp, vertical = 16.dp),
  ) {
    ScreenTopBar(title = "STAGE SELECT", accent = NeonMagenta, onBack = onBack)

    Text(
        text = "PRACTICE TEMPO OVERRIDE",
        color = TextMuted,
        fontSize = 11.sp,
        fontFamily = FontFamily.Monospace,
        letterSpacing = 1.4.sp,
    )
    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      practiceBpms.forEach { bpm ->
        val selected = selectedPracticeBpm == bpm
        Box(
            modifier =
                Modifier.clip(RoundedCornerShape(10.dp))
                    .background(if (selected) NeonCyan else CyberCard)
                    .border(1.dp, if (selected) NeonCyan else CyberBorder, RoundedCornerShape(10.dp))
                    .clickable {
                      viewModel.playUiClick()
                      selectedPracticeBpm = bpm
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
          Text(
              text = if (bpm == null) "ARCHETYPE BPM" else "$bpm BPM",
              color = if (selected) DeepVoid else TextPrimary,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              fontFamily = FontFamily.Monospace,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    LazyColumn(
        modifier = Modifier.fillMaxWidth().weight(1f),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(EnemyArchetype.entries) { archetype ->
        val unlocked = archetype.stageNumber <= progress.unlockedStageMax
        val accent = Color(archetype.primaryColorHex)
        val displayBpm = selectedPracticeBpm ?: archetype.baseBpm

        NeonPanel(accent = if (unlocked) accent else CyberBorder) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "WAVE ${archetype.stageNumber} // $displayBpm BPM",
                    color = if (unlocked) accent else TextMuted,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = archetype.title,
                    color = if (unlocked) TextPrimary else TextMuted,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = archetype.subtitle,
                    color = TextMuted,
                    fontSize = 12.sp,
                )
              }

              Spacer(modifier = Modifier.width(12.dp))

              if (unlocked) {
                NeonPrimaryButton(
                    text = "START",
                    accent = accent,
                    onClick = { onLaunchStage(archetype.stageNumber, selectedPracticeBpm) },
                    modifier = Modifier.height(44.dp),
                )
              } else {
                Box(
                    modifier =
                        Modifier.clip(RoundedCornerShape(10.dp))
                            .background(DeepVoid)
                            .border(1.dp, CyberBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                  Text(
                      text = "LOCKED",
                      color = TextMuted,
                      fontSize = 11.sp,
                      fontFamily = FontFamily.Monospace,
                      fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
