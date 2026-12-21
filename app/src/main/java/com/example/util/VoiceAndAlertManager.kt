package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.AppLang
import com.example.domain.model.Booking
import com.example.ui.components.formatInr
import java.util.Locale

/**
 * On-device Text-to-Speech helper supporting Hindi (hi-IN) and English (en-IN).
 */
class VoiceSpeaker(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pendingSpeech: Pair<String, AppLang>? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                pendingSpeech?.let { (text, lang) ->
                    pendingSpeech = null
                    speak(text, lang, flush = true)
                }
            }
        }
    }

    fun speak(text: String, lang: AppLang, flush: Boolean = true) {
        if (text.isBlank()) return
        val engine = tts ?: return
        if (!ready) {
            pendingSpeech = text to lang
            return
        }
        val targetLocale = if (lang == AppLang.HINDI) Locale.forLanguageTag("hi-IN") else Locale.forLanguageTag("en-IN")
        val langResult = engine.setLanguage(targetLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.forLanguageTag("en-IN"))
        }
        engine.setSpeechRate(0.95f)
        val queueMode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        engine.speak(text, queueMode, null, "gharseva_${System.currentTimeMillis()}")
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
    }
}

/**
 * Ola / Uber style high-priority order notification, ringtone, and vibration controller.
 */
class OrderAlertManager(private val context: Context) {

    private var activeRingtone: Ringtone? = null
    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    init {
        ensureChannels()
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

            val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val orderChannel = NotificationChannel(
                CHANNEL_NEW_ORDERS,
                "New Order Alerts (Ola/Uber style)",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Loud ringing alerts when a customer books a service in your city or area"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 600, 300, 600, 300, 600)
                setSound(ringtoneUri, audioAttrs)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            val statusChannel = NotificationChannel(
                CHANNEL_BOOKING_UPDATES,
                "Booking Status Updates",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Updates when a service provider accepts, arrives, or completes your booking"
            }

            manager.createNotificationChannel(orderChannel)
            manager.createNotificationChannel(statusChannel)
        }
    }

    fun startIncomingOrderAlert(booking: Booking, lang: AppLang, soundEnabled: Boolean) {
        stopIncomingOrderAlert()

        // High-priority Android notification (works even if screen is locked or app minimized)
        postOrderNotification(booking, lang)

        if (soundEnabled) {
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val ringtone = RingtoneManager.getRingtone(context, uri)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ringtone?.isLooping = true
                }
                ringtone?.play()
                activeRingtone = ringtone
            }
        }

        // Repeating Ola/Uber style vibration pulse
        runCatching {
            val pattern = longArrayOf(0, 500, 350, 500, 350, 700, 600)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        }
    }

    fun stopIncomingOrderAlert() {
        runCatching { activeRingtone?.stop() }
        activeRingtone = null
        runCatching { vibrator?.cancel() }
        runCatching { NotificationManagerCompat.from(context).cancel(ORDER_NOTIFICATION_ID) }
    }

    private fun postOrderNotification(booking: Booking, lang: AppLang) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            101,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val place = listOf(booking.cityOrVillage, booking.district).filter { it.isNotBlank() }.joinToString(", ")
        val title = if (lang == AppLang.HINDI) {
            "नयी बुकिंग आई है! • ${formatInr(booking.finalPriceInr)}"
        } else {
            "New Order in $place! • ${formatInr(booking.finalPriceInr)}"
        }
        val text = "${booking.localizedServiceName(lang)} — ${booking.customerName} (${booking.fullAddress.ifBlank { place }})"

        val notification = NotificationCompat.Builder(context, CHANNEL_NEW_ORDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setAutoCancel(true)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)
            .setVibrate(longArrayOf(0, 500, 350, 500, 350, 700))
            .build()

        runCatching { NotificationManagerCompat.from(context).notify(ORDER_NOTIFICATION_ID, notification) }
    }

    fun showBackgroundOrderNotification(booking: Booking, lang: AppLang) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("booking_id", booking.id)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            booking.id.toInt().coerceAtLeast(200),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val place = listOf(booking.cityOrVillage, booking.district).filter { it.isNotBlank() }.joinToString(", ")
        val title = if (lang == AppLang.HINDI) {
            "नयी बुकिंग आई है! • ${formatInr(booking.finalPriceInr)}"
        } else {
            "New Order in $place! • ${formatInr(booking.finalPriceInr)}"
        }
        val text = "${booking.localizedServiceName(lang)} — ${booking.fullAddress.ifBlank { place }}"
        val notification = NotificationCompat.Builder(context, CHANNEL_NEW_ORDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(booking.id.toInt().coerceAtLeast(ORDER_NOTIFICATION_ID), notification) }
    }

    fun showStatusNotification(title: String, body: String, notificationId: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_BOOKING_UPDATES)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(notificationId, notification) }
    }

    companion object {
        const val CHANNEL_NEW_ORDERS = "gharseva_new_orders"
        const val CHANNEL_BOOKING_UPDATES = "gharseva_booking_updates"
        const val ORDER_NOTIFICATION_ID = 9001

        fun buildIncomingOrderAnnouncement(booking: Booking, lang: AppLang): String {
            val place = booking.cityOrVillage.ifBlank { booking.district.ifBlank { "aapke shehar" } }
            val price = booking.finalPriceInr.toInt()
            return if (lang == AppLang.HINDI) {
                "आपके शहर में नयी बुकिंग आई है! ${booking.localizedServiceName(lang)}, जगह $place, किराया $price रुपये। स्वीकार करने के लिए हरा बटन दबाएं।"
            } else {
                "New order alert! ${booking.serviceNameEn} in $place for $price rupees. Tap Accept to take this job."
            }
        }
    }
}
