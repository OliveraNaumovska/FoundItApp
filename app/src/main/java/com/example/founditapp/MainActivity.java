package com.example.founditapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_OPEN_MAP = "extra_open_map";
    public static final String EXTRA_FOCUS_LAT = "extra_focus_lat";
    public static final String EXTRA_FOCUS_LNG = "extra_focus_lng";
    public static final String EXTRA_FOCUS_TITLE = "extra_focus_title";

    private static final int MENU_RESOLVED_HISTORY = 101;

    private FloatingActionButton newPostFab;
    private DatabaseHelper dbHelper;
    private LinearLayout resolvedHistoryPanel;
    private TextView tvResolvedHistoryTitle;
    private ItemAdapter resolvedHistoryAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        dbHelper = new DatabaseHelper(this);

        MaterialToolbar toolbar = findViewById(R.id.topToolbar);
        setSupportActionBar(toolbar);

        resolvedHistoryPanel = findViewById(R.id.resolvedHistoryPanel);
        tvResolvedHistoryTitle = findViewById(R.id.tvResolvedHistoryTitle);
        Button btnCloseHistory = findViewById(R.id.btnCloseResolvedHistory);
        RecyclerView rvResolvedHistory = findViewById(R.id.resolvedHistoryRecycler);

        rvResolvedHistory.setLayoutManager(new LinearLayoutManager(this));
        resolvedHistoryAdapter = new ItemAdapter(this, new ArrayList<>());
        rvResolvedHistory.setAdapter(resolvedHistoryAdapter);

        btnCloseHistory.setOnClickListener(v -> hideResolvedHistoryPanel());

        newPostFab = findViewById(R.id.fbNewPost);
        if (newPostFab != null) {
            newPostFab.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, NewPostActivity.class);
                startActivity(intent);
            });
        }

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            hideResolvedHistoryPanel();
            String title = item.getTitle() != null ? item.getTitle().toString().toLowerCase() : "";

            if (title.contains("дома")) {
                loadFragment(new HomeFragment());
                return true;
            } else if (title.contains("мапа")) {
                loadFragment(new MapFragment());
                return true;
            } else if (title.contains("профил")) {
                loadFragment(new ProfileFragment());
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            loadFragment(new HomeFragment());
        }
        handleIncomingIntent(getIntent());
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingIntent(intent);
    }

    private void handleIncomingIntent(Intent intent) {
        if (intent == null) return;
        if (intent.getBooleanExtra(EXTRA_OPEN_MAP, false)) {
            double lat = intent.getDoubleExtra(EXTRA_FOCUS_LAT, 41.9981);
            double lng = intent.getDoubleExtra(EXTRA_FOCUS_LNG, 21.4254);
            String title = intent.getStringExtra(EXTRA_FOCUS_TITLE);
            hideResolvedHistoryPanel();
            loadFragment(MapFragment.newInstanceWithFocus(lat, lng, title));
            intent.removeExtra(EXTRA_OPEN_MAP);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (resolvedHistoryPanel != null && resolvedHistoryPanel.getVisibility() == View.VISIBLE) {
            refreshResolvedHistoryList();
        }
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
        if (current != null) {
            updateFabVisibility(current);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuItem historyItem = menu.add(0, MENU_RESOLVED_HISTORY, 0, "Историја на решени");
        historyItem.setIcon(R.drawable.baseline_history_24);
        historyItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == MENU_RESOLVED_HISTORY) {
            showResolvedHistoryRecycler();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void refreshResolvedHistoryList() {
        List<Item> resolvedAll = dbHelper.getResolvedItems();
        resolvedHistoryAdapter.updateItems(resolvedAll);
        tvResolvedHistoryTitle.setText("Историја на решени (" + resolvedAll.size() + ")");
    }

    private void showResolvedHistoryRecycler() {
        refreshResolvedHistoryList();
        resolvedHistoryPanel.setVisibility(View.VISIBLE);
        if (newPostFab != null) {
            newPostFab.hide();
        }
        List<Item> resolvedAll = dbHelper.getResolvedItems();
        if (resolvedAll.isEmpty()) {
            Toast.makeText(this, "Нема решени предмети во историјата.", Toast.LENGTH_SHORT).show();
        }
    }

    private void hideResolvedHistoryPanel() {
        if (resolvedHistoryPanel != null) {
            resolvedHistoryPanel.setVisibility(View.GONE);
        }
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
        if (current != null) {
            updateFabVisibility(current);
        }
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
        updateFabVisibility(fragment);
    }

    private void updateFabVisibility(Fragment fragment) {
        if (newPostFab == null) return;
        if (resolvedHistoryPanel != null && resolvedHistoryPanel.getVisibility() == View.VISIBLE) {
            newPostFab.hide();
            return;
        }
        if (fragment instanceof HomeFragment || fragment instanceof MapFragment) {
            newPostFab.show();
        } else {
            newPostFab.hide();
        }
    }
}