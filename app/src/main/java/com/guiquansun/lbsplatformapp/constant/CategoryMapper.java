package com.guiquansun.lbsplatformapp.constant;

import androidx.annotation.Nullable;

import java.util.List;

/**
 * Google API返回的类型进行自定义分类，实际场景需要更加细化。
 */

public final class CategoryMapper {

    private CategoryMapper() {}

    // 内部统一的分类
    public static final String CAT_DINING = "dining";
    public static final String CAT_MEDICAL = "medical";
    public static final String CAT_HOUSEKEEPING = "housekeeping";
    public static final String CAT_REPAIR = "repair";
    public static final String CAT_GOV = "government";
    public static final String CAT_OTHER = "other";

    /**Nearby Search用 */
    public static String mapFromStrings(@Nullable List<String> types, @Nullable String placeName) {
        String nameLower = placeName == null ? "" : placeName.toLowerCase();

        // 1) 名称规则：政府机构
        if (isGovernmentByName(nameLower)) {
            return CAT_GOV;
        }

        if (types == null || types.isEmpty()){
            return CAT_OTHER;
        }

        // 2) 用string types做规则映射
        // 餐饮
        if (containsAny(types, "restaurant", "food", "cafe", "meal_takeaway", "bakery", "bar")) {
            return CAT_DINING;
        }
        // 医疗
        if (containsAny(types, "hospital", "doctor", "pharmacy", "dentist")) {
            return CAT_MEDICAL;
        }
        //家政
        if (containsAny(types, "laundry", "cleaning_service")) {
            return CAT_HOUSEKEEPING;
        }
        //维修
        return CAT_REPAIR;
    }

    /**Places SDK (Place.Type)用 */
    public static String mapFromPlaceTypes(@Nullable List<com.google.android.libraries.places.api.model.Place.Type> types,
                                           @Nullable String placeName) {

        String nameLower = placeName == null ? "" : placeName.toLowerCase();
        if (isGovernmentByName(nameLower)) return CAT_GOV;

        if (types == null || types.isEmpty()) return CAT_OTHER;

        //餐饮
        if (containsAny(types,
                com.google.android.libraries.places.api.model.Place.Type.RESTAURANT,
                com.google.android.libraries.places.api.model.Place.Type.CAFE,
                com.google.android.libraries.places.api.model.Place.Type.BAKERY,
                com.google.android.libraries.places.api.model.Place.Type.BAR,
                com.google.android.libraries.places.api.model.Place.Type.MEAL_TAKEAWAY,
                com.google.android.libraries.places.api.model.Place.Type.MEAL_DELIVERY)) {
            return CAT_DINING;
        }

        //医疗
        if (containsAny(types,
                com.google.android.libraries.places.api.model.Place.Type.HOSPITAL,
                com.google.android.libraries.places.api.model.Place.Type.DOCTOR,
                com.google.android.libraries.places.api.model.Place.Type.PHARMACY,
                com.google.android.libraries.places.api.model.Place.Type.DENTIST)) {
            return CAT_MEDICAL;
        }

        //家政
        if (containsAny(types,
                com.google.android.libraries.places.api.model.Place.Type.LAUNDRY)) {
            return CAT_HOUSEKEEPING;
        }

        //政府
        if (types.contains(com.google.android.libraries.places.api.model.Place.Type.LOCAL_GOVERNMENT_OFFICE)) {
            return CAT_GOV;
        }

        return CAT_REPAIR;
    }

    private static boolean isGovernmentByName(String nameLower) {
        if (nameLower == null || nameLower.isEmpty()) return false;
        return nameLower.contains("service canada")
                || nameLower.contains("city hall")
                || nameLower.contains("government")
                || nameLower.contains("ministry")
                || nameLower.contains("embassy");
    }

    @SafeVarargs
    private static <T> boolean containsAny(List<T> types, T... keys) {
        for (T k : keys) {
            if (types.contains(k)) {
                return true;
            }
        }
        return false;
    }
}
