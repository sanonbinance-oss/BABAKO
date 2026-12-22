package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.formatFcfa
import com.example.data.local.ProductEntity
import com.example.data.openPhoneDialer
import com.example.data.openWhatsAppChat
import com.example.data.shareTextMessage
import com.example.ui.components.ProductNetworkImage
import com.example.ui.components.QuantityStepper
import com.example.ui.components.RoleBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.BgClean
import com.example.ui.theme.BorderLight
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSlate
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.WhatsAppBrand
import com.example.ui.theme.WhatsAppInk

@Composable
fun ProductDetailScreen(
    product: ProductEntity,
    onDismiss: () -> Unit,
    onAddToCart: (ProductEntity, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    var quantity by remember(product.id) { mutableIntStateOf(1) }
    val hasWholesale = product.wholesalePrice != null && product.wholesalePrice > 0 && product.moq > 0
    val wholesaleApplied = hasWholesale && quantity >= product.moq
    val activeUnitPrice = if (wholesaleApplied) product.wholesalePrice!! else product.unitPrice
    val totalAmount = activeUnitPrice * quantity
    val savings = if (wholesaleApplied) (product.unitPrice - product.wholesalePrice!!) * quantity else 0
    val targetPhone = product.whatsappPhone.ifBlank { product.sellerPhone }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgClean)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 104.dp)
        ) {
            // Large Hero Photo + floating Back & Share buttons
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.05f)
                    .background(SurfaceSubtle)
            ) {
                ProductNetworkImage(
                    imageUrl = product.imageUrl,
                    contentDescription = product.title,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SurfaceWhite.copy(alpha = 0.92f),
                        shadowElevation = 4.dp
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Retour",
                                tint = InkDark
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = SurfaceWhite.copy(alpha = 0.92f),
                        shadowElevation = 4.dp
                    ) {
                        IconButton(
                            onClick = {
                                val priceLine = if (hasWholesale) {
                                    "${formatFcfa(product.unitPrice)} (Prix gros : ${formatFcfa(product.wholesalePrice!!)} dès ${product.moq} u.)"
                                } else formatFcfa(product.unitPrice)
                                shareTextMessage(
                                    context,
                                    "Découvrez sur BABAKO : ${product.title}\nPrix : $priceLine\nBoutique : ${product.sellerName} (${product.sellerCity})"
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Partager",
                                tint = InkDark
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Badges row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = EmeraldSoft,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = product.category,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    RoleBadge(product.sellerRole)
                    if (product.sellerVerified) VerifiedBadge()
                }

                // Product Title
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkDark
                )

                // Pricing Card (Retail + Amber Wholesale)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = if (wholesaleApplied) "Prix gros appliqué" else "Prix détail",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (wholesaleApplied) AmberDark else InkMuted
                                )
                                Text(
                                    text = formatFcfa(activeUnitPrice),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = if (wholesaleApplied) AmberDark else EmeraldPrimary
                                )
                            }
                            if (wholesaleApplied) {
                                Text(
                                    text = formatFcfa(product.unitPrice),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = TextDecoration.LineThrough
                                    ),
                                    color = InkMuted
                                )
                            }
                        }

                        if (hasWholesale) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AmberSoft,
                                border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = AmberDark, modifier = Modifier.size(18.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Prix Gros : ${formatFcfa(product.wholesalePrice!!)} / unité",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = AmberDark
                                        )
                                        Text(
                                            text = if (wholesaleApplied) {
                                                "Économie totale : ${formatFcfa(savings)} !"
                                            } else {
                                                "Applicable automatiquement dès ${product.moq} unités"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkDark.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quantity Selector + Auto-total + Add to Cart
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Quantité", style = MaterialTheme.typography.titleMedium, color = InkDark)
                                Text(
                                    text = if (product.stockQty > 0) "Stock : ${product.stockQty} dispo" else "En rupture de stock",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (product.stockQty > 0) VerifiedGreen else InkMuted
                                )
                            }
                            QuantityStepper(
                                value = quantity,
                                minValue = 1,
                                maxValue = product.stockQty.coerceAtLeast(1),
                                onValueChange = { quantity = it }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Total estimé", style = MaterialTheme.typography.bodyMedium, color = InkSlate)
                            Text(
                                text = formatFcfa(totalAmount),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = InkDark
                            )
                        }

                        OutlinedButton(
                            onClick = { onAddToCart(product, quantity) },
                            enabled = product.stockQty > 0,
                            border = BorderStroke(1.5.dp, EmeraldPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("detail_add_to_cart_button")
                        ) {
                            Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (product.stockQty > 0) "Ajouter au panier ($quantity)" else "Indisponible",
                                color = EmeraldPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Seller Info Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = EmeraldSoft,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(24.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = product.sellerName.ifBlank { "Boutique BABAKO" },
                                style = MaterialTheme.typography.titleMedium,
                                color = InkDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = InkMuted, modifier = Modifier.size(14.dp))
                                Text(
                                    text = product.sellerCity.ifBlank { "Burkina Faso" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSlate
                                )
                            }
                            if (product.sellerVerified) {
                                Spacer(Modifier.height(2.dp))
                                VerifiedBadge()
                            }
                        }
                    }
                }

                // Description
                if (product.description.isNotBlank()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Description", style = MaterialTheme.typography.titleMedium, color = InkDark)
                            Text(
                                text = product.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSlate
                            )
                        }
                    }
                }
            }
        }

        // Sticky Bottom Direct Action Bar: WhatsApp (#25D366) + Appeler (tel:)
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            color = SurfaceWhite,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, BorderLight)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        val tariffNote = if (wholesaleApplied) " (tarif gros)" else ""
                        val msg = "Bonjour ${product.sellerName}, je suis intéressé(e) sur BABAKO par :\n" +
                            "• ${product.title}\n" +
                            "• Quantité : $quantity$tariffNote\n" +
                            "• Total : ${formatFcfa(totalAmount)}\n" +
                            "Est-il disponible ?"
                        openWhatsAppChat(context, targetPhone, msg)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppBrand),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(50.dp)
                        .testTag("detail_whatsapp_button")
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, tint = WhatsAppInk, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "WhatsApp",
                        color = WhatsAppInk,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }

                Button(
                    onClick = { openPhoneDialer(context, targetPhone) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("detail_call_button")
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Appeler",
                        color = SurfaceWhite,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
