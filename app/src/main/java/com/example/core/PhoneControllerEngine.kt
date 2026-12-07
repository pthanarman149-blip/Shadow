package com.example.core

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import android.text.TextUtils
import android.util.Log
import android.view.KeyEvent
import com.example.domain.InstalledAppEntry
import com.example.domain.PhoneActionLog
import com.example.domain.PhoneActionType
import com.example.domain.PlannedPhoneAction
import kotlinx.coroutines.delay
import java.net.URLEncoder

private const val TAG = "PhoneControllerEngine"

class PhoneControllerEngine(
    private val context: Context,
    private val systemServices: PhoneSystemServices
) {

    fun isAccessibilityBridgeActive(): Boolean {
        if (UltronAccessibilityService.isConnected.value) return true
        return try {
            val expected = ComponentName(context, UltronAccessibilityService::class.java).flattenToString()
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServices)
            while (splitter.hasNext()) {
                if (splitter.next().equals(expected, ignoreCase = true)) {
                    return true
                }
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    fun openAccessibilitySettings(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open Accessibility settings", e)
            false
        }
    }

    fun getInstalledLauncherApps(): List<InstalledAppEntry> {
        return try {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, 0)
            }
            resolveInfos.mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                if (label.isBlank()) return@mapNotNull null
                InstalledAppEntry(appName = label, packageName = pkg)
            }.distinctBy { it.packageName }.sortedBy { it.appName.lowercase() }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to query launcher apps: ${e.message}")
            emptyList()
        }
    }

    suspend fun executePlan(
        actions: List<PlannedPhoneAction>,
        onBrightnessRequest: (Float) -> Unit
    ): List<PhoneActionLog> {
        val logs = mutableListOf<PhoneActionLog>()
        for (action in actions) {
            val result = executeSingleAction(action, onBrightnessRequest)
            logs.add(result)
            if (action.type == PhoneActionType.LAUNCH_APP ||
                action.type == PhoneActionType.OPEN_URL_OR_SEARCH ||
                action.type == PhoneActionType.YOUTUBE_SEARCH
            ) {
                delay(550L)
            }
        }
        return logs
    }

    private suspend fun executeSingleAction(
        action: PlannedPhoneAction,
        onBrightnessRequest: (Float) -> Unit
    ): PhoneActionLog {
        val a11y = UltronAccessibilityService.instance
        return when (action.type) {
            PhoneActionType.CHAT_ONLY -> PhoneActionLog(actionName = "CHAT", detail = "Conversational response", success = true)

            PhoneActionType.LAUNCH_APP -> launchAppByName(action.target)

            PhoneActionType.OPEN_SETTINGS -> openSystemSettingsPanel(action.target)

            PhoneActionType.OPEN_URL_OR_SEARCH -> openUrlOrSearch(action.target)

            PhoneActionType.YOUTUBE_SEARCH -> openYouTubeSearch(action.target)

            PhoneActionType.MAPS_NAVIGATE -> openMapsQuery(action.target)

            PhoneActionType.DIAL_NUMBER -> dialNumber(action.target)

            PhoneActionType.SEND_SMS -> openSmsComposer(action.target, action.extra)

            PhoneActionType.TORCH_ON -> setTorchExplicit(true)

            PhoneActionType.TORCH_OFF -> setTorchExplicit(false)

            PhoneActionType.TORCH_TOGGLE -> {
                val res = systemServices.toggleFlashlight()
                PhoneActionLog(
                    actionName = "TORCH_TOGGLE",
                    detail = res.fold(
                        onSuccess = { if (it) "Flashlight ON" else "Flashlight OFF" },
                        onFailure = { "Torch error: ${it.message}" }
                    ),
                    success = res.isSuccess
                )
            }

            PhoneActionType.VOLUME_UP -> adjustVolume(AudioManager.ADJUST_RAISE, "Volume increased")

            PhoneActionType.VOLUME_DOWN -> adjustVolume(AudioManager.ADJUST_LOWER, "Volume decreased")

            PhoneActionType.VOLUME_MUTE -> adjustVolume(AudioManager.ADJUST_MUTE, "Media muted")

            PhoneActionType.SET_VOLUME_PERCENT -> setVolumePercent(action.intValue.coerceIn(0, 100))

            PhoneActionType.MEDIA_PLAY_PAUSE -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "Media Play/Pause")

            PhoneActionType.MEDIA_NEXT -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT, "Next track")

            PhoneActionType.MEDIA_PREVIOUS -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Previous track")

            PhoneActionType.SET_ALARM -> setAlarm(action.intValue, action.target, action.extra)

            PhoneActionType.SET_TIMER -> {
                val secs = if (action.intValue > 0) action.intValue else 60
                val ok = systemServices.setSystemTimer(secs, action.target.ifBlank { "Ultron Timer" })
                PhoneActionLog(
                    actionName = "SET_TIMER",
                    detail = if (ok) "Timer set for ${secs}s" else "No Clock timer handler found",
                    success = ok
                )
            }

            PhoneActionType.SET_BRIGHTNESS_PERCENT -> {
                val pct = action.intValue.coerceIn(10, 100)
                onBrightnessRequest(pct / 100f)
                PhoneActionLog(actionName = "BRIGHTNESS", detail = "HUD brightness set to $pct%", success = true)
            }

            PhoneActionType.GLOBAL_BACK -> runA11y(a11y, "BACK", "Pressed Back") { it.goBack() }

            PhoneActionType.GLOBAL_HOME -> runA11y(a11y, "HOME", "Returned to Home screen") { it.goHome() }

            PhoneActionType.GLOBAL_RECENTS -> runA11y(a11y, "RECENTS", "Opened Recent apps") { it.openRecents() }

            PhoneActionType.GLOBAL_NOTIFICATIONS -> runA11y(a11y, "NOTIFICATIONS", "Opened Notification shade") { it.openNotifications() }

            PhoneActionType.GLOBAL_QUICK_SETTINGS -> runA11y(a11y, "QUICK_SETTINGS", "Opened Quick Settings") { it.openQuickSettings() }

            PhoneActionType.TAKE_SCREENSHOT -> runA11y(a11y, "SCREENSHOT", "Captured screen") { it.takeScreenshotAction() }

            PhoneActionType.LOCK_SCREEN -> runA11y(a11y, "LOCK_SCREEN", "Locked screen") { it.lockScreenAction() }

            PhoneActionType.SCROLL_DOWN -> runA11y(a11y, "SCROLL_DOWN", "Scrolled down") { it.swipeScroll(true) }

            PhoneActionType.SCROLL_UP -> runA11y(a11y, "SCROLL_UP", "Scrolled up") { it.swipeScroll(false) }

            PhoneActionType.TAP_TEXT -> runA11y(a11y, "TAP", "Tapped '${action.target}'") { it.tapByText(action.target) }

            PhoneActionType.TYPE_TEXT -> runA11y(a11y, "TYPE", "Typed '${action.target}'") { it.typeText(action.target) }

            PhoneActionType.WAIT_MS -> {
                val ms = action.intValue.coerceIn(200, 3000).toLong()
                delay(ms)
                PhoneActionLog(actionName = "WAIT", detail = "Waited ${ms}ms", success = true)
            }
        }
    }

    private fun runA11y(
        service: UltronAccessibilityService?,
        name: String,
        successMsg: String,
        block: (UltronAccessibilityService) -> Boolean
    ): PhoneActionLog {
        if (service == null) {
            return PhoneActionLog(
                actionName = name,
                detail = "Enable Ultron Accessibility in Phone Control to execute '$name'",
                success = false
            )
        }
        val ok = block(service)
        return PhoneActionLog(
            actionName = name,
            detail = if (ok) successMsg else "Could not complete $name on current screen",
            success = ok
        )
    }

    private fun launchAppByName(rawQuery: String): PhoneActionLog {
        val query = rawQuery.trim()
        if (query.isBlank()) {
            return PhoneActionLog(actionName = "LAUNCH_APP", detail = "No app name given", success = false)
        }
        val apps = getInstalledLauncherApps()
        val match = apps.firstOrNull { it.appName.equals(query, ignoreCase = true) }
            ?: apps.firstOrNull { it.appName.contains(query, ignoreCase = true) }
            ?: apps.firstOrNull { it.packageName.contains(query.replace(" ", ""), ignoreCase = true) }

        if (match != null) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(match.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launchIntent != null) {
                return try {
                    context.startActivity(launchIntent)
                    PhoneActionLog(actionName = "LAUNCH_APP", detail = "Opened ${match.appName}", success = true)
                } catch (e: Exception) {
                    PhoneActionLog(actionName = "LAUNCH_APP", detail = "Launch error: ${e.message}", success = false)
                }
            }
        }

        // Fallback intents for core Android apps even if OEM naming differs
        val lower = query.lowercase()
        val fallbackIntent = when {
            "camera" in lower -> Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            "setting" in lower -> Intent(Settings.ACTION_SETTINGS)
            "dial" in lower || "phone" in lower || "call" in lower -> Intent(Intent.ACTION_DIAL)
            "clock" in lower || "alarm" in lower -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
            "browser" in lower || "chrome" in lower -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
            else -> null
        }?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

        if (fallbackIntent != null) {
            return try {
                context.startActivity(fallbackIntent)
                PhoneActionLog(actionName = "LAUNCH_APP", detail = "Opened $query", success = true)
            } catch (_: Exception) {
                PhoneActionLog(actionName = "LAUNCH_APP", detail = "App '$query' not found on device", success = false)
            }
        }

        return PhoneActionLog(actionName = "LAUNCH_APP", detail = "App '$query' not installed", success = false)
    }

    private fun openSystemSettingsPanel(sectionRaw: String): PhoneActionLog {
        val s = sectionRaw.lowercase()
        val action = when {
            "wifi" in s || "wi-fi" in s -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Settings.Panel.ACTION_WIFI
            } else {
                Settings.ACTION_WIFI_SETTINGS
            }
            "internet" in s || "data" in s || "network" in s -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Settings.Panel.ACTION_INTERNET_CONNECTIVITY
            } else {
                Settings.ACTION_WIRELESS_SETTINGS
            }
            "bluetooth" in s || "bt" in s -> Settings.ACTION_BLUETOOTH_SETTINGS
            "sound" in s || "volume" in s || "audio" in s -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Settings.Panel.ACTION_VOLUME
            } else {
                Settings.ACTION_SOUND_SETTINGS
            }
            "display" in s || "brightness" in s -> Settings.ACTION_DISPLAY_SETTINGS
            "battery" in s -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "accessibility" in s -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        return try {
            val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
            PhoneActionLog(actionName = "SETTINGS", detail = "Opened $sectionRaw settings", success = true)
        } catch (e: Exception) {
            PhoneActionLog(actionName = "SETTINGS", detail = "Cannot open settings: ${e.message}", success = false)
        }
    }

    private fun openUrlOrSearch(target: String): PhoneActionLog {
        val trimmed = target.trim()
        if (trimmed.isBlank()) {
            return PhoneActionLog(actionName = "WEB_SEARCH", detail = "Empty search query", success = false)
        }
        val url = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            "https://www.google.com/search?q=$encoded"
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            PhoneActionLog(actionName = "WEB_SEARCH", detail = "Opened: $trimmed", success = true)
        } catch (e: Exception) {
            PhoneActionLog(actionName = "WEB_SEARCH", detail = "Browser error: ${e.message}", success = false)
        }
    }

    private fun openYouTubeSearch(query: String): PhoneActionLog {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val uri = Uri.parse("https://www.youtube.com/results?search_query=$encoded")
        return try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            PhoneActionLog(actionName = "YOUTUBE", detail = "Searched YouTube for '$query'", success = true)
        } catch (e: Exception) {
            PhoneActionLog(actionName = "YOUTUBE", detail = "YouTube error: ${e.message}", success = false)
        }
    }

    private fun openMapsQuery(query: String): PhoneActionLog {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val uri = Uri.parse("geo:0,0?q=$encoded")
        return try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            PhoneActionLog(actionName = "MAPS", detail = "Navigating to '$query'", success = true)
        } catch (e: Exception) {
            PhoneActionLog(actionName = "MAPS", detail = "Maps error: ${e.message}", success = false)
        }
    }

    private fun dialNumber(numberRaw: String): PhoneActionLog {
        val clean = numberRaw.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        val uri = if (clean.isNotBlank()) Uri.parse("tel:$clean") else Uri.parse("tel:")
        return try {
            val intent = Intent(Intent.ACTION_DIAL, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            PhoneActionLog(actionName = "DIAL", detail = "Opened Dialer ${if (clean.isNotBlank()) "for $clean" else ""}".trim(), success = true)
        } catch (e: Exception) {
            PhoneActionLog(actionName = "DIAL", detail = "Dialer error: ${e.message}", success = false)
        }
    }

    private fun openSmsComposer(phone: String, body: String): PhoneActionLog {
        val uri = Uri.parse("smsto:${Uri.encode(phone.trim())}")
        return try {
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            PhoneActionLog(actionName = "SMS", detail = "Prepared message composer", success = true)
        } catch (e: Exception) {
            PhoneActionLog(actionName = "SMS", detail = "SMS composer unavailable: ${e.message}", success = false)
        }
    }

    private fun setTorchExplicit(enable: Boolean): PhoneActionLog {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val camId = cm.cameraIdList.firstOrNull()
                ?: return PhoneActionLog(actionName = "TORCH", detail = "No camera flash unit found", success = false)
            cm.setTorchMode(camId, enable)
            PhoneActionLog(actionName = "TORCH", detail = if (enable) "Flashlight ON" else "Flashlight OFF", success = true)
        } catch (e: Exception) {
            PhoneActionLog(actionName = "TORCH", detail = "Flashlight error: ${e.message}", success = false)
        }
    }

    private fun adjustVolume(direction: Int, successMsg: String): PhoneActionLog {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
            PhoneActionLog(actionName = "VOLUME", detail = successMsg, success = true)
        } catch (e: Exception) {
            PhoneActionLog(actionName = "VOLUME", detail = "Volume error: ${e.message}", success = false)
        }
    }

    private fun setVolumePercent(percent: Int): PhoneActionLog {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = ((max * percent) / 100f).toInt().coerceIn(0, max)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
            PhoneActionLog(actionName = "VOLUME", detail = "Media volume set to $percent%", success = true)
        } catch (e: Exception) {
            PhoneActionLog(actionName = "VOLUME", detail = "Volume error: ${e.message}", success = false)
        }
    }

    private fun dispatchMediaKey(keyCode: Int, label: String): PhoneActionLog {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            PhoneActionLog(actionName = "MEDIA", detail = label, success = true)
        } catch (e: Exception) {
            PhoneActionLog(actionName = "MEDIA", detail = "Media key error: ${e.message}", success = false)
        }
    }

    private fun setAlarm(hourRaw: Int, minuteStr: String, label: String): PhoneActionLog {
        val hour = if (hourRaw in 0..23) hourRaw else 7
        val minute = minuteStr.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Ultron Alarm" })
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            PhoneActionLog(
                actionName = "ALARM",
                detail = "Alarm configured for ${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}",
                success = true
            )
        } catch (e: Exception) {
            PhoneActionLog(actionName = "ALARM", detail = "Clock app unavailable: ${e.message}", success = false)
        }
    }
}
