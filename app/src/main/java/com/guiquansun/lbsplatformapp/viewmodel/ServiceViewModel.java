package com.guiquansun.lbsplatformapp.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.guiquansun.lbsplatformapp.data.db.AppDatabase;
import com.guiquansun.lbsplatformapp.data.repository.ServiceRepository;
import com.guiquansun.lbsplatformapp.data.entity.ServiceEntity;
import com.guiquansun.lbsplatformapp.preferences.UserPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * ServiceViewModel
 * - 连接 UI（HomeFragment / MapFragment 等）和数据层（ServiceRepository）
 * - 对外暴露 LiveData<List<ServiceEntity>> 方便界面观察
 * - 封装刷新、搜索、分类、筛选、排序配置等操作
 */
public class ServiceViewModel extends AndroidViewModel {

    /**
     * 排序模式（与 UserPreferences 中的 distance/rating/hot 对应）
     */
    public enum SortMode {
        DISTANCE,
        RATING,
        HOT
    }

    private final ServiceRepository repository;
    private final UserPreferences prefs;

    // 默认推荐列表（按评分或距离排序，由 Repository 内部根据 prefs 决定）
    //用来统一对外暴露首页服务列表
    private final MediatorLiveData<List<ServiceEntity>> allServices = new MediatorLiveData<>();
    private LiveData<List<ServiceEntity>> currentSource;

    // 用于filter（在内存里根据距离/评分再过滤一遍）
    private final MediatorLiveData<List<ServiceEntity>> filteredServices = new MediatorLiveData<>();

    public ServiceViewModel(@NonNull Application application) {
        super(application);

        AppDatabase db = AppDatabase.getInstance(application);
        prefs = new UserPreferences(application);
        repository = new ServiceRepository(db, prefs);

        applySortFromPrefs();
    }

    public void applySortFromPrefs() {
        SortMode mode = getSortModeFromPrefs();

        LiveData<List<ServiceEntity>> newSource;
        switch (mode) {
            case RATING:
                newSource = repository.getAllByRating();
                break;
            case HOT:
                newSource = repository.getAllByHot();
                break;
            case DISTANCE:
            default:
                newSource = repository.getAllByDistance();
                break;
        }

        //currentSource当前监听的是哪个LiveData，用来防止多源向UI发送数据。
        if (currentSource != null) {
            allServices.removeSource(currentSource);
        }
        currentSource = newSource;
        allServices.addSource(currentSource, list -> allServices.setValue(list));
    }

    /**
     * 首页/地图使用的主列表（已经按 prefs 中的排序方式排序）
     */
    public LiveData<List<ServiceEntity>> getServices() {
        return allServices;
    }

    /**
     * 关键字搜索（名称或地址），直接调用 Repository
     */
    public LiveData<List<ServiceEntity>> search(String keyword) {
        return repository.search(keyword);
    }


    /**
     * 刷新附近服务并同时更新排序模式：
     * 方便像 “距离优先/评分优先/热度优先” 这种场景使用。
     */
    public void refresh(double lat,
                        double lng,
                        int radius,
                        String category,
                        SortMode mode) {
        setSortMode(mode);
        repository.refreshNearbyServices(lat, lng, radius, category);
    }

    /**
     * 从 SharedPreferences 读取当前排序模式，并转成枚举
     */
    public SortMode getSortModeFromPrefs() {
        String mode = prefs.getSortMode(); // "distance" / "rating" / "hot"
        if ("rating".equals(mode)) {
            return SortMode.RATING;
        } else if ("hot".equals(mode)) {
            return SortMode.HOT;
        } else {
            return SortMode.DISTANCE;
        }
    }

    /**
     * 设置排序模式，写入 SharedPreferences（Repository刷新时会读这个值）
     */
    public void setSortMode(SortMode mode) {
        String value;
        switch (mode) {
            case RATING:
                value = "rating";
                break;
            case HOT:
                value = "hot";
                break;
            case DISTANCE:
            default:
                value = "distance";
                break;
        }
        prefs.setSortMode(value);
        //立刻切换LiveData源，让列表顺序马上变化
        applySortFromPrefs();
    }
}
