package com.example.dictionaryapp;

import android.os.Bundle;
import android.view.MenuItem;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.example.dictionaryapp.R;
import com.example.dictionaryapp.adapter.FragmentAdapter;

public class MainActivity extends AppCompatActivity {

    private ViewPager2 viewPager;
    private BottomNavigationView bottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        viewPager = findViewById(R.id.viewPager);
        bottomNavigation = findViewById(R.id.bottomNavigation);

        // 1. Thiết lập ViewPager2
        FragmentAdapter adapter = new FragmentAdapter(this);
        viewPager.setAdapter(adapter);

        // 2. Đồng bộ ViewPager2 và Bottom Navigation
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                switch (position) {
                    case 0:
                        bottomNavigation.setSelectedItemId(R.id.nav_search);
                        break;
                    case 1:
                        bottomNavigation.setSelectedItemId(R.id.nav_history);
                        break;
                }
            }
        });

        bottomNavigation.setOnItemSelectedListener(new BottomNavigationView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                if (item.getItemId() == R.id.nav_search) {
                    viewPager.setCurrentItem(0);
                    return true;
                } else if (item.getItemId() == R.id.nav_history) {
                    viewPager.setCurrentItem(1);
                    return true;
                }
                return false;
            }
        });

        // Đặt mặc định là trang Search
        viewPager.setCurrentItem(0);
    }
}