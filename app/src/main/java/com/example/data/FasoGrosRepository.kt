package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.data.local.BuyRequestEntity
import com.example.data.local.CartItemEntity
import com.example.data.local.FasoGrosDao
import com.example.data.local.FavoriteProductEntity
import com.example.data.local.GroupOrderEntity
import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import com.example.data.local.RfqOfferEntity
import com.example.data.local.RfqRequestEntity
import com.example.data.local.UserEntity
import com.example.data.remote.SasPayCheckoutRequestDto
import com.example.data.remote.SasPayCheckoutResponseDto
import com.example.data.remote.AddToCartRequestDto
import com.example.data.remote.AdminDisputeDto
import com.example.data.remote.AdminProductModerationRequestDto
import com.example.data.remote.AdminStatsDto
import com.example.data.remote.AdminSubscriptionRequestDto
import com.example.data.remote.AdminUserDto
import com.example.data.remote.ApiClientFactory
import com.example.data.remote.ConfirmDeliveryRequestDto
import com.example.data.remote.CreateBuyRequestDto
import com.example.data.remote.CreateGroupOrderRequestDto
import com.example.data.remote.CreateOrderRequestDto
import com.example.data.remote.CreateProductRequestDto
import com.example.data.remote.CreateSubscriptionRequestDto
import com.example.data.remote.SubscriptionRequestDto
import com.example.data.remote.CreateRfqOfferRequestDto
import com.example.data.remote.CreateRfqRequestDto
import com.example.data.remote.FasoGrosApiService
import com.example.data.remote.InitiatePaymentRequestDto
import com.example.data.remote.InitiatePaymentResponseDto
import com.example.data.remote.JoinGroupOrderRequestDto
import com.example.data.remote.LoginRequestDto
import com.example.data.remote.ProductDto
import com.example.data.remote.RedeemCodeRequestDto
import com.example.data.remote.RegisterRequestDto
import com.example.data.remote.ReplaceProductRequestDto
import com.example.data.remote.ResolveDisputeRequestDto
import com.example.data.remote.ShipOrderRequestDto
import com.example.data.remote.SubmitReviewRequestDto
import com.example.data.remote.SubmitReviewResponseDto
import com.example.data.remote.UpdateProductRequestDto
import com.example.data.remote.UserDto
import com.example.data.remote.VendorReviewsResponseDto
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

private val Context.prodDataStore by preferencesDataStore(name = "babako_session_prefs")

data class AdminDashboardPayload(
    val stats: AdminStatsDto,
    val users: List<AdminUserDto>,
    val products: List<ProductDto>,
    val pendingWholesalers: List<UserDto>,
    val disputes: List<AdminDisputeDto>
)

class FasoGrosRepository(
    private val context: Context,
    private val dao: FasoGrosDao
) {
    private object Keys {
        val JWT_TOKEN = stringPreferencesKey("jwt_token")
        val DARK_MODE = booleanPreferencesKey("dark_mode_enabled")
    }

    @Volatile
    private var cachedToken: String? = null

    private val api: FasoGrosApiService = ApiClientFactory.create(BuildConfig.BASE_URL) { cachedToken }

    val currentUser: Flow<UserEntity?> = dao.observeCurrentUser()
    val products: Flow<List<ProductEntity>> = dao.observeProducts()
    val cartItems: Flow<List<CartItemEntity>> = dao.observeCartItems()
    val groupOrders: Flow<List<GroupOrderEntity>> = dao.observeGroupOrders()
    val orders: Flow<List<OrderEntity>> = dao.observeOrders()
    val rfqRequests: Flow<List<RfqRequestEntity>> = dao.observeRfqRequests()
    val rfqOffers: Flow<List<RfqOfferEntity>> = dao.observeRfqOffers()
    val buyRequests: Flow<List<BuyRequestEntity>> = dao.observeBuyRequests()
    val favoriteIds: Flow<Set<String>> = dao.observeFavoriteIds().map { it.toSet() }
    val darkModeEnabled: Flow<Boolean> = context.prodDataStore.data.map { it[Keys.DARK_MODE] ?: false }

    suspend fun setDarkMode(enabled: Boolean) = withContext(Dispatchers.IO) {
        context.prodDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun initializeSession() = withContext(Dispatchers.IO) {
        val prefs = context.prodDataStore.data.first()
        cachedToken = prefs[Keys.JWT_TOKEN]
    }

    suspend fun refreshAll(): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            // Priorité absolue : chargement du catalogue produits
            val fetchedProducts = api.getProducts()
            dao.replaceProducts(fetchedProducts.map { it.toEntity() })

            runCatching { api.getBuyRequests() }.onSuccess { reqs ->
                dao.replaceBuyRequests(reqs.map {
                    BuyRequestEntity(
                        id = it.id,
                        userId = it.userId,
                        userName = it.userName,
                        userPhone = it.userPhone,
                        title = it.title,
                        quantity = it.quantity,
                        city = it.city,
                        maxBudget = it.maxBudget,
                        createdAt = it.createdAt
                    )
                })
            }

            // Chargements secondaires tolérants aux erreurs temporaires
            runCatching { api.getGroupOrders() }.onSuccess { fetchedGroups ->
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
            }

            if (!cachedToken.isNullOrBlank()) {
                val me = api.getMe()
                dao.saveUser(me.toEntity())

                runCatching { api.getCart() }.onSuccess { cart ->
                    dao.replaceCart(cart.map {
                        CartItemEntity(
                            productId = it.productId,
                            quantity = it.quantity,
                            title = it.title,
                            imageUrl = it.resolvedImageUrl(),
                            unitPrice = it.unitPrice,
                            wholesalePrice = it.wholesalePrice,
                            moq = it.moq,
                            stockQty = it.stockQty,
                            sellerRole = it.sellerRole,
                            sellerName = it.sellerName,
                            sellerCity = it.sellerCity,
                            sellerPhone = it.sellerPhone,
                            whatsappPhone = it.whatsappPhone.ifBlank { it.sellerPhone }
                        )
                    })
                }

                runCatching { api.getOrders() }.onSuccess { ordersDto ->
                    dao.replaceOrders(ordersDto.map {
                        OrderEntity(
                            id = it.id,
                            buyerId = it.buyerId,
                            buyerName = it.buyerName,
                            buyerPhone = it.buyerPhone,
                            sellerId = it.sellerId,
                            sellerName = it.sellerName,
                            sellerPhone = it.sellerPhone,
                            whatsappPhone = it.whatsappPhone.ifBlank { it.sellerPhone },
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
                }

                if (me.role != "individual") {
                    runCatching { api.getRfqs() }.onSuccess { rfqs ->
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
                    }
                } else {
                    dao.clearRfqOffers()
                    dao.clearRfqRequests()
                }
            }
            AppResult.Success(Unit)
        } catch (e: HttpException) {
            if (e.code() == 401) {
                logout()
            }
            AppResult.Error(parseError(e))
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
            val res = api.register(
                RegisterRequestDto(fullName.trim(), phone.trim(), password, city.trim(), role)
            )
            persistAuth(res.token, res.user)
            refreshAll()
            val welcome = if (res.user.role == "merchant" || res.user.role == "wholesaler") {
                "Bienvenue ${res.user.fullName} ! Votre essai gratuit de 7 jours est actif."
            } else {
                "Compte créé avec succès. Bienvenue sur BABAKO !"
            }
            AppResult.Success(res.user.toEntity(), welcome)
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

    suspend fun redeemActivationCode(code: String): AppResult<UserEntity> = withContext(Dispatchers.IO) {
        try {
            val clean = code.trim().uppercase()
            val res = api.redeemActivationCode(RedeemCodeRequestDto(clean))
            val updated = res.user?.toEntity()
            if (updated != null) {
                dao.saveUser(updated)
            }
            refreshAll()
            val finalUser = updated ?: api.getMe().toEntity().also { dao.saveUser(it) }
            AppResult.Success(finalUser, res.message ?: "Abonnement Premium activé !")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun submitSubscriptionRequest(
        planCode: String,
        paymentMethod: String,
        paymentReference: String
    ): AppResult<SubscriptionRequestDto?> = withContext(Dispatchers.IO) {
        try {
            val res = api.submitSubscriptionRequest(
                CreateSubscriptionRequestDto(
                    planCode = planCode.trim(),
                    paymentMethod = paymentMethod.trim(),
                    paymentReference = paymentReference.trim()
                )
            )
            AppResult.Success(
                res.request,
                res.message ?: "Demande d'abonnement envoyée ! En attente de validation."
            )
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun fetchMySubscriptionRequests(): AppResult<List<SubscriptionRequestDto>> = withContext(Dispatchers.IO) {
        try {
            AppResult.Success(api.getMySubscriptionRequests().requests)
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun uploadCompressedImage(uri: Uri): AppResult<String> = withContext(Dispatchers.IO) {
        val jpegBytes = compressImageToJpegBytes(context, uri, maxSide = 800, quality = 75)
            ?: return@withContext AppResult.Error("Impossible de lire ou de compresser la photo sélectionnée. Veuillez choisir une autre image.")

        try {
            val requestBody = jpegBytes.toRequestBody("image/jpeg".toMediaType())
            val part = MultipartBody.Part.createFormData("image", "product-${System.currentTimeMillis()}.jpg", requestBody)
            val uploaded = api.uploadProductImage(part).resolvedUrl().trim()
            if (uploaded.startsWith("https://") || uploaded.startsWith("http://") || uploaded.startsWith("data:image/")) {
                return@withContext AppResult.Success(uploaded)
            }
        } catch (_: Exception) {
            // Clean fallback to compressed Base64 Data URI if backend upload route is unreachable or unconfigured
        }

        val encoded = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val fallbackDataUri = "data:image/jpeg;base64,$encoded"
        AppResult.Success(fallbackDataUri)
    }

    suspend fun fetchVendorReviews(vendorId: String): AppResult<VendorReviewsResponseDto> = withContext(Dispatchers.IO) {
        try {
            AppResult.Success(api.getVendorReviews(vendorId))
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun submitVendorReview(
        vendorId: String,
        rating: Int,
        comment: String
    ): AppResult<SubmitReviewResponseDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.submitVendorReview(vendorId, SubmitReviewRequestDto(rating = rating, comment = comment))
            refreshAll()
            AppResult.Success(res, res.message ?: "Merci ! Votre avis a été enregistré.")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun fetchActiveAnnouncement(): String? = withContext(Dispatchers.IO) {
        try {
            api.getActiveAnnouncement().announcement?.message?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun createProduct(
        title: String,
        category: String,
        description: String,
        imageUrl: String,
        whatsappPhone: String,
        unitPrice: Int,
        wholesalePrice: Int?,
        originalPrice: Int? = null,
        cashOnDelivery: Boolean = true,
        moq: Int,
        stockQty: Int
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        val cleanImage = imageUrl.trim()
        if (cleanImage.startsWith("content://", ignoreCase = true) ||
            cleanImage.startsWith("file://", ignoreCase = true)
        ) {
            return@withContext AppResult.Error("La photo locale n'a pas pu être convertie. Veuillez la sélectionner à nouveau.")
        }
        try {
            api.createProduct(
                CreateProductRequestDto(
                    title = title.trim(),
                    category = category,
                    description = description.trim(),
                    imageUrl = cleanImage,
                    whatsappPhone = whatsappPhone.trim(),
                    unitPrice = unitPrice,
                    wholesalePrice = wholesalePrice,
                    originalPrice = originalPrice?.takeIf { it > unitPrice },
                    cashOnDelivery = cashOnDelivery,
                    moq = moq,
                    stockQty = stockQty
                )
            )
            refreshAll()
            AppResult.Success(Unit, "Produit publié avec succès !")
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

    suspend fun updateProductFull(
        productId: String,
        title: String,
        category: String,
        description: String,
        newImageDataUri: String?,
        whatsappPhone: String?,
        unitPrice: Int,
        wholesalePrice: Int?,
        originalPrice: Int? = null,
        cashOnDelivery: Boolean = true,
        moq: Int,
        stockQty: Int
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        val cleanImage = newImageDataUri?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanImage != null && (
                cleanImage.startsWith("content://", ignoreCase = true) ||
                    cleanImage.startsWith("file://", ignoreCase = true)
                )
        ) {
            return@withContext AppResult.Error("La nouvelle photo locale n'a pas pu être convertie. Veuillez réessayer.")
        }
        val safeStock = stockQty.coerceAtLeast(0)
        try {
            api.replaceProduct(
                id = productId,
                body = ReplaceProductRequestDto(
                    title = title.trim(),
                    category = category,
                    description = description.trim(),
                    imageUrl = cleanImage,
                    whatsappPhone = whatsappPhone?.trim(),
                    unitPrice = unitPrice,
                    wholesalePrice = wholesalePrice,
                    originalPrice = originalPrice?.takeIf { it > unitPrice },
                    cashOnDelivery = cashOnDelivery,
                    moq = moq.coerceAtLeast(1),
                    stockQty = safeStock
                )
            )
            refreshAll()
            AppResult.Success(
                Unit,
                if (safeStock == 0) "Produit mis à jour (Rupture de stock)." else "Produit mis à jour avec succès !"
            )
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun deleteProduct(productId: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val res = api.deleteProduct(productId)
            refreshAll()
            AppResult.Success(Unit, res.message ?: "Produit supprimé.")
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
                runCatching { api.removeFromCart(item.productId) }
            } catch (e: Exception) {
                refreshAll()
                return@withContext AppResult.Error(parseError(e))
            }
        }
        refreshAll()
        AppResult.Success(
            refs.joinToString(", "),
            "Commande enregistrée ! Finalisez la livraison avec le vendeur sur WhatsApp."
        )
    }

    suspend fun createOrder(productId: String, qty: Int, groupOrderId: String? = null): AppResult<String> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.createOrder(CreateOrderRequestDto(productId, qty, groupOrderId))
                refreshAll()
                AppResult.Success(
                    res.paymentReference,
                    "Commande enregistrée ! Contactez le fournisseur sur WhatsApp pour la livraison."
                )
            } catch (e: Exception) {
                AppResult.Error(parseError(e))
            }
        }

    suspend fun startSasPayCheckout(planCode: String): AppResult<SasPayCheckoutResponseDto> =
        withContext(Dispatchers.IO) {
            try {
                initializeSession()
                AppResult.Success(api.createSasPayCheckout(SasPayCheckoutRequestDto(planCode)), "")
            } catch (e: Exception) {
                AppResult.Error(parseError(e))
            }
        }

    suspend fun sasPayStatus(reference: String, cancel: Boolean = false): AppResult<String> =
        withContext(Dispatchers.IO) {
            try {
                initializeSession()
                val status = if (cancel) api.cancelSasPayPayment(reference).status else api.getSasPayStatus(reference).status
                // Met à jour le badge Premium dès la confirmation
                if (status == "paid") runCatching { dao.saveUser(api.getMe().toEntity()) }
                AppResult.Success(status, "")
            } catch (e: Exception) {
                AppResult.Error(parseError(e))
            }
        }

    suspend fun initiatePayment(purpose: String, targetId: String? = null): AppResult<InitiatePaymentResponseDto> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.initCinetPayPayment(InitiatePaymentRequestDto(purpose, targetId))
                val msg = if (res.configured && !res.paymentUrl.isNullOrBlank()) {
                    "Paiement prêt : ${res.paymentReference}"
                } else {
                    "Demande enregistrée. Vous pouvez finaliser directement via WhatsApp."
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
            AppResult.Success(Unit, "Signalement envoyé à l'équipe BABAKO.")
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

    // Demandes d'achat express (Buy Requests)
    suspend fun refreshBuyRequests(): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val reqs = api.getBuyRequests()
            dao.replaceBuyRequests(reqs.map {
                BuyRequestEntity(
                    id = it.id,
                    userId = it.userId,
                    userName = it.userName,
                    userPhone = it.userPhone,
                    title = it.title,
                    quantity = it.quantity,
                    city = it.city,
                    maxBudget = it.maxBudget,
                    createdAt = it.createdAt
                )
            })
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun createBuyRequest(
        title: String,
        quantity: Int,
        city: String,
        maxBudget: Int?,
        userPhone: String?
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            api.createBuyRequest(CreateBuyRequestDto(title.trim(), quantity.coerceAtLeast(1), city.trim(), maxBudget, userPhone?.trim()))
            refreshBuyRequests()
            AppResult.Success(Unit, "Demande d'achat publiée !")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun deleteBuyRequest(id: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            api.deleteBuyRequest(id)
            refreshBuyRequests()
            AppResult.Success(Unit, "Demande supprimée.")
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    // Favoris locaux persistants
    suspend fun toggleFavorite(productId: String, currentlyFavorite: Boolean) = withContext(Dispatchers.IO) {
        if (currentlyFavorite) dao.removeFavorite(productId)
        else dao.addFavorite(FavoriteProductEntity(productId))
    }

    // Statistiques vendeur (vues & clics WhatsApp)
    suspend fun trackProductView(productId: String) = withContext(Dispatchers.IO) {
        runCatching { dao.incrementLocalProductViews(productId) }
        runCatching { api.trackProductView(productId) }
    }

    suspend fun trackProductWhatsappClick(productId: String) = withContext(Dispatchers.IO) {
        runCatching { dao.incrementLocalProductWhatsappClicks(productId) }
        runCatching { api.trackProductWhatsappClick(productId) }
    }

    // Super-Admin actions
    suspend fun fetchAdminDashboard(): AppResult<AdminDashboardPayload> = withContext(Dispatchers.IO) {
        try {
            val stats = api.getAdminStats()
            val users = api.getAdminUsers()
            val products = api.getAdminProducts()
            val pending = runCatching { api.getPendingWholesalers() }.getOrDefault(emptyList())
            val disputes = runCatching { api.getAdminDisputes() }.getOrDefault(emptyList())
            AppResult.Success(
                AdminDashboardPayload(
                    stats = stats,
                    users = users,
                    products = products,
                    pendingWholesalers = pending,
                    disputes = disputes
                )
            )
        } catch (e: Exception) {
            AppResult.Error(parseError(e))
        }
    }

    suspend fun updateUserSubscription(userId: String, action: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.updateUserSubscription(userId, AdminSubscriptionRequestDto(action))
                refreshAll()
                AppResult.Success(Unit, res.message ?: "Abonnement mis à jour.")
            } catch (e: Exception) {
                AppResult.Error(parseError(e))
            }
        }

    suspend fun moderateProduct(productId: String, isActive: Boolean): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.moderateProduct(productId, AdminProductModerationRequestDto(isActive))
                refreshAll()
                AppResult.Success(Unit, res.message ?: "Produit mis à jour.")
            } catch (e: Exception) {
                AppResult.Error(parseError(e))
            }
        }

    suspend fun deleteAdminProduct(productId: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.deleteAdminProduct(productId)
                refreshAll()
                AppResult.Success(Unit, res.message ?: "Produit supprimé.")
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
                AppResult.Success(Unit, res.message ?: "Décision enregistrée.")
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
                if (!raw.isNullOrBlank()) JSONObject(raw).optString("error", "Une erreur est survenue. Veuillez réessayer.")
                else "Une erreur est survenue. Veuillez réessayer."
            } catch (_: Exception) {
                "Une erreur est survenue. Veuillez réessayer."
            }
        }
        is SocketTimeoutException -> "Le service met un instant à répondre. Veuillez réessayer."
        is IOException -> "Vérifiez votre connexion Internet puis réessayez."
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
        subscriptionStatus = subscriptionStatus,
        subscriptionPlan = subscriptionPlan,
        subscriptionExpiresAt = subscriptionExpiresAt,
        daysRemaining = if (daysRemaining > 0) daysRemaining else daysRemainingFromIso(subscriptionExpiresAt),
        expiringSoon = expiringSoon,
        rfqCredits = rfqCredits,
        walletBalance = walletBalance
    )

    private fun ProductDto.toEntity() = ProductEntity(
        id = id,
        sellerId = sellerId,
        sellerName = sellerName,
        sellerPhone = sellerPhone,
        whatsappPhone = whatsappPhone.ifBlank { sellerPhone },
        sellerCity = sellerCity,
        sellerRole = sellerRole,
        sellerVerified = sellerVerified,
        title = title,
        category = category,
        description = description,
        imageUrl = resolvedImageUrl(),
        unitPrice = unitPrice,
        wholesalePrice = wholesalePrice,
        originalPrice = originalPrice,
        cashOnDelivery = cashOnDelivery,
        moq = moq,
        stockQty = stockQty,
        isBoosted = isBoosted,
        viewsCount = viewsCount,
        whatsappClicks = whatsappClicks,
        sellerAvgRating = sellerAvgRating,
        sellerReviewCount = sellerReviewCount,
        isActive = isActive
    )
}
