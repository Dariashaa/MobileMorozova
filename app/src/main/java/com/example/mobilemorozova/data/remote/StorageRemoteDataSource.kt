package com.example.mobilemorozova.data.remote

import android.content.Context
import android.net.Uri
import io.github.jan.supabase.storage.storage
import java.util.UUID

/** Загрузка файлов в приватный bucket user-documents. */
class StorageRemoteDataSource(context: Context) {
    private val appContext = context.applicationContext
    private val supabase = SupabaseClientProvider.client
    private val bucket = "user-documents"

    /** documentType: profile, license или passport. Возвращает путь в Storage. */
    suspend fun uploadPhoto(
        userId: String,
        uri: Uri,
        documentType: String
    ): String {
        require(documentType in setOf("profile", "license", "passport")) {
            "Неизвестный тип фотографии: $documentType"
        }

        val bytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalArgumentException("Не удалось открыть выбранную фотографию")

        val mimeType = appContext.contentResolver.getType(uri) ?: "image/jpeg"
        val extension = when (mimeType) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        val path = "$userId/$documentType/${UUID.randomUUID()}.$extension"

        supabase.storage.from(bucket).upload(path, bytes) {
            upsert = false
        }
        return path
    }
}
