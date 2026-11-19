package com.example.mobilemorozova.domain.model

/** Данные профиля, соответствующие столбцам public.profiles в Supabase. */
data class UserProfile(
    val id: String,
    val email: String,
    val surname: String,
    val firstName: String,
    val patronymic: String?,
    /** Даты передаются в формате ISO: yyyy-MM-dd. */
    val birthDate: String,
    val gender: String,
    val driverLicenseNumber: String,
    /** Даты передаются в формате ISO: yyyy-MM-dd. */
    val driverLicenseIssueDate: String,
    val profilePhotoPath: String? = null,
    val driverLicensePhotoPath: String? = null,
    val passportPhotoPath: String? = null
)
