package com.example.mobilemorozova.presentation.main

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.example.mobilemorozova.R
import com.example.mobilemorozova.domain.model.Car
import java.text.NumberFormat
import java.util.Locale

class CarAdapter(
    private val onDetails: (Car) -> Unit,
    private val onBook: (Car) -> Unit
) : RecyclerView.Adapter<CarAdapter.CarViewHolder>() {

    private val items = mutableListOf<Car>()

    fun submitList(cars: List<Car>) {
        items.clear()
        items.addAll(cars)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CarViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_car, parent, false)
        return CarViewHolder(view)
    }

    override fun onBindViewHolder(holder: CarViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class CarViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val title: TextView = view.findViewById(R.id.tvCarTitle)
        private val brand: TextView = view.findViewById(R.id.tvCarBrand)
        private val price: TextView = view.findViewById(R.id.tvCarPrice)
        private val transmission: TextView = view.findViewById(R.id.tvTransmission)
        private val fuelType: TextView = view.findViewById(R.id.tvFuelType)
        private val details: View = view.findViewById(R.id.btnCarDetails)
        private val book: View = view.findViewById(R.id.btnCarBook)
        private val image: ImageView = view.findViewById(R.id.ivCarImage)

        fun bind(car: Car) {
            // Временно используем одну и ту же фотографию для всех автомобилей.
            image.setImageResource(R.drawable.car_placeholder)

            title.text = car.model.ifBlank { car.title }
            brand.text = car.brand
            price.text = "${NumberFormat.getNumberInstance(Locale("ru", "RU")).format(car.pricePerDay)}₽"
            transmission.text = car.transmission.ifBlank { "А/Т" }
            fuelType.text = car.fuelType.ifBlank { "Бензин" }

            details.setOnClickListener { onDetails(car) }
            book.setOnClickListener { onBook(car) }
        }
    }
}
