package com.example.cs_360assignmen_inv.data;

import android.content.Context;
import android.database.Cursor;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class InventoryRepository {
    private final UserDao userDao;
    private final InventoryDao inventoryDao;
    private final ExecutorService executorService;

    public InventoryRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        userDao = db.userDao();
        inventoryDao = db.inventoryDao();
        executorService = Executors.newFixedThreadPool(4);
    }

    // --- User Operations ---

    public void addUser(String username, String password, RepositoryCallback<Boolean> callback) {
        executorService.execute(() -> {
            long id = userDao.insert(new User(username, password));
            callback.onComplete(id != -1);
        });
    }

    public void login(String username, String password, RepositoryCallback<User> callback) {
        executorService.execute(() -> {
            User user = userDao.login(username, password);
            callback.onComplete(user);
        });
    }

    // --- Inventory Operations ---

    public void getAllItems(RepositoryCallback<List<InventoryItem>> callback) {
        executorService.execute(() -> {
            List<InventoryItem> items = inventoryDao.getAllItems();
            callback.onComplete(items);
        });
    }

    public Cursor getAllItemsCursor() {
        // Room cursors are synchronous, but should usually be run off the main thread.
        // For simple migration, we'll keep it synchronous if needed by the adapter,
        // but it's better to use LiveData or Flow.
        return inventoryDao.getAllItemsCursor();
    }

    public void addItem(InventoryItem item, RepositoryCallback<Long> callback) {
        executorService.execute(() -> {
            long id = inventoryDao.insert(item);
            callback.onComplete(id);
        });
    }

    public void updateQuantity(int id, int quantity, RepositoryCallback<Integer> callback) {
        executorService.execute(() -> {
            int rows = inventoryDao.updateQuantity(id, quantity);
            callback.onComplete(rows);
        });
    }

    public void deleteItem(int id, RepositoryCallback<Integer> callback) {
        executorService.execute(() -> {
            int rows = inventoryDao.deleteById(id);
            callback.onComplete(rows);
        });
    }

    public interface RepositoryCallback<T> {
        void onComplete(T result);
    }
}
