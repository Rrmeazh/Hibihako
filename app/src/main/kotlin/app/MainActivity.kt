package io.hibihako.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import io.hibihako.app.ui.AnniversariesApp
import io.hibihako.app.ui.AnniversaryViewModel
import io.hibihako.app.ui.HibihakoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val viewModel = ViewModelProvider(this)[AnniversaryViewModel::class.java]
        setContent {
            HibihakoTheme {
                AnniversariesApp(viewModel)
            }
        }
    }
}
