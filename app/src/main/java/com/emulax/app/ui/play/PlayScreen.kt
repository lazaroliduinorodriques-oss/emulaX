package com.emulax.app.ui.play

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emulax.app.data.HudRepository
import com.emulax.app.engine.*
import com.emulax.app.hud.HudState
import com.emulax.app.hud.VirtualHud
import com.emulax.app.input.DebugInputSink
import com.emulax.app.ui.launcher.LauncherViewModel
import com.emulax.app.ui.theme.EX
import kotlinx.coroutines.launch

/**
 * Tela de jogo. A superfície do jogo (SurfaceView do XServer/Vulkan) vai na camada de baixo;
 * o VirtualHud é desenhado por cima. Aqui há um placeholder + StubEngine para testar tudo sem rootfs.
 */
@Composable
fun PlayScreen(vm: LauncherViewModel, gameId: String, startInEdit: Boolean, onExit: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val game = ui.games.firstOrNull { it.id == gameId }
    val device = ui.device
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { HudRepository(ctx) }
    val engine = remember<EmulationEngine> { StubEngine() } // trocar por Box64Engine(ctx, rootfs)

    var hud by remember { mutableStateOf<HudState?>(null) }
    var status by remember { mutableStateOf<EngineEvent>(EngineEvent.Progress("Preparando…", 0f)) }
    var lastInput by remember { mutableStateOf("") }
    val sink = remember { DebugInputSink { lastInput = it } }

    LaunchedEffect(gameId, device) {
        if (game == null || device == null) return@LaunchedEffect
        val (layout, ov) = repo.load(game.profile.hudLayout)
        hud = HudState(layout, ov).also { it.editMode = startInEdit }
        engine.start(LaunchPlanner.plan(game.profile, device, game.exePath)).collect { status = it }
    }

    fun leave() {
        hud?.let { h -> scope.launch { repo.save(h.layout.gameId, h.toOverrides()) } }
        engine.stop(); onExit()
    }
    BackHandler { leave() }

    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF05070A), Color(0xFF111A24), Color(0xFF05070A))))) {
        Text("[ superfície do jogo ]", color = Color.White.copy(.12f), fontSize = 22.sp, modifier = Modifier.align(Alignment.Center))

        hud?.let { h ->
            VirtualHud(h, sink)
            if (!h.editMode) Text(lastInput, color = EX.Accent.copy(.8f), fontSize = 11.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp))
        }

        AnimatedVisibility(status !is EngineEvent.Running, Modifier.align(Alignment.Center)) {
            val p = status as? EngineEvent.Progress
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.background(Color(0xE60D1117)).padding(28.dp)) {
                Text(p?.message ?: (status as? EngineEvent.Error)?.message ?: "…", color = EX.Text, fontSize = 15.sp)
                LinearProgressIndicator(progress = { p?.fraction ?: 0f }, color = EX.Accent, modifier = Modifier.width(260.dp))
            }
        }
    }
}
