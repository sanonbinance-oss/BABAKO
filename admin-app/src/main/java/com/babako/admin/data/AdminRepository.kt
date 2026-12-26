package com.babako.admin.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.babako.admin.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

private val Context.adminDataStore by preferencesDataStore(name = "babako_admin_prefs")

class AdminRepository(private val context: Context) {

    private val keyToken = stringPreferencesKey("admin_jwt")
    private val keyName = stringPreferencesKey("admin_name")
    private val keyPhone = stringPreferencesKey("admin_phone")
    private val keyDarkMode = booleanPreferencesKey("admin_dark_mode")

    @Volatile
    private var cachedToken: String? = null

    val darkModeFlow: Flow<Boolean> = context.adminDataStore.data.map { prefs ->
        prefs[keyDarkMode] ?: false
    }

    val sessionFlow: Flow<Pair<String, String>?> = context.adminDataStore.data.map { prefs ->
        val token = prefs[keyToken]
        if (token.isNullOrBlank()) null
        else {
            cachedToken = token
            Pair(prefs[keyName] ?: "Super Admin", prefs[keyPhone] ?: "")
        }
    }

    private val authInterceptor = Interceptor { chain ->
        val reqBuilder = chain.request().newBuilder()
        val token = cachedToken
        if (!token.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $token")
        }
        chain.proceed(reqBuilder.build())
    }

    private val coldStartRetryInterceptor = Interceptor { chain ->
        val request = chain.request()
        var lastException: IOException? = null
        for (attempt in 0..1) {
            try {
                val response = chain.proceed(request)
                if (attempt == 0 && response.code in listOf(502, 503, 504)) {
                    response.close()
                    Thread.sleep(2000L)
                    continue
                }
                return@Interceptor response
            } catch (e: IOException) {
                lastException = e
                if (attempt == 0) {
                    try {
                        Thread.sleep(1500L)
                    } catch (_: InterruptedException) {
                    }
                }
            }
        }
        throw lastException ?: IOException("Serveur temporairement indisponible.")
    }

    private val api: AdminApi by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
            else HttpLoggingInterceptor.Level.NONE
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(65, TimeUnit.SECONDS)
            .readTimeout(65, TimeUnit.SECONDS)
            .writeTimeout(65, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)
            .addInterceptor(coldStartRetryInterceptor)
            .addInterceptor(logging)
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AdminApi::class.java)
    }

    suspend fun loadSavedToken() {
        cachedToken = context.adminDataStore.data.first()[keyToken]
    }

    suspend fun toggleDarkMode(enabled: Boolean) {
        context.adminDataStore.edit { it[keyDarkMode] = enabled }
    }

    suspend fun login(phone: String, password: String): Result<AdminAuthUserDto> = safeCall {
        val normalized = normalizePhone(phone)
        val res = api.login(LoginRequestDto(phone = normalized, password = password))
        val name = res.admin?.name?.ifBlank { res.user.fullName }.orEmpty().ifBlank { "Administrateur" }
        val resolvedPhone = res.admin?.phone?.ifBlank { res.user.phone }.orEmpty().ifBlank { normalized }
        cachedToken = res.token
        context.adminDataStore.edit { prefs ->
            prefs[keyToken] = res.token
            prefs[keyName] = name
            prefs[keyPhone] = resolvedPhone
        }
        res.user.copy(fullName = name, phone = resolvedPhone, isSuperAdmin = true, role = "super_admin")
    }

    suspend fun checkAdminExists(): Result<Boolean> = safeCall {
        api.checkAdminExists().exists
    }

    suspend fun registerFirstAdmin(name: String, phone: String, password: String): Result<AdminAuthUserDto> = safeCall {
        val normalized = normalizePhone(phone)
        val res = api.registerFirstAdmin(
            RegisterFirstAdminRequestDto(
                name = name.trim(),
                phone = normalized,
                password = password,
            )
        )
        val adminName = res.admin?.name?.ifBlank { name.trim() }.orEmpty().ifBlank { name.trim() }
        val resolvedPhone = res.admin?.phone?.ifBlank { normalized }.orEmpty().ifBlank { normalized }
        cachedToken = res.token
        context.adminDataStore.edit { prefs ->
            prefs[keyToken] = res.token
            prefs[keyName] = adminName
            prefs[keyPhone] = resolvedPhone
        }
        res.user.copy(fullName = adminName, phone = resolvedPhone, isSuperAdmin = true, role = "super_admin")
    }

    suspend fun addAdmin(
        name: String,
        phone: String,
        password: String,
        currentPassword: String,
    ): Result<String> = safeCall {
        val normalized = normalizePhone(phone)
        api.addAdmin(
            AddAdminRequestDto(
                name = name.trim(),
                phone = normalized,
                password = password,
                currentPassword = currentPassword,
            )
        ).message
    }

    suspend fun logout() {
        cachedToken = null
        context.adminDataStore.edit { prefs ->
            prefs.remove(keyToken)
            prefs.remove(keyName)
            prefs.remove(keyPhone)
        }
    }

    suspend fun fetchStats(): Result<AdminStatsDto> = safeCall { api.getStats() }

    suspend fun fetchUsers(): Result<List<AdminUserDto>> = safeCall { api.getUsers() }

    suspend fun updateSubscription(userId: String, action: String): Result<String> = safeCall {
        api.updateUserSubscription(userId, UpdateSubscriptionRequestDto(action)).message
    }

    suspend fun generateCode(planName: String, durationDays: Int): Result<GenerateCodeResponseDto> =
        safeCall {
            api.generateCode(GenerateCodeRequestDto(planName = planName, durationDays = durationDays))
        }

    suspend fun fetchCodes(): Result<List<ActivationCodeDto>> = safeCall { api.getCodes() }

    suspend fun deleteCode(id: String): Result<String> = safeCall { api.deleteCode(id).message }

    suspend fun fetchProducts(): Result<List<AdminProductDto>> = safeCall { api.getProducts() }

    suspend fun moderateProduct(productId: String, isActive: Boolean): Result<String> = safeCall {
        api.moderateProduct(productId, ModerateProductRequestDto(isActive)).message
    }

    suspend fun deleteProduct(productId: String): Result<String> = safeCall {
        api.deleteProduct(productId).message
    }

    suspend fun fetchReviews(): Result<List<AdminReviewDto>> = safeCall { api.getReviews() }

    suspend fun deleteReview(reviewId: String): Result<String> = safeCall {
        api.deleteReview(reviewId).message
    }

    suspend fun fetchAnnouncements(): Result<List<AdminAnnouncementDto>> = safeCall {
        api.getAnnouncements()
    }

    suspend fun publishAnnouncement(message: String): Result<CreateAnnouncementResponseDto> = safeCall {
        api.createAnnouncement(CreateAnnouncementRequestDto(message.trim()))
    }

    suspend fun deactivateAnnouncement(id: String): Result<String> = safeCall {
        api.deleteAnnouncement(id).message
    }

    suspend fun fetchSasPayTransactions(): Result<List<SasPayTransactionDto>> = safeCall {
        api.getSasPayTransactions().transactions
    }

    suspend fun fetchSubscriptionRequests(): Result<AdminSubscriptionRequestsResponseDto> = safeCall {
        api.getSubscriptionRequests()
    }

    suspend fun approveSubscriptionRequest(id: String): Result<String> = safeCall {
        api.approveSubscriptionRequest(id).message
    }

    suspend fun rejectSubscriptionRequest(id: String): Result<String> = safeCall {
        api.rejectSubscriptionRequest(id).message
    }

    suspend fun updateUserStatus(userId: String, isActive: Boolean, banReason: String): Result<String> = safeCall {
        api.updateUserStatus(userId, UpdateUserStatusRequestDto(isActive = isActive, banReason = banReason.trim())).message
    }

    suspend fun deleteUser(userId: String): Result<String> = safeCall {
        api.deleteUser(userId).message
    }

    suspend fun fetchLogs(): Result<List<AdminLogDto>> = safeCall {
        api.getLogs()
    }

    private fun normalizePhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            raw.trim().startsWith("+") -> "+$digits"
            digits.length == 8 -> "+226$digits"
            digits.startsWith("226") && digits.length >= 11 -> "+$digits"
            else -> raw.trim()
        }
    }

    private suspend fun <T> safeCall(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: HttpException) {
            val rawError = e.response()?.errorBody()?.string().orEmpty()
            val message = parseApiError(rawError, e.code())
            Result.failure(IllegalStateException(message))
        } catch (e: IllegalStateException) {
            Result.failure(e)
        } catch (_: IOException) {
            Result.failure(
                IllegalStateException("Connexion impossible pour le moment. Vérifiez votre réseau et réessayez.")
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(e.message?.takeIf { it.isNotBlank() } ?: "Une erreur inattendue est survenue.")
            )
        }
    }

    private fun parseApiError(raw: String, code: Int): String {
        if (raw.isNotBlank()) {
            try {
                val obj = JSONObject(raw)
                val msg = obj.optString("error").ifBlank { obj.optString("message") }
                if (msg.isNotBlank()) return msg
            } catch (_: Exception) {
            }
        }
        return when (code) {
            401 -> "Identifiants invalides ou session expirée."
            403 -> "Accès refusé : compte Super-Admin requis."
            404 -> "Élément introuvable."
            502, 503, 504 -> "Le serveur est en cours de démarrage. Réessayez dans quelques secondes."
            else -> "Erreur serveur (code $code)."
        }
    }
}
