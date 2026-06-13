package com.nicaruta.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "shipments")
data class Shipment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val senderName: String,
    val recipientName: String,
    val originAddress: String,
    val destinationAddress: String,
    val packageName: String,
    val status: String, // "CREATED_PAID", "ASSIGNED", "IN_TRANSIT", "DELIVERED"
    val carrierId: Int? = null,
    val carrierName: String? = null,
    val priceCordobas: Double,
    val paymentStatus: String, // "PENDING", "AUTHORIZED_PAGADITO", "RELEASED"
    val paymentTransactionId: String?,
    val createdAt: Long = System.currentTimeMillis(),
    val latitude: Double,
    val longitude: Double,
    val isSyncedOffline: Boolean = true, // simulated sync status
    val verificationCode: String, // QR string e.g. "NR-981-MGA"
    val signatureBase64: String? = null // receiver sign
)

@Entity(tableName = "carriers")
data class Carrier(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val department: String,
    val plate: String,
    val isKycVerified: Boolean,
    val rating: Float,
    val totalDeliveries: Int
)

@Entity(tableName = "payment_transactions")
data class PaymentTransaction(
    @PrimaryKey val transactionId: String,
    val shipmentId: String,
    val amount: Double,
    val currency: String = "NIO",
    val status: String, // "PENDING", "AUTHORIZED_PAGADITO", "RELEASED", "FAILED"
    val customerEmail: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface PaymentTransactionDao {
    @Query("SELECT * FROM payment_transactions ORDER BY createdAt DESC")
    fun getAllTransactions(): Flow<List<PaymentTransaction>>

    @Query("SELECT * FROM payment_transactions WHERE transactionId = :transactionId LIMIT 1")
    suspend fun getTransactionById(transactionId: String): PaymentTransaction?

    @Query("SELECT * FROM payment_transactions WHERE shipmentId = :shipmentId LIMIT 1")
    suspend fun getTransactionByShipmentId(shipmentId: String): PaymentTransaction?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: PaymentTransaction)
}

@Dao
interface ShipmentDao {
    @Query("SELECT * FROM shipments ORDER BY createdAt DESC")
    fun getAllShipments(): Flow<List<Shipment>>

    @Query("SELECT * FROM shipments WHERE id = :id LIMIT 1")
    suspend fun getShipmentById(id: Int): Shipment?

    @Query("SELECT * FROM shipments WHERE carrierId = :carrierId")
    fun getShipmentsForCarrier(carrierId: Int): Flow<List<Shipment>>

    @Query("SELECT * FROM shipments WHERE isSyncedOffline = 0")
    fun getUnsyncedShipmentsFlow(): Flow<List<Shipment>>

    @Query("SELECT * FROM shipments WHERE isSyncedOffline = 0")
    suspend fun getUnsyncedShipments(): List<Shipment>

    @Query("UPDATE shipments SET isSyncedOffline = 1 WHERE id = :id")
    suspend fun markAsSynced(id: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShipment(shipment: Shipment): Long

    @Update
    suspend fun updateShipment(shipment: Shipment)

    @Query("DELETE FROM shipments")
    suspend fun clearAll()
}

@Dao
interface CarrierDao {
    @Query("SELECT * FROM carriers")
    fun getAllCarriers(): Flow<List<Carrier>>

    @Query("SELECT * FROM carriers WHERE id = :id LIMIT 1")
    suspend fun getCarrierById(id: Int): Carrier?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCarrier(carrier: Carrier)

    @Update
    suspend fun updateCarrier(carrier: Carrier)

    @Query("DELETE FROM carriers")
    suspend fun clearAll()
}

@Database(entities = [Shipment::class, Carrier::class, PaymentTransaction::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shipmentDao(): ShipmentDao
    abstract fun carrierDao(): CarrierDao
    abstract fun paymentTransactionDao(): PaymentTransactionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: android.content.Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nicaruta_db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
