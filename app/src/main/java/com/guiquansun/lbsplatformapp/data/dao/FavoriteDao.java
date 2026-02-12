package com.guiquansun.lbsplatformapp.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.guiquansun.lbsplatformapp.data.entity.FavoriteEntity;
import com.guiquansun.lbsplatformapp.data.entity.ServiceEntity;

import java.util.List;

/**
 * 收藏
 */
@Dao
public interface FavoriteDao {

    /**
     * 添加收藏
     * 如果同一userId + serviceId已存在，用REPLACE防止重复
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(FavoriteEntity favorite);

    /**
     * 删除单条收藏
     */
    @Query("DELETE FROM favorites WHERE userId = :userId AND serviceId = :serviceId")
    void deleteFavorite(String userId, String serviceId);

    /**
     * 清空某个用户的所有收藏
     */
    @Query("DELETE FROM favorites WHERE userId = :userId")
    void clearForUser(String userId);

    /**
     * 获取用户收藏列表（按收藏时间倒序）
     */
    @Query("SELECT * FROM favorites WHERE userId = :userId ORDER BY createdAt DESC")
    LiveData<List<FavoriteEntity>> getFavoritesLive(String userId);

    /**
     * 同步获取（不用 LiveData 时可以用）
     */
    @Query("SELECT * FROM favorites WHERE userId = :userId ORDER BY createdAt DESC")
    List<FavoriteEntity> getFavoritesSync(String userId);

    /**
     * 判断某个服务是否被该用户收藏
     */
    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE userId = :userId AND serviceId = :serviceId)")
    boolean isFavoriteSync(String userId, String serviceId);

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE userId = :userId AND serviceId = :serviceId)")
    LiveData<Boolean> isFavoriteLive(String userId, String serviceId);

    //查询该用户收藏的所有服务（返回 ServiceEntity 而不是 FavoriteEntity）
    @Query("SELECT s.* FROM services s " +
            "INNER JOIN favorites f ON s.serverId = f.serviceId " +
            "WHERE f.userId = :userId " +
            "ORDER BY s.name ASC")
    List<ServiceEntity> getFavoritesForUser(String userId);

    /**
     * 查找某条收藏记录
     * @param uid
     * @param serviceId
     * @return
     */
    @Query("SELECT * FROM favorites WHERE userId = :uid AND serviceId = :serviceId LIMIT 1")
    FavoriteEntity findOne(String uid, String serviceId);
}
