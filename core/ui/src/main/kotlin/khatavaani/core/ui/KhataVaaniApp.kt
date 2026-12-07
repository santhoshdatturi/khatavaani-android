package khatavaani.core.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.History
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Settings2
import khatavaani.core.model.PartyType
import khatavaani.core.mvi.ShellViewModel
import khatavaani.core.mvi.VoiceEffect
import khatavaani.core.mvi.VoiceIntent
import khatavaani.core.mvi.VoiceViewModel
import khatavaani.core.ui.common.toUserMessage
import khatavaani.core.ui.components.BrandLogo
import khatavaani.core.ui.components.TopToastHost
import khatavaani.core.ui.history.HistoryScreen
import khatavaani.core.ui.ledger.LedgerScreen
import khatavaani.core.ui.ledger.PartyDetailScreen
import khatavaani.core.ui.onboarding.OnboardingScreen
import khatavaani.core.ui.settings.SettingsScreen
import khatavaani.core.ui.voice.FloatingVoiceButton
import khatavaani.core.ui.voice.VoiceReviewDialog
import kotlinx.serialization.Serializable

private sealed interface AppDest {
  @Serializable
  data object Main : AppDest

  @Serializable
  data class PartyDetail(
    val partyId: String,
    val partyType: PartyType,
  ) : AppDest
}

private sealed interface MainDest {
  @Serializable
  data object Ledger : MainDest

  @Serializable
  data object History : MainDest

  @Serializable
  data object Settings : MainDest
}

private data class BottomNavItem(
  val title: String,
  val icon: ImageVector,
  val destination: MainDest,
)

private val screenTransitionSpec = spring<IntOffset>(
  dampingRatio = Spring.DampingRatioNoBouncy,
  stiffness = Spring.StiffnessMediumLow,
  visibilityThreshold = IntOffset.VisibilityThreshold,
)

private val tabTransitionSpec = spring<IntOffset>(
  dampingRatio = Spring.DampingRatioNoBouncy,
  stiffness = Spring.StiffnessMediumLow,
  visibilityThreshold = IntOffset.VisibilityThreshold,
)

@Composable
fun KhataVaaniApp(
  viewModel: ShellViewModel = hiltViewModel(),
) {
  val state by viewModel.state.collectAsStateWithLifecycle()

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
      val appNavController = rememberNavController()
      val shopTitle = state.preferences.shopName?.takeIf { it.isNotBlank() } ?: "Khata Vaani"

      NavHost(
        navController = appNavController,
        startDestination = AppDest.Main,
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background),
        enterTransition = {
          slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = screenTransitionSpec,
          )
        },
        exitTransition = {
          @Suppress("MemberExtensionConflict")
          ExitTransition.KeepUntilTransitionsFinished
        },
        popEnterTransition = {
          EnterTransition.None
        },
        popExitTransition = {
          slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = screenTransitionSpec,
          )
        },
      ) {
        composable<AppDest.Main> {
          MainNavigation(
            appNavController = appNavController,
            shopTitle = shopTitle,
          )
        }
        composable<AppDest.PartyDetail> { backStackEntry ->
          val args = backStackEntry.toRoute<AppDest.PartyDetail>()
          PartyDetailScreen(
            partyId = args.partyId,
            partyType = args.partyType,
            onBack = { appNavController.popBackStack() },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainNavigation(
  appNavController: NavController,
  shopTitle: String,
  voiceViewModel: VoiceViewModel = hiltViewModel(),
) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val voiceState by voiceViewModel.state.collectAsStateWithLifecycle()
  val customers by voiceViewModel.customersFlow.collectAsStateWithLifecycle(emptyList())
  val suppliers by voiceViewModel.suppliersFlow.collectAsStateWithLifecycle(emptyList())
  var localVoiceToast by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(voiceViewModel) {
    voiceViewModel.effects.collect { effect ->
      when (effect) {
        is VoiceEffect.NavigateToParty -> {
          appNavController.navigate(AppDest.PartyDetail(effect.partyId, effect.partyType))
        }
      }
    }
  }

  val items = listOf(
    BottomNavItem("Ledger", Lucide.BookOpen, MainDest.Ledger),
    BottomNavItem("History", Lucide.History, MainDest.History),
    BottomNavItem("Preferences", Lucide.Settings2, MainDest.Settings),
  )

  val activeVoiceToast = localVoiceToast
    ?: voiceState.error?.toUserMessage()
    ?: voiceState.serverMessage
    ?: voiceState.toastMessage
  val isVoiceError = localVoiceToast != null ||
    voiceState.error != null ||
    voiceState.serverMessage != null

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
              text = shopTitle,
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
        items.forEach { item ->
          val isSelected =
            currentDestination?.hierarchy?.any { it.hasRoute(item.destination::class) } == true
          NavigationBarItem(
            selected = isSelected,
            onClick = {
              navController.navigate(item.destination) {
                popUpTo(navController.graph.findStartDestination().id) {
                  saveState = true
                }
                launchSingleTop = true
                restoreState = true
              }
            },
            icon = { Icon(item.icon, contentDescription = item.title) },
            label = { Text(item.title, style = MaterialTheme.typography.labelLarge) },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = MaterialTheme.colorScheme.primary,
              selectedTextColor = MaterialTheme.colorScheme.primary,
              indicatorColor = MaterialTheme.colorScheme.primaryContainer,
              unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
              unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
          )
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      NavHost(
        navController = navController,
        startDestination = MainDest.Ledger,
        enterTransition = tabEnterTransition,
        exitTransition = tabExitTransition,
        popEnterTransition = tabEnterTransition,
        popExitTransition = tabExitTransition,
      ) {
        composable<MainDest.Ledger> {
          LedgerScreen(
            onPartyClick = { party ->
              appNavController.navigate(AppDest.PartyDetail(party.id, party.type))
            },
          )
        }
        composable<MainDest.History> {
          HistoryScreen(
            onPartyClick = { id, type ->
              appNavController.navigate(AppDest.PartyDetail(id, type))
            },
          )
        }
        composable<MainDest.Settings> {
          SettingsScreen()
        }
      }

      FloatingVoiceButton(
        isProcessing = voiceState.isProcessing,
        hasError = voiceState.error != null || voiceState.serverMessage != null,
        onAudioCaptured = { bytes, mimeType, durationSeconds ->
          voiceViewModel.onIntent(
            VoiceIntent.SubmitAudio(
              bytes = bytes,
              mimeType = mimeType,
              durationSeconds = durationSeconds,
            ),
          )
        },
        onPermissionDenied = {
          localVoiceToast = "Microphone permission is required to record voice entries."
        },
        onRecorderError = { msg -> localVoiceToast = msg },
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(16.dp),
      )

      TopToastHost(
        message = activeVoiceToast,
        isError = isVoiceError,
        onDismiss = {
          localVoiceToast = null
          if (voiceState.error != null || voiceState.serverMessage != null) {
            voiceViewModel.onIntent(VoiceIntent.DismissError)
          } else {
            voiceViewModel.onIntent(VoiceIntent.DismissToast)
          }
        },
      )
    }
  }

  if (voiceState.parseResult != null) {
    VoiceReviewDialog(
      state = voiceState,
      customers = customers,
      suppliers = suppliers,
      onConfirmSingle = { id, type, direction, rawAmount, note ->
        voiceViewModel.onIntent(
          VoiceIntent.ConfirmSingleTransaction(id, type, direction, rawAmount, note),
        )
      },
      onConfirmBatch = { items ->
        voiceViewModel.onIntent(VoiceIntent.ConfirmBatchTransactions(items))
      },
      onConfirmCreateParty = { type, name, phone, rawAliases ->
        voiceViewModel.onIntent(VoiceIntent.ConfirmCreateParty(type, name, phone, rawAliases))
      },
      onUploadPartyPhoto = { bytes, filename, mimeType ->
        voiceViewModel.onIntent(VoiceIntent.UploadPartyPhoto(bytes, filename, mimeType))
      },
      onClearPartyPhoto = { voiceViewModel.onIntent(VoiceIntent.ClearPartyPhoto) },
      onOpenParty = { id, type ->
        appNavController.navigate(AppDest.PartyDetail(id, type))
      },
      onDismiss = { voiceViewModel.onIntent(VoiceIntent.DismissReview) },
    )
  }
}

private fun NavDestination?.getMainTabIndex(): Int {
  if (this == null) return -1
  return when {
    hierarchy.any { it.hasRoute(MainDest.Ledger::class) } -> 0
    hierarchy.any { it.hasRoute(MainDest.History::class) } -> 1
    hierarchy.any { it.hasRoute(MainDest.Settings::class) } -> 2
    else -> -1
  }
}

private val tabEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition =
  {
    val initialIndex = initialState.destination.getMainTabIndex()
    val targetIndex = targetState.destination.getMainTabIndex()
    if (initialIndex != -1 && targetIndex != -1 && initialIndex != targetIndex) {
      val direction = if (targetIndex > initialIndex) {
        AnimatedContentTransitionScope.SlideDirection.Start
      } else {
        AnimatedContentTransitionScope.SlideDirection.End
      }
      slideIntoContainer(
        towards = direction,
        animationSpec = tabTransitionSpec,
      )
    } else {
      EnterTransition.None
    }
  }

private val tabExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition =
  {
    val initialIndex = initialState.destination.getMainTabIndex()
    val targetIndex = targetState.destination.getMainTabIndex()
    if (initialIndex != -1 && targetIndex != -1 && initialIndex != targetIndex) {
      val direction = if (targetIndex > initialIndex) {
        AnimatedContentTransitionScope.SlideDirection.Start
      } else {
        AnimatedContentTransitionScope.SlideDirection.End
      }
      slideOutOfContainer(
        towards = direction,
        animationSpec = tabTransitionSpec,
      )
    } else {
      ExitTransition.None
    }
  }
