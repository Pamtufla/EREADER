package com.ebookreader

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ebookreader.domain.repository.PreferencesRepository
import com.ebookreader.presentation.common.toThemeMode
import com.ebookreader.presentation.navigation.AppNavHost
import com.ebookreader.ui.theme.AppTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

// Los navegadores de Readium son Fragments y necesitan FragmentActivity.
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        // Se pasa null a propósito: si Android recrea la app tras cerrarla por falta de memoria,
        // no se intenta restaurar un navegador sin su libro (provocaría un cierre inesperado).
        // El progreso y los datos no se pierden: están en la base de datos.
        super.onCreate(null)
        enableEdgeToEdge()

        // Lectura única y muy breve de DataStore para pintar el tema correcto desde el primer fotograma.
        val initial = runBlocking { preferencesRepository.preferences.first() }

        setContent {
            val prefs by preferencesRepository.preferences.collectAsStateWithLifecycle(initialValue = initial)
            AppTheme(mode = prefs.theme.toThemeMode(), reduceAnimations = prefs.reduceAnimations) {
                AppNavHost()
            }
        }
    }
}
