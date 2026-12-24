package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_users")
data class UserEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val phone: String,
    val city: String,
    val role: String, // "individual" | "merchant" | "wholesaler" | "super_admin"
    val isVerified: Boolean = false,
    val isPremium: Boolean = false,
    val premiumUntil: String? = null,
    val isSuperAdmin: Boolean = false,
    val subscriptionTier: String = "free",
    val subscriptionStatus: String = "trial", // "trial" | "active" | "expired"
    val subscriptionPlan: String = "trial",   // "trial" | "1 Mois" | "3 Mois" | "6 Mois" | "1 An" | "free"
    val subscriptionExpiresAt: String? = null,
    val daysRemaining: Int = 0,
    val expiringSoon: Boolean = false,
    val rfqCredits: Int = 0,
    val walletBalance: Int = 0
) {
    val effectivePremiumExpiry: String?
        get() = premiumUntil?.takeIf { it.isNotBlank() } ?: subscriptionExpiresAt?.takeIf { it.isNotBlank() }

    val hasActivePremium: Boolean
        get() {
            if (isSuperAdmin) return true
            val isSeller = role == "merchant" || role == "wholesaler"
            val flagged = isPremium || (isSeller && subscriptionStatus == "active")
            if (!flagged) return false
            val exp = effectivePremiumExpiry ?: return false
            return com.example.data.daysRemainingFromIso(exp) > 0
        }
}

@Entity(tableName = "cached_products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val sellerId: String,
    val sellerName: String,
    val sellerPhone: String,
    val whatsappPhone: String = "",
    val sellerCity: String,
    val sellerRole: String,
    val sellerVerified: Boolean,
    val sellerIsPremium: Boolean = false,
    val title: String,
    val category: String,
    val description: String,
    val imageUrl: String,
    val unitPrice: Int,
    val wholesalePrice: Int?,
    val originalPrice: Int? = null,
    val cashOnDelivery: Boolean = true,
    val moq: Int,
    val stockQty: Int,
    val isBoosted: Boolean,
    val viewsCount: Int = 0,
    val whatsappClicks: Int = 0,
    val sellerAvgRating: Double = 0.0,
    val sellerReviewCount: Int = 0,
    val isActive: Boolean
)

@Entity(tableName = "cached_cart_items")
data class CartItemEntity(
    @PrimaryKey val productId: String,
    val quantity: Int,
    val title: String,
    val imageUrl: String,
    val unitPrice: Int,
    val wholesalePrice: Int?,
    val moq: Int,
    val stockQty: Int,
    val sellerRole: String,
    val sellerName: String,
    val sellerCity: String,
    val sellerPhone: String = "",
    val whatsappPhone: String = ""
)

@Entity(tableName = "cached_group_orders")
data class GroupOrderEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val productTitle: String,
    val productImage: String,
    val unitPrice: Int,
    val wholesalePrice: Int,
    val sellerName: String,
    val sellerCity: String,
    val creatorName: String,
    val targetQty: Int,
    val currentQty: Int,
    val status: String,
    val expiresAt: String
)

@Entity(tableName = "cached_orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val buyerId: String,
    val buyerName: String,
    val buyerPhone: String = "",
    val sellerId: String,
    val sellerName: String,
    val sellerPhone: String = "",
    val whatsappPhone: String = "",
    val productId: String,
    val productTitle: String,
    val productImage: String,
    val groupOrderId: String?,
    val quantity: Int,
    val totalAmount: Int,
    val commissionAmount: Int,
    val paymentReference: String,
    val escrowStatus: String,
    val deliveryCode: String,
    val shippingCompany: String?,
    val trackingReceiptUrl: String?,
    val createdAt: String
)

@Entity(tableName = "cached_rfq_requests")
data class RfqRequestEntity(
    @PrimaryKey val id: String,
    val buyerId: String,
    val buyerName: String,
    val buyerPhone: String,
    val title: String,
    val desiredQty: Int,
    val targetCity: String,
    val status: String,
    val createdAt: String
)

@Entity(tableName = "cached_rfq_offers")
data class RfqOfferEntity(
    @PrimaryKey val id: String,
    val rfqId: String,
    val wholesalerId: String,
    val wholesalerName: String,
    val wholesalerVerified: Boolean,
    val proposedPrice: Int,
    val deliveryDelay: String,
    val isUnlocked: Boolean
)

@Entity(tableName = "cached_buy_requests")
data class BuyRequestEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val userName: String,
    val userPhone: String,
    val title: String,
    val quantity: Int,
    val city: String,
    val maxBudget: Int?,
    val createdAt: String
)

@Entity(tableName = "favorite_products")
data class FavoriteProductEntity(
    @PrimaryKey val productId: String,
    val savedAt: Long = System.currentTimeMillis()
)
