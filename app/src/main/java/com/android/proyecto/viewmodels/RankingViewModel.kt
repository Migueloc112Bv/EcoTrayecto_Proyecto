package com.android.proyecto.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.proyecto.dblocal.GamificacionDao
import com.android.proyecto.repository.AuthRepository
import com.android.proyecto.repository.FirebaseSyncRepository
import com.android.proyecto.repository.RankingUsuarioItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RankingViewModel(
    private val gamificacionDao: GamificacionDao? = null,
    private val authRepository: AuthRepository = AuthRepository(),
    private val firebaseSyncRepository: FirebaseSyncRepository = FirebaseSyncRepository()
) : ViewModel() {

    private val _rankingList = MutableStateFlow<List<RankingUsuarioItem>>(emptyList())
    val rankingList: StateFlow<List<RankingUsuarioItem>> = _rankingList.asStateFlow()

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    val currentUserId: String?
        get() = authRepository.currentUserId ?: authRepository.currentUser?.uid

    init {
        cargarRanking()
    }

    fun cargarRanking() {
        _cargando.value = true
        viewModelScope.launch {
            val uid = currentUserId ?: "default_user"
            val userLocal = authRepository.obtenerUsuarioActual()
            val gamLocal = gamificacionDao?.obtenerEstadoGamificacionDirecto(uid)

            val miNombre = userLocal?.nombreUsuario ?: authRepository.currentUser?.displayName ?: "Tú"
            val miXP = gamLocal?.puntosXP ?: 0
            val miNivel = gamLocal?.nivel ?: 1
            val miMascota = gamLocal?.nombreMascota ?: "Planty"

            // Sincronizar estado local del usuario hacia Firestore antes de consultar el ranking global
            if (gamLocal != null) {
                try {
                    firebaseSyncRepository.sincronizarGamificacion(gamLocal, emptyList(), emptyList())
                } catch (_: Exception) {}
            }
            if (userLocal != null) {
                try {
                    firebaseSyncRepository.sincronizarPerfil(userLocal)
                } catch (_: Exception) {}
            }

            val lista = firebaseSyncRepository.obtenerRankingGlobalRemoto(
                localUserId = uid,
                localNombre = miNombre,
                localXP = miXP,
                localNivel = miNivel,
                localMascota = miMascota
            )

            _rankingList.value = lista
            _cargando.value = false
        }
    }
}
