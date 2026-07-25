package com.example.cs_360assignmen_inv;

import android.content.Context;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.cs_360assignmen_inv.data.AppDatabase;
import com.example.cs_360assignmen_inv.data.InventoryDao;
import com.example.cs_360assignmen_inv.data.InventoryItem;
import net.sqlcipher.database.SupportFactory;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.IOException;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

@RunWith(AndroidJUnit4.class)
public class InventoryDaoTest {
    private InventoryDao inventoryDao;
    private AppDatabase db;

    @Before
    public void createDb() {
        Context context = ApplicationProvider.getApplicationContext();
        // Use a secure in-memory database for testing CRUD
        byte[] passphrase = "test_key".getBytes();
        SupportFactory factory = new SupportFactory(passphrase);
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .openHelperFactory(factory)
                .build();
        inventoryDao = db.inventoryDao();
    }

    @After
    public void closeDb() throws IOException {
        db.close();
    }

    @Test
    public void writeItemAndReadInList() throws Exception {
        InventoryItem item = new InventoryItem("Test Item", 10, "SKU123", "Desc", "Cat", 5, "");
        inventoryDao.insert(item);
        List<InventoryItem> items = inventoryDao.getAllItems();
        assertNotNull(items);
        assertEquals(1, items.size());
        assertEquals("Test Item", items.get(0).itemName);
    }

    @Test
    public void updateQuantity() throws Exception {
        InventoryItem item = new InventoryItem("Test Item", 10, "SKU123", "Desc", "Cat", 5, "");
        long id = inventoryDao.insert(item);
        inventoryDao.updateQuantity((int)id, 20);
        List<InventoryItem> items = inventoryDao.getAllItems();
        assertEquals(20, items.get(0).quantity);
    }

    @Test
    public void deleteItem() throws Exception {
        InventoryItem item = new InventoryItem("Test Item", 10, "SKU123", "Desc", "Cat", 5, "");
        long id = inventoryDao.insert(item);
        inventoryDao.deleteById((int)id);
        List<InventoryItem> items = inventoryDao.getAllItems();
        assertEquals(0, items.size());
    }
}
