package com.guiquansun.lbsplatformapp.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.guiquansun.lbsplatformapp.R;
import com.guiquansun.lbsplatformapp.adapter.ServiceListAdapter;
import com.guiquansun.lbsplatformapp.data.entity.ServiceEntity;
import com.guiquansun.lbsplatformapp.databinding.FragmentHomeBinding;
import com.guiquansun.lbsplatformapp.viewmodel.ServiceViewModel;

import java.io.BufferedWriter;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 主页面，第一个TAB
 */
public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;

    private ServiceViewModel viewModel;//负责数据逻辑

    //RecyclerView的适配器，把ServiceEntity显示成列表项
    private ServiceListAdapter adapter;

    // 当前页面展示原始列表，来自当前 LiveData，用于在内存中过滤数据
    private List<ServiceEntity> originalList = new ArrayList<>();

    // 存储弹窗里被选中的服务分类
    private final Set<String> selectedCategories = new HashSet<>();

    // 当前正在被观察的数据源，用来保证同一时间只监听一个数据源
    private LiveData<List<ServiceEntity>> currentSource;

    //标记是否已经加载过
    private boolean hasLoadedOnce = false;

    //默认渥太华的坐标和半径
    private double currentLat = 45.4215;
    private double currentLng = -75.6972;

    //2000米范围以内的。
    private static final int RADIUS = 2000;

    //真正展示给用户看的列表（selectedCategories过滤后结果）
    private List<ServiceEntity> toBeDownloadedList = new ArrayList<>();

    //让用户选择数据保存位置
    private ActivityResultLauncher<String> csvLauncher;

    /**
     * 创建视图
     *
     * @param inflater           The LayoutInflater object that can be used to inflate
     *                           any views in the fragment,
     * @param container          If non-null, this is the parent view that the fragment's
     *                           UI should be attached to.  The fragment should not add the view itself,
     *                           but this can be used to generate the LayoutParams of the view.
     * @param savedInstanceState If non-null, this fragment is being re-constructed
     *                           from a previous saved state as given here.
     * @return
     */
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    /**
     * 页面初始化逻辑
     *
     * @param view               The View returned by {@link #onCreateView(LayoutInflater, ViewGroup, Bundle)}.
     * @param savedInstanceState If non-null, this fragment is being re-constructed
     *                           from a previous saved state as given here.
     */
    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        //点击收藏按钮，到收藏列表
        binding.btnFavorites.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new FavoritesFragment())
                    .addToBackStack(null)
                    .commit();
        });

        //获取 ViewModel
        viewModel = new ViewModelProvider(requireActivity()).get(ServiceViewModel.class);

        // RecyclerView
        adapter = new ServiceListAdapter(item -> {
            Intent intent = new Intent(requireContext(), ServiceDetailActivity.class);
            intent.putExtra(ServiceDetailActivity.EXTRA_SERVICE_ID, item.serverId);
            startActivity(intent);
        });
        //使用纵向列表布局
        binding.recyclerViewService.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerViewService.setAdapter(adapter);

        // 观察 ViewModel 提供的主列表 LiveData，默认为距离
        switchSource(viewModel.getServices());

        // 搜索框监听（切换 source）
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {
            }

            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                String kw = s.toString().trim();
                if (kw.isEmpty()) {
                    switchSource(viewModel.getServices());
                } else {
                    switchSource(viewModel.search(kw));
                }
            }
        });

        // 分类按钮：统一走 switchSource
        binding.btnDining.setOnClickListener(v -> refreshByCategory("dining"));
        binding.btnHousekeeping.setOnClickListener(v -> refreshByCategory("housekeeping"));
        binding.btnRepair.setOnClickListener(v -> refreshByCategory("repair"));
        binding.btnMedical.setOnClickListener(v -> refreshByCategory("medical"));

        // 筛选弹窗
        binding.btnFilter.setOnClickListener(v -> showCategoryFilterDialog());

        //初始化保存操作对象
        csvLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("text/csv"),
                uri -> {
                    if (uri == null) return;
                    exportCurrentListToCsv(uri);//用户点击保存，使用uri打开输出流，把数据写到CSV文件中。
                }
        );
        //绑定事件
        binding.btnExport.setOnClickListener(v -> {
            if (toBeDownloadedList == null || toBeDownloadedList.isEmpty()) {
                Toast.makeText(requireContext(), "No results.", Toast.LENGTH_SHORT).show();
                return;
            }
            // 默认文件名
            String fileName = "lbsplatformapp_" + System.currentTimeMillis() + ".csv";
            csvLauncher.launch(fileName);
        });

        // 首次加载
        if (!hasLoadedOnce) {
            hasLoadedOnce = true;
            refreshRecommended();
        }
    }

    //根据分类刷新服务
    private void refreshByCategory(String category) {
        // 切回主列表,确保当前观察的是主列表数据源，比如从repair向medical切换，这里里面还是repair的数据。
        //作用：防止ViewModel了数据，但是Fragment仍在观察旧数据，导致点了切换了分类，但是数据不变。
        switchSource(viewModel.getServices());
        //排序模式
        ServiceViewModel.SortMode mode = viewModel.getSortModeFromPrefs();
        //请求ViewModel刷新数据
        viewModel.refresh(currentLat, currentLng, RADIUS, category, mode);
        // 可选：清空搜索框，避免仍处在 search 源导致你看不到刷新结果
        binding.etSearch.setText("");
    }


    /**
     * 切换数据源：保证始终只观察一个 LiveData
     */
    private void switchSource(LiveData<List<ServiceEntity>> newSource) {
        //移除旧的观察者
        if (currentSource != null) {
            currentSource.removeObservers(getViewLifecycleOwner());
        }
        currentSource = newSource;
        currentSource.observe(getViewLifecycleOwner(), this::showServices);
    }

    /**
     * 刷新附近服务，排序使用 prefs
     */
    private void refreshRecommended() {
        // 默认位置 Ottawa
        double lat = 45.4215;
        double lng = -75.6972;

        ServiceViewModel.SortMode mode = viewModel.getSortModeFromPrefs();
        viewModel.refresh(lat, lng, 2000, "", mode);
    }

    /**
     * 把当前source的数据展示到列表
     * 所有 LiveData 的数据最终都会走到这里，统一显示入口
     */
    private void showServices(List<ServiceEntity> list) {
        originalList = (list != null) ? list : new ArrayList<>();

        List<ServiceEntity> display = applyTypeFilter(originalList);
        //保存当前展示结果，用于导出
        toBeDownloadedList = new ArrayList<>(display);

//        adapter.submitList(display);//保持原来像素位置
        adapter.submitList(display, () -> binding.recyclerViewService.scrollToPosition(0));//滚动到起点
        binding.tvEmpty.setVisibility(display.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /**
     * 内存过滤：按selectedCategories过滤
     */
    private List<ServiceEntity> applyTypeFilter(List<ServiceEntity> source) {
        if (source == null) return new ArrayList<>();

        // 未选择任何分类：全部显示
        if (selectedCategories.isEmpty()) {
            return new ArrayList<>(source);
        }

        List<ServiceEntity> out = new ArrayList<>();
        for (ServiceEntity s : source) {
            if (s.category != null && selectedCategories.contains(s.category)) {
                out.add(s);
            }
        }
        return out;
    }

    private void showCategoryFilterDialog() {
        String[] categoryValues = {"dining", "housekeeping", "repair", "medical"};
        boolean[] checked = new boolean[categoryValues.length];

        for (int i = 0; i < categoryValues.length; i++) {
            checked[i] = selectedCategories.contains(categoryValues[i]);
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Choose Service Type")
                .setMultiChoiceItems(categoryValues, checked,
                        (dialog, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton("Apply", (dialog, which) -> {
                    selectedCategories.clear();
                    for (int i = 0; i < categoryValues.length; i++) {
                        if (checked[i]) selectedCategories.add(categoryValues[i]);
                    }
                    //重新过滤当前列表并刷新
                    showServices(originalList);
                })
                .setNegativeButton("Reset", (dialog, which) -> {
                    selectedCategories.clear();
                    showServices(originalList);
                })
                .setNeutralButton("Cancel", null)
                .show();
    }

    private void exportCurrentListToCsv(@NonNull Uri uri) {
        try (OutputStream os = requireContext().getContentResolver().openOutputStream(uri);
             OutputStreamWriter osw = new OutputStreamWriter(os, StandardCharsets.UTF_8);
             BufferedWriter writer = new BufferedWriter(osw)) {
            writer.write('\uFEFF');//中文乱码处理
            writer.write("serverId,name,category,address,lat,lng,rating,ratingCount");
            writer.newLine();
            for (ServiceEntity s : toBeDownloadedList) {
                writer.write(csvEscape(s.serverId));
                writer.write(",");
                writer.write(csvEscape(s.name));
                writer.write(",");
                writer.write(csvEscape(s.category));
                writer.write(",");
                writer.write(csvEscape(s.address));
                writer.write(",");
                writer.write(csvDouble(s.latitude));
                writer.write(",");
                writer.write(csvDouble(s.longitude));
                writer.write(",");
                writer.write(csvDouble(s.rating));
                writer.write(",");
                writer.write(String.valueOf(s.ratingCount));
                writer.newLine();
            }
            writer.flush();
            Toast.makeText(requireContext(), "Downloaded successfully.", Toast.LENGTH_SHORT).show();

            //分享给其他人
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/csv");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, "Share exported csv"));


        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(requireContext(), "Download failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private String csvEscape(String v) {
        if (v == null) {
            return "";
        }
        //是否加双引号
        boolean needQuote = v.contains(",")
                || v.contains("\"")
                || v.contains("\n")
                || v.contains("\r");
        String escaped = v.replace("\"", "\"\"");//转义内容本身的双引号
        return needQuote ? ("\"" + escaped + "\"") : escaped;
    }

    private String csvDouble(double v) {
        return String.format(Locale.US, "%.6f", v);
    }


    @Override
    public void onResume() {
        super.onResume();
        // 从 Settings 回来：只需要更新排序（不要每次都打网络）
        // 依赖ViewModel里实现applySortFromPrefs()
        viewModel.applySortFromPrefs();
        // 设置改变排序后立刻重新请求 Places
        refreshRecommended();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (currentSource != null) {
            currentSource.removeObservers(getViewLifecycleOwner());
        }
        binding = null;
    }
}
