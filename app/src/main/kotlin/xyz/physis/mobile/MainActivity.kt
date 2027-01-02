package xyz.physis.mobile

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import xyz.physis.mobile.ui.screens.*
import androidx.navigation.NavType
import xyz.physis.mobile.ui.theme.PhysisMobileTheme

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIncomingIntent(intent)

        // Collect feedback toasts
        lifecycleScope.launch {
            vm.feedback.collectLatest { msg ->
                Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
            }
        }

        setContent {
            PhysisMobileTheme {
                PhysisApp(vm = vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND) {
            when {
                intent.type == "text/plain" -> {
                    val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
                    vm.handleSharedText(text)
                }
                intent.type?.startsWith("image/") == true -> {
                    // For now, capture the URI as a text observation
                    val uri = intent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM)
                    uri?.let { vm.handleSharedText("Image shared: $it") }
                }
            }
        }
    }
}

sealed class Screen(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Work     : Screen("work",      "Work",    Icons.Default.Work)
    object Home     : Screen("home",      "Home",    Icons.Default.Home)
    object Field    : Screen("field",     "Field",   Icons.Default.Hub)
    object World    : Screen("world",     "World",   Icons.Default.AccountTree)
    object Memory   : Screen("memory",    "Memory",  Icons.Default.History)
    object Agents   : Screen("agents",    "Agents",  Icons.Default.SmartToy)
    object Delta    : Screen("delta",     "Delta",   Icons.Default.ChangeCircle)
    object Lens     : Screen("lens",      "Lens",    Icons.Default.CameraAlt)
    object Atlas    : Screen("atlas",     "Atlas",   Icons.Default.Public)
    object Inbox    : Screen("inbox",     "Inbox",   Icons.Default.Inbox)
    object Studio   : Screen("studio",    "Studio",  Icons.Default.AutoAwesome)
    object Settings : Screen("settings",  "Settings",Icons.Default.Settings)
    object Inspector: Screen("inspector/{nodeId}", "Inspector", Icons.Default.OpenInFull)
}

@Composable
fun PhysisApp(vm: MainViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    BackHandler(enabled = navController.previousBackStackEntry != null) {
        navController.popBackStack()
    }
    val currentDestination = navBackStackEntry?.destination
    val uiProfile by vm.uiProfile.collectAsState()
    val onboarded by vm.onboardedFlow.collectAsState(initial = false)

    if (!onboarded) {
        OnboardingScreen(vm = vm, onComplete = {})
        return
    }

    // Simple profile gets its own full-screen experience
    if (uiProfile == xyz.physis.mobile.model.UiProfile.SIMPLE) {
        SimpleScreen(
            vm = vm,
            onSwitchProfile = { vm.setUiProfile(xyz.physis.mobile.model.UiProfile.EVERYDAY) }
        )
        return
    }

    val screens = when (uiProfile) {
        xyz.physis.mobile.model.UiProfile.EVERYDAY ->
            listOf(Screen.Work, Screen.Home, Screen.Memory, Screen.Agents, Screen.Settings)
        else -> // EXPERT
            listOf(Screen.Work, Screen.Home, Screen.Field, Screen.World, Screen.Memory, Screen.Agents, Screen.Delta, Screen.Lens, Screen.Atlas, Screen.Studio, Screen.Inbox, Screen.Settings)
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = androidx.compose.ui.graphics.Color(0xFF14141E),
                tonalElevation = 0.dp
            ) {
                screens.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.label) },
                        label = { Text(screen.label) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = xyz.physis.mobile.ui.theme.PhysisViolet,
                            selectedTextColor = xyz.physis.mobile.ui.theme.PhysisViolet,
                            unselectedIconColor = xyz.physis.mobile.ui.theme.PhysisTextDim,
                            unselectedTextColor = xyz.physis.mobile.ui.theme.PhysisTextDim,
                            indicatorColor = xyz.physis.mobile.ui.theme.PhysisSurface2
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())) {
        xyz.physis.mobile.ui.components.CarryTray(vm)
        NavHost(
            navController = navController,
            startDestination = Screen.Work.route,
            modifier = Modifier.weight(1f)
        ) {
            composable(Screen.Home.route)     { HomeScreen(vm) { navController.navigate(it.route) } }
            composable(Screen.Field.route)    { FieldScreen(vm) }
            composable(Screen.World.route)    { WorldScreen(vm, navController) }
            composable(Screen.Memory.route)   { MemoryScreen(vm) }
            composable(Screen.Agents.route)   { AgentsScreen(vm) }
            composable(Screen.Delta.route)    { DeltaScreen(vm) }
            composable(Screen.Lens.route)     { LensScreen(vm) }
            composable(Screen.Atlas.route)    { AtlasScreen(vm) }
            composable(Screen.Inbox.route)    { InboxScreen(vm) }
            composable(Screen.Studio.route)   { StudioScreen(vm) }
            composable(Screen.Settings.route) { SettingsScreen(vm) }
            composable(
                route = "inspector/{nodeId}",
                arguments = listOf(androidx.navigation.navArgument("nodeId") {
                    type = androidx.navigation.NavType.StringType
                })
            ) { backStack ->
                val nodeId = backStack.arguments?.getString("nodeId")
                InspectorScreen(
                    nodeId = nodeId,
                    vm = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }
        }
    }
}
