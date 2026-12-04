package gonzalez.carlos.myapplication.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import gonzalez.carlos.myapplication.data.local.dao.ClothingDao
import gonzalez.carlos.myapplication.data.local.dao.OutfitDao
import gonzalez.carlos.myapplication.data.local.dao.UserDao
import gonzalez.carlos.myapplication.data.local.dao.DailyOutfitDao
import gonzalez.carlos.myapplication.data.local.entity.ClothingEntity
import gonzalez.carlos.myapplication.data.local.entity.OutfitEntity
import gonzalez.carlos.myapplication.data.local.entity.UserEntity
import gonzalez.carlos.myapplication.data.local.entity.DailyOutfitEntity

@Database(
    entities = [ClothingEntity::class, OutfitEntity::class, UserEntity::class, DailyOutfitEntity::class],
    version = 7,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun clothingDao(): ClothingDao
    abstract fun outfitDao(): OutfitDao
    abstract fun userDao(): UserDao
    abstract fun dailyOutfitDao(): DailyOutfitDao

    companion object {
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
                    .build()
                INSTANCE = instance
                instance
            }
        }


    }
}
