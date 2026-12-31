package io.hibihako.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hibihako.app.ui.AnniversariesApp
import io.hibihako.app.ui.AnniversaryViewModel
import io.hibihako.app.ui.components.controls.LocalAppIcon
import io.hibihako.app.ui.theme.AppFontTheme
import io.hibihako.app.ui.theme.HibihakoTheme
import io.hibihako.app.ui.theme.useDarkTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val viewModel = ViewModelProvider(this)[AnniversaryViewModel::class.java]
        setContent {
            val appearance by viewModel.appearance.collectAsStateWithLifecycle()
            val icon by viewModel.iconStore.icon.collectAsStateWithLifecycle()
            val fonts by viewModel.fonts.collectAsStateWithLifecycle()
            val dark = useDarkTheme(appearance.mode)
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
            HibihakoTheme(appearance, dark) {
                AppFontTheme(fonts?.typeface) {
                    CompositionLocalProvider(LocalAppIcon provides icon) {
                        AnniversariesApp(viewModel, appearance, fonts)
                    }
                }
            }
        }
    }
}
