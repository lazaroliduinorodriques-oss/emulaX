package com.emulax.app.hud

import androidx.compose.runtime.*
import com.emulax.app.domain.*

/** Estado observável do HUD: modo atual, modo edição e ajustes do usuário (por modo/elemento). */
class HudState(val layout: HudLayoutFile, saved: HudOverrides) {
    var currentModeId by mutableStateOf(
        layout.defaultMode.takeIf { id -> layout.modes.any { it.id == id } } ?: layout.modes.first().id
    )
    var editMode by mutableStateOf(false)
    var selectedKey by mutableStateOf<String?>(null)
    var globalOpacity by mutableFloatStateOf(saved.globalOpacity ?: layout.globalOpacity)
    private val overrides = mutableStateMapOf<String, ElementOverride>().apply { putAll(saved.elements) }

    fun key(modeId: String, elId: String) = "$modeId/$elId"

    private fun base(key: String): ElementOverride? {
        val (m, e) = key.split("/", limit = 2).takeIf { it.size == 2 } ?: return null
        val el = layout.modes.firstOrNull { it.id == m }?.elements?.firstOrNull { it.id == e } ?: return null
        return ElementOverride(el.x, el.y, el.size, el.opacity)
    }

    fun resolve(modeId: String, el: HudElement): ElementOverride =
        overrides[key(modeId, el.id)] ?: ElementOverride(el.x, el.y, el.size, el.opacity)

    fun selectedValues(): ElementOverride? = selectedKey?.let { overrides[it] ?: base(it) }

    fun edit(key: String, f: (ElementOverride) -> ElementOverride) {
        val cur = overrides[key] ?: base(key) ?: return
        overrides[key] = f(cur)
    }

    fun move(modeId: String, el: HudElement, dx: Float, dy: Float) =
        edit(key(modeId, el.id)) { it.copy(x = (it.x + dx).coerceIn(0.02f, 0.98f), y = (it.y + dy).coerceIn(0.04f, 0.96f)) }

    fun switchMode(id: String?) {
        if (id != null && layout.modes.any { it.id == id } && id != currentModeId) {
            currentModeId = id; selectedKey = null
        }
    }

    fun resetCurrentMode() {
        overrides.keys.filter { it.startsWith("$currentModeId/") }.forEach { overrides.remove(it) }
        selectedKey = null
    }

    fun toOverrides() = HudOverrides(globalOpacity, overrides.toMap())
}
