package com.example.todo.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.todo.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.system.exitProcess

/**
 * 백업 / 복원: 할 일·카테고리·여행·일기·지도(DB), 설정, 사진을 zip 파일 하나에 담아요.
 * 폰을 바꾸거나 앱을 지웠다 다시 깔 때 이 파일로 그대로 되살려요.
 * 예전 버전에서 만든 백업도 복원하면 DB가 새 버전에 맞게 옮겨져요.
 */
object Backup {
    private const val DB_NAME = "todo.db"
    private const val PREFS_NAME = "settings.xml"
    private const val E_DB = "todo.db"
    private const val E_PREFS = "settings.xml"
    private const val E_PHOTO = "photos/"

    private fun photosDir(context: Context) = File(context.filesDir, "photos")
    private fun prefsFile(context: Context) = File(context.applicationInfo.dataDir, "shared_prefs/$PREFS_NAME")

    /** 백업 파일에 넣어 저장해요. 성공하면 담은 사진 수, 실패하면 예외 */
    suspend fun export(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        val db = TodoDatabase.get(context)
        // 쓰는 중이던 내용(WAL)을 DB 파일에 모두 옮겨 담아요
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
        val dbFile = context.getDatabasePath(DB_NAME)
        var photos = 0
        context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
            ZipOutputStream(out.buffered()).use { zip ->
                fun put(name: String, file: File) {
                    zip.putNextEntry(ZipEntry(name))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
                put(E_DB, dbFile)
                prefsFile(context).takeIf { it.exists() }?.let { put(E_PREFS, it) }
                photosDir(context).listFiles()?.filter { it.isFile }?.forEach {
                    put(E_PHOTO + it.name, it)
                    photos++
                }
            }
        } ?: error("파일을 열 수 없어요")
        photos
    }

    /**
     * 백업 파일로 지금 데이터를 바꿔요 (지금 있던 데이터는 사라져요). 끝나면 앱을 다시 시작해요.
     * 백업 파일이 아니면 아무것도 바꾸지 않고 예외를 던져요.
     */
    suspend fun restore(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        // 1) 임시 폴더에 풀어서 먼저 확인
        val tmp = File(context.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input.buffered()).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    val name = e.name
                    val ok = name == E_DB || name == E_PREFS ||
                        (name.startsWith(E_PHOTO) && name.length > E_PHOTO.length && !name.contains(".."))
                    if (!e.isDirectory && ok) {
                        val f = File(tmp, name).apply { parentFile?.mkdirs() }
                        f.outputStream().use { zip.copyTo(it) }
                    }
                    zip.closeEntry()
                }
            }
        } ?: error("파일을 열 수 없어요")
        val newDb = File(tmp, E_DB)
        val header = if (newDb.exists()) newDb.inputStream().use { s -> ByteArray(16).also { s.read(it) } } else null
        if (header == null || String(header, Charsets.US_ASCII) != "SQLite format 3\u0000") {
            tmp.deleteRecursively()
            error("할 일 앱 백업 파일이 아니에요")
        }

        // 2) DB를 닫고 파일을 바꿔 넣어요
        TodoDatabase.closeForRestore()
        val dbFile = context.getDatabasePath(DB_NAME)
        listOf("", "-wal", "-shm", "-journal").forEach { File(dbFile.path + it).delete() }
        newDb.copyTo(dbFile, overwrite = true)
        File(tmp, E_PREFS).takeIf { it.exists() }?.copyTo(prefsFile(context), overwrite = true)
        val photos = photosDir(context)
        File(tmp, "photos").listFiles()?.let { list ->
            photos.mkdirs()
            list.forEach { it.copyTo(File(photos, it.name), overwrite = true) }
        }
        tmp.deleteRecursively()
    }

    /** 복원한 데이터로 앱을 처음부터 다시 열어요 (설정·DB를 새로 읽고 알람도 다시 걸어요) */
    fun restartApp(context: Context) {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
        exitProcess(0)
    }
}
