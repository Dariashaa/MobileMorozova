package com.example.mobilemorozova.presentation.booking

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mobilemorozova.R
import com.example.mobilemorozova.data.remote.SupabaseRestClient
import com.example.mobilemorozova.databinding.ActivityMyBookingsBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class MyBookingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMyBookingsBinding
    private val supabase by lazy { SupabaseRestClient(this) }
    private var loadJob: Job? = null
    private val locale = Locale("ru", "RU")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyBookingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.btnBack.setOnClickListener { finish() }
        binding.btnRetry.setOnClickListener { load() }
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun load() {
        loadJob?.cancel()
        binding.bookingList.removeAllViews()
        binding.progress.visibility = View.VISIBLE
        binding.tvMessage.visibility = View.GONE
        binding.btnRetry.visibility = View.GONE
        loadJob = lifecycleScope.launch {
            try {
                val items = supabase.getMyBookings()
                binding.progress.visibility = View.GONE
                if (items.isEmpty()) {
                    binding.tvMessage.text = "У вас пока нет бронирований."
                    binding.tvMessage.visibility = View.VISIBLE
                }
                items.forEachIndexed { index, item -> addBooking(item, index == items.lastIndex) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("MyBookings", "Ошибка загрузки", e)
                binding.progress.visibility = View.GONE
                binding.tvMessage.text = "Не удалось загрузить данные. Попробуйте снова."
                binding.tvMessage.visibility = View.VISIBLE
                binding.btnRetry.visibility = View.VISIBLE
            }
        }
    }

    private fun formatDate(raw: String, withTime: Boolean = false): String {
        val formatter = DateTimeFormatter.ofPattern(if (withTime) "HH:mm, d MMMM yyyy" else "d MMMM yyyy", locale)
        val normalized = raw.replace(' ', 'T')
        return runCatching { OffsetDateTime.parse(normalized).atZoneSameInstant(ZoneId.systemDefault()).format(formatter) }
            .recoverCatching { LocalDateTime.parse(normalized).format(formatter) }
            .recoverCatching { java.time.LocalDate.parse(normalized).format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale)) }
            .getOrDefault(raw.takeUnless { it.isBlank() || it == "null" } ?: "Дата не указана")
    }

    private fun addBooking(item: JSONObject, last: Boolean) {
        val car = item.optJSONObject("cars") ?: JSONObject()
        val title = "${car.optString("brand")} ${car.optString("model")}".trim().ifBlank { "Автомобиль" }
        val start = item.optString("start_date")
        val end = item.optString("end_date")
        val status = item.optString("status", "active")
        val subtitle = when (status) {
            "completed" -> "Аренда завершена, ${formatDate(end)}"
            "cancelled", "canceled" -> "Аренда отменена"
            "active" -> "Начало аренды: ${formatDate(start, true)}"
            else -> "Статус: $status"
        }
        val row = layoutInflater.inflate(R.layout.item_booking, binding.bookingList, false)
        row.findViewById<TextView>(R.id.tvBookingTitle).text = title
        row.findViewById<TextView>(R.id.tvBookingStatus).text = subtitle
        row.findViewById<View>(R.id.bookingDivider).visibility = if (last) View.GONE else View.VISIBLE
        row.setOnClickListener {
            startActivity(android.content.Intent(this, BookingDetailsActivity::class.java)
                .putExtra("booking_id", item.getString("id")))
        }
        binding.bookingList.addView(row)
    }
}
