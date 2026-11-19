package com.example.mobilemorozova.data.repository

import android.content.Context
import android.net.Uri
import com.example.mobilemorozova.data.remote.AuthRemoteDataSource
import com.example.mobilemorozova.data.remote.ProfileRemoteDataSource
import com.example.mobilemorozova.data.remote.StorageRemoteDataSource
import com.example.mobilemorozova.domain.model.UserProfile
import com.example.mobilemorozova.domain.repository.AuthRepository

/** Реализация доменного репозитория поверх Supabase DataSource. */
class AuthRepositoryImpl(context: Context) : AuthRepository {
    private val auth = AuthRemoteDataSource()
    private val profiles = ProfileRemoteDataSource()
    private val storage = StorageRemoteDataSource(context.applicationContext)

    override suspend fun register(email: String, password: String) {
        auth.signUp(email, password)
    }

    override suspend fun login(email: String, password: String): String {
        auth.signIn(email, password)
        return auth.currentUserId()
            ?: throw IllegalStateException(
                "Supabase не вернул активную сессию. Проверьте подтверждение email в настройках Auth."
            )
    }

    override suspend fun saveProfile(profile: UserProfile) {
        profiles.saveProfile(profile)
    }

    override suspend fun uploadPhoto(
        userId: String,
        uri: Uri,
        documentType: String
    ): String = storage.uploadPhoto(userId, uri, documentType)

    override suspend fun logout() {
        auth.signOut()
    }
}
