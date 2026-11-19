package com.example.mobilemorozova.presentation.main

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.mobilemorozova.domain.model.Car
import com.example.mobilemorozova.presentation.booking.BookingActivity
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

class CarDetailsActivity : AppCompatActivity() {
    private lateinit var car: Car
    private val prefs by lazy { getSharedPreferences("car_favorites", MODE_PRIVATE) }
    private fun favoriteKey() = "car_${car.id}"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        car = Car.fromJson(JSONObject(intent.getStringExtra(EXTRA_CAR) ?: "{}"))
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(24, 20, 24, 24)
            setBackgroundColor(-1)
        }
        val back = TextView(this).apply { text = "‹   Детали автомобиля"; textSize = 21f; setTextColor(0xFF263044.toInt()) }
        back.setOnClickListener { finish() }
        root.addView(back)
        val image = TextView(this).apply {
            text = "DRIVENEXT"; textSize = 22f; gravity = Gravity.CENTER
            setBackgroundColor(0xFFF1EFF8.toInt())
        }
        root.addView(image, LinearLayout.LayoutParams(-1, 190).apply { topMargin = 24 })
        root.addView(TextView(this).apply { text = car.title; textSize = 24f; setTextColor(0xFF263044.toInt()); setPadding(0,20,0,8) })
        root.addView(TextView(this).apply {
            text = listOf(car.transmission, car.fuelType).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Характеристики не указаны" }
            textSize = 16f; setTextColor(0xFF777783.toInt())
        })
        root.addView(TextView(this).apply {
            text = "${NumberFormat.getNumberInstance(Locale("ru","RU")).format(car.pricePerDay)} ₽ / сутки"
            textSize = 21f; setTextColor(0xFF5D3B91.toInt()); setPadding(0,18,0,8)
        })
        root.addView(TextView(this).apply {
            text = car.address.ifBlank { "Адрес уточняется после подтверждения бронирования" }
            textSize = 15f; setTextColor(0xFF555555.toInt()); setPadding(0,8,0,8)
        })
        val favorite = Button(this).apply { text = if (prefs.getBoolean(favoriteKey(), false)) "♥ В избранном" else "♡ В избранное" }
        favorite.setOnClickListener {
            val next = !prefs.getBoolean(favoriteKey(), false)
            prefs.edit().putBoolean(favoriteKey(), next).apply()
            favorite.text = if (next) "♥ В избранном" else "♡ В избранное"
        }
        root.addView(favorite, LinearLayout.LayoutParams(-1, 52).apply { topMargin = 20 })
        val book = Button(this).apply { text = "Забронировать" }
        book.setOnClickListener { startActivity(Intent(this, BookingActivity::class.java).putExtra(BookingActivity.EXTRA_CAR, intent.getStringExtra(EXTRA_CAR))) }
        root.addView(book, LinearLayout.LayoutParams(-1, 52).apply { topMargin = 12 })
        setContentView(root)
    }
    companion object { const val EXTRA_CAR = "car_json" }
}
