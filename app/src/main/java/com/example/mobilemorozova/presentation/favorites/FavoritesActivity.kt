package com.example.mobilemorozova.presentation.favorites

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mobilemorozova.R
import com.example.mobilemorozova.data.local.AppDatabase
import com.example.mobilemorozova.databinding.ActivityFavoritesBinding
import com.example.mobilemorozova.domain.model.Car
import com.example.mobilemorozova.presentation.booking.BookingActivity
import com.example.mobilemorozova.presentation.main.CarAdapter
import com.example.mobilemorozova.presentation.main.CarDetailsActivity
import com.example.mobilemorozova.presentation.main.MainActivity
import com.example.mobilemorozova.presentation.settings.SettingsActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

class FavoritesActivity : AppCompatActivity() {
    private lateinit var binding: ActivityFavoritesBinding
    private val favoriteDao by lazy { AppDatabase.getInstance(this).favoriteCarDao() }
    private lateinit var adapter: CarAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFavoritesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = CarAdapter(
            onDetails = { car ->
                startActivity(
                    Intent(this, CarDetailsActivity::class.java)
                        .putExtra(CarDetailsActivity.EXTRA_CAR, car.toJson())
                )
            },
            onBook = { car ->
                startActivity(
                    Intent(this, BookingActivity::class.java)
                        .putExtra(BookingActivity.EXTRA_CAR, car.toJson())
                )
            }
        )

        binding.rvFavorites.layoutManager = LinearLayoutManager(this)
        binding.rvFavorites.adapter = adapter
        binding.btnBack.setOnClickListener { finish() }

        findViewById<View>(R.id.navHome).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
            finish()
        }
        findViewById<View>(R.id.navBookings).apply {
            isSelected = true
            setOnClickListener { }
        }
        findViewById<View>(R.id.navSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadFavorites()
    }

    private fun loadFavorites() {
        binding.progress.visibility = View.VISIBLE
        binding.tvEmpty.visibility = View.GONE
        lifecycleScope.launch {
            try {
                val cars = withContext(Dispatchers.IO) {
                    favoriteDao.getAll().map { entity ->
                        Car(
                            id = entity.id,
                            brand = entity.brand.orEmpty(),
                            model = entity.model.orEmpty(),
                            pricePerDay = entity.pricePerDay,
                            transmission = entity.transmission.orEmpty(),
                            fuelType = entity.fuelType.orEmpty(),
                            imageUrl = entity.imageUrl,
                            address = entity.address.orEmpty()
                        )
                    }
                }
                adapter.submitList(cars)
                binding.tvEmpty.visibility = if (cars.isEmpty()) View.VISIBLE else View.GONE
                binding.rvFavorites.visibility = if (cars.isEmpty()) View.GONE else View.VISIBLE
            } catch (e: Exception) {
                binding.tvEmpty.text = "Не удалось загрузить избранное. Попробуйте снова."
                binding.tvEmpty.visibility = View.VISIBLE
            } finally {
                binding.progress.visibility = View.GONE
            }
        }
    }

    private fun Car.toJson(): String = JSONObject()
        .put("id", id)
        .put("brand", brand)
        .put("model", model)
        .put("price_per_day", pricePerDay)
        .put("transmission", transmission)
        .put("fuel_type", fuelType)
        .put("image_url", imageUrl)
        .put("address", address)
        .toString()
}
