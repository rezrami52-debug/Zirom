package com.racha.ai.services.family

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.racha.ai.R

class FamilyTrackingService : Service() {
    private lateinit var locationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification("مشاركة الموقع العائلية قيد التشغيل"))
        locationClient = LocationServices.getFusedLocationProviderClient(this)
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    FamilyTrackingSession.updateLocation(location.latitude, location.longitude)
                    val battery = registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                        ?.let { intent ->
                            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                            if (level >= 0 && scale > 0) (level * 100 / scale) else null
                        }
                    FamilyTrackingSession.updateBattery(battery)
                }
            }
        }
        requestLocationUpdates()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val preferences = getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                if (!preferences.getBoolean(KEY_CONSENT, false)) {
                    FamilyTrackingSession.setError("يجب تأكيد موافقة صاحب الجهاز قبل بدء المشاركة")
                    stopSelf()
                } else {
                    FamilyTrackingSession.start(
                        intent.getStringExtra(EXTRA_PROFILE).orEmpty(),
                        roleFrom(intent.getStringExtra(EXTRA_ROLE))
                    )
                }
            }
            ACTION_STOP -> stopSelf()
        }
        return START_NOT_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun requestLocationUpdates() {
        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 15_000L)
            .setMinUpdateIntervalMillis(5_000L)
            .build()
        runCatching { locationClient.requestLocationUpdates(request, locationCallback, mainLooper) }
            .onFailure { FamilyTrackingSession.setError("تعذر تشغيل موقع المتابعة") }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "المتابعة العائلية", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    private fun buildNotification(text: String): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Racha AI — متابعة عائلية")
            .setContentText(text)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .build()

    override fun onDestroy() {
        runCatching { locationClient.removeLocationUpdates(locationCallback) }
        FamilyTrackingSession.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun roleFrom(value: String?): FamilyTrackingSession.Role =
        if (value == "GUARDIAN") FamilyTrackingSession.Role.GUARDIAN
        else FamilyTrackingSession.Role.CHILD

    companion object {
        const val ACTION_START = "com.racha.ai.family_tracking.START"
        const val ACTION_STOP = "com.racha.ai.family_tracking.STOP"
        const val EXTRA_PROFILE = "profile_name"
        const val EXTRA_ROLE = "role"
        const val PREFERENCES = "family_tracking_preferences"
        const val KEY_CONSENT = "location_sharing_consent"
        private const val CHANNEL_ID = "racha_family_tracking"
        private const val NOTIFICATION_ID = 3020
    }
}
