package com.guiquansun.lbsplatformapp.ui;


import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.NonNull;
import retrofit2.Response;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.guiquansun.lbsplatformapp.R;
import com.guiquansun.lbsplatformapp.constant.Constants;
import com.guiquansun.lbsplatformapp.data.db.AppDatabase;
import com.guiquansun.lbsplatformapp.data.dao.FavoriteDao;
import com.guiquansun.lbsplatformapp.data.entity.FavoriteEntity;
import com.guiquansun.lbsplatformapp.data.dao.HistoryDao;
import com.guiquansun.lbsplatformapp.data.entity.HistoryEntity;
import com.guiquansun.lbsplatformapp.data.dao.ServiceDao;
import com.guiquansun.lbsplatformapp.data.entity.ServiceEntity;
import com.guiquansun.lbsplatformapp.data.resvo.PlaceDetailsResponse;
import com.guiquansun.lbsplatformapp.databinding.ActivityServiceDetailBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.guiquansun.lbsplatformapp.service.ApiClient;
import com.guiquansun.lbsplatformapp.service.GooglePlacesApiService;

import java.util.HashMap;
import java.util.Locale;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;

/**
 * 从首页列表页面，选择一条记录进入后的详细界面
 */
public class ServiceDetailActivity extends BaseActivity {

    public static final String EXTRA_SERVICE_ID = "extra_service_id";

    private ActivityServiceDetailBinding binding;
    private ServiceDao serviceDao;
    private FavoriteDao favoriteDao;
    private HistoryDao historyDao;

    private ServiceEntity service;
    private String uid;

    private GooglePlacesApiService placesApi;

    private FirebaseFirestore firestore;
    private ListenerRegistration feedbackListener;

    private boolean isCurrentFavorite = false; //当前是否已收藏

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityServiceDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        // 启用左上角返回键
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        placesApi = ApiClient.getPlacesApiService();

        // 拿到本地数据库的 DAO
        AppDatabase db = AppDatabase.getInstance(getApplicationContext());
        serviceDao = db.serviceDao();
        favoriteDao = db.favoriteDao();
        historyDao = db.historyDao();

        //获得当前用户ID
        uid = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                : null;
        //获得列表传入的service ID
        String serviceId = getIntent().getStringExtra(EXTRA_SERVICE_ID);
        if (serviceId == null || "".equals(serviceId.trim())) {
            Toast.makeText(this, "serviceId is empty", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        firestore = FirebaseFirestore.getInstance();
        listenFeedbackCounts(serviceId);

        // 异步加载 ServiceEntity
        Executors.newSingleThreadExecutor().execute(() -> {
            service = serviceDao.getByServerIdSync(serviceId);
            if (service != null) {
                runOnUiThread(() -> {
                    bindService();//填充服务详情 UI
                    refreshFavoriteState();//同步收藏按钮状态
                });
                saveHistory(); // 记录浏览历史
                fetchPlaceDetailsIfNeeded();//获取详细信息，如电话等。
            } else {
                runOnUiThread(() -> {
                    Toast.makeText(this, "未找到该服务，serviceId=" + serviceId, Toast.LENGTH_SHORT).show();
                    finish();
                });
            }
        });

        // 绑定按钮点击事件
        binding.btnCall.setOnClickListener(v -> callService());
        binding.btnBook.setOnClickListener(v -> openBooking());
        binding.btnWebsite.setOnClickListener(v -> openWebsite());
        binding.btnFavorite.setOnClickListener(v -> toggleFavorite());
        binding.layoutThumbUp.setOnClickListener(v -> submitFeedback(serviceId, true));
        binding.layoutThumbDown.setOnClickListener(v -> submitFeedback(serviceId, false));
    }

    /**
     * 把 service 内容填到界面上
     */
    private void bindService() {
        if (service == null) return;

        binding.tvName.setText(service.name);
        binding.tvRating.setText(String.format(Locale.getDefault(),
                "%.1f (%d)", service.rating, service.ratingCount));
        binding.tvAddress.setText(service.address);
        binding.tvPhone.setText(service.phone);
        binding.tvOpening.setText(service.openingHours);
        binding.tvDescription.setText(service.description);
    }

    /**
     * 拨打服务电话
     */
    private void callService() {
        if (service == null || service.phone == null) return;
        Intent intent = new Intent(Intent.ACTION_DIAL);
        intent.setData(Uri.parse("tel:" + service.phone));
        startActivity(intent);
    }

    /**
     * 打开预约页面（如果有的话），后续接入商户API等。此处只做示例。
     */
    private void openBooking() {
        if (service == null) return;
        Toast.makeText(this, "Will implement it later, please  expect.....", Toast.LENGTH_SHORT).show();
    }

    /**
     * 打开服务网址
     */
    private void openWebsite() {
        if (service == null || service.website == null) return;
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(service.website));
        startActivity(intent);
    }

    private void refreshFavoriteState() {
        if (uid == null || service == null) return;

        Executors.newSingleThreadExecutor().execute(() -> {
            boolean isFav = favoriteDao.isFavoriteSync(uid, service.serverId);

            runOnUiThread(() -> {
                isCurrentFavorite = isFav;
                if (isFav) {
                    binding.btnFavorite.setText(getString(R.string.addOrCancelFavourites)); // 或 “Cancel Favourite”
                } else {
                    binding.btnFavorite.setText(getString(R.string.addFavourite)); // “Add Favourite”
                }
            });
        });
    }


    /**
     * 收藏/取消收藏
     */
    private void toggleFavorite() {
        if (uid == null || service == null) return;
        Executors.newSingleThreadExecutor().execute(() -> {
            //先判断当前是否已收藏
            boolean isFav = favoriteDao.isFavoriteSync(uid, service.serverId);
            if (isFav) {
                //已收藏：取消收藏
                favoriteDao.deleteFavorite(uid, service.serverId);
                runOnUiThread(() -> {
                    Toast.makeText(this, "Already canceled Favourite", Toast.LENGTH_SHORT).show();
                    binding.btnFavorite.setText(getString(R.string.addFavourite)); // "Add Favourite"
                    isCurrentFavorite = false;
                });

            } else {
                //未收藏：新增收藏
                FavoriteEntity entity = new FavoriteEntity();
                entity.userId = uid;
                entity.serviceId = service.serverId;
                entity.name = service.name;
                entity.category = service.category;
                entity.address = service.address;
                entity.latitude = service.latitude;
                entity.longitude = service.longitude;
                entity.createdAt = System.currentTimeMillis();
                entity.rating = service.rating;
                entity.ratingCount = service.ratingCount;

                favoriteDao.insert(entity);
                runOnUiThread(() -> {
                    Toast.makeText(this, "Already Added Favourite", Toast.LENGTH_SHORT).show();
                    binding.btnFavorite.setText(getString(R.string.addOrCancelFavourites));
                    isCurrentFavorite = true;
                });
            }
        });
    }



    /**
     * 记录浏览历史
     */
    private void saveHistory() {
        if (uid == null || service == null) return;
        Executors.newSingleThreadExecutor().execute(() -> {
            HistoryEntity h = new HistoryEntity();
            h.userId = uid;
            h.serviceId = service.serverId;
            h.viewedAt = System.currentTimeMillis();
            historyDao.insert(h);
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();//返回上一页
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * 获取详细信息
     */
    private void fetchPlaceDetailsIfNeeded() {
        if (service == null) return;
        if (service.phone != null && service.website != null && service.openingHours != null) {
            return;
        }

        String placeId = service.serverId;
        String fields = "formatted_phone_number,website,opening_hours";

        placesApi.getPlaceDetails(placeId, fields, Constants.PLACES_API_KEY)
                .enqueue(new Callback<PlaceDetailsResponse>() {
                    @Override
                    public void onResponse(Call<PlaceDetailsResponse> call,
                                           Response<PlaceDetailsResponse> response) {
                        if (!response.isSuccessful() || response.body() == null
                                || response.body().result == null) {
                            return;
                        }
                        PlaceDetailsResponse.Result r = response.body().result;
                        //更新内存对象
                        service.phone = r.formattedPhoneNumber;
                        service.website = r.website;
                        if (r.openingHours != null && r.openingHours.weekdayText != null) {
                            service.openingHours = TextUtils.join("\n", r.openingHours.weekdayText);
                        }
                        //更新数据库
                        Executors.newSingleThreadExecutor().execute(() -> {
                            serviceDao.updateServiceDetails(
                                    service.serverId,
                                    service.phone,
                                    service.website,
                                    service.openingHours
                            );
                        });
                        //刷新UI
                        runOnUiThread(() -> {
                            binding.tvPhone.setText(service.phone);
                            binding.tvOpening.setText(service.openingHours);
                        });
                    }

                    @Override
                    public void onFailure(Call<PlaceDetailsResponse> call, Throwable t) {

                    }
                });
    }

    /**
     * 获得有用或没用的次数
     * @param serviceId
     */
    private void listenFeedbackCounts(String serviceId) {
        feedbackListener = firestore.collection("service_feedback")
                .document(serviceId)
                .addSnapshotListener((snapshot, e) -> {
                    if (e != null) return;
                    long useful = 0;
                    long notUseful = 0;
                    if (snapshot != null && snapshot.exists()) {
                        Long u = snapshot.getLong("usefulCount");
                        Long n = snapshot.getLong("notUsefulCount");
                        useful = (u == null) ? 0 : u;
                        notUseful = (n == null) ? 0 : n;
                    }
                    binding.tvUsefulCount.setText(String.valueOf(useful));
                    binding.tvNotUsefulCount.setText(String.valueOf(notUseful));
                });
    }

    /**
     * 把有用或没用的次数加1，上传到firebase
     * @param serviceId
     * @param useful
     */
    private void submitFeedback(String serviceId, boolean useful) {
        if (uid == null) {
            Toast.makeText(this, "Please sign in first", Toast.LENGTH_SHORT).show();
            return;
        }
        String field = useful ? "usefulCount" : "notUsefulCount";
        firestore.collection("service_feedback")
                .document(serviceId)
                .set(new HashMap<String, Object>() {{
                    put(field, com.google.firebase.firestore.FieldValue.increment(1));
                    put("updatedAt", com.google.firebase.firestore.FieldValue.serverTimestamp());
                }}, com.google.firebase.firestore.SetOptions.merge())
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Feedback failed: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
    }


    /**
     * 移除监听
     */
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (feedbackListener != null) {
            feedbackListener.remove();
            feedbackListener = null;
        }
    }

}
