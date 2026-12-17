package com.example.todo.data

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** 계정에 저장된 기록 정보 */
data class CloudCopy(val gen: Long, val updatedAt: Long, val size: Long, val chunks: Int, val device: String, val zipHash: String)

/**
 * 계정에 저장 / 계정에서 불러오기 (Firebase Firestore).
 * 백업 zip(할 일·카테고리·여행·일기·지도, 설정, 사진)을 통째로 users/{uid}/backup 아래에 나눠 담아요.
 *  - meta: 지금 쓰는 묶음 번호(gen), 조각 수, 저장한 폰, 저장 시각
 *  - g{gen}_{i}: 조각 (한 문서 1MB 제한이라 700KB씩)
 * 새 조각을 다 쓴 다음 meta를 바꾸고 옛 조각을 지워서, 중간에 끊겨도 계정 기록이 망가지지 않아요.
 *
 * 다른 폰이 더 나중에 저장했으면 이 폰은 덮어쓰지 않고 "불러올까요?"를 물어봐요.
 */
object Cloud {
    private const val CHUNK = 700 * 1024
    private const val PER_BATCH = 6

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    private val _busy = MutableStateFlow<String?>(null)
    /** 지금 하는 일 ("저장 중…", "불러오는 중…") */
    val busy: StateFlow<String?> = _busy.asStateFlow()

    private val _lastSaved = MutableStateFlow(0L)
    /** 이 폰에서 계정과 마지막으로 맞춘 시각 (저장 또는 불러오기) */
    val lastSaved: StateFlow<Long> = _lastSaved.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _offer = MutableStateFlow<CloudCopy?>(null)
    /** 다른 폰에서 저장한 기록이 있어 불러올지 물어볼 때 */
    val offer: StateFlow<CloudCopy?> = _offer.asStateFlow()

    // 이 상태는 백업에 들어가지 않는 따로 된 저장소에 둬요 (복원해도 섞이지 않게)
    private fun prefs(context: Context) = context.getSharedPreferences("cloud_sync", Context.MODE_PRIVATE)

    private fun deviceId(context: Context): String {
        val p = prefs(context)
        return p.getString("device", null) ?: UUID.randomUUID().toString().also { p.edit().putString("device", it).apply() }
    }

    private var store: FirebaseFirestore? = null
    private fun db(): FirebaseFirestore = store ?: FirebaseFirestore.getInstance().also {
        // 조각들을 폰에 따로 쌓아 두지 않게 메모리 캐시만 써요
        it.firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
            .build()
        store = it
    }

    private fun col(uid: String) = db().collection("users").document(uid).collection("backup")

    fun init(context: Context) {
        val p = prefs(context)
        _lastSaved.value = if (p.getString("uid", null) == Account.user.value?.uid) p.getLong("syncedAt", 0L) else 0L
    }

    /** 로그인했을 때·앱을 열 때: 계정 기록을 확인해 처음이면 저장, 다른 폰 기록이 더 새것이면 물어봐요 */
    fun check(context: Context) {
        val app = context.applicationContext
        appScope.launch { runCatching { sync(app, auto = true) } }
    }

    /** 앱을 닫을 때(화면에서 나갈 때) 바뀐 게 있으면 저장 */
    fun autoSave(context: Context) = check(context)

    /** "지금 저장" 버튼 */
    suspend fun saveNow(context: Context): Result<Unit> = runCatching { sync(context.applicationContext, auto = false) }
        .map { }
        .onFailure { _error.value = messageOf(it) }

    // "나중에"를 누른 계정 기록 (같은 기록으로 또 묻지 않게, 앱을 다시 열면 다시 물어요)
    @Volatile private var dismissedGen = -1L

    /** 불러올지 물어본 창에서 "나중에" */
    fun dismissOffer() {
        _offer.value?.let { dismissedGen = it.gen }
        _offer.value = null
    }

    /** 이 폰 기록으로 계정을 덮어써요 (다른 폰 기록은 사라져요) */
    suspend fun overwriteWithThisPhone(context: Context): Result<Unit> {
        _offer.value = null
        return runCatching { sync(context.applicationContext, auto = false, force = true) }
            .map { }
            .onFailure { _error.value = messageOf(it) }
    }

    /**
     * 계정 기록을 이 폰으로 불러와요. 성공하면 앱을 다시 열어야 해요 (Backup.restartApp).
     */
    suspend fun load(context: Context): Result<Unit> = runCatching {
        val app = context.applicationContext
        val uid = Account.user.value?.uid ?: error("로그인해 주세요.")
        mutex.withLock {
            withContext(Dispatchers.IO) {
                _busy.value = "불러오는 중…"
                try {
                    val copy = readMeta(uid) ?: error("계정에 저장된 기록이 없어요.")
                    val out = ByteArrayOutputStream(copy.size.toInt().coerceAtLeast(0))
                    for (i in 0 until copy.chunks) {
                        val doc = col(uid).document("g${copy.gen}_$i").get().await()
                        val blob = doc.getBlob("d") ?: error("계정 기록 일부를 찾지 못했어요. 잠시 뒤 다시 해 주세요.")
                        out.write(blob.toBytes())
                    }
                    val bytes = out.toByteArray()
                    if (sha256(bytes) != copy.zipHash) error("계정 기록을 받는 중에 문제가 생겼어요. 다시 해 주세요.")
                    Backup.restoreFrom(app, ByteArrayInputStream(bytes))
                    // 지문은 앱을 다시 연 뒤에 계산해요 (지금은 DB를 닫아 둔 상태)
                    markSynced(app, uid, copy.gen, "")
                    prefs(app).edit().putBoolean("rehash", true).commit()
                    _offer.value = null
                } finally {
                    _busy.value = null
                }
            }
        }
    }.onFailure { _error.value = messageOf(it) }

    suspend fun remoteCopy(): CloudCopy? {
        val uid = Account.user.value?.uid ?: return null
        return runCatching { readMeta(uid) }.getOrNull()
    }

    fun clearError() {
        _error.value = null
    }

    // ───────────── 안쪽 ─────────────

    /** @return 저장했으면 true */
    private suspend fun sync(context: Context, auto: Boolean, force: Boolean = false): Boolean {
        if (!Account.available) return false
        val uid = Account.user.value?.uid ?: if (auto) return false else error("로그인해 주세요.")
        return mutex.withLock {
            withContext(Dispatchers.IO) {
                val p = prefs(context)
                val me = deviceId(context)
                val linked = p.getString("uid", null) == uid
                val remote = readMeta(uid)
                // 계정 기록이 이 폰이 마지막으로 맞춘 것과 다르면(다른 폰이 저장했으면) 덮어쓰지 않고 물어봐요
                val othersNewer = remote != null && !(linked && remote.gen == p.getLong("gen", -1L))
                if (othersNewer && !force) {
                    if (!auto || remote!!.gen != dismissedGen) _offer.value = remote
                    if (!auto) error("다른 폰에서 저장한 기록이 계정에 있어요. 먼저 불러오거나, 이 폰 기록으로 덮어써 주세요.")
                    return@withContext false
                }
                val hash = Backup.contentHash(context)
                // 계정에서 불러온 뒤 처음: 지금 상태를 "맞춘 상태"로 기억만 해요
                if (!force && p.getBoolean("rehash", false)) {
                    p.edit().putString("hash", hash).putBoolean("rehash", false).commit()
                    _lastSaved.value = p.getLong("syncedAt", 0L)
                    return@withContext false
                }
                if (!force && remote != null && hash == p.getString("hash", null)) {
                    _lastSaved.value = p.getLong("syncedAt", 0L)
                    return@withContext false // 바뀐 게 없어요
                }
                _busy.value = "저장 중…"
                try {
                    upload(context, uid, me, remote, hash)
                } finally {
                    _busy.value = null
                }
                _error.value = null
                true
            }
        }
    }

    private suspend fun upload(context: Context, uid: String, me: String, old: CloudCopy?, hash: String) {
        val bytes = ByteArrayOutputStream().also { Backup.writeZip(context, it) }.toByteArray()
        val gen = System.currentTimeMillis()
        val chunks = ((bytes.size + CHUNK - 1) / CHUNK).coerceAtLeast(1)
        // 1) 새 조각 쓰기
        (0 until chunks).chunked(PER_BATCH).forEach { group ->
            val batch = db().batch()
            group.forEach { i ->
                val part = bytes.copyOfRange(i * CHUNK, minOf(bytes.size, (i + 1) * CHUNK))
                batch.set(col(uid).document("g${gen}_$i"), mapOf("d" to Blob.fromBytes(part)))
            }
            batch.commit().await()
        }
        // 2) meta를 새 묶음으로
        val meta = mapOf(
            "gen" to gen,
            "updatedAt" to gen,
            "size" to bytes.size.toLong(),
            "chunks" to chunks,
            "device" to me,
            "zipHash" to sha256(bytes),
            "app" to com.example.todo.BuildConfig.VERSION_NAME,
        )
        col(uid).document("meta").set(meta, SetOptions.merge()).await()
        markSynced(context, uid, gen, hash)
        // 3) 옛 조각 지우기 (실패해도 괜찮아요, 다음 저장 때 다시 지워요)
        if (old != null && old.gen != gen) runCatching {
            (0 until old.chunks).chunked(PER_BATCH * 4).forEach { group ->
                val batch = db().batch()
                group.forEach { i -> batch.delete(col(uid).document("g${old.gen}_$i")) }
                batch.commit().await()
            }
        }
    }

    private fun markSynced(context: Context, uid: String, gen: Long, hash: String) {
        val now = System.currentTimeMillis()
        prefs(context).edit()
            .putString("uid", uid)
            .putLong("gen", gen)
            .putString("hash", hash)
            .putLong("syncedAt", now)
            .commit()
        _lastSaved.value = now
    }

    private suspend fun readMeta(uid: String): CloudCopy? {
        val doc = col(uid).document("meta").get().await()
        if (!doc.exists()) return null
        val gen = doc.getLong("gen") ?: return null
        return CloudCopy(
            gen = gen,
            updatedAt = doc.getLong("updatedAt") ?: gen,
            size = doc.getLong("size") ?: 0L,
            chunks = (doc.getLong("chunks") ?: 0L).toInt(),
            device = doc.getString("device") ?: "",
            zipHash = doc.getString("zipHash") ?: "",
        )
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun messageOf(e: Throwable): String = when {
        e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "계정 저장소 권한이 없어요. Firebase에서 Firestore 규칙을 확인해 주세요."
        e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.NOT_FOUND ->
            "계정 저장소가 아직 없어요. Firebase에서 Firestore Database를 만들어 주세요."
        e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE ->
            "인터넷 연결을 확인해 주세요."
        else -> e.message?.takeIf { it.isNotBlank() } ?: "계정 저장에 실패했어요."
    }
}

/** Firebase Task가 끝날 때까지 기다려요 */
private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task ->
        val err = task.exception
        if (err != null) cont.resumeWithException(err)
        else if (task.isCanceled) cont.cancel()
        else cont.resume(task.result)
    }
}
