package com.example.todo.data

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.todo.BuildConfig
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseOptions
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** 로그인한 사람 (화면에 보여 줄 만큼만) */
data class SignedInUser(val uid: String, val email: String?, val name: String?, val provider: String)

/**
 * 로그인 (Firebase 인증): 이메일 회원가입·로그인과 구글 로그인.
 * 설정 값은 app/google-services.json 에서 빌드할 때 읽어 와요 (BuildConfig.FIREBASE_*).
 */
object Account {
    /** google-services.json 이 들어 있어 로그인을 쓸 수 있는지 */
    val available: Boolean
        get() = BuildConfig.FIREBASE_API_KEY.isNotBlank() && BuildConfig.FIREBASE_APP_ID.isNotBlank()

    /** 구글 로그인까지 쓸 수 있는지 (웹 클라이언트 ID가 있어야 해요) */
    val googleAvailable: Boolean
        get() = available && BuildConfig.FIREBASE_WEB_CLIENT_ID.isNotBlank()

    private val _user = MutableStateFlow<SignedInUser?>(null)
    val user: StateFlow<SignedInUser?> = _user.asStateFlow()

    private var auth: FirebaseAuth? = null

    /** 앱을 열 때 한 번: Firebase를 켜고 로그인 상태를 지켜봐요 */
    fun init(context: Context) {
        if (!available || auth != null) return
        runCatching {
            val app = FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(
                context.applicationContext,
                FirebaseOptions.Builder()
                    .setApiKey(BuildConfig.FIREBASE_API_KEY)
                    .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                    .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                    .build(),
            )
            val a = FirebaseAuth.getInstance(app)
            a.setLanguageCode("ko")
            a.addAuthStateListener { _user.value = it.currentUser?.toSignedIn() }
            _user.value = a.currentUser?.toSignedIn()
            auth = a
        }
    }

    private fun com.google.firebase.auth.FirebaseUser.toSignedIn(): SignedInUser {
        val google = providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
        return SignedInUser(uid, email, displayName, if (google) "google" else "email")
    }

    private fun requireAuth(): FirebaseAuth = auth ?: error("로그인 기능이 아직 준비되지 않았어요.")

    /** 이메일로 회원가입 (가입하면 바로 로그인돼요) */
    suspend fun signUp(email: String, password: String): Result<Unit> = attempt {
        requireAuth().createUserWithEmailAndPassword(email.trim(), password).await()
    }

    suspend fun signIn(email: String, password: String): Result<Unit> = attempt {
        requireAuth().signInWithEmailAndPassword(email.trim(), password).await()
    }

    /** 비밀번호 재설정 메일 보내기 */
    suspend fun sendReset(email: String): Result<Unit> = attempt {
        requireAuth().sendPasswordResetEmail(email.trim()).await()
    }

    /** 구글 계정 고르는 창을 띄워 로그인. context는 화면(Activity)이어야 해요 */
    suspend fun signInWithGoogle(context: Context): Result<Unit> = attempt {
        val option = GetSignInWithGoogleOption.Builder(BuildConfig.FIREBASE_WEB_CLIENT_ID).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val credential = CredentialManager.create(context).getCredential(context, request).credential
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) error("구글 계정 정보를 받지 못했어요.")
        val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        requireAuth().signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
    }

    suspend fun signOut(context: Context) {
        auth?.signOut()
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }

    private suspend fun attempt(block: suspend () -> Unit): Result<Unit> =
        try {
            block(); Result.success(Unit)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(messageOf(e), e))
        }

    /** 오류를 알아듣기 쉬운 말로 */
    private fun messageOf(e: Exception): String = when (e) {
        is FirebaseAuthWeakPasswordException -> "비밀번호는 6자 이상으로 정해 주세요."
        is FirebaseAuthUserCollisionException -> "이미 가입된 이메일이에요. 로그인해 주세요."
        is FirebaseAuthInvalidUserException -> "가입되지 않은 이메일이에요."
        is FirebaseAuthInvalidCredentialsException -> "이메일이나 비밀번호가 맞지 않아요."
        is FirebaseNetworkException -> "인터넷 연결을 확인해 주세요."
        is FirebaseTooManyRequestsException -> "시도가 너무 많아요. 잠시 뒤에 다시 해 주세요."
        is GetCredentialCancellationException -> "구글 로그인을 취소했어요."
        is NoCredentialException -> "이 폰에 로그인된 구글 계정이 없어요."
        else -> e.message?.takeIf { it.isNotBlank() } ?: "로그인하지 못했어요."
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
