package gonzalez.carlos.myapplication.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import gonzalez.carlos.myapplication.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM user_profile WHERE id = :uid LIMIT 1")
    fun observe(uid: String): Flow<UserEntity?>

    @Query("SELECT * FROM user_profile WHERE id = :uid LIMIT 1")
    suspend fun get(uid: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: UserEntity)
}
