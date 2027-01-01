package com.ashar.jarvisultimate

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import org.json.JSONObject

class MainActivity : Activity() {

    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)
        setContentView(webView)

        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = true
        settings.mediaPlaybackRequiresUserGesture = false

        webView.webViewClient = WebViewClient()
        webView.webChromeClient = WebChromeClient()

        webView.addJavascriptInterface(this, "Android")
        webView.loadUrl("file:///android_asset/index.html")
    }

    @JavascriptInterface
    fun searchGoogle(query: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (e: Exception) {
            runOnUiThread {
                Toast.makeText(this, "Browser open nahi ho saka", Toast.LENGTH_SHORT).show()
            }
        }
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
                Toast.makeText(this, "WhatsApp install nahi hai ya contact nahi mila", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun resolveContactPhoneNumber(name: String): String? {
        return try {
            val cursor = contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$name%"),
                null
            )
            cursor?.use {
                if (it.moveToFirst()) {
                    val numColumn = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    if (numColumn != -1) {
                        val rawNum = it.getString(numColumn)
                        return rawNum.replace("[^0-9]".toRegex(), "")
                    }
                }
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    @JavascriptInterface
    fun setDailyRoutine(routineJsonString: String) {
        try {
            val json = JSONObject(routineJsonString)
            val rawCmd = json.getString("rawCommand")
            val sharedPrefs = getSharedPreferences("JarvisPrefs", MODE_PRIVATE)
            sharedPrefs.edit().putString("CURRENT_ROUTINE", rawCmd).apply()

            runOnUiThread {
                Toast.makeText(this, "Routine kamyabi se save ho gayi", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            runOnUiThread {
                Toast.makeText(this, "Routine save karne mein masla aaya", Toast.LENGTH_SHORT).show()
            }
        }
    }

    @JavascriptInterface
    fun openAppByName(appName: String) {
        try {
            val pm = packageManager
            val packages = pm.getInstalledApplications(0)
            val target = packages.firstOrNull {
                pm.getApplicationLabel(it).toString().contains(appName, ignoreCase = true)
            }
            if (target != null) {
                val launchIntent = pm.getLaunchIntentForPackage(target.packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(launchIntent)
                    return
                }
            }
            runOnUiThread {
                Toast.makeText(this, "$appName nahi mili", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            runOnUiThread {
                Toast.makeText(this, "App open karne mein error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    @JavascriptInterface
    fun performAccessibilityAction(action: Int) {
        val service = JarvisAccessibilityService.instance
        if (service != null) {
            service.performGlobal(action)
        } else {
            runOnUiThread {
                Toast.makeText(this, "Settings mein ja kar JARVIS Accessibility ON karein", Toast.LENGTH_SHORT).show()
            }
        }
    }

    @JavascriptInterface
    fun activateWakeWordListener() {
        runOnUiThread {
            Toast.makeText(this, "Wake word listener active", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
