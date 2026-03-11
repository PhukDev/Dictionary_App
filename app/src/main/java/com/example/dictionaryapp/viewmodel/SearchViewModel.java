package com.example.dictionaryapp.viewmodel;

import android.app.Application;
import android.util.Log;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.dictionaryapp.database.DictionaryRepository;
import com.example.dictionaryapp.database.HistoryEntry;
import com.example.dictionaryapp.database.HistoryDatabase;

import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.FutureCallback;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SearchViewModel extends AndroidViewModel {
    private static final String TAG = "SearchViewModel";
    private DictionaryRepository repository;
    private MutableLiveData<String> definitionResult = new MutableLiveData<>();
    private LiveData<List<String>> suggestionList;

    // CACHE SETTINGS: Lưu 200 từ trong 7 ngày để giảm API calls
    private Map<String, CacheEntry> translationCache = new HashMap<>();
    private static final int MAX_CACHE_SIZE = 200;
    private static final long CACHE_EXPIRY_MS = 7 * 24 * 60 * 60 * 1000; // 7 ngày

    // RATE LIMITING: Bảo vệ khỏi vượt quota
    // Free tier limit: 15 requests/phút, 1500 requests/ngày
    private long lastApiCallTime = 0;
    private static final long MIN_API_CALL_INTERVAL_MS = 3000; // 3 giây giữa mỗi request

    // API CALL COUNTER: Giới hạn 10 calls/phút để an toàn
    private int apiCallsThisMinute = 0;
    private long minuteStartTime = System.currentTimeMillis();
    private static final int MAX_CALLS_PER_MINUTE = 10;

    public SearchViewModel(Application application) {
        super(application);
        repository = new DictionaryRepository(application);
        Log.d(TAG, "SearchViewModel initialized - Cache: 200 words/7days, Rate: 10calls/min");
    }

    public LiveData<String> getDefinitionResult() {
        return definitionResult;
    }

    public LiveData<List<String>> getSuggestionList(String query) {
        return suggestionList;
    }

    public void searchWord(String word) {
        if (word == null || word.trim().isEmpty()) {
            definitionResult.setValue("Vui lòng nhập từ cần tra.");
            return;
        }


        final String trimmedWord = word.trim().toLowerCase();
        Log.d(TAG, "🔍 Searching: " + trimmedWord);

        // 1. KIỂM TRA CACHE TRƯỚC
        CacheEntry cachedEntry = translationCache.get(trimmedWord);
        if (cachedEntry != null && !cachedEntry.isExpired()) {
            Log.d(TAG, "💾 CACHE HIT: " + trimmedWord + " (saved API call)");
            // CHỈ HIỂN THỊ KẾT QUẢ DỊCH
            definitionResult.setValue(cachedEntry.translation);
            // LƯU VÀO LỊCH SỬ
            saveToHistory(trimmedWord, cachedEntry.translation);
            return;
        }

        Log.d(TAG, "❌ Cache miss for: " + trimmedWord + " - Need API call");

        // 2. KIỂM TRA RATE LIMIT - Đảm bảo delay 3s giữa các request
        long currentTime = System.currentTimeMillis();
        long timeSinceLastCall = currentTime - lastApiCallTime;

        if (timeSinceLastCall < MIN_API_CALL_INTERVAL_MS) {
            long waitSeconds = (MIN_API_CALL_INTERVAL_MS - timeSinceLastCall) / 1000 + 1;
            Log.w(TAG, "⏱️ Rate limit: Too fast, need wait " + waitSeconds + "s");
            definitionResult.setValue("Vui lòng đợi " + waitSeconds + " giây...");
            return;
        }

        // 3. RESET COUNTER MỖI PHÚT
        if (currentTime - minuteStartTime > 60000) {
            minuteStartTime = currentTime;
            apiCallsThisMinute = 0;
            Log.d(TAG, "⏰ Minute reset - API counter: 0/" + MAX_CALLS_PER_MINUTE);
        }

        // 4. KIỂM TRA QUOTA PER MINUTE (10 calls/phút)
        if (apiCallsThisMinute >= MAX_CALLS_PER_MINUTE) {
            long waitSeconds = 60 - ((currentTime - minuteStartTime) / 1000);
            Log.w(TAG, "🚫 QUOTA LIMIT: " + apiCallsThisMinute + "/" + MAX_CALLS_PER_MINUTE + " calls used");
            definitionResult.setValue(
                    "⚠️ Đã vượt giới hạn tra từ!\n\n" +
                            "Bạn đã tra " + apiCallsThisMinute + " từ trong phút này.\n" +
                            "Vui lòng đợi " + waitSeconds + " giây để tiếp tục.\n\n" +
                            "💡 Mẹo: Từ đã tra sẽ được lưu và không cần đợi lần sau.");
            return;
        }

        // 5. CẢNH BÁO NẾU SẮP HẾT QUOTA (8/10 calls)
        if (apiCallsThisMinute >= 8) {
            Log.w(TAG, "⚠️ Warning: Near quota limit - " + apiCallsThisMinute + "/" + MAX_CALLS_PER_MINUTE);
        }

        // 6. GỌI API
        Log.d(TAG, "📡 API Call #" + (apiCallsThisMinute + 1) + "/" + MAX_CALLS_PER_MINUTE + " this minute");
        definitionResult.setValue("Đang tra từ...");

        lastApiCallTime = currentTime;
        apiCallsThisMinute++;

        ListenableFuture<String> future = repository.searchWordGemini(trimmedWord);

        // 7. XỬ LÝ KẾT QUẢ - SỬ DỤNG trimmedWord
        Futures.addCallback(future, new FutureCallback<String>() {
            @Override
            public void onSuccess(String result) {
                Log.d(TAG, "📥 API Success - Result length: " + (result != null ? result.length() : 0));

                if (result == null || result.isEmpty()) {
                    definitionResult.postValue("Không nhận được kết quả từ API.");
                    return;
                }

                // Kiểm tra lỗi quota trong response
                if (result.contains("VƯỢT QUÁ GIỚI HẠN") || result.contains("🚫")) {
                    Log.e(TAG, "🚫 QUOTA ERROR detected in API response");
                    definitionResult.postValue(result);
                    return;
                }

                // Kiểm tra các lỗi khác
                if (result.startsWith("❌") || result.startsWith("Lỗi")) {
                    Log.e(TAG, "❌ Error in API response: " + result.substring(0, Math.min(50, result.length())));
                    definitionResult.postValue(result);
                    return;
                }

                //  THÀNH CÔNG - LƯU CACHE VÀ LỊCH SỬ (VỚI NGHĨA)
                addToCache(trimmedWord, result);
                saveToHistory(trimmedWord, result); // trimmedWord là final nên OK

                // CHỈ HIỂN THỊ KẾT QUẢ DỊCH
                definitionResult.postValue(result);

                Log.d(TAG, "✅ Translation success - Cache size: " + translationCache.size() +
                        "/" + MAX_CACHE_SIZE + ", API calls: " + apiCallsThisMinute +
                        "/" + MAX_CALLS_PER_MINUTE);
            }

            @Override
            public void onFailure(Throwable t) {
                String errorMsg = t.getMessage() != null ? t.getMessage() : "Lỗi không xác định";
                Log.e(TAG, "❌ API Failure: " + errorMsg);
                definitionResult.postValue("Lỗi kết nối: " + errorMsg);
            }
        }, HistoryDatabase.databaseWriteExecutor);
    }

    /**
     * Thêm vào cache
     */
    private void addToCache(String word, String translation) {
        if (translationCache.size() >= MAX_CACHE_SIZE) {
            int removeCount = MAX_CACHE_SIZE / 5;
            for (int i = 0; i < removeCount && !translationCache.isEmpty(); i++) {
                String firstKey = translationCache.keySet().iterator().next();
                translationCache.remove(firstKey);
            }
            Log.d(TAG, "🗑️ Cache cleanup: Removed " + removeCount + " old entries");
        }

        translationCache.put(word, new CacheEntry(translation, System.currentTimeMillis()));
        Log.d(TAG, "💾 Cached '" + word + "' - Total: " + translationCache.size() + "/" + MAX_CACHE_SIZE);
    }

    /**
     * ✅ LƯU VÀO LỊCH SỬ VỚI CẢ NGHĨA TIẾNG VIỆT
     */
    private void saveToHistory(final String word, final String meaning) {
        // ✅ KHAI BÁO FINAL cho các tham số
        // Rút gọn meaning nếu quá dài (giới hạn 500 ký tự cho database)
        final String truncatedMeaning;
        if (meaning != null && meaning.length() > 500) {
            truncatedMeaning = meaning.substring(0, 497) + "...";
            Log.d(TAG, "⚠️ Meaning truncated to 500 chars for: " + word);
        } else {
            truncatedMeaning = meaning;
        }

        HistoryDatabase.databaseWriteExecutor.execute(() -> {
            try {
                HistoryEntry newEntry = new HistoryEntry(word, truncatedMeaning, System.currentTimeMillis());
                repository.insertHistoryDirect(newEntry);
                Log.d(TAG, "📝 History saved: " + word + " with meaning (length: " +
                        (truncatedMeaning != null ? truncatedMeaning.length() : 0) + ")");
            } catch (Exception e) {
                Log.e(TAG, "❌ History save failed: " + e.getMessage(), e);
            }
        });
    }

    /**
     * Xóa cache
     */
    public void clearCache() {
        translationCache.clear();
        Log.d(TAG, "🗑️ Cache cleared completely");
    }

    /**
     * Lấy thông tin quota hiện tại
     */
    public String getQuotaInfo() {
        int remaining = MAX_CALLS_PER_MINUTE - apiCallsThisMinute;
        return "Cache: " + translationCache.size() + "/" + MAX_CACHE_SIZE +
                " từ | API: " + remaining + "/" + MAX_CALLS_PER_MINUTE + " lần còn lại";
    }

    /**
     * Inner class: Cache entry
     */
    private static class CacheEntry {
        final String translation;
        final long timestamp;

        CacheEntry(String translation, long timestamp) {
            this.translation = translation;
            this.timestamp = timestamp;
        }

        boolean isExpired() {
            return System.currentTimeMillis() - timestamp > CACHE_EXPIRY_MS;
        }
    }
}