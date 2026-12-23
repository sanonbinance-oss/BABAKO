package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ProductEntity
import com.example.data.openPhoneDialer
import com.example.data.openWhatsAppChat
import com.example.data.remote.VendorReviewsResponseDto
import com.example.ui.SellerStoreInfo
import com.example.ui.components.RateVendorDialog
import com.example.ui.components.RoleBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.WhatsAppBrand
import com.example.ui.theme.WhatsAppInk
import java.util.Locale

@Composable
fun SellerStoreScreen(
    seller: SellerStoreInfo,
    currentUserId: String?,
    vendorReviews: VendorReviewsResponseDto?,
    allProducts: List<ProductEntity>,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onProductClick: (ProductEntity) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSubmitReview: (vendorId: String, rating: Int, comment: String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showRateDialog by remember { mutableStateOf(false) }

    val storeProducts = remember(allProducts, seller.sellerId) {
        allProducts.filter { it.sellerId == seller.sellerId && it.isActive && it.stockQty > 0 }
    }
    val productRows = remember(storeProducts) { storeProducts.chunked(2) }
    val phone = seller.whatsappPhone.ifBlank { seller.sellerPhone }

    val reviewsData = if (vendorReviews?.vendorId == seller.sellerId) vendorReviews else null
    val avgRating = reviewsData?.averageRating ?: seller.sellerAvgRating
    val reviewCount = reviewsData?.reviewCount ?: seller.sellerReviewCount
    val canRate = currentUserId != null && currentUserId != seller.sellerId

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmeraldDeep)
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = Color.White)
                        }
                        Text("Vitrine Boutique", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }

                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(shape = CircleShape, color = AmberAccent, modifier = Modifier.size(56.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(seller.sellerName, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                                Text(seller.sellerCity, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f))
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RoleBadge(seller.sellerRole)
                                if (seller.sellerVerified) VerifiedBadge()
                            }
                            // Golden Stars Summary in Storefront Header
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (reviewCount > 0) {
                                        "${String.format(Locale.US, "%.1f", avgRating)} ($reviewCount avis)"
                                    } else {
                                        "Aucun avis pour le moment"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFFEF3C7)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                openWhatsAppChat(
                                    context,
                                    phone,
                                    "Bonjour ${seller.sellerName}, je visite votre boutique sur BABAKO et j'aimerais des renseignements."
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppBrand),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.4f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Chat, contentDescription = null, tint = WhatsAppInk, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Contacter sur WhatsApp", color = WhatsAppInk, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                        Button(
                            onClick = { openPhoneDialer(context, phone) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.8f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Appeler", color = Color.White)
                        }
                    }

                    if (canRate) {
                        OutlinedButton(
                            onClick = { showRateDialog = true },
                            border = BorderStroke(1.dp, Color(0xFFFBBF24)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .height(48.dp)
                                .testTag("store_rate_vendor_button")
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Noter ce commerçant", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "${storeProducts.size} produit(s) en stock dans cette boutique",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            items(productRows, key = { row -> row.joinToString("-") { it.id } }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { product ->
                        BentoProductCard(
                            product = product,
                            isFavorite = favoriteIds.contains(product.id),
                            onClick = { onProductClick(product) },
                            onSellerClick = {},
                            onToggleFavorite = { onToggleFavorite(product.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }

            // Customer Reviews Section
            val reviewsList = reviewsData?.reviews.orEmpty()
            item {
                Text(
                    text = "Avis clients ($reviewCount)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            if (reviewsList.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "Soyez le premier à partager votre expérience avec ${seller.sellerName}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(reviewsList, key = { "review_${it.id}" }) { rev ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rev.reviewerName.ifBlank { "Client BABAKO" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    repeat(rev.rating.coerceIn(1, 5)) {
                                        Icon(
                                            Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = Color(0xFFF59E0B),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            if (rev.comment.isNotBlank()) {
                                Text(
                                    text = rev.comment,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRateDialog) {
        RateVendorDialog(
            vendorName = seller.sellerName,
            onDismiss = { showRateDialog = false },
            onSubmit = { rating, comment ->
                onSubmitReview(seller.sellerId, rating, comment)
                showRateDialog = false
            }
        )
    }
}
