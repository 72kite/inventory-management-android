package com.example.cs_360assignmen_inv.data;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import net.sqlcipher.database.SupportFactory;

@Database(entities = {User.class, InventoryItem.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    private static volatile AppDatabase INSTANCE;
    private static final String DATABASE_NAME = "inventory_secure.db";
    // In a real app, this key should not be hardcoded.
    private static final byte[] PASSPHRASE = "secure_inventory_key".getBytes();

    public abstract UserDao userDao();
    public abstract InventoryDao inventoryDao();

    public static AppDatabase getInstance(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    final SupportFactory factory = new SupportFactory(PASSPHRASE);
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, DATABASE_NAME)
                            .openHelperFactory(factory)
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
