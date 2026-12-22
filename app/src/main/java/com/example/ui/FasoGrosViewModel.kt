package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppResult
import com.example.data.FasoConstants
import com.example.data.FasoGrosRepository
import com.example.data.local.CartItemEntity
import com.example.data.local.FasoGrosDatabase
import com.example.data.local.GroupOrderEntity
import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import com.example.data.local.RfqOfferEntity
import com.example.data.local.RfqRequestEntity
import com.example.data.local.UserEntity
import com.example.data.remote.AdminDisputeDto
import com.example.data.remote.AdminStatsDto
import com.example.data.remote.UserDto
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val route: String, val label: String) {
    CATALOG("catalog", "Catalogue"),
    GROUP_ORDERS("group_orders", "Groupés"),
    RFQ("rfq", "Devis"),
    ORDERS("orders", "Commandes"),
    ACCOUNT("account", "Compte")
}

data class AdminDashboardState(
    val isLoading: Boolean = false,
    val stats: AdminStatsDto? = null,
    val pendingWholesalers: List<UserDto> = emptyList(),
    val disputes: List<AdminDisputeDto> = emptyList(),
    val error: String? = null
)

data class FasoUiState(
    val currentUser: UserEntity? = null,
    val products: List<ProductEntity> = emptyList(),
    val filteredProducts: List<ProductEntity> = emptyList(),
    val cartItems: List<CartItemEntity> = emptyList(),
    val groupOrders: List<GroupOrderEntity> = emptyList(),
    val orders: List<OrderEntity> = emptyList(),
    val rfqRequests: List<RfqRequestEntity> = emptyList(),
    val rfqOffers: List<RfqOfferEntity> = emptyList(),
    val selectedRoleFilter: String = "all",
    val selectedCity: String = "Toutes",
    val selectedCategory: String = "Tout",
    val searchQuery: String = "",
    val apiBaseUrl: String = FasoConstants.DEFAULT_API_URL,
    val isBackendConnected: Boolean = false,
    val isSyncing: Boolean = false,
    val isAuthLoading: Boolean = false,
    val lastSyncError: String? = null
)

sealed interface UiEvent {
    data class ShowMessage(val text: String, val isError: Boolean = false) : UiEvent
    data class NavigateToTab(val tab: AppTab) : UiEvent
    data class OpenUrl(val url: String) : UiEvent
}

private data class CatalogFilter(
    val role: String = "all",
    val city: String = "Toutes",
    val category: String = "Tout",
    val query: String = ""
)

class FasoGrosViewModel(application: Application) : AndroidViewModel(application) {
    private val database = FasoGrosDatabase.getInstance(application)
    private val repository = FasoGrosRepository(application, database.dao())

    private val _roleFilter = MutableStateFlow("all")
    private val _cityFilter = MutableStateFlow("Toutes")
    private val _categoryFilter = MutableStateFlow("Tout")
    private val _searchQuery = MutableStateFlow("")
    private val _isConnected = MutableStateFlow(false)
    private val _isSyncing = MutableStateFlow(false)
    private val _isAuthLoading = MutableStateFlow(false)
    private val _lastError = MutableStateFlow<String?>(null)

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 10)
    val events = _events.asSharedFlow()

    private val _selectedProductForOrder = MutableStateFlow<ProductEntity?>(null)
    val selectedProductForOrder: StateFlow<ProductEntity?> = _selectedProductForOrder.asStateFlow()

    private val _selectedProductForGroup = MutableStateFlow<ProductEntity?>(null)
    val selectedProductForGroup: StateFlow<ProductEntity?> = _selectedProductForGroup.asStateFlow()

    private val _selectedGroupToJoin = MutableStateFlow<GroupOrderEntity?>(null)
    val selectedGroupToJoin: StateFlow<GroupOrderEntity?> = _selectedGroupToJoin.asStateFlow()

    private val _showCartSheet = MutableStateFlow(false)
    val showCartSheet: StateFlow<Boolean> = _showCartSheet.asStateFlow()

    private val _adminState = MutableStateFlow(AdminDashboardState())
    val adminState: StateFlow<AdminDashboardState> = _adminState.asStateFlow()

    private val filters = combine(_roleFilter, _cityFilter, _categoryFilter, _searchQuery) { role, city, cat, q ->
        CatalogFilter(role, city, cat, q)
    }

    private val coreData = combine(
        repository.currentUser,
        repository.products,
        repository.cartItems,
        repository.groupOrders,
        repository.orders
    ) { user, prods, cart, groups, orders ->
        CoreBundle(user, prods, cart, groups, orders)
    }

    private val metaData = combine(
        repository.rfqRequests,
        repository.rfqOffers,
        repository.apiBaseUrl,
        _isConnected,
        _isSyncing
    ) { rfqs, offers, url, connected, syncing ->
        MetaBundle(rfqs, offers, url, connected, syncing)
    }

    val uiState: StateFlow<FasoUiState> = combine(
        coreData,
        metaData,
        _isAuthLoading,
        _lastError,
        filters
    ) { core, meta, authLoading, err, filter ->
        val q = filter.query.trim().lowercase()
        val filtered = core.products.filter { p ->
            val matchRole = filter.role == "all" || p.sellerRole == filter.role
            val matchCity = filter.city == "Toutes" || p.sellerCity == filter.city
            val matchCat = filter.category == "Tout" || p.category == filter.category
            val matchQ = q.isEmpty() ||
                p.title.lowercase().contains(q) ||
                p.description.lowercase().contains(q) ||
                p.sellerName.lowercase().contains(q)
            matchRole && matchCity && matchCat && matchQ
        }
        FasoUiState(
            currentUser = core.user,
            products = core.products,
            filteredProducts = filtered,
            cartItems = core.cart,
            groupOrders = core.groups,
            orders = core.orders,
            rfqRequests = meta.rfqs,
            rfqOffers = meta.offers,
            selectedRoleFilter = filter.role,
            selectedCity = filter.city,
            selectedCategory = filter.category,
            searchQuery = filter.query,
            apiBaseUrl = meta.apiUrl,
            isBackendConnected = meta.connected,
            isSyncing = meta.syncing,
            isAuthLoading = authLoading,
            lastSyncError = err
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FasoUiState()
    )

    init {
        viewModelScope.launch {
            repository.initializeSession()
            syncFromServer(silent = true)
        }
    }

    fun updateRoleFilter(role: String) { _roleFilter.value = role }
    fun updateCity(city: String) { _cityFilter.value = city }
    fun updateCategory(category: String) { _categoryFilter.value = category }
    fun updateSearchQuery(query: String) { _searchQuery.value = query }
    fun openOrderSheet(product: ProductEntity?) { _selectedProductForOrder.value = product }
    fun openCreateGroupSheet(product: ProductEntity?) { _selectedProductForGroup.value = product }
    fun openJoinGroupSheet(group: GroupOrderEntity?) { _selectedGroupToJoin.value = group }
    fun setCartVisible(visible: Boolean) { _showCartSheet.value = visible }

    fun syncFromServer(silent: Boolean = false) {
        viewModelScope.launch {
            _isSyncing.value = true
            when (val res = repository.refreshAll()) {
                is AppResult.Success -> {
                    _isConnected.value = true
                    _lastError.value = null
                    if (!silent) emit("Données synchronisées avec PostgreSQL.")
                }
                is AppResult.Error -> {
                    _isConnected.value = false
                    _lastError.value = res.message
                    if (!silent) emit(res.message, isError = true)
                }
            }
            _isSyncing.value = false
        }
    }

    fun saveAndTestApiUrl(url: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            when (val res = repository.updateBaseUrl(url)) {
                is AppResult.Success -> {
                    _isConnected.value = res.data
                    _lastError.value = null
                    syncFromServer(silent = false)
                }
                is AppResult.Error -> {
                    _isConnected.value = false
                    _lastError.value = res.message
                    emit(res.message, isError = true)
                    _isSyncing.value = false
                }
            }
        }
    }

    fun register(fullName: String, phone: String, password: String, city: String, role: String) {
        if (_isAuthLoading.value) return
        viewModelScope.launch {
            _isAuthLoading.value = true
            when (val res = repository.register(fullName, phone, password, city, role)) {
                is AppResult.Success -> {
                    _isConnected.value = true
                    _lastError.value = null
                    emit(res.message ?: "Compte créé !")
                }
                is AppResult.Error -> emit(res.message, isError = true)
            }
            _isAuthLoading.value = false
        }
    }

    fun login(phone: String, password: String) {
        if (_isAuthLoading.value) return
        viewModelScope.launch {
            _isAuthLoading.value = true
            when (val res = repository.login(phone, password)) {
                is AppResult.Success -> {
                    _isConnected.value = true
                    _lastError.value = null
                    emit(res.message ?: "Connecté !")
                }
                is AppResult.Error -> emit(res.message, isError = true)
            }
            _isAuthLoading.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            emit("Déconnecté.")
        }
    }

    fun deleteAccountPermanently() {
        viewModelScope.launch {
            when (val res = repository.deleteAccountPermanently()) {
                is AppResult.Success -> emit(res.data)
                is AppResult.Error -> emit(res.message, isError = true)
            }
        }
    }

    fun addToCart(product: ProductEntity, qty: Int = 1) {
        if (!requireSignedIn()) return
        viewModelScope.launch {
            handleResult(repository.addToCart(product.id, qty))
        }
    }

    fun removeFromCart(productId: String) {
        viewModelScope.launch {
            handleResult(repository.removeFromCart(productId))
        }
    }

    fun checkoutCart() {
        if (!requireSignedIn()) return
        val items = uiState.value.cartItems
        viewModelScope.launch {
            when (val res = repository.checkoutCart(items)) {
                is AppResult.Success -> {
                    _showCartSheet.value = false
                    emit(res.message ?: "Commande créée !")
                    _events.tryEmit(UiEvent.NavigateToTab(AppTab.ORDERS))
                }
                is AppResult.Error -> emit(res.message, isError = true)
            }
        }
    }

    fun placeOrder(product: ProductEntity, qty: Int) {
        if (!requireSignedIn()) return
        viewModelScope.launch {
            when (val res = repository.createOrder(product.id, qty)) {
                is AppResult.Success -> {
                    _selectedProductForOrder.value = null
                    emit(res.message ?: "Commande créée !")
                    _events.tryEmit(UiEvent.NavigateToTab(AppTab.ORDERS))
                }
                is AppResult.Error -> emit(res.message, isError = true)
            }
        }
    }

    fun launchGroupOrder(product: ProductEntity, targetQty: Int, initialQty: Int) {
        if (!requireSignedIn()) return
        viewModelScope.launch {
            when (val res = repository.createGroupOrder(product.id, targetQty, initialQty)) {
                is AppResult.Success -> {
                    _selectedProductForGroup.value = null
                    emit(res.message ?: "Achat groupé ouvert !")
                    _events.tryEmit(UiEvent.NavigateToTab(AppTab.GROUP_ORDERS))
                }
                is AppResult.Error -> emit(res.message, isError = true)
            }
        }
    }

    fun joinGroupOrder(group: GroupOrderEntity, qty: Int) {
        if (!requireSignedIn()) return
        viewModelScope.launch {
            when (val res = repository.joinGroupOrder(group.id, qty)) {
                is AppResult.Success -> {
                    _selectedGroupToJoin.value = null
                    emit(res.message ?: "Participation enregistrée !")
                }
                is AppResult.Error -> emit(res.message, isError = true)
            }
        }
    }

    fun createProductWithOptionalPhoto(
        title: String,
        category: String,
        description: String,
        photoUri: Uri?,
        unitPrice: Int,
        wholesalePrice: Int?,
        moq: Int,
        stockQty: Int
    ) {
        if (!requireSignedIn()) return
        viewModelScope.launch {
            var uploadedUrl = ""
            if (photoUri != null) {
                when (val uploadRes = repository.uploadCompressedImage(photoUri)) {
                    is AppResult.Success -> uploadedUrl = uploadRes.data
                    is AppResult.Error -> {
                        emit(uploadRes.message, isError = true)
                        return@launch
                    }
                }
            }
            handleResult(
                repository.createProduct(title, category, description, uploadedUrl, unitPrice, wholesalePrice, moq, stockQty)
            )
        }
    }

    fun updateStock(productId: String, newStock: Int) {
        viewModelScope.launch {
            handleResult(repository.updateStock(productId, newStock))
        }
    }

    fun initiatePayment(purpose: String, targetId: String? = null) {
        if (!requireSignedIn()) return
        viewModelScope.launch {
            when (val res = repository.initiatePayment(purpose, targetId)) {
                is AppResult.Success -> {
                    val payUrl = res.data.paymentUrl
                    emit(res.message ?: "Paiement CinetPay prêt : ${res.data.paymentReference} (${res.data.amountFcfa} FCFA)")
                    if (res.data.configured && !payUrl.isNullOrBlank()) {
                        _events.tryEmit(UiEvent.OpenUrl(payUrl))
                    }
                }
                is AppResult.Error -> emit(res.message, isError = true)
            }
        }
    }

    fun shipOrder(orderId: String, company: String, receiptUrl: String?) {
        viewModelScope.launch {
            handleResult(repository.shipOrder(orderId, company, receiptUrl))
        }
    }

    fun confirmDelivery(orderId: String, pin: String) {
        viewModelScope.launch {
            handleResult(repository.confirmDelivery(orderId, pin))
        }
    }

    fun reportDispute(orderId: String) {
        viewModelScope.launch {
            handleResult(repository.reportDispute(orderId))
        }
    }

    fun publishRfq(title: String, qty: Int, city: String) {
        if (!requireSignedIn()) return
        viewModelScope.launch { handleResult(repository.createRfq(title, qty, city)) }
    }

    fun submitOffer(rfqId: String, price: Int, delay: String) {
        if (!requireSignedIn()) return
        viewModelScope.launch { handleResult(repository.submitOffer(rfqId, price, delay)) }
    }

    fun unlockOffer(offerId: String) {
        if (!requireSignedIn()) return
        viewModelScope.launch {
            when (val res = repository.unlockOffer(offerId)) {
                is AppResult.Success -> emit(res.message ?: "Contact débloqué !")
                is AppResult.Error -> emit(res.message, isError = true)
            }
        }
    }

    // Super-Admin operations
    fun loadAdminDashboard() {
        viewModelScope.launch {
            _adminState.value = _adminState.value.copy(isLoading = true, error = null)
            when (val res = repository.fetchAdminDashboard()) {
                is AppResult.Success -> {
                    _adminState.value = AdminDashboardState(
                        isLoading = false,
                        stats = res.data.first,
                        pendingWholesalers = res.data.second,
                        disputes = res.data.third
                    )
                }
                is AppResult.Error -> {
                    _adminState.value = AdminDashboardState(isLoading = false, error = res.message)
                }
            }
        }
    }

    fun verifyWholesaler(userId: String) {
        viewModelScope.launch {
            handleResult(repository.verifyWholesaler(userId, true))
            loadAdminDashboard()
        }
    }

    fun resolveDispute(orderId: String, resolution: String) {
        viewModelScope.launch {
            handleResult(repository.resolveDispute(orderId, resolution))
            loadAdminDashboard()
        }
    }

    private fun requireSignedIn(): Boolean {
        if (uiState.value.currentUser == null) {
            emit("Connectez-vous d'abord dans l'onglet Compte.", isError = true)
            _events.tryEmit(UiEvent.NavigateToTab(AppTab.ACCOUNT))
            return false
        }
        return true
    }

    private fun <T> handleResult(result: AppResult<T>) {
        when (result) {
            is AppResult.Success -> result.message?.let { emit(it) }
            is AppResult.Error -> emit(result.message, isError = true)
        }
    }

    private fun emit(text: String, isError: Boolean = false) {
        _events.tryEmit(UiEvent.ShowMessage(text, isError))
    }

    private data class CoreBundle(
        val user: UserEntity?,
        val products: List<ProductEntity>,
        val cart: List<CartItemEntity>,
        val groups: List<GroupOrderEntity>,
        val orders: List<OrderEntity>
    )

    private data class MetaBundle(
        val rfqs: List<RfqRequestEntity>,
        val offers: List<RfqOfferEntity>,
        val apiUrl: String,
        val connected: Boolean,
        val syncing: Boolean
    )
}
