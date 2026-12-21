package com.example.mobilemorozova.presentation.landlord

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import androidx.appcompat.app.AppCompatActivity
import com.example.mobilemorozova.R
import com.example.mobilemorozova.databinding.ActivityAddCarStep1Binding

class AddCarStep1Activity : AppCompatActivity() {

    private lateinit var binding: ActivityAddCarStep1Binding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddCarStep1Binding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        binding.etAddress.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateNextButtonState()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        binding.btnNext.setOnClickListener {
            val address = binding.etAddress.text?.toString()?.trim().orEmpty()
            if (address.isBlank()) {
                binding.tilAddress.error = "Введите адрес автомобиля"
                return@setOnClickListener
            }

            startActivity(
                Intent(this, AddCarStep2Activity::class.java)
                    .putExtra(AddCarStep2Activity.EXTRA_ADDRESS, address)
            )
        }

        updateNextButtonState()
    }

    private fun updateNextButtonState() {
        val enabled = !binding.etAddress.text.isNullOrBlank()
        binding.btnNext.isEnabled = enabled
        binding.btnNext.backgroundTintList = android.content.res.ColorStateList.valueOf(
            getColor(if (enabled) R.color.drive_purple else R.color.add_car_button_disabled)
        )
        binding.btnNext.setTextColor(
            getColor(if (enabled) android.R.color.white else R.color.add_car_disabled_text)
        )
    }
}
