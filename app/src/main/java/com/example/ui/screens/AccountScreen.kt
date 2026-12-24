package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.data.FasoConstants
import com.example.data.ReceiptInput
import com.example.data.UserRole
import com.example.data.daysRemainingFromIso
import com.example.data.discountPercent
import com.example.data.formatFcfa
import com.example.data.formatShortDate
import com.example.data.generateAndSharePdfReceipt
import com.example.data.openWhatsAppChat
import com.example.data.shareWhatsAppStatusPoster
import com.example.data.local.ProductEntity
import com.example.ui.FasoUiState
import com.example.ui.components.CompactOutlinedButton
import com.example.ui.components.ProductImage
import com.example.ui.components.RoleBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FasoRed
import com.example.ui.theme.FasoRedSoft
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.VerifiedGreenSoft
import com.example.ui.theme.WhatsAppBrand
import com.example.ui.theme.WhatsAppInk
import java.io.File

@Composable
fun AccountScreen(
    uiState: FasoUiState,
    onLogin: (phone: String, password: String) -> Unit,
    onRegister: (fullName: String, phone: String, password: String, city: String, role: String) -> Unit,
    onClearAuthError: () -> Unit,
    onRedeemCode: (code: String) -> Unit,
    onClearRedeemFeedback: () -> Unit,
    onSubmitSubscriptionRequest: (planCode: String, paymentMethod: String, paymentReference: String) -> Unit,
    onRefreshSubscriptionRequests: () -> Unit,
    onClearSubRequestFeedback: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
    onCreateProduct: (title: String, category: String, description: String, photoUri: Uri?, whatsappPhone: String, unitPrice: Int, wholesalePrice: Int?, originalPrice: Int?, cashOnDelivery: Boolean, moq: Int, stockQty: Int) -> Unit,
    onEditProduct: (productId: String, title: String, category: String, description: String, newPhotoUri: Uri?, whatsappPhone: String, unitPrice: Int, wholesalePrice: Int?, originalPrice: Int?, cashOnDelivery: Boolean, moq: Int, stockQty: Int) -> Unit,
    onDeleteProduct: (productId: String) -> Unit,
    onUpdateStock: (productId: String, newStock: Int) -> Unit,
    onOpenOrders: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenPremium: () -> Unit,
    onRefreshProfile: () -> Unit,
    onToggleDarkMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val user = uiState.currentUser
    var showAddProductSheet by remember { mutableStateOf(false) }

    LaunchedEffect(user?.id) {
        if (user != null) {
            onRefreshProfile()
        }
    }
    var productToEdit by remember { mutableStateOf<ProductEntity?>(null) }
    var productToDelete by remember { mutableStateOf<ProductEntity?>(null) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPdfReceiptDialog by remember { mutableStateOf(false) }
    var activationCodeInput by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmeraldDeep)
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
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(AmberAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (user?.role == "wholesaler" || user?.role == "merchant") Icons.Rounded.Storefront else Icons.Rounded.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user?.fullName ?: "Mon Compte BABAKO",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (user != null) "${user.phone} • ${user.city}" else "Achetez et vendez facilement au Burkina Faso",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onToggleDarkMode,
                            modifier = Modifier.testTag("account_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (uiState.darkModeEnabled) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Changer le thème",
                                tint = Color.White
                            )
                        }
                    }
                    if (user != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RoleBadge(user.role)
                            if (user.hasActivePremium || user.isVerified) VerifiedBadge()
                        }
                    }
                }
            }

            if (user == null) {
                item {
                    AuthCard(
                        isLoading = uiState.isAuthLoading,
                        serverError = uiState.authError,
                        onClearError = onClearAuthError,
                        onLogin = onLogin,
                        onRegister = onRegister,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                val role = UserRole.fromKey(user.role)
                val isSeller = role == UserRole.MERCHANT || role == UserRole.WHOLESALER
                val liveDays = user.effectivePremiumExpiry?.let { daysRemainingFromIso(it) }
                val daysLeft = liveDays ?: user.daysRemaining
                val pendingSubCount = uiState.mySubscriptionRequests.count { it.status == "pending" }

                // Prominent Golden Premium CTA (always visible at top of Profil / Ma Boutique for every connected user)
                item {
                    PremiumGoldCtaBanner(
                        user = user,
                        pendingRequestsCount = pendingSubCount,
                        onClick = onOpenPremium,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        testTag = "account_top_open_premium_button"
                    )
                }

                // PDF Receipt Generator Button for sellers (Premium feature)
                if (isSeller) {
                    item {
                        Button(
                            onClick = {
                                if (user.hasActivePremium || user.isSuperAdmin) {
                                    showPdfReceiptDialog = true
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Le générateur de reçus PDF est réservé aux vendeurs Premium.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onOpenPremium()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (user.hasActivePremium || user.isSuperAdmin) EmeraldPrimary else Color(0xFF475569)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (user.hasActivePremium || user.isSuperAdmin) {
                                    "Générer un reçu PDF (WhatsApp)"
                                } else {
                                    "Reçu PDF (Réservé Premium)"
                                },
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                val isExpired = isSeller && !user.hasActivePremium &&
                    (user.subscriptionStatus == "expired" || (!user.effectivePremiumExpiry.isNullOrBlank() && daysLeft <= 0))
                val isExpiringSoon = user.hasActivePremium && !user.isSuperAdmin && daysLeft in 1..3
                val myProducts = uiState.products.filter { it.sellerId == user.id }
                val activeProductsCount = myProducts.count { it.isActive }
                val reachedFreeLimit = !user.hasActivePremium && activeProductsCount >= 5
                val totalViews = myProducts.sumOf { it.viewsCount }
                val totalWaClicks = myProducts.sumOf { it.whatsappClicks }
                val conversionRate = if (totalViews > 0) (totalWaClicks * 100.0 / totalViews) else 0.0

                // Orange 3-day Expiry Warning Banner
                if (isExpiringSoon) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("expiry_warning_banner"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7ED)),
                            border = BorderStroke(1.5.dp, Color(0xFFEA580C))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = Color(0xFFEA580C),
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = "Votre abonnement Premium expire dans $daysLeft jour(s) — Renouveler maintenant",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF9A3412)
                                    )
                                }
                                Button(
                                    onClick = {
                                        val msg = "Bonjour BABAKO, mon abonnement expire dans $daysLeft jour(s). Je souhaite renouveler mon code Premium.\n" +
                                            "Nom : ${user.fullName}\nTéléphone : ${user.phone}"
                                        openWhatsAppChat(context, FasoConstants.SUPPORT_WHATSAPP_PHONE, msg)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Renouveler via WhatsApp", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Seller Subscription Card (Essai 7j / Premium Actif / Plan de Base Gratuit)
                if (isSeller && !user.isSuperAdmin) {
                    item {
                        val expLabel = formatShortDate(user.effectivePremiumExpiry)
                        val (bgColor, fgColor, titleText, descText) = when {
                            isExpired -> SubUiState(
                                MaterialTheme.colorScheme.surfaceVariant,
                                Color(0xFF475569),
                                "Plan de Base (Gratuit) actif",
                                "Abonnement expiré : limite de 5 produits actifs, sans badge Vérifié / Premium ni priorité catalogue. Passez Premium ci-dessous !"
                            )
                            user.hasActivePremium -> SubUiState(
                                VerifiedGreenSoft,
                                VerifiedGreen,
                                "Premium ${user.subscriptionPlan} actif ($daysLeft j restants)",
                                if (expLabel.isNotBlank()) "Valable jusqu'au $expLabel • Produits illimités, badge doré Vérifié / Premium, priorité catalogue et statistiques avancées." else "Boutique vérifiée et prioritaire."
                            )
                            else -> SubUiState(
                                AmberSoft,
                                Color(0xFF92400E),
                                "Plan Gratuit actif",
                                "Limité à 5 produits actifs. Passez Premium pour débloquer les publications illimitées, la priorité d'affichage, le badge doré et les statistiques."
                            )
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = bgColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            border = BorderStroke(1.dp, fgColor.copy(alpha = 0.28f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (user.hasActivePremium) Icons.Rounded.Verified else Icons.Rounded.WorkspacePremium,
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
                                    color = Color(0xFF1F2937)
                                )
                                Text(
                                    text = "Tarifs officiels BABAKO Premium",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FasoConstants.PREMIUM_PLANS.chunked(2).forEach { rowPlans ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowPlans.forEach { plan ->
                                                val isVip = plan.name == "1 An"
                                                val isPopular = plan.name == "3 Mois"
                                                Surface(
                                                    onClick = onOpenPremium,
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(
                                                        width = if (isVip || isPopular) 1.5.dp else 1.dp,
                                                        color = if (isVip) VerifiedGreen else if (isPopular) AmberAccent else MaterialTheme.colorScheme.outline
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("premium_plan_${plan.durationDays}")
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = plan.name,
                                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            )
                                                            Surface(
                                                                color = if (isVip) VerifiedGreenSoft else AmberSoft,
                                                                shape = RoundedCornerShape(999.dp)
                                                            ) {
                                                                Text(
                                                                    text = plan.badge,
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                                    color = if (isVip) VerifiedGreen else Color(0xFF92400E),
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                                    maxLines = 1
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = formatFcfa(plan.priceFcfa),
                                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                            color = if (isVip) VerifiedGreen else MaterialTheme.colorScheme.primary
                                                        )
                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = formatFcfa(plan.oldPriceFcfa),
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = 10.sp,
                                                                    textDecoration = TextDecoration.LineThrough
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            Text(
                                                                text = "-${formatFcfa(plan.savingsFcfa)}",
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = 9.5.sp,
                                                                    fontWeight = FontWeight.Bold
                                                                ),
                                                                color = FasoRed
                                                            )
                                                        }
                                                        if (plan.monthlyNote != null) {
                                                            Text(
                                                                text = plan.monthlyNote,
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = 9.5.sp,
                                                                    fontWeight = FontWeight.SemiBold
                                                                ),
                                                                color = VerifiedGreen
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                Button(
                                    onClick = onOpenPremium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("open_premium_request_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    val pendingCount = uiState.mySubscriptionRequests.count { it.status == "pending" }
                                    Text(
                                        text = if (pendingCount > 0) "Premium / Abonnement (En attente)" else "Premium / Abonnement",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                                OutlinedButton(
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
                                    border = BorderStroke(1.dp, WhatsAppBrand),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Chat, contentDescription = null, tint = WhatsAppInk, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Assistance rapide WhatsApp",
                                        color = WhatsAppInk,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }

                // Activation Code (Voucher) Redemption Card for Merchants & Wholesalers
                if (isSeller && !user.isSuperAdmin) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("voucher_redeem_card"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(20.dp))
                                    Text(
                                        text = "Activer un code Premium",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "Saisissez le code reçu après paiement (ex : BBK-8492-3105) pour activer immédiatement votre abonnement.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = activationCodeInput,
                                    onValueChange = {
                                        activationCodeInput = it.uppercase()
                                        onClearRedeemFeedback()
                                    },
                                    enabled = !uiState.isRedeemingCode,
                                    label = { Text("Saisir un code d'activation") },
                                    placeholder = { Text("BBK-XXXX-XXXX") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("voucher_code_input"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary)
                                )

                                uiState.redeemError?.let { err ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = FasoRedSoft,
                                        border = BorderStroke(1.dp, FasoRed.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = FasoRed, modifier = Modifier.size(18.dp))
                                            Text(err, style = MaterialTheme.typography.bodySmall, color = FasoRed)
                                        }
                                    }
                                }
                                uiState.redeemMessage?.let { msg ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = VerifiedGreenSoft,
                                        border = BorderStroke(1.dp, VerifiedGreen.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(18.dp))
                                            Text(msg, style = MaterialTheme.typography.bodySmall, color = VerifiedGreen)
                                        }
                                    }
                                }

                                Button(
                                    onClick = { onRedeemCode(activationCodeInput) },
                                    enabled = !uiState.isRedeemingCode && activationCodeInput.trim().length >= 6,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("redeem_voucher_button")
                                ) {
                                    if (uiState.isRedeemingCode) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Activation…", color = MaterialTheme.colorScheme.onPrimary)
                                    } else {
                                        Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Activer mon abonnement", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // My Shop / Listings with 2027 Views & WhatsApp Clicks Stats
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (isSeller) "Ma Boutique • ${role.shortBadge}" else "Mes annonces",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    user.isSuperAdmin || user.hasActivePremium -> "${myProducts.size} produit(s) publié(s) • Illimité (Premium)"
                                    else -> "$activeProductsCount / 5 produits actifs (Compte gratuit)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Global Boutique Analytics Summary
                            if (myProducts.isNotEmpty()) {
                                if (user.hasActivePremium) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                                                Icon(Icons.Rounded.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
                                                Text("$totalViews", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = MaterialTheme.colorScheme.onPrimaryContainer)
                                                Text("Vues", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp),
                                            color = WhatsAppBrand.copy(alpha = 0.16f)
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                                                Icon(Icons.Rounded.Chat, contentDescription = null, tint = WhatsAppInk, modifier = Modifier.size(16.dp))
                                                Text("$totalWaClicks", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = MaterialTheme.colorScheme.onSurface)
                                                Text("WhatsApp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp),
                                            color = AmberSoft
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                                                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(16.dp))
                                                Text(
                                                    text = String.format(java.util.Locale.FRANCE, "%.1f%%", conversionRate),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = Color(0xFF92400E)
                                                )
                                                Text("Conversion", style = MaterialTheme.typography.labelSmall, color = Color(0xFF92400E))
                                            }
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .blur(7.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                                Column(modifier = Modifier.padding(10.dp)) {
                                                    Text("248", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                                                    Text("Vues", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), color = WhatsAppBrand.copy(alpha = 0.16f)) {
                                                Column(modifier = Modifier.padding(10.dp)) {
                                                    Text("39", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                                                    Text("WhatsApp", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), color = AmberSoft) {
                                                Column(modifier = Modifier.padding(10.dp)) {
                                                    Text("15,7%", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                                                    Text("Conversion", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                        Surface(
                                            onClick = onOpenPremium,
                                            color = Color(0xFFFFFBEB).copy(alpha = 0.88f),
                                            border = BorderStroke(1.dp, AmberAccent),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .matchParentSize()
                                                .testTag("unlock_premium_stats_button")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = "Statistiques avancées verrouillées • Passer Premium",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = Color(0xFF92400E),
                                                    maxLines = 2
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { showAddProductSheet = true },
                                enabled = !reachedFreeLimit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("publish_product_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Publier un produit", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                            }

                            if (reachedFreeLimit) {
                                Surface(
                                    onClick = onOpenPremium,
                                    shape = RoundedCornerShape(12.dp),
                                    color = AmberSoft,
                                    border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Limite atteinte (5/5 produits actifs en compte gratuit). Touchez ici pour passer Premium et publier en illimité !",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFF92400E),
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            if (myProducts.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                myProducts.forEach { p ->
                                    val inStock = p.isActive && p.stockQty > 0
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ProductImage(
                                                    imageData = p.imageUrl,
                                                    contentDescription = p.title,
                                                    modifier = Modifier
                                                        .size(62.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                )
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Text(
                                                        text = p.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = formatFcfa(p.unitPrice),
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Surface(
                                                        color = if (inStock) VerifiedGreenSoft else FasoRedSoft,
                                                        shape = RoundedCornerShape(999.dp)
                                                    ) {
                                                        Text(
                                                            text = if (inStock) "En stock : ${p.stockQty}" else "Rupture de stock",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = if (inStock) VerifiedGreen else FasoRed,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                CompactOutlinedButton(
                                                    text = if (inStock) "En stock" else "Épuisé",
                                                    onClick = { onUpdateStock(p.id, if (inStock) 0 else 10) },
                                                    borderColor = if (inStock) VerifiedGreen else FasoRed,
                                                    contentColor = if (inStock) VerifiedGreen else FasoRed,
                                                    testTag = "toggle_stock_${p.id}"
                                                )
                                            }
                                            if (user.hasActivePremium) {
                                                val pConv = if (p.viewsCount > 0) (p.whatsappClicks * 100.0 / p.viewsCount) else 0.0
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                                    Text(
                                                        text = "${p.viewsCount} vues • ${p.whatsappClicks} clics • ${String.format(java.util.Locale.FRANCE, "%.1f%%", pConv)} conv.",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = VerifiedGreen
                                                    )
                                                }
                                            } else {
                                                Surface(
                                                    onClick = onOpenPremium,
                                                    color = AmberSoft,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFF92400E), modifier = Modifier.size(14.dp))
                                                        Text(
                                                            text = "Statistiques verrouillées • Passer Premium pour débloquer",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = Color(0xFF92400E),
                                                            maxLines = 2
                                                        )
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { productToEdit = p },
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("edit_product_${p.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Edit,
                                                        contentDescription = "Modifier / Remplacer",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        "Modifier / Remplacer",
                                                        color = MaterialTheme.colorScheme.primary,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                OutlinedButton(
                                                    onClick = { productToDelete = p },
                                                    border = BorderStroke(1.dp, FasoRed),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .testTag("delete_product_${p.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Supprimer",
                                                        tint = FasoRed,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        "Supprimer",
                                                        color = FasoRed,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick shortcuts: Orders & Favorites
                item {
                    Card(
                        onClick = onOpenOrders,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(40.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column {
                                    Text("Mes commandes", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${uiState.orders.size} commande(s) enregistrée(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text("Voir →", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                item {
                    Card(
                        onClick = onOpenFavorites,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(shape = CircleShape, color = FasoRedSoft, modifier = Modifier.size(40.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = FasoRed, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column {
                                    Text("Mes favoris", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${uiState.favoriteIds.size} produit(s) sauvegardé(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text("Voir →", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                // Logout & Privacy
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                            Icon(Icons.Rounded.Policy, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Politique de Confidentialité", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "BABAKO • v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }
    }

    if (showAddProductSheet && user != null) {
        AddProductProdSheet(
            isSeller = user.role != "individual",
            defaultWhatsappPhone = user.phone,
            onDismiss = { showAddProductSheet = false },
            onSubmit = { title, cat, desc, uri, whatsapp, unit, wholesale, originalPrice, cod, moq, stock ->
                onCreateProduct(title, cat, desc, uri, whatsapp, unit, wholesale, originalPrice, cod, moq, stock)
                showAddProductSheet = false
            }
        )
    }

    productToEdit?.let { prod ->
        EditProductDialog(
            product = prod,
            isSeller = user != null && user.role != "individual",
            onDismiss = { productToEdit = null },
            onSave = { title, cat, desc, newUri, whatsapp, unit, wholesale, originalPrice, cod, moq, stock ->
                onEditProduct(prod.id, title, cat, desc, newUri, whatsapp, unit, wholesale, originalPrice, cod, moq, stock)
                productToEdit = null
            }
        )
    }

    productToDelete?.let { prod ->
        AlertDialog(
            onDismissRequest = { productToDelete = null },
            title = { Text("Supprimer ce produit ?") },
            text = {
                Text(
                    "Voulez-vous vraiment supprimer définitivement ce produit ?\n\n« ${prod.title} »",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = prod.id
                        productToDelete = null
                        onDeleteProduct(id)
                    },
                    modifier = Modifier.testTag("confirm_delete_product_button")
                ) {
                    Text("Supprimer définitivement", color = FasoRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { productToDelete = null }) {
                    Text("Annuler")
                }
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
            text = { Text("Cette action supprime définitivement votre compte, vos annonces et votre panier.") },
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

    if (showPdfReceiptDialog && user != null) {
        PdfReceiptDialog(
            shopName = user.fullName,
            sellerPhone = user.phone,
            sellerCity = user.city,
            myProducts = uiState.products.filter { it.sellerId == user.id },
            onDismiss = { showPdfReceiptDialog = false },
            onGenerate = { input ->
                val ok = generateAndSharePdfReceipt(context, input)
                if (!ok) {
                    Toast.makeText(context, "Impossible de générer le reçu PDF.", Toast.LENGTH_SHORT).show()
                } else {
                    showPdfReceiptDialog = false
                }
            }
        )
    }
}

private data class SubUiState<A, B, C, D>(val bg: A, val fg: B, val title: C, val desc: D)

@Composable
fun AuthCard(
    isLoading: Boolean,
    serverError: String? = null,
    onClearError: () -> Unit = {},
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

    val activeError = localError ?: serverError

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = isRegister,
                    onClick = { if (!isLoading) { isRegister = true; localError = null; onClearError() } },
                    label = { Text("Inscription") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldPrimary,
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = !isRegister,
                    onClick = { if (!isLoading) { isRegister = false; localError = null; onClearError() } },
                    label = { Text("Connexion") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldDeep,
                        selectedLabelColor = Color.White
                    )
                )
            }

            if (isRegister) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; localError = null; onClearError() },
                    enabled = !isLoading,
                    label = { Text("Nom complet ou boutique") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary)
                )
                Text("Choisissez votre profil :", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(UserRole.registerChoices) { r ->
                        FilterChip(
                            selected = role == r,
                            enabled = !isLoading,
                            onClick = { role = r },
                            label = { Text(r.shortBadge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (r == UserRole.WHOLESALER) AmberAccent else EmeraldPrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("register_role_${r.key}")
                        )
                    }
                }
                Text(
                    text = if (role == UserRole.INDIVIDUAL) {
                        "Particulier : commandez directement et discutez sur WhatsApp."
                    } else {
                        "7 jours d'essai gratuit offerts pour publier vos produits !"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (role == UserRole.INDIVIDUAL) MaterialTheme.colorScheme.onSurfaceVariant else VerifiedGreen
                )

                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it; localError = null },
                    enabled = !isLoading,
                    label = { Text("Ville ou quartier") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FasoConstants.CITIES) { c ->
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
                onValueChange = { phone = it; localError = null; onClearError() },
                enabled = !isLoading,
                label = { Text("Téléphone (+226...)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary)
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; localError = null; onClearError() },
                enabled = !isLoading,
                label = { Text("Mot de passe ou code PIN (4 chiffres min)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary)
            )

            // Prominent, full-width readable error box right ABOVE the submit button
            activeError?.let { errMsg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FasoRedSoft,
                    border = BorderStroke(1.dp, FasoRed.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_error_box")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = FasoRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = FasoRed
                        )
                    }
                }
            }

            if (isLoading) {
                Text("Connexion en cours, veuillez patienter…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Button(
                onClick = {
                    val digitsCount = phone.count(Char::isDigit)
                    onClearError()
                    if (isRegister) {
                        when {
                            fullName.trim().length < 2 -> localError = "Veuillez saisir votre nom complet ou boutique."
                            digitsCount < 8 -> localError = "Saisissez un numéro valide (+226...)."
                            city.trim().length < 2 -> localError = "Veuillez indiquer votre ville ou quartier."
                            password.length < 4 -> localError = "Le mot de passe ou PIN doit contenir au moins 4 caractères."
                            else -> {
                                localError = null
                                onRegister(fullName.trim(), phone.trim(), password, city.trim(), role.key)
                            }
                        }
                    } else {
                        when {
                            digitsCount < 8 -> localError = "Saisissez un numéro valide."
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
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Veuillez patienter…", color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(
                        text = if (isRegister) "Créer mon compte" else "Se connecter",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun createTempCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File(dir, "photo_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductProdSheet(
    isSeller: Boolean,
    defaultWhatsappPhone: String,
    onDismiss: () -> Unit,
    onSubmit: (title: String, category: String, description: String, photoUri: Uri?, whatsappPhone: String, unitPrice: Int, wholesalePrice: Int?, originalPrice: Int?, cashOnDelivery: Boolean, moq: Int, stockQty: Int) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(FasoConstants.PRODUCT_CATEGORIES.first()) }
    var description by remember { mutableStateOf("") }
    var whatsappPhone by remember { mutableStateOf(defaultWhatsappPhone) }
    var unitPrice by remember { mutableStateOf("") }
    var originalPrice by remember { mutableStateOf("") }
    var cashOnDelivery by remember { mutableStateOf(true) }
    var wholesalePrice by remember { mutableStateOf("") }
    var moq by remember { mutableStateOf("10") }
    var stock by remember { mutableStateOf("10") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) selectedUri = uri
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && pendingCameraUri != null) {
            selectedUri = pendingCameraUri
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val uri = createTempCameraUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Autorisation caméra refusée", Toast.LENGTH_SHORT).show()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Publier un produit", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Nom du produit") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(FasoConstants.PRODUCT_CATEGORIES) { c ->
                    FilterChip(
                        selected = category == c,
                        onClick = { category = c },
                        label = { Text(c) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Photo Preview + Gallery & Camera buttons
            if (selectedUri != null) {
                AsyncImage(
                    model = selectedUri,
                    contentDescription = "Aperçu photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Galerie", color = MaterialTheme.colorScheme.primary, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        if (hasCam) {
                            val uri = createTempCameraUri(context)
                            pendingCameraUri = uri
                            cameraLauncher.launch(uri)
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    border = BorderStroke(1.dp, AmberAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Caméra", color = AmberAccent, maxLines = 1)
                }
            }

            OutlinedTextField(
                value = whatsappPhone,
                onValueChange = { whatsappPhone = it },
                label = { Text("Téléphone / WhatsApp (+226...)") },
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
            OutlinedTextField(
                value = originalPrice,
                onValueChange = { originalPrice = it.filter(Char::isDigit) },
                label = { Text("Ancien prix barré (optionnel • Promo Flash)") },
                supportingText = {
                    val pct = discountPercent(unitPrice.toIntOrNull() ?: 0, originalPrice.toIntOrNull())
                    if (pct != null) {
                        Text("Badge affiché : -$pct%", color = FasoRed, fontWeight = FontWeight.Bold)
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(18.dp))
                        Text("Paiement à la livraison accepté", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                    Switch(checked = cashOnDelivery, onCheckedChange = { cashOnDelivery = it })
                }
            }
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
                        label = { Text("Qté min (MOQ)") },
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
                label = { Text("Description du produit") },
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
                        originalPrice.toIntOrNull()?.takeIf { it > parsedUnit },
                        cashOnDelivery,
                        if (isSeller) (moq.toIntOrNull() ?: 1).coerceAtLeast(1) else 1,
                        (stock.toIntOrNull() ?: 0).coerceAtLeast(0)
                    )
                },
                enabled = canPublish,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Publier le produit", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProductDialog(
    product: ProductEntity,
    isSeller: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: String,
        description: String,
        newPhotoUri: Uri?,
        whatsappPhone: String,
        unitPrice: Int,
        wholesalePrice: Int?,
        originalPrice: Int?,
        cashOnDelivery: Boolean,
        moq: Int,
        stockQty: Int
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(product.id) { mutableStateOf(product.title) }
    var category by remember(product.id) { mutableStateOf(product.category.ifBlank { FasoConstants.PRODUCT_CATEGORIES.first() }) }
    var description by remember(product.id) { mutableStateOf(product.description) }
    var whatsappPhone by remember(product.id) { mutableStateOf(product.whatsappPhone.ifBlank { product.sellerPhone }) }
    var unitPrice by remember(product.id) { mutableStateOf(product.unitPrice.toString()) }
    var originalPrice by remember(product.id) { mutableStateOf(product.originalPrice?.toString().orEmpty()) }
    var cashOnDelivery by remember(product.id) { mutableStateOf(product.cashOnDelivery) }
    var wholesalePrice by remember(product.id) { mutableStateOf(product.wholesalePrice?.toString().orEmpty()) }
    var moq by remember(product.id) { mutableStateOf(product.moq.coerceAtLeast(1).toString()) }
    var stockQtyText by remember(product.id) { mutableStateOf(product.stockQty.coerceAtLeast(0).toString()) }
    var newSelectedUri by remember(product.id) { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember(product.id) { mutableStateOf<Uri?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) newSelectedUri = uri
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok && pendingCameraUri != null) newSelectedUri = pendingCameraUri
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val uri = createTempCameraUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Autorisation caméra refusée", Toast.LENGTH_SHORT).show()
        }
    }

    val currentStock = (stockQtyText.toIntOrNull() ?: 0).coerceAtLeast(0)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Modifier / Remplacer le produit",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Current or replacement photo preview
            if (newSelectedUri != null) {
                AsyncImage(
                    model = newSelectedUri,
                    contentDescription = "Nouvelle photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                ProductImage(
                    imageData = product.imageUrl,
                    contentDescription = "Photo actuelle",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Remplacer (Galerie)", color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        if (hasCam) {
                            val uri = createTempCameraUri(context)
                            pendingCameraUri = uri
                            cameraLauncher.launch(uri)
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    border = BorderStroke(1.dp, AmberAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Caméra", color = AmberAccent, maxLines = 1)
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Nom du produit") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("edit_product_title_input"),
                shape = RoundedCornerShape(12.dp)
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(FasoConstants.PRODUCT_CATEGORIES) { c ->
                    FilterChip(
                        selected = category == c,
                        onClick = { category = c },
                        label = { Text(c) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
            OutlinedTextField(
                value = unitPrice,
                onValueChange = { unitPrice = it.filter(Char::isDigit) },
                label = { Text("Prix détail (FCFA)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("edit_product_price_input"),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = originalPrice,
                onValueChange = { originalPrice = it.filter(Char::isDigit) },
                label = { Text("Ancien prix barré (optionnel • Promo Flash)") },
                supportingText = {
                    val pct = discountPercent(unitPrice.toIntOrNull() ?: 0, originalPrice.toIntOrNull())
                    if (pct != null) {
                        Text("Badge affiché : -$pct%", color = FasoRed, fontWeight = FontWeight.Bold)
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("edit_product_original_price_input"),
                shape = RoundedCornerShape(12.dp)
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(18.dp))
                        Text("Paiement à la livraison accepté", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                    Switch(
                        checked = cashOnDelivery,
                        onCheckedChange = { cashOnDelivery = it },
                        modifier = Modifier.testTag("edit_product_cod_switch")
                    )
                }
            }
            if (isSeller) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wholesalePrice,
                        onValueChange = { wholesalePrice = it.filter(Char::isDigit) },
                        label = { Text("Prix gros (FCFA)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("edit_product_wholesale_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = moq,
                        onValueChange = { moq = it.filter(Char::isDigit) },
                        label = { Text("Qté min (MOQ)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Quick Stock Control (- / + buttons + Rupture de stock indicator)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Quantité en stock",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            color = if (currentStock > 0) VerifiedGreenSoft else FasoRedSoft,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (currentStock > 0) "En stock : $currentStock" else "Rupture de stock",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (currentStock > 0) VerifiedGreen else FasoRed,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { stockQtyText = (currentStock - 1).coerceAtLeast(0).toString() },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(48.dp).testTag("edit_stock_minus")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Diminuer le stock")
                        }
                        OutlinedTextField(
                            value = stockQtyText,
                            onValueChange = { stockQtyText = it.filter(Char::isDigit) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
                            modifier = Modifier.weight(1f).testTag("edit_product_stock_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedButton(
                            onClick = { stockQtyText = (currentStock + 1).toString() },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(48.dp).testTag("edit_stock_plus")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Augmenter le stock")
                        }
                    }
                    TextButton(
                        onClick = { stockQtyText = "0" },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Mettre en rupture (0)", color = FasoRed)
                    }
                }
            }

            OutlinedTextField(
                value = whatsappPhone,
                onValueChange = { whatsappPhone = it },
                label = { Text("Téléphone / WhatsApp (+226...)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description du produit") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("edit_product_desc_input"),
                shape = RoundedCornerShape(12.dp)
            )

            val parsedUnit = unitPrice.toIntOrNull() ?: 0
            val canSave = title.trim().isNotEmpty() && parsedUnit > 0
            Button(
                onClick = {
                    onSave(
                        title.trim(),
                        category,
                        description.trim(),
                        newSelectedUri,
                        whatsappPhone.trim(),
                        parsedUnit,
                        if (isSeller) wholesalePrice.toIntOrNull()?.takeIf { it > 0 } else null,
                        originalPrice.toIntOrNull()?.takeIf { it > parsedUnit },
                        cashOnDelivery,
                        if (isSeller) (moq.toIntOrNull() ?: 1).coerceAtLeast(1) else 1,
                        currentStock
                    )
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_edit_product_button"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Enregistrer les modifications", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PdfReceiptDialog(
    shopName: String,
    sellerPhone: String,
    sellerCity: String,
    myProducts: List<ProductEntity>,
    onDismiss: () -> Unit,
    onGenerate: (ReceiptInput) -> Unit
) {
    var customerName by remember { mutableStateOf("") }
    var selectedTitle by remember { mutableStateOf(myProducts.firstOrNull()?.title.orEmpty()) }
    var quantityText by remember { mutableStateOf("1") }
    var amountText by remember { mutableStateOf(myProducts.firstOrNull()?.unitPrice?.toString().orEmpty()) }
    var isPaid by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Générer un reçu PDF",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Nom du client") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = selectedTitle,
                    onValueChange = { selectedTitle = it },
                    label = { Text("Nom de l'article") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (myProducts.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(myProducts.take(10)) { p ->
                            FilterChip(
                                selected = selectedTitle == p.title,
                                onClick = {
                                    selectedTitle = p.title
                                    val q = quantityText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                    amountText = (p.unitPrice * q).toString()
                                },
                                label = { Text(p.title.take(18), maxLines = 1) }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it.filter(Char::isDigit) },
                        label = { Text("Qté") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.35f)
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter(Char::isDigit) },
                        label = { Text("Montant total (FCFA)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.65f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = isPaid,
                        onClick = { isPaid = true },
                        label = { Text("Payé") }
                    )
                    FilterChip(
                        selected = !isPaid,
                        onClick = { isPaid = false },
                        label = { Text("Paiement à la livraison") }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Annuler") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onGenerate(
                                ReceiptInput(
                                    shopName = shopName,
                                    sellerPhone = sellerPhone,
                                    sellerCity = sellerCity,
                                    customerName = customerName.trim().ifBlank { "Client" },
                                    productTitle = selectedTitle.trim().ifBlank { "Article" },
                                    quantity = quantityText.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                    totalAmountFcfa = amountText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                                    paymentStatus = if (isPaid) "Payé" else "Paiement à la livraison"
                                )
                            )
                        },
                        enabled = selectedTitle.isNotBlank() && (amountText.toIntOrNull() ?: 0) > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text("Créer & Partager", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
