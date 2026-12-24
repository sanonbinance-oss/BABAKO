package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface FasoGrosDao {
    // Profile cache
    @Query("SELECT * FROM cached_users LIMIT 1")
    fun observeCurrentUser(): Flow<UserEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUser(user: UserEntity)

    @Query("DELETE FROM cached_users")
    suspend fun clearUsers()

    // Products cache
    @Query("SELECT * FROM cached_products ORDER BY isBoosted DESC, title ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(items: List<ProductEntity>)

    @Query("DELETE FROM cached_products")
    suspend fun clearProducts()

    @Transaction
    suspend fun replaceProducts(items: List<ProductEntity>) {
        clearProducts()
        insertProducts(items)
    }

    // Cart cache
    @Query("SELECT * FROM cached_cart_items")
    fun observeCartItems(): Flow<List<CartItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCartItems(items: List<CartItemEntity>)

    @Query("DELETE FROM cached_cart_items")
    suspend fun clearCart()

    @Transaction
    suspend fun replaceCart(items: List<CartItemEntity>) {
        clearCart()
        insertCartItems(items)
    }

    // Group orders cache
    @Query("SELECT * FROM cached_group_orders ORDER BY (CASE WHEN status = 'open' THEN 0 ELSE 1 END), expiresAt ASC")
    fun observeGroupOrders(): Flow<List<GroupOrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroupOrders(items: List<GroupOrderEntity>)

    @Query("DELETE FROM cached_group_orders")
    suspend fun clearGroupOrders()

    @Transaction
    suspend fun replaceGroupOrders(items: List<GroupOrderEntity>) {
        clearGroupOrders()
        insertGroupOrders(items)
    }

    // Orders cache
    @Query("SELECT * FROM cached_orders ORDER BY createdAt DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrders(items: List<OrderEntity>)

    @Query("DELETE FROM cached_orders")
    suspend fun clearOrders()

    @Transaction
    suspend fun replaceOrders(items: List<OrderEntity>) {
        clearOrders()
        insertOrders(items)
    }

    // RFQ cache
    @Query("SELECT * FROM cached_rfq_requests ORDER BY createdAt DESC")
    fun observeRfqRequests(): Flow<List<RfqRequestEntity>>

    @Query("SELECT * FROM cached_rfq_offers")
    fun observeRfqOffers(): Flow<List<RfqOfferEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRfqRequests(items: List<RfqRequestEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRfqOffers(items: List<RfqOfferEntity>)

    @Query("DELETE FROM cached_rfq_requests")
    suspend fun clearRfqRequests()

    @Query("DELETE FROM cached_rfq_offers")
    suspend fun clearRfqOffers()

    @Transaction
    suspend fun replaceRfqs(requests: List<RfqRequestEntity>, offers: List<RfqOfferEntity>) {
        clearRfqOffers()
        clearRfqRequests()
        insertRfqRequests(requests)
        insertRfqOffers(offers)
    }

    // Buy requests cache
    @Query("SELECT * FROM cached_buy_requests ORDER BY createdAt DESC")
    fun observeBuyRequests(): Flow<List<BuyRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBuyRequests(items: List<BuyRequestEntity>)

    @Query("DELETE FROM cached_buy_requests")
    suspend fun clearBuyRequests()

    @Transaction
    suspend fun replaceBuyRequests(items: List<BuyRequestEntity>) {
        clearBuyRequests()
        insertBuyRequests(items)
    }

    // Favorites (kept locally across restarts)
    @Query("SELECT productId FROM favorite_products ORDER BY savedAt DESC")
    fun observeFavoriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(item: FavoriteProductEntity)

    @Query("DELETE FROM favorite_products WHERE productId = :productId")
    suspend fun removeFavorite(productId: String)

    // Local instant stat increments
    @Query("UPDATE cached_products SET viewsCount = viewsCount + 1 WHERE id = :productId")
    suspend fun incrementLocalProductViews(productId: String)

    @Query("UPDATE cached_products SET whatsappClicks = whatsappClicks + 1 WHERE id = :productId")
    suspend fun incrementLocalProductWhatsappClicks(productId: String)

    @Transaction
    suspend fun clearSessionCache() {
        clearUsers()
        clearCart()
        clearOrders()
        clearRfqOffers()
        clearRfqRequests()
    }
}
