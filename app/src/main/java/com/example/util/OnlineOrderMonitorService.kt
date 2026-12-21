package com.example.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.SessionStore
import com.example.data.repository.GharSevaRepository
import com.example.domain.model.AppLang
import com.example.domain.model.BookingStatus
import com.example.domain.model.UserLocation
import com.example.domain.model.VerificationStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Pure Supabase foreground service that keeps an online provider listening
 * for nearby city/village bookings while the app is minimized or the screen
 * is locked — without requiring Firebase / FCM.
 */
class OnlineOrderMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private lateinit var store: SessionStore
    private lateinit var repo: GharSevaRepository
    private lateinit var alertManager: OrderAlertManager

    private var seeded = false
    private val seenPendingIds = mutableSetOf<Long>()

    override fun onCreate() {
        super.onCreate()
        store = SessionStore(applicationContext)
        repo = GharSevaRepository()
        alertManager = OrderAlertManager(applicationContext)
        ensureMonitorChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            serviceScope.launch {
                runCatching { store.setVoiceAlertsEnabled(false) }
                stopForegroundCompat()
                stopSelf()
            }
            return START_NOT_STICKY
        }

        val initialLang = if (intent?.getStringExtra(EXTRA_LANG) == AppLang.ENGLISH.code) {
            AppLang.ENGLISH
        } else {
            AppLang.HINDI
        }

        val notification = buildOngoingNotification(initialLang)
        runCatching {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                } else {
                    0
                },
            )
        }.onFailure {
            stopSelf()
            return START_NOT_STICKY
        }

        if (monitorJob?.isActive != true) {
            monitorJob = serviceScope.launch { monitorLoop() }
        }

        return START_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        // Android 15+ dataSync foreground service timeout compliance
        stopForegroundCompat()
        stopSelf()
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        monitorJob = null
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private suspend fun monitorLoop() {
        if (!repo.isConfigured) {
            stopForegroundCompat()
            stopSelf()
            return
        }

        var lastLang: AppLang? = null

        while (serviceScope.isActive) {
            val session = runCatching { store.getSession() }.getOrNull()
            val alertsEnabled = runCatching { store.voiceAlertsEnabledFlow.first() }.getOrDefault(false)
            val lang = runCatching { store.langFlow.first() }.getOrDefault(AppLang.HINDI)

            if (session == null || !alertsEnabled) {
                stopForegroundCompat()
                stopSelf()
                return
            }

            if (lastLang != lang) {
                lastLang = lang
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.notify(NOTIFICATION_ID, buildOngoingNotification(lang))
            }

            val result = repo.fetchUserBundle(session)
            if (result.isSuccess) {
                val bundle = result.getOrThrow()
                val provider = bundle.myProvider

                if (provider == null || !provider.isAvailable || provider.verificationStatus == VerificationStatus.REJECTED) {
                    stopForegroundCompat()
                    stopSelf()
                    return
                }

                if (!seeded) {
                    bundle.bookings.forEach { seenPendingIds.add(it.id) }
                    seeded = true
                } else {
                    val myCats = provider.categories.toSet()
                    val newMatches = bundle.bookings.filter { b ->
                        b.status == BookingStatus.PENDING &&
                            b.id !in seenPendingIds &&
                            b.customerId != session.userId &&
                            (b.providerId == session.userId || (
                                b.providerId == null &&
                                    (myCats.isEmpty() || b.categorySlug in myCats) &&
                                    provider.servesLocation(
                                        UserLocation(
                                            state = b.state,
                                            district = b.district,
                                            tehsil = b.tehsil,
                                            cityOrVillage = b.cityOrVillage,
                                            pincode = b.pincode,
                                        ),
                                    )
                                ))
                    }

                    bundle.bookings.forEach { seenPendingIds.add(it.id) }

                    if (!isAppInForeground && newMatches.isNotEmpty()) {
                        newMatches.forEach { booking ->
                            alertManager.showBackgroundOrderNotification(booking, lang)
                        }
                    }
                }
            }

            delay(POLL_INTERVAL_MS)
        }
    }

    private fun stopForegroundCompat() {
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
    }

    private fun ensureMonitorChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ONLINE_MONITOR,
                "Online Order Listener",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Keeps GharSeva listening for nearby bookings while you are Online"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildOngoingNotification(lang: AppLang): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            901,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, OnlineOrderMonitorService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            902,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = if (lang == AppLang.HINDI) {
            "घरसेवा ऑनलाइन — अलर्ट चालू हैं"
        } else {
            "GharSeva Online — Listening for Orders"
        }
        val body = if (lang == AppLang.HINDI) {
            "आपके शहर की नयी बुकिंग पर घंटी व सूचना मिलेगी"
        } else {
            "You will get a loud alert when a nearby booking arrives"
        }
        val stopLabel = if (lang == AppLang.HINDI) "अलर्ट बंद करें" else "Stop Alerts"

        return NotificationCompat.Builder(this, CHANNEL_ONLINE_MONITOR)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openPendingIntent)
            .addAction(0, stopLabel, stopPendingIntent)
            .build()
    }

    companion object {
        const val CHANNEL_ONLINE_MONITOR = "gharseva_online_monitor"
        private const val NOTIFICATION_ID = 8801
        private const val ACTION_STOP = "com.example.action.STOP_ONLINE_MONITOR"
        private const val EXTRA_LANG = "extra_lang"
        private const val POLL_INTERVAL_MS = 8_000L

        @Volatile
        var isAppInForeground: Boolean = false

        fun start(context: Context, lang: AppLang) {
            val intent = Intent(context, OnlineOrderMonitorService::class.java).apply {
                putExtra(EXTRA_LANG, lang.code)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, OnlineOrderMonitorService::class.java))
            }
        }
    }
}
