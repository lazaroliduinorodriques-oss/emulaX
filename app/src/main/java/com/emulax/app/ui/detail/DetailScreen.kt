package com.emulax.app.ui.detail

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emulax.app.data.HudRepository
import com.emulax.app.domain.HudLayoutFile
import com.emulax.app.engine.LaunchPlanner
import com.emulax.app.ui.launcher.LauncherViewModel
import com.emulax.app.ui.launcher.Pill
import com.emulax.app.ui.launcher.PlayButton
import com.emulax.app.ui.theme.EX
import com.emulax.app.ui.theme.toColor

@Composable
fun DetailScreen(vm: LauncherViewModel, gameId: String, onBack: () -> Unit, onPlay: (Boolean) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val game = ui.games.firstOrNull { it.id == gameId }
    val device = ui.device
    if (game == null || device == null) { Box(Modifier.fillMaxSize().background(EX.Bg)); return }

    val ctx = LocalContext.current
    var layout by remember { mutableStateOf<HudLayoutFile?>(null) }
    LaunchedEffect(game.profile.hudLayout) { layout = HudRepository(ctx).load(game.profile.hudLayout).first }
    val plan = remember(game, device) { LaunchPlanner.plan(game.profile, device, game.exePath) }
    val accent = game.profile.accent.toColor()

    Row(Modifier.fillMaxSize().background(EX.Bg).padding(28.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        // Esquerda: capa + ações
        Column(Modifier.width(230.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(.72f).clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(accent, EX.Accent2.copy(.6f), EX.Bg))),
                contentAlignment = Alignment.Center,
            ) { Text(game.profile.title.take(2).uppercase(), color = Color.White.copy(.3f), fontSize = 64.sp, fontWeight = FontWeight.Black) }
            PlayButton(accent, true) { onPlay(false) }
            OutlinedButton({ onPlay(true) }, Modifier.fillMaxWidth()) { Text("Editar controles", color = EX.Text) }
            TextButton(onBack) { Text("← Voltar", color = EX.Muted) }
        }

        // Direita: perfil aplicado + layout de controles
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(game.profile.title, color = EX.Text, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
            Text("${game.profile.developer} • ${game.profile.genre}", color = EX.Muted, fontSize = 13.sp)

            InfoCard("PERFIL DE DESEMPENHO — aplicado automaticamente") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Tier ${plan.tierName.uppercase()}", EX.Ok); Pill(plan.resolution, EX.Accent)
                    Pill("${plan.fpsLimit} FPS", EX.Warn); Pill("Driver ${plan.driver}", EX.Accent2)
                }
                if (plan.notes.isNotBlank()) Text(plan.notes, color = EX.Muted, fontSize = 12.sp)
                Text(plan.env.entries.sortedBy { it.key }.joinToString("\n") { "${it.key}=${it.value}" },
                    color = Color(0xFF9DB4C0), fontSize = 11.sp, fontFamily = FontFamily.Monospace, lineHeight = 15.sp)
            }

            InfoCard("LAYOUT DE CONTROLES") {
                val l = layout
                if (l == null) Text("Carregando…", color = EX.Muted) else {
                    Text("Modo inicial: ${l.modes.first { it.id == l.defaultMode }.label}", color = EX.Text, fontSize = 13.sp)
                    l.modes.forEach { m ->
                        val c = m.accent?.toColor() ?: EX.Accent
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pill(m.label, c)
                            Text("${m.elements.size} controles: " + m.elements.filter { it.label.isNotBlank() }.joinToString(" · ") { it.label },
                                color = EX.Muted, fontSize = 11.sp, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(EX.Surface)
            .border(1.dp, EX.Border, RoundedCornerShape(18.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, color = EX.Muted, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
        content()
    }
}
