package com.example.mobilemorozova.presentation.registration

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.example.mobilemorozova.data.remote.SupabaseRestClient
import com.example.mobilemorozova.databinding.ActivityRegistrationStep3Binding
import com.example.mobilemorozova.presentation.success.RegistrationSuccessActivity
import com.google.android.material.datepicker.MaterialDatePicker
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class RegistrationStep3Activity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistrationStep3Binding

    private val supabase by lazy {
        SupabaseRestClient(this)
    }

    private var photoTarget = ""
    private var cameraUri: Uri? = null

    private var currentUpload = "Создание аккаунта"

    // Галерея
    private val gallery =
        registerForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                savePickedPhoto(uri)
            }
        }

    // Камера
    private val camera =
        registerForActivityResult(
            ActivityResultContracts.TakePicture()
        ) { success ->

            if (success) {
                cameraUri?.let {
                    savePickedPhoto(it)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityRegistrationStep3Binding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.etLicense.setText(RegistrationData.driverLicense)
        binding.etIssueDate.setText(RegistrationData.issueDate)

        // Автоматически обновляем доступность кнопки при изменении обязательных данных.
        binding.etLicense.doAfterTextChanged {
            binding.etLicense.error = null
            updateNextButtonState()
        }
        binding.etIssueDate.doAfterTextChanged {
            binding.etIssueDate.error = null
            updateNextButtonState()
        }

        binding.btnBack.setOnClickListener {
            finish()
        }

        // Фото профиля
        binding.profilePhotoContainer.setOnClickListener {
            chooseSource("profile")
        }

        // Фото водительского удостоверения
        binding.btnLicensePhoto.setOnClickListener {
            chooseSource("license")
        }

        binding.ivLicensePhoto.setOnClickListener {
            chooseSource("license")
        }

        // Фото паспорта
        binding.btnPassportPhoto.setOnClickListener {
            chooseSource("passport")
        }

        binding.ivPassportPhoto.setOnClickListener {
            chooseSource("passport")
        }

        // Дата выдачи
        binding.etIssueDate.setOnClickListener {
            showIssueDatePicker()
        }

        // Отображаем ранее выбранные фотографии
        updatePhotoLabels()
        updateNextButtonState()

        // Завершение регистрации
        binding.btnNext.setOnClickListener {
            finishRegistration()
        }
    }

    // Выбор источника фотографии
    private fun chooseSource(target: String) {

        photoTarget = target

        AlertDialog.Builder(this)
            .setTitle("Добавить фотографию")
            .setItems(
                arrayOf(
                    "Сделать фотографию",
                    "Выбрать из галереи"
                )
            ) { _, which ->

                if (which == 0) {
                    takePhoto()
                } else {
                    gallery.launch(
                        PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    )
                }

            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    // Открытие камеры
    private fun takePhoto() {

        val file = File(
            cacheDir,
            "${photoTarget}_${System.currentTimeMillis()}.jpg"
        )

        cameraUri = FileProvider.getUriForFile(
            this,
            "$packageName.fileprovider",
            file
        )

        camera.launch(cameraUri!!)
    }

    // Сохранение выбранной фотографии
    private fun savePickedPhoto(uri: Uri) {

        when (photoTarget) {

            "profile" -> {
                RegistrationData.profilePhoto = uri.toString()
            }

            "license" -> {
                RegistrationData.licensePhoto = uri.toString()
            }

            "passport" -> {
                RegistrationData.passportPhoto = uri.toString()
            }
        }

        updatePhotoLabels()
    }

    // Отображение фотографий на экране
    private fun updatePhotoLabels() {

        // Фото профиля
        RegistrationData.profilePhoto?.let {

            binding.ivProfilePhoto.setImageURI(Uri.parse(it))

            binding.ivProfilePhoto.visibility = View.VISIBLE
            binding.tvProfilePhoto.text = ""

        } ?: run {

            binding.ivProfilePhoto.setImageDrawable(null)
            binding.ivProfilePhoto.visibility = View.GONE

            binding.tvProfilePhoto.text = "Добавить\nфото +"
        }

        // Водительское удостоверение
        RegistrationData.licensePhoto?.let {

            binding.ivLicensePhoto.setImageURI(Uri.parse(it))
            binding.ivLicensePhoto.visibility = View.VISIBLE

            binding.tvLicensePhotoStatus.text = "Фото выбрано"

        } ?: run {

            binding.ivLicensePhoto.setImageDrawable(null)
            binding.ivLicensePhoto.visibility = View.GONE

            binding.tvLicensePhotoStatus.text = "Загрузить фото"
        }

        // Паспорт
        RegistrationData.passportPhoto?.let {

            binding.ivPassportPhoto.setImageURI(Uri.parse(it))
            binding.ivPassportPhoto.visibility = View.VISIBLE

            binding.tvPassportPhotoStatus.text = "Фото выбрано"

        } ?: run {

            binding.ivPassportPhoto.setImageDrawable(null)
            binding.ivPassportPhoto.visibility = View.GONE

            binding.tvPassportPhotoStatus.text = "Загрузить фото"
        }

        updateNextButtonState()
    }

    // Кнопка активна только при заполнении всех обязательных полей и выборе двух документов.
    private fun updateNextButtonState() {
        val license = binding.etLicense.text?.toString()?.trim().orEmpty()
        val date = binding.etIssueDate.text?.toString()?.trim().orEmpty()

        val enabled = license.length == 10 &&
                license.all { it.isDigit() } &&
                isValidDate(date, "dd/MM/yyyy") &&
                !RegistrationData.licensePhoto.isNullOrBlank() &&
                !RegistrationData.passportPhoto.isNullOrBlank()

        binding.btnNext.isEnabled = enabled
        binding.btnNext.alpha = if (enabled) 1f else 0.45f
    }

    // Завершение регистрации
    private fun finishRegistration() {

        val license = binding.etLicense.text
            ?.toString()
            ?.trim()
            .orEmpty()

        val date = binding.etIssueDate.text
            ?.toString()
            ?.trim()
            .orEmpty()

        if (license.length != 10) {
            Toast.makeText(
                this,
                "Введите корректный номер водительского удостоверения.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (date.isBlank()) {
            Toast.makeText(
                this,
                "Укажите дату выдачи удостоверения.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (!isValidDate(date, "dd/MM/yyyy")) {
            Toast.makeText(
                this,
                "Введите корректную дату выдачи.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (RegistrationData.licensePhoto.isNullOrBlank()) {
            Toast.makeText(
                this,
                "Загрузите фото водительского удостоверения.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (RegistrationData.passportPhoto.isNullOrBlank()) {
            Toast.makeText(
                this,
                "Загрузите фото паспорта.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        RegistrationData.driverLicense = license
        RegistrationData.issueDate = date

        binding.btnNext.isEnabled = false
        binding.btnNext.text = "Регистрация..."

        lifecycleScope.launch {

            try {

                // 1. Создание аккаунта
                currentUpload = "Создание аккаунта"

                val uid = supabase.signUp(
                    RegistrationData.email,
                    RegistrationData.password
                )

                val token = supabase.accessToken

                if (token.isNullOrBlank()) {

                    Toast.makeText(
                        this@RegistrationStep3Activity,
                        "Аккаунт создан. Подтвердите email через письмо Supabase, затем войдите в приложение.",
                        Toast.LENGTH_LONG
                    ).show()

                    return@launch
                }

                // 2. Загрузка фотографии профиля
                currentUpload = "Загрузка фотографии профиля"

                binding.tvProfilePhoto.text = "Загрузка..."

                val profilePath =
                    RegistrationData.profilePhoto?.let {

                        supabase.uploadPhoto(
                            this@RegistrationStep3Activity,
                            Uri.parse(it),
                            "profile.jpg"
                        )
                    }

                binding.tvProfilePhoto.text = "✓"

                // 3. Загрузка водительского удостоверения
                currentUpload = "Загрузка водительского удостоверения"

                binding.tvLicensePhotoStatus.text = "Загрузка..."

                val licensePath = supabase.uploadPhoto(
                    this@RegistrationStep3Activity,
                    Uri.parse(RegistrationData.licensePhoto!!),
                    "driver_license.jpg"
                )

                binding.tvLicensePhotoStatus.text = "Загружено ✓"

                // 4. Загрузка паспорта
                currentUpload = "Загрузка паспорта"

                binding.tvPassportPhotoStatus.text = "Загрузка..."

                val passportPath = supabase.uploadPhoto(
                    this@RegistrationStep3Activity,
                    Uri.parse(RegistrationData.passportPhoto!!),
                    "passport.jpg"
                )

                binding.tvPassportPhotoStatus.text = "Загружено ✓"

                // 5. Подготовка данных профиля
                currentUpload = "Подготовка профиля"

                val profile = JSONObject()
                    .put("id", uid)
                    .put("email", RegistrationData.email)
                    .put("surname", RegistrationData.surname)
                    .put("first_name", RegistrationData.firstName)
                    .put("patronymic", RegistrationData.patronymic)
                    .put(
                        "birth_date",
                        toIsoDate(
                            RegistrationData.birthDate,
                            "MM/dd/yyyy"
                        )
                    )
                    .put("gender", RegistrationData.gender)
                    .put("driver_license_number", license)
                    .put(
                        "driver_license_issue_date",
                        toIsoDate(date, "dd/MM/yyyy")
                    )
                    .put(
                        "profile_photo_path",
                        profilePath ?: JSONObject.NULL
                    )
                    .put("driver_license_photo_path", licensePath)
                    .put("passport_photo_path", passportPath)

                // 6. Сохранение профиля в Supabase
                currentUpload = "Сохранение профиля в базе данных"

                supabase.saveProfile(profile)

                android.util.Log.d(
                    "REGISTRATION",
                    "Регистрация успешно завершена. UID: $uid"
                )

                // 7. Переход на экран поздравления
                startActivity(
                    Intent(
                        this@RegistrationStep3Activity,
                        RegistrationSuccessActivity::class.java
                    )
                )

                finish()

            } catch (e: Exception) {

                android.util.Log.e(
                    "REGISTRATION_ERROR",
                    "Ошибка на этапе: $currentUpload",
                    e
                )

                showRegistrationError(e)

            } finally {

                binding.btnNext.text = "Далее"
                updateNextButtonState()
            }
        }
    }

    // Отображение ошибки
    private fun showRegistrationError(e: Exception) {

        val errorText = buildString {

            appendLine("Этап: $currentUpload")
            appendLine()
            appendLine(e.message ?: "Неизвестная ошибка")
            appendLine()
            append(e.stackTraceToString())
        }

        AlertDialog.Builder(this)
            .setTitle("Ошибка регистрации")
            .setMessage(errorText)
            .setPositiveButton("OK", null)
            .setNeutralButton("Копировать") { _, _ ->

                val clipboard =
                    getSystemService(Context.CLIPBOARD_SERVICE)
                            as ClipboardManager

                clipboard.setPrimaryClip(
                    ClipData.newPlainText(
                        "Ошибка регистрации",
                        errorText
                    )
                )

                Toast.makeText(
                    this,
                    "Ошибка скопирована",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .show()
    }

    // Выбор даты выдачи удостоверения
    private fun showIssueDatePicker() {

        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Выберите дату выдачи")
            .build()

        picker.addOnPositiveButtonClickListener { millis ->

            val format = SimpleDateFormat(
                "dd/MM/yyyy",
                Locale.getDefault()
            ).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }

            binding.etIssueDate.setText(
                format.format(Date(millis))
            )
        }

        picker.show(
            supportFragmentManager,
            "issue_date"
        )
    }

    // Проверка даты
    private fun isValidDate(
        value: String,
        pattern: String
    ): Boolean {

        return try {

            val format = SimpleDateFormat(
                pattern,
                Locale.US
            ).apply {
                isLenient = false
            }

            val parsed = format.parse(value)

            parsed != null &&
                    format.format(parsed) == value

        } catch (e: Exception) {
            false
        }
    }

    // Преобразование даты в формат базы данных
    private fun toIsoDate(
        value: String,
        pattern: String
    ): String {

        val inputFormat = SimpleDateFormat(
            pattern,
            Locale.US
        ).apply {
            isLenient = false
        }

        val date = inputFormat.parse(value)
            ?: throw IllegalArgumentException(
                "Некорректная дата: $value"
            )

        return SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.US
        ).format(date)
    }
}
