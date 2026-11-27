package com.example.mobilemorozova.presentation.booking

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import com.example.mobilemorozova.data.remote.SupabaseRestClient
import com.example.mobilemorozova.databinding.ActivityBookingDetailsBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.Duration
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil

class BookingDetailsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityBookingDetailsBinding
    private val supabase by lazy { SupabaseRestClient(this) }
    private val id by lazy { intent.getStringExtra("booking_id").orEmpty() }
    private fun money(value: Double) = java.text.NumberFormat.getNumberInstance(Locale("ru", "RU")).format(value) + " ₽"
    private fun date(raw: String) = runCatching { OffsetDateTime.parse(raw).atZoneSameInstant(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm, d MMMM yyyy", Locale("ru", "RU"))) }.getOrDefault(raw)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookingDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.btnBack.setOnClickListener { finish() }
        binding.tvTitle.text = "Бронирование # ${id.take(8)}"
        binding.tvError.setOnClickListener { load() }
        binding.btnCancel.setOnClickListener {
            AlertDialog.Builder(this).setMessage("Отменить бронирование?")
                .setNegativeButton("Нет", null).setPositiveButton("Да") { _, _ -> cancel() }.show()
        }
        load()
    }
    private fun load() = lifecycleScope.launch {
        binding.progress.visibility = View.VISIBLE
        binding.tvError.visibility = View.GONE
        binding.content.visibility = View.GONE
        binding.btnCancel.visibility = View.GONE
        try {
            val item = supabase.getMyBookings().first { it.optString("id") == id }
            val profile = supabase.getMyProfile()
            val car = item.optJSONObject("cars") ?: org.json.JSONObject()
            val start = item.getString("start_date")
            val end = item.getString("end_date")
            val days = ceil(Duration.between(OffsetDateTime.parse(start), OffsetDateTime.parse(end)).toMinutes() / 1440.0).toInt().coerceAtLeast(1)
            val total = item.getDouble("total_price")
            val insurance = item.getDouble("insurance_price")
            val daily = (total - insurance) / days
            binding.tvModel.text = car.optString("model")
            binding.tvBrand.text = car.optString("brand")
            binding.tvDailyPrice.text = money(daily) + " в день"
            binding.tvAddress.text = car.optString("address", "Не указан")
            binding.tvStart.text = date(start)
            binding.tvEnd.text = date(end)
            binding.tvDriver.text = listOf("surname", "first_name", "patronymic").map { profile.optString(it) }.filter { it.isNotBlank() && it != "null" }.joinToString(" ").ifBlank { "Не указано" }
            binding.tvLicense.text = profile.optString("driver_license_number").takeUnless { it.isBlank() || it == "null" } ?: "Не указан"
            val status = item.optString("status")
            binding.tvStatus.text = when(status) { "active" -> "Одобрено"; "completed" -> "Завершено"; "cancelled" -> "Отменено"; else -> status }
            binding.tvRent.text = "×$days дн. · ${money(daily)}/день"
            binding.tvInsurance.text = "×$days дн. · ${money(insurance / days)}/день"
            binding.tvTotal.text = money(total)
            binding.content.visibility = View.VISIBLE
            binding.btnCancel.visibility = if (status == "active") View.VISIBLE else View.GONE
            binding.btnCancel.isEnabled = true
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            binding.tvError.text = "Не удалось загрузить данные. Нажмите для повтора."
            binding.tvError.visibility = View.VISIBLE
        } finally { binding.progress.visibility = View.GONE }
    }
    private fun cancel() = lifecycleScope.launch {
        binding.btnCancel.isEnabled = false
        try { supabase.cancelBooking(id); load() }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { binding.btnCancel.isEnabled = true; AlertDialog.Builder(this@BookingDetailsActivity).setMessage("Не удалось отменить бронирование. Попробуйте снова.").setPositiveButton("OK", null).show() }
    }
}
