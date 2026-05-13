package com.aiagent.client.data.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Безопасное хранилище настроек с шифрованием через Android Keystore
 */
@Singleton
class SecureStorage @Inject constructor(
    context: Context
) {
    private val preferences = EncryptedSharedPreferences.create(
        context,
        "ai_agent_prefs",
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )
    
    companion object {
        private const val KEY_API_KEY = "api_key"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_MODEL = "model"
    }
    
    /**
     * Сохранить API ключ
     */
    fun saveApiKey(apiKey: String) {
        preferences.edit().putString(KEY_API_KEY, apiKey).apply()
        Timber.d("API ключ сохранён")
    }
    
    /**
     * Получить API ключ
     */
    fun getApiKey(): String? {
        return preferences.getString(KEY_API_KEY, null)
    }
    
    /**
     * Сохранить базовый URL
     */
    fun saveBaseUrl(baseUrl: String) {
        preferences.edit().putString(KEY_BASE_URL, baseUrl).apply()
        Timber.d("Базовый URL сохранён: $baseUrl")
    }
    
    /**
     * Получить базовый URL
     */
    fun getBaseUrl(): String {
        return preferences.getString(KEY_BASE_URL, "https://api.openai.com/v1") ?: "https://api.openai.com/v1"
    }
    
    /**
     * Сохранить модель
     */
    fun saveModel(model: String) {
        preferences.edit().putString(KEY_MODEL, model).apply()
        Timber.d("Модель сохранена: $model")
    }
    
    /**
     * Получить модель
     */
    fun getModel(): String {
        return preferences.getString(KEY_MODEL, "gpt-3.5-turbo") ?: "gpt-3.5-turbo"
    }
    
    /**
     * Проверить, настроено ли подключение
     */
    fun isConfigured(): Boolean {
        return !getApiKey().isNullOrEmpty()
    }
    
    /**
     * Очистить все настройки
     */
    fun clear() {
        preferences.edit().clear().apply()
        Timber.d("Настройки очищены")
    }
}
