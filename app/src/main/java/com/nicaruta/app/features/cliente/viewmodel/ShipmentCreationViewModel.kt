package com.nicaruta.app.features.cliente.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nicaruta.app.data.Shipment
import com.nicaruta.app.data.ShipmentRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.random.Random

/**
 * Exception hierarchy for type-safe shipment creation input validation and workflow rules.
 */
sealed class ShipmentCreationException(message: String) : Exception(message) {
    class InvalidSenderNameException : ShipmentCreationException("El nombre del remitente debe tener al menos 3 letras.")
    class InvalidRecipientNameException : ShipmentCreationException("El nombre del destinatario debe tener al menos 3 letras.")
    class InvalidPackageDescriptionException : ShipmentCreationException("La descripción del paquete o mercadería es requerida (mín. 3 letras).")
    class InvalidPriceException : ShipmentCreationException("El costo de flete debe ser un monto numérico positivo mayor a C$ 50.")
    class NetworkOfflineCreationException : ShipmentCreationException("Fallo de Transacción: No hay señal rural (Claro/Tigo) para validar la transacción con Pagadito.")
}

/**
 * UI State for the modern, card-driven shipment registration dialog.
 */
data class ShipmentCreationUiState(
    val senderName: String = "",
    val recipientName: String = "",
    val originDepartment: String = "Managua",
    val destinationDepartment: String = "Granada",
    val packageName: String = "",
    val priceInputString: String = "450",
    
    // Validation flags for real-time visual feedback
    val isSenderValid: Boolean = false,
    val isRecipientValid: Boolean = false,
    val isPackageValid: Boolean = false,
    val isPriceValid: Boolean = true,
    
    val isLoading: Boolean = false,
    val errorDisplayMessage: String? = null,
    val successGeneratedCode: String? = null,
    val showPaymentSandbox: Boolean = false,
    val paymentSuccessToken: String? = null
) {
    val isFormValid: Boolean
        get() = isSenderValid && isRecipientValid && isPackageValid && isPriceValid
}

@HiltViewModel
class ShipmentCreationViewModel @Inject constructor(
    private val repository: ShipmentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShipmentCreationUiState())
    val uiState: StateFlow<ShipmentCreationUiState> = _uiState.asStateFlow()

    fun updateSender(name: String) {
        val isValid = name.trim().length >= 3
        _uiState.value = _uiState.value.copy(
            senderName = name,
            isSenderValid = isValid,
            errorDisplayMessage = null
        )
    }

    fun updateRecipient(name: String) {
        val isValid = name.trim().length >= 3
        _uiState.value = _uiState.value.copy(
            recipientName = name,
            isRecipientValid = isValid,
            errorDisplayMessage = null
        )
    }

    fun updatePackage(desc: String) {
        val isValid = desc.trim().length >= 3
        _uiState.value = _uiState.value.copy(
            packageName = desc,
            isPackageValid = isValid,
            errorDisplayMessage = null
        )
    }

    fun updateOrigin(dept: String) {
        _uiState.value = _uiState.value.copy(originDepartment = dept)
    }

    fun updateDestination(dept: String) {
        _uiState.value = _uiState.value.copy(destinationDepartment = dept)
    }

    fun updatePriceString(price: String) {
        val priceD = price.toDoubleOrNull()
        val isValid = priceD != null && priceD >= 50.0
        _uiState.value = _uiState.value.copy(
            priceInputString = price,
            isPriceValid = isValid,
            errorDisplayMessage = null
        )
    }

    fun proceedToPayment() {
        val current = _uiState.value
        try {
            validateFieldsOrThrow(current)
            _uiState.value = _uiState.value.copy(showPaymentSandbox = true, errorDisplayMessage = null)
        } catch (e: ShipmentCreationException) {
            _uiState.value = _uiState.value.copy(errorDisplayMessage = e.message)
        }
    }

    fun goBackToDetails() {
        _uiState.value = _uiState.value.copy(showPaymentSandbox = false)
    }

    /**
     * Executes security checks & Pagadito sandbox simulation.
     */
    fun authorizePaymentAndRegister(isOnline: Boolean) {
        val state = _uiState.value
        _uiState.value = _uiState.value.copy(isLoading = true, errorDisplayMessage = null)

        viewModelScope.launch {
            delay(1500) // Simulated connection handshake with Pagadito secure servers

            try {
                validateFieldsOrThrow(state)
                val priceD = state.priceInputString.toDouble()
                val tokenGenerated = "PAG-${Random.nextInt(20000, 89999)}-MGA"
                val trackingSuffix = Random.nextInt(100, 999)
                val initials = state.destinationDepartment.take(3).uppercase()
                val trackingCode = "NR-$trackingSuffix-$initials"

                // Base coordinates based on departments
                val initialLat = when (state.originDepartment.lowercase()) {
                    "managua" -> 12.13
                    "masaya" -> 11.97
                    "granada" -> 11.93
                    "león" -> 12.43
                    else -> 12.13
                }
                val initialLng = when (state.originDepartment.lowercase()) {
                    "managua" -> -86.25
                    "masaya" -> -86.09
                    "granada" -> -85.95
                    "león" -> -86.87
                    else -> -86.25
                }

                val newShipment = Shipment(
                    senderName = state.senderName,
                    recipientName = state.recipientName,
                    originAddress = state.originDepartment,
                    destinationAddress = state.destinationDepartment,
                    packageName = state.packageName,
                    status = "CREATED_PAID",
                    priceCordobas = priceD,
                    paymentStatus = "AUTHORIZED_PAGADITO",
                    paymentTransactionId = tokenGenerated,
                    latitude = initialLat,
                    longitude = initialLng,
                    isSyncedOffline = isOnline, // Local state caching when offline
                    verificationCode = trackingCode
                )
                
                repository.createShipment(newShipment)

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    paymentSuccessToken = tokenGenerated,
                    successGeneratedCode = trackingCode,
                    errorDisplayMessage = if (!isOnline) "¡Flete guardado en caché local! Se sincronizará automáticamente al tener señal Claro/Tigo." else null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorDisplayMessage = e.message ?: "Ocurrió un error inesperado al procesar."
                )
            }
        }
    }

    fun resetState() {
        _uiState.value = ShipmentCreationUiState()
    }

    private fun validateFieldsOrThrow(state: ShipmentCreationUiState) {
        if (state.senderName.trim().length < 3) {
            throw ShipmentCreationException.InvalidSenderNameException()
        }
        if (state.recipientName.trim().length < 3) {
            throw ShipmentCreationException.InvalidRecipientNameException()
        }
        if (state.packageName.trim().length < 3) {
            throw ShipmentCreationException.InvalidPackageDescriptionException()
        }
        val price = state.priceInputString.toDoubleOrNull()
        if (price == null || price < 50.0) {
            throw ShipmentCreationException.InvalidPriceException()
        }
    }
}
