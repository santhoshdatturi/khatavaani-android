package khatavaani

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import khatavaani.core.ui.KhataVaaniApp
import khatavaani.core.ui.theme.KhataVaaniTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      KhataVaaniTheme {
        KhataVaaniApp()
      }
    }
  }
}
