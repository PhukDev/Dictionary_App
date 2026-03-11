package com.example.dictionaryapp.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
public interface HistoryDao {

    /**
     * Thêm một entry mới vào lịch sử
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(HistoryEntry entry);

    /**
     * Lấy toàn bộ lịch sử, sắp xếp theo thời gian mới nhất
     */
    @Query("SELECT * FROM history_table ORDER BY timestamp DESC")
    LiveData<List<HistoryEntry>> getAllHistory();

    /**
     * Xóa toàn bộ lịch sử (
     */
    @Query("DELETE FROM history_table")
    void deleteAll();

    /**
     * Xóa một entry cụ thể theo ID
     */
    @Query("DELETE FROM history_table WHERE id = :id")
    void deleteById(int id);

    /**
     * Xóa một entry cụ thể theo từ
     */
    @Query("DELETE FROM history_table WHERE word = :word")
    void deleteByWord(String word);

    /**
     * Đếm số lượng entry trong lịch sử
     */
    @Query("SELECT COUNT(*) FROM history_table")
    int getHistoryCount();

    /**
     * Kiểm tra xem một từ đã tồn tại trong lịch sử chưa
     */
    @Query("SELECT * FROM history_table WHERE word = :word LIMIT 1")
    HistoryEntry findByWord(String word);
}