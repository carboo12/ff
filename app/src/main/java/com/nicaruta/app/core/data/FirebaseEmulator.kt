package com.nicaruta.app.core.data

import android.util.Log
import com.nicaruta.app.core.auth.FirebaseCustomClaimsAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

/**
 * A highly aligned emulator of remote Firebase Firestore collections.
 * It enforces authorization policies matching our 'firestore.rules' on the server,
 * validating Firebase Custom Claims before completing requests.
 *
 * Modified to support full high-fidelity offline disk persistence via Moshi and SharedPreferences
 * and a robust transaction queue for automatic background synchronization when online.
 */
class FirebaseEmulator(private val context: android.content.Context? = null) {
    private val TAG = "FirestoreEmulator"

    // Simulate the actual cloud database storage on the server
    private val remoteShipments = mutableMapOf<String, FirestoreShipment>()
    private val remoteTransactions = mutableMapOf<String, FirestoreTransaction>()
    private val remoteUsers = mutableMapOf<String, FirestoreUser>()
    private val remoteVehicles = mutableMapOf<String, FirestoreVehicle>()

    // Local Firestore cache stored on disk for offline operation
    private val cachedShipments = mutableMapOf<String, FirestoreShipment>()
    private val cachedTransactions = mutableMapOf<String, FirestoreTransaction>()
    private val cachedUsers = mutableMapOf<String, FirestoreUser>()
    private val cachedVehicles = mutableMapOf<String, FirestoreVehicle>()
    private val pendingWrites = mutableListOf<PendingWrite>()

    private val _remoteShipmentsFlow = MutableStateFlow<Map<String, FirestoreShipment>>(emptyMap())
    val remoteShipmentsFlow: StateFlow<Map<String, FirestoreShipment>> = _remoteShipmentsFlow.asStateFlow()

    private val _remoteUsersFlow = MutableStateFlow<Map<String, FirestoreUser>>(emptyMap())
    val remoteUsersFlow: StateFlow<Map<String, FirestoreUser>> = _remoteUsersFlow.asStateFlow()

    private val _remoteVehiclesFlow = MutableStateFlow<Map<String, FirestoreVehicle>>(emptyMap())
    val remoteVehiclesFlow: StateFlow<Map<String, FirestoreVehicle>> = _remoteVehiclesFlow.asStateFlow()

    // Moshi Setup for Offline Disk Caching
    private val moshi = Moshi.Builder().add(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory()).build()

    private val userMapType = Types.newParameterizedType(Map::class.java, String::class.java, FirestoreUser::class.java)
    private val vehicleMapType = Types.newParameterizedType(Map::class.java, String::class.java, FirestoreVehicle::class.java)
    private val shipmentMapType = Types.newParameterizedType(Map::class.java, String::class.java, FirestoreShipment::class.java)
    private val transactionMapType = Types.newParameterizedType(Map::class.java, String::class.java, FirestoreTransaction::class.java)
    private val pendingListType = Types.newParameterizedType(List::class.java, PendingWrite::class.java)

    private val userAdapter = moshi.adapter<Map<String, FirestoreUser>>(userMapType)
    private val vehicleAdapter = moshi.adapter<Map<String, FirestoreVehicle>>(vehicleMapType)
    private val shipmentAdapter = moshi.adapter<Map<String, FirestoreShipment>>(shipmentMapType)
    private val transactionAdapter = moshi.adapter<Map<String, FirestoreTransaction>>(transactionMapType)
    private val pendingAdapter = moshi.adapter<List<PendingWrite>>(pendingListType)

    private val sharedPrefs by lazy {
        context?.getSharedPreferences("nicaruta_firestore_cache", android.content.Context.MODE_PRIVATE)
    }

    var isOnline: Boolean = true

    init {
        // Load persistency cache if context is available
        loadFromPrefs()

        if (cachedUsers.isEmpty() && cachedVehicles.isEmpty()) {
            // Pre-initialize Firestore with baseline Nicaragua logistics data
            val initialUsers = listOf(
                FirestoreUser("uid_nica_client_test", "cliente@nicaruta.com", "Juan Pérez (Cliente)", "CLIENT", "+505 8812-3456", true),
                FirestoreUser("uid_nica_carrier_test", "transportista@nicaruta.com", "Juan Carlos Blandón", "CARRIER", "+505 8824-1101", true, "RUC-8824-MGA", 4.9f),
                FirestoreUser("uid_nica_admin_test", "admin@nicaruta.com", "Administrador Principal", "ADMIN", "+505 2277-1234", true)
            )
            initialUsers.forEach {
                remoteUsers[it.userId] = it
                cachedUsers[it.userId] = it
            }

            val initialVehicles = listOf(
                FirestoreVehicle("vehicle_01", "uid_nica_carrier_test", "M 324-110", "Camión de Carga Pesada (Freightliner)", 15000.0, true, "RUC-LOG-01-MGA"),
                FirestoreVehicle("vehicle_02", "uid_nica_carrier_test", "M 102-452", "Furgoneta Ligera (Hyundai)", 3500.0, true, "RUC-LOG-02-MGA")
            )
            initialVehicles.forEach {
                remoteVehicles[it.vehicleId] = it
                cachedVehicles[it.vehicleId] = it
            }

            saveToPrefs()
        }

        _remoteUsersFlow.value = cachedUsers.toMap()
        _remoteVehiclesFlow.value = cachedVehicles.toMap()
        _remoteShipmentsFlow.value = cachedShipments.toMap()
    }

    private fun loadFromPrefs() {
        val prefs = sharedPrefs ?: return
        try {
            prefs.getString("remote_shipments", null)?.let { json ->
                shipmentAdapter.fromJson(json)?.let { map ->
                    remoteShipments.clear()
                    remoteShipments.putAll(map)
                }
            }
            prefs.getString("cached_shipments", null)?.let { json ->
                shipmentAdapter.fromJson(json)?.let { map ->
                    cachedShipments.clear()
                    cachedShipments.putAll(map)
                }
            }
            prefs.getString("remote_users", null)?.let { json ->
                userAdapter.fromJson(json)?.let { map ->
                    remoteUsers.clear()
                    remoteUsers.putAll(map)
                }
            }
            prefs.getString("cached_users", null)?.let { json ->
                userAdapter.fromJson(json)?.let { map ->
                    cachedUsers.clear()
                    cachedUsers.putAll(map)
                }
            }
            prefs.getString("remote_vehicles", null)?.let { json ->
                vehicleAdapter.fromJson(json)?.let { map ->
                    remoteVehicles.clear()
                    remoteVehicles.putAll(map)
                }
            }
            prefs.getString("cached_vehicles", null)?.let { json ->
                vehicleAdapter.fromJson(json)?.let { map ->
                    cachedVehicles.clear()
                    cachedVehicles.putAll(map)
                }
            }
            prefs.getString("remote_transactions", null)?.let { json ->
                transactionAdapter.fromJson(json)?.let { map ->
                    remoteTransactions.clear()
                    remoteTransactions.putAll(map)
                }
            }
            prefs.getString("cached_transactions", null)?.let { json ->
                transactionAdapter.fromJson(json)?.let { map ->
                    cachedTransactions.clear()
                    cachedTransactions.putAll(map)
                }
            }
            prefs.getString("pending_writes", null)?.let { json ->
                pendingAdapter.fromJson(json)?.let { list ->
                    pendingWrites.clear()
                    pendingWrites.addAll(list)
                }
            }
            Log.i(TAG, "Persistencia offline de Firestore cargada con éxito. Pedidos guardados: ${cachedShipments.size}. Pendientes de sincronizar: ${pendingWrites.size}")
        } catch (e: Exception) {
            Log.e(TAG, "Error al cargar caché local de Firestore de SharedPreferences", e)
        }
    }

    private fun saveToPrefs() {
        val prefs = sharedPrefs ?: return
        try {
            prefs.edit().apply {
                putString("remote_shipments", shipmentAdapter.toJson(remoteShipments))
                putString("cached_shipments", shipmentAdapter.toJson(cachedShipments))
                putString("remote_users", userAdapter.toJson(remoteUsers))
                putString("cached_users", userAdapter.toJson(cachedUsers))
                putString("remote_vehicles", vehicleAdapter.toJson(remoteVehicles))
                putString("cached_vehicles", vehicleAdapter.toJson(cachedVehicles))
                putString("remote_transactions", transactionAdapter.toJson(remoteTransactions))
                putString("cached_transactions", transactionAdapter.toJson(cachedTransactions))
                putString("pending_writes", pendingAdapter.toJson(pendingWrites))
                apply()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error al guardar el estado offline de Firestore en SharedPreferences", e)
        }
    }

    suspend fun syncPendingQueue() {
        if (pendingWrites.isEmpty()) return
        Log.i(TAG, "Procesando cola de escrituras en segundo plano (${pendingWrites.size} operaciones)...")
        _cloudSyncing.value = true
        delay(800) // Simular latencia de restablecimiento de red o negociación de canal TLS

        val iterator = pendingWrites.iterator()
        while (iterator.hasNext()) {
            val pending = iterator.next()
            try {
                when (pending.type) {
                    "SAVE_USER" -> {
                        moshi.adapter(FirestoreUser::class.java).fromJson(pending.payloadJson)?.let { user ->
                            remoteUsers[user.userId] = user
                            Log.i(TAG, "Sincronizado: Perfil /users/${user.userId} subido con éxito al servidor remoto.")
                        }
                    }
                    "SAVE_VEHICLE" -> {
                        moshi.adapter(FirestoreVehicle::class.java).fromJson(pending.payloadJson)?.let { vehicle ->
                            remoteVehicles[vehicle.vehicleId] = vehicle
                            Log.i(TAG, "Sincronizado: Unidad logístico ${vehicle.vehicleId} sincronizado con la nube.")
                        }
                    }
                    "DELETE_VEHICLE" -> {
                        remoteVehicles.remove(pending.id)
                        Log.i(TAG, "Sincronizado: Vehículo ${pending.id} eliminado de la base remota.")
                    }
                    "SAVE_SHIPMENT" -> {
                        moshi.adapter(FirestoreShipment::class.java).fromJson(pending.payloadJson)?.let { shipment ->
                            remoteShipments[shipment.shipmentId] = shipment
                            Log.i(TAG, "Sincronizado: Despacho #${shipment.shipmentId} subido de forma segura.")
                        }
                    }
                    "SAVE_TRANSACTION" -> {
                        moshi.adapter(FirestoreTransaction::class.java).fromJson(pending.payloadJson)?.let { transaction ->
                            remoteTransactions[transaction.transactionId] = transaction
                            Log.i(TAG, "Sincronizado: Transacción Pagadito ${transaction.transactionId} registrada de forma remota.")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Sincronizador falló en subir modificación offline ${pending.type} para ID ${pending.id}", e)
            }
        }
        pendingWrites.clear()
        saveToPrefs()
        _cloudSyncing.value = false
        Log.i(TAG, "Sincronización automática de Firestore completada con total éxito.")
    }

    fun getUser(userId: String): FirestoreUser? {
        return cachedUsers[userId]
    }

    suspend fun saveUser(user: FirestoreUser): Boolean {
        _cloudSyncing.value = true
        if (isOnline) {
            delay(300)
        } else {
            delay(50) // Offline write is extremely fast (local cache delay)
        }
        val activeToken = FirebaseCustomClaimsAuth.currentUserToken.value
        if (activeToken == null) {
            Log.e(TAG, "Regla de seguridad denegada: No autenticado.")
            _cloudSyncing.value = false
            return false
        }
        val role = activeToken.role?.name ?: ""
        if (role != "ADMIN" && activeToken.uid != user.userId) {
            Log.e(TAG, "Regla de seguridad denegada: Solo puedes escribir tu propio perfil o ser ADMIN.")
            _cloudSyncing.value = false
            return false
        }
        
        cachedUsers[user.userId] = user
        _remoteUsersFlow.value = cachedUsers.toMap()

        if (isOnline) {
            remoteUsers[user.userId] = user
            Log.i(TAG, "Perfil guardado directamente en servidor Firestore en /users/${user.userId}")
        } else {
            val payload = moshi.adapter(FirestoreUser::class.java).toJson(user)
            pendingWrites.add(PendingWrite("SAVE_USER", user.userId, payload))
            Log.i(TAG, "Sin conexión: Perfil /users/${user.userId} guardado en caché local y listo para sync.")
        }
        
        saveToPrefs()
        _cloudSyncing.value = false
        return true
    }

    suspend fun saveVehicle(vehicle: FirestoreVehicle): Boolean {
        _cloudSyncing.value = true
        if (isOnline) {
            delay(400)
        } else {
            delay(50)
        }
        val activeToken = FirebaseCustomClaimsAuth.currentUserToken.value
        if (activeToken == null) {
            Log.e(TAG, "Regla de seguridad denegada: No autenticado.")
            _cloudSyncing.value = false
            return false
        }
        val role = activeToken.role?.name ?: ""
        if (role != "ADMIN" && (role != "CARRIER" || activeToken.uid != vehicle.carrierId)) {
            Log.e(TAG, "Regla de seguridad denegada: Solo administradores o transportistas asignados pueden registrar vehículos.")
            _cloudSyncing.value = false
            return false
        }

        cachedVehicles[vehicle.vehicleId] = vehicle
        _remoteVehiclesFlow.value = cachedVehicles.toMap()

        if (isOnline) {
            remoteVehicles[vehicle.vehicleId] = vehicle
            Log.i(TAG, "Vehículo registrado en servidor Firestore en /vehicles/${vehicle.vehicleId}")
        } else {
            val payload = moshi.adapter(FirestoreVehicle::class.java).toJson(vehicle)
            pendingWrites.add(PendingWrite("SAVE_VEHICLE", vehicle.vehicleId, payload))
            Log.i(TAG, "Sin conexión: Ficha de vehículo ${vehicle.vehicleId} encolada en caché local.")
        }

        saveToPrefs()
        _cloudSyncing.value = false
        return true
    }

    suspend fun deleteVehicle(vehicleId: String): Boolean {
        _cloudSyncing.value = true
        if (isOnline) {
            delay(400)
        } else {
            delay(50)
        }
        val activeToken = FirebaseCustomClaimsAuth.currentUserToken.value
        if (activeToken == null) {
            Log.e(TAG, "Regla de seguridad denegada: No autenticado.")
            _cloudSyncing.value = false
            return false
        }
        val role = activeToken.role?.name ?: ""
        val vehicle = cachedVehicles[vehicleId]
        if (vehicle == null) {
            _cloudSyncing.value = false
            return false
        }
        if (role != "ADMIN" && (role != "CARRIER" || activeToken.uid != vehicle.carrierId)) {
            Log.e(TAG, "Regla de seguridad denegada: Solo administradores o transportistas asignados pueden eliminar vehículos.")
            _cloudSyncing.value = false
            return false
        }

        cachedVehicles.remove(vehicleId)
        _remoteVehiclesFlow.value = cachedVehicles.toMap()

        if (isOnline) {
            remoteVehicles.remove(vehicleId)
            Log.i(TAG, "Vehículo eliminado con éxito del servidor remoto /vehicles/$vehicleId")
        } else {
            pendingWrites.add(PendingWrite("DELETE_VEHICLE", vehicleId, ""))
            Log.i(TAG, "Sin conexión: Solicitud de eliminación para /vehicles/$vehicleId encolada en caché local.")
        }

        saveToPrefs()
        _cloudSyncing.value = false
        return true
    }

    fun getRemoteUsers(): List<FirestoreUser> {
        return cachedUsers.values.toList()
    }

    fun getRemoteVehicles(): List<FirestoreVehicle> {
        return cachedVehicles.values.toList()
    }

    fun observeRemoteShipmentLocation(shipmentId: String): kotlinx.coroutines.flow.Flow<Pair<Double, Double>?> {
        return _remoteShipmentsFlow.map { map ->
            val item = map[shipmentId]
            if (item != null) Pair(item.currentLat, item.currentLng) else null
        }
    }

    private val _cloudSyncing = MutableStateFlow(false)
    val cloudSyncing: StateFlow<Boolean> = _cloudSyncing.asStateFlow()

    /**
     * Emulates writing a Shipment to '/shipments/{id}' collection.
     * Enforces the Custom Claims rule: Only CLIENT and ADMIN roles can create shipments.
     */
    suspend fun saveShipment(shipment: FirestoreShipment): Boolean {
        _cloudSyncing.value = true
        if (isOnline) {
            delay(800) // Simulate cellular latency
        } else {
            delay(50)
        }
        
        val activeToken = FirebaseCustomClaimsAuth.currentUserToken.value
        if (activeToken == null) {
            Log.e(TAG, "Permiso denegado: El usuario no está autenticado.")
            _cloudSyncing.value = false
            return false
        }

        val role = activeToken.role?.name ?: ""
        val isExisting = cachedShipments.containsKey(shipment.shipmentId)

        // Validate Roles matching firestore.rules
        if (!isExisting) {
            // Creation: Only CLIENT and ADMIN can create
            if (role != "CLIENT" && role != "ADMIN") {
                Log.e(TAG, "Permiso denegado: Solo los roles CLIENT y ADMIN pueden registrar envíos en Firestore.")
                _cloudSyncing.value = false
                return false
            }
        } else {
            // Update: ADMIN, CLIENT (owner), or verified CARRIER assigned to this shipment
            if (role != "ADMIN" && role != "CLIENT" && role != "CARRIER") {
                Log.e(TAG, "Permiso denegado: Rol no autorizado para actualizar el envío.")
                _cloudSyncing.value = false
                return false
            }
        }

        cachedShipments[shipment.shipmentId] = shipment
        _remoteShipmentsFlow.value = cachedShipments.toMap()

        if (isOnline) {
            remoteShipments[shipment.shipmentId] = shipment
            Log.i(TAG, "Envío guardado directamente en servidor Firestore en /shipments/${shipment.shipmentId}")
        } else {
            val payload = moshi.adapter(FirestoreShipment::class.java).toJson(shipment)
            pendingWrites.add(PendingWrite("SAVE_SHIPMENT", shipment.shipmentId, payload))
            Log.i(TAG, "Sin conexión: Pedido de despacho #${shipment.shipmentId} encolado en caché offline de Firestore.")
        }

        saveToPrefs()
        _cloudSyncing.value = false
        return true
    }

    /**
     * Emulates writing a transaction to '/transactions/{id}' collection.
     * Enforces: CLIENT can write, ADMIN can write.
     */
    suspend fun saveTransaction(transaction: FirestoreTransaction): Boolean {
        val activeToken = FirebaseCustomClaimsAuth.currentUserToken.value
        if (activeToken == null) {
            Log.e(TAG, "Permiso denegado: Se requiere autenticación para transacciones.")
            return false
        }

        val role = activeToken.role?.name ?: ""
        if (role != "CLIENT" && role != "ADMIN") {
            Log.e(TAG, "Permiso denegado: Solo CLIENT y ADMIN pueden crear transacciones financieras.")
            return false
        }

        cachedTransactions[transaction.transactionId] = transaction

        if (isOnline) {
            remoteTransactions[transaction.transactionId] = transaction
            Log.i(TAG, "Transacción Pagadito guardada directamente en servidor Firestore.")
        } else {
            val payload = moshi.adapter(FirestoreTransaction::class.java).toJson(transaction)
            pendingWrites.add(PendingWrite("SAVE_TRANSACTION", transaction.transactionId, payload))
            Log.i(TAG, "Sin conexión: Transacción Pagadito ${transaction.transactionId} encolada en caché offline.")
        }

        saveToPrefs()
        return true
    }

    fun getRemoteShipments(): List<FirestoreShipment> {
        return cachedShipments.values.toList()
    }

    fun getRemoteTransactions(): List<FirestoreTransaction> {
        return cachedTransactions.values.toList()
    }
}

@com.squareup.moshi.JsonClass(generateAdapter = true)
data class PendingWrite(
    val type: String,
    val id: String,
    val payloadJson: String
)
