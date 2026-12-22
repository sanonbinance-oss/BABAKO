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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.babako.admin.data.ActivationCodeDto
import com.babako.admin.data.AdminProductDto
import com.babako.admin.data.AdminUserDto
import com.babako.admin.ui.theme.AmberAccent
import com.babako.admin.ui.theme.EmeraldPrimary
import java.net.URLEncoder
import java.text.NumberFormat
import java.util.Locale

private enum class AdminTab(val label: String) {
    CODES("Codes"),
    USERS("Vendeurs"),
    PRODUCTS("Produits"),
}

@Composable
fun AdminLoginScreen(
    state: AdminUiState,
    onLogin: (String, String) -> Unit,
    onClearError: () -> Unit,
    onToggleDarkMode: () -> Unit,
) {
    var phone by rememberSaveable { mutableStateOf("+22607452674") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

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
                text = "BABAKO Admin",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Espace Super-Admin · Gestion des codes et vendeurs",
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
                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            phone = it
                            if (state.authError != null) onClearError()
                        },
                        label = { Text("Téléphone Super-Admin") },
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
                        label = { Text("Mot de passe") },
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

                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = { onLogin(phone, password) },
                        enabled = !state.isLoggingIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("admin_login_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        if (state.isLoggingIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Connexion en cours...")
                        } else {
                            Text("Se connecter", fontWeight = FontWeight.Bold)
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
                        AdminTab.CODES -> Icons.Rounded.VpnKey
                        AdminTab.USERS -> Icons.Rounded.People
                        AdminTab.PRODUCTS -> Icons.Rounded.Inventory2
                    }
                    NavigationBarItem(
                        selected = idx == currentTabIndex,
                        onClick = { currentTabIndex = idx },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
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
                AdminTab.CODES -> CodesTabContent(
                    state = state,
                    onSelectPlan = onSelectPlan,
                    onGenerateCode = onGenerateCode,
                    onDeleteCode = onDeleteCode,
                )
                AdminTab.USERS -> UsersTabContent(
                    state = state,
                    onUpdateSubscription = onUpdateSubscription,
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
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(state.users, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) state.users
        else state.users.filter {
            it.fullName.lowercase().contains(q) ||
                it.phone.lowercase().contains(q) ||
                it.city.lowercase().contains(q)
        }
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
                    Text(
                        text = "${user.productsCount} produit(s) publié(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
