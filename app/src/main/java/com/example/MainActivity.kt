package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.openExternalUrl
import com.example.ui.AppTab
import com.example.ui.FasoGrosViewModel
import com.example.ui.UiEvent
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BgClean
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.FasoGrosTheme
import com.example.ui.theme.FasoRed
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSlate
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(EmeraldDeep.toArgb()),
            navigationBarStyle = SystemBarStyle.light(SurfaceWhite.toArgb(), InkDark.toArgb())
        )
        setContent {
            FasoGrosTheme {
                FasoGrosApp()
            }
        }
    }
}

private data class NavItem(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0
)

@Composable
fun FasoGrosApp(vm: FasoGrosViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val adminState by vm.adminState.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle()
    val detailProduct by vm.selectedProductForDetail.collectAsStateWithLifecycle()
    val showOrders by vm.showOrdersSheet.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.CATALOG) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var lastSnackIsError by remember { mutableStateOf(false) }

    val isSeller = uiState.currentUser?.role == "merchant" || uiState.currentUser?.role == "wholesaler"
    val cartCount = uiState.cartItems.size

    LaunchedEffect(vm) {
        vm.events.collectLatest { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    lastSnackIsError = event.isError
                    snackbarHostState.showSnackbar(event.text)
                }
                is UiEvent.NavigateToTab -> currentTab = event.tab
                is UiEvent.OpenUrl -> openExternalUrl(context, event.url)
            }
        }
    }

    val navItems = remember(isSeller, cartCount) {
        listOf(
            NavItem(AppTab.CATALOG, "Accueil", Icons.Rounded.Home, Icons.Outlined.Home),
            NavItem(AppTab.CATEGORIES, "Catégories", Icons.Rounded.GridView, Icons.Outlined.GridView),
            NavItem(AppTab.CART, "Panier", Icons.Rounded.ShoppingCart, Icons.Outlined.ShoppingCart, badgeCount = cartCount),
            NavItem(
                AppTab.ACCOUNT,
                if (isSeller) "Ma Boutique" else "Compte",
                if (isSeller) Icons.Rounded.Storefront else Icons.Rounded.Person,
                if (isSeller) Icons.Outlined.Storefront else Icons.Outlined.Person
            )
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = BgClean,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = if (lastSnackIsError) FasoRed else InkDark,
                        contentColor = SurfaceWhite,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            bottomBar = {
                NavigationBar(containerColor = SurfaceWhite, tonalElevation = 6.dp) {
                    navItems.forEach { item ->
                        val selected = currentTab == item.tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = item.tab },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (item.badgeCount > 0) {
                                            Badge(containerColor = AmberAccent) {
                                                Text(
                                                    text = if (item.badgeCount > 99) "99+" else "${item.badgeCount}",
                                                    color = SurfaceWhite,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = EmeraldPrimary,
                                selectedTextColor = EmeraldPrimary,
                                indicatorColor = EmeraldSoft,
                                unselectedIconColor = InkMuted,
                                unselectedTextColor = InkMuted
                            ),
                            modifier = Modifier.testTag("nav_${item.tab.route}")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                when (currentTab) {
                    AppTab.CATALOG -> CatalogScreen(
                        uiState = uiState,
                        onRoleFilterSelected = vm::updateRoleFilter,
                        onCitySelected = vm::updateCity,
                        onCategorySelected = vm::updateCategory,
                        onSearchChanged = vm::updateSearchQuery,
                        onRefresh = { vm.syncFromServer(silent = false) },
                        onProductClick = { vm.openProductDetail(it) },
                        onOpenSellTab = { currentTab = AppTab.ACCOUNT }
                    )
                    AppTab.CATEGORIES -> CategoriesScreen(
                        uiState = uiState,
                        onSelectCategory = { cat ->
                            vm.updateCategory(cat)
                            currentTab = AppTab.CATALOG
                        }
                    )
                    AppTab.CART -> CartScreen(
                        uiState = uiState,
                        onRemoveItem = vm::removeFromCart,
                        onCheckout = vm::checkoutCart,
                        onOpenCatalog = { currentTab = AppTab.CATALOG },
                        onOpenOrders = { vm.setOrdersVisible(true) }
                    )
                    AppTab.ACCOUNT -> AccountScreen(
                        uiState = uiState,
                        adminState = adminState,
                        onLogin = vm::login,
                        onRegister = vm::register,
                        onLogout = vm::logout,
                        onDeleteAccount = vm::deleteAccountPermanently,
                        onCreateProduct = vm::createProductWithOptionalPhoto,
                        onUpdateStock = vm::updateStock,
                        onOpenOrders = { vm.setOrdersVisible(true) },
                        onLoadAdmin = vm::loadAdminDashboard,
                        onUpdateSubscription = vm::updateUserSubscription,
                        onModerateProduct = vm::moderateProduct,
                        onDeleteProduct = vm::deleteAdminProduct,
                        onVerifyWholesaler = vm::verifyWholesaler,
                        onResolveDispute = vm::resolveDispute
                    )
                }
            }
        }

        // Full-screen Orders overlay (from Cart or Account)
        AnimatedVisibility(
            visible = showOrders,
            enter = fadeIn() + slideInVertically { it / 6 },
            exit = fadeOut() + slideOutVertically { it / 6 }
        ) {
            BackHandler { vm.setOrdersVisible(false) }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgClean)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmeraldDeep)
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { vm.setOrdersVisible(false) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Retour",
                            tint = SurfaceWhite
                        )
                    }
                    Text(
                        text = "Mes Commandes",
                        style = MaterialTheme.typography.titleLarge,
                        color = SurfaceWhite
                    )
                }
                OrdersScreen(
                    uiState = uiState,
                    onPayOrder = { orderId -> vm.initiatePayment("order", orderId) },
                    onShipOrder = vm::shipOrder,
                    onConfirmDeliveryPin = vm::confirmDelivery,
                    onReportDispute = vm::reportDispute,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Full-screen Product Detail View
        AnimatedVisibility(
            visible = detailProduct != null,
            enter = fadeIn() + slideInVertically { it / 5 },
            exit = fadeOut() + slideOutVertically { it / 5 }
        ) {
            detailProduct?.let { product ->
                ProductDetailScreen(
                    product = product,
                    onDismiss = { vm.openProductDetail(null) },
                    onAddToCart = { p, qty -> vm.addToCart(p, qty) }
                )
            }
        }
    }

    // OTA GitHub Releases Auto-Update Dialog
    updateState.availableUpdate?.let { update ->
        AlertDialog(
            onDismissRequest = { vm.dismissUpdateDialog() },
            containerColor = SurfaceWhite,
            title = {
                Text(
                    text = "Nouvelle mise à jour BABAKO disponible",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkDark
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Version ${update.versionName} prête à installer.",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldPrimary
                    )
                    if (update.releaseNotes.isNotBlank()) {
                        Text(
                            text = update.releaseNotes.take(400),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSlate
                        )
                    }
                    if (updateState.isDownloading) {
                        val pct = (updateState.progress * 100).toInt().coerceIn(0, 100)
                        LinearProgressIndicator(
                            progress = { updateState.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = EmeraldPrimary
                        )
                        Text(
                            text = if (pct > 0) "Téléchargement : $pct %" else "Téléchargement en cours…",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkDark
                        )
                    }
                    updateState.error?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = FasoRed
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { vm.startAppUpdate(context) },
                    enabled = !updateState.isDownloading,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = when {
                            updateState.isDownloading -> "Téléchargement…"
                            updateState.needsPermission -> "Installer la mise à jour"
                            else -> "Mettre à jour maintenant"
                        },
                        color = SurfaceWhite
                    )
                }
            },
            dismissButton = {
                if (!updateState.isDownloading) {
                    TextButton(onClick = { vm.dismissUpdateDialog() }) {
                        Text("Plus tard", color = InkSlate)
                    }
                }
            }
        )
    }
}
