package khatavaani.core.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import khatavaani.core.model.AppMode
import khatavaani.core.model.AuthStatus
import khatavaani.core.mvi.OnboardingIntent
import khatavaani.core.mvi.OnboardingState
import khatavaani.core.mvi.OnboardingStep
import khatavaani.core.mvi.OnboardingViewModel
import khatavaani.core.ui.common.toUserMessage
import khatavaani.core.ui.components.BrandLogo
import khatavaani.core.ui.components.LanguageSelector
import khatavaani.core.ui.components.TopToastHost
import khatavaani.core.ui.components.VoiceConsentCard
import khatavaani.core.ui.theme.KhataVaaniTheme

@Composable
fun OnboardingScreen(
  viewModel: OnboardingViewModel = hiltViewModel(),
) {
  val state by viewModel.state.collectAsStateWithLifecycle()

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      when (state.step) {
        OnboardingStep.MODE -> ModeSelectionStep(
          onSelectMode = { viewModel.onIntent(OnboardingIntent.SelectMode(it)) },
        )
        OnboardingStep.AUTH -> AuthStep(
          state = state,
          onBack = { viewModel.onIntent(OnboardingIntent.BackToMode) },
          onIntent = viewModel::onIntent,
        )
        OnboardingStep.PREFERENCES -> PreferencesStep(
          state = state,
          onBack = { viewModel.onIntent(OnboardingIntent.BackToAuth) },
          onIntent = viewModel::onIntent,
        )
      }

      TopToastHost(
        message = state.error?.toUserMessage(),
        isError = state.error != null,
        onDismiss = { viewModel.onIntent(OnboardingIntent.DismissError) },
      )
    }
  }
}

@Composable
private fun ModeSelectionStep(
  onSelectMode: (AppMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 24.dp, vertical = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        BrandLogo(size = 36.dp)
        Text(
          text = "Khata Vaani",
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }
      Text(
        text = "Choose how you want to store your ledger.",
        style = MaterialTheme.typography.bodyMedium,
        color = KhataVaaniTheme.colors.mutedForeground,
        textAlign = TextAlign.Center,
      )
    }

    Column(
      modifier = Modifier
        .align(Alignment.Center)
        .fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      ModeOptionButton(
        icon = Icons.Default.Cloud,
        title = "Cloud",
        description = "Managed cloud sync with your Khata Vaani account across devices.",
        onClick = { onSelectMode(AppMode.CLOUD) },
      )
      ModeOptionButton(
        icon = Icons.Default.PhoneAndroid,
        title = "Local",
        description = "On-device ledger with your own Gemini API key and Google Drive backup.",
        onClick = { onSelectMode(AppMode.LOCAL) },
      )
    }
  }
}

@Composable
private fun ModeOptionButton(
  icon: ImageVector,
  title: String,
  description: String,
  onClick: () -> Unit,
) {
  val shape = MaterialTheme.shapes.large
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(shape)
      .clickable(onClick = onClick),
    shape = shape,
    color = KhataVaaniTheme.colors.card,
    contentColor = KhataVaaniTheme.colors.cardForeground,
    border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(26.dp),
      )
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall,
          color = KhataVaaniTheme.colors.mutedForeground,
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
        contentDescription = null,
        tint = KhataVaaniTheme.colors.mutedForeground,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun AuthStep(
  state: OnboardingState,
  onBack: () -> Unit,
  onIntent: (OnboardingIntent) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showSecret by remember { mutableStateOf(false) }
  val textFieldColors = OutlinedTextFieldDefaults.colors(
    unfocusedBorderColor = KhataVaaniTheme.colors.inputBorder,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
  )

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    OnboardingStepHeader(
      stepLabel = if (state.activeMode == AppMode.LOCAL) "Local Mode" else "Cloud Mode",
      onBack = onBack,
    )

    if (state.activeMode == AppMode.LOCAL) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            Icons.Default.Key,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = "Enter Gemini API Key",
            style = MaterialTheme.typography.headlineMedium,
          )
        }
        Text(
          text = "Your key stays encrypted on this device and powers voice entry and payment reminders.",
          style = MaterialTheme.typography.bodyMedium,
          color = KhataVaaniTheme.colors.mutedForeground,
        )
      }

      if (state.authStatus is AuthStatus.Authenticated) {
        Text(
          text = "An API key is already saved on this device.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      OutlinedTextField(
        value = state.geminiApiKeyInput,
        onValueChange = { onIntent(OnboardingIntent.UpdateGeminiApiKey(it)) },
        label = {
          Text(
            if (state.authStatus is AuthStatus.Authenticated) "Replace Gemini API Key (Optional)" else "Gemini API Key",
          )
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = textFieldColors,
        visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
          IconButton(onClick = { showSecret = !showSecret }) {
            Icon(
              imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
              contentDescription = "Toggle key visibility",
            )
          }
        },
        modifier = Modifier.fillMaxWidth(),
      )

      Button(
        onClick = { onIntent(OnboardingIntent.SaveGeminiApiKeyAndContinue) },
        enabled = !state.isSubmitting,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
      ) {
        if (state.isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        } else {
          Text("Save & Continue", style = MaterialTheme.typography.labelLarge)
        }
      }
    } else {
      when (val auth = state.authStatus) {
        is AuthStatus.Authenticated -> {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                Icons.Default.Cloud,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Text(
                text = "Signed In",
                style = MaterialTheme.typography.headlineMedium,
              )
            }
            Text(
              text = "Signed in as ${auth.email ?: auth.displayLabel ?: "Cloud User"}",
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          Button(
            onClick = { onIntent(OnboardingIntent.ContinueFromAuth) },
            enabled = !state.isSubmitting,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp),
          ) {
            Text("Continue", style = MaterialTheme.typography.labelLarge)
          }
        }
        AuthStatus.Unauthenticated -> {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = if (state.awaitingEmailVerification) {
                "Verify Your Email"
              } else if (state.isSignUpMode) {
                "Create Cloud Account"
              } else {
                "Sign In to Khata Vaani"
              },
              style = MaterialTheme.typography.headlineMedium,
            )
            Text(
              text = if (state.awaitingEmailVerification) {
                "Enter the verification code sent to ${state.cloudEmailInput.trim()}."
              } else {
                "Sync your digital khata across devices with your account."
              },
              style = MaterialTheme.typography.bodyMedium,
              color = KhataVaaniTheme.colors.mutedForeground,
            )
          }

          if (state.awaitingEmailVerification) {
            OutlinedTextField(
              value = state.cloudVerificationCodeInput,
              onValueChange = { onIntent(OnboardingIntent.UpdateCloudVerificationCode(it)) },
              label = { Text("Verification Code") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              shape = MaterialTheme.shapes.medium,
              colors = textFieldColors,
              modifier = Modifier.fillMaxWidth(),
            )
            Button(
              onClick = { onIntent(OnboardingIntent.VerifyCloudEmailCode) },
              enabled = !state.isSubmitting,
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            ) {
              if (state.isSubmitting) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Text("Verify & Continue", style = MaterialTheme.typography.labelLarge)
              }
            }
          } else {
            // Sign In / Sign Up Switcher
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              FilterChip(
                selected = !state.isSignUpMode,
                onClick = { onIntent(OnboardingIntent.SetCloudAuthMode(isSignUp = false)) },
                label = { Text("Sign In") },
                shape = MaterialTheme.shapes.medium,
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = KhataVaaniTheme.colors.accent,
                  selectedLabelColor = KhataVaaniTheme.colors.accentForeground,
                ),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp),
              )
              FilterChip(
                selected = state.isSignUpMode,
                onClick = { onIntent(OnboardingIntent.SetCloudAuthMode(isSignUp = true)) },
                label = { Text("Sign Up") },
                shape = MaterialTheme.shapes.medium,
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = KhataVaaniTheme.colors.accent,
                  selectedLabelColor = KhataVaaniTheme.colors.accentForeground,
                ),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp),
              )
            }

            OutlinedButton(
              onClick = { onIntent(OnboardingIntent.SignInWithGoogle) },
              enabled = !state.isSubmitting,
              shape = MaterialTheme.shapes.medium,
              border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            ) {
              Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.size(8.dp))
              Text("Continue with Google", style = MaterialTheme.typography.labelLarge)
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = KhataVaaniTheme.colors.border,
              )
              Text(
                text = "or",
                style = MaterialTheme.typography.bodySmall,
                color = KhataVaaniTheme.colors.mutedForeground,
              )
              HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = KhataVaaniTheme.colors.border,
              )
            }

            if (state.isSignUpMode) {
              OutlinedTextField(
                value = state.cloudNameInput,
                onValueChange = { onIntent(OnboardingIntent.UpdateCloudName(it)) },
                label = { Text("Your Name (Optional)") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                colors = textFieldColors,
                modifier = Modifier.fillMaxWidth(),
              )
            }

            OutlinedTextField(
              value = state.cloudEmailInput,
              onValueChange = { onIntent(OnboardingIntent.UpdateCloudEmail(it)) },
              label = { Text("Email") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
              shape = MaterialTheme.shapes.medium,
              colors = textFieldColors,
              modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
              value = state.cloudPasswordInput,
              onValueChange = { onIntent(OnboardingIntent.UpdateCloudPassword(it)) },
              label = { Text("Password") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
              shape = MaterialTheme.shapes.medium,
              colors = textFieldColors,
              visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
              trailingIcon = {
                IconButton(onClick = { showSecret = !showSecret }) {
                  Icon(
                    imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = "Toggle password visibility",
                  )
                }
              },
              modifier = Modifier.fillMaxWidth(),
            )

            Button(
              onClick = { onIntent(OnboardingIntent.SubmitCloudAuth) },
              enabled = !state.isSubmitting,
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            ) {
              if (state.isSubmitting) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Text(
                  text = if (state.isSignUpMode) "Create Account" else "Sign In",
                  style = MaterialTheme.typography.labelLarge,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PreferencesStep(
  state: OnboardingState,
  onBack: () -> Unit,
  onIntent: (OnboardingIntent) -> Unit,
  modifier: Modifier = Modifier,
) {
  val textFieldColors = OutlinedTextFieldDefaults.colors(
    unfocusedBorderColor = KhataVaaniTheme.colors.inputBorder,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
  )

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    OnboardingStepHeader(
      stepLabel = "Preferences",
      onBack = onBack,
    )

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = "Shop & Language",
        style = MaterialTheme.typography.headlineMedium,
      )
      Text(
        text = "Customize your shop details and preferred language.",
        style = MaterialTheme.typography.bodyMedium,
        color = KhataVaaniTheme.colors.mutedForeground,
      )
    }

    OutlinedTextField(
      value = state.shopName,
      onValueChange = { onIntent(OnboardingIntent.UpdateShopName(it)) },
      label = { Text("Shop Name (Optional)") },
      singleLine = true,
      shape = MaterialTheme.shapes.medium,
      colors = textFieldColors,
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = state.upiId,
      onValueChange = { onIntent(OnboardingIntent.UpdateUpiId(it)) },
      label = { Text("UPI ID (Optional)") },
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
      onCheckedChange = { onIntent(OnboardingIntent.ToggleVoiceConsent(it)) },
    )

    LanguageSelector(
      selectedLanguage = state.selectedLanguage,
      onLanguageSelected = { onIntent(OnboardingIntent.SelectLanguage(it)) },
    )

    Button(
      onClick = { onIntent(OnboardingIntent.CompleteOnboarding) },
      enabled = !state.isSubmitting,
      shape = MaterialTheme.shapes.medium,
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp),
    ) {
      if (state.isSubmitting) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          strokeWidth = 2.dp,
          color = MaterialTheme.colorScheme.onPrimary,
        )
      } else {
        Text("Get Started", style = MaterialTheme.typography.labelLarge)
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
  }
}

@Composable
private fun OnboardingStepHeader(
  stepLabel: String,
  onBack: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    TextButton(
      onClick = onBack,
      modifier = Modifier.heightIn(min = 48.dp),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = "Back",
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.size(6.dp))
      Text("Back")
    }
    Text(
      text = stepLabel,
      style = MaterialTheme.typography.titleSmall,
      color = KhataVaaniTheme.colors.mutedForeground,
    )
  }
}
