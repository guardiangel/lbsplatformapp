package com.guiquansun.lbsplatformapp.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.guiquansun.lbsplatformapp.data.entity.RatingEntity;

import java.util.List;

@Dao
public interface RatingDao {

    /**
     * 插入一条评分记录
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(RatingEntity rating);

    /**
     * 获取某个服务的评分列表（按时间倒序）
     */
    @Query("SELECT * FROM ratings WHERE serviceId = :serviceId ORDER BY createdAt DESC")
    LiveData<List<RatingEntity>> getRatingsForServiceLive(String serviceId);

    @Query("SELECT * FROM ratings WHERE serviceId = :serviceId ORDER BY createdAt DESC")
    List<RatingEntity> getRatingsForServiceSync(String serviceId);

    /**
     * 计算某个服务的平均分（用于同步计算写回 ServiceEntity.rating）
     */
    @Query("SELECT AVG(score) FROM ratings WHERE serviceId = :serviceId")
    Double getAverageScore(String serviceId);

    /**
     * 计算某个服务的评分数量
     */
    @Query("SELECT COUNT(*) FROM ratings WHERE serviceId = :serviceId")
    int getRatingCount(String serviceId);
}

