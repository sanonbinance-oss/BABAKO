package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppResult
import com.example.data.FasoGrosRepository
import com.example.data.local.FasoGrosDatabase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SasPayState {
    data object Idle : SasPayState
    data object Loading : SasPayState
    data class Waiting(val reference: String, val checking: Boolean = false, val note: String? = null) : SasPayState
    data object Success : SasPayState
    data class Failed(val message: String) : SasPayState
    data object Cancelled : SasPayState
}

class SasPayViewModel(application: Application) : AndroidViewModel(application) {
    private val repository =
        FasoGrosRepository(application, FasoGrosDatabase.getInstance(application).dao())

    // La référence survit à la fermeture de l'application pendant que le client paie
    private val prefs = application.getSharedPreferences("saspay", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow<SasPayState>(SasPayState.Idle)
    val state = _state.asStateFlow()

    private val _openUrl = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val openUrl = _openUrl.asSharedFlow()

    private var userId: String = ""
    private var checkJob: Job? = null

    fun bind(currentUserId: String) {
        if (userId == currentUserId) return
        checkJob?.cancel()
        userId = currentUserId
        val pending = prefs.getString(currentUserId, null)
        _state.value = if (pending != null) SasPayState.Waiting(pending) else SasPayState.Idle
        check()
    }

    fun reset() {
        if (_state.value is SasPayState.Success) _state.value = SasPayState.Idle
    }

    fun pay(planCode: String) {
        if (_state.value is SasPayState.Loading || _state.value is SasPayState.Waiting) return
        _state.value = SasPayState.Loading
        viewModelScope.launch {
            when (val res = repository.startSasPayCheckout(planCode)) {
                is AppResult.Success -> {
                    prefs.edit().putString(userId, res.data.reference).apply()
                    _state.value = SasPayState.Waiting(res.data.reference)
                    _openUrl.emit(res.data.checkoutUrl)
                }
                is AppResult.Error -> _state.value = SasPayState.Failed(res.message)
            }
        }
    }

    /** Appelé au retour dans l'application : quelques vérifications puis on rend la main. */
    fun check() {
        val reference = (_state.value as? SasPayState.Waiting)?.reference ?: return
        if (checkJob?.isActive == true) return
        checkJob = viewModelScope.launch {
            _state.value = SasPayState.Waiting(reference, checking = true)
            var note = "Paiement pas encore confirmé. Validez-le, puis touchez « Vérifier »."
            for (attempt in 1..6) {
                when (val res = repository.sasPayStatus(reference)) {
                    is AppResult.Success -> if (apply(res.data)) return@launch
                    is AppResult.Error -> note = res.message
                }
                delay(5_000)
            }
            _state.value = SasPayState.Waiting(reference, note = note)
        }
    }

    fun cancel() {
        val reference = (_state.value as? SasPayState.Waiting)?.reference ?: return
        checkJob?.cancel()
        _state.value = SasPayState.Loading
        viewModelScope.launch {
            when (val res = repository.sasPayStatus(reference, cancel = true)) {
                is AppResult.Success -> if (!apply(res.data)) _state.value = SasPayState.Waiting(reference)
                is AppResult.Error -> _state.value = SasPayState.Waiting(reference, note = res.message)
            }
        }
    }

    /** Retourne true si le paiement est terminé. */
    private fun apply(status: String): Boolean {
        _state.value = when (status) {
            "paid" -> SasPayState.Success
            "failed" -> SasPayState.Failed("Le paiement a échoué. Vérifiez votre solde puis réessayez.")
            "cancelled" -> SasPayState.Cancelled
            else -> return false
        }
        prefs.edit().remove(userId).apply()
        return true
    }
}
