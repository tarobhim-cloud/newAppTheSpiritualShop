package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.firebase.SpiritualShopRepository
import com.example.viewmodel.AppViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import java.io.PrintWriter
import java.io.StringWriter

private const val TAG = "StartupSafety"
private const val PREFS_NAME = "startup_diagnostics"
private const val KEY_LAST_CRASH_TIME = "last_crash_time_ms"
private const val KEY_LAST_CRASH_REPORT = "last_crash_report"
private const val RECENT_CRASH_WINDOW_MS = 2 * 60 * 1000L

object StartupDiagnostics {
    @Volatile
    private var handlerInstalled = false

    fun installCrashRecorder(context: Context) {
        if (handlerInstalled) return
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                saveCrashReport(appContext, thread.name, throwable)
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
        handlerInstalled = true
    }

    fun formatThrowable(threadName: String, throwable: Throwable): String {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val stackLines = sw.toString().lineSequence().take(18).joinToString("\n")
        return buildString {
            appendLine("App: ${BuildConfig.APPLICATION_ID} v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})")
            appendLine("Thread: $threadName")
            appendLine("Error: ${throwable.javaClass.name}: ${throwable.message.orEmpty()}")
            appendLine()
            append(stackLines)
        }
    }

    fun saveCrashReport(context: Context, threadName: String, throwable: Throwable) {
        val report = formatThrowable(threadName, throwable)
        Log.e(TAG, "Recorded fatal startup/runtime error:\n$report")
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_CRASH_TIME, System.currentTimeMillis())
            .putString(KEY_LAST_CRASH_REPORT, report)
            .commit()
    }

    fun peekRecentCrashReport(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val ts = prefs.getLong(KEY_LAST_CRASH_TIME, 0L)
        if (ts <= 0L) return null
        val ageMs = System.currentTimeMillis() - ts
        if (ageMs < 0L || ageMs > RECENT_CRASH_WINDOW_MS) {
            clearCrashReport(context)
            return null
        }
        return prefs.getString(KEY_LAST_CRASH_REPORT, null)?.takeIf { it.isNotBlank() }
    }

    fun clearCrashReport(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_LAST_CRASH_TIME)
            .remove(KEY_LAST_CRASH_REPORT)
            .apply()
    }
}

fun ensureFirebaseInitialized(context: Context): Result<Unit> {
    val appContext = context.applicationContext
    return runCatching {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) {
            return@runCatching
        }
        val autoInit = runCatching { FirebaseApp.initializeApp(appContext) }.getOrNull()
        if (autoInit != null || FirebaseApp.getApps(appContext).isNotEmpty()) {
            return@runCatching
        }
        val options = FirebaseOptions.fromResource(appContext)
            ?: throw IllegalStateException(
                "Firebase configuration is missing from this APK build. Add app/google-services.json (or GitHub Secret GOOGLE_SERVICES_JSON) and rebuild the APK."
            )
        FirebaseApp.initializeApp(appContext, options)
        Unit
    }
}

val DirectAppViewModelFactory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AppViewModel::class.java)) {
            return AppViewModel(SpiritualShopRepository()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

fun createAppViewModelSafely(
    owner: androidx.lifecycle.ViewModelStoreOwner,
    context: Context
): Result<AppViewModel> {
    return runCatching {
        ensureFirebaseInitialized(context).getOrThrow()
        ViewModelProvider(owner, DirectAppViewModelFactory)[AppViewModel::class.java]
    }
}

@Composable
fun StartupRecoveryScreen(
    title: String,
    subtitle: String,
    diagnosticDetails: String,
    showContinueAnyway: Boolean,
    onContinueAnyway: () -> Unit,
    onRetry: () -> Unit
) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = "Startup error",
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = diagnosticDetails,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(
                                ClipData.newPlainText("The Spiritual Shop Error Log", diagnosticDetails)
                            )
                            copied = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("startup_copy_error_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                        Spacer(modifier = Modifier.height(0.dp))
                        Text(if (copied) "Copied" else "Copy Error", modifier = Modifier.padding(start = 6.dp))
                    }
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("startup_retry_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null)
                        Text("Retry", modifier = Modifier.padding(start = 6.dp))
                    }
                }
                if (showContinueAnyway) {
                    OutlinedButton(
                        onClick = onContinueAnyway,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("startup_continue_button")
                    ) {
                        Text("Open App Anyway")
                    }
                }
            }
        }
    }
}
