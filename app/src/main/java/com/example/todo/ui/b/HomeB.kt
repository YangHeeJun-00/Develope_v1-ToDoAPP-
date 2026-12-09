package com.example.todo.ui.b

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.data.Category
import com.example.todo.data.Subtask
import com.example.todo.data.Todo
import com.example.todo.data.memoLines
import com.example.todo.ui.ColorDot
import com.example.todo.ui.HintField
import com.example.todo.ui.TodoViewModel
import com.example.todo.ui.UNCATEGORIZED
import com.example.todo.ui.buildGroups
import com.example.todo.ui.koDayFull
import com.example.todo.ui.AlarmLine
import com.example.todo.ui.HomeMonthCalendar
import com.example.todo.ui.RecordsUi
import com.example.todo.ui.ScrollJumpButtons
import com.example.todo.ui.TodayRecordCard
import com.example.todo.ui.TripBanner
import com.example.todo.ui.TripChipsRow
import com.example.todo.ui.TripTagLine
import com.example.todo.ui.at
import com.example.todo.ui.PhotoBlock
import com.example.todo.ui.SubsBadge
import com.example.todo.ui.SubtaskList
import com.example.todo.ui.TodoOptionsSheet
import com.example.todo.ui.theme.LookB
import com.example.todo.ui.theme.B
import com.example.todo.ui.theme.DangerRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.sin

/** 시안 B 홈: 큰 날짜 → 노란 진행 카드 → 주간 타일 → 카테고리 묶음(묶음별 + 로 바로 입력) */
@Composable
fun HomeB(vm: TodoViewModel, records: RecordsUi, modifier: Modifier = Modifier) {
    val selectedDate by vm.selectedDate.collectAsStateWithLifecycle()
    val dayTodos by vm.dayTodos.collectAsStateWithLifecycle()
    val visible by vm.visibleTodos.collectAsStateWithLifecycle()
    val shownMonth by vm.shownMonth.collectAsStateWithLifecycle()
    val monthTodos by vm.monthTodos.collectAsStateWithLifecycle()
    val subtasks by vm.daySubtasks.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val sundayFirst by vm.settings.weekStartsSunday.collectAsStateWithLifecycle()
    val trips by vm.trips.collectAsStateWithLifecycle()
    val diaries by vm.diaries.collectAsStateWithLifecycle()
    val recentEmojis by vm.settings.recentEmojis.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    val selTrip = trips.at(selectedDate)
    val groups = buildGroups(categories, visible, dayTodos)
    // 달력에서 날짜를 누르면 그날 할 일 부분(여행 띠 → 카테고리 묶음과 + 입력)이 맨 위에 오도록 내려가요.
    // 0: 큰 날짜, 1: 진행 카드, 2: 달력, 3: 여행 띠 또는 목록 시작
    val listState = rememberLazyListState()
    val listScope = rememberCoroutineScope()
    val pickDate: (LocalDate) -> Unit = { d ->
        vm.selectDate(d)
        listScope.launch { listState.animateScrollToItem(3) }
    }

    // 입력줄이 열려 있는 묶음 ("c<id>" 또는 "none"), 옵션 시트·수정 시트로 연 할 일
    var openKey by rememberSaveable { mutableStateOf<String?>(null) }
    var optionsId by rememberSaveable { mutableStateOf<Long?>(null) }
    var optionsPage by rememberSaveable { mutableStateOf<String?>(null) }
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }

    Column(
        modifier
            .fillMaxSize()
            .background(B.Bg)
            .statusBarsPadding()
            .imePadding(),
    ) {
        // 목록 + 오른쪽 아래 맨 위로/맨 아래로 버튼 (아래 여백은 버튼 아래까지 끝 항목을 올려 볼 수 있게)
        Box(Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 120.dp)) {
                item { HeaderB(selectedDate, today, vm::selectDate) }
                item { ProgressCardB(dayTodos) }
                item {
                    HomeMonthCalendar(
                        month = shownMonth,
                        selected = selectedDate,
                        today = today,
                        sundayFirst = sundayFirst,
                        monthTodos = monthTodos,
                        categories = categories,
                        look = LookB,
                        onSelect = pickDate,
                        onMonth = vm::showMonth,
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 16.dp),
                        trips = trips,
                        diaries = diaries,
                        footer = {
                            TripChipsRow(
                                trips = trips,
                                month = shownMonth,
                                look = LookB,
                                onOpen = { records.openTrip(it.id) },
                                onNew = { records.tripNew = true },
                            )
                        },
                    )
                }
                if (selTrip != null) {
                    item(key = "trip-banner") {
                        TripBanner(
                            trip = selTrip,
                            date = selectedDate,
                            onOpen = { records.openTrip(selTrip.id) },
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
                        )
                    }
                }
                item { Spacer(Modifier.height(10.dp)) }
                if (groups.isEmpty()) {
                    item { EmptyB() }
                }
                groups.forEach { g ->
                    val key = g.category?.let { "c${it.id}" } ?: "none"
                    val idx = g.category?.colorIndex
                    val name = g.category?.name ?: UNCATEGORIZED
                    val isOpen = openKey == key
                    item(key = "h-$key") {
                        GroupHeaderB(
                            name = name,
                            count = g.countText,
                            color = B.cat(idx),
                            dark = B.catDark(idx),
                            open = isOpen,
                            onToggleInput = { openKey = if (isOpen) null else key },
                            modifier = Modifier.animateItem(),
                        )
                    }
                    if (isOpen) {
                        item(key = "in-$key") {
                            InlineInputB(
                                hint = "${name}에 추가할 일",
                                color = B.cat(idx),
                                onAdd = { text -> vm.addTodo(text, g.category?.id) },
                            )
                        }
                    }
                    items(g.todos, key = { it.id }) { todo ->
                        TodoRowB(
                            todo = todo,
                            subs = subtasks[todo.id].orEmpty(),
                            color = B.cat(idx),
                            onToggle = { vm.toggleDone(todo) },
                            onOpen = {
                                optionsPage = null
                                optionsId = todo.id
                            },
                            onToggleSub = vm::toggleSubtask,
                            onAddSub = {
                                optionsPage = "SUBS"
                                optionsId = todo.id
                            },
                            onStar = { vm.toggleStar(todo) },
                            onDelete = { vm.deleteTodo(todo) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                item(key = "record") {
                    TodayRecordCard(
                        date = selectedDate,
                        today = today,
                        diary = diaries[selectedDate.toEpochDay()],
                        dayTodos = dayTodos,
                        trip = selTrip,
                        recentEmojis = recentEmojis,
                        look = LookB,
                        onWrite = { emoji, picker -> records.openDiary(selectedDate, emoji, picker) },
                        modifier = Modifier
                            .animateItem()
                            .padding(start = 20.dp, end = 20.dp, top = 20.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, B.TileBorder, RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .padding(16.dp),
                    )
                }
            }
            ScrollJumpButtons(
                listState = listState,
                tint = B.Coral,
                border = B.TileBorder,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp),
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
            look = LookB,
            startPage = optionsPage,
            onEdit = {
                optionsId = null
                detailId = options.id
            },
            onDismiss = { optionsId = null },
        )
    }

    val detail = dayTodos.firstOrNull { it.id == detailId }
    if (detail != null) {
        DetailSheetB(
            todo = detail,
            categories = categories,
            onSave = { title, memo, cat -> vm.updateTodo(detail, title, memo, cat) },
            onDelete = { vm.deleteTodo(detail) },
            onDismiss = { detailId = null },
        )
    }
}

/** 묶음 제목줄: 색 점 + 이름 + 개수 + 가는 선 + 32dp + 버튼 */
@Composable
private fun GroupHeaderB(
    name: String,
    count: String,
    color: Color,
    dark: Color,
    open: Boolean,
    onToggleInput: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 20.dp),
    ) {
        ColorDot(color, 10.dp)
        Spacer(Modifier.width(8.dp))
        Text(name, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = dark)
        if (count.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Text(count, fontSize = 13.sp, color = B.Sub)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(B.Divider),
        )
        Spacer(Modifier.width(10.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (open) color else Color.White)
                .border(1.5.dp, color, CircleShape)
                .clickable(onClick = onToggleInput),
        ) {
            Text("+", color = if (open) Color.White else color, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** 묶음 제목줄 바로 아래에 열리는 입력줄. 엔터나 "추가"로 넣고, 계속 이어서 적을 수 있어요. */
@Composable
private fun InlineInputB(hint: String, color: Color, onAdd: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(150)
        runCatching { focus.requestFocus() }
    }
    val submit = {
        if (text.isNotBlank()) {
            onAdd(text)
            text = ""
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp),
    ) {
        HintField(
            value = text,
            onValueChange = { text = it },
            hint = hint,
            textColor = B.Text,
            hintColor = B.Sub,
            cursorColor = color,
            focusRequester = focus,
            onDone = { submit() },
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .clip(CircleShape)
                .background(B.InputBg)
                .border(2.dp, color, CircleShape)
                .padding(horizontal = 18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            "추가",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(CircleShape)
                .background(if (text.isNotBlank()) B.Coral else B.Coral.copy(alpha = 0.45f))
                .clickable(enabled = text.isNotBlank()) { submit() }
                .padding(horizontal = 18.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun HeaderB(date: LocalDate, today: LocalDate, onSelect: (LocalDate) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
    ) {
        Text(
            "%02d".format(date.dayOfMonth),
            fontSize = 72.sp,
            lineHeight = 76.sp,
            fontWeight = FontWeight.ExtraBold,
            color = B.Coral,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (date == today) "${date.koDayFull()} · 오늘" else date.koDayFull(),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = B.Text,
            )
            Text("${date.year}년 ${date.monthValue}월", fontSize = 14.sp, color = B.Sub)
        }
        Text(
            "오늘",
            color = B.Coral,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(CircleShape)
                .background(B.PillBg)
                .clickable { onSelect(today) }
                .padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun ProgressCardB(dayTodos: List<Todo>) {
    val total = dayTodos.size
    val done = dayTodos.count { it.isDone }
    val ratio = if (total == 0) 0f else done.toFloat() / total
    val animated by animateFloatAsState(ratio, tween(500), label = "bar")
    val message = when {
        total == 0 -> "아직 할 일이 없어요"
        done == total -> "모두 끝! 오늘 정말 잘했어요"
        else -> "${total}개 중 ${done}개 완료"
    }
    Column(
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(B.LightYellow)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(message, Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = B.Text)
            Text("${(ratio * 100).toInt()}%", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = B.Brown)
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(B.Track),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(animated)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(B.Yellow),
            )
        }
    }
}

/**
 * 할 일 줄: 카테고리 색 네모 체크 + 제목(+하위 할 일 배지) + 별 + ✕ / 알람 / 메모 / 하위 할 일 / 인증 사진(따로 한 줄, 크게).
 * 줄을 누르면 옵션 시트.
 */
@Composable
private fun TodoRowB(
    todo: Todo,
    subs: List<Subtask>,
    color: Color,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onToggleSub: (Subtask) -> Unit,
    onAddSub: () -> Unit,
    onStar: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val checkShape = RoundedCornerShape(7.dp)
    val memo = todo.memoLines()
    Column(
        modifier = modifier
            .padding(horizontal = 12.dp, vertical = 1.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (todo.starred) B.LightYellow else Color.Transparent)
            .clickable(onClick = onOpen)
            .padding(start = 10.dp, top = 10.dp, bottom = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(top = 9.dp)
                    .size(22.dp)
                    .clip(checkShape)
                    .background(if (todo.isDone) color else Color.Transparent)
                    .border(1.5.dp, color, checkShape)
                    .clickable(onClick = onToggle),
            ) {
                if (todo.isDone) Text("✓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(top = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        todo.title,
                        fontSize = 16.sp,
                        fontWeight = if (todo.starred) FontWeight.Bold else FontWeight.Normal,
                        color = if (todo.isDone) B.CheckBorder else B.Text,
                        textDecoration = if (todo.isDone) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    SubsBadge(subs, color)
                }
                TripTagLine(todo)
                AlarmLine(todo)
                memo.forEach { line ->
                    Text(
                        "· $line",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = if (todo.isDone) B.MemoDone else B.Memo,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                if (subs.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    SubtaskList(subs, color, B.Text, B.MemoDone, onToggleSub)
                    Text(
                        "+ 하위 할 일 추가",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = B.Sub,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onAddSub)
                            .padding(vertical = 4.dp),
                    )
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onStar),
            ) {
                Text(
                    if (todo.starred) "★" else "☆",
                    fontSize = 22.sp,
                    color = if (todo.starred) B.Yellow else B.CheckBorder,
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDelete),
            ) {
                Text("✕", color = B.Sub, fontSize = 16.sp)
            }
        }
        if (todo.photo != null) {
            Spacer(Modifier.height(8.dp))
            PhotoBlock(todo.photo, Modifier.padding(start = 34.dp, end = 12.dp))
        }
    }
}

/** 할 일을 누르면 열리는 "할 일 자세히" 시트 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DetailSheetB(
    todo: Todo,
    categories: List<Category>,
    onSave: (String, String, Long?) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var title by rememberSaveable(todo.id) { mutableStateOf(todo.title) }
    var memo by rememberSaveable(todo.id) { mutableStateOf(todo.memo) }
    var categoryId by rememberSaveable(todo.id) { mutableStateOf(todo.categoryId) }
    val close = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            Text("할 일 자세히", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = B.Coral)
            Spacer(Modifier.height(16.dp))
            HintField(
                value = title,
                onValueChange = { title = it },
                hint = "할 일을 적어 보세요",
                textColor = B.Text,
                hintColor = B.Sub,
                cursorColor = B.Coral,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(B.InputBg)
                    .padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(18.dp))
            Text("메모", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = B.Text)
            Spacer(Modifier.height(8.dp))
            HintField(
                value = memo,
                onValueChange = { memo = it },
                hint = "한 줄에 하나씩 적으면 할 일 아래에 목록처럼 보여요",
                textColor = B.Text,
                hintColor = B.Sub,
                cursorColor = B.Coral,
                lines = 4,
                fontSize = 15,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(B.LightYellow)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            )
            Spacer(Modifier.height(18.dp))
            Text("카테고리", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = B.Text)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { c ->
                    val sel = c.id == categoryId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (sel) B.Text else Color.White)
                            .border(1.dp, if (sel) B.Text else B.TileBorder, CircleShape)
                            // 고른 칩을 다시 누르면 "분류 없음"
                            .clickable { categoryId = if (sel) null else c.id }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        if (!sel) {
                            ColorDot(B.cat(c.colorIndex), 8.dp)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            c.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sel) Color.White else B.Text,
                        )
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            Row {
                OutlinedButton(
                    onClick = {
                        onDelete()
                        close()
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, B.TileBorder),
                    modifier = Modifier
                        .width(96.dp)
                        .height(50.dp),
                ) {
                    Text("삭제", color = DangerRed, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = {
                        onSave(title, memo, categoryId)
                        close()
                    },
                    enabled = title.isNotBlank(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = B.Coral,
                        disabledContainerColor = B.Coral.copy(alpha = 0.4f),
                        disabledContentColor = Color.White,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text("저장", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** 빈 화면: 웃는 해 그림 */
@Composable
private fun EmptyB() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 36.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.size(100.dp)) {
            val c = Offset(size.width / 2, size.height / 2)
            val sunR = size.minDimension * 0.27f
            // 햇살
            for (i in 0 until 8) {
                val a = Math.toRadians(i * 45.0)
                val dx = cos(a).toFloat()
                val dy = sin(a).toFloat()
                drawLine(
                    B.Yellow,
                    start = Offset(c.x + dx * sunR * 1.35f, c.y + dy * sunR * 1.35f),
                    end = Offset(c.x + dx * sunR * 1.75f, c.y + dy * sunR * 1.75f),
                    strokeWidth = 5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(B.Yellow, radius = sunR, center = c)
            // 눈
            val eye = Color(0xFF6E5800)
            drawCircle(eye, radius = 3.dp.toPx(), center = Offset(c.x - sunR * 0.35f, c.y - sunR * 0.15f))
            drawCircle(eye, radius = 3.dp.toPx(), center = Offset(c.x + sunR * 0.35f, c.y - sunR * 0.15f))
            // 웃는 입
            val mouth = sunR * 0.45f
            drawArc(
                eye,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(c.x - mouth, c.y - mouth * 0.6f),
                size = Size(mouth * 2, mouth * 2),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "여유로운 하루네요.\n아래에 적어 보세요",
            color = B.Sub,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center,
        )
    }
}
