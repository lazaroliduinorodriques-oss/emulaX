package com.emulax.app.ui.launcher

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.emulax.app.data.*
import com.emulax.app.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LauncherUi(
    val games: List<Game> = emptyList(),
    val selectedId: String? = null,
    val device: DeviceInfo? = null,
    val loading: Boolean = true,
)

class LauncherViewModel(app: Application) : AndroidViewModel(app) {
    private val profileRepo = ProfileRepository(app)
    private val library = LibraryStore(app)
    private var profiles: List<GameProfile> = emptyList()

    private val _ui = MutableStateFlow(LauncherUi())
    val ui: StateFlow<LauncherUi> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            val device = HardwareProbe.probe(getApplication())
            profiles = profileRepo.load()
            // Vitrine de demonstração (perfis embutidos) + jogos adicionados pelo usuário.
            val demo = profiles.filter { it.id != "generic" }.map { Game("demo:${it.id}", it, "C:\\Games\\${it.executables.firstOrNull() ?: "game.exe"}", installed = false) }
            val saved = library.load().mapNotNull { (pid, path) -> profiles.firstOrNull { it.id == pid }?.let { Game("saved:$pid:${path.hashCode()}", it, path) } }
            val all = saved + demo.filter { d -> saved.none { it.profile.id == d.profile.id } }
            _ui.value = LauncherUi(all, all.firstOrNull()?.id, device, loading = false)
            profileRepo.refreshRemote() // atualiza perfis em segundo plano; vale a partir da próxima abertura
        }
    }

    fun select(id: String) = _ui.update { it.copy(selectedId = id) }
    fun gameById(id: String) = _ui.value.games.firstOrNull { it.id == id }

    /** Chamado com a pasta escolhida no seletor do sistema (SAF). */
    fun addFolder(uri: Uri) {
        val ctx = getApplication<Application>()
        runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        viewModelScope.launch(Dispatchers.IO) {
            val found = GameScanner.scan(ctx, uri, GameIdentifier(profiles))
            if (found.isEmpty()) return@launch
            _ui.update { cur ->
                val kept = cur.games.filter { g -> found.none { it.profile.id == g.profile.id } }
                val all = found + kept
                library.save(all.filter { it.installed })
                cur.copy(games = all, selectedId = found.first().id)
            }
        }
    }
}
