package com.guiquansun.lbsplatformapp.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "services",
        indices = {
                @Index(value = "serverId", unique = true)
        }
)
public class ServiceEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String serverId;//唯一记录
    public String name;
    public String category;
    public double latitude;
    public double longitude;
    public double rating;
    public int ratingCount;//评价人数
    public String address;
    public String phone;
    public String openingHours;
    public String description;

    public double distanceMeters;
    public long lastUpdated;

    public String website;
}
