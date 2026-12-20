package com.wronlock.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

class LockActivity : ComponentActivity() {
    companion object { const val EXTRA_TARGET_PACKAGE = "target_package" }
    private var targetPackage: String = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        targetPackage = intent.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
        setContent {
            WronTheme {
                val context = LocalContext.current
                var value by remember { mutableStateOf("") }
                var error by remember { mutableStateOf("") }
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        Text("WRON LOCK", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(8.dp))
                        Text("برای ادامه، رمز خود را وارد کنید.")
                        Spacer(Modifier.height(22.dp))
                        OutlinedTextField(
                            value = value, onValueChange = { value = it; error = "" },
                            label = { Text(if (SecurityStore.mode(context) == "PIN") "رمز PIN" else "رمز عبور") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType =
                                if (SecurityStore.mode(context) == "PIN") KeyboardType.NumberPassword else KeyboardType.Password),
                            singleLine = true
                        )
                        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = {
                            if (SecurityStore.verify(context, value)) {
                                UnlockState.unlock(targetPackage); finish()
                            } else { error = "رمز واردشده صحیح نیست."; value = "" }
                        }, modifier = Modifier.fillMaxWidth()) { Text("باز کردن قفل") }
                    }
                }
            }
        }
    }
}
