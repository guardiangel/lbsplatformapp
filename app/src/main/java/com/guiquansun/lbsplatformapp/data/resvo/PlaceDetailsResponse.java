package com.guiquansun.lbsplatformapp.data.resvo;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * 从主页面的列表页，点一个记录进入到详细页面时，需要进一步查询电话等信息。
 */
public class PlaceDetailsResponse {
    public Result result;

    public static class Result {
        @SerializedName("formatted_phone_number")
        public String formattedPhoneNumber;
        public String website;
        @SerializedName("opening_hours")
        public OpeningHours openingHours;
    }

    public static class OpeningHours {
        @SerializedName("weekday_text")
        public List<String> weekdayText;
    }
}

