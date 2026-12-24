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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.openExternalUrl
import com.example.ui.AppTab
import com.example.ui.FasoGrosViewModel
import com.example.ui.UiEvent
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AddProductProdSheet
import com.example.ui.screens.BuyRequestsScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.GuestOnboardingShell
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PremiumSubscriptionScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.SellerStoreScreen
import com.example.ui.screens.SplashIntroScreen
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FasoGrosTheme
import com.example.ui.theme.FasoRed
import com.example.ui.theme.InkDark
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(EmeraldDeep.toArgb()),
            navigationBarStyle = SystemBarStyle.light(SurfaceWhite.toArgb(), InkDark.toArgb())
        )
        setContent {
            val vm: FasoGrosViewModel = viewModel()
            val uiState by vm.uiState.collectAsStateWithLifecycle()
            FasoGrosTheme(darkTheme = uiState.darkModeEnabled) {
                FasoGrosApp(vm = vm)
            }
        }
    }
}

private data class NavTabSpec(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0
)

@Composable
fun FasoGrosApp(vm: FasoGrosViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle()
    val detailProduct by vm.selectedProductForDetail.collectAsStateWithLifecycle()
    val sellerStore by vm.selectedSellerStore.collectAsStateWithLifecycle()
    val showFavorites by vm.showFavoritesSheet.collectAsStateWithLifecycle()
    val showOrders by vm.showOrdersSheet.collectAsStateWithLifecycle()
    val showPublish by vm.showPublishSheet.collectAsStateWithLifecycle()
    val showPremium by vm.showPremiumScreen.collectAsStateWithLifecycle()
    val vendorReviews by vm.vendorReviews.collectAsStateWithLifecycle()

    var showSplash by rememberSaveable { mutableStateOf(true) }
    var currentTab by remember { mutableStateOf(AppTab.CATALOG) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var lastSnackIsError by remember { mutableStateOf(false) }

    val user = uiState.currentUser
    val isSeller = user?.role == "merchant" || user?.role == "wholesaler"
    val isExpiredSeller = isSeller && user?.isSuperAdmin != true && user?.subscriptionStatus == "expired"
    val cartCount = uiState.cartItems.size

    LaunchedEffect(vm) {
        vm.events.collectLatest { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    lastSnackIsError = event.isError
                    snackbarHostState.showSnackbar(event.text)
                }
                is UiEvent.NavigateToTab -> {
                    if (event.tab == AppTab.PUBLISH) {
                        vm.setPublishVisible(true)
                    } else {
                        currentTab = event.tab
                    }
                }
                is UiEvent.OpenUrl -> openExternalUrl(context, event.url)
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshCurrentUser()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val openPublishAction: () -> Unit = {
        val current = user
        val myActiveCount = if (current != null) uiState.products.count { it.sellerId == current.id && it.isActive } else 0
        if (current != null && !current.hasActivePremium && myActiveCount >= 5) {
            vm.setPremiumVisible(true)
            lastSnackIsError = true
            scope.launch {
                snackbarHostState.showSnackbar("Limite atteinte (5/5 produits actifs). Passez Premium pour publier en illimité !")
            }
        } else {
            vm.setPublishVisible(true)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            showSplash -> {
                SplashIntroScreen(onFinished = { showSplash = false })
            }

            user == null -> {
                // Restricted 3-tab guest roadmap shell when signed out
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = if (lastSnackIsError) FasoRed else MaterialTheme.colorScheme.inverseSurface,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                ) { _ ->
                    GuestOnboardingShell(
                        isAuthLoading = uiState.isAuthLoading,
                        authError = uiState.authError,
                        onClearAuthError = vm::clearAuthError,
                        darkModeEnabled = uiState.darkModeEnabled,
                        onToggleDarkMode = vm::toggleDarkMode,
                        onLogin = vm::login,
                        onRegister = vm::register
                    )
                }
            }

            else -> {
                // Full 5-tab authenticated 2027 Bento marketplace
                val navTabs = remember(isSeller, cartCount) {
                    listOf(
                        NavTabSpec(AppTab.CATALOG, "Accueil", Icons.Rounded.Home, Icons.Outlined.Home),
                        NavTabSpec(AppTab.REQUESTS, "Demandes", Icons.Rounded.Campaign, Icons.Outlined.Campaign),
                        NavTabSpec(AppTab.PUBLISH, "Publier", Icons.Rounded.Add, Icons.Rounded.Add),
                        NavTabSpec(AppTab.CART, "Panier", Icons.Rounded.ShoppingCart, Icons.Outlined.ShoppingCart, badgeCount = cartCount),
                        NavTabSpec(
                            AppTab.ACCOUNT,
                            if (isSeller) "Boutique" else "Compte",
                            if (isSeller) Icons.Rounded.Storefront else Icons.Rounded.Person,
                            if (isSeller) Icons.Outlined.Storefront else Icons.Outlined.Person
                        )
                    )
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = if (lastSnackIsError) FasoRed else MaterialTheme.colorScheme.inverseSurface,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    },
                    bottomBar = {
                        BabakoFiveTabBar(
                            tabs = navTabs,
                            currentTab = currentTab,
                            onSelectTab = { tab ->
                                if (tab == AppTab.PUBLISH) {
                                    openPublishAction()
                                } else {
                                    currentTab = tab
                                }
                            }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        when (currentTab) {
                            AppTab.CATALOG, AppTab.PUBLISH -> CatalogScreen(
                                uiState = uiState,
                                onRoleFilterSelected = vm::updateRoleFilter,
                                onCitySelected = vm::updateCity,
                                onCategorySelected = vm::updateCategory,
                                onToggleWholesaleOnly = vm::toggleWholesaleOnly,
                                onTogglePromoOnly = vm::togglePromoOnly,
                                onToggleCodOnly = vm::toggleCodOnly,
                                onSearchChanged = vm::updateSearchQuery,
                                onRefresh = { vm.syncFromServer(silent = false) },
                                onProductClick = { vm.openProductDetail(it) },
                                onSellerClick = { vm.openSellerStore(it) },
                                onToggleFavorite = vm::toggleFavorite,
                                onOpenFavorites = { vm.setFavoritesVisible(true) },
                                onToggleDarkMode = vm::toggleDarkMode,
                                onOpenRequestsTab = { currentTab = AppTab.REQUESTS },
                                onOpenPublishSheet = openPublishAction,
                                onOpenPremium = { vm.setPremiumVisible(true) }
                            )
                            AppTab.REQUESTS -> BuyRequestsScreen(
                                uiState = uiState,
                                onCreateRequest = vm::createBuyRequest,
                                onDeleteRequest = vm::deleteBuyRequest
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
                                onLogin = vm::login,
                                onRegister = vm::register,
                                onClearAuthError = vm::clearAuthError,
                                onRedeemCode = vm::redeemActivationCode,
                                onClearRedeemFeedback = vm::clearRedeemFeedback,
                                onSubmitSubscriptionRequest = vm::submitSubscriptionRequest,
                                onRefreshSubscriptionRequests = vm::refreshMySubscriptionRequests,
                                onClearSubRequestFeedback = vm::clearSubRequestFeedback,
                                onLogout = vm::logout,
                                onDeleteAccount = vm::deleteAccountPermanently,
                                onCreateProduct = vm::createProductWithOptionalPhoto,
                                onEditProduct = vm::editProductWithOptionalPhoto,
                                onDeleteProduct = vm::deleteOwnProduct,
                                onUpdateStock = vm::updateStock,
                                onOpenOrders = { vm.setOrdersVisible(true) },
                                onOpenFavorites = { vm.setFavoritesVisible(true) },
                                onOpenPremium = { vm.setPremiumVisible(true) },
                                onRefreshProfile = vm::refreshCurrentUser,
                                onToggleDarkMode = vm::toggleDarkMode
                            )
                        }
                    }
                }

                // Full-screen Favorites overlay
                AnimatedVisibility(
                    visible = showFavorites,
                    enter = fadeIn() + slideInVertically { it / 6 },
                    exit = fadeOut() + slideOutVertically { it / 6 }
                ) {
                    FavoritesScreen(
                        allProducts = uiState.products,
                        favoriteIds = uiState.favoriteIds,
                        onBack = { vm.setFavoritesVisible(false) },
                        onProductClick = { vm.openProductDetail(it) },
                        onSellerClick = { vm.openSellerStore(it) },
                        onToggleFavorite = vm::toggleFavorite
                    )
                }

                // Full-screen Seller Store overlay
                AnimatedVisibility(
                    visible = sellerStore != null,
                    enter = fadeIn() + slideInVertically { it / 6 },
                    exit = fadeOut() + slideOutVertically { it / 6 }
                ) {
                    sellerStore?.let { store ->
                        SellerStoreScreen(
                            seller = store,
                            currentUserId = user.id,
                            vendorReviews = vendorReviews,
                            allProducts = uiState.products,
                            favoriteIds = uiState.favoriteIds,
                            onBack = { vm.closeSellerStore() },
                            onProductClick = { vm.openProductDetail(it) },
                            onToggleFavorite = vm::toggleFavorite,
                            onSubmitReview = vm::submitVendorReview
                        )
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
                            .background(MaterialTheme.colorScheme.background)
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
                                    tint = Color.White
                                )
                            }
                            Text(
                                text = "Mes Commandes",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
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
                            currentUserId = user.id,
                            vendorReviews = vendorReviews,
                            isFavorite = uiState.favoriteIds.contains(product.id),
                            onToggleFavorite = { vm.toggleFavorite(product.id) },
                            onSellerClick = { vm.openSellerStore(it) },
                            onSubmitReview = vm::submitVendorReview,
                            onWhatsappTracked = { vm.trackWhatsappClick(product.id) },
                            onDismiss = { vm.openProductDetail(null) },
                            onAddToCart = { p, qty -> vm.addToCart(p, qty) }
                        )
                    }
                }

                // Central Publish Product Bottom Sheet
                if (showPublish) {
                    AddProductProdSheet(
                        isSeller = user.role != "individual",
                        defaultWhatsappPhone = user.phone,
                        onDismiss = { vm.setPublishVisible(false) },
                        onSubmit = { title, cat, desc, uri, whatsapp, unit, wholesale, originalPrice, cashOnDelivery, moq, stock ->
                            vm.createProductWithOptionalPhoto(title, cat, desc, uri, whatsapp, unit, wholesale, originalPrice, cashOnDelivery, moq, stock)
                            vm.setPublishVisible(false)
                        }
                    )
                }

                // Full-screen Premium / Abonnements overlay (accessible from Accueil & Profil/Ma Boutique)
                AnimatedVisibility(
                    visible = showPremium,
                    enter = fadeIn() + slideInVertically { it / 6 },
                    exit = fadeOut() + slideOutVertically { it / 6 }
                ) {
                    PremiumSubscriptionScreen(
                        user = user,
                        requests = uiState.mySubscriptionRequests,
                        isSubmitting = uiState.isSubmittingSubRequest,
                        successMessage = uiState.subRequestMessage,
                        errorMessage = uiState.subRequestError,
                        onSubmitRequest = vm::submitSubscriptionRequest,
                        onRefreshRequests = vm::refreshMySubscriptionRequests,
                        onClearFeedback = vm::clearSubRequestFeedback,
                        onDismiss = { vm.setPremiumVisible(false) }
                    )
                }
            }
        }

        // Discreet Play Store-style non-blocking OTA update banner
        val showUpdateBanner = updateState.availableUpdate != null && !updateState.isBannerDismissed && !showSplash
        AnimatedVisibility(
            visible = showUpdateBanner,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    bottom = if (user != null) 76.dp else 12.dp
                )
        ) {
            updateState.availableUpdate?.let { update ->
                val isError = !updateState.error.isNullOrBlank()
                val pct = (updateState.progress * 100).toInt().coerceIn(0, 100)
                val sizeLabel = remember(update.sizeBytes) {
                    if (update.sizeBytes > 0L) {
                        val mb = update.sizeBytes.toDouble() / (1024.0 * 1024.0)
                        String.format(java.util.Locale.FRANCE, "%.1f Mo", mb)
                    } else {
                        "Mise à jour légère"
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    border = BorderStroke(
                        1.dp,
                        if (isError) FasoRed.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ota_update_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isError) FasoRed.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = if (isError) FasoRed else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(8.dp).size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (updateState.isDownloading) {
                                        "Mise à jour ${update.versionName}…"
                                    } else {
                                        "BABAKO ${update.versionName} disponible"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        isError -> updateState.error.orEmpty()
                                        updateState.isDownloading -> if (pct > 0) "Téléchargement en arrière-plan : $pct %" else "Téléchargement en arrière-plan…"
                                        updateState.needsPermission -> "Autorisez l'installation puis touchez Installer"
                                        else -> "$sizeLabel • Sans interruption"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isError) FasoRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!updateState.isDownloading) {
                                Button(
                                    onClick = { vm.startAppUpdate(context) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isError) FasoRed else MaterialTheme.colorScheme.primary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("ota_update_action_button")
                                ) {
                                    Text(
                                        text = when {
                                            updateState.needsPermission -> "Installer"
                                            isError -> "Réessayer"
                                            else -> "Mettre à jour"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                            IconButton(
                                onClick = { vm.dismissUpdateDialog() },
                                modifier = Modifier.testTag("ota_update_dismiss_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Masquer la bannière",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (updateState.isDownloading) {
                            LinearProgressIndicator(
                                progress = { updateState.progress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BabakoFiveTabBar(
    tabs: List<NavTabSpec>,
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(68.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            tabs.forEach { item ->
                if (item.tab == AppTab.PUBLISH) {
                    // Highlighted central Emerald "Publier" action pill
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, radius = 28.dp),
                                role = Role.Button,
                                onClick = { onSelectTab(AppTab.PUBLISH) }
                            )
                            .padding(vertical = 6.dp)
                            .testTag("nav_publish"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EmeraldPrimary,
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(width = 50.dp, height = 34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Publier un produit",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    val selected = currentTab == item.tab
                    val activeTint = MaterialTheme.colorScheme.primary
                    val inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true),
                                role = Role.Tab,
                                onClick = { onSelectTab(item.tab) }
                            )
                            .padding(vertical = 8.dp)
                            .testTag("nav_${item.tab.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                )
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BadgedBox(
                                badge = {
                                    if (item.badgeCount > 0) {
                                        Badge(containerColor = AmberAccent) {
                                            Text(
                                                text = if (item.badgeCount > 99) "99+" else "${item.badgeCount}",
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                    tint = if (selected) activeTint else inactiveTint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) activeTint else inactiveTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
