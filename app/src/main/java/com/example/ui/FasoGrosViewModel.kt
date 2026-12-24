package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppResult
import com.example.data.AppUpdateManager
import com.example.data.AvailableUpdate
import com.example.data.FasoConstants
import com.example.data.FasoGrosRepository
import com.example.data.UpdateInstallResult
import com.example.data.local.BuyRequestEntity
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
import com.example.data.remote.AdminUserDto
import com.example.data.remote.ProductDto
import com.example.data.remote.SubscriptionRequestDto
import com.example.data.remote.UserDto
import com.example.data.remote.VendorReviewsResponseDto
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
    CATALOG("home", "Accueil"),
    REQUESTS("requests", "Demandes"),
    PUBLISH("publish", "Publier"),
    CART("cart", "Panier"),
    ACCOUNT("account", "Compte")
}

data class AdminDashboardState(
    val isLoading: Boolean = false,
    val stats: AdminStatsDto? = null,
    val users: List<AdminUserDto> = emptyList(),
    val products: List<ProductDto> = emptyList(),
    val pendingWholesalers: List<UserDto> = emptyList(),
    val disputes: List<AdminDisputeDto> = emptyList(),
    val error: String? = null
)

data class UpdateDialogState(
    val availableUpdate: AvailableUpdate? = null,
    val isDownloading: Boolean = false,
    val progress: Float = 0f,
    val needsPermission: Boolean = false,
    val isBannerDismissed: Boolean = false,
    val error: String? = null
)

data class SellerStoreInfo(
    val sellerId: String,
    val sellerName: String,
    val sellerPhone: String,
    val whatsappPhone: String,
    val sellerCity: String,
    val sellerRole: String,
    val sellerVerified: Boolean,
    val sellerAvgRating: Double = 0.0,
    val sellerReviewCount: Int = 0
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
    val buyRequests: List<BuyRequestEntity> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val darkModeEnabled: Boolean = false,
    val selectedRoleFilter: String = "all",
    val selectedCity: String = FasoConstants.ALL_BURKINA,
    val selectedCategory: String = "Tout",
    val wholesaleOnly: Boolean = false,
    val promoOnly: Boolean = false,
    val codOnly: Boolean = false,
    val searchQuery: String = "",
    val recentlyViewedProducts: List<ProductEntity> = emptyList(),
    val activeAnnouncement: String? = null,
    val isSyncing: Boolean = true,
    val hasLoadedOnce: Boolean = false,
    val isAuthLoading: Boolean = false,
    val authError: String? = null,
    val isRedeemingCode: Boolean = false,
    val redeemMessage: String? = null,
    val redeemError: String? = null,
    val mySubscriptionRequests: List<SubscriptionRequestDto> = emptyList(),
    val isSubmittingSubRequest: Boolean = false,
    val subRequestMessage: String? = null,
    val subRequestError: String? = null
)

sealed interface UiEvent {
    data class ShowMessage(val text: String, val isError: Boolean = false) : UiEvent
    data class NavigateToTab(val tab: AppTab) : UiEvent
    data class OpenUrl(val url: String) : UiEvent
}

private data class CatalogFilter(
    val role: String = "all",
    val city: String = FasoConstants.ALL_BURKINA,
    val category: String = "Tout",
    val query: String = "",
    val wholesaleOnly: Boolean = false,
    val promoOnly: Boolean = false,
    val codOnly: Boolean = false
)

private data class ExtrasBundle(
    val requests: List<BuyRequestEntity>,
    val favorites: Set<String>,
    val darkMode: Boolean,
    val recentlyViewedIds: List<String>,
    val announcement: String?
)

class FasoGrosViewModel(application: Application) : AndroidViewModel(application) {
    private val database = FasoGrosDatabase.getInstance(application)
    private val repository = FasoGrosRepository(application, database.dao())

    private val _roleFilter = MutableStateFlow("all")
    private val _cityFilter = MutableStateFlow(FasoConstants.ALL_BURKINA)
    private val _categoryFilter = MutableStateFlow("Tout")
    private val _wholesaleOnly = MutableStateFlow(false)
    private val _promoOnly = MutableStateFlow(false)
    private val _codOnly = MutableStateFlow(false)
    private val _searchQuery = MutableStateFlow("")
    private val _recentlyViewedIds = MutableStateFlow<List<String>>(emptyList())
    private val _activeAnnouncement = MutableStateFlow<String?>(null)
    private val _isSyncing = MutableStateFlow(true)
    private val _hasLoadedOnce = MutableStateFlow(false)
    private val _isAuthLoading = MutableStateFlow(false)
    private val _authError = MutableStateFlow<String?>(null)
    private val _isRedeemingCode = MutableStateFlow(false)
    private val _redeemMessage = MutableStateFlow<String?>(null)
    private val _redeemError = MutableStateFlow<String?>(null)
    private val _mySubRequests = MutableStateFlow<List<SubscriptionRequestDto>>(emptyList())
    private val _isSubmittingSubRequest = MutableStateFlow(false)
    private val _subRequestMessage = MutableStateFlow<String?>(null)
    private val _subRequestError = MutableStateFlow<String?>(null)

    private val _vendorReviews = MutableStateFlow<VendorReviewsResponseDto?>(null)
    val vendorReviews: StateFlow<VendorReviewsResponseDto?> = _vendorReviews.asStateFlow()

    private val _isSubmittingReview = MutableStateFlow(false)
    val isSubmittingReview: StateFlow<Boolean> = _isSubmittingReview.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 10)
    val events = _events.asSharedFlow()

    private val _selectedProductForDetail = MutableStateFlow<ProductEntity?>(null)
    val selectedProductForDetail: StateFlow<ProductEntity?> = _selectedProductForDetail.asStateFlow()

    private val _selectedSellerStore = MutableStateFlow<SellerStoreInfo?>(null)
    val selectedSellerStore: StateFlow<SellerStoreInfo?> = _selectedSellerStore.asStateFlow()

    private val _showFavoritesSheet = MutableStateFlow(false)
    val showFavoritesSheet: StateFlow<Boolean> = _showFavoritesSheet.asStateFlow()

    private val _showOrdersSheet = MutableStateFlow(false)
    val showOrdersSheet: StateFlow<Boolean> = _showOrdersSheet.asStateFlow()

    private val _showPublishSheet = MutableStateFlow(false)
    val showPublishSheet: StateFlow<Boolean> = _showPublishSheet.asStateFlow()

    private val _showPremiumScreen = MutableStateFlow(false)
    val showPremiumScreen: StateFlow<Boolean> = _showPremiumScreen.asStateFlow()

    private val _adminState = MutableStateFlow(AdminDashboardState())
    val adminState: StateFlow<AdminDashboardState> = _adminState.asStateFlow()

    private val _updateState = MutableStateFlow(UpdateDialogState())
    val updateState: StateFlow<UpdateDialogState> = _updateState.asStateFlow()

    private val baseFilters = combine(_roleFilter, _cityFilter, _categoryFilter, _searchQuery, _wholesaleOnly) { role, city, cat, q, wsOnly ->
        CatalogFilter(role, city, cat, q, wsOnly)
    }

    private val filters = combine(baseFilters, _promoOnly, _codOnly) { base, promoOnly, codOnly ->
        base.copy(promoOnly = promoOnly, codOnly = codOnly)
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
        _isSyncing,
        _hasLoadedOnce,
        _isAuthLoading
    ) { rfqs, offers, syncing, loaded, authLoading ->
        MetaBundle(rfqs, offers, syncing, loaded, authLoading)
    }

    private val extrasData = combine(
        repository.buyRequests,
        repository.favoriteIds,
        repository.darkModeEnabled,
        _recentlyViewedIds,
        _activeAnnouncement
    ) { reqs, favs, dark, recentIds, announcement ->
        ExtrasBundle(reqs, favs, dark, recentIds, announcement)
    }

    private val subRequestState = combine(
        _mySubRequests,
        _isSubmittingSubRequest,
        _subRequestMessage,
        _subRequestError
    ) { list, submitting, msg, err ->
        SubRequestBundle(list, submitting, msg, err)
    }

    private val authFeedback = combine(
        _authError,
        _isRedeemingCode,
        _redeemMessage,
        _redeemError,
        subRequestState
    ) { authErr, redeeming, redeemMsg, redeemErr, subReq ->
        AuthFeedbackBundle(authErr, redeeming, redeemMsg, redeemErr, subReq)
    }

    val uiState: StateFlow<FasoUiState> = combine(
        coreData,
        metaData,
        extrasData,
        filters,
        authFeedback
    ) { core, meta, extras, filter, fb ->
        val q = filter.query.trim().lowercase()
        val publicProducts = core.products.filter { it.isActive && it.stockQty > 0 }
        val filtered = publicProducts.filter { p ->
            val matchRole = filter.role == "all" || p.sellerRole == filter.role
            val matchCity = filter.city == FasoConstants.ALL_BURKINA || filter.city == "Toutes" ||
                p.sellerCity.contains(filter.city, ignoreCase = true)
            val matchCat = filter.category == "Tout" || p.category == filter.category
            val matchWholesale = !filter.wholesaleOnly || (p.wholesalePrice != null && p.wholesalePrice > 0)
            val matchPromo = !filter.promoOnly || (p.originalPrice != null && p.originalPrice > p.unitPrice)
            val matchCod = !filter.codOnly || p.cashOnDelivery
            val matchQ = q.isEmpty() ||
                p.title.lowercase().contains(q) ||
                p.description.lowercase().contains(q) ||
                p.sellerName.lowercase().contains(q) ||
                p.sellerCity.lowercase().contains(q) ||
                p.category.lowercase().contains(q)
            matchRole && matchCity && matchCat && matchWholesale && matchPromo && matchCod && matchQ
        }
        val productMap = publicProducts.associateBy { it.id }
        val recentlyViewed = filter.let { extras.recentlyViewedIds.mapNotNull { id -> productMap[id] } }
        FasoUiState(
            currentUser = core.user,
            products = core.products,
            filteredProducts = filtered,
            cartItems = core.cart,
            groupOrders = core.groups,
            orders = core.orders,
            rfqRequests = meta.rfqs,
            rfqOffers = meta.offers,
            buyRequests = extras.requests,
            favoriteIds = extras.favorites,
            darkModeEnabled = extras.darkMode,
            selectedRoleFilter = filter.role,
            selectedCity = filter.city,
            selectedCategory = filter.category,
            wholesaleOnly = filter.wholesaleOnly,
            promoOnly = filter.promoOnly,
            codOnly = filter.codOnly,
            searchQuery = filter.query,
            recentlyViewedProducts = recentlyViewed,
            activeAnnouncement = extras.announcement,
            isSyncing = meta.syncing,
            hasLoadedOnce = meta.hasLoadedOnce,
            isAuthLoading = meta.isAuthLoading,
            authError = fb.authError,
            isRedeemingCode = fb.isRedeemingCode,
            redeemMessage = fb.redeemMessage,
            redeemError = fb.redeemError,
            mySubscriptionRequests = fb.subReq.requests,
            isSubmittingSubRequest = fb.subReq.isSubmitting,
            subRequestMessage = fb.subReq.message,
            subRequestError = fb.subReq.error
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
        viewModelScope.launch {
            checkForAppUpdate()
        }
    }

    private suspend fun checkForAppUpdate() {
        val update = AppUpdateManager.checkForUpdate(getApplication())
        if (update != null) {
            _updateState.value = UpdateDialogState(availableUpdate = update)
        }
    }

    fun dismissUpdateDialog() {
        val current = _updateState.value
        if (current.isDownloading) {
            _updateState.value = current.copy(isBannerDismissed = true)
        } else {
            _updateState.value = UpdateDialogState()
        }
    }

    fun startAppUpdate(context: Context) {
        val current = _updateState.value
        val update = current.availableUpdate ?: return
        if (current.needsPermission) {
            val result = AppUpdateManager.launchPendingApkIfAvailable(context)
            when (result) {
                is UpdateInstallResult.InstallerLaunched -> _updateState.value = UpdateDialogState()
                is UpdateInstallResult.NeedsInstallPermission -> _updateState.value = current.copy(
                    error = "Autorisez l'installation des mises à jour BABAKO dans les paramètres puis réessayez."
                )
                is UpdateInstallResult.Error -> _updateState.value = current.copy(error = result.message)
            }
            return
        }

        if (current.isDownloading) return
        viewModelScope.launch {
            _updateState.value = current.copy(isDownloading = true, progress = 0f, error = null)
            val result = AppUpdateManager.downloadAndInstall(context, update) { progress ->
                _updateState.value = _updateState.value.copy(progress = progress)
            }
            when (result) {
                is UpdateInstallResult.InstallerLaunched -> _updateState.value = UpdateDialogState()
                is UpdateInstallResult.NeedsInstallPermission -> _updateState.value = _updateState.value.copy(
                    isDownloading = false,
                    needsPermission = true,
                    isBannerDismissed = false,
                    error = "Autorisez l'installation depuis cette source puis appuyez sur « Installer »."
                )
                is UpdateInstallResult.Error -> _updateState.value = _updateState.value.copy(
                    isDownloading = false,
                    isBannerDismissed = false,
                    error = result.message
                )
            }
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            repository.setDarkMode(!uiState.value.darkModeEnabled)
        }
    }

    fun updateRoleFilter(role: String) { _roleFilter.value = role }
    fun updateCity(city: String) { _cityFilter.value = city }
    fun updateCategory(category: String) { _categoryFilter.value = category }
    fun toggleWholesaleOnly() { _wholesaleOnly.value = !_wholesaleOnly.value }
    fun togglePromoOnly() { _promoOnly.value = !_promoOnly.value }
    fun toggleCodOnly() { _codOnly.value = !_codOnly.value }
    fun updateSearchQuery(query: String) { _searchQuery.value = query }

    fun openProductDetail(product: ProductEntity?) {
        _selectedProductForDetail.value = product
        if (product != null) {
            _recentlyViewedIds.value = (listOf(product.id) + _recentlyViewedIds.value.filterNot { it == product.id }).take(10)
            loadVendorReviews(product.sellerId)
            viewModelScope.launch { repository.trackProductView(product.id) }
        }
    }

    fun trackWhatsappClick(productId: String) {
        viewModelScope.launch { repository.trackProductWhatsappClick(productId) }
    }

    fun openSellerStore(product: ProductEntity) {
        _selectedSellerStore.value = SellerStoreInfo(
            sellerId = product.sellerId,
            sellerName = product.sellerName.ifBlank { "Boutique BABAKO" },
            sellerPhone = product.sellerPhone,
            whatsappPhone = product.whatsappPhone.ifBlank { product.sellerPhone },
            sellerCity = product.sellerCity.ifBlank { "Burkina Faso" },
            sellerRole = product.sellerRole,
            sellerVerified = product.sellerVerified,
            sellerAvgRating = product.sellerAvgRating,
            sellerReviewCount = product.sellerReviewCount
        )
        loadVendorReviews(product.sellerId)
    }

    fun loadVendorReviews(vendorId: String) {
        viewModelScope.launch {
            when (val res = repository.fetchVendorReviews(vendorId)) {
                is AppResult.Success -> _vendorReviews.value = res.data
                is AppResult.Error -> Unit
            }
        }
    }

    fun submitVendorReview(vendorId: String, rating: Int, comment: String) {
        if (!requireSignedIn()) return
        viewModelScope.launch {
            _isSubmittingReview.value = true
            when (val res = repository.submitVendorReview(vendorId, rating, comment)) {
                is AppResult.Success -> {
                    emit(res.message ?: "Merci ! Votre avis a été enregistré.")
                    loadVendorReviews(vendorId)
                    _selectedSellerStore.value = _selectedSellerStore.value?.let { store ->
                        if (store.sellerId == vendorId) store.copy(
                            sellerAvgRating = res.data.averageRating,
                            sellerReviewCount = res.data.reviewCount
                        ) else store
                    }
                    _selectedProductForDetail.value = _selectedProductForDetail.value?.let { prod ->
                        if (prod.sellerId == vendorId) prod.copy(
                            sellerAvgRating = res.data.averageRating,
                            sellerReviewCount = res.data.reviewCount
                        ) else prod
                    }
                }
                is AppResult.Error -> emit(res.message, isError = true)
            }
            _isSubmittingReview.value = false
        }
    }

    fun closeSellerStore() { _selectedSellerStore.value = null }
    fun setFavoritesVisible(visible: Boolean) { _showFavoritesSheet.value = visible }
    fun setOrdersVisible(visible: Boolean) { _showOrdersSheet.value = visible }
    fun setPublishVisible(visible: Boolean) { _showPublishSheet.value = visible }
    fun setPremiumVisible(visible: Boolean) {
        _showPremiumScreen.value = visible
        if (visible) {
            clearSubRequestFeedback()
            refreshCurrentUser()
            refreshMySubscriptionRequests()
        }
    }

    fun refreshCurrentUser() {
        viewModelScope.launch {
            if (uiState.value.currentUser != null) {
                repository.refreshCurrentUser()
                refreshMySubscriptionRequests()
            }
        }
    }

    fun toggleFavorite(productId: String) {
        val isFav = uiState.value.favoriteIds.contains(productId)
        viewModelScope.launch {
            repository.toggleFavorite(productId, isFav)
            emit(if (isFav) "Retiré des favoris" else "Ajouté aux favoris")
        }
    }

    fun syncFromServer(silent: Boolean = false) {
        viewModelScope.launch {
            _isSyncing.value = true
            val announcement = repository.fetchActiveAnnouncement()
            _activeAnnouncement.value = announcement
            when (val res = repository.refreshAll()) {
                is AppResult.Success -> {
                    if (!silent) emit("Catalogue actualisé.")
                }
                is AppResult.Error -> {
                    if (!silent) emit(res.message, isError = true)
                }
            }
            if (uiState.value.currentUser != null) {
                refreshMySubscriptionRequests()
            }
            _hasLoadedOnce.value = true
            _isSyncing.value = false
        }
    }

    fun createBuyRequest(title: String, quantity: Int, city: String, maxBudget: Int?, phone: String?) {
        if (!requireSignedIn()) return
        viewModelScope.launch {
            handleResult(repository.createBuyRequest(title, quantity, city, maxBudget, phone))
        }
    }

    fun deleteBuyRequest(id: String) {
        viewModelScope.launch {
            handleResult(repository.deleteBuyRequest(id))
        }
    }

    fun refreshBuyRequests() {
        viewModelScope.launch {
            repository.refreshBuyRequests()
        }
    }

    fun clearAuthError() { _authError.value = null }
    fun clearRedeemFeedback() {
        _redeemMessage.value = null
        _redeemError.value = null
    }

    fun redeemActivationCode(code: String) {
        if (_isRedeemingCode.value) return
        val clean = code.trim().uppercase()
        if (clean.length < 6) {
            _redeemError.value = "Saisissez un code valide (ex : BBK-8492-3105)."
            _redeemMessage.value = null
            return
        }
        viewModelScope.launch {
            _isRedeemingCode.value = true
            _redeemError.value = null
            _redeemMessage.value = null
            when (val res = repository.redeemActivationCode(clean)) {
                is AppResult.Success -> {
                    _redeemMessage.value = res.message ?: "Abonnement Premium activé !"
                    emit(res.message ?: "Abonnement Premium activé !")
                }
                is AppResult.Error -> {
                    _redeemError.value = res.message
                }
            }
            _isRedeemingCode.value = false
        }
    }

    fun clearSubRequestFeedback() {
        _subRequestMessage.value = null
        _subRequestError.value = null
    }

    fun refreshMySubscriptionRequests() {
        viewModelScope.launch {
            when (val res = repository.fetchMySubscriptionRequests()) {
                is AppResult.Success -> _mySubRequests.value = res.data
                is AppResult.Error -> Unit
            }
        }
    }

    fun submitSubscriptionRequest(planCode: String, paymentMethod: String, paymentReference: String) {
        if (_isSubmittingSubRequest.value) return
        if (!requireSignedIn()) return
        viewModelScope.launch {
            _isSubmittingSubRequest.value = true
            _subRequestError.value = null
            _subRequestMessage.value = null
            when (val res = repository.submitSubscriptionRequest(planCode, paymentMethod, paymentReference)) {
                is AppResult.Success -> {
                    _subRequestMessage.value = res.message ?: "Demande d'abonnement envoyée !"
                    emit(res.message ?: "Demande d'abonnement envoyée !")
                    refreshMySubscriptionRequests()
                }
                is AppResult.Error -> {
                    _subRequestError.value = res.message
                }
            }
            _isSubmittingSubRequest.value = false
        }
    }

    fun register(fullName: String, phone: String, password: String, city: String, role: String) {
        if (_isAuthLoading.value) return
        viewModelScope.launch {
            _authError.value = null
            _isAuthLoading.value = true
            when (val res = repository.register(fullName, phone, password, city, role)) {
                is AppResult.Success -> {
                    _authError.value = null
                    emit(res.message ?: "Compte créé !")
                }
                is AppResult.Error -> {
                    _authError.value = res.message
                }
            }
            _isAuthLoading.value = false
        }
    }

    fun login(phone: String, password: String) {
        if (_isAuthLoading.value) return
        viewModelScope.launch {
            _authError.value = null
            _isAuthLoading.value = true
            when (val res = repository.login(phone, password)) {
                is AppResult.Success -> {
                    _authError.value = null
                    emit(res.message ?: "Connecté !")
                }
                is AppResult.Error -> {
                    _authError.value = res.message
                }
            }
            _isAuthLoading.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            _selectedProductForDetail.value = null
            _selectedSellerStore.value = null
            _showFavoritesSheet.value = false
            _showOrdersSheet.value = false
            _showPublishSheet.value = false
            _authError.value = null
            _redeemMessage.value = null
            _redeemError.value = null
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
                    _showOrdersSheet.value = true
                    emit(res.message ?: "Commande enregistrée !")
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
        whatsappPhone: String,
        unitPrice: Int,
        wholesalePrice: Int?,
        originalPrice: Int? = null,
        cashOnDelivery: Boolean = true,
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
                repository.createProduct(
                    title = title,
                    category = category,
                    description = description,
                    imageUrl = uploadedUrl,
                    whatsappPhone = whatsappPhone,
                    unitPrice = unitPrice,
                    wholesalePrice = wholesalePrice,
                    originalPrice = originalPrice,
                    cashOnDelivery = cashOnDelivery,
                    moq = moq,
                    stockQty = stockQty
                )
            )
            _showPublishSheet.value = false
        }
    }

    fun updateStock(productId: String, newStock: Int) {
        viewModelScope.launch {
            handleResult(repository.updateStock(productId, newStock))
        }
    }

    fun editProductWithOptionalPhoto(
        productId: String,
        title: String,
        category: String,
        description: String,
        newPhotoUri: Uri?,
        whatsappPhone: String,
        unitPrice: Int,
        wholesalePrice: Int?,
        originalPrice: Int? = null,
        cashOnDelivery: Boolean = true,
        moq: Int,
        stockQty: Int
    ) {
        if (!requireSignedIn()) return
        viewModelScope.launch {
            var newImageDataUri: String? = null
            if (newPhotoUri != null) {
                when (val uploadRes = repository.uploadCompressedImage(newPhotoUri)) {
                    is AppResult.Success -> newImageDataUri = uploadRes.data
                    is AppResult.Error -> {
                        emit(uploadRes.message, isError = true)
                        return@launch
                    }
                }
            }
            handleResult(
                repository.updateProductFull(
                    productId = productId,
                    title = title,
                    category = category,
                    description = description,
                    newImageDataUri = newImageDataUri,
                    whatsappPhone = whatsappPhone,
                    unitPrice = unitPrice,
                    wholesalePrice = wholesalePrice,
                    originalPrice = originalPrice,
                    cashOnDelivery = cashOnDelivery,
                    moq = moq,
                    stockQty = stockQty
                )
            )
        }
    }

    fun deleteOwnProduct(productId: String) {
        if (!requireSignedIn()) return
        viewModelScope.launch {
            handleResult(repository.deleteProduct(productId))
        }
    }

    fun initiatePayment(purpose: String, targetId: String? = null) {
        if (!requireSignedIn()) return
        viewModelScope.launch {
            when (val res = repository.initiatePayment(purpose, targetId)) {
                is AppResult.Success -> {
                    val payUrl = res.data.paymentUrl
                    emit(res.message ?: "Demande enregistrée.")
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

    // Super-Admin operations
    fun loadAdminDashboard() {
        viewModelScope.launch {
            _adminState.value = _adminState.value.copy(isLoading = true, error = null)
            when (val res = repository.fetchAdminDashboard()) {
                is AppResult.Success -> {
                    val payload = res.data
                    _adminState.value = AdminDashboardState(
                        isLoading = false,
                        stats = payload.stats,
                        users = payload.users,
                        products = payload.products,
                        pendingWholesalers = payload.pendingWholesalers,
                        disputes = payload.disputes
                    )
                }
                is AppResult.Error -> {
                    _adminState.value = AdminDashboardState(isLoading = false, error = res.message)
                }
            }
        }
    }

    fun updateUserSubscription(userId: String, action: String) {
        viewModelScope.launch {
            handleResult(repository.updateUserSubscription(userId, action))
            loadAdminDashboard()
        }
    }

    fun moderateProduct(productId: String, isActive: Boolean) {
        viewModelScope.launch {
            handleResult(repository.moderateProduct(productId, isActive))
            loadAdminDashboard()
        }
    }

    fun deleteAdminProduct(productId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteAdminProduct(productId))
            loadAdminDashboard()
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
            emit("Créez votre compte ou connectez-vous d'abord.", isError = true)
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
        val syncing: Boolean,
        val hasLoadedOnce: Boolean,
        val isAuthLoading: Boolean
    )

    private data class SubRequestBundle(
        val requests: List<SubscriptionRequestDto>,
        val isSubmitting: Boolean,
        val message: String?,
        val error: String?
    )

    private data class AuthFeedbackBundle(
        val authError: String?,
        val isRedeemingCode: Boolean,
        val redeemMessage: String?,
        val redeemError: String?,
        val subReq: SubRequestBundle
    )
}
