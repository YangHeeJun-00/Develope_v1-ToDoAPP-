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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.todo.ui.ColorPickerSheet
import com.example.todo.ui.DeleteCategoryDialog
import com.example.todo.ui.HintField
import com.example.todo.ui.RadioRow
import androidx.compose.foundation.selection.selectableGroup
import com.example.todo.ui.ReleaseNotes
import com.example.todo.ui.LabFeatures
import com.example.todo.ui.LabFeature
import com.example.todo.ui.TodoViewModel
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.CATEGORY_COLOR_COUNT
import com.example.todo.ui.theme.DangerRed
import com.example.todo.ui.theme.catColorCode
import kotlinx.coroutines.launch
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.content.ContextCompat
import com.example.todo.data.Reminder
import com.example.todo.data.Backup
import android.net.Uri
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import java.time.LocalDate
import com.example.todo.data.Reminders
import com.example.todo.ui.ClockPicker

/** 화면 모드 고르기: 0 시스템 설정 따르기, 1 밝게, 2 어둡게 */
private val THEME_MODES = listOf("시스템 설정 따르기", "밝게", "어둡게")

/** 설정: 흰 카드 안에 60dp 행들 */
@Composable
fun SettingsA(vm: TodoViewModel, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null) {
    // 하위 화면: "category" 카테고리 관리, "feedback" 의견 보내기, "history" 업데이트 히스토리 지도
    var sub by rememberSaveable { mutableStateOf<String?>(null) }
    var profileOpen by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = sub != null) { sub = null }
    when (sub) {
        "category" -> CategoryManageA(vm, modifier, onBack = { sub = null })
        "feedback" -> FeedbackPage(vm, LookA, A.Bg, modifier, onBack = { sub = null })
        "history" -> ReleaseHistoryA(modifier, onBack = { sub = null })
        "reminder" -> ReminderA(vm, modifier, onBack = { sub = null })
        "lab" -> LabA(vm, modifier, onBack = { sub = null })
        else -> SettingsMainA(
            vm,
            modifier,
            onManage = { sub = "category" },
            onFeedback = { sub = "feedback" },
            onHistory = { sub = "history" },
            onReminder = { sub = "reminder" },
            onLab = { sub = "lab" },
            onProfile = { profileOpen = true },
            onBack = onBack,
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
    onReminder: () -> Unit,
    onLab: () -> Unit,
    onProfile: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val reminders by vm.settings.reminders.collectAsStateWithLifecycle()
    val calendarShowsTodos by vm.settings.calendarShowsTodos.collectAsStateWithLifecycle()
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack),
                ) { Text("‹", fontSize = 28.sp, color = A.Text) }
                Spacer(Modifier.width(4.dp))
            }
            Text("설정", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
        }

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
            DividerA()
            BackupRowsA()
        }

        SectionLabel("알림")
        CardA {
            // 리마인더: 정한 시각마다 매일 남은 할 일을 알려 줘요 (개수 제한 없음)
            RowA(onClick = onReminder) {
                Text("리마인더", Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                val on = reminders.count { it.enabled }
                Text(if (reminders.isEmpty()) "꺼짐" else "${on}개 켜짐", fontSize = 14.sp, color = A.Sub)
                Spacer(Modifier.width(6.dp))
                Text("›", fontSize = 22.sp, color = A.Sub)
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
            DividerA()
            // 캘린더를 홈 할 일과 같이 쓸지, 캘린더 전용 일정으로 따로 쓸지
            RowA(onClick = { vm.settings.setCalendarShowsTodos(!calendarShowsTodos) }) {
                Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                    Text("캘린더에 할 일 목록 보여 주기", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (calendarShowsTodos) {
                            "켜짐: 캘린더에 홈의 할 일이 그대로 보여요"
                        } else {
                            "꺼짐: 캘린더는 할 일과 따로, 캘린더에서 추가한 일정만 보여요"
                        },
                        fontSize = 13.sp,
                        color = A.Sub,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = calendarShowsTodos,
                    onCheckedChange = vm.settings::setCalendarShowsTodos,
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

        // 실험실: 아직 다듬는 중인 기능을 켜고 꺼요 (버전은 T.0.0.1부터 따로)
        SectionLabel("실험실")
        val footballOn by vm.football.enabled.collectAsStateWithLifecycle()
        CardA {
            RowA(onClick = onLab) {
                Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                    Text("🧪 실험실", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                    Spacer(Modifier.height(2.dp))
                    val on = LabFeatures.count { it.key == "football" && footballOn }
                    Text(
                        "실험 기능 ${LabFeatures.size}개 · 켜 둔 기능 ${on}개",
                        fontSize = 13.sp,
                        color = A.Sub,
                    )
                }
                Text("›", fontSize = 22.sp, color = A.Sub)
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

/**
 * 백업하기 / 백업에서 복원하기: 할 일·카테고리·여행·일기·지도·설정·사진을 zip 파일 하나로.
 * 앱을 지웠다 다시 깔거나 폰을 바꿀 때 이 파일로 되살려요.
 */
@Composable
private fun BackupRowsA() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }
    val toast = { msg: String -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            runCatching { Backup.export(context, uri) }
                .onSuccess { n -> toast("백업했어요" + if (n > 0) " (사진 ${n}장 포함)" else "") }
                .onFailure { toast("백업하지 못했어요: ${it.message}") }
            busy = false
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingRestore = uri
    }
    RowA(onClick = { if (!busy) create.launch("할일백업-${LocalDate.now()}.zip") }) {
        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text("백업하기", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
            Spacer(Modifier.height(2.dp))
            Text("할 일·기록·설정·사진을 파일 하나로 저장해요", fontSize = 13.sp, color = A.Sub)
        }
        Text(if (busy) "…" else "›", fontSize = 22.sp, color = A.Sub)
    }
    DividerA()
    RowA(onClick = { if (!busy) open.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }) {
        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text("백업에서 복원하기", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
            Spacer(Modifier.height(2.dp))
            Text("백업 파일을 골라 그때 데이터로 되돌려요", fontSize = 13.sp, color = A.Sub)
        }
        Text("›", fontSize = 22.sp, color = A.Sub)
    }
    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("백업으로 바꿀까요?", color = A.Text) },
            text = { Text("지금 앱에 있는 할 일과 기록은 백업 파일 내용으로 바뀌어요. 복원이 끝나면 앱이 다시 열려요.", color = A.Sub) },
            confirmButton = {
                TextButton(onClick = {
                    pendingRestore = null
                    busy = true
                    scope.launch {
                        runCatching { Backup.restore(context, uri) }
                            .onSuccess { Backup.restartApp(context) }
                            .onFailure {
                                toast("복원하지 못했어요: ${it.message}")
                                busy = false
                            }
                    }
                }) { Text("복원", color = DangerRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text("취소", color = A.Primary, fontWeight = FontWeight.Bold) }
            },
            containerColor = A.Card,
        )
    }
}

/** 설정 > 리마인더: 매일 알림 받을 시각 목록 (추가·수정·켜고 끄기·삭제, 개수 제한 없음) */
@Composable
private fun ReminderA(vm: TodoViewModel, modifier: Modifier, onBack: () -> Unit) {
    val context = LocalContext.current
    val reminders by vm.settings.reminders.collectAsStateWithLifecycle()
    // 시각 고르기 시트: null 닫힘, -1 새로 추가, 0 이상 그 시각 고치기
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun save(list: List<Reminder>) {
        if (list.any { it.enabled } &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        Reminders.update(context, list)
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
            Text("리마인더", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "정한 시각마다 매일 오늘 남은 할 일을 알림으로 보내 드려요. 시각은 몇 개든 추가할 수 있어요.",
            fontSize = 13.sp,
            color = A.Sub,
            modifier = Modifier.padding(start = 4.dp),
        )

        SectionLabel("알림 시각")
        CardA {
            if (reminders.isEmpty()) {
                RowA { Text("아직 리마인더가 없어요", color = A.Sub, fontSize = 15.sp) }
            }
            reminders.forEachIndexed { i, r ->
                if (i > 0) DividerA()
                // 줄을 누르면 시각 고치기
                RowA(onClick = { editing = r.minute }) {
                    Text(
                        reminderTimeText(r.minute),
                        Modifier.weight(1f),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (r.enabled) A.Text else A.Sub,
                    )
                    Switch(
                        checked = r.enabled,
                        onCheckedChange = { on -> save(reminders.map { if (it.minute == r.minute) it.copy(enabled = on) else it }) },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = A.Primary,
                            checkedThumbColor = Color.White,
                            uncheckedTrackColor = A.Divider,
                            uncheckedThumbColor = Color.White,
                            uncheckedBorderColor = Color.Transparent,
                        ),
                    )
                    Spacer(Modifier.width(4.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { save(reminders.filter { it.minute != r.minute }) }
                            .semantics { contentDescription = "${reminderTimeText(r.minute)} 리마인더 지우기" },
                    ) { Text("✕", color = A.Sub, fontSize = 16.sp) }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = { editing = -1 },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = A.Primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) { Text("+ 리마인더 추가", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
    }

    editing?.let { target ->
        ReminderTimeSheet(
            initialMinute = if (target >= 0) target else null,
            taken = reminders.map { it.minute }.filter { it != target }.toSet(),
            onDismiss = { editing = null },
            onSave = { minute ->
                val rest = reminders.filter { it.minute != target && it.minute != minute }
                val enabled = reminders.firstOrNull { it.minute == target }?.enabled ?: true
                save(rest + Reminder(minute, enabled))
                editing = null
            },
        )
    }
}

/** 540 → "오전 9:00" */
private fun reminderTimeText(minute: Int): String {
    val h = minute / 60
    val m = minute % 60
    val ampm = if (h < 12) "오전" else "오후"
    val h12 = if (h % 12 == 0) 12 else h % 12
    return "%s %d:%02d".format(ampm, h12, m)
}

/** 리마인더 시각 고르기 시트 (할 일 알람과 같은 둥근 시계) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeSheet(
    initialMinute: Int?,
    taken: Set<Int>,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var minute by rememberSaveable { mutableIntStateOf(initialMinute ?: 9 * 60) }
    val dup = minute in taken
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            Modifier
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
                .navigationBarsPadding(),
        ) {
            Text(
                if (initialMinute == null) "리마인더 추가" else "리마인더 시각 바꾸기",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = A.Text,
            )
            Spacer(Modifier.height(16.dp))
            ClockPicker(initialMinute, LookA) { minute = it }
            Spacer(Modifier.height(12.dp))
            if (dup) {
                Text("이미 있는 시각이에요", fontSize = 13.sp, color = DangerRed, modifier = Modifier.padding(start = 4.dp))
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = { onSave(minute) },
                enabled = !dup,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = A.Primary,
                    disabledContainerColor = A.Primary.copy(alpha = 0.35f),
                    disabledContentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) { Text("저장", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

/** 설정 > 카테고리 관리 */
@Composable
private fun CategoryManageA(vm: TodoViewModel, modifier: Modifier, onBack: () -> Unit) {
    val categories by vm.categories.collectAsStateWithLifecycle()
    val counts by vm.categoryCounts.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf("") }
    // 새 카테고리 색: 0~6 정해 둔 색, 음수는 색상 선택에서 고른 색 0xFFRRGGBB
    var colorCode by rememberSaveable { mutableIntStateOf(4) }
    var newPicking by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val add = {
        if (name.isNotBlank()) {
            vm.addCategory(name, colorCode)
            name = ""
            // 정해 둔 색이었으면 다음 색으로, 직접 고른 색이면 그대로
            if (colorCode >= 0) colorCode = (colorCode + 1) % CATEGORY_COLOR_COUNT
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
                // 줄을 누르면 이름·색 고치기 (0.5.3)
                RowA(onClick = { editingId = c.id }) {
                    ColorDot(A.catSwatch(c.colorIndex), 12.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        c.name,
                        Modifier.weight(1f),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = A.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text("할 일 ${count}개", fontSize = 13.sp, color = A.Sub)
                    Spacer(Modifier.width(6.dp))
                    Text("›", fontSize = 20.sp, color = A.Sub)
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
                ColorRowA(A.catSwatch(colorCode)) { newPicking = true }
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

    if (newPicking) {
        val startRgb = A.catRgb(colorCode)
        ColorPickerSheet(
            initialRgb = startRgb,
            onDismiss = { newPicking = false },
            onPick = { rgb ->
                if (rgb != startRgb) colorCode = catColorCode(rgb)
                newPicking = false
            },
        )
    }

    val editing: Category? = categories.firstOrNull { it.id == editingId }
    if (editing != null) {
        CategoryEditSheet(
            category = editing,
            categories = categories,
            onDismiss = { editingId = null },
            onSave = { newName, code -> vm.updateCategory(editing, newName, code) },
        )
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

/** 색상 칸: "색상  ●  ›", 누르면 색상 선택이 열려요 */
@Composable
private fun ColorRowA(color: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(A.Bg)
            .border(1.5.dp, A.Border, shape)
            .clickable(onClickLabel = "색상 바꾸기", role = Role.Button, onClick = onClick)
            .padding(start = 16.dp, end = 12.dp),
    ) {
        Text("색상", Modifier.weight(1f), fontSize = 16.sp, color = A.Text)
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, Color.Black.copy(alpha = 0.10f), CircleShape),
        )
        Spacer(Modifier.width(8.dp))
        Text("›", fontSize = 22.sp, color = A.Sub)
    }
}

/**
 * 카테고리 수정 (0.5.3): 이름 칸 + 색상 칸 + 저장.
 * 할 일은 카테고리 id로 이어져 있어서 이름을 바꿔도 그대로 따라가요.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryEditSheet(
    category: Category,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var name by rememberSaveable(category.id) { mutableStateOf(category.name) }
    var code by rememberSaveable(category.id) { mutableIntStateOf(category.colorIndex) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val trimmed = name.trim()
    val dup = categories.any { it.id != category.id && it.name == trimmed }
    val ok = trimmed.isNotEmpty() && !dup
    val save = {
        if (ok) {
            onSave(trimmed, code)
            scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            Modifier
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
                .navigationBarsPadding(),
        ) {
            Text("카테고리 수정", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
            Spacer(Modifier.height(16.dp))
            Text("이름", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = A.Sub)
            Spacer(Modifier.height(6.dp))
            HintField(
                value = name,
                onValueChange = { name = it.replace("\n", " ").take(20) },
                hint = "카테고리 이름",
                textColor = A.Text,
                hintColor = A.Sub,
                cursorColor = A.Primary,
                onDone = { save() },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(A.Bg)
                    .border(2.dp, A.Primary, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            )
            if (dup) {
                Spacer(Modifier.height(6.dp))
                Text("같은 이름의 카테고리가 이미 있어요", fontSize = 13.sp, color = DangerRed, modifier = Modifier.padding(start = 4.dp))
            }
            Spacer(Modifier.height(14.dp))
            ColorRowA(A.catSwatch(code)) { picking = true }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
                Text("미리 보기", fontSize = 13.sp, color = A.Sub)
                Spacer(Modifier.width(8.dp))
                val (fg, bg) = A.cat(code)
                Text(
                    trimmed.ifEmpty { "이름" },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(bg)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { save() },
                enabled = ok,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = A.Primary,
                    disabledContainerColor = A.Primary.copy(alpha = 0.35f),
                    disabledContentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) { Text("저장", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
    }

    if (picking) {
        val startRgb = A.catRgb(code)
        ColorPickerSheet(
            initialRgb = startRgb,
            onDismiss = { picking = false },
            onPick = { rgb ->
                if (rgb != startRgb) code = catColorCode(rgb)
                picking = false
            },
        )
    }
}

/**
 * 설정 > 실험실: 기능마다 켜기/끄기, 실험실 버전(T.0.0.1부터), 바뀐 내용.
 * 꺼도 그동안 남긴 기록은 지우지 않아요.
 */
@Composable
private fun LabA(vm: TodoViewModel, modifier: Modifier, onBack: () -> Unit) {
    val footballOn by vm.football.enabled.collectAsStateWithLifecycle()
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
            Text("실험실", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "아직 다듬는 중인 기능이에요. 켜면 바로 쓸 수 있고, 꺼도 남긴 기록은 지워지지 않아요.",
            fontSize = 14.sp,
            color = A.Sub,
            modifier = Modifier.padding(start = 4.dp),
        )
        LabFeatures.forEach { f ->
            val on = when (f.key) {
                "football" -> footballOn
                else -> false
            }
            val setOn: (Boolean) -> Unit = when (f.key) {
                "football" -> vm.football::setEnabled
                else -> { _ -> }
            }
            SectionLabel("${f.emoji} ${f.name}")
            CardA {
                RowA {
                    Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(f.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                f.version,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = A.Primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(A.LightBlue)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(f.summary, fontSize = 13.sp, color = A.Sub)
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = on,
                        onCheckedChange = setOn,
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = A.Primary,
                            checkedThumbColor = Color.White,
                            uncheckedTrackColor = A.Divider,
                            uncheckedThumbColor = Color.White,
                            uncheckedBorderColor = Color.Transparent,
                        ),
                    )
                }
                f.notes.forEach { n ->
                    DividerA()
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("${n.version} · ${n.title}", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
                        n.note.lines().filter { it.isNotBlank() }.forEach { line ->
                            Text("· $line", fontSize = 13.sp, lineHeight = 19.sp, color = A.Memo, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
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
