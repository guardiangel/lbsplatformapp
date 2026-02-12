package com.guiquansun.lbsplatformapp.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.SetOptions;
import com.guiquansun.lbsplatformapp.data.dao.UserProfileDto;
import com.guiquansun.lbsplatformapp.databinding.FragmentProfileBinding;
import com.google.firebase.auth.FirebaseAuth;

/**
 * 个人界面
 */
public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;

    //Firebase 认证与保存实例
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private String uid;//用户ID

    //Firestore实时监听器
    private ListenerRegistration profileListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        //初始化Firebase实例
        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        //验证用户是否登录
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            Toast.makeText(requireContext(), "Please sign in first", Toast.LENGTH_SHORT).show();
            return;
        }
        uid = user.getUid();

        // 实时监听，回填个人信息，如有的话。
        listenProfile();

        //保存
        binding.btnSave.setOnClickListener(v -> saveProfile());

        //点击返回按钮
        binding.btnBack.setOnClickListener(v -> {
            requireActivity()
                    .getOnBackPressedDispatcher()
                    .onBackPressed();
        });

    }

    private DocumentReference profileDoc() {
        return firestore.collection("users").document(uid);
    }

    private void listenProfile() {
        profileListener = profileDoc().addSnapshotListener((snapshot, e) -> {
            if (e != null) {
                Toast.makeText(requireContext(), "Load User Info failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                return;
            }
            if (snapshot == null || !snapshot.exists()) {
                // 第一次没有资料不用报错
                return;
            }
            UserProfileDto profile = snapshot.toObject(UserProfileDto.class);
            if (profile == null){
                return;
            }
            // 回填
            binding.etNickname.setText(trimNullToString(profile.nickname));
            binding.etPhone.setText(trimNullToString(profile.phone));
            binding.etHomeAddress.setText(trimNullToString(profile.homeAddress));
            binding.etWorkAddress.setText(trimNullToString(profile.workAddress));
            binding.etLanguage.setText(trimNullToString(profile.languagePref));
        });
    }

    /**
     * 保存个人信息
     */
    private void saveProfile() {
        if (TextUtils.isEmpty(uid)){
            return;
        }
        String nickname = binding.etNickname.getText().toString().trim();

        if (TextUtils.isEmpty(nickname)) {
            Toast.makeText(requireContext(), "Nickname required", Toast.LENGTH_SHORT).show();
            return;
        }

        UserProfileDto dto = new UserProfileDto(
                uid,
                nickname,
                binding.etPhone.getText().toString().trim(),
                binding.etHomeAddress.getText().toString().trim(),
                binding.etWorkAddress.getText().toString().trim(),
                binding.etLanguage.getText().toString().trim(),
                null, null, null, null
        );

        profileDoc()
                .set(dto, SetOptions.merge())
                .addOnSuccessListener(unused ->
                        Toast.makeText(requireContext(), "Profile saved", Toast.LENGTH_SHORT).show()
                )
                .addOnFailureListener(e ->
                        Toast.makeText(requireContext(), "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
    }

    private String trimNullToString(String s) {
        return s == null ? "" : s;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (profileListener != null) {
            profileListener.remove();
            profileListener = null;
        }
        binding = null;
    }
}

