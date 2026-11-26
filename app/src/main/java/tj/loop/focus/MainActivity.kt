package tj.loop.focus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class MainActivity : ComponentActivity() {
    private val vm: LoopViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Ҳатман пеш аз super.onCreate(): Theme.Loop.Starting -> Theme.Loop
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { LoopApp(vm) }
    }
}