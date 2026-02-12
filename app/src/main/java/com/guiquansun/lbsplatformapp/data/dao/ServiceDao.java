package com.guiquansun.lbsplatformapp.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.guiquansun.lbsplatformapp.data.entity.ServiceEntity;

import java.util.List;

@Dao
public interface ServiceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<ServiceEntity> list);

    @Query("SELECT * FROM services ORDER BY rating DESC")
    LiveData<List<ServiceEntity>> getAllByRating();

    @Query("SELECT * FROM services WHERE category = :category ORDER BY rating DESC")
    LiveData<List<ServiceEntity>> getByCategory(String category);

    @Query("SELECT * FROM services WHERE name LIKE '%' || :keyword || '%' " +
            "OR address LIKE '%' || :keyword || '%'")
    LiveData<List<ServiceEntity>> search(String keyword);

    // 简单筛选：距离+评分
    @Query("SELECT * FROM services WHERE distanceMeters <= :maxDistance " +
            "AND rating >= :minRating")
    LiveData<List<ServiceEntity>> filter(double maxDistance, double minRating);

    @Query("DELETE FROM services")
    void clearAll();

    @Query("SELECT * FROM services WHERE serverId = :serverId LIMIT 1")
    ServiceEntity getByServerIdSync(String serverId);

    @Query("UPDATE services SET phone = :phone, website = :website, openingHours = :openingHours " +
            "WHERE serverId = :serverId")
    void updateServiceDetails(String serverId, String phone, String website, String openingHours);

    @Query("SELECT * FROM services ORDER BY distanceMeters ASC")
    LiveData<List<ServiceEntity>> getAllByDistance();

    @Query("SELECT * FROM services ORDER BY ratingCount DESC")
    LiveData<List<ServiceEntity>> getAllByHot();
}
