package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.FasoConstants
import com.example.data.UserRole
import com.example.data.decodeBitmapFromProductImage
import com.example.data.formatFcfa
import com.example.data.openWhatsAppChat
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import java.util.Locale
import com.example.data.local.CartItemEntity
import com.example.data.local.GroupOrderEntity
import com.example.data.local.ProductEntity
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.FasoAmber
import com.example.ui.theme.FasoAmberSoft
import com.example.ui.theme.FasoGreen
import com.example.ui.theme.FasoGreenDark
import com.example.ui.theme.FasoGreenSoft
import com.example.ui.theme.FasoNavy
import com.example.ui.theme.FasoOrange
import com.example.ui.theme.FasoOrangeDark
import com.example.ui.theme.FasoOrangeSoft
import com.example.ui.theme.FasoRed
import com.example.ui.theme.FasoSlate
import com.example.ui.theme.FasoSlateBorder
import com.example.ui.theme.FasoSurfaceAlt
import com.example.ui.theme.FasoWaveBlue
import com.example.ui.theme.FasoWaveSoft
import com.example.ui.theme.FasoWhite
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.VerifiedGreenSoft
import kotlin.math.roundToInt

@Composable
fun ProductImage(
    imageData: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val trimmed = imageData?.trim().orEmpty()
    val hasBase64 = trimmed.contains("base64,", ignoreCase = true)
    val decodedBitmap = remember(trimmed) {
        if (hasBase64) decodeBitmapFromProductImage(trimmed) else null
    }

    when {
        decodedBitmap != null -> {
            Image(
                bitmap = decodedBitmap.asImageBitmap(),
                contentDescription = contentDescription,
                modifier = modifier.background(FasoSurfaceAlt),
                contentScale = contentScale
            )
        }
        trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true) -> {
            AsyncImage(
                model = trimmed,
                contentDescription = contentDescription,
                modifier = modifier.background(FasoSurfaceAlt),
                contentScale = contentScale
            )
        }
        else -> {
            Box(
                modifier = modifier.background(FasoSurfaceAlt),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Inventory2,
                    contentDescription = contentDescription,
                    tint = FasoSlate.copy(alpha = 0.5f),
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

@Composable
fun ProductNetworkImage(
    imageUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    ProductImage(
        imageData = imageUrl,
        contentDescription = contentDescription,
        modifier = modifier
    )
}

@Composable
fun StarRatingBadge(
    averageRating: Double,
    reviewCount: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val starColor = Color(0xFFD97706)
    val label = if (reviewCount > 0) {
        val avg = String.format(Locale.US, "%.1f", averageRating)
        if (compact) "$avg ($reviewCount)" else "$avg ($reviewCount avis)"
    } else {
        if (compact) "Nouveau" else "Aucun avis"
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = if (reviewCount > 0) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            contentDescription = "Note vendeur",
            tint = starColor,
            modifier = Modifier.size(if (compact) 13.dp else 16.dp)
        )
        Text(
            text = label,
            style = if (compact) MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            else MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (reviewCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun RateVendorDialog(
    vendorName: String,
    initialRating: Int = 5,
    onDismiss: () -> Unit,
    onSubmit: (rating: Int, comment: String) -> Unit
) {
    var selectedRating by remember { mutableIntStateOf(initialRating.coerceIn(1, 5)) }
    var comment by remember { mutableStateOf("") }
    val gold = Color(0xFFF59E0B)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Noter $vendorName",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Appuyez sur une étoile pour donner votre note (1 à 5) :",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (star in 1..5) {
                        IconButton(
                            onClick = { selectedRating = star },
                            modifier = Modifier.testTag("rate_star_$star")
                        ) {
                            Icon(
                                imageVector = if (star <= selectedRating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "$star étoile(s)",
                                tint = if (star <= selectedRating) gold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { if (it.length <= 400) comment = it },
                    label = { Text("Votre avis (optionnel)") },
                    placeholder = { Text("Ex. Livraison rapide à Bobo, produit conforme") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rate_comment_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedRating, comment.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("rate_submit_button")
            ) {
                Text("Valider la note")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

@Composable
fun RoleBadge(roleKey: String, modifier: Modifier = Modifier) {
    val role = UserRole.fromKey(roleKey)
    val (bg, fg) = when (role) {
        UserRole.WHOLESALER -> AmberSoft to AmberDark
        UserRole.MERCHANT -> EmeraldSoft to EmeraldDark
        UserRole.INDIVIDUAL -> FasoSurfaceAlt to FasoSlate
        UserRole.SUPER_ADMIN -> AmberSoft to AmberDark
    }
    Surface(modifier = modifier, color = bg, shape = RoundedCornerShape(999.dp)) {
        Text(
            text = role.shortBadge,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier, compact: Boolean = false) {
    Surface(
        modifier = modifier,
        color = Color(0xFFFEF3C7),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 6.dp else 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                Icons.Rounded.Verified,
                contentDescription = "Vendeur Vérifié / Premium",
                tint = Color(0xFFB45309),
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = if (compact) "Premium" else "Vérifié / Premium",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color(0xFF92400E),
                maxLines = 1
            )
        }
    }
}

@Composable
fun BoostedBadge(modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = AmberAccent, shape = RoundedCornerShape(999.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(Icons.Rounded.Bolt, contentDescription = "En avant", tint = FasoWhite, modifier = Modifier.size(13.dp))
            Text("TOP", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = FasoWhite)
        }
    }
}

@Composable
fun QuantityStepper(
    value: Int,
    minValue: Int = 1,
    maxValue: Int = Int.MAX_VALUE,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, FasoSlateBorder),
        color = FasoWhite
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (value > minValue) onValueChange(value - 1) }) {
                Icon(Icons.Rounded.Remove, contentDescription = "Diminuer", tint = if (value > minValue) FasoNavy else FasoSlate.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
            }
            Text("$value", style = MaterialTheme.typography.titleMedium, color = FasoNavy, modifier = Modifier.padding(horizontal = 6.dp))
            IconButton(onClick = { if (value < maxValue) onValueChange(value + 1) }) {
                Icon(Icons.Rounded.Add, contentDescription = "Augmenter", tint = if (value < maxValue) FasoOrange else FasoSlate.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EscrowOrderSheet(
    product: ProductEntity,
    canSeeWholesale: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (quantity: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val startQty = if (canSeeWholesale && product.wholesalePrice != null) product.moq.coerceAtMost(product.stockQty.coerceAtLeast(1)) else 1
    var quantity by remember(product.id) { mutableIntStateOf(startQty) }

    val applyWholesale = canSeeWholesale && product.wholesalePrice != null && quantity >= product.moq
    val unitPrice = if (applyWholesale) product.wholesalePrice!! else product.unitPrice
    val subtotal = unitPrice * quantity

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = FasoWhite) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Commander ce produit", style = MaterialTheme.typography.headlineSmall, color = FasoNavy)
            Text(product.title, style = MaterialTheme.typography.bodyMedium, color = FasoSlate, maxLines = 2, overflow = TextOverflow.Ellipsis)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Stock dispo : ${product.stockQty}", style = MaterialTheme.typography.titleSmall, color = FasoNavy)
                    if (canSeeWholesale && product.wholesalePrice != null) {
                        Text(
                            if (applyWholesale) "Tarif GROS appliqué" else "Dès ${product.moq} u. pour le tarif gros",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (applyWholesale) FasoGreenDark else FasoOrangeDark
                        )
                    }
                }
                QuantityStepper(
                    value = quantity,
                    minValue = 1,
                    maxValue = product.stockQty.coerceAtLeast(1),
                    onValueChange = { quantity = it }
                )
            }

            Surface(shape = RoundedCornerShape(12.dp), color = FasoSurfaceAlt, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Prix unitaire", style = MaterialTheme.typography.bodyMedium, color = FasoSlate)
                        Text(formatFcfa(unitPrice), style = MaterialTheme.typography.titleSmall, color = FasoNavy)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total estimé", style = MaterialTheme.typography.titleMedium, color = FasoNavy)
                        Text(formatFcfa(subtotal), style = MaterialTheme.typography.titleLarge, color = FasoOrangeDark)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = FasoGreen, modifier = Modifier.size(18.dp))
                Text(
                    "Paiement direct avec le fournisseur (à la livraison ou par Mobile Money).",
                    style = MaterialTheme.typography.bodySmall,
                    color = FasoSlate
                )
            }

            Button(
                onClick = { onConfirm(quantity) },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_order_button"),
                colors = ButtonDefaults.buttonColors(containerColor = FasoOrange),
                shape = RoundedCornerShape(14.dp),
                enabled = product.stockQty >= 1
            ) {
                Text("Confirmer la commande (${formatFcfa(subtotal)})", color = FasoWhite)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartBottomSheet(
    items: List<CartItemEntity>,
    onDismiss: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onCheckout: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val total = items.sumOf { item ->
        val u = if (item.wholesalePrice != null && item.quantity >= item.moq) item.wholesalePrice else item.unitPrice
        u * item.quantity
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = FasoWhite) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = FasoOrange)
                Text("Mon Panier (${items.size})", style = MaterialTheme.typography.headlineSmall, color = FasoNavy)
            }
            if (items.isEmpty()) {
                Text("Votre panier est vide.", style = MaterialTheme.typography.bodyMedium, color = FasoSlate)
            } else {
                items.forEach { item ->
                    Surface(shape = RoundedCornerShape(12.dp), color = FasoSurfaceAlt, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProductNetworkImage(
                                imageUrl = item.imageUrl,
                                contentDescription = item.title,
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, color = FasoNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val u = if (item.wholesalePrice != null && item.quantity >= item.moq) item.wholesalePrice else item.unitPrice
                                Text("${item.quantity} × ${formatFcfa(u)} • ${item.sellerName}", style = MaterialTheme.typography.bodySmall, color = FasoOrangeDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onRemoveItem(item.productId) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Retirer", tint = FasoRed)
                            }
                        }
                    }
                }
                HorizontalDivider(color = FasoSlateBorder)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total estimé", style = MaterialTheme.typography.titleMedium, color = FasoNavy)
                    Text(formatFcfa(total), style = MaterialTheme.typography.titleLarge, color = FasoOrangeDark)
                }
                Button(
                    onClick = onCheckout,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("checkout_cart_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = FasoOrange),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Passer la commande", color = FasoWhite)
                }
                val firstSellerPhone = items.firstOrNull {
                    it.whatsappPhone.isNotBlank() || it.sellerPhone.isNotBlank()
                }?.let { it.whatsappPhone.ifBlank { it.sellerPhone } }
                if (!firstSellerPhone.isNullOrBlank()) {
                    Button(
                        onClick = {
                            val lines = items.joinToString("\n") { item ->
                                val u = if (item.wholesalePrice != null && item.quantity >= item.moq) item.wholesalePrice else item.unitPrice
                                "- ${item.quantity}x ${item.title} (${formatFcfa(u * item.quantity)})"
                            }
                            openWhatsAppChat(
                                context,
                                firstSellerPhone,
                                "Bonjour, je souhaite commander sur BABAKO :\n$lines\nTotal estimé : ${formatFcfa(total)}"
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("whatsapp_cart_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = FasoGreen),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Commander sur WhatsApp", color = FasoWhite)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateGroupOrderSheet(
    product: ProductEntity,
    onDismiss: () -> Unit,
    onConfirm: (targetQty: Int, initialQty: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var targetQty by remember(product.id) { mutableIntStateOf((product.moq * 2).coerceAtLeast(10)) }
    var initialQty by remember(product.id) { mutableIntStateOf(1) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = FasoWhite) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Lancer un Achat Groupé", style = MaterialTheme.typography.headlineSmall, color = FasoNavy)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Objectif du lot", style = MaterialTheme.typography.titleSmall, color = FasoNavy)
                QuantityStepper(value = targetQty, minValue = 2, onValueChange = {
                    targetQty = it
                    if (initialQty > it) initialQty = it
                })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Ma part initiale", style = MaterialTheme.typography.titleSmall, color = FasoNavy)
                QuantityStepper(value = initialQty, minValue = 1, maxValue = targetQty, onValueChange = { initialQty = it })
            }
            Button(
                onClick = { onConfirm(targetQty, initialQty) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FasoNavy),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Ouvrir l'achat groupé", color = FasoWhite)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinGroupOrderSheet(
    groupOrder: GroupOrderEntity,
    onDismiss: () -> Unit,
    onConfirm: (qty: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val remaining = (groupOrder.targetQty - groupOrder.currentQty).coerceAtLeast(1)
    var qty by remember(groupOrder.id) { mutableIntStateOf(1) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = FasoWhite) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Rejoindre le lot", style = MaterialTheme.typography.headlineSmall, color = FasoNavy)
            Text("${groupOrder.productTitle} • Reste $remaining u.", style = MaterialTheme.typography.bodyMedium, color = FasoSlate)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Quantité", style = MaterialTheme.typography.titleSmall, color = FasoNavy)
                QuantityStepper(value = qty, minValue = 1, maxValue = remaining, onValueChange = { qty = it })
            }
            Button(
                onClick = { onConfirm(qty) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FasoOrange),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Confirmer (${formatFcfa(qty * groupOrder.wholesalePrice)})", color = FasoWhite)
            }
        }
    }
}

@Composable
fun CompactPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = FasoOrange,
    contentColor: Color = FasoWhite,
    enabled: Boolean = true,
    testTag: String = ""
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(48.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun CompactOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color = FasoSlateBorder,
    contentColor: Color = FasoNavy,
    testTag: String = ""
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .height(48.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, borderColor),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
