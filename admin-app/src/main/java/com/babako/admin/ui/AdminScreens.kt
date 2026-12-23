package com.babako.admin.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.babako.admin.data.ActivationCodeDto
import com.babako.admin.data.AdminProductDto
import com.babako.admin.data.AdminReviewDto
import com.babako.admin.data.AdminUserDto
import com.babako.admin.data.ExpiringUserDto
import com.babako.admin.ui.theme.AmberAccent
import com.babako.admin.ui.theme.EmeraldPrimary
import java.net.URLEncoder
import java.text.NumberFormat
import java.util.Locale

private enum class AdminTab(val label: String) {
    DASHBOARD("Tableau"),
    REQUESTS("Premium"),
    CODES("Codes"),
    USERS("Vendeurs"),
    PRODUCTS("Produits"),
}

@Composable
fun AdminLoginScreen(
    state: AdminUiState,
    onLogin: (String, String) -> Unit,
    onRegisterFirst: (name: String, phone: String, password: String) -> Unit,
    onRetryStatus: () -> Unit,
    onClearError: () -> Unit,
    onToggleDarkMode: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("+22607452674") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    val isCheckingStatus = state.adminExists == null && state.existsCheckError == null
    val isFirstRunSetup = state.adminExists == false
    val statusCheckFailed = state.adminExists == null && state.existsCheckError != null

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = onToggleDarkMode) {
                    Icon(
                        imageVector = if (state.darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Changer le thème",
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = "Logo BABAKO Admin",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(40.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = when {
                    isFirstRunSetup -> "Inscription Administrateur Principal"
                    else -> "BABAKO Admin"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = when {
                    isFirstRunSetup -> "Configuration unique et verrouillée du compte principal"
                    else -> "Connexion Administrateur · Espace réservé"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(28.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    when {
                        isCheckingStatus -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "Vérification de l'espace administrateur...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        statusCheckFailed -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = state.existsCheckError ?: "Impossible de joindre le serveur.",
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                                Button(
                                    onClick = onRetryStatus,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("admin_retry_status_button"),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Text("Réessayer", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        else -> {
                            if (isFirstRunSetup) {
                                OutlinedTextField(
                                    value = name,
                                    onValueChange = {
                                        name = it
                                        if (state.authError != null) onClearError()
                                    },
                                    label = { Text("Nom complet") },
                                    placeholder = { Text("Ex. Administrateur BABAKO") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_register_name_input"),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                Spacer(Modifier.height(12.dp))
                            }

                            OutlinedTextField(
                                value = phone,
                                onValueChange = {
                                    phone = it
                                    if (state.authError != null) onClearError()
                                },
                                label = { Text("Téléphone Administrateur") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_phone_input"),
                                shape = RoundedCornerShape(14.dp),
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    if (state.authError != null) onClearError()
                                },
                                label = {
                                    Text(if (isFirstRunSetup) "Nouveau mot de passe" else "Mot de passe")
                                },
                                singleLine = true,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (showPassword) "Masquer" else "Afficher",
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_password_input"),
                                shape = RoundedCornerShape(14.dp),
                            )

                            if (!state.authError.isNullOrBlank()) {
                                Spacer(Modifier.height(14.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_auth_error_box"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = state.authError,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (isFirstRunSetup) {
                                    "Aucun administrateur n'est encore enregistré. Ce formulaire sera verrouillé définitivement après votre inscription."
                                } else {
                                    "Connectez-vous avec votre téléphone et votre mot de passe administrateur."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    if (isFirstRunSetup) {
                                        onRegisterFirst(name, phone, password)
                                    } else {
                                        onLogin(phone, password)
                                    }
                                },
                                enabled = !state.isLoggingIn,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag(
                                        if (isFirstRunSetup) "admin_register_first_button" else "admin_login_button"
                                    ),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                if (state.isLoggingIn) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        if (isFirstRunSetup) "Création..." else "Connexion en cours..."
                                    )
                                } else {
                                    Text(
                                        if (isFirstRunSetup) "Créer mon compte Admin" else "Se connecter",
                                        fontWeight = FontWeight.Bold,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminMainScaffold(
    state: AdminUiState,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onSelectPlan: (VoucherPlanOption) -> Unit,
    onGenerateCode: () -> Unit,
    onDeleteCode: (String) -> Unit,
    onUpdateSubscription: (String, String) -> Unit,
    onToggleProduct: (AdminProductDto) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onDeleteReview: (String) -> Unit,
    onPublishAnnouncement: (String) -> Unit,
    onDeactivateAnnouncement: (String) -> Unit,
    onApproveSubscriptionRequest: (String) -> Unit,
    onRejectSubscriptionRequest: (String) -> Unit,
    onAddAdmin: (name: String, phone: String, password: String, currentPassword: String) -> Unit,
    onClearFeedback: () -> Unit,
) {
    val context = LocalContext.current
    var currentTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val currentTab = AdminTab.entries[currentTabIndex]

    LaunchedEffect(state.feedbackMessage, state.errorMessage) {
        state.feedbackMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            onClearFeedback()
        }
        state.errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            onClearFeedback()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                title = {
                    Column {
                        Text("BABAKO Admin", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = state.adminName.ifBlank { "Super-Admin" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("admin_refresh_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Actualiser")
                    }
                    IconButton(onClick = onToggleDarkMode) {
                        Icon(
                            if (state.darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Mode clair ou sombre",
                        )
                    }
                    IconButton(onClick = onLogout, modifier = Modifier.testTag("admin_logout_button")) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Déconnexion")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                AdminTab.entries.forEachIndexed { idx, tab ->
                    val icon = when (tab) {
                        AdminTab.DASHBOARD -> Icons.Rounded.Dashboard
                        AdminTab.REQUESTS -> Icons.Rounded.WorkspacePremium
                        AdminTab.CODES -> Icons.Rounded.VpnKey
                        AdminTab.USERS -> Icons.Rounded.People
                        AdminTab.PRODUCTS -> Icons.Rounded.Inventory2
                    }
                    NavigationBarItem(
                        selected = idx == currentTabIndex,
                        onClick = { currentTabIndex = idx },
                        icon = {
                            if (tab == AdminTab.REQUESTS && state.pendingRequestsCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge {
                                            Text("${state.pendingRequestsCount}")
                                        }
                                    }
                                ) {
                                    Icon(icon, contentDescription = tab.label)
                                }
                            } else {
                                Icon(icon, contentDescription = tab.label)
                            }
                        },
                        label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}"),
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
        ) {
            if (state.isLoadingData) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            KpiStrip(state = state)
            when (currentTab) {
                AdminTab.DASHBOARD -> DashboardTabContent(
                    state = state,
                    onPublishAnnouncement = onPublishAnnouncement,
                    onDeactivateAnnouncement = onDeactivateAnnouncement,
                    onAddAdmin = onAddAdmin,
                )
                AdminTab.REQUESTS -> SubscriptionRequestsTabContent(
                    state = state,
                    onApprove = onApproveSubscriptionRequest,
                    onReject = onRejectSubscriptionRequest,
                )
                AdminTab.CODES -> CodesTabContent(
                    state = state,
                    onSelectPlan = onSelectPlan,
                    onGenerateCode = onGenerateCode,
                    onDeleteCode = onDeleteCode,
                )
                AdminTab.USERS -> UsersTabContent(
                    state = state,
                    onUpdateSubscription = onUpdateSubscription,
                    onDeleteReview = onDeleteReview,
                )
                AdminTab.PRODUCTS -> ProductsTabContent(
                    state = state,
                    onToggleProduct = onToggleProduct,
                    onDeleteProduct = onDeleteProduct,
                )
            }
        }
    }
}

@Composable
private fun DashboardTabContent(
    state: AdminUiState,
    onPublishAnnouncement: (String) -> Unit,
    onDeactivateAnnouncement: (String) -> Unit,
    onAddAdmin: (name: String, phone: String, password: String, currentPassword: String) -> Unit,
) {
    val context = LocalContext.current
    val nf = remember { NumberFormat.getNumberInstance(Locale.FRANCE) }
    var announcementDraft by rememberSaveable { mutableStateOf("") }
    var showAddAdminDialog by remember { mutableStateOf(false) }
    val activeAnnouncement = state.announcements.firstOrNull { it.isActive }

    if (showAddAdminDialog) {
        var newName by remember { mutableStateOf("") }
        var newPhone by remember { mutableStateOf("+226") }
        var newPassword by remember { mutableStateOf("") }
        var currentPassword by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddAdminDialog = false },
            title = { Text("Ajouter un administrateur", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Confirmez votre mot de passe actuel pour autoriser la création d'un nouveau compte administrateur.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Nom complet") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_admin_name_input"),
                        shape = RoundedCornerShape(12.dp),
                    )
                    OutlinedTextField(
                        value = newPhone,
                        onValueChange = { newPhone = it },
                        label = { Text("Téléphone") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth().testTag("add_admin_phone_input"),
                        shape = RoundedCornerShape(12.dp),
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("Mot de passe du nouvel admin") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("add_admin_password_input"),
                        shape = RoundedCornerShape(12.dp),
                    )
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = { currentPassword = it },
                        label = { Text("Votre mot de passe actuel") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("add_admin_current_password_input"),
                        shape = RoundedCornerShape(12.dp),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddAdmin(newName, newPhone, newPassword, currentPassword)
                        showAddAdminDialog = false
                    },
                    enabled = !state.isAddingAdmin &&
                        newName.trim().length >= 2 &&
                        newPhone.filter { it.isDigit() }.length >= 8 &&
                        newPassword.length >= 4 &&
                        currentPassword.isNotBlank(),
                    modifier = Modifier.testTag("add_admin_confirm_button"),
                ) {
                    Text(if (state.isAddingAdmin) "Ajout..." else "Confirmer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAdminDialog = false }) { Text("Annuler") }
            },
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DashboardStatCard(
                    label = "Utilisateurs totaux",
                    value = "${state.stats.totalUsers}",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                DashboardStatCard(
                    label = "Premium actifs",
                    value = "${state.stats.activeSubscriptions}",
                    accent = EmeraldPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DashboardStatCard(
                    label = "Revenus estimés",
                    value = "${nf.format(state.stats.estimatedRevenueFcfa)} FCFA",
                    accent = AmberAccent,
                    modifier = Modifier.weight(1f),
                )
                DashboardStatCard(
                    label = "Avis clients",
                    value = "${state.stats.totalReviews}",
                    accent = Color(0xFFD97706),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Top 5 Active Sellers Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().testTag("admin_top_sellers_card"),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = AmberAccent)
                        Text("Top 5 vendeurs les plus actifs", style = MaterialTheme.typography.titleMedium)
                    }
                    if (state.stats.topSellers.isEmpty()) {
                        Text(
                            text = "Aucune donnée vendeur pour le moment.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        state.stats.topSellers.forEachIndexed { index, seller ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (index == 0) AmberAccent else EmeraldPrimary.copy(alpha = 0.16f),
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "#${index + 1}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (index == 0) Color.White else EmeraldPrimary,
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = seller.sellerName.ifBlank { "Boutique" },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${seller.city} • ${seller.productsCount} produit(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${nf.format(seller.totalViews)} vues",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = "${nf.format(seller.totalWhatsappClicks)} WA",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = EmeraldPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Views & WhatsApp Clicks by Category Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().testTag("admin_category_stats_card"),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Category, contentDescription = null, tint = EmeraldPrimary)
                        Text("Vues & clics WhatsApp par catégorie", style = MaterialTheme.typography.titleMedium)
                    }
                    if (state.stats.categoryStats.isEmpty()) {
                        Text(
                            text = "Aucune statistique de catégorie disponible.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val maxViews = (state.stats.categoryStats.maxOfOrNull { it.totalViews } ?: 1).coerceAtLeast(1)
                        state.stats.categoryStats.forEach { cat ->
                            val ratio = (cat.totalViews.toFloat() / maxViews.toFloat()).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${cat.category} (${cat.productsCount})",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${nf.format(cat.totalViews)} vues • ${nf.format(cat.totalWhatsappClicks)} WA",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = EmeraldPrimary,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = EmeraldPrimary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Global Announcement Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = AmberAccent)
                        Text("Annonce globale", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Affiche une bannière d'information en haut de l'accueil de tous les utilisateurs de BABAKO.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (activeAnnouncement != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "En ligne : ${activeAnnouncement.message}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { onDeactivateAnnouncement(activeAnnouncement.id) }) {
                                    Text("Retirer", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = announcementDraft,
                        onValueChange = { if (it.length <= 300) announcementDraft = it },
                        label = { Text("Message de la bannière") },
                        placeholder = { Text("Ex. Promo Premium : 1 Mois offert cette semaine !") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("announcement_input"),
                    )
                    Button(
                        onClick = {
                            onPublishAnnouncement(announcementDraft)
                            announcementDraft = ""
                        },
                        enabled = !state.isPublishingAnnouncement && announcementDraft.trim().length >= 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("publish_announcement_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            if (state.isPublishingAnnouncement) "Publication..." else "Publier l'annonce",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Expiring soon (< 3 days) list with WhatsApp reminder
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberAccent)
                Text(
                    text = "Expirations proches (< 3 jours) · ${state.stats.expiringSoonUsers.size}",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }

        if (state.stats.expiringSoonUsers.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Text(
                        text = "Aucun vendeur n'expire dans les 3 prochains jours.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(state.stats.expiringSoonUsers, key = { "exp_${it.id}" }) { u ->
                ExpiringVendorCard(
                    user = u,
                    onRemind = { sendExpiryReminderWhatsApp(context, u) },
                )
            }
        }
        item {
            OutlinedButton(
                onClick = { showAddAdminDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_add_admin_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Ajouter un administrateur", fontWeight = FontWeight.Bold)
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun DashboardStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ExpiringVendorCard(user: ExpiringUserDto, onRemind: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(user.fullName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${user.phone} · ${user.city}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Expire dans ${user.daysRemaining} jour(s)",
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberAccent,
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onRemind,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Relancer", maxLines = 1)
            }
        }
    }
}

@Composable
private fun KpiStrip(state: AdminUiState) {
    val availableCodes = state.codes.count { !it.isUsed }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        KpiPill("Actifs", "${state.stats.activeSubscriptions}", EmeraldPrimary)
        KpiPill("Essais", "${state.stats.trialSubscriptions}", AmberAccent)
        KpiPill("Expirés", "${state.stats.expiredSubscriptions}", MaterialTheme.colorScheme.error)
        KpiPill("Codes dispo", "$availableCodes", EmeraldPrimary)
        KpiPill("Produits", "${state.stats.activeProducts}", MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun KpiPill(label: String, value: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accent))
            Text(
                text = "$label : ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun CodesTabContent(
    state: AdminUiState,
    onSelectPlan: (VoucherPlanOption) -> Unit,
    onGenerateCode: () -> Unit,
    onDeleteCode: (String) -> Unit,
) {
    val context = LocalContext.current
    var targetWhatsApp by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.VpnKey,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Générateur de Codes Premium",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Choisissez la durée du forfait :",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VOUCHER_PLAN_OPTIONS.forEach { option ->
                            val selected = option == state.selectedPlan
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPlan(option) },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.testTag("plan_chip_${option.durationDays}"),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    val sp = state.selectedPlan
                    val nf = remember { NumberFormat.getNumberInstance(Locale.FRANCE) }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${sp.planName} (${sp.badge}) · ${sp.durationDays} jours",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${nf.format(sp.oldPriceFcfa)}",
                                    style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${nf.format(sp.priceFcfa)} FCFA",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = EmeraldPrimary,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = targetWhatsApp,
                        onValueChange = { targetWhatsApp = it },
                        label = { Text("Numéro WhatsApp du vendeur (optionnel)") },
                        placeholder = { Text("+226 70 00 00 00") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onGenerateCode,
                        enabled = !state.isGeneratingCode,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_code_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        if (state.isGeneratingCode) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Génération...")
                        } else {
                            Icon(Icons.Rounded.VpnKey, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Générer un code (${state.selectedPlan.planName})")
                        }
                    }
                }
            }
        }

        state.lastGeneratedCode?.let { generated ->
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Nouveau code prêt — ${generated.planName} (${generated.durationDays} jours)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = generated.code,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.5.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.testTag("generated_code_text"),
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { copyCode(context, generated.code) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("copy_code_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copier")
                            }
                            Button(
                                onClick = { shareCodeOnWhatsApp(context, generated, targetWhatsApp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_code_whatsapp_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("WhatsApp")
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Historique des codes (${state.codes.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        if (state.codes.isEmpty()) {
            item {
                Text(
                    text = "Aucun code généré pour le moment.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }
        } else {
            items(state.codes, key = { it.id }) { code ->
                VoucherCodeRow(
                    code = code,
                    isBusy = state.busyId == code.id,
                    onCopy = { copyCode(context, code.code) },
                    onShare = { shareCodeOnWhatsApp(context, code, targetWhatsApp) },
                    onDelete = { onDeleteCode(code.id) },
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun VoucherCodeRow(
    code: ActivationCodeDto,
    isBusy: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val badgeBg = if (code.isUsed) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val badgeText = if (code.isUsed) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = code.code,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(color = badgeBg, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = if (code.isUsed) "Utilisé" else "Disponible",
                            color = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = "${code.planName} · ${code.durationDays}j",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (code.isUsed && (!code.usedByName.isNullOrBlank() || !code.usedByPhone.isNullOrBlank())) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Par ${code.usedByName.orEmpty()} ${code.usedByPhone.orEmpty()}".trim(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (!code.isUsed) {
                IconButton(onClick = onCopy) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copier le code")
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, contentDescription = "Envoyer sur WhatsApp", tint = Color(0xFF16A34A))
                }
                IconButton(onClick = onDelete, enabled = !isBusy) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer le code", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun UsersTabContent(
    state: AdminUiState,
    onUpdateSubscription: (String, String) -> Unit,
    onDeleteReview: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var reviewToDelete by remember { mutableStateOf<AdminReviewDto?>(null) }

    val filtered = remember(state.users, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) state.users
        else state.users.filter {
            it.fullName.lowercase().contains(q) ||
                it.phone.lowercase().contains(q) ||
                it.city.lowercase().contains(q)
        }
    }

    reviewToDelete?.let { rev ->
        AlertDialog(
            onDismissRequest = { reviewToDelete = null },
            title = { Text("Supprimer cet avis ?") },
            text = { Text("Avis de ${rev.reviewerName} sur ${rev.vendorName} (${rev.rating}★).") },
            confirmButton = {
                TextButton(onClick = { onDeleteReview(rev.id); reviewToDelete = null }) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewToDelete = null }) { Text("Annuler") }
            },
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Rechercher un vendeur, téléphone, ville...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        items(filtered, key = { it.id }) { user ->
            AdminUserCard(
                user = user,
                isBusy = state.busyId == user.id,
                onAction = { action -> onUpdateSubscription(user.id, action) },
            )
        }

        if (state.reviews.isNotEmpty()) {
            item {
                Text(
                    text = "Modération des avis clients (${state.reviews.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            items(state.reviews, key = { "rev_${it.id}" }) { rev ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "${rev.vendorName} ← ${rev.reviewerName}",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(rev.rating.coerceIn(1, 5)) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(14.dp))
                                }
                            }
                            if (rev.comment.isNotBlank()) {
                                Text(
                                    text = rev.comment,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = { reviewToDelete = rev }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer l'avis", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun AdminUserCard(
    user: AdminUserDto,
    isBusy: Boolean,
    onAction: (String) -> Unit,
) {
    val roleLabel = when (user.role) {
        "super_admin" -> "Super-Admin"
        "wholesaler" -> "Grossiste"
        "merchant" -> "Commerçant"
        else -> "Particulier"
    }
    val statusColor = when {
        user.subscriptionStatus == "active" && user.daysRemaining > 0 -> EmeraldPrimary
        user.subscriptionStatus == "trial" && user.daysRemaining > 0 -> AmberAccent
        else -> MaterialTheme.colorScheme.error
    }
    val statusText = when {
        user.role == "super_admin" -> "Admin"
        user.subscriptionStatus == "active" && user.daysRemaining > 0 -> "${user.daysRemaining} j restants"
        user.subscriptionStatus == "trial" && user.daysRemaining > 0 -> "Essai · ${user.daysRemaining} j"
        else -> "Plan Gratuit (Expiré)"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = user.fullName.ifBlank { "Utilisateur" },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (user.isVerified) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Vendeur vérifié",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Text(
                        text = "${user.phone} · ${user.city.ifBlank { "Burkina" }} · $roleLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${user.productsCount} produit(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (user.reviewCount > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(13.dp))
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", user.avgRating)} (${user.reviewCount})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = statusText,
                        color = statusColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (user.role != "super_admin") {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickPlanButton("+1 Mois", enabled = !isBusy) { onAction("1 mois") }
                    QuickPlanButton("+3 Mois", enabled = !isBusy) { onAction("3 mois") }
                    QuickPlanButton("+1 An", enabled = !isBusy) { onAction("1 an") }
                    QuickPlanButton("Essai 7j", enabled = !isBusy) { onAction("trial") }
                    OutlinedButton(
                        onClick = { onAction("suspend") },
                        enabled = !isBusy,
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Suspendre")
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPlanButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun ProductsTabContent(
    state: AdminUiState,
    onToggleProduct: (AdminProductDto) -> Unit,
    onDeleteProduct: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var productToDelete by remember { mutableStateOf<AdminProductDto?>(null) }
    val nf = remember { NumberFormat.getNumberInstance(Locale.FRANCE) }

    val filtered = remember(state.products, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) state.products
        else state.products.filter {
            it.title.lowercase().contains(q) ||
                it.sellerName.lowercase().contains(q) ||
                it.city.lowercase().contains(q)
        }
    }

    productToDelete?.let { product ->
        AlertDialog(
            onDismissRequest = { productToDelete = null },
            title = { Text("Supprimer ce produit ?") },
            text = { Text("« ${product.title} » sera retiré du catalogue BABAKO.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProduct(product.id)
                        productToDelete = null
                    },
                ) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { productToDelete = null }) { Text("Annuler") }
            },
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Rechercher un produit, vendeur, ville...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        items(filtered, key = { it.id }) { product ->
            val isBusy = state.busyId == product.id
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${nf.format(product.priceUnit)} FCFA · ${product.city.ifBlank { "Burkina" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${product.sellerName} (${product.sellerPhone})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (product.isActive) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                text = if (product.isActive) "Visible" else "Masqué",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (product.isActive) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    IconButton(onClick = { onToggleProduct(product) }, enabled = !isBusy) {
                        Icon(
                            imageVector = if (product.isActive) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (product.isActive) "Masquer le produit" else "Afficher le produit",
                        )
                    }
                    IconButton(onClick = { productToDelete = product }, enabled = !isBusy) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Supprimer le produit",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

private fun copyCode(context: Context, code: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("Code BABAKO", code))
    Toast.makeText(context, "Code $code copié !", Toast.LENGTH_SHORT).show()
}

private fun shareCodeOnWhatsApp(context: Context, code: ActivationCodeDto, rawPhone: String) {
    val message = buildString {
        append("Bonjour ! Voici votre code d'activation Premium BABAKO :\n\n")
        append("Code : ${code.code}\n")
        append("Forfait : ${code.planName} (${code.durationDays} jours)\n\n")
        append("Dans l'application BABAKO : ouvrez l'onglet Compte, saisissez ce code puis appuyez sur « Activer mon abonnement ».")
    }
    val digits = rawPhone.filter { it.isDigit() }
    val normalizedDigits = when {
        digits.length == 8 -> "226$digits"
        digits.length >= 10 -> digits
        else -> ""
    }
    try {
        if (normalizedDigits.isNotBlank()) {
            val encoded = URLEncoder.encode(message, "UTF-8")
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$normalizedDigits?text=$encoded"))
            context.startActivity(intent)
        } else {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Envoyer le code via..."))
        }
    } catch (_: Exception) {
        Toast.makeText(context, "Impossible d'ouvrir WhatsApp sur cet appareil.", Toast.LENGTH_SHORT).show()
    }
}

private fun sendExpiryReminderWhatsApp(context: Context, user: ExpiringUserDto) {
    val message = buildString {
        append("Bonjour ${user.fullName}, ")
        append("votre abonnement Premium BABAKO expire dans ${user.daysRemaining} jour(s). ")
        append("Renouvelez maintenant pour conserver votre badge Vendeur Vérifié, ")
        append("vos produits illimités et votre priorité dans le catalogue BABAKO !")
    }
    val digits = user.phone.filter { it.isDigit() }
    val normalizedDigits = when {
        digits.length == 8 -> "226$digits"
        digits.length >= 10 -> digits
        else -> ""
    }
    try {
        if (normalizedDigits.isNotBlank()) {
            val encoded = URLEncoder.encode(message, "UTF-8")
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$normalizedDigits?text=$encoded"))
            context.startActivity(intent)
        } else {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Relancer sur WhatsApp"))
        }
    } catch (_: Exception) {
        Toast.makeText(context, "Impossible d'ouvrir WhatsApp sur cet appareil.", Toast.LENGTH_SHORT).show()
    }
}
