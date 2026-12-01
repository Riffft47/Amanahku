package com.harian.app.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
private fun HarianBottomBar(currentRoute: String?, onSelect: (String) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
            border = androidx.compose.foundation.BorderStroke(
                1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TABS.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val scale by animateFloatAsState(if (selected) 1f else 0.94f, label = "tabScale")
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(tab.route) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 30.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                tab.icon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(20.dp).scale(scale),
                                tint = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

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
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                HarianBottomBar(currentRoute = currentRoute) { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 18 } },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(200)) },
            popExitTransition = { fadeOut(tween(160)) + slideOutHorizontally(tween(220)) { it / 18 } }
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
                    navController.navigate(target) { popUpTo(Routes.SPLASH) { inclusive = true } }
                })
            }
            composable(Routes.ONBOARDING) {
                OnboardingScreen(onFinished = {
                    navController.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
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
