package com.lunar.sakra.ui.menu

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lunar.sakra.model.ControlMode
import com.lunar.sakra.ui.GameViewModel
import com.lunar.sakra.ui.components.NeonOutlineButton
import com.lunar.sakra.ui.components.NeonPanel
import com.lunar.sakra.ui.components.NeonPrimaryButton
import com.lunar.sakra.ui.components.ScreenTopBar
import com.lunar.sakra.ui.theme.CyberBorder
import com.lunar.sakra.ui.theme.CyberCard
import com.lunar.sakra.ui.theme.DeepVoid
import com.lunar.sakra.ui.theme.NeonCyan
import com.lunar.sakra.ui.theme.NeonGold
import com.lunar.sakra.ui.theme.NeonMagenta
import com.lunar.sakra.ui.theme.NeonMint
import com.lunar.sakra.ui.theme.TextMuted
import com.lunar.sakra.ui.theme.TextPrimary
import kotlin.math.exp
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit,
) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()

  var isCalibrating by remember { mutableStateOf(false) }
  val tapOffsets = remember { mutableStateListOf<Int>() }
  var lastTapDeltaLabel by remember { mutableStateOf("Tap on each kick beat (8 taps)") }
  var beatPhase by remember { mutableFloatStateOf(0f) }

  DisposableEffect(isCalibrating) {
    viewModel.onEnterCalibration(isCalibrating)
    onDispose { viewModel.onEnterCalibration(false) }
  }

  LaunchedEffect(isCalibrating) {
    if (!isCalibrating) return@LaunchedEffect
    while (true) {
      withFrameNanos { beatPhase = viewModel.getAudioBeatProgress() }
    }
  }

  Column(
      modifier =
          Modifier.fillMaxSize()
              .background(DeepVoid)
              .safeDrawingPadding()
              .padding(horizontal = 20.dp, vertical = 16.dp),
  ) {
    ScreenTopBar(title = "SETTINGS & CALIBRATION", accent = NeonGold, onBack = onBack)

    Column(
        modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Latency Offset + Tap Calibrator
      NeonPanel(accent = NeonGold) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("AUDIO / VISUAL OFFSET", color = NeonGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "${if (settings.latencyOffsetMs > 0) "+" else ""}${settings.latencyOffsetMs} ms",
                color = TextPrimary,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
            )
          }

          Slider(
              value = settings.latencyOffsetMs.toFloat(),
              onValueChange = { viewModel.setLatencyOffsetMs(it.roundToInt()) },
              valueRange = -150f..150f,
              colors = SliderDefaults.colors(thumbColor = NeonGold, activeTrackColor = NeonGold),
          )

          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            NeonOutlineButton(
                text = "RESET 0ms",
                accent = CyberBorder,
                onClick = {
                  viewModel.playUiClick()
                  viewModel.setLatencyOffsetMs(0)
                },
                modifier = Modifier.weight(1f),
            )
            NeonPrimaryButton(
                text = if (isCalibrating) "STOP TEST" else "TAP CALIBRATE",
                accent = if (isCalibrating) NeonMagenta else NeonGold,
                onClick = {
                  viewModel.playUiClick()
                  tapOffsets.clear()
                  lastTapDeltaLabel = "Tap the glowing pad on every beat (0/8)"
                  isCalibrating = !isCalibrating
                },
                modifier = Modifier.weight(1.3f).height(48.dp),
            )
          }

          if (isCalibrating) {
            Spacer(modifier = Modifier.height(14.dp))
            val pulse = exp(-beatPhase * 5f)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Box(
                  modifier =
                      Modifier.size(110.dp)
                          .clip(CircleShape)
                          .background(CyberCard)
                          .border(2.dp, NeonCyan.copy(alpha = 0.4f + 0.6f * pulse), CircleShape)
                          .clickable {
                            viewModel.haptics.tick()
                            val beatMs = 60_000.0 / 105.0
                            val elapsed =
                                (viewModel.getAudioClockMs() - viewModel.getBeatOriginMs())
                                    .coerceAtLeast(0L)
                            val rem = elapsed % beatMs
                            val signedError =
                                (if (rem > beatMs * 0.5) rem - beatMs else rem)
                                    .roundToInt()
                                    .coerceIn(-150, 150)
                            tapOffsets.add(signedError)
                            if (tapOffsets.size >= 8) {
                              val avg = tapOffsets.average().roundToInt().coerceIn(-150, 150)
                              viewModel.setLatencyOffsetMs(avg)
                              lastTapDeltaLabel = "Calibrated! Applied ${if (avg > 0) "+" else ""}$avg ms"
                              isCalibrating = false
                            } else {
                              lastTapDeltaLabel =
                                  "Tap ${tapOffsets.size}/8  (${if (signedError > 0) "+" else ""}$signedError ms)"
                            }
                          },
                  contentAlignment = Alignment.Center,
              ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                  drawCircle(
                      color = NeonGold.copy(alpha = pulse),
                      radius = size.minDimension * (0.28f + 0.18f * pulse),
                      style = Stroke(width = 5f),
                  )
                }
                Text(
                    text = "TAP",
                    color = TextPrimary,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    letterSpacing = 2.sp,
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                  text = lastTapDeltaLabel,
                  color = NeonMint,
                  fontSize = 12.sp,
                  fontFamily = FontFamily.Monospace,
              )
            }
          }
        }
      }

      // Volume Controls
      NeonPanel(accent = NeonCyan) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("AUDIO MIXER", color = NeonCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
          VolumeSliderRow("MASTER", settings.masterVolume, NeonCyan) { viewModel.setMasterVolume(it) }
          VolumeSliderRow("MUSIC", settings.musicVolume, NeonMagenta) { viewModel.setMusicVolume(it) }
          VolumeSliderRow("SFX", settings.sfxVolume, NeonMint) { viewModel.setSfxVolume(it) }
        }
      }

      // Gameplay & Accessibility Toggles
      NeonPanel(accent = CyberBorder) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          ToggleRow(
              title = "HAPTIC FEEDBACK",
              subtitle = "Tactile clicks on dodges, parries, and damage",
              checked = settings.hapticsEnabled,
              onCheckedChange = { viewModel.setHapticsEnabled(it) },
          )
          ToggleRow(
              title = "LIVE MENU BEAT",
              subtitle = "105 BPM synth groove & pulsing grid on Main Menu",
              checked = settings.menuBeatBgEnabled,
              onCheckedChange = { viewModel.setMenuBeatBgEnabled(it) },
          )

          Column {
            Text("CONTROL MODE", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              ControlModeChip(
                  label = "BUTTONS + SWIPE",
                  selected = settings.controlMode == ControlMode.BUTTONS_AND_SWIPE,
                  onClick = {
                    viewModel.playUiClick()
                    viewModel.setControlMode(ControlMode.BUTTONS_AND_SWIPE)
                  },
                  modifier = Modifier.weight(1f),
              )
              ControlModeChip(
                  label = "BUTTONS ONLY",
                  selected = settings.controlMode == ControlMode.BUTTONS_ONLY,
                  onClick = {
                    viewModel.playUiClick()
                    viewModel.setControlMode(ControlMode.BUTTONS_ONLY)
                  },
                  modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun VolumeSliderRow(
    label: String,
    value: Float,
    color: Color,
    onValueChange: (Float) -> Unit,
) {
  Column {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
      Text("${(value * 100).roundToInt()}%", color = color, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = 0f..1f,
        colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color),
    )
  }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
  Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
      Text(subtitle, color = TextMuted, fontSize = 11.sp)
    }
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors =
            SwitchDefaults.colors(
                checkedThumbColor = DeepVoid,
                checkedTrackColor = NeonCyan,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = CyberCard,
            ),
    )
  }
}

@Composable
private fun ControlModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  Box(
      modifier =
          modifier
              .clip(RoundedCornerShape(10.dp))
              .background(if (selected) NeonCyan else CyberCard)
              .border(1.2.dp, if (selected) NeonCyan else CyberBorder, RoundedCornerShape(10.dp))
              .clickable(onClick = onClick)
              .padding(vertical = 10.dp),
      contentAlignment = Alignment.Center,
  ) {
    Text(
        text = label,
        color = if (selected) DeepVoid else TextPrimary,
        fontSize = 11.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
    )
  }
}
