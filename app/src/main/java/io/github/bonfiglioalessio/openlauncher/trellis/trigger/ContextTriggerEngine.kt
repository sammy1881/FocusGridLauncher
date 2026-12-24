package io.github.bonfiglioalessio.openlauncher.trellis.trigger

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import io.github.bonfiglioalessio.openlauncher.service.TriggerEvaluationWorker
import java.util.concurrent.TimeUnit
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.bonfiglioalessio.openlauncher.data.repository.ContextTriggerRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.EntitlementRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.FocusProfileRepository
import io.github.bonfiglioalessio.openlauncher.service.TriggerReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/** Re-evaluates context triggers from current device state; all platform reads are best-effort. */
@Singleton
class ContextTriggerEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val triggerRepository: ContextTriggerRepository,
    private val profileRepository: FocusProfileRepository,
    private val entitlementRepository: EntitlementRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val started = AtomicBoolean(false)
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var receiverRegistered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_EVALUATE) evaluate()
            if (intent?.action == BluetoothDevice.ACTION_ACL_CONNECTED ||
                intent?.action == BluetoothDevice.ACTION_ACL_DISCONNECTED
            ) evaluate()
        }
    }

    fun start() {
        if (!started.compareAndSet(false, true)) return
        registerNetworkCallback()
        registerBluetoothReceiver()
        scheduleInexactEvaluation()
        schedulePeriodicFallback()
        scope.launch {
            triggerRepository.observeAll().collectLatest { evaluate() }
        }
        scope.launch {
            entitlementRepository.isPro.collectLatest { evaluate() }
        }
        evaluate()
    }

    fun evaluate() {
        scope.launch { evaluateNow() }
    }

    suspend fun evaluateNow() {
        val isPro = entitlementRepository.isPro.value
        val matching = ContextTriggerEvaluator.findMatchingTrigger(
            triggers = triggerRepository.getAll(),
            isPro = isPro,
            environment = snapshotEnvironment(),
            scheduleWindowMinutes = SCHEDULE_WINDOW_MINUTES,
        ) ?: return
        val target = profileRepository.getProfile(matching.profileId.toInt()) ?: return
        val profiles = profileRepository.getProfiles()
        val targetPosition = profiles.indexOfFirst { it.id == target.id } + 1
        if (!isPro && targetPosition > io.github.bonfiglioalessio.openlauncher.trellis.pro.ProFeatures.MAX_FREE_PROFILES) return
        profileRepository.setActiveProfile(target.id)
    }

    private fun snapshotEnvironment(): TriggerEnvironment = TriggerEnvironment(
        now = ZonedDateTime.now(),
        currentSsid = currentSsid(),
        bluetoothKeys = connectedBluetoothKeys(),
    )

    private fun currentSsid(): String? {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return null
        val network = runCatching { connectivity.activeNetwork }.getOrNull() ?: return null
        val caps = runCatching { connectivity.getNetworkCapabilities(network) }.getOrNull() ?: return null
        if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return null
        return runCatching {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            wifi?.connectionInfo?.ssid
        }.getOrNull()
    }

    @SuppressLint("MissingPermission") // Guarded by hasBluetoothPermission; SecurityException is caught below.
    private fun connectedBluetoothKeys(): Set<String> {
        if (!hasBluetoothPermission()) return emptySet()
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return emptySet()
        return runCatching {
            listOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET, BluetoothProfile.GATT)
                .flatMap { profile -> manager.getConnectedDevices(profile) }
                .flatMap { device -> listOfNotNull(device.name, device.address) }
                .toSet()
        }.getOrDefault(emptySet())
    }

    private fun hasBluetoothPermission(): Boolean = Build.VERSION.SDK_INT < 31 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
        PackageManager.PERMISSION_GRANTED

    private fun registerNetworkCallback() {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        runCatching {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = evaluate()
                override fun onLost(network: Network) = evaluate()
                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) = evaluate()
            }
            manager.registerDefaultNetworkCallback(callback)
            networkCallback = callback
        }
    }

    private fun registerBluetoothReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(receiver, filter)
            }
            receiverRegistered = true
        }
    }

    /** Unique 15-minute WorkManager fallback; KEEP so re-starts never duplicate it. */
    private fun schedulePeriodicFallback() {
        runCatching {
            val request = PeriodicWorkRequestBuilder<TriggerEvaluationWorker>(
                15, TimeUnit.MINUTES,
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }

    private fun scheduleInexactEvaluation() {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return
        val intent = Intent(context, TriggerReceiver::class.java).setAction(ACTION_EVALUATE)
        val pending = android.app.PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            alarm.setInexactRepeating(
                android.app.AlarmManager.RTC,
                System.currentTimeMillis() + INTERVAL_MS,
                INTERVAL_MS,
                pending,
            )
        }
    }

    companion object {
        const val ACTION_EVALUATE = "io.github.sammy1881.trellis.action.EVALUATE_CONTEXT_TRIGGERS"
        const val UNIQUE_PERIODIC_WORK = "trellis_trigger_evaluation"
        private const val REQUEST_CODE = 7241
        private const val INTERVAL_MS = 15 * 60 * 1000L
        private const val SCHEDULE_WINDOW_MINUTES = 15
    }
}
