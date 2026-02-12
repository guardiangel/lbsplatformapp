package com.guiquansun.lbsplatformapp.data.repository;

import android.util.Log;

import androidx.lifecycle.LiveData;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.guiquansun.lbsplatformapp.data.dao.FavoriteDao;
import com.guiquansun.lbsplatformapp.data.db.AppDatabase;
import com.guiquansun.lbsplatformapp.data.entity.FavoriteEntity;
import com.guiquansun.lbsplatformapp.data.entity.ServiceEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * FavoriteRepository
 * 负责收藏功能的数据同步：
 * 本地：Room (FavoriteDao)
 * 远端：Firestore (/users/{uid}/favorites/{serviceId})
 */
public class FavoriteRepository {

    private static final String TAG = "FavoriteRepository";

    private final FavoriteDao favoriteDao;
    private final FirebaseFirestore firestore;
    private final Executor ioExecutor = Executors.newSingleThreadExecutor();

    public FavoriteRepository(AppDatabase db) {
        this.favoriteDao = db.favoriteDao();
        this.firestore = FirebaseFirestore.getInstance();
    }

    /**
     * 获取某个用户的收藏列表 LiveData：让UI自动观察数据库数据，并在数据变化时自动更新 UI
     */
    public LiveData<List<FavoriteEntity>> getFavoritesLive(String userId) {
        return favoriteDao.getFavoritesLive(userId);
    }

    /**
     * 某个服务是否已被该用户收藏
     */
    public LiveData<Boolean> isFavoriteLive(String userId, String serviceId) {
        return favoriteDao.isFavoriteLive(userId, serviceId);
    }

    /**
     * 添加收藏：
     * 先写Firestore
     * 成功后写Room
     */
    public void addFavorite(String userId, ServiceEntity service) {
        FavoriteEntity entity = buildFavoriteEntity(userId, service);
        Map<String, Object> remote = buildRemoteMap(entity);

        CollectionReference col = userFavoritesCollection(userId);
        col.document(service.serverId)
                .set(remote)
                .addOnSuccessListener(unused -> {
                    Log.d(TAG, "Firestore add favorite success");
                    ioExecutor.execute(() -> favoriteDao.insert(entity));
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Firestore add favorite failed: " + e.getMessage());
                });
    }

    /**
     * 取消收藏：
     * 先删Firestore
     * 成功后删Room
     */
    public void removeFavorite(String userId, String serviceId) {
        CollectionReference col = userFavoritesCollection(userId);
        col.document(serviceId)
                .delete()
                .addOnSuccessListener(unused -> {
                    Log.d(TAG, "Firestore remove favorite success");
                    ioExecutor.execute(() -> favoriteDao.deleteFavorite(userId, serviceId));
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Firestore remove favorite failed: " + e.getMessage());
                });
    }

    /**
     * 切换收藏状态：
     * 如果已收藏：取消
     * 如果未收藏：添加
     * Room 查询必须在子线程执行，否则报错
     */
    public void toggleFavorite(String userId, ServiceEntity service) {
        ioExecutor.execute(() -> {
            boolean isFav = favoriteDao.isFavoriteSync(userId, service.serverId);
            if (isFav) {
                removeFavorite(userId, service.serverId);
            } else {
                addFavorite(userId, service);
            }
        });
    }


    /**
     * 从 Firestore 同步当前用户的收藏到本地：
     * 登录成功或从设置页手动触发都可以调用
     * 拉取 /users/{uid}/favorites下所有文档
     * 覆盖本地该用户的收藏记录
     */
    public void syncFromRemote(String userId) {
        ioExecutor.execute(() -> {
            try {
                List<DocumentSnapshot> docs = Tasks.await(
                        userFavoritesCollection(userId).get()
                ).getDocuments();

                List<FavoriteEntity> list = new ArrayList<>();
                for (DocumentSnapshot doc : docs) {
                    FavoriteEntity e = fromDocument(userId, doc);
                    if (e != null) {
                        list.add(e);
                    }
                }

                favoriteDao.clearForUser(userId);
                for (FavoriteEntity e : list) {
                    favoriteDao.insert(e);
                }

                Log.d(TAG, "sync From Remote success, count=" + list.size());
            } catch (Exception e) {
                Log.e(TAG, "sync From Remote failed: " + e.getMessage());
            }
        });
    }

    /*辅助方法*/
    private CollectionReference userFavoritesCollection(String userId) {
        return firestore.collection("users")
                .document(userId)
                .collection("favorites");
    }

    /**
     * 用ServiceEntity构建一条 FavoriteEntity（本地结构）
     */
    private FavoriteEntity buildFavoriteEntity(String userId, ServiceEntity service) {
        FavoriteEntity e = new FavoriteEntity();
        e.userId = userId;
        e.serviceId = service.serverId;
        e.name = service.name;
        e.category = service.category;
        e.address = service.address;
        e.latitude = service.latitude;
        e.longitude = service.longitude;
        e.createdAt = System.currentTimeMillis();
        e.rating = service.rating;
        e.ratingCount = service.ratingCount;
        return e;
    }

    /**
     * 构建要写入Firestore的Map（远端字段结构）
     */
    private Map<String, Object> buildRemoteMap(FavoriteEntity e) {
        Map<String, Object> map = new HashMap<>();
        map.put("serviceId", e.serviceId);
        map.put("name", e.name);
        map.put("category", e.category);
        map.put("address", e.address);
        map.put("latitude", e.latitude);
        map.put("rating", e.rating);
        map.put("ratingCount", e.ratingCount);
        map.put("longitude", e.longitude);
        map.put("createdAt", e.createdAt);
        return map;
    }

    /**
     * 从Firestore DocumentSnapshot 还原成 FavoriteEntity
     */
    private FavoriteEntity fromDocument(String userId, DocumentSnapshot doc) {
        if (!doc.exists()) return null;
        FavoriteEntity e = new FavoriteEntity();
        e.userId = userId;
        e.serviceId = doc.getString("serviceId");
        e.name = doc.getString("name");
        e.category = doc.getString("category");
        e.address = doc.getString("address");
        Double lat = doc.getDouble("latitude");
        Double lng = doc.getDouble("longitude");
        Long createdAt = doc.getLong("createdAt");
        e.latitude = lat != null ? lat : 0.0;
        e.longitude = lng != null ? lng : 0.0;
        e.createdAt = createdAt != null ? createdAt : 0L;
        e.rating = doc.getDouble("rating");
        e.ratingCount = doc.getLong("ratingCount");
        return e;
    }
}
