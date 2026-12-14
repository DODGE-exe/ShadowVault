package com.shadowvault.feature.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shadowvault.ShadowVaultApp
import com.shadowvault.core.security.VaultMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CalcState(val expr: String = "")

class CalculatorViewModel : ViewModel() {
    private val _state = MutableStateFlow(CalcState())
    val state = _state.asStateFlow()

    private val _unlock = MutableSharedFlow<VaultMode>(extraBufferCapacity = 1)
    val unlock = _unlock.asSharedFlow()

    private var fresh = false // son işlem "=" ise true

    fun onKey(k: String) {
        when (k) {
            "C" -> clear()
            "⌫" -> if (!fresh) _state.value = CalcState(_state.value.expr.dropLast(1))
            "=" -> equals()
            else -> append(k)
        }
    }

    fun clear() { fresh = false; _state.value = CalcState() }

    private fun append(k: String) {
        val cur = _state.value.expr.takeIf { it != ERR } ?: ""
        val isOp = k in listOf("+", "-", "×", "÷")
        val base = if (fresh && !isOp) "" else cur
        fresh = false
        if (base.length < 40) _state.value = CalcState(base + k)
    }

    private fun equals() {
        val e = _state.value.expr
        if (e.length in 4..12 && e.all(Char::isDigit)) {
            // PIN adayı: PBKDF2 ana iş parçacığını bloke etmesin.
            viewModelScope.launch(Dispatchers.Default) {
                val mode = ShadowVaultApp.instance.pinStore.verify(e)
                if (mode != VaultMode.NONE) { clear(); _unlock.emit(mode) } // PIN ekranda kalmasın
                else showResult(e)                                          // yanlış PIN: normal hesap makinesi
            }
        } else showResult(e)
    }

    private fun showResult(e: String) {
        if (e.isEmpty()) return
        val r = CalculatorEngine.evaluate(e)
        fresh = true
        _state.value = CalcState(r ?: ERR)
    }

    private companion object { const val ERR = "Hata" }
}
