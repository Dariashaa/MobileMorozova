package com.example.mobilemorozova.presentation.settings

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mobilemorozova.data.remote.SupabaseRestClient
import com.example.mobilemorozova.databinding.ActivityProfileBinding
import com.example.mobilemorozova.presentation.login.LoginActivity
import com.example.mobilemorozova.presentation.main.MainActivity
import com.example.mobilemorozova.presentation.booking.MyBookingsActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

class ProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProfileBinding
    private val supabase by lazy { SupabaseRestClient(this) }
    private val picker = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri: Uri? -> if (uri != null) uploadAvatar(uri) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        findViewById<android.view.View>(com.example.mobilemorozova.R.id.navSettings).isSelected = true
        binding.btnBack.setOnClickListener { finish() }
        binding.btnChangeAvatar.setOnClickListener { picker.launch("image/*") }
        binding.btnChangePassword.setOnClickListener { showChangePasswordDialog() }
        binding.btnSignOut.setOnClickListener { signOut() }
        findViewById<android.view.View>(com.example.mobilemorozova.R.id.navHome).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
            finish()
        }
        findViewById<android.view.View>(com.example.mobilemorozova.R.id.navBookings).setOnClickListener {
            startActivity(Intent(this, com.example.mobilemorozova.presentation.favorites.FavoritesActivity::class.java))
        }
        findViewById<android.view.View>(com.example.mobilemorozova.R.id.navSettings).setOnClickListener { finish() }
        loadProfile()
    }

    private fun loadProfile() {
        lifecycleScope.launch {
            try {
                val profile = supabase.getMyProfile()
                val first = profile.optString("first_name").takeUnless { it == "null" }.orEmpty()
                val surname = profile.optString("surname").takeUnless { it == "null" }.orEmpty()
                binding.tvProfileName.text = listOf(first, surname).filter { it.isNotBlank() }.joinToString(" ")
                    .ifBlank { "Пользователь" }
                binding.tvProfileEmail.text = profile.optString("email").takeUnless { it == "null" }.orEmpty()
                binding.tvProfileGender.text = profile.optString("gender").takeUnless { it.isBlank() || it == "null" } ?: "Не указано"
                binding.tvProfileBirthDate.text = profile.optString("birth_date").takeUnless { it.isBlank() || it == "null" } ?: "Не указана"
                binding.tvProfileLicense.text = profile.optString("driver_license_number").takeUnless { it.isBlank() || it == "null" } ?: "Не указано"
                binding.tvGoogleAccount.text = "Google\n${binding.tvProfileEmail.text}"
                val path = profile.optString("profile_photo_path")
                if (path.isNotBlank() && path != "null") {
                    val signedUrl = supabase.getSignedPhotoUrl(path)
                    val bitmap = withContext(Dispatchers.IO) {
                        URL(signedUrl).openConnection().apply {
                            connectTimeout = 10000
                            readTimeout = 10000
                        }.getInputStream().use { BitmapFactory.decodeStream(it) }
                    }
                    if (bitmap != null) binding.ivAvatar.setImageBitmap(bitmap)
                }
            } catch (e: Exception) {
                Toast.makeText(this@ProfileActivity, e.message ?: "Не удалось загрузить профиль.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun uploadAvatar(uri: Uri) {
        binding.btnChangeAvatar.isEnabled = false
        lifecycleScope.launch {
            try {
                val path = supabase.uploadPhoto(this@ProfileActivity, uri, "avatar_${System.currentTimeMillis()}.jpg")
                supabase.updateProfilePhoto(path)
                binding.ivAvatar.setImageURI(uri)
                Toast.makeText(this@ProfileActivity, "Аватар обновлён.", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@ProfileActivity, e.message ?: "Не удалось загрузить фотографию.", Toast.LENGTH_LONG).show()
            } finally {
                binding.btnChangeAvatar.isEnabled = true
            }
        }
    }

    private fun showChangePasswordDialog() {
        val input = EditText(this).apply {
            hint = "Новый пароль"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this)
            .setTitle("Изменение пароля")
            .setMessage("Введите новый пароль (не менее 6 символов).")
            .setView(input)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val password = input.text.toString()
                        if (password.length < 6) {
                            input.error = "Минимум 6 символов"
                            return@setOnClickListener
                        }
                        dialog.dismiss()
                        lifecycleScope.launch {
                            try {
                                supabase.updatePassword(password)
                                Toast.makeText(this@ProfileActivity, "Пароль успешно изменён.", Toast.LENGTH_LONG).show()
                            } catch (e: Exception) {
                                Toast.makeText(this@ProfileActivity, e.message ?: "Не удалось изменить пароль.", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
                dialog.show()
            }
    }

    private fun signOut() {
        binding.btnSignOut.isEnabled = false
        lifecycleScope.launch {
            try {
                supabase.signOut()
                startActivity(Intent(this@ProfileActivity, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@ProfileActivity, e.message ?: "Не удалось выйти из аккаунта.", Toast.LENGTH_LONG).show()
                binding.btnSignOut.isEnabled = true
            }
        }
    }
}
