package com.nicaruta.app.core.di

import com.nicaruta.app.core.data.FirebaseEmulator
import com.nicaruta.app.core.exception.RepositoryErrorInterceptor
import com.nicaruta.app.data.AppDatabase
import com.nicaruta.app.data.ShipmentRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideRepositoryErrorInterceptor(): RepositoryErrorInterceptor {
        return RepositoryErrorInterceptor()
    }

    @Provides
    @Singleton
    fun provideShipmentRepository(
        database: AppDatabase,
        firebaseEmulator: FirebaseEmulator,
        validationService: com.nicaruta.app.core.validation.TransactionValidationService,
        errorInterceptor: RepositoryErrorInterceptor
    ): ShipmentRepository {
        return ShipmentRepository(database, firebaseEmulator, validationService, errorInterceptor)
    }
}
