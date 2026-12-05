package com.emulax.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.emulax.app.ui.detail.DetailScreen
import com.emulax.app.ui.launcher.LauncherScreen
import com.emulax.app.ui.launcher.LauncherViewModel
import com.emulax.app.ui.play.PlayScreen
import com.emulax.app.ui.theme.EmulaxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Imersivo: console portátil não tem barras do sistema.
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        setContent { EmulaxTheme { EmulaxApp() } }
    }
}

@Composable
fun EmulaxApp() {
    val nav = rememberNavController()
    val vm: LauncherViewModel = viewModel()
    NavHost(nav, startDestination = "launcher") {
        composable("launcher") {
            LauncherScreen(vm, onDetails = { nav.navigate("detail/$it") }, onPlay = { nav.navigate("play/$it?edit=false") })
        }
        composable("detail/{id}", listOf(navArgument("id") { type = NavType.StringType })) { e ->
            val id = e.arguments!!.getString("id")!!
            DetailScreen(vm, id, onBack = { nav.popBackStack() }, onPlay = { edit -> nav.navigate("play/$id?edit=$edit") })
        }
        composable(
            "play/{id}?edit={edit}",
            listOf(navArgument("id") { type = NavType.StringType }, navArgument("edit") { type = NavType.BoolType; defaultValue = false }),
        ) { e ->
            PlayScreen(vm, e.arguments!!.getString("id")!!, e.arguments!!.getBoolean("edit"), onExit = { nav.popBackStack() })
        }
    }
}
