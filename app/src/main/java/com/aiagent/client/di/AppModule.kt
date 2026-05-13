package com.aiagent.client.di

import android.content.Context
import com.aiagent.client.data.security.SecureStorage
import com.google.dagger.Module
import com.google.dagger.Provides
import com.google.dagger.hilt.InstallIn
import com.google.dagger.hilt.android.qualifiers.ApplicationContext
import com.google.dagger.hilt.components.SingletonComponent
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Модуль DI для предоставления зависимостей приложения
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    
    @Provides
    @Singleton
    fun provideSecureStorage(@ApplicationContext context: Context): SecureStorage {
        return SecureStorage(context)
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    
    @Binds
    @Singleton
    abstract fun bindAiRepository(
        impl: com.aiagent.client.data.repository.AiRepositoryImpl
    ): com.aiagent.client.domain.repository.AiRepository
}
