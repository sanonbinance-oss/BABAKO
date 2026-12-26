package com.example.data.remote

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class HealthDto(val status: String, val database: String? = null)

data class AuthResponseDto(val token: String, val user: UserDto)

data class UserDto(
    val id: String,
    @Json(name = "full_name") val fullName: String,
    val phone: String,
    val city: String,
    val role: String,
    @Json(name = "is_verified") val isVerified: Boolean = false,
    @Json(name = "is_super_admin") val isSuperAdmin: Boolean = false,
    @Json(name = "subscription_tier") val subscriptionTier: String = "free",
    @Json(name = "subscription_status") val subscriptionStatus: String = "trial",
    @Json(name = "subscription_plan") val subscriptionPlan: String = "trial",
    @Json(name = "subscription_expires_at") val subscriptionExpiresAt: String? = null,
    @Json(name = "days_remaining") val daysRemaining: Int = 0,
    @Json(name = "expiring_soon") val expiringSoon: Boolean = false,
    @Json(name = "rfq_credits") val rfqCredits: Int = 0,
    @Json(name = "wallet_balance") val walletBalance: Int = 0
)

data class RegisterRequestDto(
    @Json(name = "full_name") val fullName: String,
    val phone: String,
    val password: String,
    val city: String,
    val role: String
)

data class LoginRequestDto(val phone: String, val password: String)

data class ProductDto(
    val id: String,
    @Json(name = "seller_id") val sellerId: String,
    @Json(name = "seller_name") val sellerName: String = "",
    @Json(name = "seller_phone") val sellerPhone: String = "",
    @Json(name = "whatsapp_phone") val whatsappPhone: String = "",
    @Json(name = "seller_city") val sellerCity: String = "",
    @Json(name = "seller_role") val sellerRole: String = "individual",
    @Json(name = "seller_verified") val sellerVerified: Boolean = false,
    @Json(name = "seller_subscription_status") val sellerSubscriptionStatus: String? = null,
    val title: String,
    val category: String,
    val description: String = "",
    @Json(name = "image_url") val imageUrl: String = "",
    @Json(name = "imageUrl") val imageUrlCamel: String = "",
    @Json(name = "unit_price") val unitPrice: Int,
    @Json(name = "wholesale_price") val wholesalePrice: Int? = null,
    @Json(name = "original_price") val originalPrice: Int? = null,
    @Json(name = "cash_on_delivery") val cashOnDelivery: Boolean = true,
    val moq: Int = 1,
    @Json(name = "stock_qty") val stockQty: Int,
    @Json(name = "is_boosted") val isBoosted: Boolean = false,
    @Json(name = "views_count") val viewsCount: Int = 0,
    @Json(name = "whatsapp_clicks") val whatsappClicks: Int = 0,
    @Json(name = "seller_avg_rating") val sellerAvgRating: Double = 0.0,
    @Json(name = "seller_review_count") val sellerReviewCount: Int = 0,
    @Json(name = "is_active") val isActive: Boolean = true
) {
    fun resolvedImageUrl(): String = imageUrl.ifBlank { imageUrlCamel }
}

data class CreateProductRequestDto(
    val title: String,
    val category: String,
    val description: String,
    @Json(name = "image_url") val imageUrl: String,
    @Json(name = "whatsapp_phone") val whatsappPhone: String = "",
    @Json(name = "unit_price") val unitPrice: Int,
    @Json(name = "wholesale_price") val wholesalePrice: Int?,
    @Json(name = "original_price") val originalPrice: Int? = null,
    @Json(name = "cash_on_delivery") val cashOnDelivery: Boolean = true,
    val moq: Int,
    @Json(name = "stock_qty") val stockQty: Int
)

data class UpdateProductRequestDto(
    @Json(name = "stock_qty") val stockQty: Int? = null,
    @Json(name = "unit_price") val unitPrice: Int? = null,
    @Json(name = "is_active") val isActive: Boolean? = null
)

data class ReplaceProductRequestDto(
    val title: String,
    val name: String = title,
    val category: String,
    val description: String,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "whatsapp_phone") val whatsappPhone: String? = null,
    @Json(name = "unit_price") val unitPrice: Int,
    val price: Int = unitPrice,
    @Json(name = "wholesale_price") val wholesalePrice: Int? = null,
    @Json(name = "original_price") val originalPrice: Int? = null,
    @Json(name = "cash_on_delivery") val cashOnDelivery: Boolean = true,
    val moq: Int = 1,
    @Json(name = "stock_qty") val stockQty: Int,
    @Json(name = "stock_quantity") val stockQuantity: Int = stockQty,
    @Json(name = "is_active") val isActive: Boolean = stockQty > 0,
    @Json(name = "is_available") val isAvailable: Boolean = stockQty > 0
)

data class UploadImageResponseDto(
    @Json(name = "image_url") val imageUrl: String = "",
    @Json(name = "imageUrl") val imageUrlCamel: String = "",
    val url: String? = null,
    val storage: String? = null
) {
    fun resolvedUrl(): String = url?.takeIf { it.isNotBlank() }
        ?: imageUrl.ifBlank { imageUrlCamel }
}

data class CartItemDto(
    @Json(name = "product_id") val productId: String,
    val quantity: Int,
    val title: String,
    @Json(name = "image_url") val imageUrl: String = "",
    @Json(name = "imageUrl") val imageUrlCamel: String = "",
    @Json(name = "unit_price") val unitPrice: Int,
    @Json(name = "wholesale_price") val wholesalePrice: Int? = null,
    val moq: Int = 1,
    @Json(name = "stock_qty") val stockQty: Int = 0,
    @Json(name = "seller_role") val sellerRole: String = "individual",
    @Json(name = "seller_name") val sellerName: String = "",
    @Json(name = "seller_city") val sellerCity: String = "",
    @Json(name = "seller_phone") val sellerPhone: String = "",
    @Json(name = "whatsapp_phone") val whatsappPhone: String = ""
) {
    fun resolvedImageUrl(): String = imageUrl.ifBlank { imageUrlCamel }
}

data class AddToCartRequestDto(@Json(name = "product_id") val productId: String, val quantity: Int)

data class GroupOrderDto(
    val id: String,
    @Json(name = "product_id") val productId: String,
    @Json(name = "product_title") val productTitle: String = "",
    @Json(name = "product_image") val productImage: String = "",
    @Json(name = "unit_price") val unitPrice: Int = 0,
    @Json(name = "wholesale_price") val wholesalePrice: Int? = null,
    @Json(name = "seller_name") val sellerName: String = "",
    @Json(name = "seller_city") val sellerCity: String = "",
    @Json(name = "creator_name") val creatorName: String = "",
    @Json(name = "target_qty") val targetQty: Int,
    @Json(name = "current_qty") val currentQty: Int,
    val status: String,
    @Json(name = "expires_at") val expiresAt: String = ""
)

data class CreateGroupOrderRequestDto(
    @Json(name = "product_id") val productId: String,
    @Json(name = "target_qty") val targetQty: Int,
    @Json(name = "initial_qty") val initialQty: Int
)

data class JoinGroupOrderRequestDto(val quantity: Int)

data class OrderDto(
    val id: String,
    @Json(name = "buyer_id") val buyerId: String,
    @Json(name = "buyer_name") val buyerName: String = "",
    @Json(name = "buyer_phone") val buyerPhone: String = "",
    @Json(name = "seller_id") val sellerId: String,
    @Json(name = "seller_name") val sellerName: String = "",
    @Json(name = "seller_phone") val sellerPhone: String = "",
    @Json(name = "whatsapp_phone") val whatsappPhone: String = "",
    @Json(name = "product_id") val productId: String,
    @Json(name = "product_title") val productTitle: String = "",
    @Json(name = "product_image") val productImage: String = "",
    @Json(name = "group_order_id") val groupOrderId: String? = null,
    val quantity: Int,
    @Json(name = "total_amount") val totalAmount: Int,
    @Json(name = "commission_amount") val commissionAmount: Int = 0,
    @Json(name = "payment_reference") val paymentReference: String,
    @Json(name = "escrow_status") val escrowStatus: String,
    @Json(name = "delivery_code") val deliveryCode: String,
    @Json(name = "shipping_company") val shippingCompany: String? = null,
    @Json(name = "tracking_receipt_url") val trackingReceiptUrl: String? = null,
    @Json(name = "created_at") val createdAt: String = ""
)

data class CreateOrderRequestDto(
    @Json(name = "product_id") val productId: String,
    val quantity: Int,
    @Json(name = "group_order_id") val groupOrderId: String? = null
)

data class CreateOrderResponseDto(
    val order: OrderDto,
    @Json(name = "payment_reference") val paymentReference: String,
    @Json(name = "cinetpay_configured") val cinetpayConfigured: Boolean = false
)

data class ShipOrderRequestDto(
    @Json(name = "shipping_company") val shippingCompany: String,
    @Json(name = "tracking_receipt_url") val trackingReceiptUrl: String? = null
)

data class ConfirmDeliveryRequestDto(@Json(name = "delivery_code") val deliveryCode: String)

data class MessageResponseDto(val message: String? = null)

data class InitiatePaymentRequestDto(
    val purpose: String, // "subscription_pro" | "product_boost" | "rfq_credits"
    @Json(name = "target_id") val targetId: String? = null
)

data class InitiatePaymentResponseDto(
    @Json(name = "payment_reference") val paymentReference: String,
    @Json(name = "amount_fcfa") val amountFcfa: Int,
    @Json(name = "public_key") val publicKey: String = "",
    @Json(name = "payment_url") val paymentUrl: String? = null,
    val provider: String = "cinetpay",
    val configured: Boolean = false,
    val purpose: String
)

data class SasPayCheckoutRequestDto(
    @Json(name = "plan_code") val planCode: String
)

data class SasPayCheckoutResponseDto(
    val reference: String,
    @Json(name = "checkout_url") val checkoutUrl: String
)

data class SasPayStatusDto(
    val reference: String,
    val status: String // "pending" | "paid" | "failed" | "cancelled"
)

data class RfqOfferDto(
    val id: String,
    @Json(name = "rfq_id") val rfqId: String,
    @Json(name = "wholesaler_id") val wholesalerId: String,
    @Json(name = "wholesaler_name") val wholesalerName: String = "",
    @Json(name = "wholesaler_verified") val wholesalerVerified: Boolean = false,
    @Json(name = "proposed_price") val proposedPrice: Int,
    @Json(name = "delivery_delay") val deliveryDelay: String,
    @Json(name = "is_unlocked") val isUnlocked: Boolean = false
)

data class RfqRequestDto(
    val id: String,
    @Json(name = "buyer_id") val buyerId: String,
    @Json(name = "buyer_name") val buyerName: String = "",
    @Json(name = "buyer_phone") val buyerPhone: String = "",
    val title: String,
    @Json(name = "desired_qty") val desiredQty: Int,
    @Json(name = "target_city") val targetCity: String,
    val status: String,
    @Json(name = "created_at") val createdAt: String = "",
    val offers: List<RfqOfferDto> = emptyList()
)

data class CreateRfqRequestDto(
    val title: String,
    @Json(name = "desired_qty") val desiredQty: Int,
    @Json(name = "target_city") val targetCity: String
)

data class CreateRfqOfferRequestDto(
    @Json(name = "proposed_price") val proposedPrice: Int,
    @Json(name = "delivery_delay") val deliveryDelay: String
)

data class UnlockOfferResponseDto(
    @Json(name = "buyer_phone") val buyerPhone: String,
    @Json(name = "remaining_credits") val remainingCredits: Int? = null
)

// Super-Admin DTOs
data class AdminStatsDto(
    @Json(name = "total_revenue_fcfa") val totalRevenueFcfa: Long = 0,
    @Json(name = "commissions_fcfa") val commissionsFcfa: Long = 0,
    @Json(name = "subscriptions_fcfa") val subscriptionsFcfa: Long = 0,
    @Json(name = "boosts_fcfa") val boostsFcfa: Long = 0,
    @Json(name = "rfq_credits_fcfa") val rfqCreditsFcfa: Long = 0,
    @Json(name = "total_users") val totalUsers: Int = 0,
    @Json(name = "pending_wholesalers") val pendingWholesalers: Int = 0,
    @Json(name = "pro_users") val proUsers: Int = 0,
    @Json(name = "active_subscriptions") val activeSubscriptions: Int = 0,
    @Json(name = "trial_subscriptions") val trialSubscriptions: Int = 0,
    @Json(name = "expired_subscriptions") val expiredSubscriptions: Int = 0,
    @Json(name = "active_products") val activeProducts: Int = 0,
    @Json(name = "total_orders") val totalOrders: Int = 0,
    @Json(name = "escrow_held_fcfa") val escrowHeldFcfa: Long = 0,
    @Json(name = "open_disputes") val openDisputes: Int = 0
)

data class AdminUserDto(
    val id: String,
    @Json(name = "full_name") val fullName: String,
    val phone: String,
    val city: String,
    val role: String,
    @Json(name = "is_verified") val isVerified: Boolean = false,
    @Json(name = "subscription_status") val subscriptionStatus: String = "trial",
    @Json(name = "subscription_plan") val subscriptionPlan: String = "trial",
    @Json(name = "subscription_expires_at") val subscriptionExpiresAt: String? = null,
    @Json(name = "days_remaining") val daysRemaining: Int = 0,
    @Json(name = "products_count") val productsCount: Int = 0
)

data class AdminSubscriptionRequestDto(val action: String) // "mensuel" | "annuel" | "trial" | "suspend"

data class AdminProductModerationRequestDto(@Json(name = "is_active") val isActive: Boolean)

data class VerifyWholesalerRequestDto(@Json(name = "is_verified") val isVerified: Boolean = true)

data class ResolveDisputeRequestDto(val resolution: String) // "refund_buyer" | "release_seller"

data class AdminDisputeDto(
    val id: String,
    @Json(name = "product_title") val productTitle: String = "",
    @Json(name = "buyer_name") val buyerName: String = "",
    @Json(name = "buyer_phone") val buyerPhone: String = "",
    @Json(name = "seller_name") val sellerName: String = "",
    @Json(name = "seller_phone") val sellerPhone: String = "",
    @Json(name = "total_amount") val totalAmount: Int = 0,
    @Json(name = "payment_reference") val paymentReference: String = ""
)

data class BuyRequestDto(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "user_name") val userName: String = "",
    @Json(name = "user_phone") val userPhone: String = "",
    val title: String,
    val quantity: Int = 1,
    val city: String = "Ouagadougou",
    @Json(name = "max_budget") val maxBudget: Int? = null,
    @Json(name = "created_at") val createdAt: String = ""
)

data class CreateBuyRequestDto(
    val title: String,
    val quantity: Int,
    val city: String,
    @Json(name = "max_budget") val maxBudget: Int? = null,
    @Json(name = "user_phone") val userPhone: String? = null
)

data class ViewCountResponseDto(@Json(name = "views_count") val viewsCount: Int = 0)
data class WhatsappClickResponseDto(@Json(name = "whatsapp_clicks") val whatsappClicks: Int = 0)

data class RedeemCodeRequestDto(val code: String)

data class RedeemCodeResponseDto(
    val message: String? = null,
    @Json(name = "plan_name") val planName: String? = null,
    @Json(name = "duration_days") val durationDays: Int = 0,
    val user: UserDto? = null
)

data class SubscriptionRequestDto(
    val id: String = "",
    @Json(name = "user_id") val userId: String = "",
    @Json(name = "user_name") val userName: String = "",
    @Json(name = "user_phone") val userPhone: String = "",
    @Json(name = "plan_code") val planCode: String = "",
    @Json(name = "plan_name") val planName: String = "",
    @Json(name = "amount_fcfa") val amountFcfa: Int = 0,
    @Json(name = "payment_method") val paymentMethod: String = "",
    @Json(name = "payment_reference") val paymentReference: String = "",
    val status: String = "pending",
    @Json(name = "created_at") val createdAt: String = "",
    @Json(name = "reviewed_at") val reviewedAt: String? = null
)

data class CreateSubscriptionRequestDto(
    @Json(name = "plan_code") val planCode: String,
    @Json(name = "payment_method") val paymentMethod: String,
    @Json(name = "payment_reference") val paymentReference: String = ""
)

data class CreateSubscriptionRequestResponseDto(
    val message: String? = null,
    val request: SubscriptionRequestDto? = null
)

data class MySubscriptionRequestsResponseDto(
    val requests: List<SubscriptionRequestDto> = emptyList()
)

data class ActivationCodeDto(
    val id: String,
    val code: String,
    @Json(name = "plan_name") val planName: String,
    @Json(name = "duration_days") val durationDays: Int,
    @Json(name = "is_used") val isUsed: Boolean = false,
    @Json(name = "used_by_phone") val usedByPhone: String? = null,
    @Json(name = "used_by_name") val usedByName: String? = null,
    @Json(name = "used_at") val usedAt: String? = null,
    @Json(name = "created_at") val createdAt: String = ""
)

data class GenerateCodeRequestDto(
    @Json(name = "plan_name") val planName: String
)

data class GenerateCodeResponseDto(
    val message: String? = null,
    val code: ActivationCodeDto? = null
)

data class VendorReviewDto(
    val id: String = "",
    @Json(name = "vendor_id") val vendorId: String = "",
    @Json(name = "reviewer_id") val reviewerId: String = "",
    @Json(name = "reviewer_name") val reviewerName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    @Json(name = "created_at") val createdAt: String = "",
    @Json(name = "updated_at") val updatedAt: String = ""
)

data class VendorReviewsResponseDto(
    @Json(name = "vendor_id") val vendorId: String = "",
    @Json(name = "average_rating") val averageRating: Double = 0.0,
    @Json(name = "review_count") val reviewCount: Int = 0,
    val reviews: List<VendorReviewDto> = emptyList()
)

data class SubmitReviewRequestDto(
    val rating: Int,
    val comment: String = ""
)

data class SubmitReviewResponseDto(
    val message: String? = null,
    val review: VendorReviewDto? = null,
    @Json(name = "average_rating") val averageRating: Double = 0.0,
    @Json(name = "review_count") val reviewCount: Int = 0
)

data class AnnouncementDto(
    val id: String = "",
    val message: String = "",
    @Json(name = "created_at") val createdAt: String = ""
)

data class ActiveAnnouncementResponseDto(
    val announcement: AnnouncementDto? = null
)

interface FasoGrosApiService {
    @GET("health")
    suspend fun checkHealth(): HealthDto

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequestDto): AuthResponseDto

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): AuthResponseDto

    @GET("users/me")
    suspend fun getMe(): UserDto

    @DELETE("users/me")
    suspend fun deleteAccount(): MessageResponseDto

    @GET("products")
    suspend fun getProducts(
        @Query("role") role: String? = null,
        @Query("city") city: String? = null,
        @Query("category") category: String? = null,
        @Query("search") search: String? = null
    ): List<ProductDto>

    @POST("products")
    suspend fun createProduct(@Body body: CreateProductRequestDto): ProductDto

    @PATCH("products/{id}")
    suspend fun updateProduct(
        @Path("id") id: String,
        @Body body: UpdateProductRequestDto
    ): ProductDto

    @PUT("products/{id}")
    suspend fun replaceProduct(
        @Path("id") id: String,
        @Body body: ReplaceProductRequestDto
    ): ProductDto

    @DELETE("products/{id}")
    suspend fun deleteProduct(@Path("id") id: String): MessageResponseDto

    @Multipart
    @POST("upload/product-image")
    suspend fun uploadProductImage(@Part image: MultipartBody.Part): UploadImageResponseDto

    @GET("cart")
    suspend fun getCart(): List<CartItemDto>

    @POST("cart")
    suspend fun addToCart(@Body body: AddToCartRequestDto)

    @DELETE("cart/{productId}")
    suspend fun removeFromCart(@Path("productId") productId: String)

    @GET("group-orders")
    suspend fun getGroupOrders(): List<GroupOrderDto>

    @POST("group-orders")
    suspend fun createGroupOrder(@Body body: CreateGroupOrderRequestDto): GroupOrderDto

    @POST("group-orders/{id}/join")
    suspend fun joinGroupOrder(@Path("id") id: String, @Body body: JoinGroupOrderRequestDto): GroupOrderDto

    @GET("orders")
    suspend fun getOrders(): List<OrderDto>

    @POST("orders")
    suspend fun createOrder(@Body body: CreateOrderRequestDto): CreateOrderResponseDto

    @PATCH("orders/{id}/ship")
    suspend fun shipOrder(@Path("id") id: String, @Body body: ShipOrderRequestDto): OrderDto

    @POST("orders/{id}/confirm-delivery")
    suspend fun confirmDelivery(@Path("id") id: String, @Body body: ConfirmDeliveryRequestDto): MessageResponseDto

    @POST("orders/{id}/dispute")
    suspend fun disputeOrder(@Path("id") id: String): OrderDto

    @POST("payments/saspay/checkout")
    suspend fun createSasPayCheckout(@Body body: SasPayCheckoutRequestDto): SasPayCheckoutResponseDto

    @GET("payments/saspay/status/{reference}")
    suspend fun getSasPayStatus(@Path("reference") reference: String): SasPayStatusDto

    @POST("payments/saspay/cancel/{reference}")
    suspend fun cancelSasPayPayment(@Path("reference") reference: String): SasPayStatusDto

    @POST("payments/initiate")
    suspend fun initiatePayment(@Body body: InitiatePaymentRequestDto): InitiatePaymentResponseDto

    @POST("payments/cinetpay/init")
    suspend fun initCinetPayPayment(@Body body: InitiatePaymentRequestDto): InitiatePaymentResponseDto

    @GET("rfq")
    suspend fun getRfqs(): List<RfqRequestDto>

    @POST("rfq")
    suspend fun createRfq(@Body body: CreateRfqRequestDto)

    @POST("rfq/{id}/offers")
    suspend fun submitOffer(@Path("id") id: String, @Body body: CreateRfqOfferRequestDto)

    @POST("rfq/offers/{id}/unlock")
    suspend fun unlockOffer(@Path("id") id: String): UnlockOfferResponseDto

    // Super-Admin endpoints
    @GET("admin/stats")
    suspend fun getAdminStats(): AdminStatsDto

    @GET("admin/users")
    suspend fun getAdminUsers(): List<AdminUserDto>

    @PATCH("admin/users/{userId}/subscription")
    suspend fun updateUserSubscription(
        @Path("userId") userId: String,
        @Body body: AdminSubscriptionRequestDto
    ): MessageResponseDto

    @GET("admin/products")
    suspend fun getAdminProducts(): List<ProductDto>

    @PATCH("admin/products/{productId}")
    suspend fun moderateProduct(
        @Path("productId") productId: String,
        @Body body: AdminProductModerationRequestDto
    ): MessageResponseDto

    @DELETE("admin/products/{productId}")
    suspend fun deleteAdminProduct(@Path("productId") productId: String): MessageResponseDto

    @GET("admin/pending-wholesalers")
    suspend fun getPendingWholesalers(): List<UserDto>

    @PATCH("admin/verify/{userId}")
    suspend fun verifyWholesaler(@Path("userId") userId: String, @Body body: VerifyWholesalerRequestDto): MessageResponseDto

    @GET("admin/disputes")
    suspend fun getAdminDisputes(): List<AdminDisputeDto>

    @POST("admin/resolve-dispute/{orderId}")
    suspend fun resolveDispute(@Path("orderId") orderId: String, @Body body: ResolveDisputeRequestDto): MessageResponseDto

    // Buy requests & stats tracking
    @GET("requests")
    suspend fun getBuyRequests(
        @Query("city") city: String? = null,
        @Query("search") search: String? = null
    ): List<BuyRequestDto>

    @POST("requests")
    suspend fun createBuyRequest(@Body body: CreateBuyRequestDto): BuyRequestDto

    @DELETE("requests/{id}")
    suspend fun deleteBuyRequest(@Path("id") id: String): MessageResponseDto

    @POST("products/{id}/view")
    suspend fun trackProductView(@Path("id") id: String): ViewCountResponseDto

    @POST("products/{id}/whatsapp-click")
    suspend fun trackProductWhatsappClick(@Path("id") id: String): WhatsappClickResponseDto

    // Subscription activation codes (vouchers) & Premium requests
    @POST("subscriptions/redeem")
    suspend fun redeemActivationCode(@Body body: RedeemCodeRequestDto): RedeemCodeResponseDto

    @POST("subscriptions/request")
    suspend fun submitSubscriptionRequest(@Body body: CreateSubscriptionRequestDto): CreateSubscriptionRequestResponseDto

    @GET("subscriptions/my-requests")
    suspend fun getMySubscriptionRequests(): MySubscriptionRequestsResponseDto

    @POST("admin/codes/generate")
    suspend fun generateActivationCode(@Body body: GenerateCodeRequestDto): GenerateCodeResponseDto

    @GET("admin/codes")
    suspend fun getActivationCodes(): List<ActivationCodeDto>

    @DELETE("admin/codes/{id}")
    suspend fun deleteActivationCode(@Path("id") id: String): MessageResponseDto

    // Vendor reviews (1-5 stars)
    @GET("vendors/{id}/reviews")
    suspend fun getVendorReviews(@Path("id") vendorId: String): VendorReviewsResponseDto

    @POST("vendors/{id}/reviews")
    suspend fun submitVendorReview(
        @Path("id") vendorId: String,
        @Body body: SubmitReviewRequestDto
    ): SubmitReviewResponseDto

    // Global announcement banner
    @GET("announcements/active")
    suspend fun getActiveAnnouncement(): ActiveAnnouncementResponseDto
}

object ApiClientFactory {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun create(baseUrl: String, tokenProvider: () -> String?): FasoGrosApiService {
        val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"

        val authInterceptor = Interceptor { chain ->
            val token = tokenProvider()
            val req = if (!token.isNullOrBlank()) {
                chain.request().newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            } else {
                chain.request()
            }
            chain.proceed(req)
        }

        // 1 nouvelle tentative automatique (1 retry) pour absorber le réveil à froid du serveur
        val coldStartRetryInterceptor = Interceptor { chain ->
            val request = chain.request()
            var lastException: java.io.IOException? = null
            for (attempt in 0..1) {
                try {
                    val response = chain.proceed(request)
                    if (attempt == 0 && response.code in listOf(502, 503, 504)) {
                        response.close()
                        try {
                            Thread.sleep(1500L)
                        } catch (_: InterruptedException) {
                            Thread.currentThread().interrupt()
                        }
                        continue
                    }
                    return@Interceptor response
                } catch (e: java.io.IOException) {
                    lastException = e
                    if (attempt == 0) {
                        try {
                            Thread.sleep(1500L)
                        } catch (_: InterruptedException) {
                            Thread.currentThread().interrupt()
                        }
                    }
                }
            }
            throw lastException ?: java.io.IOException("Connexion indisponible")
        }

        val clientBuilder = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(coldStartRetryInterceptor)
            .connectTimeout(65, TimeUnit.SECONDS)
            .readTimeout(65, TimeUnit.SECONDS)
            .writeTimeout(65, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            clientBuilder.addInterceptor(logging)
        }

        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(clientBuilder.build())
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(FasoGrosApiService::class.java)
    }
}
