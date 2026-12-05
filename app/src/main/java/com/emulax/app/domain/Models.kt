package com.emulax.app.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ===== Perfis de jogo (game_profiles.json) =====
@Serializable
data class ProfilesFile(val schemaVersion: Int = 1, val profiles: List<GameProfile> = emptyList())

@Serializable
data class GameProfile(
    val id: String,
    val title: String,
    val developer: String = "",
    val genre: String = "",
    val executables: List<String> = emptyList(),
    val folderHints: List<String> = emptyList(),
    val coverUrl: String? = null,
    val accent: String = "#00E5FF",
    val hudLayout: String,
    val tiers: Map<String, PerfTier> = emptyMap(),
)

/** Conjunto de variáveis aplicado conforme o poder do aparelho (low / mid / high). */
@Serializable
data class PerfTier(
    val resolution: String = "960x540",
    val fpsLimit: Int = 30,
    val driver: String = "turnip",
    val fallbackDriver: String = "vortek",
    val wineEnv: Map<String, String> = emptyMap(),
    val box64: Map<String, String> = emptyMap(),
    val dxvk: Map<String, String> = emptyMap(),
    val notes: String = "",
)

// ===== Layout de HUD (ex.: gta5_hud.json) =====
@Serializable
data class HudLayoutFile(
    val schemaVersion: Int = 1,
    val gameId: String,
    val defaultMode: String,
    val globalOpacity: Float = 0.85f,
    val modes: List<HudMode>,
)

@Serializable
data class HudMode(val id: String, val label: String, val accent: String? = null, val elements: List<HudElement>)

@Serializable
enum class ElementType {
    @SerialName("stick") STICK,
    @SerialName("button") BUTTON,
    @SerialName("trigger") TRIGGER,
    @SerialName("look_area") LOOK_AREA,
}

/** Posição (x,y) em fração da tela (0..1), centro do elemento. size/height em dp. */
@Serializable
data class HudElement(
    val id: String,
    val type: ElementType,
    val label: String = "",
    val x: Float,
    val y: Float,
    val size: Float = 64f,
    val height: Float? = null,
    val opacity: Float = 1f,
    val color: String? = null,
    val toggle: Boolean = false,
    val binding: Binding? = null,
    val switchModeOnPress: String? = null,
)

/**
 * kind: key | mouse | mouse_look | keys4 | mode_switch | gamepad_button
 * keys4: [cima, baixo, esquerda, direita] ("" = ignora)  |  lock: "horizontal" | "vertical"
 */
@Serializable
data class Binding(
    val kind: String,
    val code: String? = null,
    val keys: List<String> = listOf("", "", "", ""),
    val target: String? = null,
    val lock: String? = null,
    val deadzone: Float = 0.3f,
    val sensitivity: Float = 1f,
)

// ===== Personalização do usuário =====
@Serializable
data class ElementOverride(val x: Float, val y: Float, val size: Float, val opacity: Float)

@Serializable
data class HudOverrides(val globalOpacity: Float? = null, val elements: Map<String, ElementOverride> = emptyMap())

// ===== Aparelho / Biblioteca =====
enum class DeviceTier { LOW, MID, HIGH }

data class DeviceInfo(val tier: DeviceTier, val ramGb: Int, val socLabel: String, val isQualcomm: Boolean)

data class Game(val id: String, val profile: GameProfile, val exePath: String, val installed: Boolean = true)
