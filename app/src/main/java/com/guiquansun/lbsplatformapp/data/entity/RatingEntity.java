package com.guiquansun.lbsplatformapp.data.entity;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
@Entity(tableName = "ratings")
public class RatingEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String userId;
    public String serviceId;
    public int score;
    public String comment;
    public long createdAt;
}