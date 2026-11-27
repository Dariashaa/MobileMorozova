package com.example.mobilemorozova.presentation.main

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mobilemorozova.data.remote.SupabaseRestClient
import com.example.mobilemorozova.databinding.ActivityMainBinding
import com.example.mobilemorozova.domain.model.Car
import com.example.mobilemorozova.presentation.settings.SettingsActivity
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val supabase by lazy { SupabaseRestClient(this) }
    private lateinit var adapter: CarAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        findViewById<android.view.View>(com.example.mobilemorozova.R.id.navHome).isSelected = true
        adapter = CarAdapter(
            onDetails = { car -> startActivity(Intent(this, CarDetailsActivity::class.java).putExtra(CarDetailsActivity.EXTRA_CAR, org.json.JSONObject().put("id", car.id).put("brand", car.brand).put("model", car.model).put("price_per_day", car.pricePerDay).put("transmission", car.transmission).put("fuel_type", car.fuelType).put("image_url", car.imageUrl).put("address", car.address).toString())) },
            onBook = { car -> startActivity(Intent(this, com.example.mobilemorozova.presentation.booking.BookingActivity::class.java).putExtra(com.example.mobilemorozova.presentation.booking.BookingActivity.EXTRA_CAR, org.json.JSONObject().put("id", car.id).put("brand", car.brand).put("model", car.model).put("price_per_day", car.pricePerDay).put("transmission", car.transmission).put("fuel_type", car.fuelType).put("image_url", car.imageUrl).put("address", car.address).toString())) }
        )
        binding.rvCars.layoutManager = LinearLayoutManager(this)
        binding.rvCars.adapter = adapter
        binding.btnRetry.setOnClickListener { loadCars() }
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                val q = query.orEmpty().trim()
                if (q.isNotEmpty()) startActivity(Intent(this@MainActivity, SearchResultsActivity::class.java)
                    .putExtra(SearchResultsActivity.EXTRA_QUERY, q))
                return true
            }
            override fun onQueryTextChange(newText: String?) = false
        })
        findViewById<android.view.View>(com.example.mobilemorozova.R.id.navHome).setOnClickListener { }
        findViewById<android.view.View>(com.example.mobilemorozova.R.id.navBookings).setOnClickListener {
            startActivity(Intent(this, com.example.mobilemorozova.presentation.favorites.FavoritesActivity::class.java))
        }
        findViewById<android.view.View>(com.example.mobilemorozova.R.id.navSettings).setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
        loadCars()
    }

    private fun loadCars() {
        binding.loadingContainer.visibility = View.VISIBLE
        binding.errorContainer.visibility = View.GONE
        lifecycleScope.launch {
            try {
                val cars = supabase.getCars().map { Car.fromJson(it) }
                adapter.submitList(cars)
                binding.rvCars.visibility = View.VISIBLE
                if (cars.isEmpty()) Toast.makeText(this@MainActivity, "Пока нет доступных автомобилей.", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                binding.rvCars.visibility = View.GONE
                binding.errorContainer.visibility = View.VISIBLE
                binding.tvError.text = "Не удалось загрузить данные. Попробуйте снова.\n${e.message.orEmpty()}"
            } finally {
                binding.loadingContainer.visibility = View.GONE
            }
        }
    }
}
