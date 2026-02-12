package com.guiquansun.lbsplatformapp.service;

import com.guiquansun.lbsplatformapp.data.resvo.PlaceDetailsResponse;
import com.guiquansun.lbsplatformapp.data.resvo.PlacesNearbyResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/**
 * 调用Google Places Nearby Search API接口
 * 文档：https://developers.google.com/maps/documentation/places/web-service/search-nearby
 */
public interface GooglePlacesApiService {

    /**
     * 这个是用来从主页的列表页面查询，里面不会包括详细的如电话、营业时间和网址等信息，需要使用getPlaceDetails进行查询
     * @param location
     * @param radius
     * @param type
     * @param apiKey
     * @return
     */
    @GET("place/nearbysearch/json")
    Call<PlacesNearbyResponse> getNearbyPlaces(
            @Query("location") String location,//lat,lng
            @Query("radius") int radius,//米
            @Query("type") String type,//restaurant/hospital/ ...
            @Query("key") String apiKey
    );

    /**
     *用来查询电话、营业时间和网址等信息
     * @param placeId
     * @param fields
     * @param apiKey
     * @return
     */
    @GET("place/details/json")
    Call<PlaceDetailsResponse> getPlaceDetails(
            @Query("place_id") String placeId,
            @Query("fields") String fields,
            @Query("key") String apiKey
    );
}
