package com.guiquansun.lbsplatformapp.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * 用户输入的反馈内容。
 */
@Entity(tableName = "feedback")
public class FeedbackEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String userId;
    public String content;
    public long createdAt;
}