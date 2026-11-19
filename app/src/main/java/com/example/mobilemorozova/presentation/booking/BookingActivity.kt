package com.example.mobilemorozova.presentation.booking

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mobilemorozova.data.remote.SupabaseRestClient
import com.example.mobilemorozova.domain.model.Car
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class BookingActivity : AppCompatActivity() {
    private val supabase by lazy { SupabaseRestClient(this) }
    private lateinit var car: Car
    private lateinit var start: TextView
    private lateinit var end: TextView
    private lateinit var summary: TextView
    private lateinit var proceed: Button
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormat = SimpleDateFormat("dd.MM.yyyy", Locale("ru"))
    private var startDate: Calendar? = null
    private var endDate: Calendar? = null
    private val insuranceRate = 500.0
    private val deposit = 5000.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        car = Car.fromJson(JSONObject(intent.getStringExtra(EXTRA_CAR) ?: "{}"))
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24,20,24,24); setBackgroundColor(-1) }
        root.addView(TextView(this).apply { text = "‹   Оформление аренды"; textSize = 21f; setTextColor(0xFF263044.toInt()); setOnClickListener { finish() } })
        root.addView(TextView(this).apply { text = car.title; textSize = 23f; setTextColor(0xFF263044.toInt()); setPadding(0,28,0,10) })
        root.addView(TextView(this).apply { text = "Цена: ${car.pricePerDay.toInt()} ₽ / сутки"; textSize = 17f; setTextColor(0xFF5D3B91.toInt()) })
        root.addView(TextView(this).apply { text = "Место получения: ${car.address.ifBlank { "Адрес уточняется" }}"; textSize = 15f; setPadding(0,14,0,14) })
        start = dateButton("Дата начала аренды")
        end = dateButton("Дата окончания аренды")
        root.addView(start, LinearLayout.LayoutParams(-1,54).apply { topMargin=10 })
        root.addView(end, LinearLayout.LayoutParams(-1,54).apply { topMargin=8 })
        summary = TextView(this).apply { textSize=16f; setTextColor(0xFF263044.toInt()); setPadding(0,24,0,20); text="Выберите даты аренды для расчёта стоимости." }
        root.addView(summary)
        val spacer = android.view.View(this)
        root.addView(spacer, LinearLayout.LayoutParams(1,0,1f))
        proceed = Button(this).apply { text="Продолжить"; isEnabled=false; alpha=.45f }
        proceed.setOnClickListener { createBooking() }
        root.addView(proceed, LinearLayout.LayoutParams(-1,54))
        setContentView(root)
        start.setOnClickListener { pickDate(true) }
        end.setOnClickListener { pickDate(false) }
    }

    private fun dateButton(label: String) = TextView(this).apply {
        text=label; textSize=16f; gravity=Gravity.CENTER_VERTICAL; setPadding(16,0,16,0)
        setTextColor(0xFF263044.toInt()); setBackgroundColor(0xFFF1EFF8.toInt())
    }
    private fun pickDate(isStart: Boolean) {
        val initial = (if (isStart) startDate else endDate) ?: Calendar.getInstance()
        DatePickerDialog(this, { _, y, m, d ->
            val chosen = Calendar.getInstance().apply { set(y,m,d,0,0,0); set(Calendar.MILLISECOND,0) }
            if (isStart) { startDate=chosen; if (endDate?.before(chosen) == true) endDate=null }
            else {
                if (startDate == null || !chosen.after(startDate)) {
                    Toast.makeText(this,"Дата окончания должна быть позже даты начала.",Toast.LENGTH_SHORT).show(); return@DatePickerDialog
                }
                endDate=chosen
            }
            updateSummary()
        }, initial.get(Calendar.YEAR), initial.get(Calendar.MONTH), initial.get(Calendar.DAY_OF_MONTH)).apply {
            datePicker.minDate = if (isStart) System.currentTimeMillis()-1000 else (startDate?.timeInMillis ?: System.currentTimeMillis())
        }.show()
    }
    private fun updateSummary() {
        start.text = startDate?.let { "Начало: ${displayFormat.format(it.time)}" } ?: "Выберите дату начала"
        end.text = endDate?.let { "Окончание: ${displayFormat.format(it.time)}" } ?: "Выберите дату окончания"
        val days = if (startDate != null && endDate != null) TimeUnit.MILLISECONDS.toDays(endDate!!.timeInMillis-startDate!!.timeInMillis).toInt() else 0
        val rent = days * car.pricePerDay
        val insurance = days * insuranceRate
        summary.text = if (days > 0) "Аренда: ${rent.toInt()} ₽\nСтраховка: ${insurance.toInt()} ₽\nИтого: ${(rent+insurance).toInt()} ₽\nВозвращаемый депозит: ${deposit.toInt()} ₽" else "Выберите даты аренды для расчёта стоимости."
        proceed.isEnabled = days > 0
        proceed.alpha = if (days > 0) 1f else .45f
    }
    private fun createBooking() {
        val s=startDate ?: return; val e=endDate ?: return
        val days=TimeUnit.MILLISECONDS.toDays(e.timeInMillis-s.timeInMillis).toInt()
        val rent=days*car.pricePerDay; val insurance=days*insuranceRate
        proceed.isEnabled=false; proceed.text="Сохраняем..."
        lifecycleScope.launch {
            try {
                supabase.createBooking(car.id,dateFormat.format(s.time),dateFormat.format(e.time),rent+insurance,insurance,deposit)
                startActivity(Intent(this@BookingActivity, BookingSuccessActivity::class.java))
                finish()
            } catch (ex: Exception) {
                Toast.makeText(this@BookingActivity,ex.message ?: "Не удалось создать бронирование.",Toast.LENGTH_LONG).show()
                proceed.isEnabled=true; proceed.text="Продолжить"
            }
        }
    }
    companion object { const val EXTRA_CAR="car_json" }
}
