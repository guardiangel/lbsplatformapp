package com.guiquansun.lbsplatformapp.ui;


import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.guiquansun.lbsplatformapp.databinding.ActivityOnboardingBinding;

/**
 * 用户第一次打开APP，进入这个欢迎界面
 */
public class OnboardingActivity extends BaseActivity {

    private ActivityOnboardingBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        //将数据保存在SharedPreferences，后续打开APP时不再弹出这个界面
        binding.btnStart.setOnClickListener(v -> {
            getSharedPreferences("app_prefs", MODE_PRIVATE)
                    .edit()
                    .putBoolean("onboarding_shown", true)
                    .apply();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }
}

