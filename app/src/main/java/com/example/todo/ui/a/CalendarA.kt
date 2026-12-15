package com.example.todo.ui.a

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.data.Category
import com.example.todo.data.Todo
import com.example.todo.data.alarmText
import com.example.todo.ui.HintField
import com.example.todo.ui.TodoOptionsSheet
import com.example.todo.ui.TodoViewModel
import com.example.todo.ui.koDayFull
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.DangerRed
import com.example.todo.ui.theme.LookA
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** 옆으로 넘길 수 있는 날 수 (가운데가 기준 날짜, 앞뒤로 약 27년) */
private const val PAGE_COUNT = 20_000
private const val CENTER = PAGE_COUNT / 2

/** 한 시간 칸 높이 */
private val HOUR_HEIGHT = 64.dp

/** 시간표에서 할 일 한 칸이 차지하는 시간(분): 이 안에 겹치면 옆으로 나눠 놓아요 */
private const val SLOT_MINUTES = 50

/**
 * 캘린더: 하루를 한 쪽으로 보여 줘요.
 * 옆으로 밀면 전날 / 다음 날, 위아래로 밀면 0시부터 24시까지 시간표.
 * 시각(알람)이 있는 할 일은 그 시각 칸에, 시각이 없는 할 일은 맨 위 "시간 없음"에 모여요.
 * 빈 시간 칸을 누르면 그 시각으로 할 일을 추가하고, 할 일을 누르면 홈과 같은 옵션이 열려요.
 * 넘긴 날짜는 홈의 고른 날짜와 같이 움직여요.
 */
@Composable
fun CalendarA(vm: TodoViewModel, modifier: Modifier = Modifier) {
    val selected by vm.selectedDate.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val dayTodos by vm.dayTodos.collectAsStateWithLifecycle()
    val subtasks by vm.daySubtasks.collectAsStateWithLifecycle()
    val sundayFirst by vm.settings.weekStartsSunday.collectAsStateWithLifecycle()
    // 처음 열 때 고른 날짜를 가운데 쪽으로
    val base = remember { selected }
    fun dateOf(page: Int): LocalDate = base.plusDays((page - CENTER).toLong())
    fun pageOf(date: LocalDate): Int = (CENTER + ChronoUnit.DAYS.between(base, date)).toInt().coerceIn(0, PAGE_COUNT - 1)
    val pager = rememberPagerState(initialPage = CENTER) { PAGE_COUNT }
    val scope = rememberCoroutineScope()
    val today = LocalDate.now()

    // 넘긴 날을 고른 날짜로 (홈과 같이)
    LaunchedEffect(pager.settledPage) {
        val d = dateOf(pager.settledPage)
        if (d != vm.selectedDate.value) vm.selectDate(d)
    }
    // 다른 곳에서 날짜가 바뀌면 그 쪽으로
    LaunchedEffect(selected) {
        val p = pageOf(selected)
        if (p != pager.settledPage && !pager.isScrollInProgress) pager.scrollToPage(p)
    }

    var optionsId by rememberSaveable { mutableStateOf<Long?>(null) }
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
    // 시간 칸을 눌러 추가: 날짜(epochDay)와 시(0~23)
    var addDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var addHour by rememberSaveable { mutableStateOf(9) }

    Column(modifier.fillMaxSize().background(A.Bg)) {
        // 파란 머리: ‹ 12월 15일 월요일 › + 오늘
        val shown = dateOf(pager.currentPage)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(A.Header)
                .statusBarsPadding()
                .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
        ) {
            ArrowButton("‹", "전날") { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "${shown.year}년",
                    color = A.HeaderSub,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "${shown.monthValue}월 ${shown.dayOfMonth}일 ${shown.koDayFull()}",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            ArrowButton("›", "다음 날") { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }
            Spacer(Modifier.width(6.dp))
            Text(
                "오늘",
                color = if (shown == today) A.HeaderSub else Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                    .clickable { scope.launch { pager.animateScrollToPage(pageOf(today)) } }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }

        HorizontalPager(
            state = pager,
            beyondViewportPageCount = 1,
            key = { it },
            modifier = Modifier.weight(1f),
        ) { page ->
            val date = dateOf(page)
            val todos by remember(date) { vm.todosIn(date, date) }.collectAsState(initial = emptyList())
            DayTimeline(
                date = date,
                today = today,
                todos = todos.sortedWith(compareBy<Todo>({ it.alarmMinute ?: -1 }, { it.position })),
                categories = categories,
                onToggle = vm::toggleDone,
                onOpen = { t ->
                    if (date != vm.selectedDate.value) vm.selectDate(date)
                    optionsId = t.id
                },
                onAddAt = { hour ->
                    addDay = date.toEpochDay()
                    addHour = hour
                },
            )
        }
    }

    val options = dayTodos.firstOrNull { it.id == optionsId }
    if (options != null) {
        TodoOptionsSheet(
            vm = vm,
            todo = options,
            subs = subtasks[options.id].orEmpty(),
            categories = categories,
            sundayFirst = sundayFirst,
            look = LookA,
            onEdit = {
                optionsId = null
                detailId = options.id
            },
            onDismiss = { optionsId = null },
        )
    }
    val detail = dayTodos.firstOrNull { it.id == detailId }
    if (detail != null) {
        DetailSheetA(
            todo = detail,
            categories = categories,
            onSave = { title, memo, cat -> vm.updateTodo(detail, title, memo, cat) },
            onDelete = { vm.deleteTodo(detail) },
            onDismiss = { detailId = null },
        )
    }
    addDay?.let { day ->
        AddAtDialog(
            date = LocalDate.ofEpochDay(day),
            hour = addHour,
            categories = categories,
            onAdd = { title, cat -> vm.addTodoAt(LocalDate.ofEpochDay(day), title, cat, addHour * 60) },
            onDismiss = { addDay = null },
        )
    }
}

@Composable
private fun ArrowButton(text: String, label: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
    ) { Text(text, color = Color.White, fontSize = 28.sp) }
}

/** 0시 ~ 24시 */
private fun hourLabel(h: Int): String = "${h}시"

/** 하루 한 쪽: 위에 "시간 없음" 할 일, 아래에 0시~24시 시간표 (위아래로 스크롤) */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayTimeline(
    date: LocalDate,
    today: LocalDate,
    todos: List<Todo>,
    categories: List<Category>,
    onToggle: (Todo) -> Unit,
    onOpen: (Todo) -> Unit,
    onAddAt: (Int) -> Unit,
) {
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val isToday = date == today
    val untimed = todos.filter { it.alarmMinute == null }
    val timed = todos.filter { it.alarmMinute != null }
    // 처음 보일 때: 오늘이면 지금 시각 조금 위, 아니면 첫 일정(없으면 오전 8시) 쪽으로
    LaunchedEffect(date) {
        delay(30)
        val hour = when {
            isToday -> LocalTime.now().hour - 1
            timed.isNotEmpty() -> timed.first().alarmMinute!! / 60 - 1
            else -> 8
        }.coerceIn(0, 23)
        val topPx = with(density) { (HOUR_HEIGHT * hour).roundToPx() }
        scroll.scrollTo(topPx)
    }
    fun colorOf(t: Todo): Pair<Color, Color> = A.cat(categories.firstOrNull { it.id == t.categoryId }?.colorIndex)

    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
        // 시간 없음
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("시간 없음", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = A.Sub)
                Spacer(Modifier.width(6.dp))
                Text("${untimed.size}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = A.Primary)
                Spacer(Modifier.weight(1f))
                val done = todos.count { it.isDone }
                if (todos.isNotEmpty()) Text("완료 $done/${todos.size}", fontSize = 12.sp, color = A.Sub)
            }
            Spacer(Modifier.height(8.dp))
            if (untimed.isEmpty()) {
                Text("시간을 정하지 않은 할 일이 없어요", fontSize = 13.sp, color = A.Sub)
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    untimed.forEach { t ->
                        val (fg, bg) = colorOf(t)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(bg)
                                .clickable { onOpen(t) }
                                .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                        ) {
                            CheckDot(t.isDone, fg, 20.dp) { onToggle(t) }
                            Spacer(Modifier.width(6.dp))
                            Text(t.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = A.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        // 0시 ~ 24시 시간표
        val labelWidth = 64.dp
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(HOUR_HEIGHT * 24 + 24.dp)
                .padding(top = 12.dp),
        ) {
            val lane = maxWidth - labelWidth - 12.dp
            // 시간 줄 + 빈 칸 누르기
            for (h in 0..24) {
                Row(
                    Modifier
                        .offset(y = HOUR_HEIGHT * h - 8.dp)
                        .fillMaxWidth(),
                ) {
                    Text(
                        hourLabel(h),
                        fontSize = 11.sp,
                        color = A.Sub,
                        modifier = Modifier.width(labelWidth).padding(start = 12.dp),
                    )
                    Box(
                        Modifier
                            .padding(top = 8.dp)
                            .weight(1f)
                            .height(1.dp)
                            .background(A.Divider),
                    )
                }
                if (h < 24) {
                    Box(
                        Modifier
                            .offset(x = labelWidth, y = HOUR_HEIGHT * h)
                            .width(lane)
                            .height(HOUR_HEIGHT)
                            .clickable { onAddAt(h) }
                            .semantics { contentDescription = "${hourLabel(h)}에 할 일 추가" },
                    )
                }
            }
            // 할 일: 시각 자리에, 겹치면 옆으로 나눠서
            layoutSlots(timed).forEach { (t, col, cols) ->
                val minute = t.alarmMinute ?: 0
                val (fg, bg) = colorOf(t)
                val w = (lane - 4.dp * (cols - 1)) / cols
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .offset(x = labelWidth + (w + 4.dp) * col, y = HOUR_HEIGHT * (minute / 60f) + 1.dp)
                        .width(w)
                        .height(HOUR_HEIGHT * (SLOT_MINUTES / 60f) - 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg)
                        .clickable { onOpen(t) }
                        .padding(6.dp),
                ) {
                    Box(Modifier.width(3.dp).height(HOUR_HEIGHT * (SLOT_MINUTES / 60f) - 14.dp).clip(CircleShape).background(fg))
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = A.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(t.alarmText().orEmpty(), fontSize = 11.sp, color = fg)
                    }
                    CheckDot(t.isDone, fg, 18.dp) { onToggle(t) }
                }
            }
            // 오늘이면 지금 시각에 빨간 줄
            if (isToday) {
                val now = LocalTime.now()
                val y = HOUR_HEIGHT * ((now.hour * 60 + now.minute) / 60f)
                Box(
                    Modifier
                        .offset(x = labelWidth - 5.dp, y = y - 5.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(DangerRed),
                )
                Box(
                    Modifier
                        .offset(x = labelWidth, y = y - 1.dp)
                        .width(lane)
                        .height(2.dp)
                        .background(DangerRed),
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** 체크 동그라미 (끝낸 일은 채워서 ✓) */
@Composable
private fun CheckDot(done: Boolean, color: Color, size: Dp, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (done) color else Color.Transparent)
            .border(2.dp, color, CircleShape)
            .clickable(onClick = onClick),
    ) {
        if (done) Text("✓", color = Color.White, fontSize = (size.value * 0.55f).sp, fontWeight = FontWeight.Bold)
    }
}

/** 시각이 겹치는 할 일을 옆으로 나눠 놓을 자리: (할 일, 몇 번째 줄, 그 무리의 줄 수) */
private fun layoutSlots(timed: List<Todo>): List<Triple<Todo, Int, Int>> {
    val sorted = timed.sortedBy { it.alarmMinute ?: 0 }
    val result = mutableListOf<Triple<Todo, Int, Int>>()
    var cluster = mutableListOf<Pair<Todo, Int>>()
    var colEnds = mutableListOf<Int>()
    var clusterEnd = -1
    fun flush() {
        val cols = colEnds.size.coerceAtLeast(1)
        cluster.forEach { (t, c) -> result += Triple(t, c, cols) }
        cluster = mutableListOf()
        colEnds = mutableListOf()
    }
    sorted.forEach { t ->
        val start = t.alarmMinute ?: 0
        if (start >= clusterEnd) flush()
        val col = colEnds.indexOfFirst { it <= start }.let { if (it < 0) colEnds.size else it }
        if (col == colEnds.size) colEnds += start + SLOT_MINUTES else colEnds[col] = start + SLOT_MINUTES
        cluster += t to col
        clusterEnd = maxOf(clusterEnd, start + SLOT_MINUTES)
    }
    flush()
    return result
}

/** 시간 칸을 눌렀을 때: 제목 + 카테고리 고르기 → 그 시각으로 추가 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddAtDialog(
    date: LocalDate,
    hour: Int,
    categories: List<Category>,
    onAdd: (String, Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var categoryId by rememberSaveable { mutableStateOf(categories.firstOrNull()?.id) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(150)
        runCatching { focus.requestFocus() }
    }
    val submit = {
        if (title.isNotBlank()) {
            onAdd(title, categoryId)
            onDismiss()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = A.Card,
        title = {
            Text(
                "${date.monthValue}월 ${date.dayOfMonth}일 ${hourLabel(hour)}",
                color = A.Text,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        },
        text = {
            Column {
                HintField(
                    value = title,
                    onValueChange = { title = it },
                    hint = "무엇을 할까요?",
                    textColor = A.Text,
                    hintColor = A.Sub,
                    cursorColor = A.Primary,
                    focusRequester = focus,
                    onDone = { submit() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(A.Bg)
                        .border(2.dp, A.Primary, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                )
                if (categories.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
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
                Spacer(Modifier.height(10.dp))
                Text("정한 시각에 알림도 와요", fontSize = 12.sp, color = A.Sub)
            }
        },
        confirmButton = {
            TextButton(onClick = { submit() }, enabled = title.isNotBlank()) {
                Text("추가", color = if (title.isNotBlank()) A.Primary else A.Sub, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소", color = A.Sub, fontWeight = FontWeight.Bold) }
        },
    )
}
