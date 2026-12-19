package local.sudoku

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = vm.theme.scheme, typography = ChibiTypography) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    BackHandler(vm.screen != Screen.Home) { vm.goHome() }
                    Box(Modifier.fillMaxSize()) {
                        ChibiBackdrop()
                        when (val s = vm.screen) {
                            Screen.Home -> HomeScreen(vm)
                            Screen.Game -> GameScreen(vm)
                            Screen.Leaderboard -> LeaderboardScreen(vm)
                            Screen.Rules -> RulesScreen(vm)
                            Screen.Settings -> SettingsScreen(vm)
                            is Screen.Result -> ResultScreen(vm, s)
                        }
                    }
                }
            }
        }
    }

    override fun onStart() { super.onStart(); vm.paused = false }
    override fun onStop() { vm.pause(); super.onStop() }
}
