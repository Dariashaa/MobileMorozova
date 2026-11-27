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
import com.example.mobilemorozova.databinding.ActivitySearchResultsBinding
import com.example.mobilemorozova.domain.model.Car
import com.example.mobilemorozova.presentation.settings.SettingsActivity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SearchResultsActivity : AppCompatActivity() {
    companion object { const val EXTRA_QUERY = "search_query" }
    private lateinit var binding: ActivitySearchResultsBinding
    private val supabase by lazy { SupabaseRestClient(this) }
    private lateinit var adapter: CarAdapter
    private var job: Job? = null
    private var query = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchResultsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        adapter = CarAdapter(
            onDetails = { car -> startActivity(Intent(this, CarDetailsActivity::class.java).putExtra(CarDetailsActivity.EXTRA_CAR, org.json.JSONObject().put("id", car.id).put("brand", car.brand).put("model", car.model).put("price_per_day", car.pricePerDay).put("transmission", car.transmission).put("fuel_type", car.fuelType).put("image_url", car.imageUrl).put("address", car.address).toString())) },
            onBook = { car -> startActivity(Intent(this, com.example.mobilemorozova.presentation.booking.BookingActivity::class.java).putExtra(com.example.mobilemorozova.presentation.booking.BookingActivity.EXTRA_CAR, org.json.JSONObject().put("id", car.id).put("brand", car.brand).put("model", car.model).put("price_per_day", car.pricePerDay).put("transmission", car.transmission).put("fuel_type", car.fuelType).put("image_url", car.imageUrl).put("address", car.address).toString())) }
        )
        binding.rvResults.layoutManager = LinearLayoutManager(this)
        binding.rvResults.adapter = adapter
        binding.btnBack.setOnClickListener { finish() }
        binding.btnRetry.setOnClickListener { search(query) }
        query = intent.getStringExtra(EXTRA_QUERY).orEmpty()
        binding.searchViewResults.setQuery(query, false)
        binding.searchViewResults.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(q: String?): Boolean { search(q.orEmpty()); return true }
            override fun onQueryTextChange(q: String?): Boolean { search(q.orEmpty()); return true }
        })
        findViewById<android.view.View>(com.example.mobilemorozova.R.id.navHome).setOnClickListener { finish() }
        findViewById<android.view.View>(com.example.mobilemorozova.R.id.navBookings).setOnClickListener { startActivity(Intent(this, com.example.mobilemorozova.presentation.favorites.FavoritesActivity::class.java)) }
        findViewById<android.view.View>(com.example.mobilemorozova.R.id.navSettings).setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
        search(query)
    }

    private fun search(value: String) {
        query = value.trim()
        job?.cancel()
        job = lifecycleScope.launch {
            delay(350)
            binding.progress.visibility = View.VISIBLE
            binding.errorContainer.visibility = View.GONE
            try {
                val cars = supabase.getCars(query).map { Car.fromJson(it) }
                adapter.submitList(cars)
                binding.rvResults.visibility = View.VISIBLE
                if (cars.isEmpty()) {
                    binding.tvError.text = "По вашему запросу автомобили не найдены."
                    binding.errorContainer.visibility = View.VISIBLE
                }
            } catch (e: Exception) {
                binding.rvResults.visibility = View.GONE
                binding.tvError.text = "Не удалось выполнить поиск. Попробуйте снова.\n${e.message.orEmpty()}"
                binding.errorContainer.visibility = View.VISIBLE
            } finally {
                binding.progress.visibility = View.GONE
            }
        }
    }
}
