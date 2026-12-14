package com.example.founditapp;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.SearchView;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private static final String[] FILTER_CATEGORIES = {
            "СИТЕ",
            "Чанти",
            "Електроника",
            "Клучеви",
            "Документи",
            "Облека",
            "Паричници",
            "Разно"
    };

    private Button btnSortDesc;
    private Button btnSortAsc;

    private String currentQuery = "";
    private String currentCategory = "СИТЕ";
    private String currentType = "ИЗГУБЕНО";
    private boolean sortAscending = false;
    private boolean categorySpinnerInit = false;

    public HomeFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        Button btnLost = view.findViewById(R.id.btnShowLost);
        Button btnFound = view.findViewById(R.id.btnShowFound);
        Button btnAll = view.findViewById(R.id.btnShowAll);
        btnSortDesc = view.findViewById(R.id.btnSortDesc);
        btnSortAsc = view.findViewById(R.id.btnSortAsc);
        SearchView searchView = view.findViewById(R.id.searchItems);
        Spinner spCategory = view.findViewById(R.id.spHomeCategory);

        Context ctx = getContext();
        if (ctx != null) {
            ArrayAdapter<String> catAdapter = new ArrayAdapter<>(
                    ctx, android.R.layout.simple_spinner_item, FILTER_CATEGORIES
            );
            catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spCategory.setAdapter(catAdapter);
        }

        spCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                if (!categorySpinnerInit) {
                    categorySpinnerInit = true;
                    return;
                }
                currentCategory = FILTER_CATEGORIES[position];
                applyFiltersToCurrentSubFragment();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        updateSortButtonStyles();

        btnSortDesc.setOnClickListener(v -> {
            sortAscending = false;
            updateSortButtonStyles();
            applyFiltersToCurrentSubFragment();
        });

        btnSortAsc.setOnClickListener(v -> {
            sortAscending = true;
            updateSortButtonStyles();
            applyFiltersToCurrentSubFragment();
        });

        if (savedInstanceState == null) {
            currentType = "ИЗГУБЕНО";
            loadSubFragment(new LostItemsFragment());
        }

        btnLost.setOnClickListener(v -> {
            currentType = "ИЗГУБЕНО";
            loadSubFragment(new LostItemsFragment());
        });

        btnFound.setOnClickListener(v -> {
            currentType = "НАЈДЕНО";
            loadSubFragment(new FoundItemsFragment());
        });

        btnAll.setOnClickListener(v -> {
            currentType = "ALL";
            loadSubFragment(new AllItemsFragment());
        });

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                if (!isAdded()) return false;
                currentQuery = query != null ? query : "";
                applyFiltersToCurrentSubFragment();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (!isAdded()) return false;
                currentQuery = newText != null ? newText : "";
                applyFiltersToCurrentSubFragment();
                return true;
            }
        });

        return view;
    }

    private void updateSortButtonStyles() {
        Context ctx = getContext();
        if (ctx == null || btnSortDesc == null || btnSortAsc == null) return;

        int red = ctx.getColor(R.color.redText);
        int pinkTint = ctx.getColor(R.color.bgPinkTint);
        int white = 0xFFFFFFFF;

        if (!sortAscending) {
            btnSortDesc.setBackgroundTintList(ColorStateList.valueOf(red));
            btnSortDesc.setTextColor(white);
            btnSortAsc.setBackgroundTintList(ColorStateList.valueOf(pinkTint));
            btnSortAsc.setTextColor(red);
        } else {
            btnSortAsc.setBackgroundTintList(ColorStateList.valueOf(red));
            btnSortAsc.setTextColor(white);
            btnSortDesc.setBackgroundTintList(ColorStateList.valueOf(pinkTint));
            btnSortDesc.setTextColor(red);
        }
    }

    private void loadSubFragment(Fragment fragment) {
        if (!isAdded()) return;
        getChildFragmentManager()
                .beginTransaction()
                .replace(R.id.homeSubFragmentContainer, fragment)
                .runOnCommit(() -> {
                    if (isAdded()) {
                        applyFiltersToCurrentSubFragment();
                    }
                })
                .commit();
    }

    private void applyFiltersToCurrentSubFragment() {
        if (!isAdded()) return;
        Context ctx = getContext();
        if (ctx == null) return;

        Fragment current = getChildFragmentManager().findFragmentById(R.id.homeSubFragmentContainer);
        if (current == null || !current.isAdded()) return;

        DatabaseHelper db = new DatabaseHelper(ctx);
        List<Item> filtered = db.searchAndFilter(currentQuery, currentCategory, null, currentType);
        sortItemsByDate(filtered, sortAscending);

        if (current instanceof LostItemsFragment) {
            ((LostItemsFragment) current).applyFilterAndSort(currentQuery, currentCategory, sortAscending, filtered);
        } else if (current instanceof FoundItemsFragment) {
            ((FoundItemsFragment) current).applyFilterAndSort(currentQuery, currentCategory, sortAscending, filtered);
        } else if (current instanceof AllItemsFragment) {
            ((AllItemsFragment) current).applyFilterAndSort(currentQuery, currentCategory, sortAscending, filtered);
        }
    }

    public static void sortItemsByDate(List<Item> list, boolean ascending) {
        if (list == null || list.size() < 2) return;
        SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault());
        sdf.setLenient(false);
        list.sort((a, b) -> {
            try {
                Date d1 = sdf.parse(a.getDate());
                Date d2 = sdf.parse(b.getDate());
                if (d1 == null && d2 == null) return 0;
                if (d1 == null) return 1;
                if (d2 == null) return -1;
                int cmp = ascending ? d1.compareTo(d2) : d2.compareTo(d1);
                if (cmp != 0) return cmp;
                return ascending ? Integer.compare(a.getId(), b.getId()) : Integer.compare(b.getId(), a.getId());
            } catch (Exception e) {
                return 0;
            }
        });
    }
}