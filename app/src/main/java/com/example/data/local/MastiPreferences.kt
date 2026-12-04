package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mastiDataStore by preferencesDataStore(name = "masti_world_prefs")

class MastiPreferences(private val context: Context) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val REMEMBER_ME = booleanPreferencesKey("remember_me")
        val REMEMBERED_EMAIL = stringPreferencesKey("remembered_email")
    }

    val onboardingCompleted: Flow<Boolean> = context.mastiDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_COMPLETED] ?: false
    }

    val rememberMeEnabled: Flow<Boolean> = context.mastiDataStore.data.map { prefs ->
        prefs[Keys.REMEMBER_ME] ?: true
    }

    val rememberedEmail: Flow<String> = context.mastiDataStore.data.map { prefs ->
        prefs[Keys.REMEMBERED_EMAIL] ?: ""
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.mastiDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun saveRememberMe(enabled: Boolean, email: String) {
        context.mastiDataStore.edit { prefs ->
            prefs[Keys.REMEMBER_ME] = enabled
            prefs[Keys.REMEMBERED_EMAIL] = if (enabled) email.trim().take(120) else ""
        }
    }
}
