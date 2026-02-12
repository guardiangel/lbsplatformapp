package com.guiquansun.lbsplatformapp.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.navigation.NavigationBarView;
import com.google.firebase.auth.FirebaseAuth;
import com.guiquansun.lbsplatformapp.R;
import com.guiquansun.lbsplatformapp.databinding.ActivityMainBinding;
import com.guiquansun.lbsplatformapp.preferences.UserPreferences;

/**
 * 登录后的主入口
 */
public class MainActivity extends BaseActivity {

    //绑定activity_main.xml
    private ActivityMainBinding binding;

    //Google提供的定位客户端
    private FusedLocationProviderClient fusedLocationClient;

    //缓存上一次获取到的位置信息
    private Location lastKnownLocation;

    //位置权限请求码
    private static final int REQ_LOCATION_PERMISSION = 1001;

    /**
     * 用于检查用户是否登录
     */
    @Override
    protected void onStart() {
        super.onStart();
        FirebaseAuth auth = FirebaseAuth.getInstance();
        // 未登录，回到登录界面
        if (auth.getCurrentUser() == null) {
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
            finish();
        }
    }


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        //处理高对比度，仅做示例，实际场景需要更进一步优化，数据在设置里面进行调整
        UserPreferences prefs = new UserPreferences(this);
        if (prefs.isHighContrast()) {
            setTheme(R.style.Theme_MyApp_HighContrast);
        } else {
            setTheme(R.style.Theme_Lbsplatformapp); // 默认主题
        }

        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        //初始化位置客户端
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        //请求位置权限
        requestLocationIfNeeded();
        // 底部导航点击切换Fragment
        binding.bottomNav.setOnItemSelectedListener(onItemSelectedListener);

        // 默认选中首页
        if (savedInstanceState == null) {
            binding.bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }

    /**
     * 请求位置权限
     */
    private void requestLocationIfNeeded() {
        //是否授予定位权限，精确定位和粗略定位
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            //向用户请求授权
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    REQ_LOCATION_PERMISSION
            );
            return;
        }

        //有权限：拿上一次已知位置
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        lastKnownLocation = location;
                    }
                });
    }


    /**
     * 用户在弹出权限请求框中进行选择后，进入到这个方法、
     * @param requestCode The request code passed in {@link #requestPermissions}.
     * @param permissions The requested permissions. Never null.
     * @param grantResults The grant results for the corresponding permissions which is either
     *                     {@link android.content.pm.PackageManager#PERMISSION_GRANTED} or
     *                     {@link android.content.pm.PackageManager#PERMISSION_DENIED}. Never null.
     *
     */
    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        //用户同意授权，则再次获取位置
        if (requestCode == REQ_LOCATION_PERMISSION) {
            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // 用户同意，再试一次获取位置
                requestLocationIfNeeded();
            } else {
                // 用户拒绝进行提示，程序继续向下运行
                Toast.makeText(this, "Location permissions have not been granted, so sorting by distance will not be possible.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    //Fragment用的getter
    @Nullable
    public Location getLastKnownLocation() {
        return lastKnownLocation;
    }

    /**
     * 监听底部导航栏 ，跳转到不同的界面。
     */
    private final NavigationBarView.OnItemSelectedListener onItemSelectedListener =
            item -> {
                Fragment target;
                int id = item.getItemId();
                if (id == R.id.nav_home) {
                    target = new HomeFragment();           // 首页
                } else if (id == R.id.nav_map) {
                    target = new ServiceMapFragment();     // 地图
                } else if (id == R.id.nav_help) {
                    target = new HelpFragment();           // 帮助页
                } else if (id == R.id.nav_settings) {
                    target = new SettingsFragment();           //设置
                } else if (id == R.id.nav_profile) {
                    target = new ProfileFragment();           //个人主页
                } else {
                    target = new HomeFragment();           // 默认首页
                }

                if (target != null) {
                    getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragment_container, target)
                            .commit();
                    return true;
                }
                return false;
            };
}

