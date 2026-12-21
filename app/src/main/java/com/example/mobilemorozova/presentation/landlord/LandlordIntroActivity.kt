package com.example.mobilemorozova.presentation.landlord

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.mobilemorozova.databinding.ActivityLandlordIntroBinding

class LandlordIntroActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLandlordIntroBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLandlordIntroBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnStart.setOnClickListener {
            startActivity(Intent(this, AddCarStep1Activity::class.java))
        }
    }
}
