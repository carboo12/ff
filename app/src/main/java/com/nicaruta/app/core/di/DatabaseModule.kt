package com.nicaruta.app.core.di

import android.content.Context
import com.nicaruta.app.data.AppDatabase
import com.nicaruta.app.data.CarrierDao
import com.nicaruta.app.data.ShipmentDao
import com.nicaruta.app.data.PaymentTransactionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        return AppDatabase.getDatabase(context)
    }

    @Provides
    @Singleton
    fun provideShipmentDao(
        database: AppDatabase
    ): ShipmentDao {
        return database.shipmentDao()
    }

    @Provides
    @Singleton
    fun provideCarrierDao(
        database: AppDatabase
    ): CarrierDao {
        return database.carrierDao()
    }

    @Provides
    @Singleton
    fun providePaymentTransactionDao(
        database: AppDatabase
    ): PaymentTransactionDao {
        return database.paymentTransactionDao()
    }
}
