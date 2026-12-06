package khatavaani.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Settings2
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import khatavaani.core.mvi.ShellState
import khatavaani.core.mvi.ShellViewModel
import khatavaani.core.ui.components.BrandLogo
import khatavaani.core.ui.ledger.LedgerScreen
import khatavaani.core.ui.onboarding.OnboardingScreen
import khatavaani.core.ui.settings.SettingsScreen
import khatavaani.core.ui.theme.KhataVaaniTheme

private enum class AppTab {
  LEDGER,
  SETTINGS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhataVaaniApp(
  viewModel: ShellViewModel = hiltViewModel(),
) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  var selectedTab by rememberSaveable { mutableStateOf(AppTab.LEDGER) }

  when {
    state.isLoading -> {
      Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator()
        }
      }
    }
    !state.isOnboarded -> {
      OnboardingScreen()
    }
    else -> {
      Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
          TopAppBar(
            title = {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                BrandLogo(size = 24.dp)
                Text(
                  text = state.preferences.shopName?.takeIf { it.isNotBlank() } ?: "Khata Vaani",
                  style = MaterialTheme.typography.titleLarge,
                )
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(
              containerColor = Color.Transparent,
              titleContentColor = MaterialTheme.colorScheme.onBackground,
            ),
          )
        },
        bottomBar = {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            NavigationBarItem(
              selected = selectedTab == AppTab.LEDGER,
              onClick = { selectedTab = AppTab.LEDGER },
              icon = { Icon(Lucide.BookOpen, contentDescription = "Ledger") },
              label = { Text("Ledger", style = MaterialTheme.typography.labelLarge) },
              colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
            )
            NavigationBarItem(
              selected = selectedTab == AppTab.SETTINGS,
              onClick = { selectedTab = AppTab.SETTINGS },
              icon = { Icon(Lucide.Settings2, contentDescription = "Preferences") },
              label = { Text("Preferences", style = MaterialTheme.typography.labelLarge) },
              colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
            )
          }
        },
      ) { innerPadding ->
        when (selectedTab) {
          AppTab.LEDGER -> LedgerScreen(
            modifier = Modifier.padding(innerPadding),
          )
          AppTab.SETTINGS -> SettingsScreen(
            modifier = Modifier.padding(innerPadding),
          )
        }
      }
    }
  }
}
