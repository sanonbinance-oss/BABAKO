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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.discountPercent
import com.example.data.formatFcfa
import com.example.data.local.ProductEntity
import com.example.data.openPhoneDialer
import com.example.data.openWhatsAppChat
import com.example.data.shareTextMessage
import android.widget.Toast
import androidx.compose.material.icons.rounded.Star
import androidx.compose.runtime.mutableStateOf
import com.example.data.remote.VendorReviewsResponseDto
import com.example.data.shareWhatsAppStatusPoster
import com.example.ui.components.ProductNetworkImage
import com.example.ui.components.QuantityStepper
import com.example.ui.components.RateVendorDialog
import com.example.ui.components.RoleBadge
import com.example.ui.components.StarRatingBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.FasoRed
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.VerifiedGreenSoft
import com.example.ui.theme.WhatsAppBrand
import com.example.ui.theme.WhatsAppInk

@Composable
fun ProductDetailScreen(
    product: ProductEntity,
    currentUserId: String?,
    vendorReviews: VendorReviewsResponseDto?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onSellerClick: (ProductEntity) -> Unit,
    onSubmitReview: (vendorId: String, rating: Int, comment: String) -> Unit,
    onWhatsappTracked: () -> Unit,
    onDismiss: () -> Unit,
    onAddToCart: (ProductEntity, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    var quantity by remember(product.id) { mutableIntStateOf(1) }
    var showRateDialog by remember { mutableStateOf(false) }
    val displayAvgRating = if (vendorReviews?.vendorId == product.sellerId) vendorReviews.averageRating else product.sellerAvgRating
    val displayReviewCount = if (vendorReviews?.vendorId == product.sellerId) vendorReviews.reviewCount else product.sellerReviewCount
    val canRateSeller = currentUserId != null && currentUserId != product.sellerId
    val hasWholesale = product.wholesalePrice != null && product.wholesalePrice > 0 && product.moq > 0
    val wholesaleApplied = hasWholesale && quantity >= product.moq
    val activeUnitPrice = if (wholesaleApplied) product.wholesalePrice!! else product.unitPrice
    val totalAmount = activeUnitPrice * quantity
    val savings = if (wholesaleApplied) (product.unitPrice - product.wholesalePrice!!) * quantity else 0
    val targetPhone = product.whatsappPhone.ifBlank { product.sellerPhone }

    val shareSummary = remember(product, hasWholesale) {
        val priceLine = if (hasWholesale) {
            "Prix détail : ${formatFcfa(product.unitPrice)}\nPrix gros : ${formatFcfa(product.wholesalePrice!!)} dès ${product.moq} unités"
        } else {
            "Prix : ${formatFcfa(product.unitPrice)}"
        }
        "Découvrez sur BABAKO !\n" +
            "${product.title}\n" +
            "$priceLine\n" +
            "Ville : ${product.sellerCity.ifBlank { "Burkina Faso" }}\n" +
            "Boutique : ${product.sellerName.ifBlank { "Vendeur BABAKO" }}\n" +
            "Contact direct : $targetPhone"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 104.dp)
        ) {
            // Large Hero Photo + floating Back, Favorite & Share buttons
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.05f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shadowElevation = 4.dp
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Retour",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shadowElevation = 4.dp
                        ) {
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier.testTag("detail_favorite_button")
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = if (isFavorite) "Retirer des favoris" else "Ajouter aux favoris",
                                    tint = if (isFavorite) FasoRed else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shadowElevation = 4.dp
                        ) {
                            IconButton(
                                onClick = { shareTextMessage(context, shareSummary) },
                                modifier = Modifier.testTag("detail_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Partager",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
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
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = product.category,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    RoleBadge(product.sellerRole)
                    if (product.sellerVerified) VerifiedBadge()
                }

                // Product Title + Vendor Rating
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StarRatingBadge(
                        averageRating = displayAvgRating,
                        reviewCount = displayReviewCount
                    )
                    if (product.cashOnDelivery) {
                        Surface(
                            color = VerifiedGreenSoft,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, VerifiedGreen.copy(alpha = 0.35f)),
                            modifier = Modifier.testTag("cod_trust_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Payments, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "Paiement à la livraison",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = VerifiedGreen
                                )
                            }
                        }
                    }
                }

                // Pricing Card (Retail + Amber Wholesale)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val promoPct = discountPercent(product.unitPrice, product.originalPrice)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (wholesaleApplied) "Prix gros appliqué" else if (promoPct != null) "Promo Flash" else "Prix détail",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (wholesaleApplied) AmberAccent else if (promoPct != null) FasoRed else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!wholesaleApplied && promoPct != null) {
                                        Surface(color = FasoRed, shape = RoundedCornerShape(999.dp)) {
                                            Text(
                                                text = "-$promoPct%",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = formatFcfa(activeUnitPrice),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = if (wholesaleApplied) AmberAccent else if (promoPct != null) FasoRed else MaterialTheme.colorScheme.primary
                                )
                            }
                            if (wholesaleApplied) {
                                Text(
                                    text = formatFcfa(product.unitPrice),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = TextDecoration.LineThrough
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (promoPct != null && product.originalPrice != null) {
                                Text(
                                    text = formatFcfa(product.originalPrice),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = TextDecoration.LineThrough
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (hasWholesale) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AmberSoft,
                                border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.45f)),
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
                                            color = Color(0xFF1F2937)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quantity Selector + Auto-total + Add to Cart
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Quantité", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Surface(
                                    color = if (product.stockQty > 0) VerifiedGreenSoft else FasoRed.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = if (product.stockQty > 0) "En stock : ${product.stockQty}" else "Rupture de stock",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (product.stockQty > 0) VerifiedGreen else FasoRed,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Total estimé", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = formatFcfa(totalAmount),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        OutlinedButton(
                            onClick = { onAddToCart(product, quantity) },
                            enabled = product.stockQty > 0,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("detail_add_to_cart_button")
                        ) {
                            Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (product.stockQty > 0) "Ajouter au panier ($quantity)" else "Indisponible",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Bonus commercial feature: Calculateur de marge revendeur
                ResellerMarginCalculatorCard(
                    unitCost = activeUnitPrice,
                    quantity = quantity,
                    suggestedResalePrice = maxOf(
                        product.originalPrice ?: 0,
                        product.unitPrice,
                        (activeUnitPrice * 1.25).toInt()
                    )
                )

                // Viral Branded Poster Generator for WhatsApp Status
                Card(
                    onClick = {
                        val ok = shareWhatsAppStatusPoster(context, product)
                        if (!ok) {
                            Toast.makeText(context, "Impossible de générer l'affiche, partage texte ouvert.", Toast.LENGTH_SHORT).show()
                            shareTextMessage(context, shareSummary)
                        }
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, WhatsAppBrand.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_share_status_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = WhatsAppBrand.copy(alpha = 0.2f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = WhatsAppInk, modifier = Modifier.size(20.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Créer une affiche pour Statut WhatsApp",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Image avec photo, prix détail/gros, note vendeur et logo BABAKO",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Clickable Seller Info Card -> SellerStoreScreen
                Card(
                    onClick = { onSellerClick(product) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_seller_store_card")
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
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = product.sellerName.ifBlank { "Boutique BABAKO" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                Text(
                                    text = product.sellerCity.ifBlank { "Burkina Faso" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (product.sellerVerified) {
                                Spacer(Modifier.height(2.dp))
                                VerifiedBadge()
                            }
                        }
                        Text(
                            text = "Voir la boutique",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (canRateSeller) {
                    OutlinedButton(
                        onClick = { showRateDialog = true },
                        border = BorderStroke(1.dp, AmberAccent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("detail_rate_vendor_button")
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Noter ce commerçant", color = AmberDark, fontWeight = FontWeight.Bold)
                    }
                }

                // Description
                if (product.description.isNotBlank()) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Description", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = product.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Sticky Bottom Direct Action Bar: WhatsApp (#25D366) + Appeler (tel:)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                        onWhatsappTracked()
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
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("detail_call_button")
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Appeler",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }

    if (showRateDialog) {
        RateVendorDialog(
            vendorName = product.sellerName.ifBlank { "ce commerçant" },
            onDismiss = { showRateDialog = false },
            onSubmit = { rating, comment ->
                onSubmitReview(product.sellerId, rating, comment)
                showRateDialog = false
            }
        )
    }
}

@Composable
private fun ResellerMarginCalculatorCard(
    unitCost: Int,
    quantity: Int,
    suggestedResalePrice: Int
) {
    var expanded by remember { mutableStateOf(false) }
    var resaleText by remember(unitCost, suggestedResalePrice) {
        mutableStateOf(suggestedResalePrice.toString())
    }
    val resalePrice = resaleText.toIntOrNull() ?: 0
    val totalCost = unitCost.toLong() * quantity.toLong()
    val totalRevenue = resalePrice.toLong() * quantity.toLong()
    val totalProfit = totalRevenue - totalCost
    val marginPct = if (totalCost > 0) ((totalProfit.toDouble() / totalCost.toDouble()) * 100.0).toInt() else 0

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reseller_margin_calculator_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = { expanded = !expanded },
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Calculate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Calculateur de marge revendeur",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (totalProfit > 0) {
                                "Bénéfice estimé : +${formatFcfa(totalProfit.toInt())} ($marginPct%)"
                            } else {
                                "Simulez votre bénéfice pour $quantity unité(s)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (totalProfit > 0) VerifiedGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Réduire" else "Ouvrir",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = resaleText,
                        onValueChange = { resaleText = it.filter(Char::isDigit).take(9) },
                        label = { Text("Mon prix de revente unitaire (FCFA)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("margin_resale_price_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Coût d'achat ($quantity u.)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatFcfa(totalCost.toInt()), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        Surface(
                            color = if (totalProfit >= 0) VerifiedGreenSoft else FasoRed.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    if (totalProfit >= 0) "Bénéfice net (+$marginPct%)" else "Perte estimée",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (totalProfit >= 0) VerifiedGreen else FasoRed
                                )
                                Text(
                                    "${if (totalProfit > 0) "+" else ""}${formatFcfa(totalProfit.toInt())}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (totalProfit >= 0) VerifiedGreen else FasoRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

