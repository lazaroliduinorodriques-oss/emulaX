package com.emulax.app.data

import android.content.Context
import com.emulax.app.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class ProfileRepository(context: Context) {
    private val store = JsonStore(context)
    suspend fun load(): List<GameProfile> =
        withContext(Dispatchers.IO) { store.load("game_profiles.json", ProfilesFile.serializer()).profiles }
    suspend fun refreshRemote() = store.refresh("game_profiles.json", ProfilesFile.serializer())
}

class HudRepository(private val context: Context) {
    private val store = JsonStore(context)
    private val dir = File(context.filesDir, "hud_overrides").apply { mkdirs() }

    suspend fun load(fileName: String): Pair<HudLayoutFile, HudOverrides> = withContext(Dispatchers.IO) {
        val layout = store.load(fileName, HudLayoutFile.serializer())
        val f = File(dir, "${layout.gameId}.json")
        val ov = runCatching { EmulaxJson.decodeFromString(HudOverrides.serializer(), f.readText()) }
            .getOrDefault(HudOverrides())
        layout to ov
    }

    suspend fun save(gameId: String, ov: HudOverrides) = withContext(Dispatchers.IO) {
        File(dir, "$gameId.json").writeText(EmulaxJson.encodeToString(HudOverrides.serializer(), ov))
    }

    suspend fun refreshRemote(fileName: String) = store.refresh(fileName, HudLayoutFile.serializer())
}

/** Persistência mínima da biblioteca (trocar por Room na próxima fase). */
class LibraryStore(context: Context) {
    private val prefs = context.getSharedPreferences("library", Context.MODE_PRIVATE)
    fun save(games: List<Game>) =
        prefs.edit().putStringSet("games", games.map { "${it.profile.id}|${it.exePath}" }.toSet()).apply()
    fun load(): List<Pair<String, String>> =
        prefs.getStringSet("games", emptySet())!!.mapNotNull { s -> s.split("|", limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }
}
