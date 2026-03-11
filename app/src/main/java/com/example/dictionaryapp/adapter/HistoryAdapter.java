package com.example.dictionaryapp.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.dictionaryapp.R;
import com.example.dictionaryapp.database.HistoryEntry;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder> {

    private List<HistoryEntry> historyList = new ArrayList<>();
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        HistoryEntry entry = historyList.get(position);

        // Hiển thị từ
        holder.tvWord.setText(entry.getWord());

        // ✅ HIỂN THỊ NGHĨA
        String meaning = entry.getMeaning();
        if (meaning != null && !meaning.isEmpty()) {
            holder.tvMeaning.setVisibility(View.VISIBLE);
            // Rút gọn nghĩa nếu quá dài (max 100 ký tự cho preview)
            if (meaning.length() > 100) {
                holder.tvMeaning.setText(meaning.substring(0, 97) + "...");
            } else {
                holder.tvMeaning.setText(meaning);
            }
        } else {
            holder.tvMeaning.setVisibility(View.GONE);
        }

        // Hiển thị thời gian
        String formattedDate = dateFormat.format(new Date(entry.getTimestamp()));
        holder.tvTimestamp.setText(formattedDate);
    }

    @Override
    public int getItemCount() {
        return historyList.size();
    }

    public void setHistory(List<HistoryEntry> history) {
        this.historyList = history;
        notifyDataSetChanged();
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        TextView tvWord;
        TextView tvMeaning;
        TextView tvTimestamp;

        public HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvWord = itemView.findViewById(R.id.tvHistoryWord);
            tvMeaning = itemView.findViewById(R.id.tvHistoryMeaning);
            tvTimestamp = itemView.findViewById(R.id.tvHistoryTimestamp);
        }
    }
}