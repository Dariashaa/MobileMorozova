package com.example.mobilemorozova.presentation.landlord

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mobilemorozova.data.remote.SupabaseRestClient
import com.example.mobilemorozova.databinding.ActivityAddCarPhotosBinding
import kotlinx.coroutines.launch

class AddCarPhotosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddCarPhotosBinding
    private lateinit var photoViews: List<ImageView>
    private val selectedUris = arrayOfNulls<Uri>(5)
    private val supabase by lazy { SupabaseRestClient(this) }

    private val photoPicker =
        registerForActivityResult(
            ActivityResultContracts.PickMultipleVisualMedia(5)
        ) { uris: List<Uri> ->

            uris.forEachIndexed { index, uri ->
                if (index < photoViews.size) {
                    selectedUris[index] = uri
                    photoViews[index].setImageURI(uri)
                    photoViews[index].tag = uri.toString()
                    photoViews[index].scaleType = ImageView.ScaleType.CENTER_CROP
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddCarPhotosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        photoViews = listOf(
            binding.ivPhotoMain,
            binding.ivPhotoRear,
            binding.ivPhotoWheel,
            binding.ivPhotoSide,
            binding.ivPhotoFront
        )

        binding.btnBack.setOnClickListener { finish() }

        photoViews.forEach { imageView ->
            imageView.setOnClickListener {
                photoPicker.launch(
                    PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            }
        }

        binding.btnNext.setOnClickListener {
            val photos = selectedUris.filterNotNull()
            if (photos.isEmpty()) {
                Toast.makeText(
                    this,
                    "Добавьте хотя бы одну фотографию автомобиля",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                submitCar(photos)
            }
        }
    }

    private fun submitCar(uris: List<Uri>) {
        setLoading(true)

        lifecycleScope.launch {
            try {
                val address = intent.getStringExtra(AddCarStep2Activity.EXTRA_ADDRESS).orEmpty()
                val year = intent.getStringExtra(AddCarStep2Activity.EXTRA_YEAR)?.toIntOrNull()
                    ?: throw IllegalArgumentException("Не удалось получить год выпуска. Вернитесь на предыдущий экран.")
                val brand = intent.getStringExtra(AddCarStep2Activity.EXTRA_BRAND).orEmpty()
                val model = intent.getStringExtra(AddCarStep2Activity.EXTRA_MODEL).orEmpty()
                val transmission = intent.getStringExtra(AddCarStep2Activity.EXTRA_TRANSMISSION).orEmpty()
                val mileage = intent.getStringExtra(AddCarStep2Activity.EXTRA_MILEAGE)?.toIntOrNull()
                    ?: throw IllegalArgumentException("Не удалось получить пробег. Вернитесь на предыдущий экран.")
                val description = intent.getStringExtra(AddCarStep2Activity.EXTRA_DESCRIPTION).orEmpty()

                if (address.isBlank() || brand.isBlank() || model.isBlank() || transmission.isBlank()) {
                    throw IllegalArgumentException("Не все данные автомобиля заполнены. Вернитесь на предыдущие экраны.")
                }

                val uploadedPaths = mutableListOf<String>()
                uris.forEachIndexed { index, uri ->
                    uploadedPaths += supabase.uploadCarPhoto(
                        context = this@AddCarPhotosActivity,
                        uri = uri,
                        index = index + 1
                    )
                }

                supabase.createCar(
                    address = address,
                    year = year,
                    brand = brand,
                    model = model,
                    transmission = transmission,
                    mileage = mileage,
                    description = description,
                    photoPaths = uploadedPaths
                )

                startActivity(Intent(this@AddCarPhotosActivity, AddCarSuccessActivity::class.java))
                finish()
            } catch (e: Exception) {
                Toast.makeText(
                    this@AddCarPhotosActivity,
                    e.message ?: "Не удалось добавить автомобиль.",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                setLoading(false)
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.btnNext.isEnabled = !loading
        binding.btnNext.text = if (loading) "Сохраняем..." else "Далее"
    }
}
