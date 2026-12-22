package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.formatFcfa
import com.example.data.formatFcfaLong
import com.example.ui.AdminDashboardState
import com.example.ui.components.CompactOutlinedButton
import com.example.ui.components.CompactPrimaryButton
import com.example.ui.theme.FasoGreen
import com.example.ui.theme.FasoNavy
import com.example.ui.theme.FasoOrange
import com.example.ui.theme.FasoOrangeDark
import com.example.ui.theme.FasoRed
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
    onVerifyWholesaler: (String) -> Unit,
    onResolveDispute: (orderId: String, resolution: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                    Text("Panneau Super-Admin", style = MaterialTheme.typography.headlineSmall, color = FasoNavy)
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Actualiser", tint = FasoNavy)
                }
            }

            if (state.isLoading) {
                CircularProgressIndicator(color = FasoOrange)
            } else if (state.error != null) {
                Text(state.error, color = FasoRed, style = MaterialTheme.typography.bodyMedium)
            } else {
                state.stats?.let { stats ->
                    Surface(shape = RoundedCornerShape(14.dp), color = FasoSurfaceAlt, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Revenus Plateforme", style = MaterialTheme.typography.titleSmall, color = FasoNavy)
                            Text(formatFcfaLong(stats.totalRevenueFcfa), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = FasoOrangeDark)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Commissions : ${formatFcfaLong(stats.commissionsFcfa)}", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                                Text("Pro : ${formatFcfaLong(stats.subscriptionsFcfa)}", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Boosts : ${formatFcfaLong(stats.boostsFcfa)}", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                                Text("RFQ : ${formatFcfaLong(stats.rfqCreditsFcfa)}", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                            }
                            Text("Escrow retenu : ${formatFcfaLong(stats.escrowHeldFcfa)}", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                            Text("Utilisateurs : ${stats.totalUsers} • Pro actifs : ${stats.proUsers} • Litiges : ${stats.openDisputes}", style = MaterialTheme.typography.labelSmall, color = FasoNavy)
                        }
                    }
                }

                HorizontalDivider(color = FasoSlateBorder)
                Text("Grossistes à vérifier (${state.pendingWholesalers.size})", style = MaterialTheme.typography.titleSmall, color = FasoNavy)
                if (state.pendingWholesalers.isEmpty()) {
                    Text("Aucun grossiste en attente.", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                } else {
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

                HorizontalDivider(color = FasoSlateBorder)
                Text("Litiges Escrow (${state.disputes.size})", style = MaterialTheme.typography.titleSmall, color = FasoNavy)
                if (state.disputes.isEmpty()) {
                    Text("Aucun litige ouvert.", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                } else {
                    state.disputes.forEach { d ->
                        Surface(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, FasoRed.copy(alpha = 0.4f)), color = FasoWhite, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(d.productTitle, style = MaterialTheme.typography.titleSmall, color = FasoNavy)
                                Text("${formatFcfa(d.totalAmount)} • Réf ${d.paymentReference}", style = MaterialTheme.typography.bodySmall, color = FasoOrangeDark)
                                Text("Acheteur : ${d.buyerName} | Vendeur : ${d.sellerName}", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CompactOutlinedButton("Rembourser", { onResolveDispute(d.id, "refund_buyer") }, borderColor = FasoRed, contentColor = FasoRed, modifier = Modifier.weight(1f))
                                    CompactPrimaryButton("Libérer vendeur", { onResolveDispute(d.id, "release_seller") }, containerColor = FasoGreen, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
