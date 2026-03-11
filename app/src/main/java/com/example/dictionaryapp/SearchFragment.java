package com.example.dictionaryapp;

import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.example.dictionaryapp.viewmodel.SearchViewModel;
import java.util.Locale;
import android.widget.ImageButton; // Import mới cho ImageButton
import androidx.viewpager2.widget.ViewPager2; // Import cho ViewPager2

public class SearchFragment extends Fragment {

    private SearchViewModel searchViewModel;
    private AutoCompleteTextView etSearch;
    private TextView tvWord, tvMeaning;
    private Button btnSearch, btnPronounce;
    private ImageView iconSearch;
    private CardView cardResult;
    private ImageButton btnGoToHistory;

    // TextToSpeech
    private TextToSpeech tts;
    private String currentWord = "";

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_search, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);


        etSearch = view.findViewById(R.id.etSearch);
        tvWord = view.findViewById(R.id.tvWord);
        tvMeaning = view.findViewById(R.id.tvMeaning);
        btnSearch = view.findViewById(R.id.btnSearch);
        iconSearch = view.findViewById(R.id.iconSearch);
        btnPronounce = view.findViewById(R.id.btnPronounce);
        cardResult = view.findViewById(R.id.cardResult);
        btnGoToHistory = view.findViewById(R.id.btnGoToHistory);


        // Ẩn kết quả ban đầu
        cardResult.setVisibility(View.GONE);

        searchViewModel = new ViewModelProvider(this).get(SearchViewModel.class);

        //  Tìm kiếm từ Button và Icon
        btnSearch.setOnClickListener(v -> performSearch());
        iconSearch.setOnClickListener(v -> performSearch());

        // chuyển trang Lịch sử
        btnGoToHistory.setOnClickListener(v -> {
            // Lấy ViewPager2 từ MainActivity và chuyển trang
            if (getActivity() instanceof MainActivity) {
                MainActivity mainActivity = (MainActivity) getActivity();
                ViewPager2 viewPager = mainActivity.findViewById(R.id.viewPager); // Lấy ViewPager2 theo ID
                if (viewPager != null) {
                    viewPager.setCurrentItem(1); // Index 1 là HistoryFragment
                }
            }
        });

        // sự kiện khi nhấn Enter trên bàn phím
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                performSearch();
                return true;
            }
            return false;
        });

        //  Phát âm
        initTextToSpeech();
        btnPronounce.setOnClickListener(v -> {
            if (!currentWord.isEmpty() && tts != null) {
                speakOut(currentWord);
            }
        });

        // kết quả dịch (Gemini API)
        searchViewModel.getDefinitionResult().observe(getViewLifecycleOwner(), definition -> {
            tvMeaning.setText(definition);
        });
    }

    // Phương thức tìm kiếm chung
    private void performSearch() {
        String query = etSearch.getText().toString().trim();
        if (!query.isEmpty()) {
            searchViewModel.searchWord(query);
            tvWord.setText(query);
            currentWord = query;
            cardResult.setVisibility(View.VISIBLE);
        } else {
            Toast.makeText(getContext(), "Vui lòng nhập từ cần tra", Toast.LENGTH_SHORT).show();
        }
    }

    // --- Phương thức TextToSpeech ---
    private void initTextToSpeech() {
        tts = new TextToSpeech(getContext(), status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(Locale.US);
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Toast.makeText(getContext(), "Ngôn ngữ phát âm không được hỗ trợ", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(getContext(), "Lỗi khởi tạo phát âm", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void speakOut(String text) {
        if (tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
        }
    }

    @Override
    public void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}