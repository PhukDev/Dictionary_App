package com.example.dictionaryapp.viewmodel;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.example.dictionaryapp.database.DictionaryRepository;
import com.example.dictionaryapp.database.HistoryEntry;

import java.util.List;

public class HistoryViewModel extends AndroidViewModel {
    private DictionaryRepository repository;
    private final LiveData<List<HistoryEntry>> allHistory;

    public HistoryViewModel(Application application) {
        super(application);
        repository = new DictionaryRepository(application);
        allHistory = repository.getAllHistory();
    }

    public LiveData<List<HistoryEntry>> getAllHistory() {
        return allHistory;
    }
}