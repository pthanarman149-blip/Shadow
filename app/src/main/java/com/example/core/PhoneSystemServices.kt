package com.example.core

import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.AlarmClock
import android.util.Log
import com.example.domain.CyberAuditResult
import com.example.domain.PhoneTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.TimeUnit

private const val TAG = "PhoneSystemServices"

class PhoneSystemServices(private val context: Context) {

    private val sessionStartMs = System.currentTimeMillis()
    private var torchEnabled = false

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    fun collectTelemetry(): PhoneTelemetry {
        // 1. Battery & Thermals
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tempTenths / 10f

        // 2. RAM Memory
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        val totalMb = memInfo.totalMem / (1024L * 1024L)
        val availMb = memInfo.availMem / (1024L * 1024L)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)

        // 3. Storage
        val statFs = StatFs(Environment.getDataDirectory().path)
        val freeBytes = statFs.availableBlocksLong * statFs.blockSizeLong
        val freeGb = freeBytes.toFloat() / (1024f * 1024f * 1024f)

        // 4. Network Connectivity
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(net)
        val networkType = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }

        // 5. Local IP
        val localIp = findLocalIpAddress()

        // 6. Chronos Session Fatigue
        val sessionMin = ((System.currentTimeMillis() - sessionStartMs) / 60_000L).toInt()
        val fatigue = sessionMin >= 45

        return PhoneTelemetry(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            batteryTempC = tempC,
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            freeStorageGb = freeGb,
            networkType = networkType,
            localIpAddress = localIp,
            activeSessionMinutes = sessionMin,
            fatigueAlert = fatigue
        )
    }

    private fun findLocalIpAddress(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in intf.inetAddresses.toList()) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return addr.hostAddress ?: "127.0.0.1"
                    }
                }
            }
            "127.0.0.1"
        } catch (_: Exception) {
            "127.0.0.1"
        }
    }

    suspend fun runCyberAudit(targetHost: String): CyberAuditResult = withContext(Dispatchers.IO) {
        val cleanHost = targetHost.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore(":")
            .ifBlank { "127.0.0.1" }

        val localIp = findLocalIpAddress()
        val interfacesList = try {
            NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                .filter { it.isUp }
                .map { "${it.name}: ${it.inetAddresses.toList().filterIsInstance<Inet4Address>().joinToString { a -> a.hostAddress.orEmpty() }}" }
                .filter { !it.endsWith(": ") }
        } catch (_: Exception) {
            emptyList()
        }

        val commonPorts = listOf(22, 80, 443, 3000, 5000, 8000, 8080, 8123)
        val openPorts = commonPorts.map { port ->
            async {
                try {
                    Socket().use { socket ->
                        socket.connect(InetSocketAddress(cleanHost, port), 450)
                        port
                    }
                } catch (_: Exception) {
                    null
                }
            }
        }.awaitAll().filterNotNull()

        var httpStatus = "Unreachable"
        var tlsInfo = "No TLS handshake"
        try {
            val scheme = if (443 in openPorts || cleanHost.contains(".")) "https" else "http"
            val req = Request.Builder().url("$scheme://$cleanHost").head().build()
            httpClient.newCall(req).execute().use { resp ->
                httpStatus = "HTTP ${resp.code} ${resp.message}"
                val hs = resp.handshake
                tlsInfo = if (hs != null) {
                    "${hs.tlsVersion.javaName} • ${hs.cipherSuite.javaName}"
                } else {
                    "Plaintext HTTP (no TLS)"
                }
            }
        } catch (e: Exception) {
            httpStatus = "Probe closed (${e.javaClass.simpleName})"
        }

        var score = 100
        if (22 in openPorts) score -= 10
        if (80 in openPorts && 443 !in openPorts) score -= 20
        if (openPorts.size > 3) score -= 15
        if (tlsInfo.startsWith("Plaintext")) score -= 15

        CyberAuditResult(
            target = cleanHost,
            localIp = localIp,
            networkInterfaces = interfacesList,
            openPorts = openPorts,
            httpStatus = httpStatus,
            tlsInfo = tlsInfo,
            securityScore = score.coerceIn(10, 100)
        )
    }

    suspend fun triggerHomeAssistantScene(
        baseUrl: String,
        token: String,
        preset: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank() || token.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Home Assistant URL and Long-Lived Token are not configured in Settings.")
            )
        }
        try {
            val isStealth = preset.equals("stealth", ignoreCase = true)
            val endpoint = if (isStealth) {
                "$baseUrl/api/services/light/turn_off"
            } else {
                "$baseUrl/api/services/light/turn_on"
            }
            val payload = JSONObject().apply {
                put("entity_id", "all")
                if (!isStealth) {
                    when (preset.lowercase()) {
                        "crimson" -> {
                            put("rgb_color", org.json.JSONArray(listOf(255, 30, 45)))
                            put("brightness_pct", 85)
                        }
                        "cyan" -> {
                            put("rgb_color", org.json.JSONArray(listOf(0, 229, 255)))
                            put("brightness_pct", 75)
                        }
                        "amber" -> {
                            put("rgb_color", org.json.JSONArray(listOf(255, 176, 32)))
                            put("brightness_pct", 55)
                        }
                        "daylight" -> {
                            put("kelvin", 6500)
                            put("brightness_pct", 100)
                        }
                    }
                }
            }

            val req = Request.Builder()
                .url(endpoint)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    Result.success("Project Genesis dispatched '$preset' lighting to Home Assistant (HTTP ${resp.code}).")
                } else {
                    Result.failure(IllegalStateException("Home Assistant rejected command: HTTP ${resp.code}"))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "IoT Overlord request failed", e)
            Result.failure(e)
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun readClipboard(): String {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val item = clipboard.primaryClip?.getItemAt(0)
        return item?.coerceToText(context)?.toString().orEmpty()
    }

    fun shareText(title: String, content: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
            type = "text/plain"
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(sendIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun setSystemTimer(seconds: Int, message: String): Boolean {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, message)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "No system timer handler: ${e.message}")
            false
        }
    }

    fun toggleFlashlight(): Result<Boolean> {
        return try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList.firstOrNull()
                ?: return Result.failure(IllegalStateException("No camera flash unit found."))
            torchEnabled = !torchEnabled
            cameraManager.setTorchMode(cameraId, torchEnabled)
            Result.success(torchEnabled)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun triggerHapticPulse(heavy: Boolean = false) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val duration = if (heavy) 75L else 30L
                val amplitude = if (heavy) 210 else 110
                vibrator.vibrate(VibrationEffect.createOneShot(duration, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(35L)
            }
        } catch (_: Exception) {
        }
    }
}
