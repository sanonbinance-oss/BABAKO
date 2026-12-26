package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.SasPayState
import com.example.ui.SasPayViewModel

@Composable
fun SasPayCheckoutSection(
    userId: String,
    planCode: String,
    priceLabel: String,
    vm: SasPayViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showSuccess by remember { mutableStateOf(false) }

    LaunchedEffect(userId) { vm.bind(userId) }

    LaunchedEffect(Unit) {
        vm.openUrl.collect { url ->
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                .onFailure { Toast.makeText(context, "Aucun navigateur disponible.", Toast.LENGTH_LONG).show() }
        }
    }

    // Vérification automatique quand le client revient du navigateur
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.check()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state) { if (state is SasPayState.Success) showSuccess = true }

    if (showSuccess) {
        AlertDialog(
            onDismissRequest = { showSuccess = false; vm.reset() },
            title = { Text("Paiement confirmé") },
            text = { Text("Votre abonnement Premium est activé. Merci !") },
            confirmButton = { TextButton(onClick = { showSuccess = false; vm.reset() }) { Text("OK") } }
        )
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Payer en ligne (activation automatique)", style = MaterialTheme.typography.titleMedium)

            when (val s = state) {
                is SasPayState.Waiting -> {
                    Text(s.note ?: "Terminez le paiement dans la page sécurisée, puis revenez ici.")
                    if (s.checking) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Button(onClick = vm::check, enabled = !s.checking, modifier = Modifier.fillMaxWidth()) {
                        Text(if (s.checking) "Vérification…" else "Vérifier le paiement")
                    }
                    TextButton(onClick = vm::cancel) { Text("Annuler ce paiement") }
                }
                else -> {
                    if (s is SasPayState.Failed) Text(s.message, color = MaterialTheme.colorScheme.error)
                    if (s is SasPayState.Cancelled) Text("Paiement annulé.")
                    if (s is SasPayState.Success) Text("Paiement confirmé : Premium activé.")
                    Button(
                        onClick = { vm.pay(planCode) },
                        enabled = s !is SasPayState.Loading,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("saspay_pay_button")
                    ) {
                        if (s is SasPayState.Loading) CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        else Text("Payer $priceLabel")
                    }
                }
            }
        }
    }
}
