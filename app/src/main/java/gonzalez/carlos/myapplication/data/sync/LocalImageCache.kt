package gonzalez.carlos.myapplication.data.sync

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

object LocalImageCache {
    suspend fun keepAvailableOffline(context: Context, imageUri: String?): String? {
        if (imageUri.isNullOrBlank()) return imageUri
        val uri = Uri.parse(imageUri)
        if (uri.scheme != "content" && uri.scheme != "file") return imageUri

        return withContext(Dispatchers.IO) {
            val folder = File(context.filesDir, "cloudcloset-images").canonicalFile
            check(folder.isDirectory || folder.mkdirs() || folder.isDirectory)
            if (uri.scheme == "file") {
                val source = File(requireNotNull(uri.path)).canonicalFile
                if (source.parentFile == folder && source.isFile && source.length() > 0L) {
                    return@withContext Uri.fromFile(source).toString()
                }
            }

            val target = File(folder, "${UUID.randomUUID()}.image")
            val temporary = File.createTempFile("copy-", ".tmp", folder)
            try {
                val input = context.contentResolver.openInputStream(uri) ?: error("No se pudo leer la imagen")
                val copied = input.use { source ->
                    temporary.outputStream().use { output -> source.copyTo(output) }
                }
                check(copied > 0) { "La imagen está vacía" }
                Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
                Uri.fromFile(target).toString()
            } finally {
                temporary.delete()
            }
        }
    }
}
