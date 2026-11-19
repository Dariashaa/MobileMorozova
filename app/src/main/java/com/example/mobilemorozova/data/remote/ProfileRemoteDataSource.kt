package com.example.mobilemorozova.data.remote

import com.example.mobilemorozova.domain.model.UserProfile
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Сохранение профиля в public.profiles. Пользователь должен быть авторизован. */
class ProfileRemoteDataSource {
    private val supabase = SupabaseClientProvider.client

    suspend fun saveProfile(profile: UserProfile) {
        val payload = buildJsonObject {
            put("id", profile.id)
            put("email", profile.email)
            put("surname", profile.surname)
            put("first_name", profile.firstName)
            put("patronymic", profile.patronymic?.let(::JsonPrimitive) ?: JsonNull)
            put("birth_date", profile.birthDate)
            put("gender", profile.gender)
            put("driver_license_number", profile.driverLicenseNumber)
            put("driver_license_issue_date", profile.driverLicenseIssueDate)
            put("profile_photo_path", profile.profilePhotoPath?.let(::JsonPrimitive) ?: JsonNull)
            put("driver_license_photo_path", profile.driverLicensePhotoPath?.let(::JsonPrimitive) ?: JsonNull)
            put("passport_photo_path", profile.passportPhotoPath?.let(::JsonPrimitive) ?: JsonNull)
        }

        supabase.from("profiles").upsert(payload)
    }
}
