package gonzalez.carlos.myapplication.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import gonzalez.carlos.myapplication.data.repository.AppRepository
import kotlinx.coroutines.CancellationException
import android.util.Log

class PendingSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uid = inputData.getString(OWNER_UID)
            ?: FirebaseAuth.getInstance().currentUser?.uid
            ?: return Result.success()
        if (FirebaseAuth.getInstance().currentUser?.uid != uid) return Result.success()
        return try {
            AppRepository.getInstance(applicationContext).syncAllFromCloud(uid)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (FirebaseAuth.getInstance().currentUser?.uid != uid) return Result.success()
            Log.w("CloudClosetSync", "La sincronización se reintentará", e)
            Result.retry()
        }
    }

    companion object {
        const val OWNER_UID = "ownerUid"
        const val CLOTHING = "clothing_items"
        const val OUTFITS = "outfit_items"
        const val DAILY = "daily_outfits"
        const val USERS = "users"
        const val UPSERT = "upsert"
        const val DELETE = "delete"
    }
}
