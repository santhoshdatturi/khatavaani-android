package khatavaani.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import khatavaani.core.model.AppMode
import khatavaani.core.mvi.ShellIntent
import khatavaani.core.mvi.ShellViewModel

@Composable
fun KhataVaaniApp(
  viewModel: ShellViewModel = hiltViewModel(),
) {
  val state by viewModel.state.collectAsStateWithLifecycle()

  Scaffold { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(24.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = "Khata Vaani",
        style = MaterialTheme.typography.headlineMedium,
      )
      state.capabilities?.let { caps ->
        Text(
          text = "Mode: ${caps.modeName}",
          style = MaterialTheme.typography.bodyLarge,
          modifier = Modifier.padding(top = 8.dp),
        )
        Text(
          text = "Cloud Account: ${caps.usesCloudAccount} | Gemini Key: ${caps.requiresGeminiApiKey} | Drive Backup: ${caps.supportsDriveBackup}",
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(top = 4.dp),
        )
      }

      Row(
        modifier = Modifier.padding(top = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (state.activeMode == AppMode.CLOUD) {
          Button(onClick = {}) { Text("Cloud") }
          OutlinedButton(onClick = { viewModel.onIntent(ShellIntent.SwitchMode(AppMode.LOCAL)) }) {
            Text("Local")
          }
        } else {
          OutlinedButton(onClick = { viewModel.onIntent(ShellIntent.SwitchMode(AppMode.CLOUD)) }) {
            Text("Cloud")
          }
          Button(onClick = {}) { Text("Local") }
        }
      }
    }
  }
}
