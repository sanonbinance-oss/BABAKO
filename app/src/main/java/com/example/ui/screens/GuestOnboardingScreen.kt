package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.WhatsAppBrand
import com.example.ui.theme.WhatsAppInk

/**
 * 3-tab Guest Shell shown ONLY when the user has not signed in yet.
 * Presents BABAKO, its roadmap ("fiche de route"), and fast Sign-Up/Sign-In.
 */
@Composable
fun GuestOnboardingShell(
    isAuthLoading: Boolean,
    authError: String?,
    onClearAuthError: () -> Unit,
    darkModeEnabled: Boolean,
    onToggleDarkMode: () -> Unit,
    onLogin: (phone: String, password: String) -> Unit,
    onRegister: (fullName: String, phone: String, password: String, city: String, role: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedGuestTab by remember { mutableIntStateOf(0) } // 0=Découvrir, 1=Guide, 2=Connexion

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                val items = listOf(
                    Triple(0, "Découvrir", Icons.Rounded.Explore to Icons.Outlined.Explore),
                    Triple(1, "Guide", Icons.Rounded.Map to Icons.Outlined.Map),
                    Triple(2, "Connexion", Icons.Rounded.Login to Icons.Outlined.Login)
                )
                items.forEach { (index, label, icons) ->
                    val selected = selectedGuestTab == index
                    NavigationBarItem(
                        selected = selected,
                        onClick = { selectedGuestTab = index },
                        icon = {
                            Icon(
                                imageVector = if (selected) icons.first else icons.second,
                                contentDescription = label,
                                modifier = Modifier.size(23.dp)
                            )
                        },
                        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("guest_nav_$index")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
            when (selectedGuestTab) {
                0 -> GuestDiscoverTab(
                    darkModeEnabled = darkModeEnabled,
                    onToggleDarkMode = onToggleDarkMode,
                    onGoToRegister = { selectedGuestTab = 2 },
                    onGoToGuide = { selectedGuestTab = 1 }
                )
                1 -> GuestRoadmapTab(
                    darkModeEnabled = darkModeEnabled,
                    onToggleDarkMode = onToggleDarkMode,
                    onGoToRegister = { selectedGuestTab = 2 }
                )
                else -> GuestAuthTab(
                    isAuthLoading = isAuthLoading,
                    authError = authError,
                    onClearAuthError = onClearAuthError,
                    darkModeEnabled = darkModeEnabled,
                    onToggleDarkMode = onToggleDarkMode,
                    onLogin = onLogin,
                    onRegister = onRegister
                )
            }
        }
    }
}

@Composable
private fun GuestDiscoverTab(
    darkModeEnabled: Boolean,
    onToggleDarkMode: () -> Unit,
    onGoToRegister: () -> Unit,
    onGoToGuide: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(EmeraldDeep, EmeraldPrimary)))
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(Color.White.copy(alpha = 0.06f), size.height * 0.8f, Offset(size.width * 0.9f, 0f))
                    drawCircle(AmberAccent.copy(alpha = 0.14f), size.height * 0.45f, Offset(size.width * 0.08f, size.height))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(shape = RoundedCornerShape(14.dp), color = Color.White, modifier = Modifier.size(44.dp)) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_fasogros_logo),
                                    contentDescription = "BABAKO",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                                )
                            }
                            Column {
                                Text("BABAKO", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                                Text("Marketplace Burkina Faso", style = MaterialTheme.typography.labelSmall, color = AmberSoft)
                            }
                        }
                        IconButton(onClick = onToggleDarkMode) {
                            Icon(
                                imageVector = if (darkModeEnabled) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Changer le thème",
                                tint = Color.White
                            )
                        }
                    }

                    Text(
                        text = "Achetez en gros ou au détail directement auprès de vendeurs vérifiés.",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text(
                        text = "Créez votre compte gratuit en 30 secondes pour accéder à tout le catalogue, aux demandes d'achat et à la messagerie WhatsApp directe.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onGoToRegister,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp).testTag("guest_start_button")
                        ) {
                            Text("Créer mon compte", color = Color.White, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Button(
                            onClick = onGoToGuide,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.18f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Text("Voir le guide", color = Color.White)
                        }
                    }
                }
            }
        }

        // Bento Highlights Row
        item {
            Text(
                text = "Ce qui vous attend sur BABAKO",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    BentoFeatureCard(
                        icon = Icons.Rounded.Verified,
                        title = "Vendeurs Vérifiés",
                        desc = "Badge vert sur les boutiques actives à Ouaga, Bobo, Koudougou…",
                        tint = VerifiedGreen
                    )
                }
                item {
                    BentoFeatureCard(
                        icon = Icons.Rounded.Campaign,
                        title = "Demandes d'Achat",
                        desc = "Publiez ce que vous cherchez, les fournisseurs vous écrivent sur WhatsApp.",
                        tint = AmberAccent
                    )
                }
                item {
                    BentoFeatureCard(
                        icon = Icons.Rounded.Chat,
                        title = "WhatsApp Direct",
                        desc = "Négociez les prix de gros et organisez la livraison en 1 clic.",
                        tint = WhatsAppBrand
                    )
                }
            }
        }

        // Preview locked notice card
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = AmberAccent)
                        Text("7 jours d'essai gratuit pour les vendeurs", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(
                        text = "Commerçants et grossistes : publiez vos articles avec photo, prix détail et prix gros dès votre inscription sans rien payer pendant 7 jours.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onGoToRegister,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Débloquer tout BABAKO", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoFeatureCard(
    icon: ImageVector,
    title: String,
    desc: String,
    tint: Color
) {
    Card(
        modifier = Modifier.width(220.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = CircleShape, color = tint.copy(alpha = 0.16f), modifier = Modifier.size(46.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = if (tint == WhatsAppBrand) WhatsAppInk else tint, modifier = Modifier.size(24.dp))
                }
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun GuestRoadmapTab(
    darkModeEnabled: Boolean,
    onToggleDarkMode: () -> Unit,
    onGoToRegister: () -> Unit
) {
    val steps = listOf(
        Triple("1. Choisissez votre profil", "Particulier (acheteur), Commerçant (revendeur) ou Grossiste (fournisseur).", Icons.Rounded.Person),
        Triple("2. Explorez le catalogue", "Filtrez par ville/quartier, rayon local et repérez les badges Vendeur Vérifié.", Icons.Rounded.Storefront),
        Triple("3. Lancez des Demandes d'Achat", "Besoin de 30 sacs de riz ou d'un lot précis ? Publiez votre besoin en 1 minute.", Icons.Rounded.Campaign),
        Triple("4. Finalisez sur WhatsApp", "Discutez en direct, obtenez le prix de gros et suivez vos vues & clics boutique.", Icons.Rounded.RocketLaunch)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmeraldDeep)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Feuille de route", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text("Comment fonctionne BABAKO", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                }
                IconButton(onClick = onToggleDarkMode) {
                    Icon(
                        imageVector = if (darkModeEnabled) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Thème",
                        tint = Color.White
                    )
                }
            }
        }

        items(steps) { (title, desc, icon) ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Profiles comparison
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("3 Profils adaptés à chacun", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    ProfilePerk("Particulier", "Achat facile, favoris, demandes d'achat & 3 annonces gratuites.")
                    ProfilePerk("Commerçant", "Boutique dédiée, prix détail + gros, statistiques & 7j d'essai gratuit.")
                    ProfilePerk("Grossiste", "Badge ambre Grossiste, Vendeur Vérifié & offres directes aux acheteurs.")
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onGoToRegister,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("Passer à l'inscription", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfilePerk(role: String, detail: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(18.dp))
        Column {
            Text(role, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun GuestAuthTab(
    isAuthLoading: Boolean,
    authError: String?,
    onClearAuthError: () -> Unit,
    darkModeEnabled: Boolean,
    onToggleDarkMode: () -> Unit,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, String, String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .imePadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmeraldDeep)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Accès BABAKO", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text("Inscription ou connexion rapide", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                }
                IconButton(onClick = onToggleDarkMode) {
                    Icon(
                        imageVector = if (darkModeEnabled) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Thème",
                        tint = Color.White
                    )
                }
            }
        }
        item {
            AuthCard(
                isLoading = isAuthLoading,
                serverError = authError,
                onClearError = onClearAuthError,
                onLogin = onLogin,
                onRegister = onRegister,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}
