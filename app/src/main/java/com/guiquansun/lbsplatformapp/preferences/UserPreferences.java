package com.guiquansun.lbsplatformapp.preferences;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 偏好设置封装
 * 推荐权重/字体
 */
public class UserPreferences {

    private static final String PREF_NAME = "user_prefs";
    private static final String KEY_SORT_MODE = "sort_mode";// 距离/评分/热度
    private static final String KEY_FONT_SCALE = "font_scale";// 0.85/1.0/1.15...
    private static final String KEY_HIGH_CONTRAST = "high_contrast"; // true/false

    private final SharedPreferences sp;

    public UserPreferences(Context context) {
        sp = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public String getSortMode() {
        return sp.getString(KEY_SORT_MODE, "distance");
    }

    /**
     * 将用户选择的排序方式写入 SharedPreferences
     * @param mode
     */
    public void setSortMode(String mode) {
        sp.edit().putString(KEY_SORT_MODE, mode).apply();
    }
    public float getFontScale() {
        return sp.getFloat(KEY_FONT_SCALE, 1.0f);
    }

    public void setFontScale(float scale) {
        sp.edit().putFloat(KEY_FONT_SCALE, scale).apply();
    }

    public boolean isHighContrast() {
        return sp.getBoolean(KEY_HIGH_CONTRAST, false);
    }

    public void setHighContrast(boolean enabled) {
        sp.edit().putBoolean(KEY_HIGH_CONTRAST, enabled).apply();
    }

}

