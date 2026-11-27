package com.example.mobilemorozova.data.local;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "favorite_cars")
public class FavoriteCarEntity {
    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "id")
    public String id;

    @ColumnInfo(name = "brand")
    public String brand;

    @ColumnInfo(name = "model")
    public String model;

    @ColumnInfo(name = "price_per_day")
    public double pricePerDay;

    @ColumnInfo(name = "transmission")
    public String transmission;

    @ColumnInfo(name = "fuel_type")
    public String fuelType;

    @ColumnInfo(name = "image_url")
    public String imageUrl;

    @ColumnInfo(name = "address")
    public String address;

    public FavoriteCarEntity(
            @NonNull String id,
            String brand,
            String model,
            double pricePerDay,
            String transmission,
            String fuelType,
            String imageUrl,
            String address
    ) {
        this.id = id;
        this.brand = brand;
        this.model = model;
        this.pricePerDay = pricePerDay;
        this.transmission = transmission;
        this.fuelType = fuelType;
        this.imageUrl = imageUrl;
        this.address = address;
    }
}
