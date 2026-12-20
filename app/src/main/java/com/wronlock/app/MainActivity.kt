package com.wronlock.app

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

data class InstalledApp(val label: String, val packageName: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WronTheme { MainScreen() } }
    }
}

@Composable
fun WronTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = lightColorScheme(
        primary = Color(0xFF4355B9), secondary = Color(0xFF6978C8),
        background = Color(0xFFF6F7FC), surface = Color.White
    ), content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScreen() {
    val context = LocalContext.current
    var apps by remember { mutableStateOf(loadApps(context)) }
    var selected by remember { mutableStateOf(SecurityStore.lockedPackages(context)) }
    var search by remember { mutableStateOf("") }
    var showCredential by remember { mutableStateOf(!SecurityStore.hasCredential(context)) }
    var mode by remember { mutableStateOf("PIN") }
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Scaffold(topBar = {
        TopAppBar(title = { Text("WRON LOCK") },
            navigationIcon = { Icon(Icons.Default.Lock, null, Modifier.padding(start = 16.dp)) })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(18.dp)) {
            Text("امنیت برنامه‌های گوشی", style = MaterialTheme.typography.headlineSmall)
            Text("برنامه‌هایی را که می‌خواهید محافظت شوند انتخاب کنید.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Card(shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("${selected.size} برنامه قفل‌شده", style = MaterialTheme.typography.titleLarge)
                    Text(if (isAccessibilityEnabled(context)) "سرویس دسترس‌پذیری فعال است"
                        else "برای فعال‌سازی قفل، دسترسی لازم است")
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) {
                        Text(if (isAccessibilityEnabled(context)) "مدیریت دسترسی" else "فعال‌سازی سرویس قفل")
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (showCredential) {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("تنظیم رمز اصلی", style = MaterialTheme.typography.titleLarge)
                        Text("ابتدا یک رمز برای بازکردن برنامه‌های محافظت‌شده تعیین کنید.")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected == "PIN", { mode = "PIN" }, label = { Text("PIN") })
                            FilterChip(selected == "TEXT", { mode = "TEXT" }, label = { Text("حروف و عدد") })
                        }
                        OutlinedTextField(first, { first = it; error = "" }, label = { Text("رمز") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType =
                                if (mode == "PIN") KeyboardType.NumberPassword else KeyboardType.Password),
                            singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(second, { second = it; error = "" }, label = { Text("تکرار رمز") },
                            visualTransformation = PasswordVisualTransformation(), singleLine = true,
                            modifier = Modifier.fillMaxWidth())
                        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                        Button(onClick = {
                            val valid = if (mode == "PIN") first.length in 4..8 && first.all(Char::isDigit)
                                else first.length >= 8 && first.any(Char::isLetter) && first.any(Char::isDigit)
                            when {
                                !valid -> error = if (mode == "PIN") "PIN باید ۴ تا ۸ رقم باشد."
                                    else "رمز باید حداقل ۸ نویسه و شامل حرف و عدد باشد."
                                first != second -> error = "دو رمز یکسان نیستند."
                                else -> { SecurityStore.setCredential(context, first, mode); showCredential = false
                                    error = ""; first = ""; second = "" }
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره رمز") }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("جست‌وجوی برنامه‌ها") },
                leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true)
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(apps.filter { it.label.contains(search, true) ||
                    it.packageName.contains(search, true) }, key = { it.packageName }) { app ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.titleMedium)
                            Text(app.packageName, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = app.packageName in selected, onCheckedChange = { checked ->
                            selected = selected.toMutableSet().apply {
                                if (checked) add(app.packageName) else remove(app.packageName)
                            }
                            SecurityStore.saveLockedPackages(context, selected)
                        })
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

private fun loadApps(context: Context): List<InstalledApp> {
    val pm = context.packageManager
    return try {
        @Suppress("DEPRECATION")
        pm.getInstalledApplications(0)
            .filter { it.packageName != context.packageName &&
                pm.getLaunchIntentForPackage(it.packageName) != null }
            .map { InstalledApp(pm.getApplicationLabel(it).toString(), it.packageName) }
            .sortedBy { it.label.lowercase() }
    } catch (_: Exception) { emptyList() }
}

private fun isAccessibilityEnabled(context: Context): Boolean {
    val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    return manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .any { it.resolveInfo.serviceInfo.packageName == context.packageName }
}
