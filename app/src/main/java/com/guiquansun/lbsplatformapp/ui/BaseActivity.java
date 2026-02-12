package com.guiquansun.lbsplatformapp.ui;

import android.content.Context;
import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatActivity;

import com.guiquansun.lbsplatformapp.preferences.UserPreferences;

/**
 * 用来设置字体大小
 */
public class BaseActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context newBase) {
        UserPreferences prefs = new UserPreferences(newBase);
        float scale = prefs.getFontScale();   //0.9f, 1.0f, 1.5f

        Configuration config = newBase.getResources().getConfiguration();
        config.fontScale = scale;

        Context context = newBase.createConfigurationContext(config);
        super.attachBaseContext(context);
    }
}
