package com.example.mobilemorozova.domain.repository

import android.net.Uri
import com.example.mobilemorozova.domain.model.UserProfile

interface AuthRepository {
    suspend fun register(email: String, password: String)
    suspend fun login(email: String, password: String): String
    suspend fun saveProfile(profile: UserProfile)
    suspend fun uploadPhoto(userId: String, uri: Uri, documentType: String): String
    suspend fun logout()
}
