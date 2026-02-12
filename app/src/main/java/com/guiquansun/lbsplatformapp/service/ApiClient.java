package com.guiquansun.lbsplatformapp.service;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * api 客户端，现主要用于Google API，后续可加入其他API
 */
public class ApiClient {

    //Google Maps/Places API
    private static final String BASE_URL = "https://maps.googleapis.com/maps/api/";

    private static volatile GooglePlacesApiService placesApiService;

    private ApiClient() {}

    /**
     * Retrofit单例
     * @return
     */
    public static GooglePlacesApiService getPlacesApiService() {
        if (placesApiService == null) {
            synchronized (ApiClient.class) {
                if (placesApiService == null) {
                    //日志拦截器
                    HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
                    logging.setLevel(HttpLoggingInterceptor.Level.BODY);

                    //HTTP引擎
                    OkHttpClient client = new OkHttpClient.Builder()
                            .addInterceptor(logging)
                            .build();

                    //创建retrofit
                    Retrofit retrofit = new Retrofit.Builder()
                            .baseUrl(BASE_URL)
                            .addConverterFactory(GsonConverterFactory.create())
                            .client(client)
                            .build();

                    //生成动态代理对象类
                    placesApiService = retrofit.create(GooglePlacesApiService.class);
                }
            }
        }
        return placesApiService;
    }
}

