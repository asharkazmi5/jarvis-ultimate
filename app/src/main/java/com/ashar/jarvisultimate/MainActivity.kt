package com.example.jarvis

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    @JavascriptInterface
    fun searchGoogle(query: String) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    @JavascriptInterface
    fun sendWhatsAppMessage(contactName: String, message: String) {
        val resolvedNumber = resolveContactPhoneNumber(contactName)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = if (resolvedNumber != null) {
                Uri.parse("https://api.whatsapp.com/send?phone=$resolvedNumber&text=${Uri.encode(message)}")
            } else {
                Uri.parse("smsto:$contactName")
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            runOnUiThread {
                Toast.makeText(this, "واٹس ایپ انسٹال نہیں ہے یا کانٹیکٹ نہیں ملا۔", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun resolveContactPhoneNumber(name: String): String? {
        val cursor = contentResolver.query(
            android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER),
            "${android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$name%"),
            null
        )
        cursor?.use {
            if (it.moveToFirst()) {
                val numColumn = it.getColumnIndex(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER)
                if (numColumn != -1) {
                    val rawNum = it.getString(numColumn)
                    return rawNum.replace("[^0-9]".toRegex(), "")
                }
            }
        }
        return null
    }

    @JavascriptInterface
    fun setDailyRoutine(routineJsonString: String) {
        try {
            val json = JSONObject(routineJsonString)
            val rawCmd = json.getString("rawCommand")
            val sharedPrefs = getSharedPreferences("JarvisPrefs", MODE_PRIVATE)
            sharedPrefs.edit().putString("CURRENT_ROUTINE", rawCmd).apply()

            runOnUiThread {
                Toast.makeText(this, "روٹین کامیابی سے محفوظ ہو گئی۔", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @JavascriptInterface
    fun openAppByName(appName: String) {
        val pm = packageManager
        val installedApps = pm.getInstalledApplications(0)

        var targetPackage: String? = null
        for (app in installedApps) {
            val label = pm.getApplicationLabel(app).toString()
            if (label.contains(appName, ignoreCase = true)) {
                targetPackage = app.packageName
                break
            }
        }

        if (targetPackage != null) {
            val launchIntent = pm.getLaunchIntentForPackage(targetPackage)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(launchIntent)
            }
        } else {
            runOnUiThread {
                Toast.makeText(this, "ایپ تلاش کرنے میں ناکامی: $appName", Toast.LENGTH_SHORT).show()
            }
        }
    }

    @JavascriptInterface
    fun performAccessibilityAction(action: String) {
        val intent = Intent("JARVIS_ACCESSIBILITY_ACTION").apply {
            putExtra("ACTION_TYPE", action)
        }
        sendBroadcast(intent)
    }

    @JavascriptInterface
    fun activateWakeWordListener() {
        val intent = Intent("com.jarvis.ACTION_LISTEN_FOR_WAKETRIGGER").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY)
        }
        sendBroadcast(intent)
    }
}
