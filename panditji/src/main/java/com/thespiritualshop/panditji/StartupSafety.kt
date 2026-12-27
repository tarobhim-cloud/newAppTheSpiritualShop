package com.thespiritualshop.panditji

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal object PartnerStartupSafety {
    private const val TAG = "PartnerStartupSafety"
    private const val PREFS_NAME = "partner_crash_guard"
    private const val KEY_LAST_CRASH = "last_crash_summary"
    @Volatile
    private var handlerInstalled = false

    fun installCrashRecorder(context: Context) {
        if (handlerInstalled) return
        handlerInstalled = true
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                recordCrash(appContext, thread.name, throwable)
            } catch (_: Throwable) {
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    fun ensureFirebaseInitialized(context: Context): String? {
        val appContext = context.applicationContext
        return try {
            if (FirebaseApp.getApps(appContext).isNotEmpty()) {
                return null
            }
            val projectId = appContext.getString(R.string.pnd_firebase_project_id).trim()
            val appId = appContext.getString(R.string.pnd_firebase_app_id).trim()
            val apiKey = appContext.getString(R.string.pnd_firebase_api_key).trim()
            val senderId = appContext.getString(R.string.pnd_firebase_sender_id).trim()
            val storageBucket = appContext.getString(R.string.pnd_firebase_storage_bucket).trim()

            if (projectId.isBlank() || appId.isBlank() || apiKey.isBlank()) {
                return "Firebase configuration missing from this APK.\nAdd app/google-services.json (or GitHub Secret GOOGLE_SERVICES_JSON) and rebuild the APK."
            }

            val options = FirebaseOptions.Builder()
                .setProjectId(projectId)
                .setApplicationId(appId)
                .setApiKey(apiKey)
                .apply {
                    if (senderId.isNotBlank()) setGcmSenderId(senderId)
                    if (storageBucket.isNotBlank()) setStorageBucket(storageBucket)
                }
                .build()

            FirebaseApp.initializeApp(appContext, options)
            null
        } catch (t: Throwable) {
            Log.e(TAG, "Firebase initialization error", t)
            buildSummary("Firebase init", t)
        }
    }

    fun recordCrash(context: Context, source: String, throwable: Throwable) {
        val summary = buildSummary(source, throwable)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_CRASH, summary)
            .commit()
    }

    fun readLastCrash(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_CRASH, null)
            ?.takeIf { it.isNotBlank() }

    fun clearLastCrash(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_LAST_CRASH)
            .apply()
    }

    private fun buildSummary(source: String, throwable: Throwable): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        return buildString {
            appendLine("Time: $stamp")
            appendLine("Source: $source")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Error: ${throwable.javaClass.name}: ${throwable.message}")
            appendLine()
            append(sw.toString().take(2800))
        }
    }
}

@Composable
internal fun PartnerRecoveryScreen(
    title: String,
    details: String,
    onRetry: () -> Unit,
    onCopy: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = details,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(14.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Copy Error")
                }
                Button(
                    onClick = onRetry,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Retry")
                }
            }
        }
    }
}

internal fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
