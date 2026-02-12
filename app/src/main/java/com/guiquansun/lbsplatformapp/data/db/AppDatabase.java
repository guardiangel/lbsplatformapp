package com.guiquansun.lbsplatformapp.data.db;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.guiquansun.lbsplatformapp.data.dao.FavoriteDao;
import com.guiquansun.lbsplatformapp.data.dao.FeedbackDao;
import com.guiquansun.lbsplatformapp.data.dao.HistoryDao;
import com.guiquansun.lbsplatformapp.data.dao.RatingDao;
import com.guiquansun.lbsplatformapp.data.dao.ServiceDao;
import com.guiquansun.lbsplatformapp.data.entity.FavoriteEntity;
import com.guiquansun.lbsplatformapp.data.entity.FeedbackEntity;
import com.guiquansun.lbsplatformapp.data.entity.HistoryEntity;
import com.guiquansun.lbsplatformapp.data.entity.RatingEntity;
import com.guiquansun.lbsplatformapp.data.entity.ServiceEntity;

@Database(
        entities = {
                ServiceEntity.class,
                FavoriteEntity.class,
                HistoryEntity.class,
                RatingEntity.class,
                FeedbackEntity.class
        },
        version = 2,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    public abstract ServiceDao serviceDao();

    public abstract FavoriteDao favoriteDao();

    public abstract HistoryDao historyDao();

    public abstract RatingDao ratingDao();

    public abstract FeedbackDao feedbackDao();

    private static class DatabaseHolder {
        private static AppDatabase INSTANCE;
    }

    public static AppDatabase getInstance(Context context) {
        if (DatabaseHolder.INSTANCE == null) {
            DatabaseHolder.INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "lbsplatformapp"
                    ).fallbackToDestructiveMigration()//Schema变了，删除重建数据库。开发库使用，注意需要修改上面的version
                    .build();
        }
        return DatabaseHolder.INSTANCE;
    }
}
