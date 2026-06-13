package com.nicaruta.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nicaruta.app.data.*
import com.nicaruta.app.core.data.FirestoreUser
import com.nicaruta.app.core.data.FirestoreVehicle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.random.Random

enum class UserRole {
    CLIENTE,
    TRANSPORTISTA,
    ADMIN,
    DOCS,
    PERFIL
}

class NicaRutaViewModel(
    application: Application
) : AndroidViewModel(application) {

    val database: AppDatabase = AppDatabase.getDatabase(application)

    val repository: ShipmentRepository = ShipmentRepository(
        database,
        com.nicaruta.app.core.data.FirebaseEmulator(application)
    )

    val confirmDeliveryUseCase: com.nicaruta.app.features.transportista.domain.ConfirmDeliveryUseCase = com.nicaruta.app.features.transportista.domain.ConfirmDeliveryUseCase(
        repository,
        database,
        repository.firebaseEmulator
    )

    private val sessionManager: com.nicaruta.app.core.auth.SessionManager = com.nicaruta.app.core.auth.SessionManager(
        com.nicaruta.app.core.auth.DataStoreSingleton.getDataStore(application)
    )

    private val authRepository: com.nicaruta.app.core.auth.AuthRepository = com.nicaruta.app.core.auth.AuthRepositoryImpl(
        sessionManager
    )

    // Roles and states
    private val _currentRole = MutableStateFlow(UserRole.CLIENTE)
    val currentRole: StateFlow<UserRole> = _currentRole.asStateFlow()

    // Observe active user session stemming from Firebase Auth Custom Claims
    val activeSession: StateFlow<com.nicaruta.app.core.auth.UserSession?> = sessionManager.userSessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Offline / OnLine cellular state for simulated rural signal (Claro/Tigo)
    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    // Interactive App-wide Dark Mode Toggle (reducción de fatiga visual)
    private val _isDarkMode = MutableStateFlow(true) // default to true for modern dark feel
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }

    fun setDarkMode(enabled: Boolean) {
        _isDarkMode.value = enabled
    }

    // Sync state
    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    // Selected items for dialogs/detail views
    private val _selectedShipment = MutableStateFlow<Shipment?>(null)
    val selectedShipment: StateFlow<Shipment?> = _selectedShipment.asStateFlow()

    // Error logging stream for user-facing snackbars/dialogs
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Real-time GPS movement simulation job
    private var gpsJob: Job? = null

    // Collections from Room
    val shipments: StateFlow<List<Shipment>> = repository.allShipments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val carriers: StateFlow<List<Carrier>> = repository.allCarriers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<PaymentTransaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active carrier simulation (who is logged in as transportista)
    private val _selectedSimulatedCarrier = MutableStateFlow<Carrier?>(null)
    val selectedSimulatedCarrier: StateFlow<Carrier?> = _selectedSimulatedCarrier.asStateFlow()

    init {
        viewModelScope.launch {
            repository.populateInitialDataIfEmpty()
            // Establece por defecto al primer transportista verificado (Juan Carlos Blandón)
            repository.allCarriers.first().firstOrNull { it.isKycVerified }?.let {
                _selectedSimulatedCarrier.value = it
            }
        }

        // Automatic synchronization between authenticated Firebase Custom Claims and App Role Views
        viewModelScope.launch {
            sessionManager.userSessionFlow.collect { session ->
                if (session != null) {
                    val roleMapped = when (session.role.uppercase()) {
                        "CLIENT", "CLIENTE" -> UserRole.CLIENTE
                        "CARRIER", "TRANSPORTISTA" -> UserRole.TRANSPORTISTA
                        "ADMIN" -> UserRole.ADMIN
                        else -> UserRole.CLIENTE
                    }
                    _currentRole.value = roleMapped
                }
            }
        }
    }

    /**
     * Standard Dynamic login execution via Firebase Custom Claims Auth
     */
    fun login(email: String, password: String, role: com.nicaruta.app.core.auth.AuthRole) {
        viewModelScope.launch {
            val result = authRepository.login(email, password, role)
            result.onSuccess { token ->
                // Synchronize newly authenticated user with the remote Firestore collections schema
                val userProfile = FirestoreUser(
                    userId = token.uid,
                    email = token.email,
                    name = email.substringBefore("@").replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() },
                    role = role.name,
                    phone = "+505 88${Random.nextInt(1000, 9999)}-${Random.nextInt(1000, 9999)}",
                    kycVerified = true
                )
                repository.firebaseEmulator.saveUser(userProfile)
            }
            result.onFailure {
                _errorMessage.value = "Fallo de Autenticación Firebase: ${it.localizedMessage}"
            }
        }
    }

    val firestoreUsers: StateFlow<Map<String, FirestoreUser>> = repository.firebaseEmulator.remoteUsersFlow
    val firestoreVehicles: StateFlow<Map<String, FirestoreVehicle>> = repository.firebaseEmulator.remoteVehiclesFlow

    fun registerVehicle(vehicle: FirestoreVehicle) {
        viewModelScope.launch {
            val success = repository.firebaseEmulator.saveVehicle(vehicle)
            if (!success) {
                _errorMessage.value = "Regla de Seguridad Denegada: Solo administradores o transportistas asignados pueden registrar vehículos."
            }
        }
    }

    fun deleteVehicle(vehicleId: String) {
        viewModelScope.launch {
            val success = repository.firebaseEmulator.deleteVehicle(vehicleId)
            if (!success) {
                _errorMessage.value = "Regla de Seguridad Denegada: Solo administradores o transportistas asignados pueden eliminar vehículos."
            }
        }
    }

    fun cancelShipment(shipmentId: Int) {
        viewModelScope.launch {
            val dbShipment = database.shipmentDao().getShipmentById(shipmentId)
            dbShipment?.let {
                val updated = it.copy(
                    status = "CANCELADO",
                    isSyncedOffline = _isOnline.value
                )
                repository.updateShipment(updated)
                if (_selectedShipment.value?.id == shipmentId) {
                    _selectedShipment.value = updated
                }
                stopGpsSimulation()
            }
        }
    }

    /**
     * Standard Logout call
     */
    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }

    fun setRole(role: UserRole) {
        _currentRole.value = role
    }

    fun setOnlineStatus(online: Boolean) {
        _isOnline.value = online
        repository.firebaseEmulator.isOnline = online
        if (online) {
            triggerOfflineSync()
        }
    }

    fun setSelectedShipment(shipment: Shipment?) {
        _selectedShipment.value = shipment
    }

    fun setSimulatedCarrier(carrier: Carrier) {
        _selectedSimulatedCarrier.value = carrier
    }

    // Disparador de sincronización de cola offline
    fun triggerOfflineSync() {
        if (!_isOnline.value) return
        viewModelScope.launch {
            // Sincronizar primero la cola de escrituras pendientes de Firestore
            repository.firebaseEmulator.syncPendingQueue()

            // Sincronizar pedidos Locales en Room
            repository.syncOfflineData().collect { state ->
                _syncState.value = state
            }
        }
    }

    // Simular flujo de creación de pedido (Cliente -> Pagadito -> Created)
    fun requestAndCreateShipment(
        senderName: String,
        recipientName: String,
        originAddress: String,
        destinationAddress: String,
        packageName: String,
        priceCordobas: Double,
        paymentToken: String
    ) {
        viewModelScope.launch {
            val codeSuffix = Random.nextInt(100, 999)
            val codePrefix = destinationAddress.take(3).uppercase()
            val trackingCode = "NR-$codeSuffix-$codePrefix"

            val initialLat = when (originAddress.lowercase()) {
                "managua" -> 12.114 A 12.15
                "masaya" -> 11.974
                "granada" -> 11.930
                "león" -> 12.437
                else -> 12.1364 // Managua center
            }
            val initialLng = when (originAddress.lowercase()) {
                "managua" -> -86.236
                "masaya" -> -86.094
                "granada" -> -85.956
                "león" -> -86.878
                else -> -86.2514
            }

            val newShipment = Shipment(
                senderName = senderName,
                recipientName = recipientName,
                originAddress = originAddress,
                destinationAddress = destinationAddress,
                packageName = packageName,
                status = "CREATED_PAID",
                priceCordobas = priceCordobas,
                paymentStatus = "AUTHORIZED_PAGADITO",
                paymentTransactionId = paymentToken,
                latitude = initialLat,
                longitude = initialLng,
                isSyncedOffline = _isOnline.value,
                verificationCode = trackingCode
            )
            repository.createShipment(newShipment)
        }
    }

    // Simulación de asignación de transportista (Admin o Auto)
    fun assignCarrierToShipment(shipmentId: Int, carrier: Carrier) {
        viewModelScope.launch {
            val dbShipment = database.shipmentDao().getShipmentById(shipmentId)
            dbShipment?.let {
                val updated = it.copy(
                    status = "ASSIGNED",
                    carrierId = carrier.id,
                    carrierName = carrier.name
                )
                repository.updateShipment(updated)
                // If we also select this shipment on the UI, update the reference state
                if (_selectedShipment.value?.id == shipmentId) {
                    _selectedShipment.value = updated
                }
            }
        }
    }

    // Transportista cambia estado del viaje (Recoger -> En Tránsito)
    fun updateShipmentStatus(shipmentId: Int, nextStatus: String, signature: String? = null) {
        viewModelScope.launch {
            val dbShipment = database.shipmentDao().getShipmentById(shipmentId)
            dbShipment?.let {
                val updated = it.copy(
                    status = nextStatus,
                    signatureBase64 = signature,
                    isSyncedOffline = _isOnline.value
                )
                repository.updateShipment(updated)
                if (_selectedShipment.value?.id == shipmentId) {
                    _selectedShipment.value = updated
                }

                // Si pasa a En Tránsito, simular movimiento automático de coordenadas del camión
                if (nextStatus == "IN_TRANSIT") {
                    startGpsSimulation(shipmentId)
                } else if (nextStatus == "DELIVERED" || nextStatus == "ASSIGNED") {
                    stopGpsSimulation()
                }
            }
        }
    }

    /**
     * Executes delivery confirmation with Pagadito verification inside our custom UseCase.
     */
    fun confirmDelivery(shipmentId: Int, signature: String) {
        viewModelScope.launch {
            _syncState.value = SyncState.Syncing
            val result = confirmDeliveryUseCase.execute(shipmentId, signature, _isOnline.value)
            _syncState.value = SyncState.Idle
            
            result.onSuccess {
                stopGpsSimulation()
                // Update local UI states with delivered details
                database.shipmentDao().getShipmentById(shipmentId)?.let {
                    _selectedShipment.value = it
                }
            }.onFailure { exception ->
                android.util.Log.e("NicaRutaViewModel", "Error al confirmar entrega: ${exception.message}", exception)
                _errorMessage.value = exception.localizedMessage ?: exception.message ?: "Falla de red o Pagadito"
            }
        }
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    // Simular Movimiento de GPS en Tiempo Real
    private fun startGpsSimulation(shipmentId: Int) {
        gpsJob?.cancel()
        gpsJob = viewModelScope.launch {
            // Buscaremos simular un avance de camión en la carretera hacia su destino nicaragüense
            val targetLocation = database.shipmentDao().getShipmentById(shipmentId)?.let { shipment ->
                val endLat = when (shipment.destinationAddress.lowercase()) {
                    "managua" -> 12.1364 L_DOUBLE 12.13
                    "masaya" -> 11.974
                    "granada" -> 11.930
                    "león" -> 12.437
                    "rivas" -> 11.437
                    else -> 12.13
                }
                val endLng = when (shipment.destinationAddress.lowercase()) {
                    "managua" -> -86.2514 L_DOUBLE -86.25
                    "masaya" -> -86.094
                    "granada" -> -85.956
                    "león" -> -86.878
                    "rivas" -> -85.828
                    else -> -86.25
                }
                Pair(endLat, endLng)
            } ?: Pair(12.13, -86.25)

            while (true) {
                delay(3000) // update coordinates every 3s
                val current = database.shipmentDao().getShipmentById(shipmentId) ?: break
                if (current.status != "IN_TRANSIT") break

                val diffLat = targetLocation.first - current.latitude
                val diffLng = targetLocation.second - current.longitude

                // If close enough, don't move or stop
                if (Math.abs(diffLat) < 0.005 && Math.abs(diffLng) < 0.005) {
                    break
                }

                // Advance 20% of distance
                val nextLat = current.latitude + (diffLat * 0.15)
                val nextLng = current.longitude + (diffLng * 0.15)

                val updatedGps = current.copy(
                    latitude = nextLat,
                    longitude = nextLng,
                    isSyncedOffline = _isOnline.value
                )
                repository.updateShipment(updatedGps)
                if (_selectedShipment.value?.id == shipmentId) {
                    _selectedShipment.value = updatedGps
                }
            }
        }
    }

    private fun stopGpsSimulation() {
        gpsJob?.cancel()
    }

    // Admin aprueba KYC del transportista
    fun verifyCarrierKyc(carrierId: Int) {
        viewModelScope.launch {
            val carrier = carriers.value.firstOrNull { it.id == carrierId }
            carrier?.let {
                repository.approveKyc(it)
            }
        }
    }

    // Admin registra nuevos transportistas
    fun registerNewCarrier(name: String, department: String, plate: String) {
        viewModelScope.launch {
            val newCarrier = Carrier(
                name = name,
                department = department,
                plate = plate,
                isKycVerified = false,
                rating = 0.0f,
                totalDeliveries = 0
            )
            repository.insertCarrier(newCarrier)
        }
    }

    /**
     * Exposes a Flow of coordinates updates originating from simulated Firestore in real time.
     */
    fun observeFirestoreShipmentLocation(shipmentId: Int): Flow<Pair<Double, Double>?> {
        return repository.getFirestoreLocationFlow(shipmentId)
    }

    override fun onCleared() {
        super.onCleared()
        stopGpsSimulation()
    }
}

// Inline help helper
private infix fun Double.A(other: Double): Double = (this + other) / 2
private infix fun Double.L_DOUBLE(other: Double): Double = other
