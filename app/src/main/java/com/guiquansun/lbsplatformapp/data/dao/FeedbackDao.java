package com.guiquansun.lbsplatformapp.data.dao;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.guiquansun.lbsplatformapp.data.entity.FeedbackEntity;

import java.util.List;

@Dao
public interface FeedbackDao {
    /**
     * 插入一条反馈
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insert(FeedbackEntity feedback);

    /**
     * 获取某个用户提交过的反馈（按时间倒序）
     */
    @Query("SELECT * FROM feedback WHERE userId = :userId ORDER BY createdAt DESC")
    LiveData<List<FeedbackEntity>> getFeedbackForUserLive(String userId);

    @Query("SELECT * FROM feedback ORDER BY createdAt DESC")
    LiveData<List<FeedbackEntity>> getAllFeedbackLive();
}

