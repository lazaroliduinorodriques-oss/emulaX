package com.emulax.app.ui.launcher

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.emulax.app.domain.Game
import com.emulax.app.ui.theme.EX
import com.emulax.app.ui.theme.toColor

@Composable
fun LauncherScreen(vm: LauncherViewModel, onDetails: (String) -> Unit, onPlay: (String) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val stats by rememberSystemStats()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri -> uri?.let(vm::addFolder) }
    val selected = ui.games.firstOrNull { it.id == ui.selectedId }
    val accent by animateColorAsState(selected?.profile?.accent?.toColor() ?: EX.Accent, tween(500), label = "accent")

    Box(
        Modifier.fillMaxSize().background(EX.Bg)
            .drawBehind { drawRect(Brush.radialGradient(listOf(accent.copy(.30f), Color.Transparent), Offset(size.width * .25f, 0f), size.width * .7f)) }
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 16.dp)) {
            StatusBar(stats, ui.device?.let { "${it.socLabel} • ${it.ramGb} GB • ${it.tier.name}" } ?: "…")
            Spacer(Modifier.height(18.dp))

            selected?.let { g ->
                Text(g.profile.genre.ifBlank { "Jogo Windows" }.uppercase(), color = accent, fontSize = 11.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
                Text(g.profile.title, color = EX.Text, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (g.installed) "Perfil automático: ${ui.device?.tier?.name ?: "-"}" else "Demonstração — adicione a pasta do jogo para jogar de verdade",
                    color = EX.Muted, fontSize = 13.sp,
                )
            }
            Spacer(Modifier.weight(1f))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(vertical = 14.dp)) {
                items(ui.games, key = { it.id }) { g -> GameCard(g, g.id == ui.selectedId) { if (g.id == ui.selectedId) onDetails(g.id) else vm.select(g.id) } }
                item {
                    Box(
                        Modifier.size(140.dp, 196.dp).clip(RoundedCornerShape(20.dp)).background(EX.Surface)
                            .border(1.dp, EX.Border, RoundedCornerShape(20.dp)).clickable { picker.launch(null) },
                        contentAlignment = Alignment.Center,
                    ) { Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Add, null, tint = accent, modifier = Modifier.size(34.dp))
                        Text("Adicionar jogo", color = EX.Muted, fontSize = 12.sp)
                    } }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PlayButton(accent, enabled = selected != null) { selected?.let { onPlay(it.id) } }
                OutlinedButton({ selected?.let { onDetails(it.id) } }, enabled = selected != null) { Text("Detalhes", color = EX.Text) }
            }
        }
    }
}

@Composable
private fun StatusBar(s: SystemStats, device: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("EMULAX", color = EX.Text, fontWeight = FontWeight.Black, fontSize = 18.sp, letterSpacing = 4.sp)
        Spacer(Modifier.weight(1f))
        Pill("UI ${s.uiFps} FPS", EX.Ok)
        Pill("%.1f°C".format(s.tempC), if (s.tempC > 42) EX.Hot else if (s.tempC > 38) EX.Warn else EX.Muted)
        Pill("${if (s.charging) "⚡" else "🔋"} ${s.battery}%", if (s.battery < 20 && !s.charging) EX.Hot else EX.Muted)
        Pill(device, EX.Accent2)
    }
}

@Composable
fun Pill(text: String, color: Color) {
    Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(color.copy(.14f)).border(1.dp, color.copy(.35f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp))
}

@Composable
private fun GameCard(game: Game, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1.08f else .94f, spring(dampingRatio = .6f, stiffness = Spring.StiffnessMediumLow), label = "card")
    val accent = game.profile.accent.toColor()
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier.size(140.dp, 196.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(shape)
            .background(Brush.linearGradient(listOf(accent.copy(.85f), EX.Accent2.copy(.55f), EX.Bg)))
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else EX.Border, shape).clickable(onClick = onClick)
    ) {
        game.profile.coverUrl?.let { AsyncImage(it, game.profile.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(.8f)), startY = 200f)))
        Text(game.profile.title.take(2).uppercase(), color = Color.White.copy(.25f), fontSize = 54.sp, fontWeight = FontWeight.Black, modifier = Modifier.align(Alignment.Center))
        Text(game.profile.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp))
    }
}

@Composable
fun PlayButton(accent: Color, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.height(54.dp).clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(accent, EX.Accent2)).let { if (enabled) it else Brush.linearGradient(listOf(EX.Surface2, EX.Surface2)) })
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 30.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Default.PlayArrow, null, tint = Color.Black)
        Text("JOGAR", color = Color.Black, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
    }
}
