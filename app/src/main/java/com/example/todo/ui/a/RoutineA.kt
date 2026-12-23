package com.example.todo.ui.a

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.data.Category
import com.example.todo.data.Routine
import com.example.todo.ui.ClockPicker
import com.example.todo.ui.HintField
import com.example.todo.ui.TodoViewModel
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.LookA
import com.example.todo.ui.MonthGrid
import com.example.todo.ui.MonthNav
import com.example.todo.ui.WeekdayHeader
import com.example.todo.ui.koDayShort
import com.example.todo.ui.theme.DangerRed
import com.example.todo.ui.theme.SatBlue
import com.example.todo.ui.theme.SunRed
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 요일 이름 (월=비트0 … 일=비트6) */
private val DAY_NAMES = listOf("월", "화", "수", "목", "금", "토", "일")

/** "매일", "평일", "주말", 아니면 "월 · 수 · 금" */
internal fun routineDaysText(days: Int): String = when (days) {
    Routine.ALL_DAYS -> "매일"
    Routine.WEEKDAYS -> "평일"
    Routine.WEEKEND -> "주말"
    else -> DAY_NAMES.filterIndexed { i, _ -> (days shr i) and 1 == 1 }.joinToString(" · ")
}

/** 홈 머리 맨 위 오른쪽 ☰ : 누르면 루틴 추가 / 루틴 목록 / EPL 경기 추가 */
@Composable
internal fun RoutineMenuButton(
    onAdd: () -> Unit,
    onList: () -> Unit,
    onFootball: (() -> Unit)? = null,
    alert: Boolean = false,
    onArchive: (() -> Unit)? = null,
    archiveCount: Int = 0,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable { open = true }
                .semantics { contentDescription = if (alert) "메뉴: 루틴, 보관함, 곧 끝나는 루틴이 있어요" else "메뉴: 루틴, 보관함" },
        ) {
            Canvas(Modifier.size(20.dp)) {
                val sw = 2.2.dp.toPx()
                listOf(0.25f, 0.5f, 0.75f).forEach { f ->
                    drawLine(Color.White, Offset(size.width * 0.1f, size.height * f), Offset(size.width * 0.9f, size.height * f), sw, StrokeCap.Round)
                }
            }
            // 곧 끝나는 루틴이 있으면 오른쪽 위에 작은 주황 점
            if (alert) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 5.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(RoutineSoon),
                )
            }
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = A.Card,
        ) {
            DropdownMenuItem(
                leadingIcon = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(A.LightBlue),
                    ) { Text("🔁", fontSize = 15.sp) }
                },
                text = {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Text("루틴 추가", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
                        Text("정한 요일마다 할 일이 생겨요", fontSize = 12.sp, color = A.Sub)
                    }
                },
                onClick = {
                    open = false
                    onAdd()
                },
            )
            DropdownMenuItem(
                leadingIcon = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(A.LightBlue),
                    ) { Text("📋", fontSize = 15.sp) }
                },
                text = {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Text("루틴 목록", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
                        Text(if (alert) "곧 끝나는 루틴이 있어요" else "만든 루틴을 보고 지워요", fontSize = 12.sp, color = if (alert) RoutineSoon else A.Sub)
                    }
                },
                onClick = {
                    open = false
                    onList()
                },
            )
            // 0.5.24 보관함: 날짜 없이 카테고리별로 모아 둔 할 일
            if (onArchive != null) {
                DropdownMenuItem(
                    leadingIcon = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(32.dp).clip(CircleShape).background(A.LightBlue),
                        ) { Text("📦", fontSize = 15.sp) }
                    },
                    text = {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            Text(
                                if (archiveCount > 0) "보관함 ($archiveCount)" else "보관함",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = A.Text,
                            )
                            Text("날짜 없이 모아 둔 할 일", fontSize = 12.sp, color = A.Sub)
                        }
                    },
                    onClick = {
                        open = false
                        onArchive()
                    },
                )
            }
            // 실험실에서 켰을 때만 (설정 > 실험실 > EPL 경기 기록)
            if (onFootball != null) {
                DropdownMenuItem(
                    leadingIcon = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(32.dp).clip(CircleShape).background(A.LightBlue),
                        ) { Text("⚽", fontSize = 15.sp) }
                    },
                    text = {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            Text("EPL 경기 불러오기", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
                            Text("응원팀 이번 시즌 경기를 할 일로 넣어요", fontSize = 12.sp, color = A.Sub)
                        }
                    },
                    onClick = {
                        open = false
                        onFootball()
                    },
                )
            }
        }
    }
}

/** 루틴 추가 시트: 이름, 반복 요일, 카테고리, 시각(선택), 기간(최대 3개월) */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun RoutineAddSheet(
    categories: List<Category>,
    sundayFirst: Boolean,
    onAdd: (title: String, categoryId: Long?, days: Int, alarmMinute: Int?, start: LocalDate, end: LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var title by rememberSaveable { mutableStateOf("") }
    var days by rememberSaveable { mutableIntStateOf(Routine.ALL_DAYS) }
    var categoryId by rememberSaveable { mutableStateOf(categories.firstOrNull()?.id) }
    var useTime by rememberSaveable { mutableStateOf(false) }
    var minute by rememberSaveable { mutableIntStateOf(9 * 60) }
    val today = remember { LocalDate.now() }
    var startDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var endDay by rememberSaveable { mutableLongStateOf(today.plusMonths(1).minusDays(1).toEpochDay()) }
    val start = LocalDate.ofEpochDay(startDay)
    val end = LocalDate.ofEpochDay(endDay)
    /** 지금 열린 날짜 고르기 창: "start" / "end" / null */
    var picking by rememberSaveable { mutableStateOf<String?>(null) }
    var tooLong by rememberSaveable { mutableStateOf(false) }
    val count = remember(startDay, endDay, days) {
        generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }
            .count { (days shr (it.dayOfWeek.value - 1)) and 1 == 1 }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(200)
        runCatching { focus.requestFocus() }
    }
    val ok = title.isNotBlank() && days != 0 && count > 0
    val close = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }
    val submit = {
        if (ok) {
            onAdd(title, categoryId, days, if (useTime) minute else null, start, end)
            close()
        }
    }
    /** 끝나는 날 정하기: 3개월을 넘으면 알림창을 띄우고 그대로 둬요 */
    val setEnd = { d: LocalDate ->
        when {
            d.isAfter(Routine.maxEnd(start)) -> tooLong = true
            d.isBefore(start) -> endDay = startDay
            else -> endDay = d.toEpochDay()
        }
        Unit
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
                .navigationBarsPadding(),
        ) {
            Text("루틴 추가", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
            Spacer(Modifier.height(16.dp))
            HintField(
                value = title,
                onValueChange = { title = it },
                hint = "어떤 일을 반복할까요?",
                textColor = A.Text,
                hintColor = A.Sub,
                cursorColor = A.Primary,
                focusRequester = focus,
                onDone = { submit() },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(A.Bg)
                    .border(2.dp, A.Primary, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 15.dp),
            )

            Spacer(Modifier.height(18.dp))
            Label("반복")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("매일" to Routine.ALL_DAYS, "평일" to Routine.WEEKDAYS, "주말" to Routine.WEEKEND).forEach { (label, v) ->
                    Chip(label, days == v) { days = v }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DAY_NAMES.forEachIndexed { i, name ->
                    val on = (days shr i) and 1 == 1
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (on) A.Primary else A.Bg)
                            .clickable { days = days xor (1 shl i) },
                    ) {
                        Text(name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else A.Sub)
                    }
                }
            }

            if (categories.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Label("카테고리")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.forEach { c ->
                        val (fg, bg) = A.cat(c.colorIndex)
                        val sel = c.id == categoryId
                        Text(
                            c.name,
                            color = if (sel) Color.White else fg,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) fg else bg)
                                .clickable { categoryId = if (sel) null else c.id }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Label("시각 (알람)")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip("시간 없음", !useTime) { useTime = false }
                Chip("시각 정하기", useTime) { useTime = true }
            }
            if (useTime) {
                Spacer(Modifier.height(10.dp))
                ClockPicker(minute, LookA) { minute = it }
            }

            Spacer(Modifier.height(18.dp))
            Label("기간 (최대 3개월)")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateBox(start, Modifier.weight(1f)) { picking = "start" }
                Text("~", fontSize = 15.sp, color = A.Sub)
                DateBox(end, Modifier.weight(1f)) { picking = "end" }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("1주" to start.plusWeeks(1), "한 달" to start.plusMonths(1), "3개월" to Routine.maxEnd(start).plusDays(1)).forEach { (label, to) ->
                    val e = to.minusDays(1)
                    Chip(label, endDay == e.toEpochDay()) { endDay = e.toEpochDay() }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                if (count > 0) "이 기간의 할 일 ${count}개를 지금 한 번에 만들어요" else "이 기간에는 고른 요일이 없어요",
                fontSize = 12.sp,
                color = A.Sub,
            )

            Spacer(Modifier.height(22.dp))
            Button(
                onClick = { submit() },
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
            ) { Text("루틴 추가", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
    }

    picking?.let { which ->
        RoutineDatePicker(
            initial = if (which == "start") start else end,
            start = if (which == "end") start else null,
            sundayFirst = sundayFirst,
            onPick = { d ->
                picking = null
                if (which == "start") {
                    // 시작을 옮기면 같은 길이로 따라가요 (3개월은 넘지 않게)
                    val len = endDay - startDay
                    startDay = d.toEpochDay()
                    endDay = minOf(startDay + len, Routine.maxEnd(d).toEpochDay())
                } else {
                    setEnd(d)
                }
            },
            onDismiss = { picking = null },
        )
    }
    if (tooLong) {
        AlertDialog(
            onDismissRequest = { tooLong = false },
            title = { Text("기간은 최대 3개월이에요") },
            text = { Text("${start.short()}에 시작하면 ${Routine.maxEnd(start).short()}까지 정할 수 있어요.") },
            confirmButton = { TextButton(onClick = { tooLong = false }) { Text("확인", color = A.Primary) } },
            containerColor = A.Card,
        )
    }
}

private fun LocalDate.short(): String = "${monthValue}월 ${dayOfMonth}일 (${koDayShort()})"

/** 기간 칸의 날짜 상자 (누르면 날짜 고르기) */
@Composable
private fun DateBox(date: LocalDate, modifier: Modifier, onClick: () -> Unit) {
    Text(
        date.short(),
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = A.Text,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(A.Bg)
            .border(1.dp, A.Border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    )
}

/** 날짜 고르기 창. 끝나는 날을 고를 때는 시작일~3개월이 진하게, 그 밖은 흐리게 보여요 */
@Composable
private fun RoutineDatePicker(
    initial: LocalDate,
    start: LocalDate?,
    sundayFirst: Boolean,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    var month by remember { mutableStateOf(YearMonth.from(initial)) }
    val today = remember { LocalDate.now() }
    val look = LookA
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소", color = A.Sub) } },
        containerColor = A.Card,
        text = {
            Column {
                MonthNav(month, look, onPrev = { month = month.minusMonths(1) }, onNext = { month = month.plusMonths(1) })
                Spacer(Modifier.height(4.dp))
                WeekdayHeader(sundayFirst, look)
                MonthGrid(month, sundayFirst) { date, inMonth ->
                    val sel = date == initial
                    val inRange = start == null || (!date.isBefore(start) && !date.isAfter(Routine.maxEnd(start)))
                    val base = when (date.dayOfWeek) {
                        DayOfWeek.SATURDAY -> SatBlue
                        DayOfWeek.SUNDAY -> SunRed
                        else -> look.text
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (sel) look.primary else if (date == today) look.todaySoft else Color.Transparent)
                            .clickable { onPick(date) },
                    ) {
                        Text(
                            "${date.dayOfMonth}",
                            fontSize = 14.sp,
                            fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.Medium,
                            color = (if (sel) Color.White else base)
                                .let { if (inMonth && inRange) it else it.copy(alpha = 0.3f) },
                        )
                    }
                }
            }
        },
    )
}

/** 곧 끝나는 루틴 표시 색 (주황) */
private val RoutineSoon = Color(0xFFF08A24)

/** 루틴 목록 시트: 만든 루틴, 끝나는 날, +3개월 / 다시 시작, 지우기 (지난 할 일·끝낸 할 일은 남아요) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RoutineListSheet(
    vm: TodoViewModel,
    categories: List<Category>,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    val routines by vm.routines.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    /** 지우기 확인 창: 지울 루틴과 같이 지워질 할 일 수 */
    var confirm by remember { mutableStateOf<Pair<Routine, Int>?>(null) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
                .navigationBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("루틴 목록", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = A.Text, modifier = Modifier.weight(1f))
                Text(
                    "+ 추가",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = A.Primary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(A.LightBlue)
                        .clickable(onClick = onAdd)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text("루틴을 지우면 오늘을 포함해 앞으로 남은 안 끝낸 할 일도 같이 지워져요. 지난 할 일과 끝낸 할 일은 남아요", fontSize = 12.sp, color = A.Sub)
            Spacer(Modifier.height(12.dp))
            if (routines.isEmpty()) {
                Text("아직 루틴이 없어요", fontSize = 15.sp, color = A.Sub, modifier = Modifier.padding(vertical = 16.dp))
            }
            val today = remember { LocalDate.now() }
            routines.forEachIndexed { i, r ->
                if (i > 0) HorizontalDivider(color = A.Divider)
                val (fg, _) = A.cat(categories.firstOrNull { it.id == r.categoryId }?.colorIndex)
                val ended = r.endedBy(today)
                val soon = r.endingSoon(today)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).alpha(if (ended) 0.55f else 1f),
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(fg))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        Text(r.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val time = r.alarmMinute?.let { " · %02d:%02d".format(it / 60, it % 60) }.orEmpty()
                        Text(routineDaysText(r.days) + time, fontSize = 13.sp, color = A.Sub)
                        // 끝나는 날: "3월 20일까지" / 7일 안쪽이면 주황 "5일 남음" / 지났으면 "끝남"
                        val end = LocalDate.ofEpochDay(r.endDay)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (ended) "${end.monthValue}월 ${end.dayOfMonth}일에 끝남" else "${end.monthValue}월 ${end.dayOfMonth}일까지",
                                fontSize = 13.sp,
                                color = A.Sub,
                            )
                            if (soon) {
                                val left = r.daysLeft(today)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (left == 0L) "오늘 끝남" else "${left}일 남음",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = RoutineSoon,
                                )
                            }
                        }
                    }
                    if (soon || ended) {
                        Text(
                            if (ended) "다시 시작" else "+3개월",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ended) A.Primary else RoutineSoon,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (ended) A.LightBlue else RoutineSoon.copy(alpha = 0.14f))
                                .clickable { if (ended) vm.restartRoutine(r) else vm.extendRoutine(r) }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .semantics { contentDescription = if (ended) "${r.title} 루틴 오늘부터 3개월 다시 시작" else "${r.title} 루틴 3개월 늘리기" },
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { scope.launch { confirm = r to vm.routineOpenCount(r) } }
                            .semantics { contentDescription = "${r.title} 루틴 지우기" },
                    ) { Text("✕", color = A.Sub, fontSize = 16.sp) }
                }
            }
        }
    }

    confirm?.let { (r, n) ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("'${r.title}' 루틴을 지울까요?") },
            text = {
                Text(
                    if (n > 0) "오늘을 포함해 앞으로 남은 안 끝낸 할 일 ${n}개도 같이 지워져요.\n지난 할 일과 끝낸 할 일은 남아요."
                    else "앞으로 남은 할 일은 없어요. 지난 할 일과 끝낸 할 일은 남아요.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteRoutine(r)
                    confirm = null
                }) { Text("지우기", color = DangerRed) }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("취소", color = A.Sub) } },
            containerColor = A.Card,
        )
    }
}

@Composable
private fun Label(text: String) {
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = A.Sub)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    Text(
        label,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = if (on) Color.White else A.Text,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (on) A.Primary else A.Bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}
