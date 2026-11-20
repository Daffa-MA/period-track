package com.athaura.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.athaura.app.data.auth.LocalAuthRepository
import com.athaura.app.data.local.Persistence
import kotlinx.coroutines.runBlocking
import com.athaura.app.ui.theme.AthauraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Small preferences read; doing it before the first frame avoids a flash of empty state.
        LocalAuthRepository.attach(applicationContext)
        runBlocking {
            Persistence.hydrate(applicationContext)
            LocalAuthRepository.restore(applicationContext)
        }
        Persistence.startAutoSave(applicationContext, lifecycleScope)
        setContent {
            AthauraTheme {
                AthauraRoot()
            }
        }
    }
}