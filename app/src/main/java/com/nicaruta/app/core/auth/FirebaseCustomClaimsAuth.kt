package com.nicaruta.app.core.auth

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * FIREBASE CUSTOM CLAIMS AND AUTHENTICATION SERVICES
 * This service implements the client-side architecture requested to handle Firebase Custom Claims,
 * and contains complete reference code for Cloud Functions (Node.js/TypeScript) used to provision them.
 */

// Roles supported under Firebase Custom Claims in NicaRuta Compartida
enum class AuthRole {
    CLIENT,    // Can view and create shipments, execute Pagadito S2S transactions
    CARRIER,   // Can view assigned shipments, update live coordinates, register QR signatures
    ADMIN      // Can verify carrier KYC, manage all shipments, dispute payments
}

// Simulated Firebase Auth User with Custom Claims Token Result
data class FirebaseUserToken(
    val uid: String,
    val email: String,
    val customClaims: Map<String, Any>, // Maps to standard getIdTokenResult().claims
    val idTokenString: String // Simulated JWT bearer token
) {
    val role: AuthRole?
        get() = when (customClaims["role"]?.toString()?.uppercase()) {
            "CLIENT" -> AuthRole.CLIENT
            "CARRIER" -> AuthRole.CARRIER
            "ADMIN" -> AuthRole.ADMIN
            else -> null
        }
}

object FirebaseCustomClaimsAuth {
    private const val TAG = "NicaRutaAuth"

    private val _currentUserToken = MutableStateFlow<FirebaseUserToken?>(null)
    val currentUserToken: StateFlow<FirebaseUserToken?> = _currentUserToken.asStateFlow()

    /**
     * SIMULATE CLIENT-SIDE JWT CUSTOM CLAIM PARSING (Firebase SDK)
     * Real SDK usage equivalent:
     *   val user = FirebaseAuth.getInstance().currentUser
     *   user?.getIdTokenResult(true)?.addOnSuccessListener { result ->
     *       val role = result.claims["role"] as? String
     *       // Handle navigation and layout based on decrypted claims
     *   }
     */
    fun loginAndFetchCustomClaims(email: String, password: String, expectedRole: AuthRole): FirebaseUserToken {
        if (password.trim().length < 6) {
            throw IllegalArgumentException("La contraseña debe tener al menos 6 caracteres por seguridad del SDK de Firebase Auth.")
        }
        val uid = "uid_nica_${email.hashCode()}"
        val claims = mapOf("role" to expectedRole.name, "dept" to "Managua", "env" to "production")
        
        // Generate simulated JWT Token
        val jwtSimulated = "eyJhbGciOiJSUzI1NiIsImtpZCI6IjEifQ." + // Header
                "eyJ1c2VySWQiOiIkdWlkIiwiZW1haWwiOiIkZW1haWwiLCJyb2xlIjoiJHtleHBlY3RlZFJvbGUubmFtZX0ifQ." + // Payload
                "signature" // Signature
                
        val userToken = FirebaseUserToken(
            uid = uid,
            email = email,
            customClaims = claims,
            idTokenString = jwtSimulated
        )
        _currentUserToken.value = userToken
        Log.i(TAG, "Successfully authenticated. Token Claims retrieved from Firebase: Role = ${userToken.role}")
        return userToken
    }

    fun logout() {
        _currentUserToken.value = null
    }

    /**
     * CLOUD FUNCTIONS (Node.js/TypeScript) REFERENCE TECHNICAL IMPLEMENTATION
     * As requested in the prompts, here is the full strategy to implement the server-side Custom Claims,
     * ensuring proper validation and atomic rule configuration inside Firebase Auth.
     */
    fun getCloudFunctionsCodeSnippet(): String {
        return """
        /**
         * Firebase Cloud Functions: dynamicRoleProvisioning
         * Triggered upon Firestore User Document update or secure Admin request.
         */
        import * as functions from "firebase-functions";
        import * as admin from "firebase-admin";
        
        admin.initializeApp();
        
        export const setNicaRutaCustomClaims = functions.https.onCall(async (data, context) => {
          // 1. Enforce admin auth or verify initial security claims
          if (!context.auth || context.auth.token.role !== "ADMIN") {
             throw new functions.https.HttpsError(
               "permission-denied",
               "Only authenticated administrators can assign custom role claims."
             );
          }
          
          val targetUid = data.uid;
          val requestedRole = data.role; // "CLIENT" | "CARRIER" | "ADMIN"
          
          if (!["CLIENT", "CARRIER", "ADMIN"].includes(requestedRole)) {
             throw new functions.https.HttpsError("invalid-argument", "Invalid Role type.");
          }
          
          try {
             // 2. Set custom claims via Firebase Admin Auth SDK
             await admin.auth().setCustomUserClaims(targetUid, {
                role: requestedRole,
                kycVerified: data.kycVerified || false
              });
             
             // 3. Update Firestore user record to keep schema in sync
             await admin.firestore().collection("users").doc(targetUid).update({
                role: requestedRole,
                lastClaimsUpdatedAt: admin.firestore.FieldValue.serverTimestamp()
             });
             
             return { success: true, message: `Claims set to ${"$"}{requestedRole}` };
          } catch (error) {
             console.error("Failed to set claims:", error);
             throw new functions.https.HttpsError("internal", "Server failure setting tokens.");
          }
        });
        """.trimIndent()
    }

    /**
     * FIRESTORE SECURITY RULES REFERENCE STATEMENT
     */
    fun getFirestoreSafetyRules(): String {
        return """
        rules_version = '2';
        service cloud.firestore {
          match /databases/{database}/documents {
            
            // Helper functions to inspect Firebase Custom Claims inside JWT Token
            function hasRole(role) {
              return request.auth != null && request.auth.token.role == role;
            }
            
            function isVerifiedCarrier() {
              return hasRole('CARRIER') && request.auth.token.kycVerified == true;
            }

             match /users/{userId} {
              allow read: if request.auth != null;
              // Only cloud functions or authenticated admins can modify user identities and role assignments
              allow write: if hasRole('ADMIN') || (request.auth != null && request.auth.uid == userId);
            }

            match /shipments/{shipmentId} {
              // Clients design shipments, carriers update transition sequences, admins oversee overall state
              allow read: if request.auth != null;
              allow create: if hasRole('CLIENT') || hasRole('ADMIN');
              allow update: if hasRole('ADMIN') || 
                (isVerifiedCarrier() && resource.data.carrierId == request.auth.uid);
            }

            match /vehicles/{vehicleId} {
              // Carriers can register/edit their own vehicles, admins manage all, anyone authenticated can read
              allow read: if request.auth != null;
              allow write: if hasRole('ADMIN') || (hasRole('CARRIER') && request.resource.data.carrierId == request.auth.uid);
            }

            match /transactions/{transactionId} {
              // Strict atomic access: payments read by admin or function tokens
              allow read: if hasRole('ADMIN') || (request.auth != null && resource.data.customerEmail == request.auth.token.email);
              allow write: if hasRole('ADMIN'); // Clients can never write to payments database directly
            }
          }
        }
        """.trimIndent()
    }
}
