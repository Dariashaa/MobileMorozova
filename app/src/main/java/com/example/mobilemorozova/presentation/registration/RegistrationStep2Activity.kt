package com.example.mobilemorozova.presentation.registration

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.example.mobilemorozova.databinding.ActivityRegistrationStep2Binding
import com.google.android.material.datepicker.MaterialDatePicker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class RegistrationStep2Activity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistrationStep2Binding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityRegistrationStep2Binding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.etSurname.setText(RegistrationData.surname)
        binding.etFirstName.setText(RegistrationData.firstName)
        binding.etPatronymic.setText(RegistrationData.patronymic)
        binding.etBirthDate.setText(RegistrationData.birthDate)
        binding.rbMale.isChecked = RegistrationData.gender == "Мужской"
        binding.rbFemale.isChecked = RegistrationData.gender == "Женский"

        binding.btnBack.setOnClickListener { finish() }

        binding.etSurname.doAfterTextChanged { updateNextButtonState() }
        binding.etFirstName.doAfterTextChanged { updateNextButtonState() }
        binding.etBirthDate.doAfterTextChanged { updateNextButtonState() }
        binding.rgGender.setOnCheckedChangeListener { _, _ ->
            updateNextButtonState()
        }

        binding.etBirthDate.setOnClickListener {
            showDatePicker {
                binding.etBirthDate.setText(it)
                updateNextButtonState()
            }
        }

        binding.btnNext.setOnClickListener {
            continueToStep3()
        }

        updateNextButtonState()
    }

    private fun updateNextButtonState() {
        val surname = binding.etSurname.text?.toString()?.trim().orEmpty()
        val firstName = binding.etFirstName.text?.toString()?.trim().orEmpty()
        val birthDate = binding.etBirthDate.text?.toString()?.trim().orEmpty()
        val genderSelected = binding.rgGender.checkedRadioButtonId != -1

        val enabled = surname.isNotBlank() &&
                firstName.isNotBlank() &&
                isValidDate(birthDate, "MM/dd/yyyy") &&
                genderSelected

        binding.btnNext.isEnabled = enabled
        binding.btnNext.alpha = if (enabled) 1f else 0.45f
    }

    private fun continueToStep3() {
        val surname = binding.etSurname.text?.toString()?.trim().orEmpty()
        val firstName = binding.etFirstName.text?.toString()?.trim().orEmpty()
        val date = binding.etBirthDate.text?.toString()?.trim().orEmpty()
        val gender = when (binding.rgGender.checkedRadioButtonId) {
            binding.rbMale.id -> "Мужской"
            binding.rbFemale.id -> "Женский"
            else -> ""
        }

        when {
            surname.isBlank() || firstName.isBlank() || date.isBlank() || gender.isBlank() -> {
                binding.btnNext.isEnabled = false
                return
            }
            !isValidDate(date, "MM/dd/yyyy") -> {
                binding.etBirthDate.error = "Введите корректную дату рождения."
                updateNextButtonState()
                return
            }
        }

        RegistrationData.surname = surname
        RegistrationData.firstName = firstName
        RegistrationData.patronymic = binding.etPatronymic.text?.toString()?.trim().orEmpty()
        RegistrationData.birthDate = date
        RegistrationData.gender = gender

        startActivity(Intent(this, RegistrationStep3Activity::class.java))
    }

    private fun showDatePicker(onDate: (String) -> Unit) {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Выберите дату рождения")
            .build()

        picker.addOnPositiveButtonClickListener { millis ->
            val format = SimpleDateFormat("MM/dd/yyyy", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            onDate(format.format(Date(millis)))
        }
        picker.show(supportFragmentManager, "birth_date")
    }

    private fun isValidDate(value: String, pattern: String): Boolean {
        if (value.isBlank()) return false
        return try {
            val format = SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = false
            }
            val parsed = format.parse(value) ?: return false
            format.format(parsed) == value
        } catch (_: Exception) {
            false
        }
    }
}
