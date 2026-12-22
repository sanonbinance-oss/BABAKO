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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FasoConstants
import com.example.data.UserRole
import com.example.data.formatFcfa
import com.example.data.local.RfqRequestEntity
import com.example.data.openWhatsAppChat
import com.example.ui.FasoUiState
import com.example.ui.components.CompactOutlinedButton
import com.example.ui.components.CompactPrimaryButton
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.FasoGreen
import com.example.ui.theme.FasoGreenDark
import com.example.ui.theme.FasoGreenSoft
import com.example.ui.theme.FasoNavy
import com.example.ui.theme.FasoOffWhite
import com.example.ui.theme.FasoOrange
import com.example.ui.theme.FasoOrangeDark
import com.example.ui.theme.FasoOrangeSoft
import com.example.ui.theme.FasoSlate
import com.example.ui.theme.FasoSlateBorder
import com.example.ui.theme.FasoSurfaceAlt
import com.example.ui.theme.FasoWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RfqScreen(
    uiState: FasoUiState,
    onPublishRfq: (title: String, qty: Int, city: String) -> Unit,
    onSubmitOffer: (rfqId: String, price: Int, delay: String) -> Unit,
    onUnlockOffer: (offerId: String) -> Unit,
    onBuyRfqCredits: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val role = UserRole.fromKey(uiState.currentUser?.role)
    val isSignedIn = uiState.currentUser != null
    val isIndividual = isSignedIn && role == UserRole.INDIVIDUAL
    val isWholesaler = role == UserRole.WHOLESALER || role == UserRole.SUPER_ADMIN
    val canCreateRfq = role == UserRole.MERCHANT || role == UserRole.WHOLESALER || role == UserRole.SUPER_ADMIN

    var showCreateSheet by remember { mutableStateOf(false) }
    var targetRfq by remember { mutableStateOf<RfqRequestEntity?>(null) }

    Box(modifier = modifier.fillMaxSize().background(FasoOffWhite), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().background(FasoNavy).statusBarsPadding().padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.RequestQuote, contentDescription = null, tint = FasoOrange, modifier = Modifier.size(26.dp))
                            Text("Devis Express (RFQ)", style = MaterialTheme.typography.headlineMedium, color = FasoWhite)
                        }
                        if (isWholesaler) {
                            Surface(onClick = onBuyRfqCredits, color = FasoOrange, shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    "${uiState.currentUser?.rfqCredits ?: 0} cr. +",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FasoWhite,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (isIndividual) "Réservé aux Commerçants & Grossistes pour le ravitaillement B2B."
                        else "Publiez vos besoins de stock ou répondez aux appels d'offres vérifiés.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FasoWhite.copy(alpha = 0.8f)
                    )
                    if (isSignedIn && canCreateRfq) {
                        Button(
                            onClick = { showCreateSheet = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_create_rfq_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = FasoOrange),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Publier un besoin express", color = FasoWhite)
                        }
                    }
                }
            }

            if (!isSignedIn || isIndividual) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = FasoWhite,
                        border = BorderStroke(1.dp, FasoSlateBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = FasoOrange, modifier = Modifier.size(34.dp))
                            Text(
                                if (!isSignedIn) "Connexion requise" else "Accès B2B réservé",
                                style = MaterialTheme.typography.titleMedium,
                                color = FasoNavy
                            )
                            Text(
                                if (!isSignedIn) "Connectez-vous en tant que Commerçant ou Grossiste dans l'onglet Compte pour accéder aux Devis Express."
                                else "Votre profil Particulier n'a pas accès aux demandes de devis (RFQ) ni aux tarifs de gros. Créez un compte Commerçant ou Grossiste pour y accéder.",
                                style = MaterialTheme.typography.bodySmall,
                                color = FasoSlate
                            )
                        }
                    }
                }
            } else if (uiState.rfqRequests.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = FasoWhite,
                        border = BorderStroke(1.dp, FasoSlateBorder)
                    ) {
                        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Aucune demande RFQ en cours", style = MaterialTheme.typography.titleMedium, color = FasoNavy)
                            Text("Publiez le premier besoin pour recevoir des offres grossistes.", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                        }
                    }
                }
            } else {
                items(uiState.rfqRequests, key = { it.id }) { rfq ->
                    val offers = uiState.rfqOffers.filter { it.rfqId == rfq.id }
                    val unlocked = offers.any { it.isUnlocked } || rfq.buyerId == uiState.currentUser?.id

                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = FasoWhite),
                        border = BorderStroke(1.dp, FasoSlateBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Surface(color = FasoOrangeSoft, shape = RoundedCornerShape(999.dp)) {
                                    Text("${rfq.desiredQty} u.", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = FasoOrangeDark, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                                }
                                Text(rfq.targetCity, style = MaterialTheme.typography.labelLarge, color = FasoSlate)
                            }
                            Text(rfq.title, style = MaterialTheme.typography.titleMedium, color = FasoNavy)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(rfq.buyerName, style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(if (unlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null, tint = if (unlocked) FasoGreenDark else FasoSlate, modifier = Modifier.size(14.dp))
                                    Text(rfq.buyerPhone, style = MaterialTheme.typography.labelSmall, color = if (unlocked) FasoGreenDark else FasoSlate)
                                }
                            }
                            if (offers.isNotEmpty()) {
                                HorizontalDivider(color = FasoSlateBorder)
                                offers.forEach { offer ->
                                    Surface(shape = RoundedCornerShape(12.dp), color = FasoSurfaceAlt, modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(offer.wholesalerName, style = MaterialTheme.typography.titleSmall, color = FasoNavy)
                                                    if (offer.wholesalerVerified) VerifiedBadge()
                                                }
                                                Text("${formatFcfa(offer.proposedPrice)} • ${offer.deliveryDelay}", style = MaterialTheme.typography.bodySmall, color = FasoOrangeDark)
                                            }
                                            if (offer.isUnlocked) {
                                                CompactPrimaryButton("WhatsApp", {
                                                    openWhatsAppChat(context, rfq.buyerPhone, "Bonjour ${rfq.buyerName}, suite à votre RFQ FasoGros : ${rfq.title}")
                                                }, containerColor = FasoGreen)
                                            } else if (isWholesaler && offer.wholesalerId == uiState.currentUser?.id) {
                                                CompactPrimaryButton("Débloquer", { onUnlockOffer(offer.id) }, containerColor = FasoNavy)
                                            }
                                        }
                                    }
                                }
                            }
                            if (isWholesaler) {
                                CompactOutlinedButton(
                                    text = "Soumettre une offre",
                                    onClick = { targetRfq = rfq },
                                    borderColor = FasoOrange,
                                    contentColor = FasoOrangeDark,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var title by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("20") }
        var city by remember { mutableStateOf(uiState.currentUser?.city ?: "Ouagadougou") }
        ModalBottomSheet(onDismissRequest = { showCreateSheet = false }, sheetState = sheetState, containerColor = FasoWhite) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Nouveau devis express (RFQ)", style = MaterialTheme.typography.headlineSmall, color = FasoNavy)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Produit recherché") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = qty, onValueChange = { qty = it.filter(Char::isDigit) }, label = { Text("Quantité") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FasoConstants.CITIES) { c ->
                        FilterChip(selected = city == c, onClick = { city = c }, label = { Text(c) })
                    }
                }
                Button(onClick = { onPublishRfq(title, qty.toIntOrNull() ?: 1, city); showCreateSheet = false }, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = FasoOrange)) {
                    Text("Publier", color = FasoWhite)
                }
            }
        }
    }

    targetRfq?.let { rfq ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var price by remember { mutableStateOf("") }
        var delay by remember { mutableStateOf("24h via TSR") }
        ModalBottomSheet(onDismissRequest = { targetRfq = null }, sheetState = sheetState, containerColor = FasoWhite) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Répondre à la RFQ", style = MaterialTheme.typography.headlineSmall, color = FasoNavy)
                OutlinedTextField(value = price, onValueChange = { price = it.filter(Char::isDigit) }, label = { Text("Prix proposé (FCFA)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = delay, onValueChange = { delay = it }, label = { Text("Délai / compagnie") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Button(onClick = { onSubmitOffer(rfq.id, price.toIntOrNull() ?: 0, delay); targetRfq = null }, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = FasoNavy)) {
                    Text("Envoyer mon offre", color = FasoWhite)
                }
            }
        }
    }
}
