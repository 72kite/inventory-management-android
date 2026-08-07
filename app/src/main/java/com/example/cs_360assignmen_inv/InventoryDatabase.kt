package com.example.cs_360assignmen_inv

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import net.sqlcipher.database.SQLiteDatabase as SQLCipherDatabase
import net.sqlcipher.database.SupportFactory

/**
 * The Room database for this app, encrypted at rest via SQLCipher.
 * The passphrase is never hardcoded — see [com.example.cs_360assignmen_inv.security.DatabasePassphraseProvider].
 * Includes tables for both inventory items and users.
 */
@Database(entities = [InventoryItem::class, User::class, InventoryHistoryEntry::class], version = 6, exportSchema = true)
abstract class InventoryDatabase : RoomDatabase() {

    abstract fun inventoryDao(): InventoryDao
    abstract fun userDao(): UserDao
    abstract fun historyDao(): InventoryHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: InventoryDatabase? = null

        /**
         * v2 -> v3: adds `passwordSalt` to `users` for PBKDF2 password hashing, and
         * scopes `inventory_items` to its owning user via an `ownerId` foreign key.
         * SQLite can't ALTER TABLE to add a foreign key, so the table is rebuilt
         * (create the new shape, copy rows across, drop the old table, rename).
         * Any pre-existing rows are attributed to the lowest-id user, since this
         * is the first schema version that scopes inventory to an owner at all.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN passwordSalt TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE inventory_items_new (
                        id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                        ownerId INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        sku TEXT NOT NULL,
                        quantity INTEGER NOT NULL,
                        description TEXT,
                        category TEXT,
                        minStockLevel INTEGER NOT NULL,
                        smsNotificationsEnabled INTEGER NOT NULL,
                        FOREIGN KEY(ownerId) REFERENCES users(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO inventory_items_new
                        (id, ownerId, name, sku, quantity, description, category, minStockLevel, smsNotificationsEnabled)
                    SELECT id, (SELECT MIN(id) FROM users), name, sku, quantity, description, category, minStockLevel, smsNotificationsEnabled
                    FROM inventory_items
                    WHERE (SELECT MIN(id) FROM users) IS NOT NULL
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE inventory_items")
                db.execSQL("ALTER TABLE inventory_items_new RENAME TO inventory_items")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_inventory_items_ownerId ON inventory_items(ownerId)")
            }
        }

        /**
         * v3 -> v4: adds `imagePath` to `inventory_items` so an item can carry a
         * photo (stored in app-private storage; only the path lives in the DB).
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE inventory_items ADD COLUMN imagePath TEXT")
            }
        }

        /**
         * v4 -> v5: adds `unitPrice` to `inventory_items` (for the Total Value
         * stat/chart) and creates `inventory_history`, an audit trail of
         * create/update/quantity-change/delete events. `inventory_history` has
         * no foreign key to `inventory_items` on purpose — see
         * [InventoryHistoryEntry]'s doc comment.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE inventory_items ADD COLUMN unitPrice REAL NOT NULL DEFAULT 0.0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS inventory_history (
                        id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                        ownerId INTEGER NOT NULL,
                        itemId INTEGER NOT NULL,
                        itemName TEXT NOT NULL,
                        action TEXT NOT NULL,
                        detail TEXT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        FOREIGN KEY(ownerId) REFERENCES users(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_inventory_history_ownerId ON inventory_history(ownerId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_inventory_history_itemId ON inventory_history(itemId)")
            }
        }

        /**
         * v5 -> v6: adds Sign-In with Google support to `users` — `authProvider`
         * (`"local"` for existing/password accounts, `"google"` for SSO),
         * `ssoSubject` (the provider's stable per-account id, unique when present),
         * and `email`. See [User]'s doc comment for why authentication treats
         * these two account kinds differently.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN authProvider TEXT NOT NULL DEFAULT 'local'")
                db.execSQL("ALTER TABLE users ADD COLUMN ssoSubject TEXT")
                db.execSQL("ALTER TABLE users ADD COLUMN email TEXT")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_users_ssoSubject ON users(ssoSubject)")
            }
        }

        /**
         * Gets the singleton instance of the database, opened through SQLCipher
         * with the caller-supplied [passphrase] (never a literal in source).
         */
        fun getDatabase(context: Context, passphrase: ByteArray): InventoryDatabase {
            return INSTANCE ?: synchronized(this) {
                SQLCipherDatabase.loadLibs(context)
                val factory = SupportFactory(passphrase)
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    InventoryDatabase::class.java,
                    "inventory_database"
                )
                    .openHelperFactory(factory)
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1) // no schema history exists prior to v2 (exportSchema was false)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
