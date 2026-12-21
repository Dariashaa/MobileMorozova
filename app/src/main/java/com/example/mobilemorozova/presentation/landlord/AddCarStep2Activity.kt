package com.example.mobilemorozova.presentation.landlord

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import com.example.mobilemorozova.R
import com.example.mobilemorozova.databinding.ActivityAddCarStep2Binding

class AddCarStep2Activity : AppCompatActivity() {

    private lateinit var binding: ActivityAddCarStep2Binding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddCarStep2Binding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        val transmissionOptions = listOf("A/T", "M/T")
        val transmissionAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            transmissionOptions
        )
        binding.actTransmission.setAdapter(transmissionAdapter)
        binding.actTransmission.setOnClickListener { binding.actTransmission.showDropDown() }

        binding.actTransmission.setOnItemClickListener { _, _, _, _ ->
            updateSubmitButtonState()
        }

        val fields = listOf(binding.etYear, binding.etBrand, binding.etModel, binding.etMileage)
        fields.forEach { field ->
            field.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    updateSubmitButtonState()
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }

        binding.etDescription.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateSubmitButtonState()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        binding.btnSubmit.setOnClickListener {
            binding.tilYear.error = null
            binding.tilBrand.error = null
            binding.tilModel.error = null
            binding.tilTransmission.error = null
            binding.tilMileage.error = null
            if (!validateForm()) return@setOnClickListener

            startActivity(
                Intent(this, AddCarPhotosActivity::class.java)
                    .putExtra(EXTRA_ADDRESS, intent.getStringExtra(EXTRA_ADDRESS))
                    .putExtra(EXTRA_YEAR, binding.etYear.text?.toString()?.trim())
                    .putExtra(EXTRA_BRAND, binding.etBrand.text?.toString()?.trim())
                    .putExtra(EXTRA_MODEL, binding.etModel.text?.toString()?.trim())
                    .putExtra(EXTRA_TRANSMISSION, binding.actTransmission.text?.toString()?.trim())
                    .putExtra(EXTRA_MILEAGE, binding.etMileage.text?.toString()?.trim())
                    .putExtra(EXTRA_DESCRIPTION, binding.etDescription.text?.toString()?.trim())
            )
        }

        updateSubmitButtonState()
    }

    private fun validateForm(): Boolean {
        var valid = true
        if (binding.etYear.text.isNullOrBlank()) {
            binding.tilYear.error = "Укажите год выпуска"
            valid = false
        }
        if (binding.etBrand.text.isNullOrBlank()) {
            binding.tilBrand.error = "Укажите марку"
            valid = false
        }
        if (binding.etModel.text.isNullOrBlank()) {
            binding.tilModel.error = "Укажите модель"
            valid = false
        }
        if (binding.actTransmission.text.isNullOrBlank()) {
            binding.tilTransmission.error = "Выберите трансмиссию"
            valid = false
        }
        if (binding.etMileage.text.isNullOrBlank()) {
            binding.tilMileage.error = "Укажите пробег"
            valid = false
        }
        return valid
    }

    private fun updateSubmitButtonState() {
        val enabled = !binding.etYear.text.isNullOrBlank()
            && !binding.etBrand.text.isNullOrBlank()
            && !binding.etModel.text.isNullOrBlank()
            && !binding.actTransmission.text.isNullOrBlank()
            && !binding.etMileage.text.isNullOrBlank()

        binding.btnSubmit.isEnabled = enabled
        binding.btnSubmit.backgroundTintList = android.content.res.ColorStateList.valueOf(
            getColor(if (enabled) R.color.drive_purple else R.color.add_car_button_disabled)
        )
        binding.btnSubmit.setTextColor(
            getColor(if (enabled) android.R.color.white else R.color.add_car_disabled_text)
        )
    }

    companion object {
        const val EXTRA_ADDRESS = "extra_car_address"
        const val EXTRA_YEAR = "extra_car_year"
        const val EXTRA_BRAND = "extra_car_brand"
        const val EXTRA_MODEL = "extra_car_model"
        const val EXTRA_TRANSMISSION = "extra_car_transmission"
        const val EXTRA_MILEAGE = "extra_car_mileage"
        const val EXTRA_DESCRIPTION = "extra_car_description"
    }
}
