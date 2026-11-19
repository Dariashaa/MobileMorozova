package com.example.mobilemorozova.domain.model

import org.json.JSONObject

data class Car(
    val id: String,
    val brand: String,
    val model: String,
    val pricePerDay: Double,
    val transmission: String,
    val fuelType: String,
    val imageUrl: String?,
    val address: String = ""
) {
    val title: String get() = "$brand $model"

    companion object {
        fun fromJson(json: JSONObject) = Car(
            id = json.optString("id"),
            brand = json.optString("brand"),
            model = json.optString("model"),
            pricePerDay = json.optDouble("price_per_day", 0.0),
            transmission = json.optString("transmission").takeUnless { it == "null" }.orEmpty(),
            fuelType = json.optString("fuel_type").takeUnless { it == "null" }.orEmpty(),
            imageUrl = json.optString("image_url").takeIf { it.isNotBlank() && it != "null" },
            address = json.optString("address").takeUnless { it == "null" }.orEmpty()
        )
    }
}
