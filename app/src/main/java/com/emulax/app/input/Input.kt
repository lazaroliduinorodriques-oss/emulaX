package com.emulax.app.input

import com.emulax.app.domain.Binding

/**
 * Destino dos toques do HUD. Em produção, implementar enviando eventos ao XServer do container
 * (XTest / evdev virtual) ou a um gamepad virtual XInput.
 *  - button: tecla/botão de mouse/botão de gamepad pressionado ou solto
 *  - axis:   eixo analógico normalizado (-1..1) OU delta de mouse (kind = mouse_look)
 */
interface InputSink {
    fun button(b: Binding, pressed: Boolean)
    fun axis(b: Binding, x: Float, y: Float)
}

class DebugInputSink(private val onEvent: (String) -> Unit) : InputSink {
    override fun button(b: Binding, pressed: Boolean) =
        onEvent("${b.kind}:${b.code} ${if (pressed) "▼" else "▲"}")
    override fun axis(b: Binding, x: Float, y: Float) =
        onEvent("${b.kind} (%.2f, %.2f)".format(x, y))
}

/** Converte analógico em teclas direcionais (WASD) com zona morta. */
class AxisToKeys(private val keys: List<String>, private val dead: Float, private val emit: (String, Boolean) -> Unit) {
    private val down = BooleanArray(4)
    fun update(x: Float, y: Float) {
        set(0, -y > dead); set(1, y > dead); set(2, x < -dead); set(3, x > dead)
    }
    private fun set(i: Int, on: Boolean) {
        val k = keys.getOrNull(i).orEmpty()
        if (k.isBlank() || down[i] == on) return
        down[i] = on; emit(k, on)
    }
}
