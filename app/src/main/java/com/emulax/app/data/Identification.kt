package com.emulax.app.data

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.documentfile.provider.DocumentFile
import com.emulax.app.domain.*
import kotlin.math.roundToInt

/** Reconhece o jogo pelo nome do executável; usa o nome da pasta como reforço. */
class GameIdentifier(private val profiles: List<GameProfile>) {
    private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    fun identify(exeName: String, folderName: String?): GameProfile? {
        profiles.firstOrNull { p -> p.executables.any { it.equals(exeName, ignoreCase = true) } }?.let { return it }
        val folder = folderName?.let(::norm) ?: return null
        return profiles.firstOrNull { p -> p.folderHints.any { norm(it).let { h -> h.isNotEmpty() && folder.contains(h) } } }
    }
    fun generic(): GameProfile = profiles.first { it.id == "generic" }
}

object GameScanner {
    private val ignored = listOf("unins", "setup", "vcredist", "dxsetup", "crashhandler", "redist", "launcher_helper")

    /** Varre a pasta (até 3 níveis) via SAF. Se nada for reconhecido, usa o maior .exe como "genérico". */
    fun scan(ctx: Context, tree: Uri, identifier: GameIdentifier): List<Game> {
        val root = DocumentFile.fromTreeUri(ctx, tree) ?: return emptyList()
        val known = mutableListOf<Game>()
        var biggest: DocumentFile? = null
        fun walk(dir: DocumentFile, depth: Int) {
            for (f in dir.listFiles()) {
                val name = f.name ?: continue
                if (f.isDirectory) { if (depth < 3) walk(f, depth + 1); continue }
                if (!name.endsWith(".exe", true) || ignored.any { name.contains(it, true) }) continue
                val p = identifier.identify(name, dir.name ?: root.name)
                if (p != null) known += Game("${p.id}:${f.uri.hashCode()}", p, f.uri.toString())
                else if (biggest == null || f.length() > biggest!!.length()) biggest = f
            }
        }
        walk(root, 0)
        if (known.isNotEmpty()) return known.distinctBy { it.profile.id }
        return biggest?.let {
            val g = identifier.generic()
            listOf(Game("generic:${it.uri.hashCode()}", g.copy(title = it.name!!.removeSuffix(".exe")), it.uri.toString()))
        } ?: emptyList()
    }
}

/** Heurística simples de potência. Em produção: benchmark rápido no primeiro boot + lista de SoCs. */
object HardwareProbe {
    fun probe(ctx: Context): DeviceInfo {
        val mi = ActivityManager.MemoryInfo()
        ctx.getSystemService(ActivityManager::class.java).getMemoryInfo(mi)
        val ramGb = (mi.totalMem / (1024.0 * 1024 * 1024)).roundToInt()
        val soc = if (Build.VERSION.SDK_INT >= 31) "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}" else Build.HARDWARE
        val qualcomm = soc.contains("qualcomm", true) || soc.contains("qti", true) || Build.HARDWARE.equals("qcom", true)
        val flagship = Regex("SM8\\d{3}", RegexOption.IGNORE_CASE).containsMatchIn(soc)
        val tier = when {
            ramGb >= 11 && (flagship || !qualcomm) -> DeviceTier.HIGH
            ramGb >= 7 -> DeviceTier.MID
            else -> DeviceTier.LOW
        }
        return DeviceInfo(tier, ramGb, soc.trim(), qualcomm)
    }
}
