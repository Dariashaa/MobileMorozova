package com.example.mobilemorozova.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface FavoriteCarDao {
    @Query("SELECT * FROM favorite_cars ORDER BY brand COLLATE NOCASE, model COLLATE NOCASE")
    List<FavoriteCarEntity> getAll();

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_cars WHERE id = :carId)")
    boolean isFavorite(String carId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(FavoriteCarEntity car);

    @Query("DELETE FROM favorite_cars WHERE id = :carId")
    void deleteById(String carId);
}
