package com.emulax.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

val EmulaxJson = Json { ignoreUnknownKeys = true; coerceInputValues = true; encodeDefaults = true; prettyPrint = true }

/** Troque pelo seu repositório de perfis hospedado no GitHub. */
const val REMOTE_BASE = "https://raw.githubusercontent.com/SEU_USUARIO/emulax-profiles/main/"

/**
 * Resolução de JSON em 3 camadas: cache remoto validado -> asset embutido.
 * O download remoto só vira cache se o JSON for decodificado com sucesso.
 */
class JsonStore(private val context: Context) {
    private val cacheDir = File(context.filesDir, "remote").apply { mkdirs() }

    fun <T> load(name: String, ser: KSerializer<T>): T {
        File(cacheDir, name).takeIf { it.exists() }?.let { f ->
            runCatching { return EmulaxJson.decodeFromString(ser, f.readText()) }
        }
        val bundled = context.assets.open(name).bufferedReader().use { it.readText() }
        return EmulaxJson.decodeFromString(ser, bundled)
    }

    suspend fun <T> refresh(name: String, ser: KSerializer<T>): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val c = (URL(REMOTE_BASE + name).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000; readTimeout = 4000
            }
            val text = c.inputStream.bufferedReader().use { it.readText() }
            EmulaxJson.decodeFromString(ser, text) // valida antes de gravar
            File(cacheDir, name).writeText(text)
        }.isSuccess
    }
}
