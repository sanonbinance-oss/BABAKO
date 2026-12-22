package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.formatFcfa
import com.example.data.formatShortDate
import com.example.ui.AdminDashboardState
import com.example.ui.components.CompactOutlinedButton
import com.example.ui.components.CompactPrimaryButton
import com.example.ui.components.RoleBadge
import com.example.ui.theme.FasoAmber
import com.example.ui.theme.FasoAmberSoft
import com.example.ui.theme.FasoGreen
import com.example.ui.theme.FasoGreenDark
import com.example.ui.theme.FasoGreenSoft
import com.example.ui.theme.FasoNavy
import com.example.ui.theme.FasoOrange
import com.example.ui.theme.FasoOrangeDark
import com.example.ui.theme.FasoRed
import com.example.ui.theme.FasoRedSoft
import com.example.ui.theme.FasoSlate
import com.example.ui.theme.FasoSlateBorder
import com.example.ui.theme.FasoSurfaceAlt
import com.example.ui.theme.FasoWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelSheet(
    state: AdminDashboardState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onUpdateSubscription: (userId: String, action: String) -> Unit,
    onModerateProduct: (productId: String, isActive: Boolean) -> Unit,
    onDeleteProduct: (productId: String) -> Unit,
    onVerifyWholesaler: (String) -> Unit,
    onResolveDispute: (orderId: String, resolution: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSection by remember { mutableStateOf("users") } // "users" | "products" | "stats"

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = FasoWhite) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = FasoOrange)
                    Text("Administration BABAKO", style = MaterialTheme.typography.headlineSmall, color = FasoNavy)
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Actualiser", tint = FasoNavy)
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedSection == "users",
                        onClick = { selectedSection = "users" },
                        label = { Text("Utilisateurs (${state.users.size})") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FasoNavy, selectedLabelColor = FasoWhite)
                    )
                }
                item {
                    FilterChip(
                        selected = selectedSection == "products",
                        onClick = { selectedSection = "products" },
                        label = { Text("Produits (${state.products.size})") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FasoNavy, selectedLabelColor = FasoWhite)
                    )
                }
                item {
                    FilterChip(
                        selected = selectedSection == "stats",
                        onClick = { selectedSection = "stats" },
                        label = { Text("Résumé") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FasoNavy, selectedLabelColor = FasoWhite)
                    )
                }
            }

            if (state.isLoading) {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = FasoOrange)
                }
            } else if (state.error != null) {
                Text(state.error, color = FasoRed, style = MaterialTheme.typography.bodyMedium)
            } else {
                when (selectedSection) {
                    "users" -> {
                        if (state.users.isEmpty()) {
                            Text("Aucun utilisateur inscrit.", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                        } else {
                            state.users.forEach { u ->
                                val isSeller = u.role == "merchant" || u.role == "wholesaler"
                                val (subLabel, subBg, subFg) = when (u.subscriptionStatus) {
                                    "active" -> Triple(
                                        "Actif (${u.subscriptionPlan.replaceFirstChar { it.uppercase() }})",
                                        FasoGreenSoft,
                                        FasoGreenDark
                                    )
                                    "expired" -> Triple("Expiré / Suspendu", FasoRedSoft, FasoRed)
                                    else -> Triple("Essai gratuit", FasoAmberSoft, FasoAmber)
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, FasoSlateBorder),
                                    color = FasoWhite,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(u.fullName, style = MaterialTheme.typography.titleSmall, color = FasoNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${u.phone} • ${u.city}", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                                            }
                                            RoleBadge(u.role)
                                        }
                                        if (isSeller) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Surface(color = subBg, shape = RoundedCornerShape(999.dp)) {
                                                    Text(subLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = subFg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                                }
                                                Text(
                                                    "${u.productsCount} prod." + if (!u.subscriptionExpiresAt.isNullOrBlank()) " • Exp. ${formatShortDate(u.subscriptionExpiresAt)}" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = FasoSlate
                                                )
                                            }
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                CompactPrimaryButton(
                                                    text = "+1 mois",
                                                    onClick = { onUpdateSubscription(u.id, "mensuel") },
                                                    containerColor = FasoGreen,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                CompactPrimaryButton(
                                                    text = "+1 an",
                                                    onClick = { onUpdateSubscription(u.id, "annuel") },
                                                    containerColor = FasoNavy,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                CompactOutlinedButton(
                                                    text = "Suspendre",
                                                    onClick = { onUpdateSubscription(u.id, "suspend") },
                                                    borderColor = FasoRed,
                                                    contentColor = FasoRed,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        } else {
                                            Text("Compte acheteur • ${u.productsCount} annonce(s)", style = MaterialTheme.typography.labelSmall, color = FasoSlate)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "products" -> {
                        if (state.products.isEmpty()) {
                            Text("Aucun produit publié.", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                        } else {
                            state.products.forEach { p ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, FasoSlateBorder),
                                    color = if (p.isActive) FasoWhite else FasoSurfaceAlt,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(p.title, style = MaterialTheme.typography.titleSmall, color = FasoNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${p.sellerName} • ${formatFcfa(p.unitPrice)}", style = MaterialTheme.typography.bodySmall, color = FasoOrangeDark)
                                            }
                                            Surface(
                                                color = if (p.isActive) FasoGreenSoft else FasoRedSoft,
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    if (p.isActive) "Visible" else "Masqué",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (p.isActive) FasoGreenDark else FasoRed,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            CompactOutlinedButton(
                                                text = if (p.isActive) "Masquer" else "Réactiver",
                                                onClick = { onModerateProduct(p.id, !p.isActive) },
                                                borderColor = FasoNavy,
                                                contentColor = FasoNavy,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                onClick = { onDeleteProduct(p.id) },
                                                shape = RoundedCornerShape(12.dp),
                                                color = FasoRedSoft,
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer", tint = FasoRed, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        state.stats?.let { stats ->
                            Surface(shape = RoundedCornerShape(14.dp), color = FasoSurfaceAlt, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Activité BABAKO", style = MaterialTheme.typography.titleSmall, color = FasoNavy)
                                    Text("Utilisateurs inscrits : ${stats.totalUsers}", style = MaterialTheme.typography.bodyMedium, color = FasoNavy)
                                    Text("Abonnements actifs : ${stats.activeSubscriptions} • En essai : ${stats.trialSubscriptions} • Expirés : ${stats.expiredSubscriptions}", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                                    Text("Produits visibles : ${stats.activeProducts} • Commandes : ${stats.totalOrders}", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                                }
                            }
                        }

                        if (state.pendingWholesalers.isNotEmpty()) {
                            HorizontalDivider(color = FasoSlateBorder)
                            Text("Grossistes à vérifier (${state.pendingWholesalers.size})", style = MaterialTheme.typography.titleSmall, color = FasoNavy)
                            state.pendingWholesalers.forEach { u ->
                                Surface(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, FasoSlateBorder), color = FasoWhite, modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(u.fullName, style = MaterialTheme.typography.titleSmall, color = FasoNavy)
                                            Text("${u.phone} • ${u.city}", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                                        }
                                        CompactPrimaryButton("Vérifier", { onVerifyWholesaler(u.id) }, containerColor = FasoGreen)
                                    }
                                }
                            }
                        }

                        if (state.disputes.isNotEmpty()) {
                            HorizontalDivider(color = FasoSlateBorder)
                            Text("Signalements (${state.disputes.size})", style = MaterialTheme.typography.titleSmall, color = FasoNavy)
                            state.disputes.forEach { d ->
                                Surface(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, FasoRed.copy(alpha = 0.4f)), color = FasoWhite, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(d.productTitle, style = MaterialTheme.typography.titleSmall, color = FasoNavy)
                                        Text("${formatFcfa(d.totalAmount)} • Réf ${d.paymentReference}", style = MaterialTheme.typography.bodySmall, color = FasoOrangeDark)
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CompactOutlinedButton("Rembourser", { onResolveDispute(d.id, "refund_buyer") }, borderColor = FasoRed, contentColor = FasoRed, modifier = Modifier.weight(1f))
                                            CompactPrimaryButton("Valider vendeur", { onResolveDispute(d.id, "release_seller") }, containerColor = FasoGreen, modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
