package com.jadwalkuliahku.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jadwalkuliahku.app.JadwalKuliahApp
import com.jadwalkuliahku.app.ui.navigation.AppNavigation
import com.jadwalkuliahku.app.ui.theme.JadwalKuliahTheme
import com.jadwalkuliahku.app.ui.theme.SapphireBlue

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as JadwalKuliahApp
        val campusPreferencesRepository = app.container.campusPreferencesRepository

        setContent {
            JadwalKuliahTheme {
                val campusPrefsState by campusPreferencesRepository.campusPreferencesFlow
                    .collectAsStateWithLifecycle(initialValue = null)

                val prefs = campusPrefsState
                if (prefs == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = SapphireBlue)
                    }
                } else {
                    AppNavigation(
                        isLocationConfigured = prefs.isConfigured
                    )
                }
            }
        }
    }
}
