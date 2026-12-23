package com.nexus.launcher.core.data

import android.Manifest
import android.app.ActivityManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat

@Immutable
data class DeviceStatus(
    // Preserved Phase 1/2 fields
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val wifiConnected: Boolean = false,
    // Phase 3 real telemetry fields (null = unavailable or permission not granted)
    val batteryTempCelsius: Float? = null,
    val availableRamMb: Long? = null,
    val totalRamMb: Long? = null,
    val availableStorageGb: Float? = null,
    val totalStorageGb: Float? = null,
    val deviceModel: String = Build.MODEL ?: "Android device",
    val androidVersion: String = Build.VERSION.RELEASE ?: "Unknown",
    val cpuAbi: String = Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown",
    val bluetoothEnabled: Boolean? = null, // null when BLUETOOTH_CONNECT is not granted on API 31+
    val airplaneModeOn: Boolean = false,
    val autoRotateOn: Boolean = false,
    val mediaVolume: Int = 0,
    val mediaMaxVolume: Int = 15,
    val canWriteSystemSettings: Boolean = false,
    val systemBrightnessNormalized: Float? = null,
    // Phase 5 additional real Android-exposed telemetry (never fabricated)
    val manufacturer: String = Build.MANUFACTURER ?: "Unknown",
    val sdkInt: Int = Build.VERSION.SDK_INT,
    val kernelVersion: String? = null,
    val hardware: String = Build.HARDWARE ?: "Unknown",
    val board: String = Build.BOARD ?: "Unknown",
    val supportedAbis: List<String> = Build.SUPPORTED_ABIS.toList(),
    val availableProcessors: Int = Runtime.getRuntime().availableProcessors(),
    val batteryPluggedSource: String = "Unplugged",
    val batteryHealth: String = "Unknown",
    val batteryVoltageMv: Int? = null,
    val batteryTechnology: String? = null,
    val lowMemory: Boolean = false,
    val ramThresholdMb: Long? = null
)

class SystemStatusRepository(private val context: Context) {
    private val cachedKernelVersion: String? by lazy {
        runCatching {
            val osVer = System.getProperty("os.version")
            if (!osVer.isNullOrBlank()) osVer
            else {
                java.io.File("/proc/version").takeIf { it.canRead() }
                    ?.bufferedReader()?.use { it.readLine() }?.take(96)
            }
        }.getOrNull()
    }

    fun readCurrentStatus(): DeviceStatus {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)?.takeIf { it > 0 }
        val tech = batteryIntent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() }
        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val health = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN

        val pluggedSource = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC Adapter"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            BatteryManager.BATTERY_PLUGGED_DOCK -> "Dock"
            else -> "Unplugged"
        }

        val healthLabel = when (health) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }

        val percent = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val batteryTemp = if (tempTenths != Int.MIN_VALUE && tempTenths > -500 && tempTenths < 1200) {
            tempTenths / 10f
        } else {
            null
        }

        val cm = context.getSystemService(ConnectivityManager::class.java)
        val activeNetwork = cm?.activeNetwork
        val capabilities = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val wifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

        val am = context.getSystemService(ActivityManager::class.java)
        var availRamMb: Long? = null
        var totalRamMb: Long? = null
        var lowMem = false
        var ramThresholdMb: Long? = null
        if (am != null) {
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            availRamMb = memInfo.availMem / (1024L * 1024L)
            totalRamMb = memInfo.totalMem / (1024L * 1024L)
            lowMem = memInfo.lowMemory
            ramThresholdMb = (memInfo.threshold / (1024L * 1024L)).takeIf { it > 0L }
        }

        val storagePair = runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val bytesPerGb = 1024.0 * 1024.0 * 1024.0
            val avail = (stat.availableBytes / bytesPerGb).toFloat()
            val total = (stat.totalBytes / bytesPerGb).toFloat()
            avail to total
        }.getOrNull()

        val bluetoothEnabled: Boolean? = runCatching {
            val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) null
            else context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled
        }.getOrNull()

        val airplaneOn = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        }.getOrDefault(false)

        val autoRotateOn = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
        }.getOrDefault(false)

        val audio = context.getSystemService(AudioManager::class.java)
        val volume = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val maxVolume = (audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)

        val canWrite = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            runCatching { Settings.System.canWrite(context) }.getOrDefault(false)

        val systemBrightnessNorm = runCatching {
            val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
            (raw / 255f).coerceIn(0.08f, 1f)
        }.getOrNull()

        return DeviceStatus(
            batteryPercent = percent,
            isCharging = charging,
            wifiConnected = wifi,
            batteryTempCelsius = batteryTemp,
            availableRamMb = availRamMb,
            totalRamMb = totalRamMb,
            availableStorageGb = storagePair?.first,
            totalStorageGb = storagePair?.second,
            bluetoothEnabled = bluetoothEnabled,
            airplaneModeOn = airplaneOn,
            autoRotateOn = autoRotateOn,
            mediaVolume = volume,
            mediaMaxVolume = maxVolume,
            canWriteSystemSettings = canWrite,
            systemBrightnessNormalized = systemBrightnessNorm,
            kernelVersion = cachedKernelVersion,
            batteryPluggedSource = pluggedSource,
            batteryHealth = healthLabel,
            batteryVoltageMv = voltageMv,
            batteryTechnology = tech,
            lowMemory = lowMem,
            ramThresholdMb = ramThresholdMb
        )
    }

    fun setMediaVolume(value: Int) {
        val audio = context.getSystemService(AudioManager::class.java) ?: return
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        runCatching {
            audio.setStreamVolume(
                AudioManager.STREAM_MUSIC,
                value.coerceIn(0, max),
                0
            )
        }
    }

    sealed interface SystemBrightnessWriteResult {
        data class Success(val brightness255: Int) : SystemBrightnessWriteResult
        data object MissingPermission : SystemBrightnessWriteResult
        data class SecurityDenied(val message: String) : SystemBrightnessWriteResult
        data class Failed(val message: String) : SystemBrightnessWriteResult
    }

    fun setSystemBrightness(normalized: Float): SystemBrightnessWriteResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            !runCatching { Settings.System.canWrite(context) }.getOrDefault(false)
        ) {
            return SystemBrightnessWriteResult.MissingPermission
        }
        val value = (normalized.coerceIn(0.05f, 1f) * 255f).toInt().coerceIn(13, 255)
        return try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value
            )
            SystemBrightnessWriteResult.Success(value)
        } catch (sec: SecurityException) {
            SystemBrightnessWriteResult.SecurityDenied(
                sec.message ?: "System rejected brightness modification."
            )
        } catch (err: Exception) {
            SystemBrightnessWriteResult.Failed(
                err.message ?: "Unable to update system brightness."
            )
        }
    }

    fun trySetSystemBrightness(normalized: Float): Boolean =
        setSystemBrightness(normalized) is SystemBrightnessWriteResult.Success

    fun createInternetPanelIntent(): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }

    fun createBluetoothSettingsIntent(): Intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
    fun createAirplaneSettingsIntent(): Intent = Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
    fun createDisplaySettingsIntent(): Intent = Intent(Settings.ACTION_DISPLAY_SETTINGS)
    fun createBatterySettingsIntent(): Intent = Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
    fun createWriteSettingsPermissionIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
}
