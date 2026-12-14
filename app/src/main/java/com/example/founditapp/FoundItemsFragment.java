package com.example.founditapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class FoundItemsFragment extends Fragment {

    private static final String ITEM_TYPE = "НАЈДЕНО";

    private ItemAdapter adapter;
    private DatabaseHelper dbHelper;
    private List<Item> currentList = new ArrayList<>();
    private String pendingQuery = "";
    private String pendingCategory = "СИТЕ";
    private boolean pendingSortAscending = false;

    public FoundItemsFragment() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dbHelper = new DatabaseHelper(requireContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_found_items, container, false);
        RecyclerView recyclerView = view.findViewById(R.id.FoundItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));

        currentList = loadFromDb();
        adapter = new ItemAdapter(requireContext(), new ArrayList<>(currentList));
        recyclerView.setAdapter(adapter);
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null && dbHelper != null) {
            currentList = loadFromDb();
            adapter.updateItems(currentList);
        }
    }

    public void applyFilterAndSort(String query, String category, boolean sortAscending, List<Item> precomputedItems) {
        pendingQuery = query != null ? query : "";
        pendingCategory = (category != null && !category.trim().isEmpty()) ? category.trim() : "СИТЕ";
        pendingSortAscending = sortAscending;

        if (precomputedItems != null) {
            currentList = new ArrayList<>(precomputedItems);
        } else {
            currentList = loadFromDb();
        }
        if (adapter != null) {
            adapter.updateItems(currentList);
        }
    }

    private List<Item> loadFromDb() {
        List<Item> items = dbHelper.searchAndFilter(pendingQuery, pendingCategory, null, ITEM_TYPE);
        HomeFragment.sortItemsByDate(items, pendingSortAscending);
        return items;
    }
}