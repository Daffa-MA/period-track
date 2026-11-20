package com.athaura.app

import android.app.Application

/**
 * Process entry point. Kept deliberately thin: persistence hydration happens in
 * MainActivity before the first frame, where it can block one cold start without
 * slowing down every application start (e.g. when a background service wakes up).
 */
class AthauraApp : Application()
