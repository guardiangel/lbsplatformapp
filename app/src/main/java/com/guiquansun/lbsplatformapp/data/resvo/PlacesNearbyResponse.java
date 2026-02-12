package com.guiquansun.lbsplatformapp.data.resvo;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Google api 返回结果
 */
public class PlacesNearbyResponse {

    @SerializedName("results")
    public List<PlaceResult> results;

    public static class PlaceResult {

        @SerializedName("place_id")
        public String placeId;

        @SerializedName("name")
        public String name;

        @SerializedName("vicinity")
        public String address;

        @SerializedName("rating")
        public Double rating;//评分

        @SerializedName("user_ratings_total")
        public Integer userRatingsTotal;//评价人数

        @SerializedName("geometry")
        public Geometry geometry;

        @SerializedName("types")
        public List<String> types; //返回的类型，需要内部再处理一次。

        public static class Geometry {
            @SerializedName("location")
            public LatLng location;
        }

        public static class LatLng {
            public double lat;
            public double lng;
        }
    }
}
