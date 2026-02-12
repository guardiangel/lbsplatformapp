package com.guiquansun.lbsplatformapp.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.guiquansun.lbsplatformapp.R;
import com.guiquansun.lbsplatformapp.adapter.FavoriteAdapter;
import com.guiquansun.lbsplatformapp.data.dao.FavoriteDao;
import com.guiquansun.lbsplatformapp.data.db.AppDatabase;
import com.guiquansun.lbsplatformapp.data.entity.FavoriteEntity;
import com.guiquansun.lbsplatformapp.preferences.UserPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * 收藏界面处理
 */
public class FavoritesFragment extends Fragment {

    private RecyclerView rvFavorites;
    private TextView tvEmpty;
    private FavoriteAdapter adapter;
    private FavoriteDao favoriteDao;

    private UserPreferences prefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_favorites, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        //获得当前用户
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        String userId = user.getUid();

        View btnBack = view.findViewById(R.id.btnBack);
        //返回按钮事件
        btnBack.setOnClickListener(v -> {
            //返回上一页（地图界面）
            requireActivity()
                    .getSupportFragmentManager()
                    .popBackStack();
        });

        Button btnClear = view.findViewById(R.id.btnClear);
        //清空按钮事件
        btnClear.setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Confirm to delete all records？")
                    .setMessage("This will delete all records permanently, confirm？")
                    .setPositiveButton("Truncate", (dialog, which) -> {
                        Executors.newSingleThreadExecutor().execute(() -> {
                            favoriteDao.clearForUser(userId);
                        });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        //初始化UserPreferences
        prefs = new UserPreferences(requireContext());

        rvFavorites = view.findViewById(R.id.recyclerView);
        tvEmpty = view.findViewById(R.id.tvEmpty);

        rvFavorites.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new FavoriteAdapter(this::onFavoriteClicked);
        rvFavorites.setAdapter(adapter);

        //获得Room数据库操作实例
        AppDatabase db = AppDatabase.getInstance(requireContext().getApplicationContext());
        favoriteDao = db.favoriteDao();


        if (user == null) {
            tvEmpty.setText("Please Login first");
            tvEmpty.setVisibility(View.VISIBLE);
            rvFavorites.setVisibility(View.GONE);
            return;
        }

        // 通过 LiveData 来观察收藏数据变化
        favoriteDao.getFavoritesLive(userId)
                .observe(getViewLifecycleOwner(), favorites -> {
                    if (favorites == null || favorites.isEmpty()) {
                        tvEmpty.setVisibility(View.VISIBLE);
                        rvFavorites.setVisibility(View.GONE);
                    } else {
                        tvEmpty.setVisibility(View.GONE);
                        rvFavorites.setVisibility(View.VISIBLE);
                        List<FavoriteEntity> sorted = new ArrayList<>(favorites);
                        applySort(sorted);
                        adapter.submitList(favorites);
                    }
                });
    }

    private void applySort(List<FavoriteEntity> list) {
        String mode = prefs.getSortMode();  // distance / rating / hot

        switch (mode) {
            case "hot":
                // 用createdAt模拟热度hot：最近收藏的排前面
                Collections.sort(list, (a, b) -> Long.compare(b.createdAt, a.createdAt));
                break;

            case "rating":
                Collections.sort(list, (a, b) -> Double.compare(b.rating, a.rating));
                break;

            case "distance":
                MainActivity activity = (MainActivity) requireActivity();
                Location current = activity.getLastKnownLocation();

                if (current != null) {
                    Collections.sort(list, (a, b) -> {
                        float[] resultA = new float[1];
                        float[] resultB = new float[1];

                        Location.distanceBetween(
                                current.getLatitude(),
                                current.getLongitude(),
                                a.latitude, a.longitude,
                                resultA
                        );

                        Location.distanceBetween(
                                current.getLatitude(),
                                current.getLongitude(),
                                b.latitude, b.longitude,
                                resultB
                        );

                        // 距离小的排前面
                        return Float.compare(resultA[0], resultB[0]);
                    });
                } else {
                    // 没有当前位置，不处理
                }
                break;

            default:
                break;
        }
    }


    /**
     * 点击某个收藏项跳到 PlaceDetailActivity
     */
    private void onFavoriteClicked(FavoriteEntity item) {
        Intent intent = new Intent(requireContext(), PlaceDetailActivity.class);
        intent.putExtra("serviceId", item.serviceId);
        intent.putExtra("name", item.name);
        intent.putExtra("address", item.address);
        intent.putExtra("lat", item.latitude);
        intent.putExtra("lng", item.longitude);
        intent.putExtra("phone", (String) null);
        intent.putExtra("website", (String) null);
        intent.putExtra("category", item.category);
        intent.putExtra("rating", item.rating);
        intent.putExtra("ratingCount", item.ratingCount);
        startActivity(intent);
    }
}

