package com.guiquansun.lbsplatformapp.data.repository;
import android.location.Location;
import android.util.Log;

import androidx.lifecycle.LiveData;

import com.guiquansun.lbsplatformapp.constant.CategoryMapper;
import com.guiquansun.lbsplatformapp.constant.Constants;
import com.guiquansun.lbsplatformapp.data.dao.ServiceDao;
import com.guiquansun.lbsplatformapp.data.db.AppDatabase;
import com.guiquansun.lbsplatformapp.data.entity.ServiceEntity;
import com.guiquansun.lbsplatformapp.data.resvo.PlacesNearbyResponse;
import com.guiquansun.lbsplatformapp.preferences.UserPreferences;
import com.guiquansun.lbsplatformapp.service.ApiClient;
import com.guiquansun.lbsplatformapp.service.GooglePlacesApiService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ServiceRepository {

    private static final String TAG = "ServiceRepository";

    private final ServiceDao serviceDao;
    private final GooglePlacesApiService placesApi;
    private final UserPreferences prefs;

    public ServiceRepository(AppDatabase db, UserPreferences prefs) {
        this.serviceDao = db.serviceDao();
        this.placesApi = ApiClient.getPlacesApiService();
        this.prefs = prefs;
    }


    public LiveData<List<ServiceEntity>> search(String keyword) {
        return serviceDao.search(keyword);
    }

    /**
     * 按设置里面的情况进行排序
     * @return
     */
    public LiveData<List<ServiceEntity>> getAllServicesSorted() {
        String mode = prefs.getSortMode(); // distance/rating/ hot
        if ("rating".equals(mode)) {
            return serviceDao.getAllByRating();
        } else if ("hot".equals(mode)) {
            return serviceDao.getAllByHot();
        } else {
            return serviceDao.getAllByDistance();
        }
    }

    /**
     *使用Google Places Nearby Search 刷新附近服务
     *
     * @param lat
     *      用户纬度
     * @param lng
     *      用户经度
     * @param radius
     *      米
     * @param category
     *      这里会映射成 Google Places 的 type 参数
     */
    public void refreshNearbyServices(double lat, double lng, int radius, String category) {
        String location = lat + "," + lng;
        String type = mapCategoryToPlacesType(category);

        placesApi.getNearbyPlaces(location, radius, type, Constants.PLACES_API_KEY)
                .enqueue(new Callback<PlacesNearbyResponse>() {
                    @Override
                    public void onResponse(Call<PlacesNearbyResponse> call,
                                           Response<PlacesNearbyResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            List<ServiceEntity> list = mapToEntities(response.body(), lat, lng);
                            new Thread(() -> {
                                serviceDao.clearAll();
                                serviceDao.insertAll(list);
                            }).start();
                        } else {
                            Log.e(TAG, "Places API error: " + response.code());
                        }
                    }
                    @Override
                    public void onFailure(Call<PlacesNearbyResponse> call, Throwable t) {
                        Log.e(TAG, "Places API failure: " + t.getMessage());
                    }
                });
    }

    /**
     * 把category 映射到 Google Places 的 type 参数
     * 分类是后续重点，因为Google返回的并不是其内部细化分类（API的返回结果与Google Map显示结果不同）。
     */
    private String mapCategoryToPlacesType(String category) {
        if (category == null || category.isEmpty()) return null;
        switch (category) {
            case "dining":
                return "restaurant";
            case "medical":
                return "hospital";
            case "housekeeping":
                // 暂时用 laundromat，当作家政示例
                return "laundry";
            case "repair":
                // 以后细化，
                return "store";
            default:
                return null;
        }
    }

    /**
     * 把Google Places 返回结果转成ServiceEntity，并计算距离+排序
     */
    private List<ServiceEntity> mapToEntities(PlacesNearbyResponse resp,
                                              double userLat, double userLng) {
        List<ServiceEntity> result = new ArrayList<>();
        if (resp.results == null) return result;

        for (PlacesNearbyResponse.PlaceResult r : resp.results) {
            if (r.geometry == null || r.geometry.location == null) continue;

            Log.d("r",r.toString());

            ServiceEntity e = new ServiceEntity();
            e.serverId = r.placeId;
            e.name = r.name;
            e.latitude = r.geometry.location.lat;
            e.longitude = r.geometry.location.lng;
            e.category =  CategoryMapper.mapFromStrings(r.types, r.name);
            e.rating = r.rating != null ? r.rating : 0.0;
            e.ratingCount = r.userRatingsTotal != null ? r.userRatingsTotal : 0;
            e.address = r.address;
            e.phone = null;        // Nearby Search默认不返回电话
            e.openingHours = null; // 同上
            e.description = null;

            e.distanceMeters = calcDistance(userLat, userLng,
                    e.latitude, e.longitude);
            e.lastUpdated = System.currentTimeMillis();
            result.add(e);
        }
        String sortMode = prefs.getSortMode(); // distance/rating/hot
        Comparator<ServiceEntity> comparator;
        switch (sortMode) {
            case "rating":
                comparator = (a, b) -> {
                    int c = -Double.compare(a.rating, b.rating);
                    if (c != 0) return c;
                    return Double.compare(a.distanceMeters, b.distanceMeters);
                };
                break;
            case "hot":
                comparator = (a, b) -> {
                    int c = -Integer.compare(a.ratingCount, b.ratingCount);
                    if (c != 0) return c;
                    return Double.compare(a.distanceMeters, b.distanceMeters);
                };
                break;
            default:
                comparator = (a, b) -> {
                    int c = Double.compare(a.distanceMeters, b.distanceMeters);
                    if (c != 0) return c;
                    return -Double.compare(a.rating, b.rating);
                };
        }

        return result;
    }

    private float calcDistance(double lat1, double lng1, double lat2, double lng2) {
        float[] result = new float[1];
        Location.distanceBetween(lat1, lng1, lat2, lng2, result);
        return result[0];
    }

    public LiveData<List<ServiceEntity>> getAllByDistance() {
        return serviceDao.getAllByDistance();
    }

    public LiveData<List<ServiceEntity>> getAllByRating() {
        return serviceDao.getAllByRating();
    }

    public LiveData<List<ServiceEntity>> getAllByHot() {
        return serviceDao.getAllByHot();
    }
}
