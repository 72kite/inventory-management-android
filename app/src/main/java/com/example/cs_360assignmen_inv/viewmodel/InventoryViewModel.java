package com.example.cs_360assignmen_inv.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.example.cs_360assignmen_inv.data.InventoryItem;
import com.example.cs_360assignmen_inv.data.InventoryRepository;
import java.util.List;

public class InventoryViewModel extends ViewModel {
    private final InventoryRepository repository;
    private final MutableLiveData<List<InventoryItem>> inventoryItems = new MutableLiveData<>();
    private final MutableLiveData<Statistics> stats = new MutableLiveData<>();

    public InventoryViewModel(InventoryRepository repository) {
        this.repository = repository;
        loadInventory();
    }

    public LiveData<List<InventoryItem>> getInventoryItems() {
        return inventoryItems;
    }

    public LiveData<Statistics> getStats() {
        return stats;
    }

    public void loadInventory() {
        repository.getAllItems(items -> {
            inventoryItems.postValue(items);
            calculateStats(items);
        });
    }

    private void calculateStats(List<InventoryItem> items) {
        int totalItems = items.size();
        int totalUnits = 0;
        int lowStock = 0;
        int outOfStock = 0;

        for (InventoryItem item : items) {
            totalUnits += item.quantity;
            if (item.quantity == 0) {
                outOfStock++;
            } else if (item.quantity <= item.minStock) {
                lowStock++;
            }
        }
        stats.postValue(new Statistics(totalItems, totalUnits, lowStock, outOfStock));
    }

    public void updateQuantity(int id, int quantity) {
        repository.updateQuantity(id, quantity, result -> loadInventory());
    }

    public void deleteItem(int id) {
        repository.deleteItem(id, result -> loadInventory());
    }

    public static class Statistics {
        public final int totalItems;
        public final int totalUnits;
        public final int lowStock;
        public final int outOfStock;

        public Statistics(int totalItems, int totalUnits, int lowStock, int outOfStock) {
            this.totalItems = totalItems;
            this.totalUnits = totalUnits;
            this.lowStock = lowStock;
            this.outOfStock = outOfStock;
        }
    }
}
