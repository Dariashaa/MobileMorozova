package com.example.mobilemorozova.presentation.main

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.mobilemorozova.R
import com.example.mobilemorozova.databinding.ActivityCarDetailsBinding
import com.example.mobilemorozova.data.remote.SupabaseRestClient
import com.example.mobilemorozova.data.local.AppDatabase
import com.example.mobilemorozova.data.local.FavoriteCarEntity
import com.example.mobilemorozova.domain.model.Car
import com.example.mobilemorozova.presentation.booking.BookingActivity
import com.example.mobilemorozova.presentation.booking.MyBookingsActivity
import com.example.mobilemorozova.presentation.settings.SettingsActivity
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

class CarDetailsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCarDetailsBinding
    private lateinit var car: Car
    private val supabase by lazy { SupabaseRestClient(this) }
    private val favoriteDao by lazy { AppDatabase.getInstance(this).favoriteCarDao() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCarDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val raw = intent.getStringExtra(EXTRA_CAR)
        val json = runCatching { JSONObject(raw.orEmpty()) }.getOrNull()
        if (json == null || json.optString("id").isBlank()) {
            Toast.makeText(this, "Автомобиль не найден", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        car = Car.fromJson(json)
        showCar(json)
        loadFavoriteState()
        binding.btnBack.setOnClickListener { finish() }
        binding.btnFavorite.setOnClickListener {
            binding.btnFavorite.isEnabled = false
            lifecycleScope.launch {
                try {
                    val isFavorite = withContext(Dispatchers.IO) {
                        if (favoriteDao.isFavorite(car.id)) {
                            favoriteDao.deleteById(car.id)
                            false
                        } else {
                            favoriteDao.insert(
                                FavoriteCarEntity(
                                    car.id,
                                    car.brand,
                                    car.model,
                                    car.pricePerDay,
                                    car.transmission,
                                    car.fuelType,
                                    car.imageUrl,
                                    car.address
                                )
                            )
                            true
                        }
                    }
                    setFavoriteIcon(isFavorite)
                } catch (e: Exception) {
                    Toast.makeText(this@CarDetailsActivity, "Не удалось обновить избранное: ${e.message}", Toast.LENGTH_LONG).show()
                } finally {
                    binding.btnFavorite.isEnabled = true
                }
            }
        }
        binding.btnBook.setOnClickListener {
            startActivity(Intent(this, BookingActivity::class.java).putExtra(BookingActivity.EXTRA_CAR, raw))
        }
        findViewById<View>(R.id.navHome).apply {
            isSelected = true
            setOnClickListener { startActivity(Intent(this@CarDetailsActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)) }
        }
        findViewById<View>(R.id.navBookings).setOnClickListener { startActivity(Intent(this, com.example.mobilemorozova.presentation.favorites.FavoritesActivity::class.java)) }
        findViewById<View>(R.id.navSettings).setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
        binding.progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try { showCar(supabase.getCarDetails(car.id)) }
            catch (e: Exception) { Toast.makeText(this@CarDetailsActivity, "Не удалось загрузить данные. Попробуйте снова.", Toast.LENGTH_LONG).show() }
            finally { binding.progress.visibility = View.GONE }
        }
    }

    private fun showCar(json: JSONObject) {
        car = Car.fromJson(json)
        val year = json.optString("year").takeUnless { it == "null" }.orEmpty()
        binding.tvTitle.text = listOf(car.title, year).filter { it.isNotBlank() }.joinToString(" ")
        binding.tvAddress.text = car.address.ifBlank { "Адрес не указан" }
        binding.tvDescription.text = json.optString("description").takeUnless { it == "null" }.orEmpty().ifBlank { "Описание пока отсутствует" }
        binding.tvPrice.text = "${NumberFormat.getNumberInstance(Locale("ru", "RU")).format(car.pricePerDay)} ₽/день"
    }

    private fun loadFavoriteState() {
        lifecycleScope.launch {
            val favorite = withContext(Dispatchers.IO) {
                favoriteDao.isFavorite(car.id)
            }
            setFavoriteIcon(favorite)
        }
    }

    private fun setFavoriteIcon(favorite: Boolean) {
        binding.btnFavorite.setImageResource(
            if (favorite) R.drawable.ic_favorite_filled
            else R.drawable.ic_favorite_outline
        )
        binding.btnFavorite.contentDescription =
            if (favorite) "Удалить из избранного" else "В избранное"
    }
    companion object { const val EXTRA_CAR = "car_json" }
}
