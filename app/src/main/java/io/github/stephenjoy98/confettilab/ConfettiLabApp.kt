package io.github.stephenjoy98.confettilab

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import io.github.stephenjoy98.confettilab.data.Designs
import io.github.stephenjoy98.confettilab.data.Prefs
import io.github.stephenjoy98.confettilab.update.UpdateWorker
import io.github.stephenjoy98.confettilab.update.Updater

/** Starts everything once per process: settings, saved designs, the notification channel and the update check. */
class ConfettiLabApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        Designs.init(this)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(Updater.CHANNEL_ID, "Updates", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "A new version of Confetti Lab is available or ready to install"
            },
        )
        UpdateWorker.schedule(this)
    }
}
