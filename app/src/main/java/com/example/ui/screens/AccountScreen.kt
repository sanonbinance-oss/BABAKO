package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.FasoConstants
import com.example.data.UserRole
import com.example.data.formatFcfa
import com.example.data.formatShortDate
import com.example.data.openWhatsAppChat
import com.example.ui.AdminDashboardState
import com.example.ui.FasoUiState
import com.example.ui.components.CompactOutlinedButton
import com.example.ui.components.RoleBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.FasoAmber
import com.example.ui.theme.FasoAmberSoft
import com.example.ui.theme.FasoGreen
import com.example.ui.theme.FasoGreenDark
import com.example.ui.theme.FasoGreenSoft
import com.example.ui.theme.FasoNavy
import com.example.ui.theme.FasoOffWhite
import com.example.ui.theme.FasoOrange
import com.example.ui.theme.FasoRed
import com.example.ui.theme.FasoRedSoft
import com.example.ui.theme.FasoSlate
import com.example.ui.theme.FasoSlateBorder
import com.example.ui.theme.FasoSurfaceAlt
import com.example.ui.theme.FasoWhite

@Composable
fun AccountScreen(
    uiState: FasoUiState,
    adminState: AdminDashboardState,
    onLogin: (phone: String, password: String) -> Unit,
    onRegister: (fullName: String, phone: String, password: String, city: String, role: String) -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
    onCreateProduct: (title: String, category: String, description: String, photoUri: Uri?, whatsappPhone: String, unitPrice: Int, wholesalePrice: Int?, moq: Int, stockQty: Int) -> Unit,
    onUpdateStock: (productId: String, newStock: Int) -> Unit,
    onLoadAdmin: () -> Unit,
    onUpdateSubscription: (userId: String, action: String) -> Unit,
    onModerateProduct: (productId: String, isActive: Boolean) -> Unit,
    onDeleteProduct: (productId: String) -> Unit,
    onVerifyWholesaler: (String) -> Unit,
    onResolveDispute: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val user = uiState.currentUser
    var showAddProductSheet by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAdminSheet by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FasoOffWhite),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FasoNavy)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(FasoOrange),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (user?.role == "wholesaler" || user?.role == "merchant") Icons.Rounded.Storefront else Icons.Rounded.Person,
                                contentDescription = null,
                                tint = FasoWhite
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user?.fullName ?: "Mon Compte BABAKO",
                                style = MaterialTheme.typography.headlineSmall,
                                color = FasoWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (user != null) "${user.phone} • ${user.city}" else "Achetez et vendez facilement au Burkina Faso",
                                style = MaterialTheme.typography.bodySmall,
                                color = FasoWhite.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (user != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RoleBadge(user.role)
                            if (user.isVerified) VerifiedBadge()
                        }
                    }
                }
            }

            if (user == null) {
                item {
                    AuthCard(
                        isLoading = uiState.isAuthLoading,
                        onLogin = onLogin,
                        onRegister = onRegister,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                val role = UserRole.fromKey(user.role)
                val isSeller = role == UserRole.MERCHANT || role == UserRole.WHOLESALER
                val isExpired = isSeller && !user.isSuperAdmin && user.subscriptionStatus == "expired"
                val myProducts = uiState.products.filter { it.sellerId == user.id }

                // Seller Subscription Card (7-day trial / Monthly / Annual / Expired)
                if (isSeller && !user.isSuperAdmin) {
                    item {
                        val expLabel = formatShortDate(user.subscriptionExpiresAt)
                        val (bgColor, fgColor, titleText, descText) = when (user.subscriptionStatus) {
                            "active" -> Quad(
                                FasoGreenSoft,
                                FasoGreenDark,
                                if (user.subscriptionPlan == "annuel") "Abonnement Annuel actif" else "Abonnement Mensuel actif",
                                if (expLabel.isNotBlank()) "Valable jusqu'au $expLabel. Vous pouvez publier vos produits librement." else "Votre boutique est active."
                            )
                            "expired" -> Quad(
                                FasoRedSoft,
                                FasoRed,
                                "Abonnement expiré",
                                "Renouvelez votre abonnement sur WhatsApp pour publier de nouveaux produits."
                            )
                            else -> Quad(
                                FasoAmberSoft,
                                FasoNavy,
                                "Essai gratuit 7 jours actif",
                                if (expLabel.isNotBlank()) "Profitez de votre essai jusqu'au $expLabel pour publier vos produits." else "Profitez de votre essai gratuit pour démarrer votre boutique."
                            )
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = bgColor),
                            border = BorderStroke(1.dp, fgColor.copy(alpha = 0.25f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (user.subscriptionStatus == "active") Icons.Rounded.Verified else Icons.Rounded.WorkspacePremium,
                                        contentDescription = null,
                                        tint = fgColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = titleText,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = fgColor
                                    )
                                }
                                Text(
                                    text = descText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FasoNavy.copy(alpha = 0.85f)
                                )
                                Button(
                                    onClick = {
                                        val msg = "Bonjour BABAKO, je souhaite activer ou renouveler mon abonnement vendeur.\n" +
                                            "Nom : ${user.fullName}\n" +
                                            "Téléphone : ${user.phone}\n" +
                                            "Profil : ${role.shortBadge}"
                                        openWhatsAppChat(context, FasoConstants.SUPPORT_WHATSAPP_PHONE, msg)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("renew_subscription_whatsapp"),
                                    colors = ButtonDefaults.buttonColors(containerColor = FasoGreen),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Chat, contentDescription = null, tint = FasoWhite, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isExpired) "Renouveler sur WhatsApp" else "Souscrire / Prolonger sur WhatsApp",
                                        color = FasoWhite,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                // My Shop / My Listings
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = FasoWhite),
                        border = BorderStroke(1.dp, FasoOrange.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (isSeller) "Ma boutique • ${role.shortBadge}" else "Mes annonces",
                                style = MaterialTheme.typography.titleMedium,
                                color = FasoNavy
                            )
                            Text(
                                text = if (isSeller || role == UserRole.SUPER_ADMIN) {
                                    "${myProducts.size} produit(s) publié(s)"
                                } else {
                                    "${myProducts.size} / ${role.freeQuota} annonce(s) gratuite(s)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = FasoSlate
                            )

                            Button(
                                onClick = { showAddProductSheet = true },
                                enabled = !isExpired,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("publish_product_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = FasoOrange),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Publier un produit", color = FasoWhite)
                            }

                            if (isExpired) {
                                Text(
                                    text = "Publication suspendue : renouvelez votre abonnement ci-dessus pour ajouter un article.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FasoRed
                                )
                            }

                            if (myProducts.isNotEmpty()) {
                                HorizontalDivider(color = FasoSlateBorder)
                                myProducts.forEach { p ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = FasoSurfaceAlt,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = p.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = FasoNavy,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Stock : ${p.stockQty} • ${formatFcfa(p.unitPrice)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = FasoSlate
                                                )
                                            }
                                            CompactOutlinedButton("+10", { onUpdateStock(p.id, p.stockQty + 10) })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Super-Admin Panel (only visible when server confirms founder/admin phone)
                if (user.isSuperAdmin) {
                    item {
                        Button(
                            onClick = {
                                onLoadAdmin()
                                showAdminSheet = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(50.dp)
                                .testTag("open_super_admin_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = FasoNavy),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = FasoOrange)
                            Spacer(Modifier.width(8.dp))
                            Text("Ouvrir Panneau Administration", color = FasoWhite)
                        }
                    }
                }

                // Logout & Privacy
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = FasoWhite),
                        border = BorderStroke(1.dp, FasoSlateBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactOutlinedButton("Déconnexion", onLogout, modifier = Modifier.fillMaxWidth())
                            CompactOutlinedButton(
                                "Politique de Confidentialité",
                                { showPrivacyDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Surface(
                                onClick = { showDeleteConfirm = true },
                                shape = RoundedCornerShape(12.dp),
                                color = FasoRedSoft,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("delete_account_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = FasoRed, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Supprimer définitivement mon compte", color = FasoRed, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            if (user == null) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        TextButton(onClick = { showPrivacyDialog = true }) {
                            Icon(Icons.Rounded.Policy, contentDescription = null, tint = FasoSlate, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Politique de Confidentialité", color = FasoSlate)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "BABAKO • v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = FasoSlate.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
            }
        }
    }

    if (showAddProductSheet && user != null) {
        AddProductProdSheet(
            isSeller = user.role != "individual",
            defaultWhatsappPhone = user.phone,
            onDismiss = { showAddProductSheet = false },
            onSubmit = { title, cat, desc, uri, whatsapp, unit, wholesale, moq, stock ->
                onCreateProduct(title, cat, desc, uri, whatsapp, unit, wholesale, moq, stock)
                showAddProductSheet = false
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Politique de Confidentialité") },
            text = { Text(FasoConstants.PRIVACY_POLICY_TEXT, style = MaterialTheme.typography.bodySmall) },
            confirmButton = { TextButton(onClick = { showPrivacyDialog = false }) { Text("Fermer") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Supprimer définitivement ?") },
            text = {
                Text("Cette action supprime définitivement votre compte, vos annonces et votre panier.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteAccount()
                }) {
                    Text("Confirmer la suppression", color = FasoRed)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Annuler") } }
        )
    }

    if (showAdminSheet) {
        AdminPanelSheet(
            state = adminState,
            onDismiss = { showAdminSheet = false },
            onRefresh = onLoadAdmin,
            onUpdateSubscription = onUpdateSubscription,
            onModerateProduct = onModerateProduct,
            onDeleteProduct = onDeleteProduct,
            onVerifyWholesaler = onVerifyWholesaler,
            onResolveDispute = onResolveDispute
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun AuthCard(
    isLoading: Boolean,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isRegister by remember { mutableStateOf(true) }
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+226") }
    var password by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Ouagadougou") }
    var role by remember { mutableStateOf(UserRole.INDIVIDUAL) }
    var localError by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = FasoWhite),
        border = BorderStroke(1.dp, FasoSlateBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = isRegister,
                    onClick = {
                        if (!isLoading) {
                            isRegister = true
                            localError = null
                        }
                    },
                    label = { Text("Inscription") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FasoOrange,
                        selectedLabelColor = FasoWhite
                    )
                )
                FilterChip(
                    selected = !isRegister,
                    onClick = {
                        if (!isLoading) {
                            isRegister = false
                            localError = null
                        }
                    },
                    label = { Text("Connexion") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FasoNavy,
                        selectedLabelColor = FasoWhite
                    )
                )
            }

            if (isRegister) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; localError = null },
                    enabled = !isLoading,
                    label = { Text("Nom complet ou boutique") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Text("Choisissez votre profil :", style = MaterialTheme.typography.labelLarge, color = FasoNavy)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(UserRole.registerChoices) { r ->
                        FilterChip(
                            selected = role == r,
                            enabled = !isLoading,
                            onClick = { role = r },
                            label = { Text(r.shortBadge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FasoOrange,
                                selectedLabelColor = FasoWhite
                            ),
                            modifier = Modifier.testTag("register_role_${r.key}")
                        )
                    }
                }
                Text(
                    text = if (role == UserRole.INDIVIDUAL) {
                        "Acheteur : commandez directement et discutez sur WhatsApp."
                    } else {
                        "Vendeur : 7 jours d'essai gratuit inclus pour publier vos produits !"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (role == UserRole.INDIVIDUAL) FasoSlate else FasoGreenDark
                )

                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it; localError = null },
                    enabled = !isLoading,
                    label = { Text("Ville ou quartier") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FasoConstants.CITIES.filter { it != "Autre" }) { c ->
                        FilterChip(
                            selected = city.equals(c, ignoreCase = true),
                            enabled = !isLoading,
                            onClick = { city = c },
                            label = { Text(c) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it; localError = null },
                enabled = !isLoading,
                label = { Text("Téléphone (+226...)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; localError = null },
                enabled = !isLoading,
                label = { Text("Mot de passe ou code PIN (min 4 car.)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            localError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = FasoRed)
            }

            if (isLoading) {
                Text(
                    "Connexion en cours, veuillez patienter…",
                    style = MaterialTheme.typography.bodySmall,
                    color = FasoSlate
                )
            }

            Button(
                onClick = {
                    val digitsCount = phone.count(Char::isDigit)
                    if (isRegister) {
                        when {
                            fullName.trim().length < 2 -> localError = "Veuillez saisir votre nom complet ou boutique."
                            digitsCount < 8 -> localError = "Saisissez un numéro de téléphone valide (+226...)."
                            city.trim().length < 2 -> localError = "Veuillez indiquer votre ville ou quartier."
                            password.length < 4 -> localError = "Le mot de passe ou PIN doit contenir au moins 4 caractères."
                            else -> {
                                localError = null
                                onRegister(fullName.trim(), phone.trim(), password, city.trim(), role.key)
                            }
                        }
                    } else {
                        when {
                            digitsCount < 8 -> localError = "Saisissez un numéro de téléphone valide."
                            password.isEmpty() -> localError = "Veuillez saisir votre mot de passe ou PIN."
                            else -> {
                                localError = null
                                onLogin(phone.trim(), password)
                            }
                        }
                    }
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("auth_submit_button"),
                colors = ButtonDefaults.buttonColors(containerColor = FasoOrange),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = FasoWhite, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Veuillez patienter…", color = FasoWhite)
                } else {
                    Text(if (isRegister) "Créer mon compte" else "Se connecter", color = FasoWhite)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddProductProdSheet(
    isSeller: Boolean,
    defaultWhatsappPhone: String,
    onDismiss: () -> Unit,
    onSubmit: (title: String, category: String, description: String, photoUri: Uri?, whatsappPhone: String, unitPrice: Int, wholesalePrice: Int?, moq: Int, stockQty: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Agroalimentaire") }
    var description by remember { mutableStateOf("") }
    var whatsappPhone by remember { mutableStateOf(defaultWhatsappPhone) }
    var unitPrice by remember { mutableStateOf("") }
    var wholesalePrice by remember { mutableStateOf("") }
    var moq by remember { mutableStateOf("5") }
    var stock by remember { mutableStateOf("10") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) selectedUri = uri
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = FasoWhite) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Publier un produit", style = MaterialTheme.typography.headlineSmall, color = FasoNavy)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Nom du produit") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(FasoConstants.CATEGORIES.filter { it != "Tout" }) { c ->
                    FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                }
            }
            CompactOutlinedButton(
                text = if (selectedUri != null) "Photo sélectionnée ✓ (changer)" else "Choisir une photo",
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                borderColor = FasoNavy,
                contentColor = FasoNavy,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = whatsappPhone,
                onValueChange = { whatsappPhone = it },
                label = { Text("Numéro WhatsApp pour commandes (+226...)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = unitPrice,
                onValueChange = { unitPrice = it.filter(Char::isDigit) },
                label = { Text("Prix détail (FCFA)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            if (isSeller) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wholesalePrice,
                        onValueChange = { wholesalePrice = it.filter(Char::isDigit) },
                        label = { Text("Prix gros (FCFA)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = moq,
                        onValueChange = { moq = it.filter(Char::isDigit) },
                        label = { Text("MOQ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
            OutlinedTextField(
                value = stock,
                onValueChange = { stock = it.filter(Char::isDigit) },
                label = { Text("Stock disponible") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            val parsedUnit = unitPrice.toIntOrNull() ?: 0
            val canPublish = title.trim().isNotEmpty() && parsedUnit > 0
            Button(
                onClick = {
                    onSubmit(
                        title.trim(),
                        category,
                        description.trim(),
                        selectedUri,
                        whatsappPhone.trim().ifBlank { defaultWhatsappPhone },
                        parsedUnit,
                        if (isSeller) wholesalePrice.toIntOrNull() else null,
                        if (isSeller) (moq.toIntOrNull() ?: 1).coerceAtLeast(1) else 1,
                        (stock.toIntOrNull() ?: 0).coerceAtLeast(0)
                    )
                },
                enabled = canPublish,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FasoOrange),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Publier le produit", color = FasoWhite)
            }
        }
    }
}
