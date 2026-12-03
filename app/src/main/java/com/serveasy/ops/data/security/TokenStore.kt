package com.serveasy.ops.data.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import javax.inject.Inject

class TokenStore
    @Inject
    constructor(context: Context) {
        private val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)

        private val prefs =
            EncryptedSharedPreferences.create(
                "serveeasy_secure_prefs",
                masterKeyAlias,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )

        fun saveToken(token: String) {
            prefs.edit().putString(KEY_TOKEN, token).apply()
        }

        fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

        fun clearToken() {
            prefs.edit().remove(KEY_TOKEN).apply()
        }

        fun hasToken(): Boolean = getToken() != null

        fun saveRole(role: String) {
            prefs.edit().putString(KEY_ROLE, role).apply()
        }

        fun getRole(): String? = prefs.getString(KEY_ROLE, null)

        fun clearRole() {
            prefs.edit().remove(KEY_ROLE).apply()
        }

        companion object {
            private const val KEY_TOKEN = "auth_token"
            private const val KEY_ROLE = "user_role"
        }
    }
