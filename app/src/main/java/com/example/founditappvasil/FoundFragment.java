package com.example.founditappvasil;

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

public class FoundFragment extends Fragment {

    private Database db;
    private ItemAdapter adapter;
    private final List<Item> foundItems = new ArrayList<>();
    private DateSortHelper.Order sortOrder = DateSortHelper.Order.DESC;

    public FoundFragment(){

    }

    public void setSortOrder(DateSortHelper.Order order) {
        if (order == null) return;
        this.sortOrder = order;
        if (adapter != null) {
            DateSortHelper.sortByDate(foundItems, sortOrder);
            adapter.notifyDataSetChanged();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_found, container, false);

        db = new Database(requireContext());
        if (getParentFragment() instanceof HomeFragment) {
            sortOrder = ((HomeFragment) getParentFragment()).getSortOrder();
        }

        RecyclerView rvFound = view.findViewById(R.id.FoundItems);
        rvFound.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ItemAdapter(requireContext(), foundItems);
        rvFound.setAdapter(adapter);

        loadItemsFromDb();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getParentFragment() instanceof HomeFragment) {
            sortOrder = ((HomeFragment) getParentFragment()).getSortOrder();
        }
        if (db != null && adapter != null) {
            loadItemsFromDb();
        }
    }

    private void loadItemsFromDb() {
        foundItems.clear();
        foundItems.addAll(db.getItemsByCategory("Најдено"));
        DateSortHelper.sortByDate(foundItems, sortOrder);
        adapter.notifyDataSetChanged();
    }
}