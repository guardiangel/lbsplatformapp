package com.guiquansun.lbsplatformapp.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.firebase.auth.FirebaseAuth;
import com.guiquansun.lbsplatformapp.R;
import com.guiquansun.lbsplatformapp.preferences.UserPreferences;
import com.guiquansun.lbsplatformapp.databinding.FragmentSettingsBinding;

/**
 * 设置界面
 */
public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private UserPreferences prefs;

    //记录上一次的排序模式，避免返回页面时误触发 Toast
    private String lastSortMode;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = new UserPreferences(requireContext());

        // 排序方式
        String[] sortModes = {"distance", "rating", "hot"};
        ArrayAdapter<String> sortAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, sortModes);
        sortAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerSort.setAdapter(sortAdapter);

        //恢复上次存的排序方式
        String currentMode = prefs.getSortMode(); // distance / rating / hot
        int index = 0;
        for (int i = 0; i < sortModes.length; i++) {
            if (sortModes[i].equals(currentMode)) {
                index = i;
                break;
            }
        }

        lastSortMode = currentMode;

        binding.spinnerSort.setSelection(index);

        //设置新的排序方式
        binding.spinnerSort.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {

            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                String mode = sortModes[position]; // distance / rating / hot

                if (mode.equals(lastSortMode)) {
                    return;
                }
                lastSortMode = mode;
                prefs.setSortMode(mode);
                Toast.makeText(requireContext(), "The sorting method has been set to：" + mode, Toast.LENGTH_SHORT).show();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        //切换高对比度时处理
        binding.switchHighContrast.setChecked(prefs.isHighContrast());
        binding.switchHighContrast.setOnCheckedChangeListener((b, checked) -> {
            prefs.setHighContrast(checked);
            requireActivity().recreate();//调整完成立即生效
        });

        // 字体大小
        binding.radioSmall.setOnClickListener(v -> {
                    prefs.setFontScale(0.9f);
                    requireActivity().recreate();//调整完成立即生效
                }
        );
        binding.radioMedium.setOnClickListener(v -> {
            prefs.setFontScale(1.0f);
            requireActivity().recreate();//调整完成立即生效
        });
        binding.radioLarge.setOnClickListener(v -> {
            prefs.setFontScale(1.5f);
            requireActivity().recreate();//调整完成立即生效
        });

        //登出
        Button btnLogout = view.findViewById(R.id.btnLogout);
        btnLogout.setOnClickListener(v -> {
            // 登出 Firebase
            FirebaseAuth.getInstance().signOut();
            Toast.makeText(requireContext(), "Logout", Toast.LENGTH_SHORT).show();
            // 跳转到登录页
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);//用户按返回键不会回到登出前页面
            startActivity(intent);
        });

        //添加feedback
        binding.layoutFeedback.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new FeedbackFragment())
                    .addToBackStack(null) // 这样按返回键能回到 Settings
                    .commit();
        });

    }
}

