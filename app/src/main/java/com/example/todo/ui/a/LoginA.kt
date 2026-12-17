package com.example.todo.ui.a

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.data.Account
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.DangerRed
import kotlinx.coroutines.launch

/**
 * 로그인 (내 정보 > 로그인 줄): 구글 로그인, 이메일 로그인·회원가입, 비밀번호 재설정.
 * 로그인한 뒤에는 계정 정보와 로그아웃을 보여 줘요.
 */
@Composable
fun LoginA(modifier: Modifier = Modifier, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val user by Account.user.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // "login" 로그인, "signup" 회원가입
    var mode by rememberSaveable { mutableStateOf("login") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var password2 by rememberSaveable { mutableStateOf("") }
    var busy by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var info by rememberSaveable { mutableStateOf<String?>(null) }

    fun go(block: suspend () -> Result<Unit>) {
        if (busy) return
        busy = true; error = null; info = null
        scope.launch {
            val r = block()
            busy = false
            r.exceptionOrNull()?.let { error = it.message }
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(A.Bg)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onBack),
            ) { Text("‹", fontSize = 28.sp, color = A.Text) }
            Text("내 정보", fontSize = 15.sp, color = A.Sub)
        }
        Spacer(Modifier.height(12.dp))

        val u = user
        if (u != null) {
            // 로그인한 상태: 계정 정보 + 로그아웃
            Text("계정", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
            Spacer(Modifier.height(18.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(A.Card).padding(16.dp),
            ) {
                Text(if (u.provider == "google") "구글 계정으로 로그인" else "이메일로 로그인", fontSize = 13.sp, color = A.Sub)
                Spacer(Modifier.height(4.dp))
                Text(u.email ?: "", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = A.Text)
                if (!u.name.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(u.name, fontSize = 14.sp, color = A.Sub)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "지금은 로그인만 돼요. 할 일을 계정에 저장해 다른 폰에서 불러오는 기능은 다음 업데이트에서 붙일게요.",
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = A.Sub,
            )
            Spacer(Modifier.height(20.dp))
            WideButton("로그아웃", filled = false, enabled = !busy) {
                scope.launch { Account.signOut(context) }
            }
            return@Column
        }

        Text(if (mode == "signup") "회원가입" else "로그인", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
        Spacer(Modifier.height(18.dp))

        // 구글 로그인
        WideButton(
            if (Account.googleAvailable) "G  구글 계정으로 계속하기" else "구글 로그인 준비 중",
            filled = false,
            enabled = Account.googleAvailable && !busy,
        ) { go { Account.signInWithGoogle(context) } }

        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(1.dp).background(A.Divider))
            Text("  또는 이메일로  ", fontSize = 13.sp, color = A.Sub)
            Box(Modifier.weight(1f).height(1.dp).background(A.Divider))
        }
        Spacer(Modifier.height(14.dp))

        Field(email, { email = it; error = null }, "이메일", KeyboardType.Email, ImeAction.Next)
        Spacer(Modifier.height(10.dp))
        Field(
            password, { password = it; error = null }, "비밀번호 (6자 이상)", KeyboardType.Password,
            if (mode == "signup") ImeAction.Next else ImeAction.Done, secret = true,
        )
        if (mode == "signup") {
            Spacer(Modifier.height(10.dp))
            Field(password2, { password2 = it; error = null }, "비밀번호 확인", KeyboardType.Password, ImeAction.Done, secret = true)
        }

        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, fontSize = 13.sp, color = DangerRed)
        }
        info?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, fontSize = 13.sp, color = A.Primary)
        }

        Spacer(Modifier.height(16.dp))
        val ready = email.contains('@') && password.length >= 6 && (mode != "signup" || password2.isNotEmpty())
        WideButton(
            if (busy) "잠시만요…" else if (mode == "signup") "가입하기" else "로그인",
            filled = true,
            enabled = ready && !busy,
        ) {
            if (mode == "signup") {
                if (password != password2) error = "비밀번호가 서로 달라요."
                else go { Account.signUp(email, password) }
            } else go { Account.signIn(email, password) }
        }

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                if (mode == "signup") "이미 계정이 있어요 · 로그인" else "처음이에요 · 회원가입",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = A.Primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { mode = if (mode == "signup") "login" else "signup"; error = null; info = null }
                    .padding(6.dp),
            )
            if (mode == "login") Text(
                "비밀번호 찾기",
                fontSize = 14.sp,
                color = A.Sub,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        if (!email.contains('@')) error = "위에 이메일을 먼저 적어 주세요."
                        else go {
                            Account.sendReset(email).onSuccess { info = "비밀번호를 바꾸는 메일을 보냈어요. 메일함을 확인해 주세요." }
                        }
                    }
                    .padding(6.dp),
            )
        }
    }
}

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    type: KeyboardType,
    ime: ImeAction,
    secret: Boolean = false,
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(fontSize = 16.sp, color = A.Text),
        cursorBrush = SolidColor(A.Primary),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = type, imeAction = ime),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(A.Card)
                    .border(BorderStroke(1.dp, A.Border), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                if (value.isEmpty()) Text(hint, fontSize = 16.sp, color = A.Sub)
                inner()
            }
        },
    )
}

@Composable
private fun WideButton(label: String, filled: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .then(
                if (filled) Modifier.background(if (enabled) A.Primary else A.Border)
                else Modifier.background(A.Card).border(BorderStroke(1.dp, A.Border), shape),
            )
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Text(
            label,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = if (filled) Color.White else if (enabled) A.Text else A.Sub,
        )
    }
}

@Composable
private fun Text(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontWeight: FontWeight? = null,
    color: Color,
    lineHeight: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
) = androidx.compose.material3.Text(text, modifier, fontSize = fontSize, fontWeight = fontWeight, color = color, lineHeight = lineHeight)
