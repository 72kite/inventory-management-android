package com.example.cs_360assignmen_inv

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented tests for [InventoryDao] against a real (in-memory) Room database,
 * replacing the coverage lost when the legacy Java data layer was removed.
 */
@RunWith(AndroidJUnit4::class)
class InventoryDaoTest {

    private lateinit var db: InventoryDatabase
    private lateinit var dao: InventoryDao
    private var ownerId: Int = 0

    @Before
    fun createDb() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, InventoryDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.inventoryDao()

        // inventory_items.ownerId is a foreign key into users(id), so every
        // test needs a real owning user to attach rows to.
        ownerId = runBlocking {
            db.userDao().insertUser(
                User(username = "dao-test-user", passwordHash = "hash", passwordSalt = "salt")
            ).toInt()
        }
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun insertAndGetItemById_returnsInsertedItem() = runBlocking {
        dao.insertItem(
            InventoryItem(ownerId = ownerId, name = "Bolt", sku = "SKU-1", quantity = 10, description = "Steel bolt", category = "Hardware", minStockLevel = 2)
        )

        val all = dao.getAllItems(ownerId).first()
        assertEquals(1, all.size)

        val stored = dao.getItemById(all[0].id, ownerId)
        assertNotNull(stored)
        assertEquals("Bolt", stored?.name)
    }

    @Test
    fun getAllItems_ordersByNameAscending() = runBlocking {
        dao.insertItem(InventoryItem(ownerId = ownerId, name = "Wrench", sku = "SKU-2", quantity = 5, minStockLevel = 1))
        dao.insertItem(InventoryItem(ownerId = ownerId, name = "Anchor", sku = "SKU-3", quantity = 3, minStockLevel = 1))

        val names = dao.getAllItems(ownerId).first().map { it.name }
        assertEquals(listOf("Anchor", "Wrench"), names)
    }

    @Test
    fun updateItem_persistsChange() = runBlocking {
        dao.insertItem(InventoryItem(ownerId = ownerId, name = "Battery", sku = "SKU-4", quantity = 8, minStockLevel = 2))
        val inserted = dao.getAllItems(ownerId).first().first()

        dao.updateItem(inserted.copy(quantity = 1))

        val updated = dao.getItemById(inserted.id, ownerId)
        assertEquals(1, updated?.quantity)
    }

    @Test
    fun deleteItem_removesRow() = runBlocking {
        dao.insertItem(InventoryItem(ownerId = ownerId, name = "Bracket", sku = "SKU-5", quantity = 4, minStockLevel = 1))
        val inserted = dao.getAllItems(ownerId).first().first()

        dao.deleteItem(inserted)

        assertTrue(dao.getAllItems(ownerId).first().isEmpty())
    }

    @Test
    fun getAllItems_doesNotReturnAnotherOwnersItems() = runBlocking {
        val otherOwnerId = db.userDao().insertUser(
            User(username = "dao-test-user-2", passwordHash = "hash", passwordSalt = "salt")
        ).toInt()

        dao.insertItem(InventoryItem(ownerId = ownerId, name = "Mine", sku = "SKU-6", quantity = 1, minStockLevel = 1))
        dao.insertItem(InventoryItem(ownerId = otherOwnerId, name = "TheirsToo", sku = "SKU-7", quantity = 1, minStockLevel = 1))

        val myItems = dao.getAllItems(ownerId).first()
        assertEquals(1, myItems.size)
        assertEquals("Mine", myItems[0].name)
    }
}
