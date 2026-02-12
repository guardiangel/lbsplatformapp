package com.guiquansun.lbsplatformapp.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

import androidx.annotation.NonNull;
import androidx.room.Index;

/**
 *FavoriteEntity本地收藏表
 *用户和服务的关系，复合主键，用来保证用户不重复收藏同一个服务：
 *   userId + serviceId 唯一
 * serviceId来自 Google Places的place_id
 */
@Entity(
        tableName = "favorites",
        indices = {
                @Index(value = {"userId", "serviceId"}, unique = true)
        }
)
public class FavoriteEntity {
    public FavoriteEntity() {}
    @PrimaryKey(autoGenerate = true)
    public long id;//本地数据库主键

    @NonNull
    public String userId;//Firestore users/{uid} 对应

    @NonNull
    public String serviceId;//服务唯一标识Google place_id
    public String name;
    public String category;//分类
    public String address;
    public double latitude;//纬度
    public double longitude;//经度
    // 收藏时间（毫秒），用来排序，本示例应用还当作热度排序使用。
    public long createdAt;
    public double rating;//评分
    public long ratingCount;//评分人数
}
