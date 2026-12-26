package com.babako.admin.data

import com.squareup.moshi.Json
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

data class LoginRequestDto(
    @param:Json(name = "phone") val phone: String,
    @param:Json(name = "password") val password: String,
)

data class AdminExistsResponseDto(
    @param:Json(name = "exists") val exists: Boolean = true,
)

data class RegisterFirstAdminRequestDto(
    @param:Json(name = "name") val name: String,
    @param:Json(name = "phone") val phone: String,
    @param:Json(name = "password") val password: String,
)

data class AddAdminRequestDto(
    @param:Json(name = "name") val name: String,
    @param:Json(name = "phone") val phone: String,
    @param:Json(name = "password") val password: String,
    @param:Json(name = "current_password") val currentPassword: String,
)

data class AdminAccountDto(
    @param:Json(name = "id") val id: String = "",
    @param:Json(name = "name") val name: String = "",
    @param:Json(name = "phone") val phone: String = "",
)

data class AdminAuthResponseDto(
    @param:Json(name = "token") val token: String = "",
    @param:Json(name = "admin") val admin: AdminAccountDto? = null,
    @param:Json(name = "user") val user: AdminAuthUserDto = AdminAuthUserDto(),
    @param:Json(name = "message") val message: String? = null,
)

data class AdminAuthUserDto(
    @param:Json(name = "id") val id: String = "",
    @param:Json(name = "full_name") val fullName: String = "",
    @param:Json(name = "phone") val phone: String = "",
    @param:Json(name = "city") val city: String = "",
    @param:Json(name = "role") val role: String = "",
    @param:Json(name = "is_super_admin") val isSuperAdmin: Boolean = false,
)

data class LoginResponseDto(
    @param:Json(name = "token") val token: String = "",
    @param:Json(name = "user") val user: AdminAuthUserDto = AdminAuthUserDto(),
)

data class ExpiringUserDto(
    @param:Json(name = "id") val id: String = "",
    @param:Json(name = "full_name") val fullName: String = "",
    @param:Json(name = "phone") val phone: String = "",
    @param:Json(name = "city") val city: String = "",
    @param:Json(name = "subscription_plan") val subscriptionPlan: String = "",
    @param:Json(name = "days_remaining") val daysRemaining: Int = 0,
)

data class TopSellerDto(
    @param:Json(name = "seller_id") val sellerId: String = "",
    @param:Json(name = "seller_name") val sellerName: String = "",
    @param:Json(name = "seller_phone") val sellerPhone: String = "",
    @param:Json(name = "city") val city: String = "",
    @param:Json(name = "products_count") val productsCount: Int = 0,
    @param:Json(name = "total_views") val totalViews: Int = 0,
    @param:Json(name = "total_whatsapp_clicks") val totalWhatsappClicks: Int = 0,
)

data class CategoryStatDto(
    @param:Json(name = "category") val category: String = "",
    @param:Json(name = "products_count") val productsCount: Int = 0,
    @param:Json(name = "total_views") val totalViews: Int = 0,
    @param:Json(name = "total_whatsapp_clicks") val totalWhatsappClicks: Int = 0,
)

data class AdminStatsDto(
    @param:Json(name = "total_revenue_fcfa") val totalRevenueFcfa: Long = 0L,
    @param:Json(name = "estimated_revenue_fcfa") val estimatedRevenueFcfa: Long = 0L,
    @param:Json(name = "validated_premium_revenue_fcfa") val validatedPremiumRevenueFcfa: Long = 0L,
    @param:Json(name = "total_users") val totalUsers: Int = 0,
    @param:Json(name = "new_users_week") val newUsersWeek: Int = 0,
    @param:Json(name = "inactive_users_30d") val inactiveUsers30d: Int = 0,
    @param:Json(name = "banned_users") val bannedUsers: Int = 0,
    @param:Json(name = "active_subscriptions") val activeSubscriptions: Int = 0,
    @param:Json(name = "trial_subscriptions") val trialSubscriptions: Int = 0,
    @param:Json(name = "expired_subscriptions") val expiredSubscriptions: Int = 0,
    @param:Json(name = "active_products") val activeProducts: Int = 0,
    @param:Json(name = "out_of_stock_products") val outOfStockProducts: Int = 0,
    @param:Json(name = "no_photo_products") val noPhotoProducts: Int = 0,
    @param:Json(name = "total_views") val totalViews: Long = 0L,
    @param:Json(name = "total_whatsapp_clicks") val totalWhatsappClicks: Long = 0L,
    @param:Json(name = "total_orders") val totalOrders: Int = 0,
    @param:Json(name = "total_reviews") val totalReviews: Int = 0,
    @param:Json(name = "open_disputes") val openDisputes: Int = 0,
    @param:Json(name = "pending_subscription_requests") val pendingSubscriptionRequests: Int = 0,
    @param:Json(name = "expiring_soon_users") val expiringSoonUsers: List<ExpiringUserDto> = emptyList(),
    @param:Json(name = "top_sellers") val topSellers: List<TopSellerDto> = emptyList(),
    @param:Json(name = "category_stats") val categoryStats: List<CategoryStatDto> = emptyList(),
)

data class AdminUserDto(
    @param:Json(name = "id") val id: String = "",
    @param:Json(name = "full_name") val fullName: String = "",
    @param:Json(name = "phone") val phone: String = "",
    @param:Json(name = "city") val city: String = "",
    @param:Json(name = "role") val role: String = "",
    @param:Json(name = "is_verified") val isVerified: Boolean = false,
    @param:Json(name = "is_premium") val isPremium: Boolean = false,
    @param:Json(name = "is_active") val isActive: Boolean = true,
    @param:Json(name = "ban_reason") val banReason: String? = null,
    @param:Json(name = "last_active_at") val lastActiveAt: String? = null,
    @param:Json(name = "inactive_days") val inactiveDays: Int = 0,
    @param:Json(name = "subscription_tier") val subscriptionTier: String = "free",
    @param:Json(name = "subscription_status") val subscriptionStatus: String = "trial",
    @param:Json(name = "subscription_plan") val subscriptionPlan: String = "trial",
    @param:Json(name = "subscription_expires_at") val subscriptionExpiresAt: String? = null,
    @param:Json(name = "days_remaining") val daysRemaining: Int = 0,
    @param:Json(name = "products_count") val productsCount: Int = 0,
    @param:Json(name = "total_views") val totalViews: Int = 0,
    @param:Json(name = "total_whatsapp_clicks") val totalWhatsappClicks: Int = 0,
    @param:Json(name = "avg_rating") val avgRating: Double = 0.0,
    @param:Json(name = "review_count") val reviewCount: Int = 0,
    @param:Json(name = "created_at") val createdAt: String? = null,
)

data class AdminReviewDto(
    @param:Json(name = "id") val id: String = "",
    @param:Json(name = "vendor_id") val vendorId: String = "",
    @param:Json(name = "vendor_name") val vendorName: String = "",
    @param:Json(name = "vendor_phone") val vendorPhone: String = "",
    @param:Json(name = "reviewer_name") val reviewerName: String = "",
    @param:Json(name = "rating") val rating: Int = 5,
    @param:Json(name = "comment") val comment: String = "",
    @param:Json(name = "created_at") val createdAt: String? = null,
)

data class AdminAnnouncementDto(
    @param:Json(name = "id") val id: String = "",
    @param:Json(name = "message") val message: String = "",
    @param:Json(name = "is_active") val isActive: Boolean = false,
    @param:Json(name = "created_at") val createdAt: String? = null,
)

data class CreateAnnouncementRequestDto(
    @param:Json(name = "message") val message: String,
)

data class CreateAnnouncementResponseDto(
    @param:Json(name = "message") val message: String = "",
    @param:Json(name = "announcement") val announcement: AdminAnnouncementDto? = null,
)

data class UpdateSubscriptionRequestDto(
    @param:Json(name = "action") val action: String,
)

data class MessageResponseDto(
    @param:Json(name = "message") val message: String = "",
)

data class ActivationCodeDto(
    @param:Json(name = "id") val id: String = "",
    @param:Json(name = "code") val code: String = "",
    @param:Json(name = "plan_name") val planName: String = "",
    @param:Json(name = "duration_days") val durationDays: Int = 30,
    @param:Json(name = "is_used") val isUsed: Boolean = false,
    @param:Json(name = "used_by_user_id") val usedByUserId: String? = null,
    @param:Json(name = "used_by_phone") val usedByPhone: String? = null,
    @param:Json(name = "used_by_name") val usedByName: String? = null,
    @param:Json(name = "used_at") val usedAt: String? = null,
    @param:Json(name = "created_at") val createdAt: String? = null,
)

data class GenerateCodeRequestDto(
    @param:Json(name = "plan_name") val planName: String,
    @param:Json(name = "duration_days") val durationDays: Int,
)

data class GenerateCodeResponseDto(
    @param:Json(name = "message") val message: String = "",
    @param:Json(name = "code") val code: ActivationCodeDto = ActivationCodeDto(),
)

data class AdminProductDto(
    @param:Json(name = "id") val id: String = "",
    @param:Json(name = "title") val title: String = "",
    @param:Json(name = "price_unit") val priceUnit: Long = 0L,
    @param:Json(name = "stock_qty") val stockQty: Int = 0,
    @param:Json(name = "city") val city: String = "",
    @param:Json(name = "category") val category: String = "",
    @param:Json(name = "is_active") val isActive: Boolean = true,
    @param:Json(name = "has_image") val hasImage: Boolean = true,
    @param:Json(name = "image_url") val imageUrl: String = "",
    @param:Json(name = "views_count") val viewsCount: Int = 0,
    @param:Json(name = "whatsapp_clicks") val whatsappClicks: Int = 0,
    @param:Json(name = "seller_name") val sellerName: String = "",
    @param:Json(name = "seller_phone") val sellerPhone: String = "",
    @param:Json(name = "seller_verified") val sellerVerified: Boolean = false,
    @param:Json(name = "created_at") val createdAt: String? = null,
)

data class UpdateUserStatusRequestDto(
    @param:Json(name = "is_active") val isActive: Boolean,
    @param:Json(name = "ban_reason") val banReason: String = "",
)

data class AdminLogDto(
    @param:Json(name = "id") val id: String = "",
    @param:Json(name = "action") val action: String = "",
    @param:Json(name = "target_type") val targetType: String = "",
    @param:Json(name = "target_id") val targetId: String = "",
    @param:Json(name = "details") val details: String = "",
    @param:Json(name = "created_at") val createdAt: String? = null,
)

data class ModerateProductRequestDto(
    @param:Json(name = "is_active") val isActive: Boolean,
)

data class SasPayTransactionDto(
    @param:Json(name = "reference") val reference: String,
    @param:Json(name = "user_name") val userName: String? = null,
    @param:Json(name = "user_phone") val userPhone: String? = null,
    @param:Json(name = "plan_name") val planName: String? = null,
    @param:Json(name = "amount_fcfa") val amountFcfa: Int = 0,
    @param:Json(name = "status") val status: String = "pending",
    @param:Json(name = "created_at") val createdAt: String? = null,
    @param:Json(name = "paid_at") val paidAt: String? = null,
)

data class SasPayTransactionsResponseDto(
    @param:Json(name = "transactions") val transactions: List<SasPayTransactionDto> = emptyList(),
)

data class AdminSubscriptionRequestDto(
    @param:Json(name = "id") val id: String = "",
    @param:Json(name = "user_id") val userId: String = "",
    @param:Json(name = "user_name") val userName: String = "",
    @param:Json(name = "user_phone") val userPhone: String = "",
    @param:Json(name = "plan_code") val planCode: String = "",
    @param:Json(name = "plan_name") val planName: String = "",
    @param:Json(name = "amount_fcfa") val amountFcfa: Int = 0,
    @param:Json(name = "payment_method") val paymentMethod: String = "",
    @param:Json(name = "payment_reference") val paymentReference: String = "",
    @param:Json(name = "status") val status: String = "pending",
    @param:Json(name = "created_at") val createdAt: String? = null,
    @param:Json(name = "reviewed_at") val reviewedAt: String? = null,
)

data class AdminSubscriptionRequestsResponseDto(
    @param:Json(name = "pending_count") val pendingCount: Int = 0,
    @param:Json(name = "requests") val requests: List<AdminSubscriptionRequestDto> = emptyList(),
)

data class ReviewSubscriptionRequestResponseDto(
    @param:Json(name = "message") val message: String = "",
    @param:Json(name = "request") val request: AdminSubscriptionRequestDto? = null,
    @param:Json(name = "expires_at") val expiresAt: String? = null,
)

interface AdminApi {
    @GET("admin/exists")
    suspend fun checkAdminExists(): AdminExistsResponseDto

    @POST("admin/register-first")
    suspend fun registerFirstAdmin(@Body body: RegisterFirstAdminRequestDto): AdminAuthResponseDto

    @POST("admin/login")
    suspend fun login(@Body body: LoginRequestDto): AdminAuthResponseDto

    @POST("admin/add-admin")
    suspend fun addAdmin(@Body body: AddAdminRequestDto): MessageResponseDto

    @GET("admin/stats")
    suspend fun getStats(): AdminStatsDto

    @GET("admin/users")
    suspend fun getUsers(): List<AdminUserDto>

    @PATCH("admin/users/{userId}/subscription")
    suspend fun updateUserSubscription(
        @Path("userId") userId: String,
        @Body body: UpdateSubscriptionRequestDto,
    ): MessageResponseDto

    @POST("admin/codes/generate")
    suspend fun generateCode(@Body body: GenerateCodeRequestDto): GenerateCodeResponseDto

    @GET("admin/codes")
    suspend fun getCodes(): List<ActivationCodeDto>

    @DELETE("admin/codes/{id}")
    suspend fun deleteCode(@Path("id") id: String): MessageResponseDto

    @GET("admin/products")
    suspend fun getProducts(): List<AdminProductDto>

    @PATCH("admin/products/{productId}")
    suspend fun moderateProduct(
        @Path("productId") productId: String,
        @Body body: ModerateProductRequestDto,
    ): MessageResponseDto

    @DELETE("admin/products/{productId}")
    suspend fun deleteProduct(@Path("productId") productId: String): MessageResponseDto

    @GET("admin/reviews")
    suspend fun getReviews(): List<AdminReviewDto>

    @DELETE("admin/reviews/{reviewId}")
    suspend fun deleteReview(@Path("reviewId") reviewId: String): MessageResponseDto

    @GET("admin/announcements")
    suspend fun getAnnouncements(): List<AdminAnnouncementDto>

    @POST("admin/announcements")
    suspend fun createAnnouncement(@Body body: CreateAnnouncementRequestDto): CreateAnnouncementResponseDto

    @DELETE("admin/announcements/{id}")
    suspend fun deleteAnnouncement(@Path("id") id: String): MessageResponseDto

    @GET("admin/transactions/saspay")
    suspend fun getSasPayTransactions(): SasPayTransactionsResponseDto

    @GET("admin/subscriptions/requests")
    suspend fun getSubscriptionRequests(): AdminSubscriptionRequestsResponseDto

    @PUT("admin/subscriptions/requests/{id}/approve")
    suspend fun approveSubscriptionRequest(@Path("id") id: String): ReviewSubscriptionRequestResponseDto

    @PUT("admin/subscriptions/requests/{id}/reject")
    suspend fun rejectSubscriptionRequest(@Path("id") id: String): ReviewSubscriptionRequestResponseDto

    @PUT("admin/users/{id}/status")
    suspend fun updateUserStatus(
        @Path("id") userId: String,
        @Body body: UpdateUserStatusRequestDto,
    ): MessageResponseDto

    @DELETE("admin/users/{id}")
    suspend fun deleteUser(@Path("id") userId: String): MessageResponseDto

    @GET("admin/logs")
    suspend fun getLogs(): List<AdminLogDto>
}
