package kz.bravocup.app

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Открывает файл во внешнем просмотрщике телефона (галерея / видеоплеер)
fun openMedia(ctx: Context, uri: String, video: Boolean) {
    try {
        val i = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(uri), if (video) "video/*" else "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(i)
    } catch (e: Exception) {
        // нет подходящего приложения или доступ закрыт
    }
}

@Composable
fun Thumb(uri: String, video: Boolean, size: Dp = 90.dp) {
    val ctx = LocalContext.current
    val bmp = remember(uri) {
        try {
            if (video) {
                val r = MediaMetadataRetriever()
                r.setDataSource(ctx, Uri.parse(uri))
                val f = r.getFrameAtTime(0)
                r.release()
                f?.asImageBitmap()
            } else {
                val o = BitmapFactory.Options().apply { inSampleSize = 8 }
                ctx.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it, null, o) }?.asImageBitmap()
            }
        } catch (e: Exception) {
            null
        }
    }
    Box(
        Modifier.size(size).clip(RoundedCornerShape(12.dp)).background(Color(0x33808080))
            .clickable { openMedia(ctx, uri, video) },
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(if (video) "🎬" else "🖼", fontSize = 30.sp)
        if (video) Text("▶", fontSize = 26.sp, color = Color.White)
    }
}
