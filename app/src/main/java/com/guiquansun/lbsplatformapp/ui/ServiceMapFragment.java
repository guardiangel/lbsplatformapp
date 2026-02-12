package com.guiquansun.lbsplatformapp.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.gms.maps.model.Marker;
import com.google.android.libraries.places.api.net.FetchPlaceRequest;
import com.google.android.libraries.places.api.net.PlacesClient;
import com.guiquansun.lbsplatformapp.R;
import com.guiquansun.lbsplatformapp.constant.CategoryMapper;
import com.guiquansun.lbsplatformapp.constant.Constants;
import com.guiquansun.lbsplatformapp.databinding.FragmentServiceMapBinding;
import com.google.android.gms.common.api.Status;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.widget.AutocompleteSupportFragment;
import com.google.android.libraries.places.widget.listener.PlaceSelectionListener;

import java.util.Arrays;
import java.util.List;

/**
 * 地图页面，第二个TAB
 */
public class ServiceMapFragment extends Fragment implements OnMapReadyCallback {

    private FragmentServiceMapBinding binding;
    private GoogleMap googleMap;

    private PlacesClient placesClient;

    private static final String TAG = "ServiceMapFragment";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentServiceMapBinding.inflate(inflater, container, false);

        if (!Places.isInitialized()) {
            Places.initialize(requireContext(), Constants.PLACES_API_KEY);
        }

        placesClient = Places.createClient(requireContext());

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.btnFavorites.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new FavoritesFragment())
                    .addToBackStack(null)
                    .commit();
        });

        //获取地图 Fragment
        SupportMapFragment mapFragment =
                (SupportMapFragment) getChildFragmentManager()
                        .findFragmentById(R.id.mapFragment);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        //获取自动补全搜索 Fragment
        AutocompleteSupportFragment autocompleteFragment =
                (AutocompleteSupportFragment) getChildFragmentManager()
                        .findFragmentById(R.id.autocompleteFragment);

        if (autocompleteFragment != null) {
            // 设置希望返回的字段
            autocompleteFragment.setPlaceFields(Arrays.asList(
                    Place.Field.ID,
                    Place.Field.NAME,
                    Place.Field.ADDRESS,
                    Place.Field.LAT_LNG
            ));

            //限制地区为加拿大
             autocompleteFragment.setCountries("CA");
            // 设置提示文字
            autocompleteFragment.setHint("搜索地点，例如：Metro, Ottawa");
            // 当用户从下拉列表选择一个地点时的回调
            autocompleteFragment.setOnPlaceSelectedListener(new PlaceSelectionListener() {
                @Override
                public void onPlaceSelected(@NonNull Place place) {
                    if (place.getId() == null) {
                        Toast.makeText(requireContext(), "无法获取地点 ID", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    List<Place.Field> fields = Arrays.asList(
                            Place.Field.ID,
                            Place.Field.NAME,
                            Place.Field.ADDRESS,
                            Place.Field.LAT_LNG,
                            Place.Field.PHONE_NUMBER,
                            Place.Field.WEBSITE_URI,
                            Place.Field.TYPES,
                            Place.Field.RATING,//类别
                            Place.Field.USER_RATINGS_TOTAL//评分
                    );

                    FetchPlaceRequest request = FetchPlaceRequest.newInstance(place.getId(), fields);

                    placesClient.fetchPlace(request)
                            .addOnSuccessListener(response -> {
                                Place fullPlace = response.getPlace();

                                if (googleMap == null || fullPlace.getLatLng() == null) {
                                    return;
                                }

                                LatLng latLng = fullPlace.getLatLng();

                                String category = mapPlaceTypesToCategory(fullPlace.getTypes(),place.getName());

                                //清除旧marker，添加新marker
                                googleMap.clear();
                                Marker marker = googleMap.addMarker(new MarkerOptions()
                                        .position(latLng)
                                        .title(fullPlace.getName())
                                        .snippet(fullPlace.getAddress())  // 气泡里显示地址
                                );

                                // 把 Place挂到marker上，稍后点击时取出来
                                if (marker != null) {
                                    marker.setTag(fullPlace);
                                }

                                // 移动画面到该点
                                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15f));
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(requireContext(),
                                        "Get the detail info of one position failed：" + e.getMessage(),
                                        Toast.LENGTH_SHORT).show();
                            });
                }


                @Override
                public void onError(@NonNull Status status) {
                    Log.e(TAG, "Autocomplete error: " + status);
                    Toast.makeText(requireContext(),
                            "Error when Searching: " + status.getStatusMessage(),
                            Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void goToPlaceDetail(Place place) {
        LatLng latLng = place.getLatLng();

        Intent intent = new Intent(requireContext(), PlaceDetailActivity.class);

        intent.putExtra("serviceId", place.getId());
        intent.putExtra("name", place.getName());
        intent.putExtra("address", place.getAddress());
        intent.putExtra("lat", latLng != null ? latLng.latitude : 0);
        intent.putExtra("lng", latLng != null ? latLng.longitude : 0);
        String category = mapPlaceTypesToCategory(place.getTypes(), place.getName());
        intent.putExtra("category", category);
        intent.putExtra("phone", place.getPhoneNumber());
        intent.putExtra("website", place.getWebsiteUri() != null ? place.getWebsiteUri().toString() : null);
        intent.putExtra("rating", place.getRating()!=null?place.getRating():0.0);
        intent.putExtra("ratingCount", place.getUserRatingsTotal()!=null?Long.valueOf(place.getUserRatingsTotal()):0L);


        startActivity(intent);
    }


    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        this.googleMap = map;

        //开启缩放控件与手势
        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setZoomGesturesEnabled(true);

        int bottomPaddingDp = 80; // 和 XML 里的 marginBottom一致
        float density = getResources().getDisplayMetrics().density;
        int bottomPaddingPx = (int) (bottomPaddingDp * density);
        googleMap.setPadding(0, 0, 0, bottomPaddingPx);

        //默认显示Ottawa
        LatLng ottawa = new LatLng(45.4215, -75.6972);
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(ottawa, 12f));
        Marker defaultMarker = googleMap.addMarker(
                new MarkerOptions()
                        .position(ottawa)
                        .title("Ottawa Downtown")
                        .snippet("Default Location->Ottawa Downtown")
        );

        //进入详情页
        googleMap.setOnInfoWindowClickListener(marker -> {
            Object tag = marker.getTag();
            if (tag instanceof Place) {
                Place place = (Place) tag;
                goToPlaceDetail(place);
            } else {
                Toast.makeText(requireContext(), "Can not find the detail of the location", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    /**
     * 把 Google Place里面types 映射为一个可读的分类字符串, 因为一些主客观原因，google api并不会完全暴露内部使用类型，因此像service canada
     * 这样的机构，返回类型是establishment 和 point_of_interest。因此需要根据名字调整。这也是后期可以优化的地方。
     */
    @Nullable
    private String mapPlaceTypesToCategory(@Nullable List<Place.Type> types,@Nullable String placeName) {
        return CategoryMapper.mapFromPlaceTypes(types, placeName);
    }

}
