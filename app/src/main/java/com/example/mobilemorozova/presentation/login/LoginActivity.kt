package com.example.mobilemorozova.presentation.login

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mobilemorozova.BuildConfig
import com.example.mobilemorozova.data.remote.SupabaseRestClient
import com.example.mobilemorozova.databinding.ActivityLoginBinding
import com.example.mobilemorozova.presentation.main.MainActivity
import com.example.mobilemorozova.presentation.registration.RegistrationStep1Activity
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private val supabase by lazy { SupabaseRestClient(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        lifecycleScope.launch {
            try {
                val result = supabase.testConnection()
                android.util.Log.d("SUPABASE_TEST", result)
            } catch (e: Exception) {
                android.util.Log.e(
                    "SUPABASE_TEST",
                    "Ошибка подключения: ${e.message}",
                    e
                )
            }
        }
        handleOAuthCallback(intent)
        binding.btnLogin.isEnabled = false
        val watcher = object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                binding.btnLogin.isEnabled = binding.etEmail.text?.isNotBlank() == true && binding.etPassword.text?.isNotBlank() == true
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        }
        binding.etEmail.addTextChangedListener(watcher)
        binding.etPassword.addTextChangedListener(watcher)
        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text?.toString()?.trim().orEmpty()
            val password = binding.etPassword.text?.toString().orEmpty()
            binding.tilEmail.error = null; binding.tilPassword.error = null
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { binding.tilEmail.error = "Введите корректный адрес электронной почты."; return@setOnClickListener }
            if (password.isBlank()) { binding.tilPassword.error = "Введите пароль."; return@setOnClickListener }
            setLoading(true)
            lifecycleScope.launch {
                try { supabase.signIn(email, password); openMain() }
                catch (e: Exception) { Toast.makeText(this@LoginActivity, e.message ?: "Не удалось войти.", Toast.LENGTH_LONG).show() }
                finally { setLoading(false) }
            }
        }
        binding.tvRegister.setOnClickListener { startActivity(Intent(this, RegistrationStep1Activity::class.java)) }
        binding.tvForgot.setOnClickListener { Toast.makeText(this, "Восстановление пароля можно настроить после проверки email-провайдера Supabase.", Toast.LENGTH_LONG).show() }
        binding.btnGoogle.setOnClickListener { startGoogleOAuth() }
    }

    private fun setLoading(loading: Boolean) { binding.btnLogin.isEnabled = !loading; binding.btnLogin.text = if (loading) "Входим…" else "Войти" }

    private fun startGoogleOAuth() {
        val redirect = Uri.encode("drivenext://login-callback")
        val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/auth/v1/authorize?provider=google&redirect_to=$redirect"
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    private fun handleOAuthCallback(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme != "drivenext") return
        val fragment = data.fragment.orEmpty().split('&').mapNotNull { part ->
            val pieces = part.split('=', limit = 2); if (pieces.size == 2) pieces[0] to Uri.decode(pieces[1]) else null
        }.toMap()
        val access = fragment["access_token"]
        val error = fragment["error_description"] ?: fragment["error"]
        if (access != null) {
            lifecycleScope.launch {
                try {
                    val userId = supabase.fetchCurrentUserId(access)
                    supabase.saveOAuthTokens(
                        access, userId, fragment["refresh_token"],
                        fragment["expires_in"]?.toLongOrNull()
                    )
                    openMain()
                } catch (e: Exception) {
                    Toast.makeText(this@LoginActivity, e.message ?: "Не удалось завершить вход Google.", Toast.LENGTH_LONG).show()
                }
            }
        } else if (error != null) Toast.makeText(this, error, Toast.LENGTH_LONG).show()
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); handleOAuthCallback(intent) }
}
