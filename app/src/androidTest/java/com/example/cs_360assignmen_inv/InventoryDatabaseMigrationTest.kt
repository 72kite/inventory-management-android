package com.example.cs_360assignmen_inv

import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Runs [InventoryDatabase.MIGRATION_2_3] against a real pre-migration v2 database
 * file, closing the gap noted in the Milestone Four narrative: the migration was
 * previously only verified by diffing its SQL against the exported v3 schema
 * (schema-match), not by executing it against actual v2 data.
 *
 * There is no exported v2 schema JSON to replay from (exportSchema was false
 * until v3), so the v2 database is built by hand here, matching the shape
 * MIGRATION_2_3 was written against: `users` with no `passwordSalt` column,
 * and `inventory_items` with no `ownerId` column or foreign key.
 */
class InventoryDatabaseMigrationTest {

    private val testDbName = "migration-test"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        InventoryDatabase::class.java
    )

    @Test
    fun migrate2To3_preservesRowsAndScopesInventoryToLowestIdUser() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(testDbName)

        val v2Helper = object : SQLiteOpenHelper(context, testDbName, null, 2) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE users (
                        id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                        username TEXT NOT NULL,
                        password TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE inventory_items (
                        id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        sku TEXT NOT NULL,
                        quantity INTEGER NOT NULL,
                        description TEXT,
                        category TEXT,
                        minStockLevel INTEGER NOT NULL,
                        smsNotificationsEnabled INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
                // Not exercised: this helper only ever creates the v2 file.
            }
        }

        // Real pre-migration rows: two users with no salt concept yet, and an
        // inventory row with no owner concept at all.
        val v2Db = v2Helper.writableDatabase
        v2Db.execSQL("INSERT INTO users (id, username, password) VALUES (1, 'alice', 'hash-a')")
        v2Db.execSQL("INSERT INTO users (id, username, password) VALUES (2, 'bob', 'hash-b')")
        v2Db.execSQL(
            "INSERT INTO inventory_items (id, name, sku, quantity, description, category, minStockLevel, smsNotificationsEnabled) " +
                "VALUES (1, 'Bolt', 'SKU-1', 10, 'Steel bolt', 'Hardware', 2, 0)"
        )
        v2Db.close()

        // Run the real migration against that real file, then validate the
        // result against the exported v3 schema (bundled from app/schemas).
        val migratedDb = helper.runMigrationsAndValidate(
            testDbName,
            3,
            true,
            InventoryDatabase.MIGRATION_2_3
        )

        val userCursor = migratedDb.query("SELECT id, username, passwordSalt FROM users ORDER BY id")
        assertTrue(userCursor.moveToFirst())
        assertEquals(1, userCursor.getInt(0))
        assertEquals("alice", userCursor.getString(1))
        assertEquals("", userCursor.getString(2))
        assertTrue(userCursor.moveToNext())
        assertEquals(2, userCursor.getInt(0))
        assertEquals("bob", userCursor.getString(1))
        assertEquals("", userCursor.getString(2))
        userCursor.close()

        // The pre-existing inventory row has no owner in v2, so it must land on
        // the lowest-id user (1) rather than being dropped or left unscoped.
        val itemCursor = migratedDb.query("SELECT id, ownerId, name FROM inventory_items ORDER BY id")
        assertTrue(itemCursor.moveToFirst())
        assertEquals(1, itemCursor.getInt(0))
        assertEquals(1, itemCursor.getInt(1))
        assertEquals("Bolt", itemCursor.getString(2))
        assertTrue(itemCursor.isLast)
        itemCursor.close()

        migratedDb.close()
    }

    /**
     * Runs [InventoryDatabase.MIGRATION_5_6] against a real pre-migration v5
     * database file: existing password accounts must default to `authProvider
     * = 'local'` with `ssoSubject`/`email` left null, and the new `ssoSubject`
     * unique index must actually reject a second row with the same subject.
     */
    @Test
    fun migrate5To6_defaultsExistingUsersToLocalAndEnforcesUniqueSsoSubject() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(testDbName)

        val v5Helper = object : SQLiteOpenHelper(context, testDbName, null, 5) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE users (
                        id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                        username TEXT NOT NULL,
                        password TEXT NOT NULL,
                        passwordSalt TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
                // Not exercised: this helper only ever creates the v5 file.
            }
        }

        val v5Db = v5Helper.writableDatabase
        v5Db.execSQL("INSERT INTO users (id, username, password, passwordSalt) VALUES (1, 'alice', 'hash-a', 'salt-a')")
        v5Db.close()

        val migratedDb = helper.runMigrationsAndValidate(
            testDbName,
            6,
            true,
            InventoryDatabase.MIGRATION_5_6
        )

        val userCursor = migratedDb.query("SELECT username, authProvider, ssoSubject, email FROM users WHERE id = 1")
        assertTrue(userCursor.moveToFirst())
        assertEquals("alice", userCursor.getString(0))
        assertEquals("local", userCursor.getString(1))
        assertTrue(userCursor.isNull(2))
        assertTrue(userCursor.isNull(3))
        userCursor.close()

        // A second null ssoSubject must be allowed (every local account has one) ...
        migratedDb.execSQL("INSERT INTO users (username, password, passwordSalt, authProvider) VALUES ('bob', 'hash-b', 'salt-b', 'local')")
        // ... but two rows sharing a real ssoSubject must be rejected by the unique index.
        migratedDb.execSQL("INSERT INTO users (username, password, passwordSalt, authProvider, ssoSubject, email) VALUES ('carol', 'x', 'y', 'google', 'sub-123', 'carol@example.com')")
        var rejected = false
        try {
            migratedDb.execSQL("INSERT INTO users (username, password, passwordSalt, authProvider, ssoSubject, email) VALUES ('dave', 'x', 'y', 'google', 'sub-123', 'dave@example.com')")
        } catch (e: android.database.sqlite.SQLiteConstraintException) {
            rejected = true
        }
        assertTrue("duplicate ssoSubject must violate the unique index", rejected)

        migratedDb.close()
    }
}
