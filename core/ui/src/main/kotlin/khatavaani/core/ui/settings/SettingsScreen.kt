package khatavaani.core.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import khatavaani.core.model.AuthStatus
import khatavaani.core.mvi.SettingsIntent
import khatavaani.core.mvi.SettingsViewModel
import khatavaani.core.ui.common.toUserMessage
import khatavaani.core.ui.components.LanguageSelector
import khatavaani.core.ui.components.TopToastHost
import khatavaani.core.ui.components.VoiceConsentCard
import khatavaani.core.ui.theme.KhataVaaniTheme

@Composable
fun SettingsScreen(
  viewModel: SettingsViewModel = hiltViewModel(),
  modifier: Modifier = Modifier,
) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  var showChangeKeyDialog by remember { mutableStateOf(false) }
  var showRemoveKeyDialog by remember { mutableStateOf(false) }
  var showSwitchModeDialog by remember { mutableStateOf(false) }
  var showApiKeyText by remember { mutableStateOf(false) }

  val textFieldColors = OutlinedTextFieldDefaults.colors(
    unfocusedBorderColor = KhataVaaniTheme.colors.inputBorder,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
  )

  val activeToastMessage = state.error?.toUserMessage() ?: state.toastMessage
  val isToastError = state.error != null || state.isToastError

  Box(modifier = modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      Text(
        text = "Settings",
        style = MaterialTheme.typography.headlineMedium,
      )

      // 1. User Preferences at the top, with Language last
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = "Shop & Language Preferences",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedTextField(
          value = state.shopNameInput,
          onValueChange = { viewModel.onIntent(SettingsIntent.UpdateShopName(it)) },
          label = { Text("Shop Name") },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
          colors = textFieldColors,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = state.upiIdInput,
          onValueChange = { viewModel.onIntent(SettingsIntent.UpdateUpiId(it)) },
          label = { Text("UPI ID") },
          placeholder = { Text("shopname@bank") },
          isError = state.upiError,
          supportingText = if (state.upiError) {
            { Text("Enter a valid UPI ID (e.g. name@bank).") }
          } else {
            null
          },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
          colors = textFieldColors,
          modifier = Modifier.fillMaxWidth(),
        )
        VoiceConsentCard(
          checked = state.voiceConsent,
          onCheckedChange = { viewModel.onIntent(SettingsIntent.ToggleVoiceConsent(it)) },
        )
        LanguageSelector(
          selectedLanguage = state.selectedLanguage,
          onLanguageSelected = { viewModel.onIntent(SettingsIntent.SelectLanguage(it)) },
        )
        Button(
          onClick = { viewModel.onIntent(SettingsIntent.SavePreferences) },
          enabled = !state.isSaving,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        ) {
          if (state.isSaving) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Text("Save Preferences", style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      HorizontalDivider(color = KhataVaaniTheme.colors.border)

      // 2. Account or Gemini API Key Section
      state.capabilities?.let { caps ->
        if (caps.usesCloudAccount) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Cloud Account",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            when (val auth = state.authStatus) {
              is AuthStatus.Authenticated -> {
                Text(
                  text = auth.email ?: auth.displayLabel ?: "Signed in",
                  style = MaterialTheme.typography.bodyLarge,
                )
                OutlinedButton(
                  onClick = { viewModel.onIntent(SettingsIntent.SignOut) },
                  enabled = !state.isSigningOut,
                  shape = MaterialTheme.shapes.medium,
                  border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
                  modifier = Modifier.heightIn(min = 48.dp),
                ) {
                  Text("Sign Out")
                }
              }
              AuthStatus.Unauthenticated -> {
                Text(
                  text = "Not signed in to a Cloud account.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = KhataVaaniTheme.colors.mutedForeground,
                )
                OutlinedButton(
                  onClick = { viewModel.onIntent(SettingsIntent.Refresh) },
                  enabled = !state.isSaving,
                  shape = MaterialTheme.shapes.medium,
                  border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
                  modifier = Modifier.heightIn(min = 48.dp),
                ) {
                  Text("Refresh Session")
                }
              }
            }
          }
          HorizontalDivider(color = KhataVaaniTheme.colors.border)
        }

        if (caps.requiresGeminiApiKey) {
          val hasKey = state.authStatus is AuthStatus.Authenticated
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Gemini API Key",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                Icons.Default.Key,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = if (hasKey) {
                  "Configured and encrypted on this device."
                } else {
                  "No Gemini API key configured."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (hasKey) {
                  MaterialTheme.colorScheme.primary
                } else {
                  KhataVaaniTheme.colors.mutedForeground
                },
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(
                onClick = {
                  viewModel.onIntent(SettingsIntent.UpdateGeminiApiKey(""))
                  showApiKeyText = false
                  showChangeKeyDialog = true
                },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
                modifier = Modifier.heightIn(min = 48.dp),
              ) {
                Text(if (hasKey) "Change Key" else "Add Key")
              }
              if (hasKey) {
                OutlinedButton(
                  onClick = { showRemoveKeyDialog = true },
                  enabled = !state.isSigningOut,
                  shape = MaterialTheme.shapes.medium,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                  colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                  ),
                  modifier = Modifier.heightIn(min = 48.dp),
                ) {
                  Text("Remove Key")
                }
              }
            }
          }
          HorizontalDivider(color = KhataVaaniTheme.colors.border)
        }

        if (caps.supportsDriveBackup) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Google Drive Backup",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                Icons.Default.Backup,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Encrypted local ledger backup to Google Drive will be available here.",
                style = MaterialTheme.typography.bodySmall,
                color = KhataVaaniTheme.colors.mutedForeground,
              )
            }
          }
          HorizontalDivider(color = KhataVaaniTheme.colors.border)
        }
      }

      // 3. Mode Selection Navigation
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Storage & AI Mode",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        state.capabilities?.let { caps ->
          Text(
            text = "Currently using ${caps.modeName}.",
            style = MaterialTheme.typography.bodyMedium,
            color = KhataVaaniTheme.colors.mutedForeground,
          )
        }
        OutlinedButton(
          onClick = { showSwitchModeDialog = true },
          shape = MaterialTheme.shapes.medium,
          border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Icon(
            imageVector = Icons.Default.SwapHoriz,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(8.dp))
          Text("Switch Mode")
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }

    TopToastHost(
      message = activeToastMessage,
      isError = isToastError,
      onDismiss = {
        if (state.error != null) {
          viewModel.onIntent(SettingsIntent.DismissError)
        } else {
          viewModel.onIntent(SettingsIntent.DismissToast)
        }
      },
    )
  }

  if (showChangeKeyDialog) {
    AlertDialog(
      onDismissRequest = { showChangeKeyDialog = false },
      containerColor = KhataVaaniTheme.colors.card,
      title = {
        Text(
          text = if (state.authStatus is AuthStatus.Authenticated) "Change Gemini API Key" else "Add Gemini API Key",
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        OutlinedTextField(
          value = state.geminiApiKeyInput,
          onValueChange = { viewModel.onIntent(SettingsIntent.UpdateGeminiApiKey(it)) },
          label = { Text("Gemini API Key") },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
          colors = textFieldColors,
          visualTransformation = if (showApiKeyText) VisualTransformation.None else PasswordVisualTransformation(),
          trailingIcon = {
            IconButton(onClick = { showApiKeyText = !showApiKeyText }) {
              Icon(
                imageVector = if (showApiKeyText) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = "Toggle key visibility",
              )
            }
          },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.onIntent(SettingsIntent.SaveGeminiApiKey)
            showChangeKeyDialog = false
          },
          enabled = state.geminiApiKeyInput.isNotBlank() && !state.isSaving,
          shape = MaterialTheme.shapes.medium,
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { showChangeKeyDialog = false }) {
          Text("Cancel")
        }
      },
    )
  }

  if (showRemoveKeyDialog) {
    AlertDialog(
      onDismissRequest = { showRemoveKeyDialog = false },
      containerColor = KhataVaaniTheme.colors.card,
      title = {
        Text(
          text = "Remove Gemini API Key?",
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        Text(
          text = "Voice entry and reminder drafting in Local mode will be unavailable until you add a new key.",
          style = MaterialTheme.typography.bodyMedium,
          color = KhataVaaniTheme.colors.mutedForeground,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.onIntent(SettingsIntent.SignOut)
            showRemoveKeyDialog = false
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
          shape = MaterialTheme.shapes.medium,
        ) {
          Text("Remove")
        }
      },
      dismissButton = {
        TextButton(onClick = { showRemoveKeyDialog = false }) {
          Text("Cancel")
        }
      },
    )
  }

  if (showSwitchModeDialog) {
    AlertDialog(
      onDismissRequest = { showSwitchModeDialog = false },
      containerColor = KhataVaaniTheme.colors.card,
      title = {
        Text(
          text = "Switch Storage & AI Mode?",
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        Text(
          text = "Switching mode will remove your saved key or sign you out, and clear local preferences.",
          style = MaterialTheme.typography.bodyMedium,
          color = KhataVaaniTheme.colors.mutedForeground,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.onIntent(SettingsIntent.ConfirmSwitchMode)
            showSwitchModeDialog = false
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
          shape = MaterialTheme.shapes.medium,
        ) {
          Text("Switch Mode")
        }
      },
      dismissButton = {
        TextButton(onClick = { showSwitchModeDialog = false }) {
          Text("Cancel")
        }
      },
    )
  }
}
