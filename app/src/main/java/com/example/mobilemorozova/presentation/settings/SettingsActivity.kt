package com.example.mobilemorozova.presentation.settings

import android.content.Intent
import android.graphics.BitmapFactory
import android.view.View
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mobilemorozova.data.remote.SupabaseRestClient
import com.example.mobilemorozova.databinding.ActivitySettingsBinding
import com.example.mobilemorozova.presentation.main.MainActivity
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySettingsBinding
    private val supabase by lazy { SupabaseRestClient(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        findViewById<android.view.View>(com.example.mobilemorozova.R.id.navSettings).isSelected = true
        binding.profileRow.setOnClickListener { startActivity(Intent(this, ProfileActivity::class.java)) }
        findViewById<android.view.View>(com.example.mobilemorozova.R.id.navHome).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
            finish()
        }
        findViewById<android.view.View>(com.example.mobilemorozova.R.id.navSettings).setOnClickListener { }
        findViewById<android.view.View>(com.example.mobilemorozova.R.id.navBookings).setOnClickListener {
            startActivity(Intent(this, com.example.mobilemorozova.presentation.favorites.FavoritesActivity::class.java))
        }
        binding.rowBookings.setOnClickListener {
            startActivity(Intent(this, com.example.mobilemorozova.presentation.booking.MyBookingsActivity::class.java))
        }
        binding.rowTheme.setOnClickListener {
            val dark = getSharedPreferences("app_settings", MODE_PRIVATE).getBoolean("dark_theme", false)
            getSharedPreferences("app_settings", MODE_PRIVATE).edit().putBoolean("dark_theme", !dark).apply()
            Toast.makeText(this, if (dark) "Выбрана светлая тема." else "Выбрана тёмная тема при следующем запуске.", Toast.LENGTH_SHORT).show()
        }
        binding.rowNotifications.setOnClickListener {
            Toast.makeText(this, "Уведомления о бронированиях будут отображаться в приложении.", Toast.LENGTH_LONG).show()
        }
        binding.rowAddCar.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Подключить автомобиль")
                .setMessage("Для добавления автомобиля обратитесь к администратору сервиса.")
                .setPositiveButton("Понятно", null).show()
        }
        binding.rowHelp.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Помощь")
                .setMessage("По вопросам аренды и работы приложения обратитесь в службу поддержки DriveNext.")
                .setPositiveButton("Закрыть", null).show()
        }
        binding.rowInvite.setOnClickListener {
            val share = Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "Попробуй DriveNext — сервис аренды автомобилей!")
            startActivity(Intent.createChooser(share, "Пригласить друга"))
        }
    }

    override fun onResume() {
        super.onResume()
        loadProfile()
    }

    private fun loadProfile() {
        lifecycleScope.launch {
            try {
                val profile = supabase.getMyProfile()
                binding.tvUserName.text = "${profile.optString("first_name")} ${profile.optString("surname")}".trim().ifBlank { "Пользователь" }
                binding.tvUserEmail.text = profile.optString("email")
                val photoPath = profile.optString("profile_photo_path")
                if (photoPath.isNotBlank() && photoPath != "null") {
                    try {
                        val signedUrl = supabase.getSignedPhotoUrl(photoPath)
                        val bitmap = withContext(Dispatchers.IO) {
                            URL(signedUrl).openConnection().apply {
                                connectTimeout = 10000
                                readTimeout = 10000
                            }.getInputStream().use { BitmapFactory.decodeStream(it) }
                        }
                        if (bitmap != null) {
                            binding.ivSettingsProfilePhoto.setImageBitmap(bitmap)
                            binding.ivSettingsProfilePhoto.visibility = View.VISIBLE
                        }
                    } catch (_: Exception) {
                        // Keep the default avatar if photo download fails.
                    }
                }
            } catch (_: Exception) {
                binding.tvUserName.text = "Пользователь"
            }
        }
    }
}