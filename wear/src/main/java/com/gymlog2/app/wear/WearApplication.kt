package com.gymlog2.app.wear

import android.app.Application

class WearApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialise before the listener service can receive a snapshot,
        // so a push that arrives before MainActivity is ever opened is kept.
        WearWorkoutStore.init(this)
    }
}
