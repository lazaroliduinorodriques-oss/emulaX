package com.emulax.app.hud

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Efeito "glass": gradiente translúcido + borda neon sutil + brilho ao pressionar.
 * (Compose não desfoca o conteúdo atrás do componente; o vidro é simulado com gradiente/borda.)
 */
fun Modifier.glass(accent: Color, shape: Shape, pressed: Boolean = false): Modifier = this
    .drawBehind {
        if (pressed) drawCircle(
            Brush.radialGradient(listOf(accent.copy(alpha = .55f), Color.Transparent), radius = size.maxDimension * .75f)
        )
    }
    .clip(shape)
    .background(
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (pressed) .34f else .17f), Color.White.copy(alpha = if (pressed) .16f else .05f))
        )
    )
    .border(1.2.dp, Brush.linearGradient(listOf(accent.copy(.95f), Color.White.copy(.22f), accent.copy(.45f))), shape)

/** Botão de ação / gatilho com feedback visual, háptico, modo "segurar" ou "alternar" (toggle). */
@Composable
fun HudButton(
    label: String, width: Dp, height: Dp, accent: Color, shape: Shape,
    enabled: Boolean, toggle: Boolean, onPress: (Boolean) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    var latched by remember { mutableStateOf(false) }
    val cb by rememberUpdatedState(onPress)
    val haptic = LocalHapticFeedback.current
    val active = pressed || latched
    val scale by animateFloatAsState(if (active) .92f else 1f, spring(dampingRatio = .45f, stiffness = Spring.StiffnessMedium), label = "btn")
    // Se o botão sair da composição (troca de modo) com a tecla pressionada, solta a tecla.
    DisposableEffect(Unit) { onDispose { if (pressed || latched) cb(false) } }

    Box(
        Modifier
            .size(width, height)
            .scale(scale)
            .glass(accent, shape, active)
            .pointerInput(enabled, toggle) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (toggle) { latched = !latched; cb(latched); waitForUpOrCancellation() }
                    else { pressed = true; cb(true); waitForUpOrCancellation(); pressed = false; cb(false) }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.Bold,
            fontSize = (min(width.value, height.value * 1.5f) * .2f).coerceIn(9f, 20f).sp, maxLines = 1)
    }
}

/** Analógico virtual flutuante-visual: resposta imediata ao toque, multitouch-safe (cada nó tem seu ponteiro). */
@Composable
fun VirtualStick(size: Dp, accent: Color, enabled: Boolean, lock: String?, onChange: (Float, Float) -> Unit) {
    var knob by remember { mutableStateOf(Offset.Zero) } // normalizado -1..1
    var active by remember { mutableStateOf(false) }
    val cb by rememberUpdatedState(onChange)
    val haptic = LocalHapticFeedback.current
    val sizePx = with(LocalDensity.current) { size.toPx() }
    val maxR = sizePx / 2f * .62f
    val animKnob by animateOffsetAsState(knob, spring(stiffness = Spring.StiffnessHigh), label = "knob")
    DisposableEffect(Unit) { onDispose { if (active) cb(0f, 0f) } }

    fun update(pos: Offset) {
        var d = (pos - Offset(sizePx / 2, sizePx / 2)) / maxR
        if (lock == "horizontal") d = d.copy(y = 0f)
        if (lock == "vertical") d = d.copy(x = 0f)
        val len = sqrt(d.x * d.x + d.y * d.y)
        if (len > 1f) d /= len
        knob = d; cb(d.x, d.y)
    }

    Box(
        Modifier.size(size).glass(accent, CircleShape, active).pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                active = true; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); update(down.position)
                drag(down.id) { c -> update(c.position); c.consume() }
                active = false; knob = Offset.Zero; cb(0f, 0f)
            }
        }
    ) {
        Canvas(Modifier.matchParentSize()) {
            val c = center
            drawCircle(accent.copy(.18f), radius = maxR, center = c, style = Stroke(1.5.dp.toPx()))
            val k = c + Offset(animKnob.x * maxR, animKnob.y * maxR)
            val kr = size.minDimension * .17f
            drawCircle(Brush.radialGradient(listOf(accent.copy(.55f), Color.Transparent), k, kr * 2.2f), kr * 2.2f, k)
            drawCircle(Brush.verticalGradient(listOf(Color.White.copy(.85f), accent.copy(.55f)), k.y - kr, k.y + kr), kr, k)
        }
    }
}

/** Área de "mouse look": arrastar o dedo gera deltas de câmera. */
@Composable
fun HudLookArea(width: Dp, height: Dp, label: String, accent: Color, enabled: Boolean, onDelta: (Float, Float) -> Unit) {
    var active by remember { mutableStateOf(false) }
    val cb by rememberUpdatedState(onDelta)
    Box(
        Modifier.size(width, height).clip(RoundedCornerShape(24.dp))
            .background(accent.copy(alpha = if (active) .16f else .06f))
            .drawBehind {
                drawRoundRect(accent.copy(.45f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx()),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f))))
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    active = true
                    drag(down.id) { c -> val d = c.positionChange(); cb(d.x, d.y); c.consume() }
                    active = false
                }
            },
        contentAlignment = Alignment.Center,
    ) { Text(label, color = Color.White.copy(.5f), fontSize = 11.sp, letterSpacing = 2.sp) }
}
