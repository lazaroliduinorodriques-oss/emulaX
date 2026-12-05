package com.emulax.app.engine

import android.content.Context
import android.util.Log
import com.emulax.app.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import java.io.File

/** Tudo que o motor nativo precisa, já resolvido pelo perfil + hardware. A UI nunca monta env vars. */
data class LaunchPlan(
    val gameTitle: String,
    val exePath: String,
    val tierName: String,
    val driver: String,
    val resolution: String,
    val fpsLimit: Int,
    val env: Map<String, String>,
    val notes: String,
)

object LaunchPlanner {
    fun plan(profile: GameProfile, device: DeviceInfo, exePath: String): LaunchPlan {
        val wanted = device.tier.name.lowercase()
        val name = listOf(wanted, "mid", "low", "high").firstOrNull { it in profile.tiers } ?: wanted
        val t = profile.tiers[name] ?: PerfTier()
        val driver = if (device.isQualcomm) t.driver else t.fallbackDriver
        val env = buildMap {
            putAll(t.wineEnv); putAll(t.box64); putAll(t.dxvk)
            put("DXVK_FRAME_RATE", t.fpsLimit.toString())
            put("EMULAX_GPU_DRIVER", driver)
        }
        return LaunchPlan(profile.title, exePath, name, driver, t.resolution, t.fpsLimit, env, t.notes)
    }
}

sealed interface EngineEvent {
    data class Progress(val message: String, val fraction: Float) : EngineEvent
    data object Running : EngineEvent
    data class Stopped(val exitCode: Int) : EngineEvent
    data class Error(val message: String) : EngineEvent
}

/** Fronteira entre a UI (Kotlin/Compose) e o mundo nativo (Wine/Box64/container). */
interface EmulationEngine {
    fun start(plan: LaunchPlan): Flow<EngineEvent>
    fun stop()
}

/** Motor simulado: permite testar toda a UI/HUD sem o rootfs. */
class StubEngine : EmulationEngine {
    override fun start(plan: LaunchPlan): Flow<EngineEvent> = flow {
        val steps = listOf("Preparando container", "Aplicando perfil ${plan.tierName.uppercase()}",
            "Carregando driver ${plan.driver}", "Iniciando Box64 + Wine", "Abrindo ${plan.gameTitle}")
        steps.forEachIndexed { i, s -> emit(EngineEvent.Progress(s, (i + 1f) / steps.size)); delay(450) }
        emit(EngineEvent.Running)
    }
    override fun stop() = Unit
}

/**
 * ESQUELETO do motor real (estilo Winlator). Requer rootfs (imagefs) extraído em filesDir,
 * binário do Box64 empacotado em jniLibs e um servidor gráfico/áudio (XServer + driver Vulkan).
 * Não é executável como está: mostra onde o plano de lançamento entra no processo nativo.
 */
class Box64Engine(private val context: Context, private val rootfs: File) : EmulationEngine {
    @Volatile private var process: Process? = null

    override fun start(plan: LaunchPlan): Flow<EngineEvent> = callbackFlow {
        trySend(EngineEvent.Progress("Iniciando Box64", 0.6f))
        val box64 = File(context.applicationInfo.nativeLibraryDir, "libbox64.so").path
        val cmd = listOf(box64, "wine", "explorer", "/desktop=shell,${plan.resolution}", plan.exePath)
        val pb = ProcessBuilder(cmd).directory(rootfs).redirectErrorStream(true)
        pb.environment().putAll(plan.env)
        val p = runCatching { pb.start() }.getOrElse { trySend(EngineEvent.Error(it.message ?: "falha")); close(); return@callbackFlow }
        process = p
        trySend(EngineEvent.Running)
        launch(Dispatchers.IO) {
            p.inputStream.bufferedReader().forEachLine { Log.d("EmulaX/Box64", it) }
            trySend(EngineEvent.Stopped(p.waitFor())); close()
        }
        awaitClose { p.destroy() }
    }
    override fun stop() { process?.destroy() }
}
