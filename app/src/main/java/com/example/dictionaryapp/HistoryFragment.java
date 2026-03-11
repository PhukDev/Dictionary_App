package com.example.dictionaryapp;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.dictionaryapp.adapter.HistoryAdapter;
import com.example.dictionaryapp.viewmodel.HistoryViewModel;
import android.widget.ImageButton;
import androidx.viewpager2.widget.ViewPager2;

public class HistoryFragment extends Fragment {
    private static final String TAG = "HistoryFragment";

    private HistoryViewModel historyViewModel;
    private RecyclerView recyclerView;
    private HistoryAdapter adapter;
    private TextView tvEmpty;
    private ImageButton btnBackToSearch;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Log.d(TAG, "onCreateView called");
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "onViewCreated called");

        // Ánh xạ View
        recyclerView = view.findViewById(R.id.recyclerViewHistory);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        btnBackToSearch = view.findViewById(R.id.btnBackToSearch);

        // 1. Thiết lập RecyclerView với LinearLayoutManager
        adapter = new HistoryAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);
        Log.d(TAG, "RecyclerView setup completed");

        // 2. Khởi tạo ViewModel
        historyViewModel = new ViewModelProvider(this).get(HistoryViewModel.class);
        Log.d(TAG, "HistoryViewModel initialized");


        historyViewModel.getAllHistory().observe(getViewLifecycleOwner(), historyEntries -> {
            if (historyEntries != null) {
                Log.d(TAG, "✅ History entries received: " + historyEntries.size() + " items");

                // Log 5 entries đầu tiên để debug
                int displayCount = Math.min(historyEntries.size(), 5);
                for (int i = 0; i < displayCount; i++) {
                    Log.d(TAG, "  📝 Entry " + (i + 1) + ": " + historyEntries.get(i).getWord()
                            + " (ID: " + historyEntries.get(i).getId() + ")");
                }
            } else {
                Log.w(TAG, "⚠️ History entries is NULL");
            }

            // Cập nhật adapter
            adapter.setHistory(historyEntries);

            // Hiển thị hoặc ẩn RecyclerView
            if (historyEntries != null && !historyEntries.isEmpty()) {
                recyclerView.setVisibility(View.VISIBLE);
                tvEmpty.setVisibility(View.GONE);
                Log.d(TAG, "RecyclerView is VISIBLE");
            } else {
                recyclerView.setVisibility(View.GONE);
                tvEmpty.setVisibility(View.VISIBLE);
                Log.d(TAG, "Empty view is VISIBLE");
            }
        });

        // 4.  nút Quay lại trang Search
        btnBackToSearch.setOnClickListener(v -> {
            Log.d(TAG, "🔙 Back to Search button clicked");
            if (getActivity() instanceof MainActivity) {
                MainActivity mainActivity = (MainActivity) getActivity();
                ViewPager2 viewPager = mainActivity.findViewById(R.id.viewPager);
                if (viewPager != null) {
                    viewPager.setCurrentItem(0); // Index 0 = SearchFragment
                    Log.d(TAG, "✅ Navigated to SearchFragment (index 0)");
                } else {
                    Log.e(TAG, "❌ ViewPager is NULL");
                }
            } else {
                Log.e(TAG, "❌ Activity is not MainActivity");
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "📱 onResume called - HistoryFragment is now VISIBLE");
    }

    @Override
    public void onPause() {
        super.onPause();
        Log.d(TAG, "📱 onPause called - HistoryFragment is now HIDDEN");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        Log.d(TAG, "💀 onDestroyView called");
    }
}