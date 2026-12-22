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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.BorderLight
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FasoRed
import com.example.ui.theme.FasoRedSoft
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSlate
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.VerifiedGreenSoft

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
    var selectedSection by remember { mutableStateOf("users") }
    var searchQuery by remember { mutableStateOf("") }

    val filteredUsers = remember(state.users, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) state.users
        else state.users.filter {
            it.fullName.lowercase().contains(q) ||
                it.phone.lowercase().contains(q) ||
                it.city.lowercase().contains(q)
        }
    }

    val filteredProducts = remember(state.products, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) state.products
        else state.products.filter {
            it.title.lowercase().contains(q) ||
                it.sellerName.lowercase().contains(q) ||
                it.category.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = EmeraldPrimary)
                    Text("Administration BABAKO", style = MaterialTheme.typography.headlineSmall, color = InkDark)
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Actualiser", tint = EmeraldPrimary)
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedSection == "users",
                        onClick = { selectedSection = "users" },
                        label = { Text("Vendeurs & Clients (${state.users.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = SurfaceWhite
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = selectedSection == "products",
                        onClick = { selectedSection = "products" },
                        label = { Text("Produits (${state.products.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = SurfaceWhite
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = selectedSection == "stats",
                        onClick = { selectedSection = "stats" },
                        label = { Text("Résumé") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = SurfaceWhite
                        )
                    )
                }
            }

            if (selectedSection != "stats") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            if (selectedSection == "users") "Rechercher nom, téléphone, ville..."
                            else "Rechercher un produit ou vendeur..."
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = EmeraldPrimary) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Effacer", tint = InkMuted)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = BorderLight
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (state.isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                }
            } else if (state.error != null) {
                Text(state.error, color = FasoRed, style = MaterialTheme.typography.bodyMedium)
            } else {
                when (selectedSection) {
                    "users" -> {
                        if (filteredUsers.isEmpty()) {
                            Text("Aucun utilisateur trouvé.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        } else {
                            filteredUsers.forEach { u ->
                                val isSeller = u.role == "merchant" || u.role == "wholesaler"
                                val (subLabel, subBg, subFg) = when (u.subscriptionStatus) {
                                    "active" -> Triple(
                                        "Actif (${u.subscriptionPlan.replaceFirstChar { it.uppercase() }})",
                                        VerifiedGreenSoft,
                                        VerifiedGreen
                                    )
                                    "expired" -> Triple("Expiré / Suspendu", FasoRedSoft, FasoRed)
                                    else -> Triple("Essai 7j", AmberSoft, AmberDark)
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, BorderLight),
                                    color = SurfaceWhite,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        u.fullName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = InkDark,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (u.isVerified) VerifiedBadge(compact = true)
                                                }
                                                Text(
                                                    "${u.phone} • ${u.city}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = InkSlate
                                                )
                                            }
                                            RoleBadge(u.role)
                                        }
                                        if (isSeller) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(color = subBg, shape = RoundedCornerShape(999.dp)) {
                                                    Text(
                                                        subLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = subFg,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                                Text(
                                                    "${u.productsCount} prod." + if (!u.subscriptionExpiresAt.isNullOrBlank()) " • Exp. ${formatShortDate(u.subscriptionExpiresAt)}" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = InkMuted
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                CompactPrimaryButton(
                                                    text = "+1 Mois",
                                                    onClick = { onUpdateSubscription(u.id, "mensuel") },
                                                    containerColor = VerifiedGreen,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                CompactPrimaryButton(
                                                    text = "+1 An",
                                                    onClick = { onUpdateSubscription(u.id, "annuel") },
                                                    containerColor = EmeraldDeep,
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
                                            Text(
                                                "Compte acheteur • ${u.productsCount} annonce(s)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "products" -> {
                        if (filteredProducts.isEmpty()) {
                            Text("Aucun produit trouvé.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        } else {
                            filteredProducts.forEach { p ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, BorderLight),
                                    color = if (p.isActive) SurfaceWhite else SurfaceSubtle,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    p.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = InkDark,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    "${p.sellerName} • ${formatFcfa(p.unitPrice)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = EmeraldPrimary
                                                )
                                            }
                                            Surface(
                                                color = if (p.isActive) VerifiedGreenSoft else FasoRedSoft,
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    if (p.isActive) "Visible" else "Masqué",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (p.isActive) VerifiedGreen else FasoRed,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CompactOutlinedButton(
                                                text = if (p.isActive) "Masquer" else "Réactiver",
                                                onClick = { onModerateProduct(p.id, !p.isActive) },
                                                borderColor = EmeraldPrimary,
                                                contentColor = EmeraldPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                onClick = { onDeleteProduct(p.id) },
                                                shape = RoundedCornerShape(12.dp),
                                                color = FasoRedSoft,
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Supprimer",
                                                        tint = FasoRed,
                                                        modifier = Modifier.size(20.dp)
                                                    )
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
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SurfaceSubtle,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("Activité BABAKO", style = MaterialTheme.typography.titleSmall, color = InkDark)
                                    Text("Utilisateurs inscrits : ${stats.totalUsers}", style = MaterialTheme.typography.bodyMedium, color = InkDark)
                                    Text(
                                        "Abonnements actifs : ${stats.activeSubscriptions} • Essai : ${stats.trialSubscriptions} • Expirés : ${stats.expiredSubscriptions}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSlate
                                    )
                                    Text(
                                        "Produits visibles : ${stats.activeProducts} • Commandes : ${stats.totalOrders}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSlate
                                    )
                                }
                            }
                        }

                        if (state.pendingWholesalers.isNotEmpty()) {
                            HorizontalDivider(color = BorderLight)
                            Text("Grossistes en attente (${state.pendingWholesalers.size})", style = MaterialTheme.typography.titleSmall, color = InkDark)
                            state.pendingWholesalers.forEach { u ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, BorderLight),
                                    color = SurfaceWhite,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(u.fullName, style = MaterialTheme.typography.titleSmall, color = InkDark)
                                            Text("${u.phone} • ${u.city}", style = MaterialTheme.typography.bodySmall, color = InkSlate)
                                        }
                                        CompactPrimaryButton("Vérifier", { onVerifyWholesaler(u.id) }, containerColor = VerifiedGreen)
                                    }
                                }
                            }
                        }

                        if (state.disputes.isNotEmpty()) {
                            HorizontalDivider(color = BorderLight)
                            Text("Signalements (${state.disputes.size})", style = MaterialTheme.typography.titleSmall, color = InkDark)
                            state.disputes.forEach { d ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, FasoRed.copy(alpha = 0.4f)),
                                    color = SurfaceWhite,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(d.productTitle, style = MaterialTheme.typography.titleSmall, color = InkDark)
                                        Text("${formatFcfa(d.totalAmount)} • Réf ${d.paymentReference}", style = MaterialTheme.typography.bodySmall, color = AmberAccent)
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CompactOutlinedButton("Rembourser", { onResolveDispute(d.id, "refund_buyer") }, borderColor = FasoRed, contentColor = FasoRed, modifier = Modifier.weight(1f))
                                            CompactPrimaryButton("Valider vendeur", { onResolveDispute(d.id, "release_seller") }, containerColor = VerifiedGreen, modifier = Modifier.weight(1f))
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
