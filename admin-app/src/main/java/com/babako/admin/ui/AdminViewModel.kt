package com.babako.admin.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.babako.admin.data.ActivationCodeDto
import com.babako.admin.data.AdminAnnouncementDto
import com.babako.admin.data.AdminProductDto
import com.babako.admin.data.AdminRepository
import com.babako.admin.data.AdminReviewDto
import com.babako.admin.data.AdminStatsDto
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
)

val VOUCHER_PLAN_OPTIONS = listOf(
    VoucherPlanOption("1 Mois", 30, "1 Mois · 30j"),
    VoucherPlanOption("3 Mois", 90, "3 Mois · 90j"),
    VoucherPlanOption("6 Mois", 180, "6 Mois · 180j"),
    VoucherPlanOption("1 An", 365, "1 An · 365j"),
)

data class AdminUiState(
    val isCheckingSession: Boolean = true,
    val isLoggedIn: Boolean = false,
    val superAdminInitialized: Boolean = true,
    val adminName: String = "",
    val adminPhone: String = "",
    val darkMode: Boolean = false,
    val isLoggingIn: Boolean = false,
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
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
    val busyId: String? = null,
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AdminRepository(application.applicationContext)

    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state.asStateFlow()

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
        viewModelScope.launch {
            repository.checkSuperAdminInitialized().onSuccess { initialized ->
                _state.update { it.copy(superAdminInitialized = initialized) }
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

    fun initSuperAdmin(phone: String, password: String) {
        if (password.length < 4) {
            _state.update { it.copy(authError = "Choisissez un mot de passe ou code PIN d’au moins 4 caractères.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoggingIn = true, authError = null) }
            repository.initSuperAdmin(phone, password)
                .onSuccess { user ->
                    _state.update {
                        it.copy(
                            isLoggingIn = false,
                            isLoggedIn = true,
                            superAdminInitialized = true,
                            adminName = user.fullName.ifBlank { "Super Admin" },
                            adminPhone = user.phone,
                            feedbackMessage = "Compte Super-Admin initialisé !"
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isLoggingIn = false,
                            authError = err.message ?: "Initialisation impossible."
                        )
                    }
                }
        }
    }

    fun logout() {
        viewModelScope.launch { repository.logout() }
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

            val statsRes = statsDeferred.await()
            val codesRes = codesDeferred.await()
            val usersRes = usersDeferred.await()
            val productsRes = productsDeferred.await()
            val reviewsRes = reviewsDeferred.await()
            val announcementsRes = announcementsDeferred.await()

            val firstError = listOf(statsRes, codesRes, usersRes, productsRes, reviewsRes, announcementsRes)
                .firstOrNull { it.isFailure }
                ?.exceptionOrNull()
                ?.message

            _state.update { current ->
                current.copy(
                    isLoadingData = false,
                    stats = statsRes.getOrDefault(current.stats),
                    codes = codesRes.getOrDefault(current.codes),
                    users = usersRes.getOrDefault(current.users),
                    products = productsRes.getOrDefault(current.products),
                    reviews = reviewsRes.getOrDefault(current.reviews),
                    announcements = announcementsRes.getOrDefault(current.announcements),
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
}
