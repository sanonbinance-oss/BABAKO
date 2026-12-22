package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        ProductEntity::class,
        CartItemEntity::class,
        GroupOrderEntity::class,
        OrderEntity::class,
        RfqRequestEntity::class,
        RfqOfferEntity::class,
        BuyRequestEntity::class,
        FavoriteProductEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class FasoGrosDatabase : RoomDatabase() {
    abstract fun dao(): FasoGrosDao

    companion object {
        @Volatile
        private var INSTANCE: FasoGrosDatabase? = null

        fun getInstance(context: Context): FasoGrosDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FasoGrosDatabase::class.java,
                    "fasogros_prod_cache.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
