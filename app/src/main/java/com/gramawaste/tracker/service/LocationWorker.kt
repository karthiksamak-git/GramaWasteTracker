package com.gramawaste.tracker.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.gramawaste.tracker.MainActivity
import com.gramawaste.tracker.R
import com.gramawaste.tracker.data.repository.TractorRepository
import com.gramawaste.tracker.utils.LocationUtils
import com.gramawaste.tracker.utils.UserPreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.concurrent.TimeUnit
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

/**
 * Periodically checks distance between the resident's saved home and the live tractor.
 * WorkManager's minimum interval for periodic work is 15 minutes, so this worker
 * reschedules itself every 30 seconds to meet the product requirement.
 */
class LocationWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferencesStore(applicationContext)
        val home = prefs.snapshotHome()
        val tractorRepo = TractorRepository()
        if (home == null) {
            scheduleNext(applicationContext)
            return Result.success()
        }
        val tractor = runCatching { tractorRepo.fetchOnce() }.getOrNull()
        if (tractor == null || !tractor.isOnline) {
            scheduleNext(applicationContext)
            return Result.success()
        }
        val meters = LocationUtils.distanceMeters(
            home.first,
            home.second,
            tractor.lat,
            tractor.lng,
        )
        if (meters in 1..PROXIMITY_METERS) {
            val last = prefs.lastNotifyMs()
            val now = System.currentTimeMillis()
            if (now - last > NOTIFY_COOLDOWN_MS) {
                ProximityNotifier.show(applicationContext)
                prefs.setLastNotifyMs(now)
            }
        }
        scheduleNext(applicationContext)
        return Result.success()
    }

    companion object {
        const val TAG = "LocationWorker"
        const val KEY_RESIDENT_ONLY = "resident_only"
        private const val PROXIMITY_METERS = 300
        private const val NOTIFY_COOLDOWN_MS = 10 * 60 * 1000L

        fun scheduleNext(context: Context) {
            val next = OneTimeWorkRequestBuilder<LocationWorker>()
                .setInitialDelay(30, TimeUnit.SECONDS)
                .addTag(TAG)
                .build()
            WorkManager.getInstance(context).enqueue(next)
        }
    }
}

object ProximityNotifier {
    private const val CHANNEL = "proximity_channel"
    private const val NOTIFICATION_ID = 3001

    fun show(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL,
                context.getString(R.string.notification_proximity_title),
                NotificationManager.IMPORTANCE_HIGH,
            )
            nm.createNotificationChannel(channel)
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(context.getString(R.string.notification_proximity_title))
            .setContentText(context.getString(R.string.notification_proximity_body))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        nm.notify(NOTIFICATION_ID, notification)
    }
}

/**
 * Foreground service used by drivers to stream GPS to Realtime Database ~ every 5 seconds.
 * WorkManager cannot honor a 5-second cadence reliably, so a foreground location service is used.
 */
class DriverLocationForegroundService : Service() {

    private val job = SupervisorJob()
    private val scope = CoroutineScope(job + Dispatchers.Main.immediate)
    private lateinit var fusedClient: com.google.android.gms.location.FusedLocationProviderClient
    private lateinit var tractorRepository: TractorRepository
    private var locationCallback: LocationCallback? = null

    override fun onCreate() {
        super.onCreate()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        tractorRepository = TractorRepository()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTracking()
            ACTION_STOP -> stopTracking()
        }
        return START_STICKY
    }

    private fun startTracking() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            stopSelf()
            return
        }
        val channelId = CHANNEL_ID_DRIVER
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    getString(R.string.driver_notification_channel),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }
        val pending = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle(getString(R.string.driver_notification_title))
            .setContentText(getString(R.string.driver_notification_text))
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID_DRIVER,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } else {
            startForeground(NOTIFICATION_ID_DRIVER, notification)
        }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5_000L)
            .setMinUpdateIntervalMillis(5_000L)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                scope.launch(Dispatchers.IO) {
                    runCatching {
                        tractorRepository.pushLocation(loc.latitude, loc.longitude)
                    }
                }
            }
        }
        locationCallback = callback
        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
    }

    private fun stopTracking() {
        locationCallback?.let { fusedClient.removeLocationUpdates(it) }
        locationCallback = null
        scope.launch(Dispatchers.IO) {
            runCatching { tractorRepository.setOffline() }
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        job.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.gramawaste.tracker.action.START_DRIVER_TRACKING"
        const val ACTION_STOP = "com.gramawaste.tracker.action.STOP_DRIVER_TRACKING"
        private const val CHANNEL_ID_DRIVER = "driver_tracking_channel"
        private const val NOTIFICATION_ID_DRIVER = 4001

        fun start(context: Context) {
            val intent = Intent(context, DriverLocationForegroundService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, DriverLocationForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
