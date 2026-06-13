package com.nicaruta.app.core.di

import com.nicaruta.app.core.data.FirebaseEmulator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    @Provides
    @Singleton
    fun provideFirebaseEmulator(@dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context): FirebaseEmulator {
        return FirebaseEmulator(context)
    }
}
