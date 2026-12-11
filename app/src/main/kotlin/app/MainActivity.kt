package io.hibihako.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hibihako.app.ui.AnniversariesApp
import io.hibihako.app.ui.AnniversaryViewModel
import io.hibihako.app.ui.HibihakoTheme
import io.hibihako.app.ui.useDarkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val viewModel = ViewModelProvider(this)[AnniversaryViewModel::class.java]
        setContent {
            val appearance by viewModel.appearance.collectAsStateWithLifecycle()
            val dark = useDarkTheme(appearance.mode)
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
            HibihakoTheme(appearance, dark) {
                AnniversariesApp(viewModel, appearance)
            }
        }
    }
}
