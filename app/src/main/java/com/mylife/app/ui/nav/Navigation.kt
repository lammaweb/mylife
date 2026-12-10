package com.mylife.app.ui.nav

import androidx.compose.animation.*
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.*
import com.mylife.app.emergency.EmergencyScreen
import com.mylife.app.t
import com.mylife.app.ui.LocalSession
import com.mylife.app.ui.screens.*
import com.mylife.app.ui.theme.*
import androidx.compose.animation.core.tween

enum class Screen(val route: String, val ar: String, val en: String, val icon: ImageVector, val bottom: Boolean) {
    Home("home", "الرئيسية", "Home", Icons.Filled.Home, true),
    Notes("notes", "الملاحظات", "Notes", Icons.Filled.EditNote, true),
    Tasks("tasks", "المهام", "Tasks", Icons.Filled.CheckCircle, true),
    Work("work", "العمل", "Work", Icons.Filled.Schedule, true),
    Finance("finance", "المالية", "Money", Icons.Filled.AccountBalanceWallet, true),
    Heart("heart", "القلب", "Heart", Icons.Filled.Favorite, true),
    Settings("settings", "الإعدادات", "Settings", Icons.Filled.Settings, false),
    Emergency("emergency", "الطوارئ", "Emergency", Icons.Filled.Warning, false)
}

@Composable
fun MyLifeRoot() {
    val nav = rememberNavController()
    val session = LocalSession.current
    val current = nav.currentBackStackEntryAsState().value?.destination?.route
    fun go(s: Screen) = nav.navigate(s.route) {
        if (s.bottom) popUpTo(Screen.Home.route)
        launchSingleTop = true
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (Screen.entries.firstOrNull { it.route == current }?.bottom == true) {
                NavigationBar(containerColor = NavBg) {
                    Screen.entries.filter { it.bottom && (it == Screen.Home || session.on(it.route)) }.forEach { s ->
                        NavigationBarItem(
                            selected = current == s.route, onClick = { go(s) },
                            icon = { Icon(s.icon, t(s.ar, s.en)) }, label = { Text(t(s.ar, s.en)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = SkyBlueDark, selectedTextColor = Lime, indicatorColor = Lime,
                                unselectedIconColor = Color(0xFF9A9C8E), unselectedTextColor = Color(0xFF9A9C8E))
                        )
                    }
                }
            }
        }
    ) { pad ->
        NavHost(nav, Screen.Home.route, Modifier.padding(pad),
            enterTransition = { fadeIn(tween(350)) + slideInVertically(tween(350)) { it / 14 } }, exitTransition = { fadeOut(tween(200)) }) {
            composable(Screen.Home.route) { HomeScreen { go(it) } }
            composable(Screen.Notes.route) { NotesScreen() }
            composable(Screen.Tasks.route) { TasksScreen() }
            composable(Screen.Work.route) { WorkScreen() }
            composable(Screen.Finance.route) { FinanceScreen() }
            composable(Screen.Heart.route) { HeartScreen() }
            composable(Screen.Settings.route) { SettingsScreen({ nav.popBackStack() }, { go(Screen.Emergency) }) }
            composable(Screen.Emergency.route) { EmergencyScreen(editable = true) { nav.popBackStack() } }
        }
    }
}
