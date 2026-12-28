package com.example.util

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.File

/** PDF ডাউনলোড app-scope এ চলে; স্ক্রিন বন্ধ বা app থেকে বের হলেও থামে না। */
class PdfDownloadService : Service() {
    private class Task(val job: Deferred<File?>, val state: StateFlow<Pair<Int, String>>)

    companion object {
        private const val CHANNEL = "pdf_download"
        private const val ONGOING = 7301
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private val tasks = mutableMapOf<String, Task>()

        suspend fun download(
            context: Context, sheetUrl: String, subjectId: String, lectureId: Int,
            onProgress: (percent: Int, status: String) -> Unit
        ): File? = coroutineScope {
            val app = context.applicationContext
            val key = "${subjectId}_$lectureId"
            val task = tasks[key]?.takeIf { !it.job.isCompleted } ?: run {
                val state = MutableStateFlow(0 to "ডাউনলোড শুরু হচ্ছে...")
                val job = scope.async {
                    PdfDownloader.downloadPdf(app, sheetUrl, subjectId, lectureId) { p, s -> state.value = p to s }
                }
                Task(job, state).also { tasks[key] = it }
            }
            runCatching {
                val i = Intent(app, PdfDownloadService::class.java).putExtra("key", key)
                if (Build.VERSION.SDK_INT >= 26) app.startForegroundService(i) else app.startService(i)
            }
            val ui = launch { task.state.collect { onProgress(it.first, it.second) } }
            val result = task.job.await()
            ui.cancel()
            onProgress(task.state.value.first, task.state.value.second)
            result
        }
    }

    private var wake: PowerManager.WakeLock? = null
    private var wifi: WifiManager.WifiLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    @Suppress("DEPRECATION")
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, "PDF Download", NotificationManager.IMPORTANCE_LOW))
        wake = (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "study:pdf").apply { acquire(60 * 60 * 1000L) }
        wifi = (applicationContext.getSystemService(WIFI_SERVICE) as WifiManager)
            .createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "study:pdf").apply { acquire() }
    }

    private fun note(text: String, percent: Int, done: Boolean) = NotificationCompat.Builder(this, CHANNEL)
        .setSmallIcon(if (done) android.R.drawable.stat_sys_download_done else android.R.drawable.stat_sys_download)
        .setContentTitle("ক্লাস স্লাইড PDF")
        .setContentText(text)
        .setOnlyAlertOnce(true)
        .setOngoing(!done)
        .apply { if (!done) setProgress(100, percent, percent == 0) }
        .build()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val first = note("ডাউনলোড হচ্ছে...", 0, false)
        if (Build.VERSION.SDK_INT >= 29) startForeground(ONGOING, first, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        else startForeground(ONGOING, first)
        val key = intent?.getStringExtra("key")
        val task = tasks[key]
        if (task == null) { stopIfIdle(); return START_NOT_STICKY }
        val nm = getSystemService(NotificationManager::class.java)
        scope.launch {
            val updates = launch { task.state.collect { nm.notify(ONGOING, note(it.second, it.first, false)) } }
            task.job.join()
            updates.cancel()
            nm.notify(key.hashCode(), note(task.state.value.second, 100, true))
            stopIfIdle()
        }
        return START_NOT_STICKY
    }

    private fun stopIfIdle() {
        if (tasks.values.all { it.job.isCompleted }) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        wake?.let { if (it.isHeld) it.release() }
        wifi?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }
}
