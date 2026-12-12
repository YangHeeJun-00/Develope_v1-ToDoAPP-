package com.example.todo.ui.a

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.todo.BuildConfig
import com.example.todo.data.Category
import com.example.todo.ui.Avatar
import com.example.todo.ui.ColorDot
import com.example.todo.ui.FeedbackPage
import com.example.todo.ui.INTRO_HINT
import com.example.todo.ui.NAME_HINT
import com.example.todo.ui.ProfileSheet
import com.example.todo.ui.theme.LookA
import com.example.todo.ui.ColorPicker
import com.example.todo.ui.DeleteCategoryDialog
import com.example.todo.ui.HintField
import com.example.todo.ui.RadioRow
import androidx.compose.foundation.selection.selectableGroup
import com.example.todo.ui.ReleaseNotes
import com.example.todo.ui.TodoViewModel
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.CATEGORY_COLOR_COUNT

/** 화면 모드 고르기: 0 시스템 설정 따르기, 1 밝게, 2 어둡게 */
private val THEME_MODES = listOf("시스템 설정 따르기", "밝게", "어둡게")

/** 설정: 흰 카드 안에 60dp 행들 */
@Composable
fun SettingsA(vm: TodoViewModel, modifier: Modifier = Modifier) {
    // 하위 화면: "category" 카테고리 관리, "feedback" 의견 보내기, "history" 업데이트 히스토리 지도
    var sub by rememberSaveable { mutableStateOf<String?>(null) }
    var profileOpen by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = sub != null) { sub = null }
    when (sub) {
        "category" -> CategoryManageA(vm, modifier, onBack = { sub = null })
        "feedback" -> FeedbackPage(vm, LookA, A.Bg, modifier, onBack = { sub = null })
        "history" -> ReleaseHistoryA(modifier, onBack = { sub = null })
        else -> SettingsMainA(
            vm,
            modifier,
            onManage = { sub = "category" },
            onFeedback = { sub = "feedback" },
            onHistory = { sub = "history" },
            onProfile = { profileOpen = true },
        )
    }
    if (profileOpen) ProfileSheet(vm, LookA) { profileOpen = false }
}

@Composable
private fun SettingsMainA(
    vm: TodoViewModel,
    modifier: Modifier,
    onManage: () -> Unit,
    onFeedback: () -> Unit,
    onHistory: () -> Unit,
    onProfile: () -> Unit,
) {
    val name by vm.settings.profileName.collectAsStateWithLifecycle()
    val intro by vm.settings.profileIntro.collectAsStateWithLifecycle()
    val hideCompleted by vm.settings.hideCompleted.collectAsStateWithLifecycle()
    val sundayFirst by vm.settings.weekStartsSunday.collectAsStateWithLifecycle()
    val doneBottom by vm.settings.completedToBottom.collectAsStateWithLifecycle()
    val scrollOnPick by vm.settings.scrollOnPick.collectAsStateWithLifecycle()
    val showOtherDays by vm.settings.showOtherMonthDays.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val themeMode by vm.settings.themeMode.collectAsStateWithLifecycle()

    Column(
        modifier
            .fillMaxSize()
            .background(A.Bg)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text("설정", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)

        SectionLabel("계정")
        CardA {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp),
            ) {
                Avatar(name, 52.dp, A.Primary, Color.White)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        name.ifBlank { NAME_HINT },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (name.isBlank()) A.Sub else A.Text,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(intro.ifBlank { INTRO_HINT }, fontSize = 14.sp, color = A.Sub)
                }
                Text(
                    "편집",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = A.Primary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(A.LightBlue)
                        .clickable(onClick = onProfile)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
            DividerA()
            RowA {
                Text("로그인", Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Sub)
                Text(
                    "준비 중",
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

        SectionLabel("화면")
        CardA {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
                Text("화면 모드", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                Spacer(Modifier.height(4.dp))
                Column(Modifier.selectableGroup()) {
                    THEME_MODES.forEachIndexed { mode, label ->
                        RadioRow(label, themeMode == mode, A.Primary, A.Text) { vm.settings.setThemeMode(mode) }
                    }
                }
            }
        }

        SectionLabel("할 일")
        CardA {
            RowA(onClick = onManage) {
                Text("카테고리 관리", Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                Text("${categories.size}개", fontSize = 14.sp, color = A.Sub)
                Spacer(Modifier.width(6.dp))
                Text("›", fontSize = 22.sp, color = A.Sub)
            }
            DividerA()
            RowA(onClick = { vm.settings.setHideCompleted(!hideCompleted) }) {
                Text("완료한 할 일 숨기기", Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                Switch(
                    checked = hideCompleted,
                    onCheckedChange = vm.settings::setHideCompleted,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = A.Primary,
                        checkedThumbColor = Color.White,
                        uncheckedTrackColor = A.Divider,
                        uncheckedThumbColor = Color.White,
                        uncheckedBorderColor = Color.Transparent,
                    ),
                )
            }
            DividerA()
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
                Text("완료된 할 일 맨 밑으로 이동", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                Spacer(Modifier.height(4.dp))
                Column(Modifier.selectableGroup()) {
                    RadioRow("사용 (완료하면 목록 맨 아래로)", doneBottom, A.Primary, A.Text) {
                        vm.settings.setCompletedToBottom(true)
                    }
                    RadioRow("사용 안 함 (추가한 순서 그대로)", !doneBottom, A.Primary, A.Text) {
                        vm.settings.setCompletedToBottom(false)
                    }
                }
            }
            DividerA()
            RowA {
                Text("한 주의 시작", Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                WeekPill("월요일", !sundayFirst) { vm.settings.setWeekStartsSunday(false) }
                Spacer(Modifier.width(6.dp))
                WeekPill("일요일", sundayFirst) { vm.settings.setWeekStartsSunday(true) }
            }
            DividerA()
            // 달력 빈칸: 첫 주·마지막 주에 비는 칸에 옆 달 날짜를 보일지
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
                Text("달력 빈칸", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                Spacer(Modifier.height(2.dp))
                Text("달의 첫 주·마지막 주에 비는 칸", fontSize = 13.sp, color = A.Sub)
                Spacer(Modifier.height(4.dp))
                Column(Modifier.selectableGroup()) {
                    RadioRow("지난달 · 다음 달 날짜도 표시 (흐리게)", showOtherDays, A.Primary, A.Text) {
                        vm.settings.setShowOtherMonthDays(true)
                    }
                    RadioRow("이번 달 날짜만 표시", !showOtherDays, A.Primary, A.Text) {
                        vm.settings.setShowOtherMonthDays(false)
                    }
                }
            }
            DividerA()
            RowA(onClick = { vm.settings.setScrollOnPick(!scrollOnPick) }) {
                Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                    Text("날짜를 누르면 할 일로 내려가기", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                    Spacer(Modifier.height(2.dp))
                    Text("달력에서 날짜를 고르면 그날 할 일이 보이게 화면을 내려요", fontSize = 13.sp, color = A.Sub)
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = scrollOnPick,
                    onCheckedChange = vm.settings::setScrollOnPick,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = A.Primary,
                        checkedThumbColor = Color.White,
                        uncheckedTrackColor = A.Divider,
                        uncheckedThumbColor = Color.White,
                        uncheckedBorderColor = Color.Transparent,
                    ),
                )
            }
        }

        SectionLabel("앱 정보")
        CardA {
            RowA(onClick = onFeedback) {
                Text("의견 보내기", Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                Text("›", fontSize = 22.sp, color = A.Sub)
            }
            DividerA()
            RowA {
                Text("버전", Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                Text(BuildConfig.VERSION_NAME, fontSize = 15.sp, color = A.Sub)
            }
            DividerA()
            // 업데이트 내역: 누르면 히스토리 지도가 열려요
            RowA(onClick = onHistory) {
                Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                    Text("업데이트 내역", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "지금 ${ReleaseNotes.first().version} · 버전 ${ReleaseNotes.size}개를 지도처럼 따라가 봐요",
                        fontSize = 13.sp,
                        color = A.Sub,
                    )
                }
                Text("›", fontSize = 22.sp, color = A.Sub)
            }
        }
    }
}

/** 설정 > 카테고리 관리 */
@Composable
private fun CategoryManageA(vm: TodoViewModel, modifier: Modifier, onBack: () -> Unit) {
    val categories by vm.categories.collectAsStateWithLifecycle()
    val counts by vm.categoryCounts.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf("") }
    var colorIndex by rememberSaveable { mutableStateOf(4) }
    var pendingDelete by rememberSaveable { mutableStateOf<Long?>(null) }
    val add = {
        if (name.isNotBlank()) {
            vm.addCategory(name, colorIndex)
            name = ""
            colorIndex = (colorIndex + 1) % CATEGORY_COLOR_COUNT
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(A.Bg)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
            ) { Text("‹", fontSize = 28.sp, color = A.Text) }
            Spacer(Modifier.width(4.dp))
            Text("카테고리 관리", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
        }

        SectionLabel("목록")
        CardA {
            if (categories.isEmpty()) {
                RowA { Text("카테고리가 없어요", color = A.Sub, fontSize = 15.sp) }
            }
            categories.forEachIndexed { i, c ->
                if (i > 0) DividerA()
                val count = counts[c.id] ?: 0
                RowA {
                    ColorDot(A.cat(c.colorIndex).first, 12.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(c.name, Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                    Text("할 일 ${count}개", fontSize = 13.sp, color = A.Sub)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { if (count > 0) pendingDelete = c.id else vm.deleteCategory(c) },
                    ) { Text("✕", color = A.Sub, fontSize = 16.sp) }
                }
            }
        }

        SectionLabel("새 카테고리")
        CardA {
            Column(Modifier.padding(16.dp)) {
                HintField(
                    value = name,
                    onValueChange = { name = it },
                    hint = "카테고리 이름",
                    textColor = A.Text,
                    hintColor = A.Sub,
                    cursorColor = A.Primary,
                    onDone = { add() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(A.Bg)
                        .border(1.5.dp, A.Border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
                Spacer(Modifier.height(14.dp))
                ColorPicker(A.Cat.map { it.first }, colorIndex, A.Text) { colorIndex = it }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { add() },
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = A.Primary,
                        disabledContainerColor = A.Primary.copy(alpha = 0.35f),
                        disabledContentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) { Text("카테고리 추가", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }

    val target: Category? = categories.firstOrNull { it.id == pendingDelete }
    if (target != null) {
        DeleteCategoryDialog(
            category = target,
            count = counts[target.id] ?: 0,
            accent = A.Primary,
            onConfirm = {
                vm.deleteCategory(target)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Spacer(Modifier.height(22.dp))
    Text(
        text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = A.Sub,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

@Composable
private fun CardA(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(A.Card),
        content = content,
    )
}

@Composable
private fun RowA(onClick: (() -> Unit)? = null, content: @Composable RowScope.() -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp),
        content = content,
    )
}

@Composable
private fun DividerA() {
    HorizontalDivider(color = A.Divider, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))
}

@Composable
private fun WeekPill(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = if (selected) Color.White else A.Sub,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) A.Primary else Color.Transparent)
            .border(1.dp, if (selected) A.Primary else A.Border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}
