package com.lunar.sakra

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lunar.sakra.ui.GameViewModel
import com.lunar.sakra.ui.game.GameScreen
import com.lunar.sakra.ui.menu.CodexScreen
import com.lunar.sakra.ui.menu.MainMenuScreen
import com.lunar.sakra.ui.menu.SettingsScreen
import com.lunar.sakra.ui.menu.StageSelectScreen
import com.lunar.sakra.ui.theme.SakraTheme

class MainActivity : ComponentActivity() {

  private val viewModel: GameViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )

    viewModel.attachActivity(this)

    setContent {
      SakraTheme {
        LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.onLifecyclePause() }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onLifecycleResume() }

        SakraNavHost(viewModel = viewModel)
      }
    }
  }
}

@Composable
private fun SakraNavHost(viewModel: GameViewModel) {
  val navController = rememberNavController()

  NavHost(navController = navController, startDestination = "menu") {
    composable("menu") {
      MainMenuScreen(
          viewModel = viewModel,
          onPlayClick = { navController.navigate("game?wave=1&bpm=-1") },
          onStageSelectClick = { navController.navigate("stages") },
          onCodexClick = { navController.navigate("codex") },
          onSettingsClick = { navController.navigate("settings") },
      )
    }

    composable("stages") {
      StageSelectScreen(
          viewModel = viewModel,
          onBack = { navController.popBackStack() },
          onLaunchStage = { wave, customBpm ->
            val bpmArg = customBpm ?: -1
            navController.navigate("game?wave=$wave&bpm=$bpmArg")
          },
      )
    }

    composable("codex") {
      CodexScreen(
          viewModel = viewModel,
          onBack = { navController.popBackStack() },
      )
    }

    composable("settings") {
      SettingsScreen(
          viewModel = viewModel,
          onBack = { navController.popBackStack() },
      )
    }

    composable(
        route = "game?wave={wave}&bpm={bpm}",
        arguments =
            listOf(
                navArgument("wave") {
                  type = NavType.IntType
                  defaultValue = 1
                },
                navArgument("bpm") {
                  type = NavType.IntType
                  defaultValue = -1
                },
            ),
    ) { backStackEntry ->
      val wave = backStackEntry.arguments?.getInt("wave") ?: 1
      val bpmArg = backStackEntry.arguments?.getInt("bpm") ?: -1
      val customBpm = if (bpmArg > 0) bpmArg else null

      GameScreen(
          viewModel = viewModel,
          startWave = wave,
          customPracticeBpm = customBpm,
          onQuitToMenu = {
            viewModel.playUiClick()
            viewModel.onEnterMenuRoute()
            navController.popBackStack("menu", inclusive = false)
          },
      )
    }
  }
}
