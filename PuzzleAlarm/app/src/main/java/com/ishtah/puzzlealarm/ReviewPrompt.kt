package com.ishtah.puzzlealarm

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Asks for a Google Play rating through the In-App Review API.
 *
 * Every alarm turned off by solving its puzzles is counted. Once three are
 * solved, the next time the person opens the app (awake, not at the alarm)
 * Play's rating card may appear, at most once every 60 days. Everyone is
 * asked the same way (Play policy forbids asking only happy users). Play has
 * its own quota and may show nothing; the app never learns the outcome.
 */
object ReviewPrompt {
    private const val PREFS = "review_prompt"
    private const val SOLVED = "solvedAlarms"
    private const val LAST_ASKED = "lastAskedAt"
    private const val MIN_SOLVED = 3
    private const val MIN_DAYS_BETWEEN = 60L

    fun recordSolvedAlarm(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putInt(SOLVED, prefs.getInt(SOLVED, 0) + 1).apply()
    }

    fun maybeAsk(activity: Activity) {
        val prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getInt(SOLVED, 0) < MIN_SOLVED) return
        val last = prefs.getLong(LAST_ASKED, 0L)
        if (last != 0L && System.currentTimeMillis() - last < MIN_DAYS_BETWEEN * 24 * 60 * 60 * 1000) return
        prefs.edit().putLong(LAST_ASKED, System.currentTimeMillis()).apply()

        val manager = ReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnCompleteListener { request ->
            if (request.isSuccessful && !activity.isFinishing) {
                manager.launchReviewFlow(activity, request.result)
            } else {
                Log.i("ReviewPrompt", "Review flow not available: ${request.exception}")
            }
        }
    }
}
