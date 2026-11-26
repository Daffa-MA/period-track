package com.athaura.app

import android.app.Application
import com.athaura.app.data.auth.LocalAuthRepository

/**
 * Process entry point. Wires the account repository to the application context here rather
 * than in MainActivity, so nothing depends on an Activity having been created first.
 * Hydration still happens in MainActivity, right before the first frame.
 */
class AthauraApp : Application() {
    override fun onCreate() {
        super.onCreate()
        LocalAuthRepository.attach(this)
    }
}
