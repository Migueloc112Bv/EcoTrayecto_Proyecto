package com.android.proyecto.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.android.proyecto.ViajeViewModel
import com.android.proyecto.dblocal.GamificacionDao
import com.android.proyecto.dblocal.ViajeDao
import com.android.proyecto.repository.AuthRepository
import com.android.proyecto.repository.MapRoutesRepository

class AppViewModelFactory(
    private val viajeDao: ViajeDao,
    private val gamificacionDao: GamificacionDao,
    private val authRepository: AuthRepository,
    private val context: Context
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            return AuthViewModel(authRepository) as T
        }
        if (modelClass.isAssignableFrom(ViajeViewModel::class.java)) {
            return ViajeViewModel(viajeDao, authRepository, gamificacionDao, MapRoutesRepository(context)) as T
        }
        if (modelClass.isAssignableFrom(HistorialViewModel::class.java)) {
            return HistorialViewModel(viajeDao, authRepository) as T
        }
        if (modelClass.isAssignableFrom(GamificacionViewModel::class.java)) {
            return GamificacionViewModel(gamificacionDao, authRepository) as T
        }
        if (modelClass.isAssignableFrom(PerfilViewModel::class.java)) {
            return PerfilViewModel(context, authRepository) as T
        }
        if (modelClass.isAssignableFrom(RankingViewModel::class.java)) {
            return RankingViewModel(gamificacionDao, authRepository) as T
        }
        throw IllegalArgumentException("Clase ViewModel desconocida")
    }
}
