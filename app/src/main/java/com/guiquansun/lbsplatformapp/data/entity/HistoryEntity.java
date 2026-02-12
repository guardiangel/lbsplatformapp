package com.guiquansun.lbsplatformapp.data.entity;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "history")
public class HistoryEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String userId;
    public String serviceId;
    public long viewedAt;
}
