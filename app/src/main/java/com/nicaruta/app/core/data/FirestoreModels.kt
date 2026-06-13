package com.nicaruta.app.core.data

/**
 * REPRESENTATION OF ROOT FIRESTORE COLLECTIONS SCHEMA
 * As requested, this file maps the Firestore collections ('users', 'shipments', 'transactions')
 * that form the data layer of NicaRuta Compartida, including transition states.
 */

/**
 * Root Collection: /users/{userId}
 * Defines user profiles, their role claims, and KYC verification status.
 */
data class FirestoreUser(
    val userId: String,
    val email: String,
    val name: String,
    val role: String, // "CLIENT", "CARRIER", "ADMIN" (Linked to Firebase Custom Claims)
    val phone: String,
    val kycVerified: Boolean = false,
    val ruc: String? = null, // Reg. Unico de Contribuyente for logistics
    val rating: Float = 0.0f,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toFirestoreMap(): Map<String, Any?> = mapOf(
        "userId" to userId,
        "email" to email,
        "name" to name,
        "role" to role,
        "phone" to phone,
        "kycVerified" to kycVerified,
        "ruc" to ruc,
        "rating" to rating,
        "createdAt" to createdAt
    )
}

/**
 * Root Collection: /shipments/{shipmentId}
 * Tracks cargo dispatch workflow from payment validation in Managua to physical delivery.
 * States:
 *   - "CREATED_PAID": Safe creation after token Pagadito validation.
 *   - "ASSIGNED": Driver linked after admin verification.
 *   - "IN_TRANSIT": Coordinated progress on roads of Nicaragua.
 *   - "DELIVERED": Delivery verified via QR scanning + recipient signature.
 */
data class FirestoreShipment(
    val shipmentId: String,
    val senderId: String,          // FK to /users/{userId}
    val carrierId: String? = null,  // FK to /users/{userId} (Verified Carriers)
    val carrierName: String? = null,
    val packageName: String,
    val priceCordobas: Double,
    val status: String,            // "CREATED_PAID", "ASSIGNED", "IN_TRANSIT", "DELIVERED"
    val verificationCode: String,  // Tracking ID, e.g. "NR-502-MGA" (OCR/QR hash)
    val signatureBase64: String? = null,
    
    // Geo coordinates
    val originAddress: String,     // E.g. "Masaya"
    val originLat: Double,
    val originLng: Double,
    val destinationAddress: String,// E.g. "Esteli"
    val destinationLat: Double,
    val destinationLng: Double,
    val currentLat: Double,
    val currentLng: Double,
    
    // Safety measures
    val paymentTransactionId: String, // Link to transactions collection
    val isSyncedOffline: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
) {
    fun toFirestoreMap(): Map<String, Any?> = mapOf(
        "shipmentId" to shipmentId,
        "senderId" to senderId,
        "carrierId" to carrierId,
        "carrierName" to carrierName,
        "packageName" to packageName,
        "priceCordobas" to priceCordobas,
        "status" to status,
        "verificationCode" to verificationCode,
        "signatureBase64" to signatureBase64,
        "originAddress" to originAddress,
        "origin" to mapOf("lat" to originLat, "lng" to originLng),
        "destinationAddress" to destinationAddress,
        "destination" to mapOf("lat" to destinationLat, "lng" to destinationLng),
        "currentGps" to mapOf("lat" to currentLat, "lng" to currentLng),
        "paymentTransactionId" to paymentTransactionId,
        "createdAt" to createdAt,
        "completedAt" to completedAt
    )
}

/**
 * Root Collection: /transactions/{transactionId}
 * Records monetary state. Atomic rules ensure no shipment is modified
 * without an associated PAID transaction.
 */
data class FirestoreTransaction(
    val transactionId: String,
    val shipmentId: String?,
    val amount: Double,
    val currency: String = "NIO", // Córdoba Nicaragüense (MGA)
    val status: String,           // "PENDING", "AUTHORIZED_PAGADITO", "RELEASED", "FAILED"
    val gateway: String = "PAGADITO_S2S",
    val customerEmail: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toFirestoreMap(): Map<String, Any?> = mapOf(
        "transactionId" to transactionId,
        "shipmentId" to shipmentId,
        "amount" to amount,
        "currency" to currency,
        "status" to status,
        "gateway" to gateway,
        "customerEmail" to customerEmail,
        "createdAt" to createdAt
    )
}

/**
 * Root Collection: /vehicles/{vehicleId}
 * Represents delivery trucks and local cargo trailers registered in Nicaragua.
 */
data class FirestoreVehicle(
    val vehicleId: String,
    val carrierId: String,          // owner user ID (FK to /users)
    val plateNumber: String,        // Nicaraguan plate (e.g., M 324-110)
    val vehicleType: String,        // E.g., "Camion de 5 Toneladas", "Furgoneta"
    val maxWeightKg: Double,
    val isAvailable: Boolean = true,
    val rucLogistics: String? = null,
    val status: String = "ACTIVO"   // "ACTIVO", "MANTENIMIENTO", "INACTIVO"
) {
    fun toFirestoreMap(): Map<String, Any?> = mapOf(
        "vehicleId" to vehicleId,
        "carrierId" to carrierId,
        "plateNumber" to plateNumber,
        "vehicleType" to vehicleType,
        "maxWeightKg" to maxWeightKg,
        "isAvailable" to isAvailable,
        "rucLogistics" to rucLogistics,
        "status" to status
    )
}

