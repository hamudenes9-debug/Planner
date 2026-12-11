package tr.hotstudio.mailer

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class MailWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val prefs = applicationContext.getSharedPreferences("mail_queue", Context.MODE_PRIVATE)
        val to = prefs.getString("to", "").orEmpty()
        if (to.isBlank()) return Result.success()
        SmtpSender.send(applicationContext, to, prefs.getString("subject", "").orEmpty(), prefs.getString("body", "").orEmpty())
        prefs.edit().clear().apply()
        Result.success()
    } catch (_: Exception) { Result.retry() }

    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<MailWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("mailer_background", ExistingPeriodicWorkPolicy.UPDATE, request)
        }
    }
}
