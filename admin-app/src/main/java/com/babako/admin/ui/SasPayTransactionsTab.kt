package com.babako.admin.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.babako.admin.data.SasPayTransactionDto
import com.babako.admin.ui.theme.AmberAccent
import com.babako.admin.ui.theme.EmeraldPrimary
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val STATUS_FILTERS = listOf("all" to "Tous", "paid" to "Payés", "pending" to "En attente", "failed" to "Échoués / annulés")

@Composable
fun SasPayTransactionsTabContent(state: AdminUiState) {
    var filter by rememberSaveable { mutableStateOf("all") }
    val shown = state.sasPayTransactions.filter { filter == "all" || it.status == filter }
    val paidTotal = state.sasPayTransactions.filter { it.status == "paid" }.sumOf { it.amountFcfa.toLong() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Paiements SasPay", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text("Total payé : ${fcfa(paidTotal)} (500 derniers paiements au maximum)", style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    STATUS_FILTERS.forEach { (key, label) ->
                        FilterChip(selected = filter == key, onClick = { filter = key }, label = { Text(label) })
                    }
                }
                state.sasPayError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (shown.isEmpty() && state.sasPayError == null) Text("Aucun paiement à afficher.")
            }
        }
        items(shown, key = { it.reference }) { TransactionCard(it) }
    }
}

@Composable
private fun TransactionCard(tx: SasPayTransactionDto) {
    val (label, color) = when (tx.status) {
        "paid" -> "Payé" to EmeraldPrimary
        "failed" -> "Échoué / annulé" to Color(0xFFDC2626)
        else -> "En attente" to AmberAccent
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(tx.userName ?: "Compte supprimé", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(fcfa(tx.amountFcfa.toLong()), fontWeight = FontWeight.Bold)
            }
            tx.userPhone?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            Text("Forfait : ${tx.planName.orEmpty()}", style = MaterialTheme.typography.bodySmall)
            Text(label, color = color, fontWeight = FontWeight.Bold)
            Text("Créé le ${date(tx.createdAt)}", style = MaterialTheme.typography.labelSmall)
            tx.paidAt?.let { Text("Payé le ${date(it)}", style = MaterialTheme.typography.labelSmall) }
            Text(tx.reference, style = MaterialTheme.typography.labelSmall)
        }
    }
}

private fun fcfa(amount: Long): String = "${NumberFormat.getNumberInstance(Locale.FRANCE).format(amount)} FCFA"

/** Le serveur renvoie des dates ISO en UTC, affichées ici à l'heure du téléphone. */
private fun date(iso: String?): String {
    if (iso == null) return "-"
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(parser.parse(iso.take(19))!!)
    }.getOrDefault(iso)
}
