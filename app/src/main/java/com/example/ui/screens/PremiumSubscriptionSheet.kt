package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FasoConstants
import com.example.data.formatFcfa
import com.example.data.formatShortDate
import com.example.data.local.UserEntity
import com.example.data.remote.SubscriptionRequestDto
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FasoRed
import com.example.ui.theme.FasoRedSoft
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.VerifiedGreenSoft

@Composable
fun PremiumSubscriptionScreen(
    user: UserEntity,
    requests: List<SubscriptionRequestDto>,
    isSubmitting: Boolean,
    successMessage: String?,
    errorMessage: String?,
    onSubmitRequest: (planCode: String, paymentMethod: String, paymentReference: String) -> Unit,
    onRefreshRequests: () -> Unit,
    onClearFeedback: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    var selectedPlanCode by rememberSaveable { mutableStateOf("3_months") }
    var selectedPaymentMethod by rememberSaveable { mutableStateOf("Orange Money") }
    var paymentReference by rememberSaveable { mutableStateOf("") }

    val selectedPlan = FasoConstants.PREMIUM_PLANS.find { it.code == selectedPlanCode }
        ?: FasoConstants.PREMIUM_PLANS[1]
    val hasPendingRequest = requests.any { it.status == "pending" }
    val expDateLabel = formatShortDate(user.effectivePremiumExpiry)

    LaunchedEffect(Unit) {
        onRefreshRequests()
    }

    LaunchedEffect(successMessage) {
        if (!successMessage.isNullOrBlank()) {
            paymentReference = ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .navigationBarsPadding()
    ) {
        // Emerald Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(EmeraldDeep, EmeraldPrimary)))
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("premium_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Retour",
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Premium / Abonnement",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text(
                        text = "Badge Vendeur Vérifié & produits illimités",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCCFBF1)
                    )
                }
                IconButton(
                    onClick = onRefreshRequests,
                    modifier = Modifier.testTag("premium_refresh_button")
                ) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "Actualiser mes demandes",
                        tint = Color.White
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Current Subscription Status Card
            val isPremiumActive = user.hasActivePremium
            Surface(
                color = if (isPremiumActive) VerifiedGreenSoft else AmberSoft,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    1.dp,
                    if (isPremiumActive) VerifiedGreen.copy(alpha = 0.4f) else AmberAccent.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = if (isPremiumActive) VerifiedGreen else AmberAccent,
                        shape = CircleShape,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isPremiumActive) Icons.Rounded.Verified else Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = when {
                                isPremiumActive -> "Premium ${user.subscriptionPlan} actif"
                                user.subscriptionStatus == "trial" && user.daysRemaining > 0 -> "Essai gratuit (${user.daysRemaining} j restants)"
                                else -> "Passez en Vendeur Vérifié"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isPremiumActive) VerifiedGreen else AmberDark
                        )
                        Text(
                            text = when {
                                isPremiumActive && expDateLabel.isNotBlank() -> "Actif jusqu'au $expDateLabel • Vous pouvez prolonger dès maintenant."
                                else -> "Publiez en illimité, obtenez le badge vert de confiance et apparaissez en tête du catalogue."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF1F2937)
                        )
                    }
                }
            }

            // Step 1: Official Plans
            Text(
                text = "1. Choisissez votre forfait",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FasoConstants.PREMIUM_PLANS.chunked(2).forEach { rowPlans ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowPlans.forEach { plan ->
                            val isSelected = selectedPlanCode == plan.code
                            val isVip = plan.code == "1_year"
                            val isPopular = plan.code == "3_months"
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isVip -> VerifiedGreen.copy(alpha = 0.6f)
                                        isPopular -> AmberAccent.copy(alpha = 0.7f)
                                        else -> MaterialTheme.colorScheme.outline
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        selectedPlanCode = plan.code
                                        onClearFeedback()
                                    }
                                    .testTag("select_plan_${plan.code}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (isVip) VerifiedGreen else AmberDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatFcfa(plan.priceFcfa),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = formatFcfa(plan.oldPriceFcfa),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                textDecoration = TextDecoration.LineThrough,
                                                fontSize = 10.sp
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
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            ),
                                            color = VerifiedGreen
                                        )
                                    } else {
                                        Spacer(Modifier.height(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SasPayCheckoutSection(
                userId = user.id,
                planCode = selectedPlan.code,
                priceLabel = formatFcfa(selectedPlan.priceFcfa)
            )

            // Step 2: Payment Method & Reference
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Ou envoyer une demande manuelle",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FasoConstants.SUBSCRIPTION_PAYMENT_METHODS.forEach { method ->
                            val selected = selectedPaymentMethod == method
                            val accentColor = if (method == "Wave") Color(0xFF0284C7) else Color(0xFFEA580C)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedPaymentMethod = method
                                    onClearFeedback()
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        method,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accentColor,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("payment_method_${method.lowercase().replace(" ", "_")}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = paymentReference,
                        onValueChange = {
                            paymentReference = it
                            onClearFeedback()
                        },
                        label = { Text("Numéro payeur ou ID de transaction (optionnel)") },
                        placeholder = { Text("Ex : +226 70 00 00 00 ou TXN-12345") },
                        singleLine = true,
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_reference_input")
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Forfait sélectionné : ${selectedPlan.name}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = formatFcfa(selectedPlan.priceFcfa),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    errorMessage?.let { err ->
                        Surface(
                            color = FasoRedSoft,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, FasoRed.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = FasoRed,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    successMessage?.let { msg ->
                        Surface(
                            color = VerifiedGreenSoft,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, VerifiedGreen.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = VerifiedGreen,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onSubmitRequest(
                                selectedPlan.code,
                                selectedPaymentMethod,
                                paymentReference
                            )
                        },
                        enabled = !isSubmitting && !hasPendingRequest,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_subscription_request_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Envoi en cours…")
                        } else {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (hasPendingRequest) "Demande déjà en attente" else "Envoyer la demande",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    if (hasPendingRequest) {
                        Text(
                            text = "Votre demande est en cours de vérification par BABAKO Admin. Votre badge vert s'activera dès validation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberDark
                        )
                    }
                }
            }

            // Step 3: Live Request History
            Text(
                text = "Mes demandes d'abonnement",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            if (requests.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Aucune demande envoyée pour le moment. Sélectionnez un forfait ci-dessus pour passer Premium.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    requests.forEach { req ->
                        val (bg, fg, icon, statusLabel) = when (req.status) {
                            "approved" -> Quad(
                                VerifiedGreenSoft,
                                VerifiedGreen,
                                Icons.Rounded.CheckCircle,
                                if (expDateLabel.isNotBlank()) "Validé • Actif jusqu'au $expDateLabel" else "Validé"
                            )
                            "rejected" -> Quad(
                                FasoRedSoft,
                                FasoRed,
                                Icons.Rounded.Cancel,
                                "Refusé"
                            )
                            else -> Quad(
                                AmberSoft,
                                AmberDark,
                                Icons.Rounded.HourglassTop,
                                "En attente de validation"
                            )
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("my_sub_request_${req.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = req.planName.ifBlank { req.planCode },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = formatFcfa(req.amountFcfa),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
                                            Text(
                                                text = statusLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = fg
                                            )
                                        }
                                    }
                                    Text(
                                        text = req.paymentMethod,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (req.paymentReference.isNotBlank()) {
                                    Text(
                                        text = "Réf : ${req.paymentReference}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val dateStr = formatShortDate(req.createdAt)
                                if (dateStr.isNotBlank()) {
                                    Text(
                                        text = "Envoyée le $dateStr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun PremiumGoldCtaBanner(
    user: UserEntity?,
    pendingRequestsCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "open_premium_gold_button"
) {
    val isPremiumActive = user?.hasActivePremium == true
    val liveDays = user?.effectivePremiumExpiry?.let { com.example.data.daysRemainingFromIso(it) } ?: (user?.daysRemaining ?: 0)
    val subtitle = when {
        pendingRequestsCount > 0 -> "Demande en attente de validation • Voir le statut"
        isPremiumActive -> "Premium ${user?.subscriptionPlan.orEmpty()} actif ($liveDays j) • Prolonger"
        else -> "1 Mois à 1 An (dès 1 500 FCFA) • Orange Money / Wave"
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, Color(0xFFFDE68A).copy(alpha = 0.85f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFFB45309),
                            Color(0xFFD97706),
                            Color(0xFFF59E0B)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.22f),
                    shape = CircleShape,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPremiumActive) Icons.Rounded.Verified else Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Passer Premium / Abonnements",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.1.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color(0xFFFFFBEB),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = Color.White.copy(alpha = 0.22f),
                    shape = CircleShape,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Ouvrir les forfaits Premium",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
