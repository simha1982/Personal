package com.ishtah.puzzlealarm

import android.app.Application

class PuzzleAlarmApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Anonymous first-party usage analytics (Settings > Share anonymous usage data).
        Insights.init(this, appId = "puzzlealarm", versionName = BuildConfig.VERSION_NAME)
    }
}
