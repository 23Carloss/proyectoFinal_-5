package gonzalez.carlos.myapplication.data.remote.firebase

import com.google.firebase.firestore.FirebaseFirestore
import gonzalez.carlos.myapplication.R
import gonzalez.carlos.myapplication.data.local.entity.UserEntity
import kotlinx.coroutines.tasks.await
import kotlin.String

class FirebaseUserDataSource {
    private val db=FirebaseFirestore.getInstance()
    /*
    suspend fun getUsers():List<UserEntity>{
        val snapshot=db.collection("user_profile").get().await()
        return snapshot.documents.map { user->
            UserEntity(
                name=user.getString("name")?:"",
                email = user.getString("name")?:"",
                phone=user.getString("name")?:"",
                pfp: Int = R.drawable.profilepfp,
                isBiometricsEnabled= user.getBoolean("isBiometricsEnabled")?:true,
                streakDays: Int = 0,
                pfpUri: String?
            )
        }
    }*/
}