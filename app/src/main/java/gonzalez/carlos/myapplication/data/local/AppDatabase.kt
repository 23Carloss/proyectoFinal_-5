package gonzalez.carlos.myapplication.data.local

import android.content.ContentValues
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import gonzalez.carlos.myapplication.data.local.dao.ClothingDao
import gonzalez.carlos.myapplication.data.local.dao.OutfitDao
import gonzalez.carlos.myapplication.data.local.dao.DailyOutfitDao
import gonzalez.carlos.myapplication.data.local.dao.PendingSyncDao
import gonzalez.carlos.myapplication.data.local.dao.UserDao
import gonzalez.carlos.myapplication.data.local.entity.ClothingEntity
import gonzalez.carlos.myapplication.data.local.entity.OutfitEntity
import gonzalez.carlos.myapplication.data.local.entity.DailyOutfitEntity
import gonzalez.carlos.myapplication.data.local.entity.PendingSyncEntity
import gonzalez.carlos.myapplication.data.local.entity.UserEntity
import java.util.UUID

@Database(
    entities = [ClothingEntity::class, OutfitEntity::class, DailyOutfitEntity::class, PendingSyncEntity::class, UserEntity::class],
    version = 13,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun clothingDao(): ClothingDao
    abstract fun outfitDao(): OutfitDao
    abstract fun dailyOutfitDao(): DailyOutfitDao
    abstract fun pendingSyncDao(): PendingSyncDao
    abstract fun userDao(): UserDao

    companion object {
        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE clothing_items RENAME TO clothing_items_legacy")
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS clothing_items (
                        id TEXT NOT NULL PRIMARY KEY,
                        userEmail TEXT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        brand TEXT NOT NULL,
                        size TEXT NOT NULL,
                        tags TEXT NOT NULL,
                        purchaseLink TEXT,
                        totalUses INTEGER NOT NULL,
                        dotColorHex TEXT,
                        avgUsesPerMonth TEXT,
                        imageUri TEXT
                    )""".trimIndent()
                )
                database.execSQL(
                    """INSERT INTO clothing_items (
                        id, userEmail, title, category, brand, size, tags,
                        purchaseLink, totalUses, dotColorHex, avgUsesPerMonth, imageUri
                    ) SELECT CAST(id AS TEXT), userEmail, title, category, brand, size, tags,
                        purchaseLink, totalUses, dotColorHex, avgUsesPerMonth, imageUri
                    FROM clothing_items_legacy""".trimIndent()
                )
                database.execSQL("DROP TABLE clothing_items_legacy")

                val idMap = mutableMapOf<Pair<String, String>, String>()
                database.query("SELECT id, userEmail FROM clothing_items").use { cursor ->
                    while (cursor.moveToNext()) {
                        val oldId = cursor.getString(0)
                        val email = cursor.getString(1)
                        val newId = UUID.nameUUIDFromBytes("CloudCloset|$email|$oldId".toByteArray()).toString()
                        idMap[email to oldId] = newId
                        val values = ContentValues().apply { put("id", newId) }
                        database.update("clothing_items", 0, values, "id = ? AND userEmail = ?", arrayOf(oldId, email))
                    }
                }
                listOf("outfit_items", "daily_outfits").forEach { table ->
                    database.query("SELECT rowid, userEmail, clothingItemIds FROM $table").use { cursor ->
                        while (cursor.moveToNext()) {
                            val rowId = cursor.getLong(0)
                            val email = cursor.getString(1)
                            val refs = cursor.getString(2).orEmpty().split(',').map { oldId ->
                                idMap[email to oldId.trim()] ?: oldId.trim()
                            }.filter(String::isNotBlank).joinToString(",")
                            val values = ContentValues().apply { put("clothingItemIds", refs) }
                            database.update(table, 0, values, "rowid = ?", arrayOf(rowId.toString()))
                        }
                    }
                }
            }
        }
        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS pending_sync (
                        id TEXT NOT NULL PRIMARY KEY,
                        ownerUid TEXT NOT NULL,
                        collection TEXT NOT NULL,
                        documentId TEXT NOT NULL,
                        operation TEXT NOT NULL,
                        payload TEXT,
                        createdAt INTEGER NOT NULL
                    )""".trimIndent()
                )
            }
        }
        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS user_profile (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        email TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        password TEXT NOT NULL,
                        isBiometricsEnabled INTEGER NOT NULL,
                        streakDays INTEGER NOT NULL,
                        pfpUri TEXT
                    )""".trimIndent()
                )
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE clothing_items ADD COLUMN isEstampado INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE clothing_items ADD COLUMN temporada TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE clothing_items ADD COLUMN formalidad TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "closet_virtual_database"
                )
                    .fallbackToDestructiveMigration()
                    .addMigrations(MIGRATION_9_10)
                    .addMigrations(MIGRATION_10_11)
                    .addMigrations(MIGRATION_11_12)
                    .addMigrations(MIGRATION_12_13)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
