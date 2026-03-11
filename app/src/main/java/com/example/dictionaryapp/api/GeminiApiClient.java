package com.example.dictionaryapp.api;

import android.util.Log;
import com.google.ai.client.generativeai.GenerativeModel;
import com.google.ai.client.generativeai.java.GenerativeModelFutures;
import com.google.ai.client.generativeai.type.Content;
import com.google.ai.client.generativeai.type.GenerateContentResponse;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.common.util.concurrent.SettableFuture;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class GeminiApiClient {
    private static final String TAG = "GeminiApiClient";
    private static final String API_KEY = BuildConfig.GEMINI_API_KEY;

    private final GenerativeModelFutures model;
    private final ScheduledExecutorService retryExecutor;


    private static final int MAX_RETRIES = 2;
    private static final long INITIAL_RETRY_DELAY_MS = 3000; // Tăng lên 3 giây

    public GeminiApiClient() {
        // ✅ QUAY LẠI MODEL gemini-2.5-flash (model ổn định nhất)
        GenerativeModel geminiModel = new GenerativeModel("gemini-2.5-flash", API_KEY);
        model = GenerativeModelFutures.from(geminiModel);
        retryExecutor = Executors.newScheduledThreadPool(1);

        Log.d(TAG, "GeminiApiClient initialized with model: gemini-2.5-flash");
    }

    public ListenableFuture<String> getTranslation(String word) {
        Log.d(TAG, "Starting translation for: " + word);


        String prompt = "Dịch sang Anh-Việt hoặc Việt-Anh: " + word +
                ". Chỉ trả về bản dịch, không giải thích.";

        // Tạo future để retry
        SettableFuture<String> resultFuture = SettableFuture.create();

        // Bắt đầu retry logic
        retryTranslation(word, prompt, 0, resultFuture);

        return resultFuture;
    }

    /**
     * Phương thức retry với exponential backoff
     */
    private void retryTranslation(String word, String prompt, int attemptNumber, SettableFuture<String> resultFuture) {
        if (attemptNumber >= MAX_RETRIES) {
            Log.e(TAG, "Max retries reached for word: " + word);
            resultFuture.set("❌ Đã thử " + MAX_RETRIES + " lần nhưng vẫn lỗi.\n\n" +
                    "💡 Nguyên nhân có thể:\n" +
                    "• Vượt quota 15 requests/phút\n" +
                    "• Vượt quota 1,500 requests/ngày\n\n" +
                    "⏰ Giải pháp:\n" +
                    "• Đợi 2-3 phút rồi thử lại\n" +
                    "• Hoặc đợi đến ngày mai nếu hết quota ngày\n" +
                    "• Kiểm tra tại: https://aistudio.google.com/app/apikey");
            return;
        }

        Log.d(TAG, "🔄 Attempt " + (attemptNumber + 1) + "/" + MAX_RETRIES + " for: " + word);

        // Tạo content cho Gemini
        Content userContent = new Content.Builder()
                .addText(prompt)
                .build();

        // Gọi API
        ListenableFuture<GenerateContentResponse> responseFuture = model.generateContent(userContent);

        // Transform response
        ListenableFuture<String> translationFuture = Futures.transform(responseFuture, response -> {
            if (response == null || response.getText() == null || response.getText().isEmpty()) {
                Log.w(TAG, "⚠️ Empty response from Gemini API");
                return "EMPTY_RESPONSE";
            }
            String result = response.getText().trim();
            Log.d(TAG, "✅ Success: " + result.substring(0, Math.min(30, result.length())) + "...");
            return result;
        }, MoreExecutors.directExecutor());

        // Xử lý kết quả hoặc retry
        Futures.addCallback(translationFuture, new com.google.common.util.concurrent.FutureCallback<String>() {
            @Override
            public void onSuccess(String result) {
                if (result == null || result.equals("EMPTY_RESPONSE") ||
                        result.startsWith("Không thể dịch")) {

                    // Retry nếu response rỗng (NHƯNG CHỈ 1 LẦN)
                    if (attemptNumber == 0) {
                        long delay = INITIAL_RETRY_DELAY_MS;
                        Log.w(TAG, "⚠️ Empty response, retrying once after " + delay + "ms");

                        retryExecutor.schedule(() -> {
                            retryTranslation(word, prompt, attemptNumber + 1, resultFuture);
                        }, delay, TimeUnit.MILLISECONDS);
                    } else {
                        resultFuture.set("❌ API không trả về kết quả hợp lệ");
                    }
                } else {
                    // Thành công
                    resultFuture.set(result);
                }
            }

            @Override
            public void onFailure(Throwable t) {
                String errorMsg = t.getMessage() != null ? t.getMessage() : "Unknown error";
                Log.e(TAG, "❌ API Error (attempt " + (attemptNumber + 1) + "): " + errorMsg);

                // Kiểm tra lỗi quota exceeded
                boolean isQuotaError = errorMsg.toLowerCase().contains("quota") ||
                        errorMsg.contains("RESOURCE_EXHAUSTED") ||
                        errorMsg.contains("429") ||
                        errorMsg.toLowerCase().contains("rate limit") ||
                        errorMsg.toLowerCase().contains("exceeded");

                if (isQuotaError) {
                    Log.e(TAG, "🚫 QUOTA EXCEEDED!");

                    // ❌ KHÔNG RETRY với lỗi quota - chỉ thông báo
                    resultFuture.set("🚫 VƯỢT QUÁ GIỚI HẠN API!\n\n" +
                            "📊 Giới hạn Free Tier:\n" +
                            "• 15 requests mỗi phút\n" +
                            "• 1,500 requests mỗi ngày\n" +
                            "• 1 triệu tokens mỗi ngày\n\n" +
                            "⏰ Giải pháp:\n" +
                            "• Nếu vừa tra nhiều từ → Đợi 2-3 phút\n" +
                            "• Nếu đã tra nhiều trong ngày → Đợi đến 00:00 (giờ UTC)\n" +
                            "• Từ đã tra sẽ được lưu cache, không tốn quota\n\n" +
                            "💡 Mẹo: Hãy tra từ chậm hơn, mỗi từ cách nhau 2-3 giây");
                } else {
                    // Các lỗi khác (network, timeout) - CHỈ RETRY 1 LẦN
                    if (attemptNumber == 0) {
                        long delay = INITIAL_RETRY_DELAY_MS;
                        Log.w(TAG, "⚠️ Network error, retrying once after " + delay + "ms");

                        retryExecutor.schedule(() -> {
                            retryTranslation(word, prompt, attemptNumber + 1, resultFuture);
                        }, delay, TimeUnit.MILLISECONDS);
                    } else {
                        resultFuture.set("❌ Lỗi kết nối: " + errorMsg +
                                "\n\n💡 Kiểm tra:\n" +
                                "• Kết nối internet\n" +
                                "• API key còn hiệu lực\n" +
                                "• Thử lại sau vài phút");
                    }
                }
            }
        }, retryExecutor);
    }

    /**
     * Cleanup khi không dùng nữa
     */
    public void shutdown() {
        if (retryExecutor != null && !retryExecutor.isShutdown()) {
            retryExecutor.shutdown();
            Log.d(TAG, "Executor shut down");
        }
    }
}