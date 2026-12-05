package com.emulax.app.hud

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emulax.app.domain.*
import com.emulax.app.input.AxisToKeys
import com.emulax.app.input.InputSink
import kotlin.math.roundToInt

private fun String.toColor() = Color(android.graphics.Color.parseColor(this))

/**
 * Overlay completo do EmulaX: desenhe sobre a superfície do jogo.
 * Troca de modo (A Pé / Veículo) é instantânea: pelo seletor do topo, por um botão `mode_switch`
 * ou automaticamente via `switchModeOnPress` (ex.: apertar "ENTRAR" já muda para o layout de veículo).
 */
@Composable
fun VirtualHud(state: HudState, sink: InputSink, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val pw = with(LocalDensity.current) { maxWidth.toPx() }
        val ph = with(LocalDensity.current) { maxHeight.toPx() }

        if (state.editMode) Box(Modifier.fillMaxSize().background(Color.Black.copy(.35f)).drawBehind {
            val step = 40.dp.toPx()
            var x = 0f; while (x < size.width) { drawLine(Color.White.copy(.07f), Offset(x, 0f), Offset(x, size.height)); x += step }
            var y = 0f; while (y < size.height) { drawLine(Color.White.copy(.07f), Offset(0f, y), Offset(size.width, y)); y += step }
        })

        AnimatedContent(
            targetState = state.currentModeId,
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(110)) },
            label = "hudMode",
        ) { modeId ->
            val mode = state.layout.modes.first { it.id == modeId }
            Box(Modifier.fillMaxSize()) {
                // área de câmera primeiro, para ficar atrás dos botões
                mode.elements.sortedBy { if (it.type == ElementType.LOOK_AREA) 0 else 1 }.forEach { el ->
                    key(modeId, el.id) { HudElementHost(state, mode, el, sink, pw, ph) }
                }
            }
        }

        ModeBar(state, Modifier.align(Alignment.TopCenter).padding(top = 8.dp))
        AnimatedVisibility(
            state.editMode, Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
            enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
        ) { EditToolbar(state) }
    }
}

@Composable
private fun HudElementHost(state: HudState, mode: HudMode, el: HudElement, sink: InputSink, pw: Float, ph: Float) {
    val res = state.resolve(mode.id, el)
    val density = LocalDensity.current
    val wDp = res.size
    val hDp = when (el.type) {
        ElementType.TRIGGER -> res.size * .55f
        ElementType.LOOK_AREA -> (el.height ?: el.size) * res.size / el.size
        else -> res.size
    }
    val wPx = with(density) { wDp.dp.toPx() }
    val hPx = with(density) { hDp.dp.toPx() }
    val accent = (el.color ?: mode.accent)?.toColor() ?: Color(0xFF00E5FF)
    val editing = state.editMode
    val k = state.key(mode.id, el.id)
    val selected = editing && state.selectedKey == k
    val sinkNow by rememberUpdatedState(sink)
    val b = el.binding ?: Binding("none")

    Box(
        Modifier
            .offset { IntOffset((res.x * pw - wPx / 2).roundToInt(), (res.y * ph - hPx / 2).roundToInt()) }
            .size(wDp.dp, hDp.dp)
            .alpha((res.opacity * state.globalOpacity).coerceIn(.08f, 1f))
    ) {
        when (el.type) {
            ElementType.STICK -> {
                val mapper = remember(k) {
                    if (b.kind == "keys4") AxisToKeys(b.keys, b.deadzone) { code, down -> sinkNow.button(Binding("key", code), down) } else null
                }
                VirtualStick(wDp.dp, accent, !editing, b.lock) { x, y -> mapper?.update(x, y) ?: sinkNow.axis(b, x, y) }
            }
            ElementType.BUTTON, ElementType.TRIGGER -> HudButton(
                el.label, wDp.dp, hDp.dp, accent,
                if (el.type == ElementType.TRIGGER) RoundedCornerShape(14.dp) else CircleShape,
                enabled = !editing, toggle = el.toggle,
            ) { down ->
                if (b.kind == "mode_switch") { if (down) state.switchMode(b.target) }
                else {
                    sinkNow.button(b, down)
                    if (down) state.switchMode(el.switchModeOnPress)
                }
            }
            ElementType.LOOK_AREA -> HudLookArea(wDp.dp, hDp.dp, el.label, accent, !editing) { dx, dy ->
                sinkNow.axis(b, dx * b.sensitivity, dy * b.sensitivity)
            }
        }
        if (editing) Box(
            Modifier.matchParentSize()
                .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else accent.copy(.7f), RoundedCornerShape(16.dp))
                .background(Color.Black.copy(.001f))
                .pointerInput(k, pw, ph) {
                    detectDragGestures(onDragStart = { state.selectedKey = k }) { ch, d ->
                        ch.consume(); state.move(mode.id, el, d.x / pw, d.y / ph)
                    }
                }
                .pointerInput(k) { detectTapGestures { state.selectedKey = k } }
        )
    }
}

@Composable
private fun ModeBar(state: HudState, modifier: Modifier) {
    Row(
        modifier.glass(Color(0xFFB0BEC5), RoundedCornerShape(50)).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        state.layout.modes.forEach { m ->
            val sel = m.id == state.currentModeId
            val c = m.accent?.toColor() ?: Color.White
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(if (sel) c.copy(.38f) else Color.Transparent)
                    .clickable { state.switchMode(m.id) }.padding(horizontal = 14.dp, vertical = 6.dp)
            ) { Text(m.label, color = Color.White.copy(if (sel) 1f else .65f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
        }
        Box(Modifier.width(1.dp).height(18.dp).background(Color.White.copy(.25f)))
        Box(
            Modifier.clip(CircleShape).clickable { state.editMode = !state.editMode; state.selectedKey = null }.padding(7.dp)
        ) { Icon(if (state.editMode) Icons.Default.Check else Icons.Default.Edit, "Editar controles", tint = Color.White, modifier = Modifier.size(16.dp)) }
    }
}

@Composable
private fun EditToolbar(state: HudState) {
    val sel = state.selectedValues()
    Column(
        Modifier.width(460.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xE60D1117))
            .border(1.dp, Color.White.copy(.15f), RoundedCornerShape(20.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            if (sel == null) "Toque num botão para editar • arraste para mover" else "Elemento: ${state.selectedKey?.substringAfter('/')}",
            color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tamanho", Modifier.width(88.dp), color = Color.White.copy(.7f), fontSize = 11.sp)
            Slider(sel?.size ?: 64f, { v -> state.selectedKey?.let { k -> state.edit(k) { it.copy(size = v) } } },
                Modifier.weight(1f).height(28.dp), enabled = sel != null, valueRange = 36f..260f)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Opacidade", Modifier.width(88.dp), color = Color.White.copy(.7f), fontSize = 11.sp)
            Slider(sel?.opacity ?: 1f, { v -> state.selectedKey?.let { k -> state.edit(k) { it.copy(opacity = v) } } },
                Modifier.weight(1f).height(28.dp), enabled = sel != null, valueRange = .2f..1f)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Opac. global", Modifier.width(88.dp), color = Color.White.copy(.7f), fontSize = 11.sp)
            Slider(state.globalOpacity, { state.globalOpacity = it }, Modifier.weight(1f).height(28.dp), valueRange = .25f..1f)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            TextButton({ state.resetCurrentMode() }) { Text("Restaurar modo", color = Color(0xFFFFB020)) }
            TextButton({ state.editMode = false; state.selectedKey = null }) { Text("Concluir", color = Color(0xFF00E5FF)) }
        }
    }
}
