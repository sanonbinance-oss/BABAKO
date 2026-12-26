package com.babako.admin.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.babako.admin.data.ActivationCodeDto
import com.babako.admin.data.AdminAnnouncementDto
import com.babako.admin.data.AdminAvailableUpdate
import com.babako.admin.data.AdminLogDto
import com.babako.admin.data.AdminProductDto
import com.babako.admin.data.AdminRepository
import com.babako.admin.data.AdminReviewDto
import com.babako.admin.data.AdminStatsDto
import com.babako.admin.data.AdminSubscriptionRequestDto
import com.babako.admin.data.SasPayTransactionDto
import com.babako.admin.data.AdminUpdateInstallResult
import com.babako.admin.data.AdminUpdateManager
import com.babako.admin.data.AdminUserDto
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VoucherPlanOption(
    val planName: String,
    val durationDays: Int,
    val label: String,
    val priceFcfa: Int,
    val oldPriceFcfa: Int,
    val badge: String,
)

val VOUCHER_PLAN_OPTIONS = listOf(
    VoucherPlanOption("1 Mois", 30, "1 Mois · 1 500 FCFA", 1500, 2000, "Découverte"),
    VoucherPlanOption("3 Mois", 90, "3 Mois · 4 000 FCFA", 4000, 5500, "Populaire"),
    VoucherPlanOption("6 Mois", 180, "6 Mois · 7 500 FCFA", 7500, 10000, "Grossiste"),
    VoucherPlanOption("1 An", 365, "1 An · 12 000 FCFA", 12000, 18000, "VIP / Pro"),
)

data class AdminUpdateDialogState(
    val availableUpdate: AdminAvailableUpdate? = null,
    val isDownloading: Boolean = false,
    val progress: Float = 0f,
    val needsPermission: Boolean = false,
    val isBannerDismissed: Boolean = false,
    val error: String? = null,
)

data class AdminUiState(
    val isCheckingSession: Boolean = true,
    val isLoggedIn: Boolean = false,
    val adminExists: Boolean? = null,
    val existsCheckError: String? = null,
    val adminName: String = "",
    val adminPhone: String = "",
    val darkMode: Boolean = false,
    val isLoggingIn: Boolean = false,
    val isAddingAdmin: Boolean = false,
    val authError: String? = null,
    val isLoadingData: Boolean = false,
    val isGeneratingCode: Boolean = false,
    val isPublishingAnnouncement: Boolean = false,
    val selectedPlan: VoucherPlanOption = VOUCHER_PLAN_OPTIONS.first(),
    val lastGeneratedCode: ActivationCodeDto? = null,
    val stats: AdminStatsDto = AdminStatsDto(),
    val codes: List<ActivationCodeDto> = emptyList(),
    val users: List<AdminUserDto> = emptyList(),
    val products: List<AdminProductDto> = emptyList(),
    val reviews: List<AdminReviewDto> = emptyList(),
    val announcements: List<AdminAnnouncementDto> = emptyList(),
    val subscriptionRequests: List<AdminSubscriptionRequestDto> = emptyList(),
    val pendingRequestsCount: Int = 0,
    val sasPayTransactions: List<SasPayTransactionDto> = emptyList(),
    val sasPayError: String? = null,
    val logs: List<AdminLogDto> = emptyList(),
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
    val busyId: String? = null,
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AdminRepository(application.applicationContext)

    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state.asStateFlow()

    private val _updateState = MutableStateFlow(AdminUpdateDialogState())
    val updateState: StateFlow<AdminUpdateDialogState> = _updateState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.darkModeFlow.collect { enabled ->
                _state.update { it.copy(darkMode = enabled) }
            }
        }
        viewModelScope.launch {
            repository.loadSavedToken()
            repository.sessionFlow.collect { session ->
                if (session == null) {
                    _state.update {
                        it.copy(
                            isCheckingSession = false,
                            isLoggedIn = false,
                            adminName = "",
                            adminPhone = "",
                            codes = emptyList(),
                            users = emptyList(),
                            products = emptyList(),
                            subscriptionRequests = emptyList(),
                            pendingRequestsCount = 0,
                            sasPayTransactions = emptyList(),
                            sasPayError = null,
                            logs = emptyList(),
                            lastGeneratedCode = null,
                        )
                    }
                } else {
                    val wasLoggedIn = _state.value.isLoggedIn
                    _state.update {
                        it.copy(
                            isCheckingSession = false,
                            isLoggedIn = true,
                            adminName = session.first,
                            adminPhone = session.second,
                        )
                    }
                    if (!wasLoggedIn) refreshAll()
                }
            }
        }
        refreshAdminExists()
        checkForUpdates()
    }

    fun refreshAdminExists() {
        viewModelScope.launch {
            _state.update { it.copy(existsCheckError = null) }
            repository.checkAdminExists()
                .onSuccess { exists ->
                    _state.update { it.copy(adminExists = exists, existsCheckError = null) }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            existsCheckError = err.message ?: "Impossible de vérifier le serveur."
                        )
                    }
                }
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            val update = AdminUpdateManager.checkForUpdate(getApplication())
            if (update != null) {
                _updateState.value = AdminUpdateDialogState(availableUpdate = update)
            }
        }
    }

    fun dismissUpdateDialog() {
        val current = _updateState.value
        if (current.isDownloading) {
            _updateState.value = current.copy(isBannerDismissed = true)
        } else {
            _updateState.value = AdminUpdateDialogState()
        }
    }

    fun startAppUpdate(context: Context) {
        val current = _updateState.value
        val update = current.availableUpdate ?: return
        if (current.isDownloading) return

        if (current.needsPermission) {
            when (val result = AdminUpdateManager.launchPendingApkIfAvailable(context)) {
                is AdminUpdateInstallResult.InstallerLaunched -> _updateState.value = AdminUpdateDialogState()
                is AdminUpdateInstallResult.NeedsInstallPermission -> _updateState.value = current.copy(needsPermission = true)
                is AdminUpdateInstallResult.Error -> _updateState.value = current.copy(error = result.message)
            }
            return
        }

        viewModelScope.launch {
            _updateState.value = current.copy(isDownloading = true, progress = 0f, error = null)
            val result = AdminUpdateManager.downloadAndInstall(context, update) { progress ->
                _updateState.update { it.copy(progress = progress) }
            }
            when (result) {
                is AdminUpdateInstallResult.InstallerLaunched -> _updateState.value = AdminUpdateDialogState()
                is AdminUpdateInstallResult.NeedsInstallPermission -> _updateState.update {
                    it.copy(
                        isDownloading = false,
                        needsPermission = true,
                        isBannerDismissed = false,
                        error = "Autorisez l'installation depuis cette source puis touchez « Installer ».",
                    )
                }
                is AdminUpdateInstallResult.Error -> _updateState.update {
                    it.copy(
                        isDownloading = false,
                        isBannerDismissed = false,
                        error = result.message,
                    )
                }
            }
        }
    }

    fun toggleDarkMode() {
        val next = !_state.value.darkMode
        viewModelScope.launch { repository.toggleDarkMode(next) }
    }

    fun clearAuthError() {
        _state.update { it.copy(authError = null) }
    }

    fun clearFeedback() {
        _state.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    fun selectPlan(plan: VoucherPlanOption) {
        _state.update { it.copy(selectedPlan = plan) }
    }

    fun login(phone: String, password: String) {
        if (phone.trim().length < 8) {
            _state.update { it.copy(authError = "Veuillez saisir le numéro Super-Admin valide.") }
            return
        }
        if (password.isBlank()) {
            _state.update { it.copy(authError = "Veuillez saisir votre mot de passe.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoggingIn = true, authError = null) }
            repository.login(phone, password)
                .onSuccess { user ->
                    _state.update {
                        it.copy(
                            isLoggingIn = false,
                            isLoggedIn = true,
                            adminName = user.fullName.ifBlank { "Super Admin" },
                            adminPhone = user.phone,
                            authError = null,
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isLoggingIn = false,
                            authError = err.message ?: "Connexion impossible.",
                        )
                    }
                }
        }
    }

    fun registerFirstAdmin(name: String, phone: String, password: String) {
        if (name.trim().length < 2) {
            _state.update { it.copy(authError = "Veuillez saisir votre nom (2 caractères min.).") }
            return
        }
        if (phone.filter { it.isDigit() }.length < 8) {
            _state.update { it.copy(authError = "Veuillez saisir un numéro de téléphone valide.") }
            return
        }
        if (password.length < 4) {
            _state.update { it.copy(authError = "Choisissez un mot de passe d’au moins 4 caractères.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoggingIn = true, authError = null) }
            repository.registerFirstAdmin(name, phone, password)
                .onSuccess { user ->
                    _state.update {
                        it.copy(
                            isLoggingIn = false,
                            isLoggedIn = true,
                            adminExists = true,
                            adminName = user.fullName.ifBlank { name.trim() },
                            adminPhone = user.phone,
                            feedbackMessage = "Administrateur principal enregistré et verrouillé !",
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isLoggingIn = false,
                            authError = err.message ?: "Inscription impossible.",
                        )
                    }
                    // Si un admin existe déjà (403), re-vérifie pour verrouiller l'écran
                    refreshAdminExists()
                }
        }
    }

    fun addAdmin(name: String, phone: String, password: String, currentPassword: String) {
        if (name.trim().length < 2 || phone.filter { it.isDigit() }.length < 8 || password.length < 4 || currentPassword.isBlank()) {
            _state.update { it.copy(errorMessage = "Remplissez tous les champs (mot de passe 4 car. min. + votre mot de passe actuel).") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isAddingAdmin = true, errorMessage = null, feedbackMessage = null) }
            repository.addAdmin(name, phone, password, currentPassword)
                .onSuccess { msg ->
                    _state.update {
                        it.copy(
                            isAddingAdmin = false,
                            feedbackMessage = msg.ifBlank { "Nouvel administrateur ajouté !" },
                        )
                    }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isAddingAdmin = false,
                            errorMessage = err.message ?: "Impossible d’ajouter l’administrateur.",
                        )
                    }
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            refreshAdminExists()
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingData = true, errorMessage = null) }
            val statsDeferred = async { repository.fetchStats() }
            val codesDeferred = async { repository.fetchCodes() }
            val usersDeferred = async { repository.fetchUsers() }
            val productsDeferred = async { repository.fetchProducts() }
            val reviewsDeferred = async { repository.fetchReviews() }
            val announcementsDeferred = async { repository.fetchAnnouncements() }
            val subRequestsDeferred = async { repository.fetchSubscriptionRequests() }
            val sasPayDeferred = async { repository.fetchSasPayTransactions() }
            val logsDeferred = async { repository.fetchLogs() }

            val statsRes = statsDeferred.await()
            val codesRes = codesDeferred.await()
            val usersRes = usersDeferred.await()
            val productsRes = productsDeferred.await()
            val reviewsRes = reviewsDeferred.await()
            val announcementsRes = announcementsDeferred.await()
            val subRequestsRes = subRequestsDeferred.await()
            val logsRes = logsDeferred.await()
            val sasPayRes = sasPayDeferred.await()

            val firstError = listOf(statsRes, codesRes, usersRes, productsRes, reviewsRes, announcementsRes, subRequestsRes, logsRes)
                .firstOrNull { it.isFailure }
                ?.exceptionOrNull()
                ?.message

            _state.update { current ->
                val reqPayload = subRequestsRes.getOrNull()
                val nextReqs = reqPayload?.requests ?: current.subscriptionRequests
                val nextPending = reqPayload?.pendingCount ?: nextReqs.count { it.status == "pending" }
                current.copy(
                    isLoadingData = false,
                    stats = statsRes.getOrDefault(current.stats),
                    codes = codesRes.getOrDefault(current.codes),
                    users = usersRes.getOrDefault(current.users),
                    products = productsRes.getOrDefault(current.products),
                    reviews = reviewsRes.getOrDefault(current.reviews),
                    announcements = announcementsRes.getOrDefault(current.announcements),
                    subscriptionRequests = nextReqs,
                    pendingRequestsCount = nextPending,
                    logs = logsRes.getOrDefault(current.logs),
                    sasPayTransactions = sasPayRes.getOrDefault(current.sasPayTransactions),
                    sasPayError = sasPayRes.exceptionOrNull()?.message,
                    errorMessage = firstError,
                )
            }
        }
    }

    fun generateCode() {
        val plan = _state.value.selectedPlan
        viewModelScope.launch {
            _state.update { it.copy(isGeneratingCode = true, errorMessage = null, feedbackMessage = null) }
            repository.generateCode(plan.planName, plan.durationDays)
                .onSuccess { res ->
                    _state.update { current ->
                        current.copy(
                            isGeneratingCode = false,
                            lastGeneratedCode = res.code,
                            codes = listOf(res.code) + current.codes.filterNot { it.id == res.code.id },
                            feedbackMessage = res.message.ifBlank { "Code ${res.code.code} généré !" },
                        )
                    }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isGeneratingCode = false,
                            errorMessage = err.message ?: "Impossible de générer le code.",
                        )
                    }
                }
        }
    }

    fun deleteCode(codeId: String) {
        viewModelScope.launch {
            _state.update { it.copy(busyId = codeId, errorMessage = null, feedbackMessage = null) }
            repository.deleteCode(codeId)
                .onSuccess { msg ->
                    _state.update { current ->
                        current.copy(
                            busyId = null,
                            codes = current.codes.filterNot { it.id == codeId },
                            lastGeneratedCode = if (current.lastGeneratedCode?.id == codeId) null else current.lastGeneratedCode,
                            feedbackMessage = msg.ifBlank { "Code supprimé." },
                        )
                    }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(busyId = null, errorMessage = err.message ?: "Erreur suppression du code.")
                    }
                }
        }
    }

    fun updateUserSubscription(userId: String, action: String) {
        viewModelScope.launch {
            _state.update { it.copy(busyId = userId, errorMessage = null, feedbackMessage = null) }
            repository.updateSubscription(userId, action)
                .onSuccess { msg ->
                    _state.update { it.copy(busyId = null, feedbackMessage = msg) }
                    refreshAll()
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(busyId = null, errorMessage = err.message ?: "Mise à jour impossible.")
                    }
                }
        }
    }

    fun updateUserStatus(userId: String, isActive: Boolean, banReason: String) {
        viewModelScope.launch {
            _state.update { it.copy(busyId = userId, errorMessage = null, feedbackMessage = null) }
            repository.updateUserStatus(userId, isActive, banReason.trim())
                .onSuccess { msg ->
                    _state.update {
                        it.copy(
                            busyId = null,
                            feedbackMessage = msg.ifBlank {
                                if (isActive) "Compte réactivé." else "Compte suspendu."
                            },
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(busyId = null, errorMessage = err.message ?: "Modification du statut impossible.")
                    }
                }
        }
    }

    fun deleteUser(userId: String) {
        viewModelScope.launch {
            _state.update { it.copy(busyId = userId, errorMessage = null, feedbackMessage = null) }
            repository.deleteUser(userId)
                .onSuccess { msg ->
                    _state.update { current ->
                        current.copy(
                            busyId = null,
                            users = current.users.filterNot { it.id == userId },
                            feedbackMessage = msg.ifBlank { "Compte supprimé définitivement." },
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(busyId = null, errorMessage = err.message ?: "Suppression du compte impossible.")
                    }
                }
        }
    }

    fun toggleProductVisibility(product: AdminProductDto) {
        viewModelScope.launch {
            _state.update { it.copy(busyId = product.id, errorMessage = null, feedbackMessage = null) }
            repository.moderateProduct(product.id, !product.isActive)
                .onSuccess { msg ->
                    _state.update { current ->
                        current.copy(
                            busyId = null,
                            products = current.products.map {
                                if (it.id == product.id) it.copy(isActive = !product.isActive) else it
                            },
                            feedbackMessage = msg,
                        )
                    }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(busyId = null, errorMessage = err.message ?: "Modération impossible.")
                    }
                }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            _state.update { it.copy(busyId = productId, errorMessage = null, feedbackMessage = null) }
            repository.deleteProduct(productId)
                .onSuccess { msg ->
                    _state.update { current ->
                        current.copy(
                            busyId = null,
                            products = current.products.filterNot { it.id == productId },
                            feedbackMessage = msg,
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(busyId = null, errorMessage = err.message ?: "Suppression impossible.")
                    }
                }
        }
    }

    fun deleteReview(reviewId: String) {
        viewModelScope.launch {
            _state.update { it.copy(busyId = reviewId, errorMessage = null, feedbackMessage = null) }
            repository.deleteReview(reviewId)
                .onSuccess { msg ->
                    _state.update { current ->
                        current.copy(
                            busyId = null,
                            reviews = current.reviews.filterNot { it.id == reviewId },
                            feedbackMessage = msg.ifBlank { "Avis supprimé." },
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(busyId = null, errorMessage = err.message ?: "Suppression impossible.")
                    }
                }
        }
    }

    fun publishAnnouncement(message: String) {
        val clean = message.trim()
        if (clean.length < 3) {
            _state.update { it.copy(errorMessage = "Saisissez une annonce d'au moins 3 caractères.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isPublishingAnnouncement = true, errorMessage = null, feedbackMessage = null) }
            repository.publishAnnouncement(clean)
                .onSuccess { res ->
                    _state.update {
                        it.copy(
                            isPublishingAnnouncement = false,
                            feedbackMessage = res.message.ifBlank { "Annonce publiée !" },
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isPublishingAnnouncement = false,
                            errorMessage = err.message ?: "Publication impossible.",
                        )
                    }
                }
        }
    }

    fun deactivateAnnouncement(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(busyId = id, errorMessage = null, feedbackMessage = null) }
            repository.deactivateAnnouncement(id)
                .onSuccess { msg ->
                    _state.update { it.copy(busyId = null, feedbackMessage = msg.ifBlank { "Annonce retirée." }) }
                    refreshAll()
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(busyId = null, errorMessage = err.message ?: "Action impossible.")
                    }
                }
        }
    }

    fun approveSubscriptionRequest(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(busyId = id, errorMessage = null, feedbackMessage = null) }
            repository.approveSubscriptionRequest(id)
                .onSuccess { msg ->
                    _state.update {
                        it.copy(
                            busyId = null,
                            feedbackMessage = msg.ifBlank { "Abonnement validé et activé !" },
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(busyId = null, errorMessage = err.message ?: "Validation impossible.")
                    }
                }
        }
    }

    fun rejectSubscriptionRequest(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(busyId = id, errorMessage = null, feedbackMessage = null) }
            repository.rejectSubscriptionRequest(id)
                .onSuccess { msg ->
                    _state.update {
                        it.copy(
                            busyId = null,
                            feedbackMessage = msg.ifBlank { "Demande refusée." },
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(busyId = null, errorMessage = err.message ?: "Refus impossible.")
                    }
                }
        }
    }
}
