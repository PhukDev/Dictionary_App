package com.example.dictionaryapp.database;

import android.app.Application;
import android.util.Log;
import androidx.lifecycle.LiveData;

import com.example.dictionaryapp.api.GeminiApiClient;
import com.google.common.util.concurrent.ListenableFuture;

import java.util.List;

public class DictionaryRepository {
    private static final String TAG = "DictionaryRepository";

    private HistoryDao historyDao;
    private LiveData<List<HistoryEntry>> allHistory;
    private GeminiApiClient geminiApiClient;

    public DictionaryRepository(Application application) {
        HistoryDatabase db = HistoryDatabase.getDatabase(application);
        historyDao = db.historyDao();
        allHistory = historyDao.getAllHistory();

        // Khởi tạo Gemini Client
        geminiApiClient = new GeminiApiClient();
        Log.d(TAG, "DictionaryRepository initialized");
    }

    // =======================================================
    // 1. CHỨC NĂNG LỊCH SỬ (HISTORY)
    // =======================================================

    /**
     * Phương thức an toàn để gọi từ Main Thread.
     */
    public void insertHistory(HistoryEntry entry) {
        Log.d(TAG, "insertHistory called for word: " + entry.getWord());
        HistoryDatabase.databaseWriteExecutor.execute(() -> {
            try {
                historyDao.insert(entry);
                Log.d(TAG, "History inserted successfully: " + entry.getWord());
            } catch (Exception e) {
                Log.e(TAG, "Error inserting history: " + e.getMessage(), e);
            }
        });
    }

    /**
     * Phương thức chèn trực tiếp từ luồng nền.
     */
    public void insertHistoryDirect(HistoryEntry entry) {
        try {
            historyDao.insert(entry);
            Log.d(TAG, "History inserted directly: " + entry.getWord());
        } catch (Exception e) {
            Log.e(TAG, "Error in insertHistoryDirect: " + e.getMessage(), e);
            throw e; // Re-throw để caller biết có lỗi
        }
    }

    /**
     * Lấy toàn bộ lịch sử (LiveData tự động quan sát trên Main Thread)
     */
    public LiveData<List<HistoryEntry>> getAllHistory() {
        return allHistory;
    }

    /**
     * Xóa toàn bộ lịch sử (nếu cần thêm tính năng này)
     */
    public void deleteAllHistory() {
        HistoryDatabase.databaseWriteExecutor.execute(() -> {
            try {
                historyDao.deleteAll();
                Log.d(TAG, "All history deleted");
            } catch (Exception e) {
                Log.e(TAG, "Error deleting all history: " + e.getMessage(), e);
            }
        });
    }

    /**
     * Xóa một entry cụ thể theo ID
     */
    public void deleteHistoryById(int id) {
        HistoryDatabase.databaseWriteExecutor.execute(() -> {
            try {
                historyDao.deleteById(id);
                Log.d(TAG, "History deleted by ID: " + id);
            } catch (Exception e) {
                Log.e(TAG, "Error deleting history by ID: " + e.getMessage(), e);
            }
        });
    }

    /**
     * Xóa một entry cụ thể theo từ
     */
    public void deleteHistoryByWord(String word) {
        HistoryDatabase.databaseWriteExecutor.execute(() -> {
            try {
                historyDao.deleteByWord(word);
                Log.d(TAG, "History deleted by word: " + word);
            } catch (Exception e) {
                Log.e(TAG, "Error deleting history by word: " + e.getMessage(), e);
            }
        });
    }

    // =======================================================
    // 2. CHỨC NĂNG TRA CỨU API GEMINI
    // =======================================================

    /**
     * Tra cứu từ qua Gemini API
     * @param word Từ cần tra
     * @return ListenableFuture chứa kết quả dịch
     */
    public ListenableFuture<String> searchWordGemini(String word) {
        Log.d(TAG, "Searching word via Gemini: " + word);
        return geminiApiClient.getTranslation(word);
    }
}