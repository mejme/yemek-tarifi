package com.mejme.yemektarifi.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mejme.yemektarifi.ui.assistant.AssistantScreen
import com.mejme.yemektarifi.ui.detail.DetailScreen
import com.mejme.yemektarifi.ui.home.HomeScreen
import com.mejme.yemektarifi.ui.pantry.PantryScreen
import com.mejme.yemektarifi.ui.settings.SettingsScreen

// =====================================================================
// EKRANLAR ARASI GEÇİŞ (navigasyon) ve ALT MENÜ
// =====================================================================

object Routes {
    const val HOME = "anasayfa"
    const val PANTRY = "elimde"
    const val SETTINGS = "ayarlar"
    const val ASSISTANT = "asistan?tarif={tarif}"
    const val DETAIL = "tarif/{id}"

    fun assistant(recipeId: String?) = if (recipeId == null) "asistan" else "asistan?tarif=$recipeId"
    fun detail(id: String) = "tarif/$id"
}

/** Alt menü sekmeleri */
private data class Tab(val route: String, val navigateTo: String, val emoji: String, val label: String)

private val tabs = listOf(
    Tab(Routes.HOME, Routes.HOME, "🏠", "Tarifler"),
    Tab(Routes.PANTRY, Routes.PANTRY, "🥕", "Elimde Ne Var"),
    Tab(Routes.ASSISTANT, Routes.assistant(null), "🤖", "Asistan"),
    Tab(Routes.SETTINGS, Routes.SETTINGS, "⚙️", "Ayarlar")
)

// Alt menünün görüneceği ekranlar (tarif detayı ve asistan tam ekran açılır)
private val bottomBarRoutes = setOf(Routes.HOME, Routes.PANTRY, Routes.SETTINGS)

@Composable
fun YemekNavHost() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val currentRoute = entry?.destination?.route

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),   // Kenar boşluklarını her ekran kendisi yönetir
        bottomBar = {
            if (currentRoute in bottomBarRoutes) {
                NavigationBar {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = currentRoute == t.route,
                            onClick = { nav.goTab(t.navigateTo) },
                            icon = { Text(t.emoji, fontSize = 22.sp) },
                            label = { Text(t.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.padding(padding)) {
            composable(Routes.HOME) {
                HomeScreen(onOpenRecipe = { nav.navigate(Routes.detail(it)) })
            }
            composable(Routes.PANTRY) {
                PantryScreen(onOpenRecipe = { nav.navigate(Routes.detail(it)) })
            }
            composable(Routes.SETTINGS) { SettingsScreen() }
            composable(
                Routes.DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { e ->
                DetailScreen(
                    recipeId = e.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onAskAssistant = { nav.navigate(Routes.assistant(it)) }
                )
            }
            composable(
                Routes.ASSISTANT,
                arguments = listOf(navArgument("tarif") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                })
            ) { e ->
                AssistantScreen(
                    recipeId = e.arguments?.getString("tarif"),
                    onBack = { if (!nav.popBackStack()) nav.goTab(Routes.HOME) },
                    onOpenSettings = { nav.goTab(Routes.SETTINGS) }
                )
            }
        }
    }
}

/** Alt menü geçişi: aynı sekme üst üste açılmasın, geri tuşu ana sayfaya dönsün */
private fun NavHostController.goTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
