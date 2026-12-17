package com.example.todo.ui.a

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.data.Account
import com.example.todo.ui.AppIcons
import com.example.todo.ui.Avatar
import com.example.todo.ui.INTRO_HINT
import com.example.todo.ui.NAME_HINT
import com.example.todo.ui.ProfileSheet
import com.example.todo.ui.StatsScreen
import com.example.todo.ui.TodoViewModel
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.LookA
import java.time.LocalDate

/**
 * 내 정보 (아래 메뉴의 사람 모양): 위에 프로필·로그인 상태, 그 아래 통계로 들어가는 줄.
 * 오른쪽 위 톱니바퀴를 누르면 설정으로 들어가요.
 */
@Composable
fun MeA(vm: TodoViewModel, modifier: Modifier = Modifier, onOpenDay: (LocalDate) -> Unit) {
    // 하위 화면: "stats" 통계, "settings" 설정
    var sub by rememberSaveable { mutableStateOf<String?>(null) }
    var profileOpen by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = sub != null) { sub = null }
    when (sub) {
        "stats" -> Column(modifier.fillMaxSize().background(A.Bg)) {
            // 통계 화면 위에 ‹ 돌아가기
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 12.dp, top = 8.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { sub = null },
                ) { Text("‹", fontSize = 28.sp, color = A.Text) }
                Text("내 정보", fontSize = 15.sp, color = A.Sub)
            }
            // 위 줄이 상태 표시줄 자리를 이미 띄웠으니 통계 화면은 다시 띄우지 않게
            StatsScreen(vm, Modifier.weight(1f).consumeWindowInsets(WindowInsets.statusBars), onOpenDay)
        }
        "settings" -> SettingsA(vm, modifier, onBack = { sub = null })
        "login" -> LoginA(modifier, onBack = { sub = null })
        else -> MeMain(
            vm,
            modifier,
            onSettings = { sub = "settings" },
            onStats = { sub = "stats" },
            onProfile = { profileOpen = true },
            onLogin = { sub = "login" },
        )
    }
    if (profileOpen) ProfileSheet(vm, LookA) { profileOpen = false }
}

@Composable
private fun MeMain(
    vm: TodoViewModel,
    modifier: Modifier,
    onSettings: () -> Unit,
    onStats: () -> Unit,
    onProfile: () -> Unit,
    onLogin: () -> Unit,
) {
    val user by Account.user.collectAsStateWithLifecycle()
    val name by vm.settings.profileName.collectAsStateWithLifecycle()
    val intro by vm.settings.profileIntro.collectAsStateWithLifecycle()
    Column(
        modifier
            .fillMaxSize()
            .background(A.Bg)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        // 제목 + 오른쪽 위 톱니바퀴 (설정)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("내 정보", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = A.Text, modifier = Modifier.weight(1f))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSettings),
            ) {
                Icon(AppIcons.Settings, contentDescription = "설정", tint = A.Text, modifier = Modifier.size(26.dp))
            }
        }

        // 로그인 상태
        Spacer(Modifier.height(18.dp))
        Card {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable(onClick = onProfile)
                    .padding(16.dp),
            ) {
                Avatar(name, 56.dp, A.Primary, Color.White)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        name.ifBlank { NAME_HINT },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (name.isBlank()) A.Sub else A.Text,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(intro.ifBlank { INTRO_HINT }, fontSize = 14.sp, color = A.Sub)
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(A.Divider))
            // 누르면 로그인 화면 (로그인했으면 계정 정보·로그아웃)
            val u = user
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(enabled = Account.available, onClick = onLogin)
                    .padding(horizontal = 16.dp),
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(if (u != null) A.Cat[2].first else A.Sub))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                    Text(
                        if (u != null) "로그인됨" else "로그인 안 됨",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = A.Text,
                    )
                    if (u != null) Text(
                        (if (u.provider == "google") "구글 · " else "이메일 · ") + (u.email ?: ""),
                        fontSize = 13.sp,
                        color = A.Sub,
                    )
                }
                if (Account.available) {
                    Text(if (u != null) "계정" else "로그인", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = A.Primary)
                    Text(" ›", fontSize = 20.sp, color = A.Sub)
                } else Text(
                    "로그인 준비 중",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = A.Sub,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(A.None.second)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        // 통계
        Spacer(Modifier.height(16.dp))
        Card {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clickable(onClick = onStats)
                    .padding(horizontal = 16.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(A.LightBlue),
                ) { Icon(AppIcons.Stats, contentDescription = null, tint = A.Primary, modifier = Modifier.size(20.dp)) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                    Text("통계", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                    Spacer(Modifier.height(2.dp))
                    Text("주·월 달성률, 연속 달성, 카테고리별 기록", fontSize = 13.sp, color = A.Sub)
                }
                Text("›", fontSize = 22.sp, color = A.Sub)
            }
        }
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(A.Card),
    ) { content() }
}
