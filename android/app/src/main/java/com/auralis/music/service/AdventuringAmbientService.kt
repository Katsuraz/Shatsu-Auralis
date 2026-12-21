package com.auralis.music.service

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
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.auralis.music.MainActivity
import com.auralis.music.R
import com.auralis.music.domain.ambient.AmbientPlaybackEngine
import com.auralis.music.domain.ambient.AmbientPlaybackState
import com.auralis.music.domain.ambient.AmbientPlaybackCoordinator
import com.auralis.music.domain.ambient.AmbientJourneyPlaybackController
import com.auralis.music.domain.ambient.AmbientWorld
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/**
 * Owns explicit Adventuring Ambient playback independently of the Compose screen.
 * Register an engine factory before starting this service. The service never auto-starts
 * after process recreation or device reboot.
 */
class AdventuringAmbientService : Service() {
    private var engine: AmbientPlaybackEngine? = null
    private lateinit var controlExecutor: ScheduledExecutorService
    private var journeyController: AmbientJourneyPlaybackController? = null
    private var journeyTicker: ScheduledFuture<*>? = null
    private var selectedWorld: AmbientWorld = AmbientWorld.MEDIEVAL_FANTASY
    @Volatile private var destroyed = false

    override fun onCreate() {
        super.onCreate()
        controlExecutor = Executors.newSingleThreadScheduledExecutor { task ->
            Thread(task, "Shatsu-Ambient-Service").apply { isDaemon = true }
        }
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START
        when (action) {
            ACTION_START -> {
                startForegroundCompat()
                controlExecutor.execute {
                    if (destroyed) return@execute
                    val active = engine ?: runCatching {
                        requireNotNull(engineFactory) { "Ambient engine factory is not registered" }
                            .invoke(applicationContext)
                    }.onFailure {
                        android.util.Log.e(TAG, "Ambient runtime is not ready; playback was not started", it)
                    }.getOrNull()?.also { engine = it }
                    if (active == null) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelfResult(startId)
                        return@execute
                    }
                    runCatching {
                        if (active.state == AmbientPlaybackState.STOPPED) active.prepare()
                        active.start()
                        if (journeyController == null) {
                            selectedWorld = AmbientWorld.fromId(intent?.getStringExtra(EXTRA_WORLD_ID))
                                ?: selectedWorld
                            journeyController = AmbientJourneyPlaybackController(
                                world = selectedWorld,
                                playback = AmbientPlaybackCoordinator(active),
                                seed = System.nanoTime()
                            ).also { it.begin(SystemClock.elapsedRealtime()) }
                        }
                        scheduleJourneyTicks()
                    }.onFailure {
                        android.util.Log.e(TAG, "Could not start ambient playback", it)
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelfResult(startId)
                    }
                }
            }
            ACTION_PAUSE -> controlExecutor.execute {
                journeyTicker?.cancel(false)
                journeyTicker = null
                engine?.pause()
                updateNotification()
            }
            ACTION_RESUME -> controlExecutor.execute {
                engine?.resume()
                scheduleJourneyTicks()
                updateNotification()
            }
            ACTION_STOP -> controlExecutor.execute {
                journeyTicker?.cancel(false)
                journeyTicker = null
                journeyController?.stop(350L)
                journeyController = null
                engine?.takeIf { it.state != AmbientPlaybackState.STOPPED }?.stop(0L)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelfResult(startId)
            }
            else -> return START_NOT_STICKY
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        destroyed = true
        journeyTicker?.cancel(false)
        journeyTicker = null
        journeyController?.stop(0L)
        journeyController = null
        val active = engine
        engine = null
        runCatching { active?.release() }
        controlExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun scheduleJourneyTicks() {
        journeyTicker?.cancel(false)
        journeyTicker = controlExecutor.scheduleAtFixedRate({
            if (!destroyed && engine?.state == AmbientPlaybackState.PLAYING) {
                runCatching { journeyController?.tick(SystemClock.elapsedRealtime()) }
                    .onFailure { android.util.Log.e(TAG, "Ambient journey tick failed", it) }
            }
        }, 1L, 1L, TimeUnit.SECONDS)
    }

    private fun startForegroundCompat() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val paused = engine?.state == AmbientPlaybackState.PAUSED
        val openApp = PendingIntent.getActivity(
            this, 7400, Intent(this, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            ), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val toggleAction = if (paused) ACTION_RESUME else ACTION_PAUSE
        val toggleLabel = if (paused) "Resume" else "Pause"
        val toggle = PendingIntent.getService(
            this, 7401, Intent(this, AdventuringAmbientService::class.java).setAction(toggleAction),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stop = PendingIntent.getService(
            this, 7402, Intent(this, AdventuringAmbientService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_auralis)
            .setContentTitle("Adventuring Ambient")
            .setContentText(if (paused) "Soundscape paused" else "Immersive soundscape playing")
            .setContentIntent(openApp)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, toggleLabel, toggle)
            .addAction(0, "Stop", stop)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Adventuring Ambient", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Controls active Shatsu ambient soundscapes"
                setShowBadge(false)
            }
        )
    }

    companion object {
        const val ACTION_START = "com.auralis.music.ambient.START"
        const val ACTION_PAUSE = "com.auralis.music.ambient.PAUSE"
        const val ACTION_RESUME = "com.auralis.music.ambient.RESUME"
        const val ACTION_STOP = "com.auralis.music.ambient.STOP"
        const val EXTRA_WORLD_ID = "com.auralis.music.ambient.WORLD_ID"
        const val CHANNEL_ID = "shatsu_adventuring_ambient"
        const val NOTIFICATION_ID = 7410
        private const val TAG = "ShatsuAmbient"

        @Volatile
        var engineFactory: ((Context) -> AmbientPlaybackEngine)? = null

        fun start(context: Context, world: AmbientWorld = AmbientWorld.MEDIEVAL_FANTASY) {
            val intent = Intent(context, AdventuringAmbientService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_WORLD_ID, world.id)
            androidx.core.content.ContextCompat.startForegroundService(context, intent)
        }

        fun pause(context: Context) = command(context, ACTION_PAUSE)
        fun resume(context: Context) = command(context, ACTION_RESUME)
        fun stop(context: Context) = command(context, ACTION_STOP)

        private fun command(context: Context, action: String) {
            context.startService(Intent(context, AdventuringAmbientService::class.java).setAction(action))
        }
    }
}
