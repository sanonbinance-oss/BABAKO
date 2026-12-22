package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.CartItemEntity
import com.example.data.local.FasoGrosDao
import com.example.data.local.GroupOrderEntity
import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import com.example.data.local.RfqOfferEntity
import com.example.data.local.RfqRequestEntity
import com.example.data.local.UserEntity
import com.example.data.remote.AddToCartRequestDto
import com.example.data.remote.AdminDisputeDto
import com.example.data.remote.AdminStatsDto
import com.example.data.remote.ApiClientFactory
import com.example.data.remote.ConfirmDeliveryRequestDto
import com.example.data.remote.CreateGroupOrderRequestDto
import com.example.data.remote.CreateOrderRequestDto
import com.example.data.remote.CreateProductRequestDto
import com.example.data.remote.CreateRfqOfferRequestDto
import com.example.data.remote.CreateRfqRequestDto
import com.example.data.remote.FasoGrosApiService
import com.example.data.remote.InitiatePaymentRequestDto
import com.example.data.remote.InitiatePaymentResponseDto
import com.example.data.remote.JoinGroupOrderRequestDto
import com.example.data.remote.LoginRequestDto
import com.example.data.remote.ProductDto
import com.example.data.remote.RegisterRequestDto
import com.example.data.remote.ResolveDisputeRequestDto
import com.example.data.remote.ShipOrderRequestDto
import com.example.data.remote.UpdateProductRequestDto
import com.example.data.remote.UserDto
import com.example.data.remote.VerifyWholesalerRequestDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import retrofit2.HttpException
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException

private val Context.prodDataStore by preferencesDataStore(name = "fasogros_prod_prefs")

class FasoGrosRepository(
    private val context: Context,
    private val dao: FasoGrosDao
) {
    private object Keys {
        val API_BASE_URL = stringPreferencesKey("api_base_url")
        val JWT_TOKEN = stringPreferencesKey("jwt_token")
    }

    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var cachedBaseUrl: String = FasoConstants.DEFAULT_API_URL

    private var api: FasoGrosApiService = ApiClientFactory.create(cachedBaseUrl) { cachedToken }

    val apiBaseUrl: Flow<String> = context.prodDataStore.data.map { prefs ->
        prefs[Keys.API_BASE_URL] ?: FasoConstants.DEFAULT_API_URL
    }

    val currentUser: Flow<UserEntity?> = dao.observeCurrentUser()
    val products: Flow<List<ProductEntity>> = dao.observeProducts()
    val cartItems: Flow<List<CartItemEntity>> = dao.observeCartItems()
    val groupOrders: Flow<List<GroupOrderEntity>> = dao.observeGroupOrders()
    val orders: Flow<List<OrderEntity>> = dao.observeOrders()
    val rfqRequests: Flow<List<RfqRequestEntity>> = dao.observeRfqRequests()
    val rfqOffers: Flow<List<RfqOfferEntity>> = dao.observeRfqOffers()

    suspend fun initializeSession() = withContext(Dispatchers.IO) {
        val prefs = context.prodDataStore.data.first()
        cachedToken = prefs[Keys.JWT_TOKEN]
        cachedBaseUrl = prefs[Keys.API_BASE_URL] ?: FasoConstants.DEFAULT_API_URL
        api = ApiClientFactory.create(cachedBaseUrl) { cachedToken }
    }

    suspend fun updateBaseUrl(newUrl: String): AppResult<Boolean> = withContext(Dispatchers.IO) {
        val clean = newUrl.trim().ifEmpty { FasoConstants.DEFAULT_API_URL }
        if (!isValidHttpUrl(clean)) {
            return@withContext AppResult.Error("URL invalide (utilisez http:// ou https://).")
        }
        val normalized = if (clean.endsWith("/")) clean else "$clean/"
        cachedBaseUrl = normalized
        context.prodDataStore.edit { it[Keys.API_BASE_URL] = normalized }
        api = ApiClientFactory.create(normalized) { cachedToken }
        checkHealth()
    }

    suspend fun checkHealth(): AppResult<Boolean> = withContext(Dispatchers.IO) {
        try {
            val res = api.checkHealth()
            AppResult.Success(res.status == "ok")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun refreshAll(): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val fetchedProducts = api.getProducts()
            dao.replaceProducts(fetchedProducts.map { it.toEntity() })

            val fetchedGroups = api.getGroupOrders()
            dao.replaceGroupOrders(fetchedGroups.map {
                GroupOrderEntity(
                    id = it.id,
                    productId = it.productId,
                    productTitle = it.productTitle,
                    productImage = it.productImage,
                    unitPrice = it.unitPrice,
                    wholesalePrice = it.wholesalePrice ?: it.unitPrice,
                    sellerName = it.sellerName,
                    sellerCity = it.sellerCity,
                    creatorName = it.creatorName,
                    targetQty = it.targetQty,
                    currentQty = it.currentQty,
                    status = it.status,
                    expiresAt = it.expiresAt
                )
            })

            if (!cachedToken.isNullOrBlank()) {
                val me = api.getMe()
                dao.saveUser(me.toEntity())

                val cart = api.getCart()
                dao.replaceCart(cart.map {
                    CartItemEntity(
                        productId = it.productId,
                        quantity = it.quantity,
                        title = it.title,
                        imageUrl = it.imageUrl,
                        unitPrice = it.unitPrice,
                        wholesalePrice = it.wholesalePrice,
                        moq = it.moq,
                        stockQty = it.stockQty,
                        sellerRole = it.sellerRole,
                        sellerName = it.sellerName,
                        sellerCity = it.sellerCity
                    )
                })

                val ordersDto = api.getOrders()
                dao.replaceOrders(ordersDto.map {
                    OrderEntity(
                        id = it.id,
                        buyerId = it.buyerId,
                        buyerName = it.buyerName,
                        sellerId = it.sellerId,
                        sellerName = it.sellerName,
                        productId = it.productId,
                        productTitle = it.productTitle,
                        productImage = it.productImage,
                        groupOrderId = it.groupOrderId,
                        quantity = it.quantity,
                        totalAmount = it.totalAmount,
                        commissionAmount = it.commissionAmount,
                        paymentReference = it.paymentReference,
                        escrowStatus = it.escrowStatus,
                        deliveryCode = it.deliveryCode,
                        shippingCompany = it.shippingCompany,
                        trackingReceiptUrl = it.trackingReceiptUrl,
                        createdAt = it.createdAt
                    )
                })

                if (me.role != "individual") {
                    val rfqs = api.getRfqs()
                    val reqEntities = rfqs.map {
                        RfqRequestEntity(
                            id = it.id,
                            buyerId = it.buyerId,
                            buyerName = it.buyerName,
                            buyerPhone = it.buyerPhone,
                            title = it.title,
                            desiredQty = it.desiredQty,
                            targetCity = it.targetCity,
                            status = it.status,
                            createdAt = it.createdAt
                        )
                    }
                    val offerEntities = rfqs.flatMap { r ->
                        r.offers.map { o ->
                            RfqOfferEntity(
                                id = o.id,
                                rfqId = o.rfqId,
                                wholesalerId = o.wholesalerId,
                                wholesalerName = o.wholesalerName,
                                wholesalerVerified = o.wholesalerVerified,
                                proposedPrice = o.proposedPrice,
                                deliveryDelay = o.deliveryDelay,
                                isUnlocked = o.isUnlocked
                            )
                        }
                    }
                    dao.replaceRfqs(reqEntities, offerEntities)
                } else {
                    dao.clearRfqOffers()
                    dao.clearRfqRequests()
                }
            }
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun register(
        fullName: String,
        phone: String,
        password: String,
        city: String,
        role: String
    ): AppResult<UserEntity> = withContext(Dispatchers.IO) {
        try {
            val res = api.register(RegisterRequestDto(fullName.trim(), phone.trim(), password, city, role))
            persistAuth(res.token, res.user)
            refreshAll()
            AppResult.Success(res.user.toEntity(), "Compte créé avec succès !")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun login(phone: String, password: String): AppResult<UserEntity> = withContext(Dispatchers.IO) {
        try {
            val res = api.login(LoginRequestDto(phone.trim(), password))
            persistAuth(res.token, res.user)
            refreshAll()
            AppResult.Success(res.user.toEntity(), "Bienvenue, ${res.user.fullName} !")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        cachedToken = null
        context.prodDataStore.edit { it.remove(Keys.JWT_TOKEN) }
        dao.clearSessionCache()
    }

    suspend fun deleteAccountPermanently(): AppResult<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.deleteAccount()
            logout()
            AppResult.Success(res.message ?: "Compte définitivement supprimé.")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun uploadCompressedImage(uri: Uri): AppResult<String> = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val raw = BitmapFactory.decodeStream(stream)
                    ?: return@withContext AppResult.Error("Format d'image non pris en charge.")
                val maxSide = 1080
                val scale = minOf(1f, maxSide.toFloat() / maxOf(raw.width, raw.height))
                val resized = if (scale < 1f) {
                    Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true)
                } else raw
                ByteArrayOutputStream().use { out ->
                    resized.compress(Bitmap.CompressFormat.JPEG, 82, out)
                    out.toByteArray()
                }
            } ?: return@withContext AppResult.Error("Impossible de lire la photo sélectionnée.")

            val body = bytes.toRequestBody("image/jpeg".toMediaType())
            val part = MultipartBody.Part.createFormData("image", "product.jpg", body)
            val res = api.uploadProductImage(part)
            AppResult.Success(res.imageUrl)
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun createProduct(
        title: String,
        category: String,
        description: String,
        imageUrl: String,
        unitPrice: Int,
        wholesalePrice: Int?,
        moq: Int,
        stockQty: Int
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            api.createProduct(
                CreateProductRequestDto(
                    title = title.trim(),
                    category = category,
                    description = description.trim(),
                    imageUrl = imageUrl.trim(),
                    unitPrice = unitPrice,
                    wholesalePrice = wholesalePrice,
                    moq = moq,
                    stockQty = stockQty
                )
            )
            refreshAll()
            AppResult.Success(Unit, "Annonce publiée avec succès !")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun updateStock(productId: String, stockQty: Int): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            api.updateProduct(productId, UpdateProductRequestDto(stockQty = stockQty, isActive = stockQty > 0))
            refreshAll()
            AppResult.Success(Unit, "Stock mis à jour ($stockQty).")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun addToCart(productId: String, qty: Int): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            api.addToCart(AddToCartRequestDto(productId, qty))
            refreshAll()
            AppResult.Success(Unit, "Ajouté au panier !")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun removeFromCart(productId: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            api.removeFromCart(productId)
            refreshAll()
            AppResult.Success(Unit, "Article retiré du panier.")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun checkoutCart(items: List<CartItemEntity>): AppResult<String> = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext AppResult.Error("Votre panier est vide.")
        val refs = mutableListOf<String>()
        for (item in items) {
            try {
                val res = api.createOrder(CreateOrderRequestDto(item.productId, item.quantity))
                refs.add(res.paymentReference)
                api.removeFromCart(item.productId)
            } catch (e: Exception) {
                refreshAll()
                return@withContext AppResult.Error(parseError(e))
            }
        }
        refreshAll()
        AppResult.Success(refs.joinToString(", "), "Commande(s) créée(s) — Réf : ${refs.first()}")
    }

    suspend fun createOrder(productId: String, qty: Int, groupOrderId: String? = null): AppResult<String> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.createOrder(CreateOrderRequestDto(productId, qty, groupOrderId))
                refreshAll()
                AppResult.Success(
                    res.paymentReference,
                    "Commande en attente de paiement Mobile Money. Réf : ${res.paymentReference}"
                )
            } catch (e: Exception) {
                AppResult.Error(parseError(e))
            }
        }

    suspend fun initiatePayment(purpose: String, targetId: String? = null): AppResult<InitiatePaymentResponseDto> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.initCinetPayPayment(InitiatePaymentRequestDto(purpose, targetId))
                val msg = if (res.configured && !res.paymentUrl.isNullOrBlank()) {
                    "Paiement CinetPay initialisé : ${res.paymentReference}"
                } else {
                    "Intention créée (${res.paymentReference}). CinetPay en attente des clés API."
                }
                AppResult.Success(res, msg)
            } catch (e: Exception) {
                AppResult.Error(parseError(e))
            }
        }

    suspend fun createGroupOrder(productId: String, targetQty: Int, initialQty: Int): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                api.createGroupOrder(CreateGroupOrderRequestDto(productId, targetQty, initialQty))
                refreshAll()
                AppResult.Success(Unit, "Achat groupé ouvert !")
            } catch (e: Exception) {
                AppResult.Error(parseError(e))
            }
        }

    suspend fun joinGroupOrder(groupId: String, qty: Int): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            api.joinGroupOrder(groupId, JoinGroupOrderRequestDto(qty))
            refreshAll()
            AppResult.Success(Unit, "Participation enregistrée !")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun shipOrder(orderId: String, company: String, receiptUrl: String?): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                api.shipOrder(orderId, ShipOrderRequestDto(company, receiptUrl?.takeIf { it.isNotBlank() }))
                refreshAll()
                AppResult.Success(Unit, "Commande marquée expédiée via $company.")
            } catch (e: Exception) {
                AppResult.Error(parseError(e))
            }
        }

    suspend fun confirmDelivery(orderId: String, pin: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val res = api.confirmDelivery(orderId, ConfirmDeliveryRequestDto(pin.trim()))
            refreshAll()
            AppResult.Success(Unit, res.message ?: "Livraison confirmée !")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun reportDispute(orderId: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            api.disputeOrder(orderId)
            refreshAll()
            AppResult.Success(Unit, "Litige ouvert. Les fonds restent gelés jusqu'à arbitrage.")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun createRfq(title: String, qty: Int, city: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            api.createRfq(CreateRfqRequestDto(title.trim(), qty, city))
            refreshAll()
            AppResult.Success(Unit, "Demande de devis publiée !")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun submitOffer(rfqId: String, price: Int, delay: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            api.submitOffer(rfqId, CreateRfqOfferRequestDto(price, delay.trim()))
            refreshAll()
            AppResult.Success(Unit, "Offre transmise !")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun unlockOffer(offerId: String): AppResult<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.unlockOffer(offerId)
            refreshAll()
            AppResult.Success(res.buyerPhone, "Contact WhatsApp débloqué : ${res.buyerPhone}")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    // Super-Admin actions
    suspend fun fetchAdminDashboard(): AppResult<Triple<AdminStatsDto, List<UserDto>, List<AdminDisputeDto>>> =
        withContext(Dispatchers.IO) {
            try {
                val stats = api.getAdminStats()
                val pending = api.getPendingWholesalers()
                val disputes = api.getAdminDisputes()
                AppResult.Success(Triple(stats, pending, disputes))
            } catch (e: Exception) {
                AppResult.Error(parseError(e))
            }
        }

    suspend fun verifyWholesaler(userId: String, verified: Boolean = true): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.verifyWholesaler(userId, VerifyWholesalerRequestDto(verified))
                refreshAll()
                AppResult.Success(Unit, res.message ?: "Statut mis à jour.")
            } catch (e: Exception) {
                AppResult.Error(parseError(e))
            }
        }

    suspend fun resolveDispute(orderId: String, resolution: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.resolveDispute(orderId, ResolveDisputeRequestDto(resolution))
                refreshAll()
                AppResult.Success(Unit, res.message ?: "Litige arbitré.")
            } catch (e: Exception) {
                AppResult.Error(parseError(e))
            }
        }

    private suspend fun persistAuth(token: String, user: UserDto) {
        cachedToken = token
        context.prodDataStore.edit { it[Keys.JWT_TOKEN] = token }
        dao.saveUser(user.toEntity())
    }

    private fun parseError(e: Exception): String = when (e) {
        is HttpException -> {
            val raw = e.response()?.errorBody()?.string()
            try {
                if (!raw.isNullOrBlank()) JSONObject(raw).optString("error", "Erreur serveur (${e.code()})")
                else "Erreur serveur (${e.code()})"
            } catch (_: Exception) {
                "Erreur serveur (${e.code()})"
            }
        }
        is SocketTimeoutException -> "Délai dépassé (60s) : le serveur BABAKO est peut-être en cours de réveil sur Render. Réessayez dans un instant."
        is IOException -> "Serveur BABAKO injoignable ($cachedBaseUrl). Vérifiez votre connexion Internet."
        else -> e.localizedMessage ?: "Une erreur inattendue est survenue."
    }

    private fun UserDto.toEntity() = UserEntity(
        id = id,
        fullName = fullName,
        phone = phone,
        city = city,
        role = role,
        isVerified = isVerified,
        isSuperAdmin = isSuperAdmin,
        subscriptionTier = subscriptionTier,
        subscriptionExpiresAt = subscriptionExpiresAt,
        rfqCredits = rfqCredits,
        walletBalance = walletBalance
    )

    private fun ProductDto.toEntity() = ProductEntity(
        id = id,
        sellerId = sellerId,
        sellerName = sellerName,
        sellerPhone = sellerPhone,
        sellerCity = sellerCity,
        sellerRole = sellerRole,
        sellerVerified = sellerVerified,
        title = title,
        category = category,
        description = description,
        imageUrl = imageUrl,
        unitPrice = unitPrice,
        wholesalePrice = wholesalePrice,
        moq = moq,
        stockQty = stockQty,
        isBoosted = isBoosted,
        isActive = isActive
    )
}
