package com.ayrashahid.android.automation

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import com.ayrashahid.android.core.service.AyraNotificationListenerService
import com.ayrashahid.android.domain.model.ActionExecutionResult
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

class AndroidActionExecutor(private val context: Context) {

    fun execute(action: String, params: JsonObject): ActionExecutionResult {
        return when (action.uppercase()) {
            "OPEN_APP" -> openApp(params.stringParam("app_name"))
            "SET_ALARM" -> setAlarm(
                hour = params["hour"]?.jsonPrimitive?.intOrNull ?: -1,
                minute = params["minute"]?.jsonPrimitive?.intOrNull ?: 0,
                label = params.stringParam("label").ifBlank { "AYRA Alarm" }
            )
            "CREATE_REMINDER" -> createReminder(
                title = params.stringParam("title").ifBlank { "AYRA Reminder" },
                minutes = params["minutes_from_now"]?.jsonPrimitive?.intOrNull ?: 15
            )
            "OPEN_SETTINGS" -> openSettings(params.stringParam("target"))
            "GET_DEVICE_INFO" -> getDeviceInfo()
            "READ_NOTIFICATIONS" -> readNotifications(params["limit"]?.jsonPrimitive?.intOrNull ?: 5)
            "LAUNCH_INTENT" -> launchIntent(params.stringParam("intent_type"), params.stringParam("target"))
            else -> ActionExecutionResult(false, "Unsupported native action: $action")
        }
    }

    private fun openApp(nameOrPkg: String): ActionExecutionResult {
        if (nameOrPkg.isBlank()) return ActionExecutionResult(false, "No app name supplied.")
        val pm = context.packageManager

        // Direct package lookup
        pm.getLaunchIntentForPackage(nameOrPkg)?.let { intent ->
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return startSafely(intent, "Opened $nameOrPkg.")
        }

        // Display label lookup
        val query = nameOrPkg.trim().lowercase()
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val match = pm.queryIntentActivities(launcherIntent, 0).firstOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase()
            label == query || label.contains(query)
        } ?: return ActionExecutionResult(false, "Could not find an installed app matching '$nameOrPkg'.")

        val pkg = match.activityInfo.packageName
        val launch = pm.getLaunchIntentForPackage(pkg)
            ?: return ActionExecutionResult(false, "App '$nameOrPkg' does not expose a launch intent.")
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val label = match.loadLabel(pm).toString()
        return startSafely(launch, "Opened $label ($pkg).")
    }

    private fun setAlarm(hour: Int, minute: Int, label: String): ActionExecutionResult {
        if (hour !in 0..23 || minute !in 0..59) {
            return ActionExecutionResult(false, "Invalid alarm time: $hour:$minute")
        }
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafely(intent, "Launched alarm setup for %02d:%02d (%s).".format(hour, minute, label))
    }

    private fun createReminder(title: String, minutes: Int): ActionExecutionResult {
        val begin = System.currentTimeMillis() + (minutes.coerceAtLeast(1) * 60_000L)
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, begin + 15 * 60_000L)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafely(intent, "Opened reminder draft '$title' (+${minutes}m).")
    }

    private fun openSettings(target: String): ActionExecutionResult {
        val action = when (target.lowercase().trim()) {
            "wifi", "wi-fi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "sound", "volume" -> Settings.ACTION_SOUND_SETTINGS
            "display", "brightness" -> Settings.ACTION_DISPLAY_SETTINGS
            "battery" -> Intent.ACTION_POWER_USAGE_SUMMARY
            "apps" -> Settings.ACTION_APPLICATION_SETTINGS
            "notification", "notifications" -> Settings.ACTION_APP_NOTIFICATION_SETTINGS
            "accessibility" -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        val intent = Intent(action).apply {
            if (action == Settings.ACTION_APP_NOTIFICATION_SETTINGS) {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafely(intent, "Opened Android ${target.ifBlank { "main" }} settings.")
    }

    private fun getDeviceInfo(): ActionExecutionResult {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val batteryPct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val availMb = memInfo.availMem / (1024 * 1024)
        val totalMb = memInfo.totalMem / (1024 * 1024)
        val summary = "${Build.MANUFACTURER} ${Build.MODEL} | Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) | Battery: $batteryPct% | RAM free: ${availMb}MB / ${totalMb}MB"
        return ActionExecutionResult(
            success = true,
            message = summary,
            dataJson = """{"manufacturer":"${Build.MANUFACTURER}","model":"${Build.MODEL}","android":"${Build.VERSION.RELEASE}","battery":$batteryPct,"ram_avail_mb":$availMb}"""
        )
    }

    private fun readNotifications(limit: Int): ActionExecutionResult {
        if (!AyraNotificationListenerService.isPermissionGranted(context)) {
            return ActionExecutionResult(
                success = false,
                message = "Notification access is not enabled. Grant it in Android Settings → Notification Access."
            )
        }
        val items = AyraNotificationListenerService.getRecent(limit)
        if (items.isEmpty()) {
            return ActionExecutionResult(true, "No recent notifications captured yet.")
        }
        val formatted = items.joinToString("\n") { "• ${it.title}: ${it.text}" }
        return ActionExecutionResult(true, formatted)
    }

    private fun launchIntent(intentType: String, target: String): ActionExecutionResult {
        if (target.isBlank()) return ActionExecutionResult(false, "Missing target for intent.")
        val intent = when (intentType.lowercase()) {
            "url" -> {
                val safeUrl = if (target.startsWith("http://") || target.startsWith("https://")) target else "https://$target"
                Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
            }
            "dial" -> Intent(Intent.ACTION_DIAL, Uri.parse("tel:$target"))
            "email" -> Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$target"))
            else -> return ActionExecutionResult(false, "Unsupported intent type: $intentType")
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(intent, "Launched $intentType for $target.")
    }

    private fun startSafely(intent: Intent, successMessage: String): ActionExecutionResult {
        return runCatching {
            if (intent.resolveActivity(context.packageManager) == null) {
                return ActionExecutionResult(false, "No app on this device can handle this action.")
            }
            context.startActivity(intent)
            ActionExecutionResult(true, successMessage)
        }.getOrElse { exc ->
            ActionExecutionResult(false, exc.message ?: "Failed to start Android activity.")
        }
    }

    private fun JsonObject.stringParam(key: String): String =
        this[key]?.jsonPrimitive?.content.orEmpty()
}
