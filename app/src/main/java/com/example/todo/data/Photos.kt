package com.example.todo.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * 인증 사진·프로필 사진 보관. 고른 사진을 앱 저장소(photos 폴더)에 줄여서 복사해 두므로
 * 갤러리에서 원본을 지워도 앱의 사진은 남아 있어요.
 */
object Photos {
    private const val MAX_SIDE = 720

    private fun dir(context: Context) = File(context.filesDir, "photos").apply { mkdirs() }

    fun file(context: Context, name: String) = File(dir(context), name)

    /** 카메라로 찍을 임시 파일 주소 (FileProvider) */
    fun newCameraUri(context: Context): Uri {
        val camDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val f = File(camDir, "shot.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.files", f)
    }

    /** 사진을 줄여서 photos 폴더에 저장하고 파일 이름을 돌려줍니다. 실패하면 null. */
    suspend fun save(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= MAX_SIDE || bounds.outHeight / (sample * 2) >= MAX_SIDE) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            var bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return@runCatching null
            // 카메라 사진의 회전 정보 반영
            val rotation = resolver.openInputStream(uri)?.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
            if (rotation != 0f) {
                val m = Matrix().apply { postRotate(rotation) }
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
            }
            val long = maxOf(bmp.width, bmp.height)
            if (long > MAX_SIDE) {
                val s = MAX_SIDE.toFloat() / long
                bmp = Bitmap.createScaledBitmap(bmp, (bmp.width * s).toInt(), (bmp.height * s).toInt(), true)
            }
            val name = "${UUID.randomUUID()}.jpg"
            file(context, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 80, it) }
            name
        }.getOrNull()
    }

    /** 화면에 보일 크기로 줄여서 읽기 */
    suspend fun load(context: Context, name: String, maxSide: Int = 1200): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val f = file(context, name)
            if (!f.exists()) return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxSide || bounds.outHeight / (sample * 2) >= maxSide) sample *= 2
            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }

    fun delete(context: Context, name: String?) {
        if (!name.isNullOrEmpty()) runCatching { file(context, name).delete() }
    }
}
