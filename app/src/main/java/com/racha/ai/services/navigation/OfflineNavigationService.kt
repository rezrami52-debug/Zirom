package com.racha.ai.services.navigation

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.racha.ai.R
import java.util.Locale

class OfflineNavigationService : Service(), TextToSpeech.OnInitListener {
    private lateinit var locationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate() {
        super.onCreate()
        locationClient = LocationServices.getFusedLocationProviderClient(this)
        tts = TextToSpeech(this, this)
        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification("الملاحة المحلية قيد التشغيل"))
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    OfflineNavigationSession.updateLocation(location.latitude, location.longitude)
                }
            }
        }
        requestLocationUpdates()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val destination = intent.getStringExtra(EXTRA_DESTINATION).orEmpty()
                if (destination.isNotBlank()) OfflineNavigationSession.start(destination)
                speak("بدأت الملاحة المحلية إلى ${destination.ifBlank { "الوجهة" }}")
            }
            ACTION_STOP -> stopSelf()
            ACTION_MUTE -> OfflineNavigationSession.toggleMute()
        }
        return START_NOT_STICKY
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) tts?.language = Locale("ar")
    }

    @SuppressLint("MissingPermission")
    private fun requestLocationUpdates() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2_000L)
            .setMinUpdateIntervalMillis(1_000L)
            .build()
        runCatching { locationClient.requestLocationUpdates(request, locationCallback, mainLooper) }
    }

    private fun speak(text: String) {
        if (ttsReady && !OfflineNavigationSession.state.value.muted) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "RACHA_NAV")
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "الملاحة المحلية", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    private fun buildNotification(text: String): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Racha AI")
            .setContentText(text)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .build()

    override fun onDestroy() {
        runCatching { locationClient.removeLocationUpdates(locationCallback) }
        tts?.stop()
        tts?.shutdown()
        OfflineNavigationSession.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.racha.ai.navigation.START"
        const val ACTION_STOP = "com.racha.ai.navigation.STOP"
        const val ACTION_MUTE = "com.racha.ai.navigation.MUTE"
        const val EXTRA_DESTINATION = "destination"
        private const val CHANNEL_ID = "racha_offline_navigation"
        private const val NOTIFICATION_ID = 3010
    }
}
