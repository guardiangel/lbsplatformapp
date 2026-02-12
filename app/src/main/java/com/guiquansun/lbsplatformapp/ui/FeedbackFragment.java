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
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.guiquansun.lbsplatformapp.data.db.AppDatabase;
import com.guiquansun.lbsplatformapp.data.dao.FeedbackDao;
import com.guiquansun.lbsplatformapp.data.entity.FeedbackEntity;
import com.google.firebase.auth.FirebaseAuth;
import com.guiquansun.lbsplatformapp.databinding.FragmentFeedbackBinding;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

public class FeedbackFragment extends Fragment {

    private FragmentFeedbackBinding binding;
    private FeedbackDao feedbackDao;
    private String uid;
    private FirebaseFirestore firestore;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFeedbackBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        feedbackDao = AppDatabase.getInstance(requireContext()).feedbackDao();
        firestore = FirebaseFirestore.getInstance();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            Toast.makeText(requireContext(), "Please log in first", Toast.LENGTH_SHORT).show();
            binding.btnSubmit.setEnabled(false);
            return;
        }

        uid = user.getUid();

        binding.btnSubmit.setOnClickListener(v -> submit());
        binding.btnBack.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager().popBackStack();
        });
    }

    /**
     * 先保存room数据库，再同步远端。
     */
    private void submit() {
        String content = binding.edtFeedback.getText().toString().trim();
        if (TextUtils.isEmpty(content)) {
            Toast.makeText(requireContext(), "Please enter feedback", Toast.LENGTH_SHORT).show();
            return;
        }
        FeedbackEntity f = new FeedbackEntity();
        f.userId = uid;
        f.content = content;
        f.createdAt = System.currentTimeMillis();
        Executors.newSingleThreadExecutor().execute(() -> {
            feedbackDao.insert(f);
        });
        Map<String, Object> doc = new HashMap<>();
        doc.put("userId", uid);
        doc.put("content", content);
        doc.put("createdAt", FieldValue.serverTimestamp()); //服务器时间
        doc.put("platform", "android");

        firestore.collection("feedback")
                .add(doc)
                .addOnSuccessListener(ref -> {
                    if (!isAdded()) return;
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnSubmit.setEnabled(true);
                    Toast.makeText(requireContext(), "Thank you!", Toast.LENGTH_SHORT).show();
                    binding.edtFeedback.setText("");
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnSubmit.setEnabled(true);
                    Toast.makeText(requireContext(), "Upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
        Toast.makeText(requireContext(), "Thank you for your feedback!", Toast.LENGTH_SHORT).show();
        binding.edtFeedback.setText("");
    }
}

