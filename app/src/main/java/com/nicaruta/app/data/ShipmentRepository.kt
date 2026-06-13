package com.nicaruta.app.data

import com.nicaruta.app.core.data.BaseRepository
import com.nicaruta.app.core.data.FirebaseEmulator
import com.nicaruta.app.core.data.FirestoreShipment
import com.nicaruta.app.core.data.FirestoreTransaction
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShipmentRepository @Inject constructor(
    private val database: AppDatabase,
    val firebaseEmulator: FirebaseEmulator,
    private val validationService: com.nicaruta.app.core.validation.TransactionValidationService = com.nicaruta.app.core.validation.TransactionValidationService(),
    private val errorInterceptor: com.nicaruta.app.core.exception.RepositoryErrorInterceptor = com.nicaruta.app.core.exception.RepositoryErrorInterceptor()
) : BaseRepository<Shipment> {
    private val shipmentDao = database.shipmentDao()
    private val carrierDao = database.carrierDao()

    val allShipments: Flow<List<Shipment>> = shipmentDao.getAllShipments()
    val allCarriers: Flow<List<Carrier>> = carrierDao.getAllCarriers()
    val allTransactions: Flow<List<PaymentTransaction>> = database.paymentTransactionDao().getAllTransactions()

    override fun getLocalDataFlow(): Flow<List<Shipment>> {
        return allShipments
    }

    override fun getRemoteDataFlow(): Flow<List<Shipment>> = flow {
        emit(firebaseEmulator.getRemoteShipments().map { fs ->
            Shipment(
                id = fs.shipmentId.toIntOrNull() ?: 0,
                senderName = "Remitente Remoto",
                recipientName = "Destinatario Remoto",
                originAddress = fs.originAddress,
                destinationAddress = fs.destinationAddress,
                packageName = fs.packageName,
                status = fs.status,
                carrierId = fs.carrierId?.toIntOrNull(),
                carrierName = fs.carrierName,
                priceCordobas = fs.priceCordobas,
                paymentStatus = if (fs.status == "CREATED_PAID") "AUTHORIZED_PAGADITO" else "RELEASED",
                paymentTransactionId = fs.paymentTransactionId,
                createdAt = fs.createdAt,
                latitude = fs.currentLat,
                longitude = fs.currentLng,
                isSyncedOffline = true,
                verificationCode = fs.verificationCode,
                signatureBase64 = fs.signatureBase64
            )
        })
    }

    override fun getSingleSourceOfTruthFlow(): Flow<List<Shipment>> {
        // Room serves as our Single Source of Truth
        return allShipments
    }

    override suspend fun synchronize(): Result<Unit> {
        return try {
            val unsynced = shipmentDao.getUnsyncedShipments()
            if (unsynced.isNotEmpty()) {
                for (shipment in unsynced) {
                    val success = uploadToFirestore(shipment)
                    if (success) {
                        shipmentDao.markAsSynced(shipment.id)
                    }
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    fun getShipmentsForCarrier(carrierId: Int): Flow<List<Shipment>> {
        return shipmentDao.getShipmentsForCarrier(carrierId)
    }

    /**
     * Retrieves the real-time location stream directly from Firestore emulator
     */
    fun getFirestoreLocationFlow(shipmentId: Int): Flow<Pair<Double, Double>?> {
        return firebaseEmulator.observeRemoteShipmentLocation(shipmentId.toString())
    }

    suspend fun createShipment(shipment: Shipment): Long = errorInterceptor.runCatchingMapped {
        val rowId = shipmentDao.insertShipment(shipment)
        val insertedShipment = shipment.copy(id = rowId.toInt())
        
        // Securely cache payment transaction locally offline-first in Room
        if (insertedShipment.paymentTransactionId != null) {
            database.paymentTransactionDao().insertTransaction(
                PaymentTransaction(
                    transactionId = insertedShipment.paymentTransactionId,
                    shipmentId = rowId.toString(),
                    amount = insertedShipment.priceCordobas,
                    status = insertedShipment.paymentStatus,
                    customerEmail = "carboo1213@gmail.com"
                )
            )
        }
        
        // Single Source of Truth: Attempt remote upload if online immediately
        if (insertedShipment.isSyncedOffline) {
            val success = uploadToFirestore(insertedShipment)
            if (!success) {
                // Mark unsynced locally if remote upload failed
                shipmentDao.updateShipment(insertedShipment.copy(isSyncedOffline = false))
            }
        }
        rowId
    }

    suspend fun updateShipment(shipment: Shipment): Unit = errorInterceptor.runCatchingMapped {
        shipmentDao.updateShipment(shipment)
        
        // Securely cache/update payment transaction locally offline-first in Room
        if (shipment.paymentTransactionId != null) {
            database.paymentTransactionDao().insertTransaction(
                PaymentTransaction(
                    transactionId = shipment.paymentTransactionId,
                    shipmentId = shipment.id.toString(),
                    amount = shipment.priceCordobas,
                    status = shipment.paymentStatus,
                    customerEmail = "carboo1213@gmail.com"
                )
            )
        }
        
        // Single Source of Truth: Attempt remote sync if online
        if (shipment.isSyncedOffline) {
            val success = uploadToFirestore(shipment)
            if (!success) {
                shipmentDao.updateShipment(shipment.copy(isSyncedOffline = false))
            }
        }
    }

    suspend fun approveKyc(carrier: Carrier): Unit = errorInterceptor.runCatchingMapped {
        carrierDao.updateCarrier(carrier.copy(isKycVerified = true))
    }

    suspend fun insertCarrier(carrier: Carrier): Unit = errorInterceptor.runCatchingMapped {
        carrierDao.insertCarrier(carrier)
    }

    /**
     * Helper to perform mapping and save to the Firestore emulator
     */
    private suspend fun uploadToFirestore(shipment: Shipment): Boolean {
        // Run validation engine prior to sync
        val carrierId = shipment.carrierId
        val carrier = if (carrierId != null) carrierDao.getCarrierById(carrierId) else null
        validationService.validateShipmentForSync(shipment, carrier)

        val firestoreShipment = FirestoreShipment(
            shipmentId = shipment.id.toString(),
            senderId = "user_client_id_simulated", // Mapped authentication context
            carrierId = shipment.carrierId?.toString(),
            carrierName = shipment.carrierName,
            packageName = shipment.packageName,
            priceCordobas = shipment.priceCordobas,
            status = shipment.status,
            verificationCode = shipment.verificationCode,
            signatureBase64 = shipment.signatureBase64,
            originAddress = shipment.originAddress,
            originLat = shipment.latitude,
            originLng = shipment.longitude,
            destinationAddress = shipment.destinationAddress,
            destinationLat = shipment.latitude + 0.12, // simple simulated coordinates offset
            destinationLng = shipment.longitude - 0.15,
            currentLat = shipment.latitude,
            currentLng = shipment.longitude,
            paymentTransactionId = shipment.paymentTransactionId ?: "TX-${shipment.id}",
            isSyncedOffline = true,
            createdAt = shipment.createdAt
        )
        
        // Enforce transaction upload as well to reflect atomic rule requirements
        if (shipment.paymentTransactionId != null) {
            firebaseEmulator.saveTransaction(
                FirestoreTransaction(
                    transactionId = shipment.paymentTransactionId,
                    shipmentId = shipment.id.toString(),
                    amount = shipment.priceCordobas,
                    status = if (shipment.status == "DELIVERED" || shipment.paymentStatus == "RELEASED") "RELEASED" else "AUTHORIZED_PAGADITO",
                    customerEmail = "carboo1213@gmail.com"
                )
            )
        }

        return firebaseEmulator.saveShipment(firestoreShipment)
    }

    // Sincroniza los pedidos locales marcados como offline-mode (SOT Architecture)
    fun syncOfflineData(): Flow<SyncState> = flow {
        emit(SyncState.Syncing)
        try {
            // SOT: Read local Room database as current source of truth using query
            val unsynced = shipmentDao.getUnsyncedShipments()
            
            if (unsynced.isNotEmpty()) {
                for (shipment in unsynced) {
                    // Try uploading each unsynced element to Firestore
                    val success = uploadToFirestore(shipment)
                    if (success) {
                        // Mark local DB as successfully synced
                        shipmentDao.markAsSynced(shipment.id)
                    }
                }
                delay(800) // add a small aesthetic completion pause
            } else {
                delay(500)
            }
            emit(SyncState.Idle)
        } catch (e: Exception) {
            emit(SyncState.Error(e.localizedMessage ?: "Error de red móvil (Claro/Tigo) rural"))
        }
    }

    suspend fun populateInitialDataIfEmpty() {
        val currentCarriers = allCarriers.first()
        if (currentCarriers.isEmpty()) {
            carrierDao.insertCarrier(
                Carrier(
                    name = "Juan Carlos Blandón",
                    department = "Estelí",
                    plate = "ES 28192",
                    isKycVerified = true,
                    rating = 4.8f,
                    totalDeliveries = 142
                )
            )
            carrierDao.insertCarrier(
                Carrier(
                    name = "Marcos Sevilla",
                    department = "Managua",
                    plate = "M 31920",
                    isKycVerified = false,
                    rating = 0.0f,
                    totalDeliveries = 0
                )
            )
            carrierDao.insertCarrier(
                Carrier(
                    name = "Ana Patricia Rizo",
                    department = "Matagalpa",
                    plate = "MT 11094",
                    isKycVerified = true,
                    rating = 4.9f,
                    totalDeliveries = 310
                )
            )
        }

        val currentShipments = allShipments.first()
        if (currentShipments.isEmpty()) {
            shipmentDao.insertShipment(
                Shipment(
                    senderName = "Artesanías El Coyotepe",
                    recipientName = "Tienda Masaya Souvenirs",
                    originAddress = "Masaya (Mercado de Artesanías)",
                    destinationAddress = "Granada (Calle La Calzada)",
                    packageName = "Caja de Hamacas y Cerámicas",
                    status = "DELIVERED",
                    carrierId = 1,
                    carrierName = "Juan Carlos Blandón",
                    priceCordobas = 350.0,
                    paymentStatus = "RELEASED",
                    paymentTransactionId = "PAG-77192-MGA",
                    latitude = 11.9301,
                    longitude = -85.9555,
                    isSyncedOffline = true,
                    verificationCode = "NR-102-GRN",
                    signatureBase64 = "Firma: Recibido Conforme - Sevilla"
                )
            )
            
            shipmentDao.insertShipment(
                Shipment(
                    senderName = "Distribuidora El Jícaro",
                    recipientName = "Ferretería El Tornillo",
                    originAddress = "Managua (Pista Suburbana)",
                    destinationAddress = "Rivas (Centro)",
                    packageName = "Repuestos de Motocicletas",
                    status = "IN_TRANSIT",
                    carrierId = 1,
                    carrierName = "Juan Carlos Blandón",
                    priceCordobas = 820.0,
                    paymentStatus = "AUTHORIZED_PAGADITO",
                    paymentTransactionId = "PAG-92102-MGA",
                    latitude = 11.7500,
                    longitude = -86.1200,
                    isSyncedOffline = true,
                    verificationCode = "NR-409-RVS"
                )
            )

            shipmentDao.insertShipment(
                Shipment(
                    senderName = "Cooperativa Hortícola Sajonia",
                    recipientName = "Supermercado La Colonia",
                    originAddress = "Jinotega (Valle de la Laguna)",
                    destinationAddress = "Managua (Rotonda Las Flores)",
                    packageName = "3 Quintales de Café molido y Hortalizas",
                    status = "CREATED_PAID",
                    carrierId = null,
                    carrierName = null,
                    priceCordobas = 1200.0,
                    paymentStatus = "AUTHORIZED_PAGADITO",
                    paymentTransactionId = "PAG-11029-MGA",
                    latitude = 13.0911,
                    longitude = -86.0022,
                    isSyncedOffline = true,
                    verificationCode = "NR-228-JIN"
                )
            )
        }
    }
}

sealed interface SyncState {
    object Idle : SyncState
    object Syncing : SyncState
    data class Error(val message: String) : SyncState
}
