package com.nicaruta.app.core.validation

import com.nicaruta.app.core.exception.NicaRutaException
import com.nicaruta.app.data.Shipment
import com.nicaruta.app.data.Carrier
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionValidationService @Inject constructor() {

    private val playaditoPaymentRegex = Regex("^PAG-[0-9]{5}-MGA$")

    /**
     * Validates a Shipment's integrity BEFORE syncing to the centralized Firestore database.
     * Throws NicaRutaException.ValidationException if any business rule is violated.
     */
    fun validateShipmentForSync(shipment: Shipment, assignedCarrier: Carrier? = null) {
        // 1. Participant name length validations
        if (shipment.senderName.trim().length < 3) {
            throw NicaRutaException.ValidationException(
                "Error de Integridad: El nombre del remitente ('${shipment.senderName}') debe tener al menos 3 caracteres."
            )
        }
        if (shipment.recipientName.trim().length < 3) {
            throw NicaRutaException.ValidationException(
                "Error de Integridad: El nombre del destinatario ('${shipment.recipientName}') debe tener al menos 3 caracteres."
            )
        }

        // 2. Package description must not be blank
        if (shipment.packageName.trim().length < 3) {
            throw NicaRutaException.ValidationException(
                "Error de Integridad: La descripción del paquete ('${shipment.packageName}') es inválida o demasiado corta."
            )
        }

        // 3. Coordinate bounds validation - Must be strictly within the sovereign territory of Nicaragua
        // Latitude limits: 10.5 to 15.1 degrees North
        // Longitude limits: -87.8 to -82.5 degrees West
        val lat = shipment.latitude
        val lng = shipment.longitude
        if (lat !in 10.5..15.1 || lng !in -87.8..-82.5) {
            throw NicaRutaException.ValidationException(
                "Soberanía Territorial Fallida: Coordenadas (${lat}, ${lng}) están fuera de Nicaragua. Registro bloqueado por seguridad de fletes."
            )
        }

        // 4. Minimum pricing threshold checks
        if (shipment.priceCordobas < 50.0) {
            throw NicaRutaException.ValidationException(
                "Inconsistencia Tarifaria: El costo estimado (C$ ${shipment.priceCordobas}) no cumple con la tarifa base mínima de C$ 50."
            )
        }

        // 5. Origin and destination must be distinct
        if (shipment.originAddress.trim().equals(shipment.destinationAddress.trim(), ignoreCase = true)) {
            throw NicaRutaException.ValidationException(
                "Inconsistencia de Ruta: El origen (${shipment.originAddress}) y el destino (${shipment.destinationAddress}) no pueden ser idénticos."
            )
        }

        // 6. Security & Payment Token integrity checking
        if (shipment.status == "CREATED_PAID" || shipment.paymentStatus == "AUTHORIZED_PAGADITO") {
            val txId = shipment.paymentTransactionId
            if (txId == null) {
                throw NicaRutaException.ValidationException(
                    "Error de Pago: El envío está marcado como pagado pero no tiene ID de transacción financiera asociada."
                )
            }
            if (!playaditoPaymentRegex.matches(txId)) {
                throw NicaRutaException.ValidationException(
                    "Error de Tarjeta/Red: El ID de transacción '$txId' no posee el formato de verificación y hash checksum de Pagadito S2S Nicaragüense (PAG-XXXXX-MGA)."
                )
            }
        }

        // 7. KYC verification compliance for high-value freights
        // Shipments greater than or equal to C$ 1000 MGA represent high liability, requiring carrier verification.
        if (shipment.priceCordobas >= 1000.0 && shipment.carrierId != null) {
            if (assignedCarrier != null && !assignedCarrier.isKycVerified) {
                throw NicaRutaException.ValidationException(
                    "Alerta de Cumplimiento: Flete de alto valor (C$ ${shipment.priceCordobas}) requiere asignación a un transportista verificado por KYC de la DGI/MTI. '${assignedCarrier.name}' no está verificado."
                )
            }
        }
    }
}
