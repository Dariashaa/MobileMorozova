package com.example.mobilemorozova.presentation.booking

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mobilemorozova.databinding.ActivityBookingBinding
import com.example.mobilemorozova.data.remote.SupabaseRestClient
import com.example.mobilemorozova.domain.model.Car
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.Duration
import java.time.format.DateTimeFormatter
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.ceil

class BookingActivity : AppCompatActivity() {
    private lateinit var binding: ActivityBookingBinding
    private lateinit var car: Car
    private val supabase by lazy { SupabaseRestClient(this) }
    private var start = LocalDateTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0)
    private var end = start.plusDays(3)
    private val insuranceRate = 300.0
    private val deposit = 15000.0
    private var saving = false
    private val display = DateTimeFormatter.ofPattern("HH:mm, d MMMM yyyy", Locale("ru", "RU"))
    private fun money(value: Double) = NumberFormat.getNumberInstance(Locale("ru", "RU")).format(value) + " ₽"
    private fun days() = if (end.isAfter(start)) ceil(Duration.between(start, end).toMinutes() / 1440.0).toInt().coerceAtLeast(1) else 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val json = runCatching { JSONObject(intent.getStringExtra(EXTRA_CAR).orEmpty()) }.getOrNull()
        if (json == null || json.optString("id").isBlank()) { finish(); return }
        car = Car.fromJson(json)
        savedInstanceState?.getString("start")?.let { start = LocalDateTime.parse(it) }
        savedInstanceState?.getString("end")?.let { end = LocalDateTime.parse(it) }
        binding.tvModel.text = car.model
        binding.tvBrand.text = car.brand
        binding.tvDailyPrice.text = "${money(car.pricePerDay)} в день"
        binding.tvAddress.text = car.address.ifBlank { "Адрес уточняется" }
        binding.btnBack.setOnClickListener { finish() }
        binding.tvStart.setOnClickListener { if (!saving) pick(true) }
        binding.tvEnd.setOnClickListener { if (!saving) pick(false) }
        binding.btnContinue.setOnClickListener { createBooking() }
        updateSummary()
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("start", start.toString())
        outState.putString("end", end.toString())
        super.onSaveInstanceState(outState)
    }
    private fun pick(isStart: Boolean) {
        val initial = if (isStart) start else end
        DatePickerDialog(this, { _, y, m, d ->
            TimePickerDialog(this, { _, h, min ->
                val chosen = LocalDateTime.of(y, m + 1, d, h, min)
                if (chosen.isBefore(LocalDateTime.now()) || (!isStart && !chosen.isAfter(start))) {
                    Toast.makeText(this, "Выберите корректную дату и время аренды", Toast.LENGTH_SHORT).show()
                } else {
                    if (isStart) { start = chosen; if (!end.isAfter(start)) end = start.plusDays(1) } else end = chosen
                    updateSummary()
                }
            }, initial.hour, initial.minute, true).show()
        }, initial.year, initial.monthValue - 1, initial.dayOfMonth).apply {
            datePicker.minDate = System.currentTimeMillis()
        }.show()
    }
    private fun updateSummary() {
        val n = days()
        binding.tvStart.text = start.format(display)
        binding.tvEnd.text = end.format(display)
        binding.tvRent.text = "${money(car.pricePerDay)}/день"
        binding.tvInsurance.text = "${money(insuranceRate)}/день"
        binding.tvDays.text = "Количество суток: $n"
        binding.tvTotal.text = money(n * (car.pricePerDay + insuranceRate))
        binding.tvDeposit.text = money(deposit)
        binding.btnContinue.isEnabled = !saving && n > 0
    }
    private fun createBooking() {
        if (saving || days() == 0) return
        if (start.isBefore(LocalDateTime.now())) { Toast.makeText(this, "Выберите будущее время начала аренды", Toast.LENGTH_SHORT).show(); return }
        val n = days()
        saving = true
        binding.btnContinue.text = "Сохраняем..."
        updateSummary()
        lifecycleScope.launch {
            try {
                supabase.createBooking(car.id, start.atZone(java.time.ZoneId.systemDefault()).toOffsetDateTime().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME), end.atZone(java.time.ZoneId.systemDefault()).toOffsetDateTime().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME), n * (car.pricePerDay + insuranceRate), n * insuranceRate, deposit)
                startActivity(Intent(this@BookingActivity, BookingSuccessActivity::class.java))
                finish()
            } catch (ex: Exception) {
                Toast.makeText(this@BookingActivity, ex.message ?: "Не удалось создать бронирование.", Toast.LENGTH_LONG).show()
                saving = false
                binding.btnContinue.text = "Продолжить"
                updateSummary()
            }
        }
    }
    companion object { const val EXTRA_CAR = "car_json" }
}
