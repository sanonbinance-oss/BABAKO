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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FasoConstants
import com.example.data.UserRole
import com.example.data.formatFcfa
import com.example.data.local.ProductEntity
import com.example.data.openWhatsAppChat
import com.example.ui.FasoUiState
import com.example.ui.components.BoostedBadge
import com.example.ui.components.CompactOutlinedButton
import com.example.ui.components.CompactPrimaryButton
import com.example.ui.components.ProductNetworkImage
import com.example.ui.components.RoleBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.FasoGreen
import com.example.ui.theme.FasoGreenSoft
import com.example.ui.theme.FasoNavy
import com.example.ui.theme.FasoNavyLight
import com.example.ui.theme.FasoOffWhite
import com.example.ui.theme.FasoOrange
import com.example.ui.theme.FasoOrangeDark
import com.example.ui.theme.FasoSlate
import com.example.ui.theme.FasoSlateBorder
import com.example.ui.theme.FasoSurfaceAlt
import com.example.ui.theme.FasoWhite

@Composable
fun CatalogScreen(
    uiState: FasoUiState,
    onRoleFilterSelected: (String) -> Unit,
    onCitySelected: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onSearchChanged: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenCart: () -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onOrderClick: (ProductEntity) -> Unit,
    onGroupClick: (ProductEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cities = listOf("Toutes") + FasoConstants.CITIES
    val userRole = UserRole.fromKey(uiState.currentUser?.role)
    val canSeeWholesale = userRole == UserRole.MERCHANT || userRole == UserRole.WHOLESALER || userRole == UserRole.SUPER_ADMIN

    Box(
        modifier = modifier.fillMaxSize().background(FasoOffWhite),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(FasoNavy, FasoNavyLight, FasoNavy)))
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(shape = RoundedCornerShape(10.dp), color = FasoOrange, modifier = Modifier.size(36.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Storefront, contentDescription = "BABAKO", tint = FasoWhite, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column {
                                    Text("BABAKO", style = MaterialTheme.typography.headlineSmall, color = FasoWhite)
                                    Text("Le marché direct du Burkina", style = MaterialTheme.typography.labelSmall, color = FasoWhite.copy(alpha = 0.78f))
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onOpenCart, modifier = Modifier.testTag("open_cart_button")) {
                                    BadgedBox(
                                        badge = {
                                            if (uiState.cartItems.isNotEmpty()) {
                                                Badge(containerColor = FasoOrange) {
                                                    Text("${uiState.cartItems.size}", color = FasoWhite)
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.ShoppingCart, contentDescription = "Panier", tint = FasoWhite)
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchChanged,
                            modifier = Modifier.fillMaxWidth().testTag("catalog_search_input"),
                            placeholder = { Text("Rechercher un produit ou vendeur...", color = FasoSlate, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Rechercher", tint = FasoOrange) },
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChanged("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Effacer", tint = FasoSlate)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = FasoWhite,
                                unfocusedContainerColor = FasoWhite,
                                focusedBorderColor = FasoOrange,
                                unfocusedBorderColor = FasoWhite
                            )
                        )
                    }
                }
            }

            // Role filter tabs (Tous, Grossistes, Commerçants, Particuliers)
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(FasoConstants.ROLE_FILTERS) { (key, label) ->
                        val selected = uiState.selectedRoleFilter == key
                        FilterChip(
                            selected = selected,
                            onClick = { onRoleFilterSelected(key) },
                            label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FasoNavy,
                                selectedLabelColor = FasoWhite,
                                containerColor = FasoWhite,
                                labelColor = FasoNavy
                            ),
                            border = FilterChipDefaults.filterChipBorder(true, selected, borderColor = FasoSlateBorder, selectedBorderColor = FasoNavy),
                            modifier = Modifier.testTag("role_filter_$key")
                        )
                    }
                }
            }

            // Category chips
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(FasoConstants.CATEGORIES) { cat ->
                        val selected = uiState.selectedCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = { onCategorySelected(cat) },
                            label = { Text(cat, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FasoOrange,
                                selectedLabelColor = FasoWhite,
                                containerColor = FasoWhite,
                                labelColor = FasoNavy
                            ),
                            border = FilterChipDefaults.filterChipBorder(true, selected, borderColor = FasoSlateBorder, selectedBorderColor = FasoOrange)
                        )
                    }
                }
            }

            // City chips
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(cities) { city ->
                        val selected = uiState.selectedCity == city
                        FilterChip(
                            selected = selected,
                            onClick = { onCitySelected(city) },
                            leadingIcon = {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp), tint = if (selected) FasoWhite else FasoSlate)
                            },
                            label = { Text(city, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FasoNavyLight,
                                selectedLabelColor = FasoWhite,
                                containerColor = FasoSurfaceAlt,
                                labelColor = FasoSlate
                            ),
                            border = null
                        )
                    }
                }
            }

            if (uiState.isSyncing && uiState.filteredProducts.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(color = FasoOrange)
                            Text(
                                text = "Chargement des produits...",
                                style = MaterialTheme.typography.titleMedium,
                                color = FasoNavy
                            )
                        }
                    }
                }
            } else if (uiState.filteredProducts.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = FasoWhite,
                        border = BorderStroke(1.dp, FasoSlateBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = FasoOrange,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Aucun produit disponible pour le moment",
                                style = MaterialTheme.typography.titleMedium,
                                color = FasoNavy
                            )
                            Text(
                                text = "Revenez bientôt ou publiez votre première annonce depuis l'onglet Compte.",
                                style = MaterialTheme.typography.bodySmall,
                                color = FasoSlate
                            )
                        }
                    }
                }
            } else {
                items(uiState.filteredProducts, key = { it.id }) { product ->
                    ProdProductCard(
                        product = product,
                        canSeeWholesale = canSeeWholesale || product.sellerId == uiState.currentUser?.id,
                        onAddToCart = { onAddToCart(product) },
                        onOrderClick = { onOrderClick(product) },
                        onGroupClick = { onGroupClick(product) },
                        onWhatsAppClick = {
                            val targetPhone = product.whatsappPhone.ifBlank { product.sellerPhone }
                            openWhatsAppChat(
                                context,
                                targetPhone,
                                "Bonjour ${product.sellerName}, je souhaite commander sur BABAKO : ${product.title} (${formatFcfa(product.unitPrice)})."
                            )
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProdProductCard(
    product: ProductEntity,
    canSeeWholesale: Boolean,
    onAddToCart: () -> Unit,
    onOrderClick: () -> Unit,
    onGroupClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showWholesale = canSeeWholesale && product.wholesalePrice != null && product.sellerRole == "wholesaler"

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = FasoWhite),
        border = BorderStroke(
            width = if (product.isBoosted) 1.5.dp else 1.dp,
            color = if (product.isBoosted) FasoOrange.copy(alpha = 0.6f) else FasoSlateBorder
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            ) {
                ProductNetworkImage(
                    imageUrl = product.imageUrl,
                    contentDescription = product.title,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (product.isBoosted) BoostedBadge() else Spacer(Modifier.width(1.dp))
                    RoleBadge(roleKey = product.sellerRole)
                }
                Surface(
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                    color = FasoWhite.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "${product.sellerCity} • Stock : ${product.stockQty}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = FasoNavy,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        product.sellerName,
                        style = MaterialTheme.typography.labelLarge,
                        color = FasoSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (product.sellerVerified) {
                        Spacer(Modifier.width(6.dp))
                        VerifiedBadge()
                    }
                }

                Text(product.title, style = MaterialTheme.typography.titleMedium, color = FasoNavy, maxLines = 2, overflow = TextOverflow.Ellipsis)

                Surface(shape = RoundedCornerShape(12.dp), color = FasoSurfaceAlt, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showWholesale) {
                            Column {
                                Text("Prix gros (dès ${product.moq} u.)", style = MaterialTheme.typography.labelSmall, color = FasoOrangeDark)
                                Text(formatFcfa(product.wholesalePrice!!), style = MaterialTheme.typography.titleLarge, color = FasoOrangeDark)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Unitaire", style = MaterialTheme.typography.labelSmall, color = FasoSlate)
                                Text(formatFcfa(product.unitPrice), style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough), color = FasoSlate)
                            }
                        } else {
                            Column {
                                Text("Prix", style = MaterialTheme.typography.labelSmall, color = FasoSlate)
                                Text(formatFcfa(product.unitPrice), style = MaterialTheme.typography.titleLarge, color = FasoOrangeDark)
                            }
                            if (product.sellerRole == "wholesaler") {
                                Text("Tarif gros : Commerçants", style = MaterialTheme.typography.labelSmall, color = FasoSlate)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactPrimaryButton(
                        text = if (product.stockQty > 0) "Commander" else "Rupture",
                        onClick = onOrderClick,
                        enabled = product.stockQty > 0,
                        modifier = Modifier.weight(1f),
                        testTag = "order_btn_${product.id}"
                    )
                    if (product.sellerRole == "wholesaler") {
                        CompactOutlinedButton(
                            text = "Grouper",
                            onClick = onGroupClick,
                            borderColor = FasoNavy,
                            contentColor = FasoNavy,
                            modifier = Modifier.weight(0.75f)
                        )
                    }
                    Surface(
                        onClick = onAddToCart,
                        enabled = product.stockQty > 0,
                        shape = RoundedCornerShape(12.dp),
                        color = FasoSurfaceAlt,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.AddShoppingCart,
                                contentDescription = "Ajouter au panier",
                                tint = if (product.stockQty > 0) FasoNavy else FasoSlate.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Button(
                    onClick = onWhatsAppClick,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("whatsapp_btn_${product.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = FasoGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, tint = FasoWhite, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Commander / Discuter sur WhatsApp", color = FasoWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
