package com.example.mobilemorozova.presentation.booking

import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mobilemorozova.data.remote.SupabaseRestClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.text.NumberFormat
import java.util.Locale

class MyBookingsActivity : AppCompatActivity() {
    private val supabase by lazy { SupabaseRestClient(this) }
    private lateinit var list: LinearLayout
    private val purple = Color.rgb(57, 24, 78)
    private val textColor = Color.rgb(38, 48, 68)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 18, 20, 12)
            setBackgroundColor(Color.WHITE)
        }
        root.addView(TextView(this).apply {
            text = "‹   Мои бронирования"
            textSize = 21f
            setTextColor(textColor)
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 4, 0, 16)
            setOnClickListener { finish() }
        })
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 8, 0, 16)
        }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val bottomNav = layoutInflater.inflate(com.example.mobilemorozova.R.layout.view_bottom_navigation, root, false)
        root.addView(bottomNav)
        bottomNav.findViewById<View>(com.example.mobilemorozova.R.id.navBookings).isSelected = true
        bottomNav.findViewById<View>(com.example.mobilemorozova.R.id.navHome).setOnClickListener {
            startActivity(android.content.Intent(this, com.example.mobilemorozova.presentation.main.MainActivity::class.java)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP))
            finish()
        }
        bottomNav.findViewById<View>(com.example.mobilemorozova.R.id.navSettings).setOnClickListener {
            startActivity(android.content.Intent(this, com.example.mobilemorozova.presentation.settings.SettingsActivity::class.java))
            finish()
        }
        setContentView(root)
        load()
    }

    private fun load() {
        list.removeAllViews()
        list.addView(TextView(this).apply {
            text = "Загружаем бронирования..."
            textSize = 15f
            setTextColor(textColor)
        })
        lifecycleScope.launch {
            try {
                val items = supabase.getMyBookings()
                list.removeAllViews()
                if (items.isEmpty()) {
                    list.addView(TextView(this@MyBookingsActivity).apply {
                        text = "У вас пока нет бронирований."
                        textSize = 16f
                        gravity = Gravity.CENTER
                        setTextColor(textColor)
                        setPadding(8, 44, 8, 8)
                    })
                }
                items.forEach { item -> addBookingCard(item) }
            } catch (e: Exception) {
                list.removeAllViews()
                list.addView(TextView(this@MyBookingsActivity).apply {
                    text = "Не удалось загрузить бронирования.\n${e.message}"
                    textSize = 15f
                    setTextColor(textColor)
                    setPadding(8, 24, 8, 8)
                })
                list.addView(Button(this@MyBookingsActivity).apply {
                    text = "Повторить"
                    setOnClickListener { load() }
                })
            }
        }
    }

    private fun addBookingCard(item: JSONObject) {
        val car = item.optJSONObject("cars") ?: JSONObject()
        val title = "${car.optString("brand")} ${car.optString("model")}".trim().ifBlank { "Автомобиль" }
        val imageUrl = car.optString("image_url").takeUnless { it.isBlank() || it == "null" }
        val start = item.optString("start_date")
        val end = item.optString("end_date")
        val status = item.optString("status").ifBlank { "active" }
        val total = NumberFormat.getNumberInstance(Locale("ru", "RU")).format(item.optDouble("total_price").toLong())

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(10, 10, 12, 10)
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                setStroke(2, Color.rgb(222, 218, 229))
                cornerRadius = 18f
            }
            elevation = 2f
        }

        val image = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = "Фотография $title"
            setBackgroundColor(Color.rgb(242, 239, 247))
            setImageResource(com.example.mobilemorozova.R.drawable.car_placeholder)
        }
        card.addView(image, LinearLayout.LayoutParams(dp(116), dp(112)))

        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 2, 0, 2)
        }
        details.addView(TextView(this).apply {
            text = title
            textSize = 15f
            setTextColor(textColor)
            setTypeface(null, Typeface.BOLD)
        })
        details.addView(TextView(this).apply {
            text = "$start — $end"
            textSize = 12f
            setTextColor(Color.DKGRAY)
            setPadding(0, 6, 0, 0)
        })
        details.addView(TextView(this).apply {
            text = "Статус: $status"
            textSize = 12f
            setTextColor(Color.rgb(104, 69, 163))
            setPadding(0, 4, 0, 0)
        })
        details.addView(TextView(this).apply {
            text = "$total ₽"
            textSize = 15f
            setTextColor(purple)
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 6, 0, 0)
        })
        card.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
        card.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Информация о бронировании")
                .setMessage(
                    "$title\nНачало аренды: $start\nОкончание аренды: $end\n" +
                        "Статус: $status\nАренда и страховка: $total ₽\n" +
                        "Депозит: ${item.optDouble("deposit").toInt()} ₽"
                )
                .setPositiveButton("Закрыть", null)
                .show()
        }
        list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        if (imageUrl != null) {
            lifecycleScope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    try {
                        URL(imageUrl).openConnection().apply {
                            connectTimeout = 8000
                            readTimeout = 8000
                        }.getInputStream().use { BitmapFactory.decodeStream(it) }
                    } catch (_: Exception) { null }
                }
                if (bitmap != null && !isFinishing) image.setImageBitmap(bitmap)
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
