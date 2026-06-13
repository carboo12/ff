package com.nicaruta.app.core.exception

import java.io.IOException

/**
 * Sealed exception hierarchy representing domain-specific errors in NicaRuta Compartida.
 * Handles database (Room), network (Pagadito API, Firestore), permission, and validation errors.
 */
sealed class NicaRutaException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause) {

    /**
     * Represents a cellular network failure or Pagadito API connection issue.
     * Often related to rural coverage failure in Nicaragua (Claro/Tigo).
     */
    class NetworkException(
        message: String,
        val errorCode: Int? = null,
        cause: Throwable? = null
    ) : NicaRutaException(message, cause)

    /**
     * Represents local Room SQL SQLite query or schema error.
     */
    class DatabaseException(
        message: String,
        cause: Throwable? = null
    ) : NicaRutaException(message, cause)

    /**
     * Represents a permission block (e.g. Firebase Auth custom claim validation failure).
     */
    class AccessDeniedException(
        message: String,
        cause: Throwable? = null
    ) : NicaRutaException(message, cause)

    /**
     * Represents validation errors (e.g. invalid QR Code scanned offline, mismatching codes).
     */
    class ValidationException(
        message: String
    ) : NicaRutaException(message)

    /**
     * Represents Pagadito processing failures (insufficient funds, payment gateway reject).
     */
    class PaymentException(
        message: String,
        val transactionId: String? = null,
        cause: Throwable? = null
    ) : NicaRutaException(message, cause)
}

/**
 * Repository Error Interceptor to catch native exceptions and map them to our sealed hierarchy.
 * Integrated into Hilt for dependency injection to ensure repository actions go through a centralized mapping.
 */
class RepositoryErrorInterceptor {

    /**
     * Wrapper function to intercept and map errors.
     */
    inline fun <T> runCatchingMapped(block: () -> T): T {
        return try {
            block()
        } catch (e: NicaRutaException) {
            throw e
        } catch (e: android.database.sqlite.SQLiteException) {
            throw NicaRutaException.DatabaseException("Falla en la base de datos Room local: ${e.message}", e)
        } catch (e: IOException) {
            throw NicaRutaException.NetworkException("Falla de red Claro/Tigo en carretera rural nicaragüense", cause = e)
        } catch (e: SecurityException) {
            throw NicaRutaException.AccessDeniedException("Acceso restringido por Firebase Custom Claims o permisos locales", e)
        } catch (e: Exception) {
            throw NicaRutaException.NetworkException("Error desconocido detectado: ${e.message}", cause = e)
        }
    }
}
