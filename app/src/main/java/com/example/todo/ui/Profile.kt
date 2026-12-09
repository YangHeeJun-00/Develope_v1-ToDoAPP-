package com.example.todo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todo.ui.theme.Look
import kotlinx.coroutines.launch
import com.example.todo.ui.theme.A

const val NAME_HINT = "이름을 적어 주세요"
const val INTRO_HINT = "한 줄 소개를 적어 주세요"
private const val NAME_MAX = 20
private const val INTRO_MAX = 40

/** 동그란 프로필: 이름 첫 글자 (이름이 없으면 사람 모양 대신 "?") */
@Composable
fun Avatar(name: String, size: Dp, bg: Color, fg: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
    ) {
        Text(
            name.trim().take(1).ifEmpty { "?" },
            color = fg,
            fontSize = (size.value * 0.45f).sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

/** 프로필 편집 시트: 이름(20자) · 한 줄 소개(40자) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(vm: TodoViewModel, look: Look, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf(vm.settings.profileName.value) }
    var intro by rememberSaveable { mutableStateOf(vm.settings.profileIntro.value) }
    val field = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(look.fieldBg)
        .padding(horizontal = 16.dp, vertical = 14.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = look.sheetCorner.dp, topEnd = look.sheetCorner.dp),
    ) {
        Column(
            Modifier
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
                .navigationBarsPadding(),
        ) {
            Text("프로필", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = look.text)
            Spacer(Modifier.height(4.dp))
            Text("로그인 기능이 생기기 전까지는 이 폰에만 저장돼요.", fontSize = 13.sp, color = look.sub)
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Avatar(name, 64.dp, look.primary, Color.White)
            }
            Spacer(Modifier.height(16.dp))
            Text("이름 (${name.length}/$NAME_MAX)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = look.sub)
            Spacer(Modifier.height(6.dp))
            HintField(name, { name = it.take(NAME_MAX) }, NAME_HINT, look.text, look.sub, look.primary, field)
            Spacer(Modifier.height(14.dp))
            Text("한 줄 소개 (${intro.length}/$INTRO_MAX)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = look.sub)
            Spacer(Modifier.height(6.dp))
            HintField(intro, { intro = it.replace("\n", " ").take(INTRO_MAX) }, INTRO_HINT, look.text, look.sub, look.primary, field)
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    vm.settings.setProfile(name.trim(), intro.trim())
                    scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                },
                shape = RoundedCornerShape(look.cornerRadius.dp),
                colors = ButtonDefaults.buttonColors(containerColor = look.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) { Text("저장", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
    }
}
