package com.example.mobilemorozova.presentation.auth

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.mobilemorozova.databinding.ActivityAuthChoiceBinding
import com.example.mobilemorozova.presentation.login.LoginActivity
import com.example.mobilemorozova.presentation.registration.RegistrationStep1Activity

class AuthChoiceActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAuthChoiceBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAuthChoiceBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.btnLogin.setOnClickListener { startActivity(Intent(this, LoginActivity::class.java)) }
        binding.btnRegister.setOnClickListener { startActivity(Intent(this, RegistrationStep1Activity::class.java)) }
    }
}
