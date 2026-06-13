package com.nicaruta.app.core.auth

import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface AuthRepository {
    val currentSession: Flow<UserSession?>
    suspend fun login(email: String, password: String, expectedRole: AuthRole): Result<FirebaseUserToken>
    suspend fun logout(): Result<Unit>
}

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val sessionManager: SessionManager
) : AuthRepository {

    override val currentSession: Flow<UserSession?> = sessionManager.userSessionFlow

    override suspend fun login(email: String, password: String, expectedRole: AuthRole): Result<FirebaseUserToken> {
        return try {
            val token = FirebaseCustomClaimsAuth.loginAndFetchCustomClaims(email, password, expectedRole)
            sessionManager.saveSession(
                UserSession(
                    uid = token.uid,
                    email = token.email,
                    role = expectedRole.name,
                    idToken = token.idTokenString
                )
            )
            Result.success(token)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout(): Result<Unit> {
        return try {
            FirebaseCustomClaimsAuth.logout()
            sessionManager.clearSession()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
