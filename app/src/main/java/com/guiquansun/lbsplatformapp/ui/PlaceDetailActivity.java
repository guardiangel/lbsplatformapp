package com.guiquansun.lbsplatformapp.ui;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.guiquansun.lbsplatformapp.R;
import com.guiquansun.lbsplatformapp.data.dao.FavoriteDao;
import com.guiquansun.lbsplatformapp.data.db.AppDatabase;
import com.guiquansun.lbsplatformapp.data.entity.FavoriteEntity;

import android.content.Intent;
import android.net.Uri;

/**
 * 从地图页面查到位置后，点击一条记录，进入到这个界面。
 */
public class PlaceDetailActivity extends BaseActivity {

    private String userId;
    private String serviceId;
    private String name;
    private String address;
    private double lat;
    private double lng;

    private String category;
    private String phone;
    private String website;

    private FavoriteDao favoriteDao;
    private Button btnSave;
    private double rating;
    private long ratingCount;
    private boolean isCurrentFavorite = false; // 记录当前是否已收藏

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_place_detail);

        // 1.接收从Map Fragment传过来的数据
        serviceId = getIntent().getStringExtra("serviceId");
        name = getIntent().getStringExtra("name");
        address = getIntent().getStringExtra("address");
        lat = getIntent().getDoubleExtra("lat", 0);
        lng = getIntent().getDoubleExtra("lng", 0);
        category = getIntent().getStringExtra("category");
        phone = getIntent().getStringExtra("phone");
        website = getIntent().getStringExtra("website");
        rating = getIntent().getDoubleExtra("rating", 0.0);
        ratingCount = getIntent().getLongExtra("ratingCount", 0);

        // 2.获取当前登录用户
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "User didn't login, can't add favourite", Toast.LENGTH_SHORT).show();

        } else {
            userId = user.getUid();
        }

        // 3.控件
        TextView tvName = findViewById(R.id.tvName);
        TextView tvCategory = findViewById(R.id.tvCategory);
        TextView tvAddress = findViewById(R.id.tvAddress);
        TextView tvLatLng = findViewById(R.id.tvLatLng);
        TextView tvPhone = findViewById(R.id.tvPhone);
        TextView tvWebsite = findViewById(R.id.tvWebsite);
        TextView tvRating = findViewById(R.id.tvRating);
        btnSave = findViewById(R.id.btnSave);

        // 4.展示数据
        tvName.setText(name);
        tvCategory.setText(category != null ? category : "No Category");
        tvAddress.setText(address != null ? address : "No address Info");
        tvLatLng.setText(String.format("Latitude: %.6f\nLongitude: %.6f", lat, lng));
        tvPhone.setText(phone != null ? phone : "No phone Info");
        tvWebsite.setText(website != null ? website : "No website");
        if (address != null && !address.isEmpty()) {
            tvAddress.setOnClickListener(v -> openInGoogleMaps());
        }
        if (phone != null && !phone.isEmpty() && !phone.equals("No phone")) {
            tvPhone.setOnClickListener(v -> openDialer());
        }
        if (website != null && !website.isEmpty() && !website.equals("No website")) {
            tvWebsite.setOnClickListener(v -> openWebsite());
        }
        tvRating.setText(rating + "  （" + ratingCount + " reviews）");

        // 5.拿到Room的FavoriteDao
        AppDatabase db = AppDatabase.getInstance(getApplicationContext());
        favoriteDao = db.favoriteDao();

        // 6.监听当前服务是否已被该用户收藏
        if (userId != null) {
            favoriteDao.isFavoriteLive(userId, serviceId)
                    .observe(this, isFav -> {
                        boolean fav = isFav != null && isFav;
                        isCurrentFavorite = fav;
                        btnSave.setText(fav ? "Cancel Favourite" : "Add Favourite");
                    });
        } else {
            // 未登录用户，禁用收藏
            btnSave.setEnabled(false);
        }

        // 7. 按钮点击：根据当前状态执行“加入收藏/取消收藏”
        btnSave.setOnClickListener(v -> {
            if (userId == null) {
                Toast.makeText(this, "Login before adding favourite", Toast.LENGTH_SHORT).show();
                return;
            }
            toggleFavorite();
        });

        //返回按钮
        Button btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> {
            finish();  // 返回上一页
        });
    }

    /**
     * 切换收藏状态：如果当前已收藏则取消；否则加入收藏
     */
    private void toggleFavorite() {
        new Thread(() -> {
            boolean isFav = favoriteDao.isFavoriteSync(userId, serviceId);

            if (isFav) {
                // 取消收藏
                favoriteDao.deleteFavorite(userId, serviceId);
                runOnUiThread(() -> {
                    Toast.makeText(this, "Already canceled Favourite", Toast.LENGTH_SHORT).show();
                    btnSave.setText("Add Favourite");
                    isCurrentFavorite = false;
                });
            } else {
                // 新增收藏
                FavoriteEntity entity = new FavoriteEntity();
                entity.userId = userId;
                entity.serviceId = serviceId;
                entity.name = name;
                entity.category = category;
                entity.address = address;
                entity.latitude = lat;
                entity.longitude = lng;
                entity.createdAt = System.currentTimeMillis();
                entity.rating = rating;
                entity.ratingCount=ratingCount;

                favoriteDao.insert(entity);
                runOnUiThread(() -> {
                    Toast.makeText(this, "Already Added Favourite", Toast.LENGTH_SHORT).show();
                    btnSave.setText("Cancel Favourite");
                    isCurrentFavorite = true;
                });
            }
        }).start();
    }

    /**
     * 打开导航
     */
    private void openInGoogleMaps() {
        // 优先用经纬度导航，如果没有经纬度就用地址文本
        Uri gmmIntentUri;
        if (lat != 0 && lng != 0) {
            // 使用导航模式，q=lat,lng
            gmmIntentUri = Uri.parse("google.navigation:q=" + lat + "," + lng);
        } else {
            gmmIntentUri = Uri.parse("google.navigation:q=" + Uri.encode(address));
        }

        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
        mapIntent.setPackage("com.google.android.apps.maps"); // 指定使用 Google Maps App

        // 如果设备上没有 Google Maps，就用浏览器打开
        if (mapIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(mapIntent);
        } else {
            //打开网页版 Google Maps
            String url = "https://www.google.com/maps/search/?api=1&query=" +
                    Uri.encode(address != null ? address : (lat + "," + lng));
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(browserIntent);
        }
    }

    /**
     * 打开手机拨号面板，填入电话
     */
    private void openDialer() {
        if (phone == null || phone.isEmpty() || phone.equals("No phone")) {
            Toast.makeText(this, "No Available phone", Toast.LENGTH_SHORT).show();
            return;
        }
        Uri telUri = Uri.parse("tel:" + phone);
        Intent dialIntent = new Intent(Intent.ACTION_DIAL, telUri);
        startActivity(dialIntent);
    }

    /**
     * 打开浏览器进入对应网站
     */
    private void openWebsite() {
        if (website == null || website.isEmpty() || website.equals("No website")) {
            Toast.makeText(this, "No availabe website", Toast.LENGTH_SHORT).show();
            return;
        }
        String url = website;
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }
        Intent webIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        startActivity(webIntent);
    }

}
