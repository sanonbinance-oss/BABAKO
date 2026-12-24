package com.babako.admin.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.babako.admin.data.AdminSubscriptionRequestDto
import com.babako.admin.data.ExpiringUserDto
import com.babako.admin.ui.theme.AmberAccent
import com.babako.admin.ui.theme.EmeraldPrimary
import java.net.URLEncoder
import java.text.NumberFormat
import java.util.Locale

@Composable
fun SubscriptionRequestsTabContent(
    state: AdminUiState,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit,
) {
    val context = LocalContext.current
    var filter by rememberSaveable { mutableStateOf("pending") }

    val filtered = remember(state.subscriptionRequests, filter) {
        when (filter) {
            "pending" -> state.subscriptionRequests.filter { it.status == "pending" }
            "approved" -> state.subscriptionRequests.filter { it.status == "approved" }
            "rejected" -> state.subscriptionRequests.filter { it.status == "rejected" }
            else -> state.subscriptionRequests
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(28.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Demandes Premium (${state.pendingRequestsCount} en attente)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            "Validez les paiements Orange Money / Wave pour activer automatiquement le badge vert et la date d'expiration.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Validated revenue card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_premium_revenue_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        color = EmeraldPrimary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Payments,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chiffre d'affaires Premium validé",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatFcfaAdminLong(state.stats.validatedPremiumRevenueFcfa),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = EmeraldPrimary,
                        )
                        val approvedCount = remember(state.subscriptionRequests) {
                            state.subscriptionRequests.count { it.status == "approved" }
                        }
                        Text(
                            text = "$approvedCount demande(s) validée(s) • ${state.stats.activeSubscriptions} abonnement(s) actif(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Expiring soon (< 7 days) with WhatsApp reminder
        if (state.stats.expiringSoonUsers.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_premium_expiring_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Expirations dans moins de 7 jours (${state.stats.expiringSoonUsers.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        state.stats.expiringSoonUsers.forEach { expiring ->
                            Surface(
                                color = AmberAccent.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = expiring.fullName.ifBlank { "Vendeur" },
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        )
                                        Text(
                                            text = "${expiring.phone} • Expire dans ${expiring.daysRemaining} j",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFB45309),
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { remindExpiringVendor(context, expiring) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF16A34A))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Relancer", color = Color(0xFF16A34A), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val options = listOf(
                    "pending" to "En attente (${state.pendingRequestsCount})",
                    "all" to "Toutes (${state.subscriptionRequests.size})",
                    "approved" to "Validées",
                    "rejected" to "Refusées",
                )
                options.forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("admin_subreq_filter_$key"),
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            text = if (filter == "pending") {
                                "Aucune demande en attente"
                            } else {
                                "Aucune demande dans cette catégorie"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "Les nouvelles demandes envoyées depuis BABAKO apparaîtront ici en direct.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { req ->
                SubscriptionRequestAdminCard(
                    req = req,
                    isBusy = state.busyId == req.id,
                    onApprove = { onApprove(req.id) },
                    onReject = { onReject(req.id) },
                    onContactWhatsapp = {
                        val digits = req.userPhone.filter { it.isDigit() }
                        if (digits.length < 8) {
                            Toast.makeText(context, "Numéro WhatsApp invalide.", Toast.LENGTH_SHORT).show()
                        } else {
                            val normalized = if (digits.length == 8) "226$digits" else digits
                            val msg = "Bonjour ${req.userName}, concernant votre demande d'abonnement BABAKO Premium ${req.planName} (${formatFcfaAdmin(req.amountFcfa)}) via ${req.paymentMethod} :"
                            val url = "https://wa.me/$normalized?text=${URLEncoder.encode(msg, "UTF-8")}"
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            } catch (_: Exception) {
                                Toast.makeText(context, "WhatsApp introuvable sur cet appareil.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SubscriptionRequestAdminCard(
    req: AdminSubscriptionRequestDto,
    isBusy: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onContactWhatsapp: () -> Unit,
) {
    val isPending = req.status == "pending"
    val (statusBg, statusFg, statusIcon, statusLabel) = when (req.status) {
        "approved" -> TripleStatus(
            Color(0xFFDCFCE7),
            Color(0xFF15803D),
            Icons.Rounded.CheckCircle,
            "Validé & Activé",
        )
        "rejected" -> TripleStatus(
            Color(0xFFFEE2E2),
            Color(0xFFB91C1C),
            Icons.Rounded.Cancel,
            "Refusé",
        )
        else -> TripleStatus(
            Color(0xFFFEF3C7),
            Color(0xFF92400E),
            Icons.Rounded.HourglassTop,
            "En attente",
        )
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isPending) AmberAccent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isPending) 2.dp else 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_subreq_card_${req.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = req.userName.ifBlank { "Vendeur BABAKO" },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = req.userPhone,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(color = statusBg, shape = RoundedCornerShape(999.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(statusIcon, contentDescription = null, tint = statusFg, modifier = Modifier.size(14.dp))
                        Text(
                            statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusFg,
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = req.planName.ifBlank { req.planCode },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = formatFcfaAdmin(req.amountFcfa),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = EmeraldPrimary,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = if (req.paymentMethod.contains("Wave", ignoreCase = true)) Color(0xFF0284C7) else Color(0xFFEA580C),
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = req.paymentMethod.ifBlank { "Mobile Money" },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        if (req.paymentReference.isNotBlank()) {
                            Text(
                                text = "• Réf : ${req.paymentReference}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    req.createdAt?.take(10)?.let { iso ->
                        val parts = iso.split("-")
                        val dateStr = if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else iso
                        Text(
                            text = "Demandé le $dateStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onContactWhatsapp,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = "Contacter WhatsApp", modifier = Modifier.size(18.dp))
                }
                if (isPending) {
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_reject_subreq_${req.id}"),
                    ) {
                        Text("Refuser", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onApprove,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("admin_approve_subreq_${req.id}"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Accepter & Activer", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private data class TripleStatus(
    val bg: Color,
    val fg: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String,
)

private fun formatFcfaAdmin(amount: Int): String {
    return "${NumberFormat.getNumberInstance(Locale.FRANCE).format(amount)} FCFA"
}

private fun formatFcfaAdminLong(amount: Long): String {
    return "${NumberFormat.getNumberInstance(Locale.FRANCE).format(amount)} FCFA"
}

private fun remindExpiringVendor(context: android.content.Context, user: ExpiringUserDto) {
    val message = "Bonjour ${user.fullName}, votre abonnement Premium BABAKO expire dans ${user.daysRemaining} jour(s). Renouvelez maintenant pour conserver votre badge Vendeur Vérifié et vos avantages !"
    val digits = user.phone.filter { it.isDigit() }
    val normalized = if (digits.length == 8) "226$digits" else digits
    try {
        if (normalized.length >= 10) {
            val url = "https://wa.me/$normalized?text=${URLEncoder.encode(message, "UTF-8")}"
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } else {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Relancer sur WhatsApp"))
        }
    } catch (_: Exception) {
        Toast.makeText(context, "WhatsApp introuvable sur cet appareil.", Toast.LENGTH_SHORT).show()
    }
}
