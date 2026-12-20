package com.example.mobilemorozova.data.remote

import android.content.Context
import android.net.Uri
import com.example.mobilemorozova.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Supabase REST/Auth/Storage client. Uses only the publishable key in the Android app. */
class SupabaseRestClient(context: Context) {
    private val prefs = context.getSharedPreferences("supabase_session", Context.MODE_PRIVATE)
    private val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val apiKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
    val accessToken: String? get() = prefs.getString("access_token", null)
    val userId: String? get() = prefs.getString("user_id", null)
    private val refreshToken: String? get() = prefs.getString("refresh_token", null)

    companion object {
        private val refreshLock = Any()
    }
    suspend fun restoreSession(): Boolean = withContext(Dispatchers.IO) {
        if (userId.isNullOrBlank()) return@withContext false
        val expiry = prefs.getLong("expires_at", 0L)
        if (refreshToken.isNullOrBlank()) {
            return@withContext false
        }
        try {
            if (expiry == 0L || System.currentTimeMillis() / 1000 >= expiry - 60) {
                refreshSession()
            }
            true
        } catch (e: Exception) {
            android.util.Log.w("SUPABASE_AUTH", "Не удалось восстановить сессию", e)
            false
        }
    }

    private fun refreshSession(staleToken: String? = null) {
        synchronized(refreshLock) {
            if (staleToken != null && accessToken != staleToken) return
            val token = refreshToken ?: throw IllegalStateException("Сессия истекла. Войдите снова.")
            val response = JSONObject(request(
                "/auth/v1/token?grant_type=refresh_token", "POST",
                JSONObject().put("refresh_token", token).toString(),
                allowRefresh = false
            ))
            saveSession(response, userId)
        }
    }

    private fun validAccessToken(): String? {
        val token = accessToken ?: return null
        val expiry = prefs.getLong("expires_at", 0L)
        if (expiry > 0L && System.currentTimeMillis() / 1000 >= expiry - 60 && refreshToken != null) {
            refreshSession(token)
        }
        return accessToken
    }


    private fun request(
        path: String,
        method: String,
        body: String? = null,
        bearer: String? = null,
        contentType: String = "application/json",
        bytes: ByteArray? = null,
        extraHeaders: Map<String, String> = emptyMap(),
        allowRefresh: Boolean = true
    ): String {

        check(
            apiKey.isNotBlank() &&
                    apiKey != "REPLACE_WITH_PUBLISHABLE_KEY"
        ) {
            "Добавьте SUPABASE_PUBLISHABLE_KEY в local.properties."
        }

        val effectiveBearer = if (allowRefresh && bearer != null && bearer == accessToken) {
            validAccessToken()
        } else bearer

        val connection = (
                URL("$baseUrl$path").openConnection() as HttpURLConnection
                ).apply {

                instanceFollowRedirects = false

                requestMethod = method
                connectTimeout = 20000
                readTimeout = 20000

                setRequestProperty("apikey", apiKey)
                setRequestProperty(
                    "Authorization",
                    "Bearer ${effectiveBearer ?: apiKey}"
                )

                setRequestProperty("Content-Type", contentType)

                if (bytes != null || body != null) {
                    doOutput = true
                }

                extraHeaders.forEach { (key, value) ->
                    setRequestProperty(key, value)
                }
            }

        if (bytes != null) {
            connection.outputStream.use { output ->
                output.write(bytes)
            }
        } else if (body != null) {
            connection.outputStream.use { output ->
                output.write(body.toByteArray(Charsets.UTF_8))
            }
        }

        val code = connection.responseCode

        android.util.Log.d(
            "SUPABASE_HTTP",
            """
        METHOD: $method
        PATH: $path
        REQUEST CONTENT TYPE: ${connection.getRequestProperty("Content-Type")}
        RESPONSE CODE: $code
        """.trimIndent()
        )

        val stream = if (code in 200..299) {
            connection.inputStream
        } else {
            connection.errorStream
        }

        val response = stream?.bufferedReader()?.use {
            it.readText()
        }.orEmpty()

        connection.disconnect()

        if (code == 401 && allowRefresh && bearer != null &&
            refreshToken != null && !path.startsWith("/auth/v1/")) {
            refreshSession(effectiveBearer)
            return request(path, method, body, accessToken, contentType, bytes,
                extraHeaders, allowRefresh = false)
        }

        if (code !in 200..299) {

            val message = try {
                JSONObject(response).optString("msg")
                    .ifBlank {
                        JSONObject(response).optString("message")
                    }
                    .ifBlank {
                        response
                    }
            } catch (_: Exception) {
                response
            }

            throw IllegalStateException(
                """
            Ошибка Supabase: HTTP $code
            Метод: $method
            Адрес: $path
            Ответ сервера: $message
            """.trimIndent()
            )
        }

        return response
    }


    suspend fun signUp(email: String, password: String): String = withContext(Dispatchers.IO) {
        val json = JSONObject().put("email", email).put("password", password)
        val result = JSONObject(request("/auth/v1/signup", "POST", json.toString()))
        val user = result.optJSONObject("user") ?: result
        val id = user.optString("id")
        val session = result.optJSONObject("session")
        saveSession(result, id)
        id
    }

    suspend fun signIn(email: String, password: String) = withContext(Dispatchers.IO) {
        val result = JSONObject(request("/auth/v1/token?grant_type=password", "POST",
            JSONObject().put("email", email).put("password", password).toString()))
        saveSession(result, result.optJSONObject("user")?.optString("id"))
    }

    suspend fun saveProfile(profile: JSONObject) = withContext(Dispatchers.IO) {
        val id = userId ?: throw IllegalStateException("Сессия пользователя не найдена. Подтвердите email и войдите в аккаунт.")
        profile.put("id", id)
        request("/rest/v1/profiles", "POST", profile.toString(), accessToken,
            extraHeaders = mapOf("Prefer" to "resolution=merge-duplicates,return=minimal"))
    }

    suspend fun uploadPhoto(context: Context, uri: Uri, fileName: String): String = withContext(Dispatchers.IO) {
        val uid = userId ?: throw IllegalStateException("Нет активной сессии Supabase.")
        val token = accessToken ?: throw IllegalStateException("Нет токена авторизации.")
        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
        val data = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Не удалось прочитать выбранное изображение.")
        val path = "$uid/$fileName"
        request("/storage/v1/object/user-documents/$path", "POST", bearer = token,
            contentType = mime, bytes = data, extraHeaders = mapOf("x-upsert" to "true"))
        path
    }


    /** Загружает фото автомобиля в приватный bucket user-documents. Возвращает путь объекта. */
    suspend fun uploadCarPhoto(context: Context, uri: Uri, index: Int): String =
        withContext(Dispatchers.IO) {
            val uid = userId?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Не найден пользователь. Войдите в аккаунт.")
            val token = accessToken?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Нет активной сессии. Войдите в аккаунт.")

            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            if (mime !in setOf("image/jpeg", "image/png", "image/webp")) {
                throw IllegalArgumentException("Поддерживаются фотографии JPG, PNG и WebP.")
            }

            val data = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Не удалось прочитать выбранную фотографию.")
            if (data.size > 10 * 1024 * 1024) {
                throw IllegalArgumentException("Размер фотографии не должен превышать 10 МБ.")
            }

            val extension = when (mime) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                else -> "jpg"
            }
            val path = "$uid/cars/${java.util.UUID.randomUUID()}_$index.$extension"

            request(
                path = "/storage/v1/object/user-documents/$path",
                method = "POST",
                bearer = token,
                contentType = mime,
                bytes = data,
                extraHeaders = mapOf("x-upsert" to "false")
            )
            path
        }

    /** Создаёт автомобиль. price_per_day не передаётся — применяется DEFAULT 2500 из БД. */
    suspend fun createCar(
        address: String,
        year: Int,
        brand: String,
        model: String,
        transmission: String,
        mileage: Int,
        description: String,
        photoPaths: List<String>
    ): String = withContext(Dispatchers.IO) {
        val uid = userId?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Не найден пользователь. Войдите в аккаунт.")
        val token = accessToken?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Нет активной сессии. Войдите в аккаунт.")
        require(photoPaths.isNotEmpty()) { "Добавьте хотя бы одну фотографию автомобиля." }

        val body = JSONObject()
            .put("owner_id", uid)
            .put("address", address)
            .put("year", year)
            .put("brand", brand)
            .put("model", model)
            .put("transmission", transmission)
            .put("mileage", mileage)
            .put("description", description)
            .put("image_url", photoPaths.first())
            .put("image_urls", org.json.JSONArray(photoPaths))
            .put("is_available", true)

        val response = request(
            path = "/rest/v1/cars?select=id",
            method = "POST",
            body = body.toString(),
            bearer = token,
            extraHeaders = mapOf("Prefer" to "return=representation")
        )
        val rows = org.json.JSONArray(response)
        if (rows.length() == 0) {
            throw IllegalStateException("Автомобиль не был возвращён Supabase после сохранения.")
        }
        rows.getJSONObject(0).getString("id")
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        try {
            accessToken?.let { request("/auth/v1/logout", "POST", bearer = it, allowRefresh = false) }
        } finally {
            prefs.edit().clear().apply()
        }
    }

    suspend fun fetchCurrentUserId(access: String): String = withContext(Dispatchers.IO) {
        val result = JSONObject(request("/auth/v1/user", "GET", bearer = access))
        val uid = result.optString("id")
        if (uid.isBlank()) throw IllegalStateException("Supabase не вернул идентификатор пользователя.")
        uid
    }

    fun saveOAuthTokens(access: String, uid: String, refresh: String?, expiresIn: Long?) {
        val editor = prefs.edit().putString("access_token", access).putString("user_id", uid)
        if (!refresh.isNullOrBlank()) editor.putString("refresh_token", refresh)
        if (expiresIn != null && expiresIn > 0) {
            editor.putLong("expires_at", System.currentTimeMillis() / 1000 + expiresIn)
        }
        editor.apply()
    }

    private fun saveSession(json: JSONObject?, fallbackId: String?) {
        if (json == null) return
        val token = json.optString("access_token")
        val uid = json.optJSONObject("user")?.optString("id")?.takeIf { it.isNotBlank() } ?: fallbackId
        val editor = prefs.edit()
        if (token.isNotBlank()) editor.putString("access_token", token)
        if (!uid.isNullOrBlank()) editor.putString("user_id", uid)
        val refresh = json.optString("refresh_token")
        if (refresh.isNotBlank()) editor.putString("refresh_token", refresh)
        val expiresIn = json.optLong("expires_in", 0L)
        if (expiresIn > 0L) editor.putLong("expires_at", System.currentTimeMillis() / 1000 + expiresIn)
        editor.apply()
    }

    suspend fun testConnection(): String =
        withContext(Dispatchers.IO) {

            val response = request(
                path = "/auth/v1/settings",
                method = "GET"
            )

            "Соединение с Supabase успешно!"
        }

    suspend fun getCarDetails(id: String): JSONObject = withContext(Dispatchers.IO) {
        val response = request("/rest/v1/cars?id=eq.${Uri.encode(id)}&select=*", "GET", bearer = accessToken)
        val array = org.json.JSONArray(response)
        if (array.length() == 0) throw IllegalStateException("Автомобиль не найден")
        array.getJSONObject(0)
    }

    suspend fun getCars(query: String? = null): List<JSONObject> = withContext(Dispatchers.IO) {
        val filter = if (query.isNullOrBlank()) "" else
            "&or=(brand.ilike.*${Uri.encode(query)}*,model.ilike.*${Uri.encode(query)}*)"
        val response = request(
            "/rest/v1/cars?select=id,brand,model,price_per_day,transmission,fuel_type,image_url,address,is_available&is_available=eq.true&order=created_at.desc$filter",
            "GET",
            bearer = accessToken
        )
        val array = org.json.JSONArray(response)
        (0 until array.length()).map { array.getJSONObject(it) }
    }

    suspend fun getMyProfile(): JSONObject = withContext(Dispatchers.IO) {
        val id = userId ?: throw IllegalStateException("Не найден идентификатор пользователя.")
        val response = request(
            "/rest/v1/profiles?id=eq.${Uri.encode(id)}&select=*",
            "GET",
            bearer = accessToken
        )
        val array = org.json.JSONArray(response)
        if (array.length() == 0) throw IllegalStateException("Профиль пользователя не найден.")
        array.getJSONObject(0)
    }

    suspend fun updatePassword(newPassword: String) = withContext(Dispatchers.IO) {
        val token = accessToken ?: throw IllegalStateException("Нет активной сессии.")
        request(
            "/auth/v1/user",
            "PUT",
            JSONObject().put("password", newPassword).toString(),
            token
        )
    }

    suspend fun updateProfilePhoto(path: String) = withContext(Dispatchers.IO) {
        val id = userId ?: throw IllegalStateException("Не найден идентификатор пользователя.")
        val body = JSONObject().put("profile_photo_path", path)
        request(
            "/rest/v1/profiles?id=eq.${Uri.encode(id)}",
            "PATCH",
            body.toString(),
            accessToken,
            extraHeaders = mapOf("Prefer" to "return=minimal")
        )
    }

    suspend fun createBooking(carId: String, startDate: String, endDate: String,
                              totalPrice: Double, insurancePrice: Double, deposit: Double) =
        withContext(Dispatchers.IO) {
            val uid = userId ?: throw IllegalStateException("Войдите в аккаунт, чтобы оформить бронирование.")
            val body = JSONObject()
                .put("user_id", uid)
                .put("car_id", carId)
                .put("start_date", startDate)
                .put("end_date", endDate)
                .put("total_price", totalPrice)
                .put("insurance_price", insurancePrice)
                .put("deposit", deposit)
                .put("status", "active")
            request("/rest/v1/bookings", "POST", body.toString(), accessToken,
                extraHeaders = mapOf("Prefer" to "return=minimal"))
        }

    suspend fun cancelBooking(id: String) = withContext(Dispatchers.IO) {
        val uid = userId ?: error("Нет активной сессии")
        val result = request("/rest/v1/bookings?id=eq.${Uri.encode(id)}&user_id=eq.${Uri.encode(uid)}&status=eq.active", "PATCH",
            JSONObject().put("status", "cancelled").toString(), accessToken,
            extraHeaders = mapOf("Prefer" to "return=representation"))
        check(org.json.JSONArray(result).length() == 1) { "Бронирование уже изменено или недоступно" }
    }

    suspend fun getMyBookings(): List<JSONObject> = withContext(Dispatchers.IO) {
        val uid = userId ?: throw IllegalStateException("Не найден пользователь.")
        val response = request(
            "/rest/v1/bookings?user_id=eq.${Uri.encode(uid)}&select=id,car_id,start_date,end_date,total_price,insurance_price,deposit,status,cars(brand,model,image_url,address)&order=created_at.desc",
            "GET", bearer = accessToken
        )
        val array = org.json.JSONArray(response)
        (0 until array.length()).map { array.getJSONObject(it) }
    }

    suspend fun getSignedPhotoUrl(path: String): String = withContext(Dispatchers.IO) {
        val token = accessToken ?: throw IllegalStateException("Нет активной сессии.")
        val response = JSONObject(
            request(
                "/storage/v1/object/sign/user-documents/${Uri.encode(path).replace("%2F", "/")}",
                "POST",
                JSONObject().put("expiresIn", 3600).toString(),
                token
            )
        )
        val signedPath = response.optString("signedURL")
        if (signedPath.isBlank()) {
            throw IllegalStateException("Supabase Storage не вернул ссылку на фотографию.")
        }
        when {
            signedPath.startsWith("https://") || signedPath.startsWith("http://") -> signedPath
            signedPath.startsWith("/storage/v1/") -> "$baseUrl$signedPath"
            signedPath.startsWith("/object/") -> "$baseUrl/storage/v1$signedPath"
            else -> "$baseUrl/storage/v1/${signedPath.trimStart('/')}"
        }
    }

}
