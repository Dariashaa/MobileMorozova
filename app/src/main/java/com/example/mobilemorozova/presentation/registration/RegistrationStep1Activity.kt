package com.example.mobilemorozova.presentation.registration

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.example.mobilemorozova.databinding.ActivityRegistrationStep1Binding

class RegistrationStep1Activity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistrationStep1Binding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityRegistrationStep1Binding.inflate(layoutInflater)
        setContentView(binding.root)

        // Восстанавливаем ранее введённые данные.
        binding.etEmail.setText(RegistrationData.email)
        binding.etPassword.setText(RegistrationData.password)
        // Повторный пароль намеренно не сохраняем отдельно:
        // пользователь может подтвердить его повторно.

        binding.btnBack.setOnClickListener {
            finish()
        }

        // Проверяем состояние кнопки при каждом изменении полей.
        binding.etEmail.doAfterTextChanged {
            binding.tilEmail.error = null
            updateNextButtonState()
        }

        binding.etPassword.doAfterTextChanged {
            binding.tilPassword.error = null
            binding.tilRepeat.error = null
            updateNextButtonState()
        }

        binding.etRepeat.doAfterTextChanged {
            binding.tilRepeat.error = null
            updateNextButtonState()
        }

        binding.cbAgreement.setOnCheckedChangeListener { _, _ ->
            updateNextButtonState()
        }

        binding.btnNext.setOnClickListener {
            continueToNextStep()
        }

        updateNextButtonState()
    }

    /**
     * Кнопка активна только тогда, когда:
     * - email имеет корректный формат;
     * - оба пароля заполнены;
     * - пароли совпадают;
     * - пользователь согласился с условиями.
     */
    private fun updateNextButtonState() {
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        val repeat = binding.etRepeat.text?.toString().orEmpty()

        val validEmail = Patterns.EMAIL_ADDRESS.matcher(email).matches()
        val passwordsFilled = password.isNotBlank() && repeat.isNotBlank()
        val passwordsMatch = passwordsFilled && password == repeat
        val agreementChecked = binding.cbAgreement.isChecked

        val enabled = validEmail && passwordsMatch && agreementChecked

        binding.btnNext.isEnabled = enabled
        binding.btnNext.alpha = if (enabled) 1f else 0.45f
    }

    private fun continueToNextStep() {
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        val repeat = binding.etRepeat.text?.toString().orEmpty()

        binding.tilEmail.error = null
        binding.tilPassword.error = null
        binding.tilRepeat.error = null

        when {
            email.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                binding.tilEmail.error = "Введите корректный адрес электронной почты."
                binding.etEmail.requestFocus()
            }

            password.isBlank() -> {
                binding.tilPassword.error = "Введите пароль."
                binding.etPassword.requestFocus()
            }

            repeat.isBlank() -> {
                binding.tilRepeat.error = "Повторите пароль."
                binding.etRepeat.requestFocus()
            }

            password != repeat -> {
                binding.tilRepeat.error = "Пароли не совпадают."
                binding.etRepeat.requestFocus()
            }

            !binding.cbAgreement.isChecked -> {
                Toast.makeText(
                    this,
                    "Необходимо согласиться с условиями обслуживания и политикой конфиденциальности.",
                    Toast.LENGTH_LONG
                ).show()
            }

            else -> {
                RegistrationData.email = email
                RegistrationData.password = password

                startActivity(
                    Intent(this, RegistrationStep2Activity::class.java)
                )
            }
        }
    }
}
