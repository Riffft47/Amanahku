package com.harian.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.harian.app.presentation.activity.ActivityScreen
import com.harian.app.presentation.alarm.AlarmScreen
import com.harian.app.presentation.finance.FinanceScreen
import com.harian.app.presentation.home.HomeScreen
import com.harian.app.presentation.more.MoreScreen
import com.harian.app.presentation.music.MusicScreen
import com.harian.app.presentation.notes.NotesScreen
import com.harian.app.presentation.onboarding.OnboardingScreen
import com.harian.app.presentation.prayer.PrayerScreen
import com.harian.app.presentation.settings.SettingsScreen
import com.harian.app.presentation.splash.SplashScreen

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val ACTIVITY = "activity"
    const val FINANCE = "finance"
    const val MUSIC = "music"
    const val MORE = "more"
    const val ALARM = "alarm"
    const val PRAYER = "prayer"
    const val NOTES = "notes"
    const val SETTINGS = "settings"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab(Routes.HOME, "Beranda", Icons.Filled.Home),
    Tab(Routes.ACTIVITY, "Kegiatan", Icons.Filled.TaskAlt),
    Tab(Routes.FINANCE, "Keuangan", Icons.Filled.Paid),
    Tab(Routes.MUSIC, "Musik", Icons.Filled.MusicNote),
    Tab(Routes.MORE, "Lainnya", Icons.Filled.MoreHoriz)
)

@Composable
fun HarianNavGraph(
    navController: NavHostController = rememberNavController(),
    startDestination: String = Routes.SPLASH,
    deepLink: String? = null
) {
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = currentRoute in TABS.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TABS.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(onFinished = { route ->
                    val target = when (deepLink) {
                        "alarm" -> Routes.ALARM
                        "activity" -> Routes.ACTIVITY
                        "prayer" -> Routes.PRAYER
                        "notes" -> Routes.NOTES
                        "finance" -> Routes.FINANCE
                        "music" -> Routes.MUSIC
                        "settings" -> Routes.SETTINGS
                        else -> route
                    }
                    navController.navigate(target) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                })
            }
            composable(Routes.ONBOARDING) {
                OnboardingScreen(onFinished = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                })
            }
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenActivity = { navController.navigate(Routes.ACTIVITY) },
                    onOpenFinance = { navController.navigate(Routes.FINANCE) },
                    onOpenMusic = { navController.navigate(Routes.MUSIC) },
                    onOpenAlarm = { navController.navigate(Routes.ALARM) },
                    onOpenPrayer = { navController.navigate(Routes.PRAYER) },
                    onOpenNotes = { navController.navigate(Routes.NOTES) }
                )
            }
            composable(Routes.ACTIVITY) { ActivityScreen() }
            composable(Routes.FINANCE) { FinanceScreen() }
            composable(Routes.MUSIC) { MusicScreen() }
            composable(Routes.MORE) {
                MoreScreen(
                    onOpenAlarm = { navController.navigate(Routes.ALARM) },
                    onOpenPrayer = { navController.navigate(Routes.PRAYER) },
                    onOpenNotes = { navController.navigate(Routes.NOTES) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                )
            }
            composable(Routes.ALARM) { AlarmScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.PRAYER) { PrayerScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.NOTES) { NotesScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.SETTINGS) { SettingsScreen(onBack = { navController.popBackStack() }) }
        }
    }
}
