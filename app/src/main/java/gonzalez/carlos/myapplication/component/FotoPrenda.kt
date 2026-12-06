package gonzalez.carlos.myapplication.component

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import gonzalez.carlos.myapplication.R
import gonzalez.carlos.myapplication.ui.theme.PlusJakartaSansFontFamily
import java.io.File
import java.io.FileOutputStream

@Composable
fun PrendaImage(
    imageUri: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = "Foto de la prenda",
    fallback: @Composable () -> Unit = {
        Image(
            painter = painterResource(id = R.drawable.camiseta),
            contentDescription = "Foto por defecto",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
) {
    val context = LocalContext.current
    val bitmap = remember(imageUri) {
        imageUri?.let { value ->
            runCatching {
                val uri = android.net.Uri.parse(value)
                if (uri.scheme == "file") {
                    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(uri.path, options)
                    options.inSampleSize = sampleSize(options.outWidth, options.outHeight, 800, 800)
                    options.inJustDecodeBounds = false
                    BitmapFactory.decodeFile(uri.path, options)
                } else {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, 800, 800)
                    }
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                }
            }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(bitmap.asImageBitmap(), contentDescription = contentDescription, modifier = modifier, contentScale = ContentScale.Crop)
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) { fallback() }
    }
}

private fun sampleSize(width: Int, height: Int, maxWidth: Int, maxHeight: Int): Int {
    var sample = 1
    while (width / sample > maxWidth || height / sample > maxHeight) sample *= 2
    return sample
}

@Composable
fun FotoPrenda(
    imageUri: String? = null,
    onImageSelected: (String?) -> Unit = {}
) {
    val context = LocalContext.current
    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onImageSelected(it.toString())
        }
    }
    val cameraPicker = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        bitmap?.let {
            val file = File(context.filesDir, "prenda_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { output -> it.compress(Bitmap.CompressFormat.JPEG, 90, output) }
            onImageSelected(android.net.Uri.fromFile(file).toString())
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth()
            .border(1.dp, colorResource(id = R.color.Stroke), RoundedCornerShape(15.dp))
            .background(colorResource(id = R.color.fotoPrendaBackground), RoundedCornerShape(15.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(130.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colorResource(id = R.color.AddImageBackground))
                .clickable { galleryPicker.launch(arrayOf("image/*")) },
            contentAlignment = Alignment.Center
        ) {
            if (!imageUri.isNullOrBlank()) {
                PrendaImage(imageUri, Modifier.fillMaxSize()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("+", color = Color(0xFFB08257), fontSize = 32.sp)
                        Text("No se pudo cargar la foto", color = colorResource(id = R.color.fontColor), fontSize = 12.sp)
                    }
                }
                Text("Cambiar foto", modifier = Modifier.align(Alignment.BottomEnd)
                    .padding(8.dp).background(Color.Black.copy(alpha = .6f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp), color = Color.White, fontSize = 12.sp)
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("+", color = Color(0xFFB08257), fontSize = 32.sp)
                    Text("Añade una foto de tu prenda", color = colorResource(id = R.color.fontColor),
                        fontSize = 12.sp, fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Normal)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { cameraPicker.launch(null) }, modifier = Modifier.weight(1f)) {
                Text("Cámara", color = colorResource(id = R.color.fontColor), fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = { galleryPicker.launch(arrayOf("image/*")) }, modifier = Modifier.weight(1f)) {
                Text("Galería", color = colorResource(id = R.color.fontColor), fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FotoOutfit(
    imageUri: String? = null,
    onImageSelected: (String?) -> Unit = {}
) {
    val context = LocalContext.current
    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onImageSelected(it.toString())
        }
    }
    val cameraPicker = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        bitmap?.let {
            val file = File(context.filesDir, "prenda_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { output -> it.compress(Bitmap.CompressFormat.JPEG, 90, output) }
            onImageSelected(android.net.Uri.fromFile(file).toString())
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth()
            .border(1.dp, colorResource(id = R.color.Stroke), RoundedCornerShape(15.dp))
            .background(colorResource(id = R.color.fotoPrendaBackground), RoundedCornerShape(15.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(130.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colorResource(id = R.color.AddImageBackground))
                .clickable { galleryPicker.launch(arrayOf("image/*")) },
            contentAlignment = Alignment.Center
        ) {
            if (!imageUri.isNullOrBlank()) {
                PrendaImage(imageUri, Modifier.fillMaxSize()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("+", color = Color(0xFFB08257), fontSize = 32.sp)
                        Text("No se pudo cargar la foto", color = colorResource(id = R.color.fontColor), fontSize = 12.sp)
                    }
                }
                Text("Cambiar foto", modifier = Modifier.align(Alignment.BottomEnd)
                    .padding(8.dp).background(Color.Black.copy(alpha = .6f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp), color = Color.White, fontSize = 12.sp)
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("+", color = Color(0xFFB08257), fontSize = 32.sp)
                    Text("Añade una foto de tu outfit", color = colorResource(id = R.color.fontColor),
                        fontSize = 12.sp, fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Normal)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { cameraPicker.launch(null) }, modifier = Modifier.weight(1f)) {
                Text("Cámara", color = colorResource(id = R.color.fontColor), fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = { galleryPicker.launch(arrayOf("image/*")) }, modifier = Modifier.weight(1f)) {
                Text("Galería", color = colorResource(id = R.color.fontColor), fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Preview
@Composable
fun previewRegistroPrenda() { FotoPrenda() }

@Preview
@Composable
fun previewRegistroOutfit() { FotoOutfit() }