package com.sweetheart.ai.device

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.MediaStore
import android.provider.Settings

/**
 * Local phone commands. Returns a spoken reply when the text was a device command,
 * or null so the message goes to Gemini instead.
 * Only uses public Android APIs and intents. No accessibility or security bypass.
 */
object DeviceActions {

    private val knownApps = mapOf(
        "youtube" to "com.google.android.youtube",
        "whatsapp" to "com.whatsapp",
        "chrome" to "com.android.chrome",
        "maps" to "com.google.android.apps.maps",
        "google maps" to "com.google.android.apps.maps"
    )

    fun handle(context: Context, raw: String): String? {
        val t = raw.lowercase().replace("sweetheart", "").replace(",", " ").trim()
        if (t.isEmpty()) return null

        return when {
            t.startsWith("open ") -> openNamed(context, t.removePrefix("open ").trim())
            t.startsWith("play ") -> playOnYoutube(context, t.removePrefix("play ").trim())
            t.contains("battery") -> "Battery abhi ${batteryPercent(context)} percent hai."
            t.contains("flashlight") || t.contains("torch") -> setTorch(context, on = !t.contains("off"))
            t.contains("volume up") -> { adjustVolume(context, up = true); "Volume badha diya." }
            t.contains("volume down") -> { adjustVolume(context, up = false); "Volume kam kar diya." }
            else -> null
        }
    }

    fun batteryPercent(context: Context): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }

    private fun openNamed(context: Context, name: String): String {
        when {
            name.contains("settings") -> {
                return if (start(context, Intent(Settings.ACTION_SETTINGS))) "Settings khol rahi hoon."
                else "Settings nahi khul paayi."
            }
            name.contains("camera") -> {
                return if (start(context, Intent(MediaStore.ACTION_IMAGE_CAPTURE))) "Camera khol rahi hoon."
                else "Camera nahi khul paya."
            }
            name.contains("gallery") || name.contains("photos") -> {
                return if (start(context, Intent(Intent.ACTION_VIEW).setType("image/*"))) "Gallery khol rahi hoon."
                else "Gallery nahi khul paayi."
            }
        }

        val entry = knownApps.entries.firstOrNull { name.contains(it.key) }
            ?: return "Ye app abhi mere paas supported nahi hai. Abhi YouTube, WhatsApp, Chrome, Maps, Settings, Camera ya Gallery bol sakte ho."

        val launch = context.packageManager.getLaunchIntentForPackage(entry.value)
            ?: return "${entry.key} is phone pe install nahi lag raha."
        return if (start(context, launch)) "${entry.key} khol rahi hoon."
        else "${entry.key} nahi khul paya."
    }

    private fun playOnYoutube(context: Context, query: String): String {
        if (query.isBlank()) return "Kaunsa gaana chalaun? Naam bolo."
        val url = "https://www.youtube.com/results?search_query=" + Uri.encode(query)
        return if (start(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))) {
            "YouTube pe \"$query\" search kar rahi hoon."
        } else {
            "Browser ya YouTube nahi khul paya."
        }
    }

    private fun setTorch(context: Context, on: Boolean): String {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        return try {
            val id = cm.cameraIdList.firstOrNull { camId ->
                cm.getCameraCharacteristics(camId).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return "Is phone mein flashlight available nahi hai."
            cm.setTorchMode(id, on)
            if (on) "Flashlight on kar di." else "Flashlight off kar di."
        } catch (e: CameraAccessException) {
            "Flashlight control nahi ho paya."
        }
    }

    private fun adjustVolume(context: Context, up: Boolean) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
    }

    private fun start(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }
}
