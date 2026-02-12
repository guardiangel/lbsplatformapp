package com.guiquansun.lbsplatformapp.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.guiquansun.lbsplatformapp.data.entity.HistoryEntity;

import java.util.List;

/**
 * 历史记录，用于后续数据分析等。
 */
@Dao
public interface HistoryDao {

    /**
     * 插入一条浏览记录
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insert(HistoryEntity history);

    /**
     * 获取某用户最近浏览记录（按时间倒序）
     */
    @Query("SELECT * FROM history WHERE userId = :userId ORDER BY viewedAt DESC")
    LiveData<List<HistoryEntity>> getHistoryLive(String userId);

    @Query("SELECT * FROM history WHERE userId = :userId ORDER BY viewedAt DESC")
    List<HistoryEntity> getHistorySync(String userId);

    /**
     * 清空某用户的浏览记录
     */
    @Query("DELETE FROM history WHERE userId = :userId")
    void clearForUser(String userId);
}
