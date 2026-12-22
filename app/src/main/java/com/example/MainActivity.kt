package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.UserRole
import com.example.data.openExternalUrl
import com.example.ui.AppTab
import com.example.ui.FasoGrosViewModel
import com.example.ui.UiEvent
import com.example.ui.components.CartBottomSheet
import com.example.ui.components.CreateGroupOrderSheet
import com.example.ui.components.EscrowOrderSheet
import com.example.ui.components.JoinGroupOrderSheet
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.GroupOrdersScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.RfqScreen
import com.example.ui.theme.FasoGrosTheme
import com.example.ui.theme.FasoNavy
import com.example.ui.theme.FasoOffWhite
import com.example.ui.theme.FasoOrange
import com.example.ui.theme.FasoOrangeSoft
import com.example.ui.theme.FasoRed
import com.example.ui.theme.FasoSlate
import com.example.ui.theme.FasoWhite
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(FasoNavy.toArgb()),
            navigationBarStyle = SystemBarStyle.light(FasoWhite.toArgb(), FasoNavy.toArgb())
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
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun FasoGrosApp(vm: FasoGrosViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val adminState by vm.adminState.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle()
    val orderProduct by vm.selectedProductForOrder.collectAsStateWithLifecycle()
    val groupProduct by vm.selectedProductForGroup.collectAsStateWithLifecycle()
    val groupToJoin by vm.selectedGroupToJoin.collectAsStateWithLifecycle()
    val showCart by vm.showCartSheet.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.CATALOG) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var lastSnackIsError by remember { mutableStateOf(false) }

    val role = UserRole.fromKey(uiState.currentUser?.role)
    val canSeeWholesale = role == UserRole.MERCHANT || role == UserRole.WHOLESALER || role == UserRole.SUPER_ADMIN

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

    val navItems = remember {
        listOf(
            NavItem(AppTab.CATALOG, Icons.Rounded.Storefront, Icons.Outlined.Storefront),
            NavItem(AppTab.GROUP_ORDERS, Icons.Rounded.Groups, Icons.Outlined.Groups),
            NavItem(AppTab.RFQ, Icons.Rounded.RequestQuote, Icons.Outlined.RequestQuote),
            NavItem(AppTab.ORDERS, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
            NavItem(AppTab.ACCOUNT, Icons.Rounded.Person, Icons.Outlined.Person)
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = FasoOffWhite,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = if (lastSnackIsError) FasoRed else FasoNavy,
                    contentColor = FasoWhite
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = FasoWhite, tonalElevation = 8.dp) {
                navItems.forEach { item ->
                    val selected = currentTab == item.tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = item.tab },
                        icon = {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.tab.label,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        label = { Text(item.tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = FasoOrange,
                            selectedTextColor = FasoOrange,
                            indicatorColor = FasoOrangeSoft,
                            unselectedIconColor = FasoSlate,
                            unselectedTextColor = FasoSlate
                        ),
                        modifier = Modifier.testTag("nav_${item.tab.route}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())) {
            when (currentTab) {
                AppTab.CATALOG -> CatalogScreen(
                    uiState = uiState,
                    onRoleFilterSelected = vm::updateRoleFilter,
                    onCitySelected = vm::updateCity,
                    onCategorySelected = vm::updateCategory,
                    onSearchChanged = vm::updateSearchQuery,
                    onRefresh = { vm.syncFromServer(silent = false) },
                    onOpenCart = { vm.setCartVisible(true) },
                    onAddToCart = { vm.addToCart(it, 1) },
                    onOrderClick = { vm.openOrderSheet(it) },
                    onGroupClick = { vm.openCreateGroupSheet(it) }
                )
                AppTab.GROUP_ORDERS -> GroupOrdersScreen(
                    uiState = uiState,
                    onJoinClick = { vm.openJoinGroupSheet(it) }
                )
                AppTab.RFQ -> RfqScreen(
                    uiState = uiState,
                    onPublishRfq = vm::publishRfq,
                    onSubmitOffer = vm::submitOffer,
                    onUnlockOffer = vm::unlockOffer,
                    onBuyRfqCredits = { vm.initiatePayment("rfq_credits", null) }
                )
                AppTab.ORDERS -> OrdersScreen(
                    uiState = uiState,
                    onPayOrder = { orderId -> vm.initiatePayment("order", orderId) },
                    onShipOrder = vm::shipOrder,
                    onConfirmDeliveryPin = vm::confirmDelivery,
                    onReportDispute = vm::reportDispute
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

    if (showCart) {
        CartBottomSheet(
            items = uiState.cartItems,
            onDismiss = { vm.setCartVisible(false) },
            onRemoveItem = vm::removeFromCart,
            onCheckout = vm::checkoutCart
        )
    }

    orderProduct?.let { product ->
        EscrowOrderSheet(
            product = product,
            canSeeWholesale = canSeeWholesale || product.sellerId == uiState.currentUser?.id,
            onDismiss = { vm.openOrderSheet(null) },
            onConfirm = { qty -> vm.placeOrder(product, qty) }
        )
    }

    groupProduct?.let { product ->
        CreateGroupOrderSheet(
            product = product,
            onDismiss = { vm.openCreateGroupSheet(null) },
            onConfirm = { target, init -> vm.launchGroupOrder(product, target, init) }
        )
    }

    groupToJoin?.let { group ->
        JoinGroupOrderSheet(
            groupOrder = group,
            onDismiss = { vm.openJoinGroupSheet(null) },
            onConfirm = { qty -> vm.joinGroupOrder(group, qty) }
        )
    }

    updateState.availableUpdate?.let { update ->
        AlertDialog(
            onDismissRequest = { vm.dismissUpdateDialog() },
            containerColor = FasoWhite,
            title = {
                Text(
                    text = "Nouvelle mise à jour BABAKO disponible",
                    style = MaterialTheme.typography.titleLarge,
                    color = FasoNavy
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Version ${update.versionName} prête à installer.",
                        style = MaterialTheme.typography.titleSmall,
                        color = FasoOrange
                    )
                    if (update.releaseNotes.isNotBlank()) {
                        Text(
                            text = update.releaseNotes.take(400),
                            style = MaterialTheme.typography.bodySmall,
                            color = FasoSlate
                        )
                    }
                    if (updateState.isDownloading) {
                        val pct = (updateState.progress * 100).toInt().coerceIn(0, 100)
                        LinearProgressIndicator(
                            progress = { updateState.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = FasoOrange
                        )
                        Text(
                            text = if (pct > 0) "Téléchargement : $pct %" else "Téléchargement en cours…",
                            style = MaterialTheme.typography.bodySmall,
                            color = FasoNavy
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
                    colors = ButtonDefaults.buttonColors(containerColor = FasoOrange),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = when {
                            updateState.isDownloading -> "Téléchargement…"
                            updateState.needsPermission -> "Installer la mise à jour"
                            else -> "Mettre à jour maintenant"
                        },
                        color = FasoWhite
                    )
                }
            },
            dismissButton = {
                if (!updateState.isDownloading) {
                    TextButton(onClick = { vm.dismissUpdateDialog() }) {
                        Text("Plus tard", color = FasoSlate)
                    }
                }
            }
        )
    }
}
