package com.shadowvault.feature.calculator

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shadowvault.ShadowVaultApp
import com.shadowvault.core.security.SessionManager
import com.shadowvault.feature.vault.VaultActivity

class CalculatorActivity : ComponentActivity() {
    private val vm: CalculatorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val state by vm.state.collectAsState()
                var needSetup by remember { mutableStateOf(!ShadowVaultApp.instance.pinStore.isSetup()) }

                LaunchedEffect(Unit) {
                    vm.unlock.collect { mode ->
                        SessionManager.unlock(mode)
                        startActivity(Intent(this@CalculatorActivity, VaultActivity::class.java))
                    }
                }
                CalculatorScreen(state, vm::onKey)
                if (needSetup) FirstRunDialog { needSetup = false }
            }
        }
    }
}

@Composable
fun CalculatorScreen(state: CalcState, onKey: (String) -> Unit) {
    val rows = listOf(
        listOf("C", "⌫", "%", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"), listOf("0", ".", "=")
    )
    val ops = setOf("÷", "×", "-", "+", "=")
    Column(Modifier.fillMaxSize().background(Color(0xFF121212)).systemBarsPadding().padding(12.dp)) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(8.dp), contentAlignment = Alignment.BottomEnd) {
            Text(
                state.expr.ifEmpty { "0" }, color = Color.White, maxLines = 2, textAlign = TextAlign.End,
                fontSize = if (state.expr.length > 12) 32.sp else 56.sp
            )
        }
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k ->
                    Button(
                        onClick = { onKey(k) },
                        modifier = Modifier.weight(1f).height(72.dp),
                        shape = RoundedCornerShape(36.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (k in ops) Color(0xFFFF9800) else Color(0xFF2C2C2C),
                            contentColor = Color.White
                        )
                    ) { Text(k, fontSize = 26.sp) }
                }
            }
        }
    }
}

/** Yalnızca ilk açılışta: PIN ve (isteğe bağlı) panik PIN belirlenir. */
@Composable
private fun FirstRunDialog(onDone: () -> Unit) {
    val store = ShadowVaultApp.instance.pinStore
    var pin by remember { mutableStateOf("") }
    var panic by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val kb = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)

    AlertDialog(
        onDismissRequest = {},
        title = { Text("Kurulum") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Gizli alanı açacak PIN (4–12 hane). Hesap makinesinde PIN'i yazıp = tuşuna basacaksın.")
                OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(12) }, label = { Text("PIN") },
                    keyboardOptions = kb, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                OutlinedTextField(panic, { panic = it.filter(Char::isDigit).take(12) }, label = { Text("Panik PIN (opsiyonel)") },
                    keyboardOptions = kb, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    pin.length < 4 -> error = "PIN en az 4 hane olmalı"
                    panic.isNotEmpty() && (panic.length < 4 || panic == pin) -> error = "Panik PIN geçersiz veya PIN ile aynı"
                    else -> { store.setPin(pin); if (panic.isNotEmpty()) store.setPanicPin(panic); onDone() }
                }
            }) { Text("Kaydet") }
        }
    )
}
