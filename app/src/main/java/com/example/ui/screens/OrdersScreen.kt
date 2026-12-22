package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FasoConstants
import com.example.data.formatFcfa
import com.example.data.local.OrderEntity
import com.example.data.openExternalUrl
import com.example.data.openWhatsAppChat
import com.example.ui.FasoUiState
import com.example.ui.components.CompactOutlinedButton
import com.example.ui.components.CompactPrimaryButton
import com.example.ui.components.ProductNetworkImage
import com.example.ui.theme.FasoGreen
import com.example.ui.theme.FasoGreenDark
import com.example.ui.theme.FasoGreenSoft
import com.example.ui.theme.FasoNavy
import com.example.ui.theme.FasoOffWhite
import com.example.ui.theme.FasoOrange
import com.example.ui.theme.FasoOrangeDark
import com.example.ui.theme.FasoOrangeSoft
import com.example.ui.theme.FasoRed
import com.example.ui.theme.FasoRedSoft
import com.example.ui.theme.FasoSlate
import com.example.ui.theme.FasoSlateBorder
import com.example.ui.theme.FasoSurfaceAlt
import com.example.ui.theme.FasoWaveBlue
import com.example.ui.theme.FasoWaveSoft
import com.example.ui.theme.FasoWhite

@Composable
fun OrdersScreen(
    uiState: FasoUiState,
    onPayOrder: (orderId: String) -> Unit,
    onShipOrder: (orderId: String, company: String, receiptUrl: String?) -> Unit,
    onConfirmDeliveryPin: (orderId: String, pin: String) -> Unit,
    onReportDispute: (orderId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeUser = uiState.currentUser

    Box(modifier = modifier.fillMaxSize().background(FasoOffWhite), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().background(FasoNavy).statusBarsPadding().padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = FasoOrange, modifier = Modifier.size(26.dp))
                        Text("Mes Commandes", style = MaterialTheme.typography.headlineMedium, color = FasoWhite)
                    }
                    Text(
                        "Finalisez le paiement et la livraison directement avec votre fournisseur sur WhatsApp.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FasoWhite.copy(alpha = 0.8f)
                    )
                }
            }

            if (activeUser == null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = FasoWhite,
                        border = BorderStroke(1.dp, FasoSlateBorder)
                    ) {
                        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = FasoOrange, modifier = Modifier.size(34.dp))
                            Text("Connectez-vous pour suivre vos commandes", style = MaterialTheme.typography.titleMedium, color = FasoNavy)
                            Text("Vos commandes s'affichent ici dès que vous êtes connecté.", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                        }
                    }
                }
            } else if (uiState.orders.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = FasoWhite,
                        border = BorderStroke(1.dp, FasoSlateBorder)
                    ) {
                        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = FasoOrange, modifier = Modifier.size(34.dp))
                            Text("Aucune commande pour le moment", style = MaterialTheme.typography.titleMedium, color = FasoNavy)
                            Text("Parcourez le Catalogue pour passer votre première commande.", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                        }
                    }
                }
            } else {
                items(uiState.orders, key = { it.id }) { order ->
                    DirectOrderCard(
                        order = order,
                        isSeller = order.sellerId == activeUser.id,
                        onShipOrder = { comp, receipt -> onShipOrder(order.id, comp, receipt) },
                        onConfirmPin = { pin -> onConfirmDeliveryPin(order.id, pin) },
                        onDispute = { onReportDispute(order.id) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectOrderCard(
    order: OrderEntity,
    isSeller: Boolean,
    onShipOrder: (String, String?) -> Unit,
    onConfirmPin: (String) -> Unit,
    onDispute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pinInput by remember(order.id) { mutableStateOf("") }
    var carrier by remember(order.id) { mutableStateOf("TSR") }
    var receiptUrl by remember(order.id) { mutableStateOf("") }

    val (label, bg, fg, icon) = when (order.escrowStatus) {
        "pending_payment" -> OrderBadge("En attente de confirmation", FasoOrangeSoft, FasoOrangeDark, Icons.Rounded.Schedule)
        "held_in_escrow" -> OrderBadge("Confirmée", FasoWaveSoft, FasoWaveBlue, Icons.Rounded.CheckCircle)
        "shipped" -> OrderBadge("Expédiée (${order.shippingCompany ?: ""})", FasoWaveSoft, FasoWaveBlue, Icons.Rounded.LocalShipping)
        "delivered" -> OrderBadge("Livrée", FasoGreenSoft, FasoGreenDark, Icons.Rounded.CheckCircle)
        "refunded" -> OrderBadge("Remboursée", FasoSurfaceAlt, FasoSlate, Icons.Rounded.CheckCircle)
        else -> OrderBadge("Signalée", FasoRedSoft, FasoRed, Icons.Rounded.ReportProblem)
    }

    val contactPhone = if (isSeller) order.buyerPhone else order.whatsappPhone.ifBlank { order.sellerPhone }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = FasoWhite),
        border = BorderStroke(1.dp, FasoSlateBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
                        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = fg)
                    }
                }
                Text(order.paymentReference, style = MaterialTheme.typography.labelSmall, color = FasoSlate)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                ProductNetworkImage(order.productImage, order.productTitle, Modifier.size(60.dp).clip(RoundedCornerShape(10.dp)))
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.productTitle, style = MaterialTheme.typography.titleSmall, color = FasoNavy, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${order.quantity} u. • ${formatFcfa(order.totalAmount)}", style = MaterialTheme.typography.titleSmall, color = FasoOrangeDark)
                    Text(if (isSeller) "Acheteur : ${order.buyerName}" else "Fournisseur : ${order.sellerName}", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                }
            }

            if (contactPhone.isNotBlank()) {
                Button(
                    onClick = {
                        openWhatsAppChat(
                            context,
                            contactPhone,
                            "Bonjour ${if (isSeller) order.buyerName else order.sellerName}, au sujet de la commande BABAKO ${order.paymentReference} : ${order.quantity}x ${order.productTitle} (${formatFcfa(order.totalAmount)})."
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FasoGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, tint = FasoWhite, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isSeller) "Contacter l'acheteur sur WhatsApp" else "Finaliser sur WhatsApp", color = FasoWhite)
                }
            }

            if (!order.trackingReceiptUrl.isNullOrBlank()) {
                CompactOutlinedButton(
                    text = "Voir le reçu d'expédition",
                    onClick = { openExternalUrl(context, order.trackingReceiptUrl) },
                    borderColor = FasoWaveBlue,
                    contentColor = FasoWaveBlue,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!isSeller && order.escrowStatus in listOf("held_in_escrow", "shipped")) {
                Surface(color = FasoOrangeSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = FasoOrangeDark, modifier = Modifier.size(16.dp))
                            Text("Code de livraison :", style = MaterialTheme.typography.bodySmall, color = FasoOrangeDark)
                        }
                        Text(order.deliveryCode, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = FasoNavy)
                    }
                }
            }

            if (isSeller && order.escrowStatus == "held_in_escrow") {
                HorizontalDivider(color = FasoSlateBorder)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FasoConstants.SHIPPING_COMPANIES) { comp ->
                        FilterChip(
                            selected = carrier == comp,
                            onClick = { carrier = comp },
                            label = { Text(comp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FasoNavy, selectedLabelColor = FasoWhite)
                        )
                    }
                }
                OutlinedTextField(
                    value = receiptUrl,
                    onValueChange = { receiptUrl = it },
                    label = { Text("Lien reçu transport (optionnel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                CompactPrimaryButton("Marquer expédiée ($carrier)", { onShipOrder(carrier, receiptUrl) }, containerColor = FasoNavy, modifier = Modifier.fillMaxWidth())
            }

            if (!isSeller && order.escrowStatus in listOf("held_in_escrow", "shipped")) {
                HorizontalDivider(color = FasoSlateBorder)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 4) pinInput = it.filter(Char::isDigit) },
                        label = { Text("Code 4 chiffres") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.weight(1f).testTag("pin_input_${order.id}"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = { onConfirmPin(pinInput) },
                        enabled = pinInput.length == 4,
                        modifier = Modifier.height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FasoGreen),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Confirmer", color = FasoWhite)
                    }
                }
            }

            if (order.escrowStatus in listOf("held_in_escrow", "shipped")) {
                CompactOutlinedButton("Signaler un problème", onDispute, contentColor = FasoRed, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

private data class OrderBadge(val label: String, val bg: androidx.compose.ui.graphics.Color, val fg: androidx.compose.ui.graphics.Color, val icon: androidx.compose.ui.graphics.vector.ImageVector)
