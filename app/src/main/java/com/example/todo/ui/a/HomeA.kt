package com.example.todo.ui.a

import androidx.compose.ui.platform.LocalView
import com.example.todo.ui.doneHaptic
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.todo.ui.IconPaths
import com.example.todo.ui.StrokeIcon
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.data.Category
import com.example.todo.data.Subtask
import com.example.todo.data.Todo
import com.example.todo.data.memoLines
import com.example.todo.ui.AlarmTag
import com.example.todo.ui.CopyTodosSheet
import com.example.todo.ui.Avatar
import com.example.todo.ui.HintField
import com.example.todo.ui.HomeMonthCalendar
import com.example.todo.ui.MonthProgress
import com.example.todo.ui.RecordsUi
import com.example.todo.ui.ScrollJumpButtons
import com.example.todo.ui.TripBanner
import com.example.todo.ui.TripTagLine
import com.example.todo.ui.at
import com.example.todo.ui.INTRO_HINT
import com.example.todo.ui.NAME_HINT
import com.example.todo.ui.PhotoBlock
import com.example.todo.ui.ProfileSheet
import com.example.todo.ui.SubsBadge
import com.example.todo.ui.SubtaskList
import com.example.todo.ui.TodoOptionsSheet
import com.example.todo.ui.MatchAddSheet
import com.example.todo.ui.MatchResultSheet
import com.example.todo.ui.ScoreBadge
import com.example.todo.ui.MatchRoundTag
import com.example.todo.data.Match
import com.example.todo.ui.TodoViewModel
import com.example.todo.ui.UNCATEGORIZED
import com.example.todo.ui.buildGroups
import com.example.todo.ui.koDayFull
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.DangerRed
import com.example.todo.ui.theme.LookA
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt
import com.example.todo.ui.theme.dk
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import com.example.todo.ui.TodoGroup

/** 이 너비 이상이면(폴더블을 펼친 화면, 태블릿, 가로 화면) 홈을 왼쪽 달력 / 오른쪽 할 일 두 칸으로 나눠요. 폰 세로 화면은 600dp보다 좁아요. */
private val TWO_PANE_MIN_WIDTH = 600.dp

/** 홈: 파란 헤더(날짜·프로필·소개·진행 링) → 흰 달력 카드 → "할 일 N" → 카드 목록 → + 버튼. 폰에서는 전체가 한 번에 스크롤되고,
 * 화면이 넓으면(펼친 폴더블) 왼쪽에 머리·달력, 오른쪽에 할 일 목록을 두고 칸마다 따로 스크롤돼요. */
@Composable
fun HomeA(vm: TodoViewModel, records: RecordsUi, modifier: Modifier = Modifier) {
    val view = LocalView.current
    val selectedDate by vm.selectedDate.collectAsStateWithLifecycle()
    val dayTodos by vm.dayTodos.collectAsStateWithLifecycle()
    val dayStatsTodos by vm.dayStatsTodos.collectAsStateWithLifecycle()
    val routineAlert by vm.routineEndingSoon.collectAsStateWithLifecycle()
    val visible by vm.visibleTodos.collectAsStateWithLifecycle()
    val shownMonth by vm.shownMonth.collectAsStateWithLifecycle()
    val monthTodos by vm.monthTodos.collectAsStateWithLifecycle()
    val subtasks by vm.daySubtasks.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val sundayFirst by vm.settings.weekStartsSunday.collectAsStateWithLifecycle()
    val name by vm.settings.profileName.collectAsStateWithLifecycle()
    val intro by vm.settings.profileIntro.collectAsStateWithLifecycle()
    val trips by vm.trips.collectAsStateWithLifecycle()
    val diaries by vm.diaries.collectAsStateWithLifecycle()
    val scrollOnPick by vm.settings.scrollOnPick.collectAsStateWithLifecycle()
    val showOtherDays by vm.settings.showOtherMonthDays.collectAsStateWithLifecycle()
    val monthProgress by vm.monthProgress.collectAsStateWithLifecycle()
    val collapsed by vm.settings.collapsedGroups.collectAsStateWithLifecycle()
    val footballOn by vm.football.enabled.collectAsStateWithLifecycle()
    val matchByTodoAll by vm.matchByTodo.collectAsStateWithLifecycle()
    // 실험실에서 꺼 두면 경기 표시·결과 창 없이 보통 할 일처럼 보여요
    val matchByTodo = if (footballOn) matchByTodoAll else emptyMap()
    // 축구: 경기 추가 시트, 결과 기록 시트(할 일 id)
    var matchAddOpen by rememberSaveable { mutableStateOf(false) }
    var resultTodoId by rememberSaveable { mutableStateOf<Long?>(null) }
    // 그 자리에서 할 일 추가: 입력칸을 연 묶음의 키 ("h-3", 분류 없음 "h-none"), null이면 닫힘
    var addingKey by rememberSaveable { mutableStateOf<String?>(null) }
    // 그 자리에서 고치기: 고치는 할 일 id와 적는 제목
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editText by rememberSaveable { mutableStateOf("") }
    var addText by rememberSaveable { mutableStateOf("") }
    var optionsId by rememberSaveable { mutableStateOf<Long?>(null) }
    var optionsPage by rememberSaveable { mutableStateOf<String?>(null) }
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var profileOpen by rememberSaveable { mutableStateOf(false) }
    var routineAddOpen by rememberSaveable { mutableStateOf(false) }
    var routineListOpen by rememberSaveable { mutableStateOf(false) }
    var copyOpen by rememberSaveable { mutableStateOf(false) }
    // 0.5.24 보관함 / 밀린 할 일 골라서
    var archiveOpen by rememberSaveable { mutableStateOf(false) }
    var overduePickOpen by rememberSaveable { mutableStateOf(false) }
    val archived by vm.archived.collectAsStateWithLifecycle()
    val archiveCount = archived.count { !it.isDone }
    val overdue by vm.overdue.collectAsStateWithLifecycle()
    val overdueOlder by vm.overdueOlder.collectAsStateWithLifecycle()
    val overdueSkipped by vm.settings.overdueSkippedDay.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    // 밀린 할 일 알림: 오늘을 볼 때만, '넘기기'한 날에는 안 보여요
    val showOverdue = selectedDate == today && overdue.isNotEmpty() && overdueSkipped != today.toEpochDay()
    val groups = buildGroups(categories, visible, dayTodos)
    // 달력에서 날짜를 누르면 그날 할 일 부분(여행 띠 → "할 일" 제목)이 맨 위에 오도록 내려가요.
    // 설정 > 할 일 > '날짜를 누르면 할 일로 내려가기'를 끄면 화면은 그대로예요.
    // 0: 머리, 1: 달력, 2: 여행 띠 또는 "할 일" 제목
    // 펼친 폴더블(두 칸)에서는 목록이 늘 옆에 보이니, 그날 목록의 맨 위로만 올려요.
    val listState = rememberLazyListState()
    val listScope = rememberCoroutineScope()
    var pickScrollsList by remember { mutableStateOf(false) }
    val pickDate: (LocalDate) -> Unit = { d ->
        vm.selectDate(d)
        when {
            pickScrollsList -> listScope.launch { listState.animateScrollToItem(0) }
            scrollOnPick -> listScope.launch { listState.animateScrollToItem(2) }
        }
    }
    // 날짜를 바꾸면 열어 둔 입력칸은 닫아요 (화면 회전·접고 펼치기에는 그대로)
    var addDate by rememberSaveable { mutableStateOf(selectedDate.toEpochDay()) }
    LaunchedEffect(selectedDate) {
        if (addDate != selectedDate.toEpochDay()) {
            addDate = selectedDate.toEpochDay()
            addingKey = null
            addText = ""
        }
    }
    val keyboard = LocalSoftwareKeyboardController.current
    val closeAdd = {
        addingKey = null
        addText = ""
        keyboard?.hide()
        Unit
    }
    BackHandler(enabled = addingKey != null) { closeAdd() }
    // 그 자리에서 고치기 끝내기: 바뀐 제목이 있으면 저장
    val finishEdit = {
        val id = editingId
        if (id != null) {
            dayTodos.firstOrNull { it.id == id }?.let { vm.rename(it, editText) }
        }
        editingId = null
        keyboard?.hide()
        Unit
    }
    val finishEditNow by rememberUpdatedState(finishEdit)
    BackHandler(enabled = editingId != null) {
        editingId = null
        keyboard?.hide()
    }
    // 입력칸 바깥을 누르면 적던 글자는 묻지 않고 버리고 닫아요 (입력칸의 화면 위치, 바깥 누른 묶음·시각)
    var addBounds by remember { mutableStateOf<Rect?>(null) }
    var screenOrigin by remember { mutableStateOf(Offset.Zero) }
    var closedByTap by remember { mutableStateOf<Pair<String, Long>?>(null) }
    // 묶음의 + : 그 카테고리 맨 아래에 입력칸을 열어요 (접혀 있으면 펼쳐요). 한 번 더 누르면 닫아요
    val openAdd = { key: String ->
        // 바깥 누르기로 방금 닫힌 그 + 를 누른 거면 다시 열지 않아요 (= 한 번 더 눌러 닫기)
        val justClosed = closedByTap?.let { (k, t) -> k == key && System.currentTimeMillis() - t < 600 } == true
        closedByTap = null
        if (justClosed) {
            Unit
        } else if (addingKey == key) {
            closeAdd()
        } else {
            if (key in collapsed) vm.settings.toggleCollapsed(key)
            addingKey = key
            addText = ""
        }
    }

    // 꾹 눌러 옮기기: 끄는 동안에는 drag.order 순서로 묶음을 다시 짜서 보여 줘요
    val drag = rememberTodoDrag(listState)
    // 카테고리 제목을 끄는 중이면 drag.groupOrder 순서로 묶음을 줄 세워요
    val shownGroups = drag.groupOrder?.let { reorderGroups(groups, it) }
        ?: drag.order?.let { regroup(groups, it, visible) }
        ?: groups
    val flatOrder = shownGroups.flatMap { g -> listOf<Any>(g.key) + g.todos.map { it.id } }
    val currentOrder by rememberUpdatedState(flatOrder)
    // 끌 수 있는 카테고리 제목 ("분류 없음"은 늘 맨 아래라 빼요)
    val currentGroups by rememberUpdatedState(shownGroups.filter { it.category != null }.map { it.key })
    drag.onDrop = { order, movedId ->
        dropResult(order, movedId, groups)?.let { (ids, catId) -> vm.reorder(ids, movedId, catId) }
    }
    drag.onGroupDrop = { keys ->
        vm.reorderCategories(keys.mapNotNull { it.removePrefix("h-").toLongOrNull() })
    }
    // 저장된 목록이 오거나 날짜를 바꾸면 DB 순서로
    LaunchedEffect(visible) { drag.clearPending() }
    // 저장된 카테고리 순서가 오면 그 순서로
    LaunchedEffect(categories) { drag.clearGroupPending() }

    // 캘린더 카드 (폰: 목록 안 두 번째 줄, 펼친 폴더블: 왼쪽 칸)
    val calendarCard: @Composable () -> Unit = {
        Box(
            Modifier
                .overlapUp(22)
                .padding(horizontal = 12.dp)
                .shadow(6.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x402B4ACB), spotColor = Color(0x402B4ACB))
                .clip(RoundedCornerShape(22.dp))
                .background(A.Card)
                .padding(horizontal = 8.dp, vertical = 12.dp),
        ) {
            HomeMonthCalendar(
                month = shownMonth,
                selected = selectedDate,
                today = today,
                sundayFirst = sundayFirst,
                monthTodos = monthTodos,
                categories = categories,
                look = LookA,
                onSelect = pickDate,
                onMonth = vm::showMonth,
                todosBetween = vm::todosBetween,
                trips = trips,
                diaries = diaries,
                showOtherDays = showOtherDays,
                navExtra = {
                    AddMenuButton(
                        onDiary = { records.pickDiaryDay(selectedDate) },
                        onTrip = { records.tripNew = true },
                    )
                },
            )
        }
    }
    // 여행 띠 + "할 일" 제목 + 묶음별 할 일 (폰: 달력 아래로 이어서, 펼친 폴더블: 오른쪽 칸)
    fun LazyListScope.todoItems() {
        val selTrip = trips.at(selectedDate)
        if (selTrip != null) {
            item(key = "trip-banner") {
                TripBanner(
                    trip = selTrip,
                    date = selectedDate,
                    onOpen = { records.openTrip(selTrip.id) },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
                )
            }
        }
        if (showOverdue) {
            item(key = "overdue") {
                OverdueBanner(
                    todos = overdue,
                    onAllToday = { vm.moveAll(overdue, today) },
                    onPick = { overduePickOpen = true },
                    onSkip = vm::skipOverdueToday,
                    modifier = Modifier
                        .animateItem()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp),
                )
            }
        }
        item(key = "title") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp),
            ) {
                Text(
                    if (selectedDate == today) "오늘 할 일 " else "${selectedDate.monthValue}월 ${selectedDate.dayOfMonth}일 할 일 ",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = A.Text,
                )
                Text("${dayTodos.size}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = A.Primary)
                Spacer(Modifier.weight(1f))
                if (dayTodos.isNotEmpty()) {
                    // 그날 할 일을 골라 다른 날에도 똑같이 넣기
                    Text(
                        "복사",
                        color = A.Primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(A.Card)
                            .border(1.dp, A.Border, CircleShape)
                            .clickable { copyOpen = true }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    "오늘로",
                    color = A.Primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(A.Card)
                        .border(1.dp, A.Border, CircleShape)
                        .clickable { vm.selectDate(today) }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
        if (shownGroups.isEmpty()) {
            if (addingKey != null) {
                // 카테고리가 하나도 없으면 "분류 없음"으로 추가해요
                item(key = "add-empty") {
                    InlineAddA(
                        text = addText,
                        onText = { addText = it },
                        color = A.Primary,
                        onAdd = {
                            vm.addTodo(addText, null)
                            addText = ""
                        },
                        onClose = closeAdd,
                        modifier = Modifier
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                            .onGloballyPositioned { addBounds = it.boundsInRoot() },
                    )
                }
            } else {
                item(key = "empty") { EmptyA(Modifier.fillMaxWidth().padding(top = 24.dp)) }
            }
        }
        shownGroups.forEachIndexed { gi, g ->
            val (fg, bg) = A.cat(g.category?.colorIndex)
            item(key = g.key) {
                val liftedHead = drag.isLifted(g.key)
                GroupHeaderA(
                    name = g.category?.name ?: UNCATEGORIZED,
                    count = g.countText,
                    fg = fg,
                    bg = bg,
                    collapsed = g.key in collapsed,
                    onToggle = {
                        if (addingKey == g.key) closeAdd()
                        vm.settings.toggleCollapsed(g.key)
                    },
                    onAdd = { openAdd(g.key) },
                    lifted = liftedHead,
                    modifier = Modifier
                        .then(
                            if (liftedHead) {
                                // 끄는 카테고리 제목: 다른 칸 위에, 손가락을 따라
                                Modifier
                                    .zIndex(1f)
                                    .graphicsLayer { translationY = drag.offsetOf(g.key) }
                            } else {
                                Modifier.animateItem()
                            },
                        )
                        .padding(start = 16.dp, end = 16.dp, top = if (gi == 0) 0.dp else 18.dp),
                )
            }
            // 이 카테고리 제목을 끄는 동안에는 할 일을 접어 둬요
            // 접어 둔 묶음도 할 일은 숨겨요 (제목의 완료/전체 개수는 그대로)
            if (drag.isFolded(g.key) || g.key in collapsed) return@forEachIndexed
            items(g.todos, key = { it.id }) { todo ->
                val lifted = drag.isLifted(todo.id)
                TodoCardA(
                    todo = todo,
                    lifted = lifted,
                    subs = subtasks[todo.id].orEmpty(),
                    color = fg,
                    match = matchByTodo[todo.id],
                    // 경기 할 일을 끝낼 때는 결과 기록 시트를 열어요 (저장하면 끝낸 것으로)
                    onToggle = {
                        if (!todo.isDone && matchByTodo[todo.id] != null) {
                            resultTodoId = todo.id
                        } else {
                            if (!todo.isDone) view.doneHaptic()
                            vm.toggleDone(todo)
                        }
                    },
                    onOpen = {
                        optionsPage = null
                        optionsId = todo.id
                    },
                    onToggleSub = vm::toggleSubtask,
                    onAddSub = {
                        optionsPage = "SUBS"
                        optionsId = todo.id
                    },
                    editing = if (editingId == todo.id) {
                        InlineEdit(editText, { editText = it }, finishEdit)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .then(
                            if (lifted) {
                                // 끄는 카드: 다른 카드 위에, 손가락을 따라
                                Modifier
                                    .zIndex(1f)
                                    .graphicsLayer { translationY = drag.offsetOf(todo.id) }
                            } else {
                                Modifier.animateItem()
                            },
                        )
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                        .then(if (editingId == todo.id) Modifier.onGloballyPositioned { addBounds = it.boundsInRoot() } else Modifier),
                )
            }
            // 그 자리에서 할 일 추가 (끄는 중에는 숨겨요)
            if (addingKey == g.key && !drag.isDragging) {
                item(key = "add-${g.key}") {
                    InlineAddA(
                        text = addText,
                        onText = { addText = it },
                        color = fg,
                        onAdd = {
                            vm.addTodo(addText, g.category?.id)
                            addText = ""
                        },
                        onClose = closeAdd,
                        modifier = Modifier
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                            .onGloballyPositioned { addBounds = it.boundsInRoot() },
                    )
                }
            }
        }
    }
    // 입력칸 줄의 목록 위치 (폰: 머리·달력 다음, 두 칸: 맨 위부터). 고른 묶음은 펼쳐서 센다
    val addScrollBackPx = with(LocalDensity.current) { 160.dp.roundToPx() }
    fun addRowIndex(key: String): Int {
        var i = if (pickScrollsList) 0 else 2
        if (trips.at(selectedDate) != null) i++
        if (showOverdue) i++ // 밀린 할 일 알림
        i++ // "할 일" 제목
        if (shownGroups.isEmpty()) return i
        shownGroups.forEach { g ->
            i++ // 묶음 제목
            if (g.key == key) return i + g.todos.size
            if (g.key !in collapsed) i += g.todos.size
            if (addingKey == g.key) i++
        }
        return i
    }
    // + 버튼과 맨 위로/맨 아래로: 할 일 목록이 있는 칸의 오른쪽 아래
    val floatingButtons: @Composable BoxScope.() -> Unit = {
        // 오른쪽 아래 + 버튼
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .size(60.dp)
                .shadow(12.dp, CircleShape, ambientColor = A.Primary, spotColor = A.Primary)
                .clip(CircleShape)
                .background(A.Primary)
                .clickable {
                    // 첫 카테고리 맨 아래에 입력칸을 열고 그 자리가 보이게 내려가요
                    val key = shownGroups.firstOrNull()?.key ?: "h-none"
                    closedByTap = null
                    if (addingKey != key) openAdd(key)
                    val index = addRowIndex(key)
                    listScope.launch {
                        delay(32)
                        listState.animateScrollToItem(index, -addScrollBackPx)
                    }
                },
        ) {
            Text("+", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Medium)
        }

        // + 버튼 바로 위: 맨 위로 / 맨 아래로 (동그라미 두 개를 위아래로 붙인 모양)
        ScrollJumpButtons(
            listState = listState,
            tint = A.Primary,
            border = A.Divider,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 28.dp, bottom = 92.dp),
        )
    }

    // 화면이 넓으면(폴더블을 펼치거나 태블릿·가로 화면) 왼쪽 달력 / 오른쪽 할 일 두 칸으로 나눠요
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(A.Bg)
            .onGloballyPositioned { screenOrigin = it.positionInRoot() }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val inside = addBounds?.contains(screenOrigin + down.position) == true
                    if (inside) return@awaitEachGesture
                    // 고치던 제목은 바깥을 누르면 저장하고 끝내요
                    if (editingId != null) finishEditNow()
                    val key = addingKey ?: return@awaitEachGesture
                    closedByTap = key to System.currentTimeMillis()
                    closeAdd()
                }
            },
    ) {
        val twoPane = maxWidth >= TWO_PANE_MIN_WIDTH
        val leftWidth = (maxWidth * 0.46f).coerceIn(320.dp, 440.dp)
        SideEffect { pickScrollsList = twoPane }
        // 접거나 펼쳐서 한 칸 ↔ 두 칸이 바뀌면 목록 줄 순서가 달라지니 맨 위부터 보여 줘요 (화면 회전처럼 그대로면 위치 유지)
        var lastTwoPane by rememberSaveable { mutableStateOf<Boolean?>(null) }
        LaunchedEffect(twoPane) {
            if (lastTwoPane != null && lastTwoPane != twoPane) listState.scrollToItem(0)
            lastTwoPane = twoPane
        }
        Column(Modifier.fillMaxSize()) {
            // 상태 표시줄 자리 (스크롤해도 파랗게 유지)
            Box(Modifier.fillMaxWidth().background(A.Header).statusBarsPadding())
            if (twoPane) {
                Row(Modifier.weight(1f)) {
                    // 왼쪽: 머리(이름·달성률) + 달력, 따로 스크롤
                    Column(
                        Modifier
                            .width(leftWidth)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 20.dp),
                    ) {
                        HeaderA(today, selectedDate, dayStatsTodos, monthProgress, name, intro, onProfile = { profileOpen = true }, onRoutineAdd = { routineAddOpen = true }, onRoutineList = { routineListOpen = true }, onFootball = if (footballOn) ({ matchAddOpen = true }) else null, routineAlert = routineAlert, onArchive = { archiveOpen = true }, archiveCount = archiveCount)
                        calendarCard()
                    }
                    VerticalDivider(color = A.Divider)
                    // 오른쪽: 고른 날의 할 일 목록
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        LazyColumn(
                            Modifier
                                .fillMaxSize()
                                .imePadding()
                                .todoDragContainer(drag, { currentOrder }, { currentGroups }),
                            state = listState,
                            contentPadding = PaddingValues(top = 8.dp, bottom = 188.dp),
                        ) {
                            todoItems()
                        }
                        floatingButtons()
                    }
                }
            } else {
                Box(Modifier.weight(1f)) {
                    // 아래 여백: + 버튼과 맨 위로/맨 아래로 버튼 아래까지 끝 항목을 올려 볼 수 있게
                    LazyColumn(
                        Modifier
                            .fillMaxSize()
                            .imePadding()
                            .todoDragContainer(drag, { currentOrder }, { currentGroups }),
                        state = listState,
                        contentPadding = PaddingValues(bottom = 188.dp),
                    ) {
                        item(key = "header") {
                            HeaderA(today, selectedDate, dayStatsTodos, monthProgress, name, intro, onProfile = { profileOpen = true }, onRoutineAdd = { routineAddOpen = true }, onRoutineList = { routineListOpen = true }, onFootball = if (footballOn) ({ matchAddOpen = true }) else null, routineAlert = routineAlert, onArchive = { archiveOpen = true }, archiveCount = archiveCount)
                        }
                        item(key = "calendar") { calendarCard() }
                        todoItems()
                    }
                    floatingButtons()
                }
            }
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
            startPage = optionsPage,
            onEdit = {
                // 새 창 대신 목록의 그 카드에서 바로 고쳐요
                optionsId = null
                closeAdd()
                editText = options.title
                editingId = options.id
            },
            onDismiss = { optionsId = null },
            // 보통 할 일만 보관함으로 (루틴·경기·여행 준비·캘린더 일정은 빼요)
            canArchive = options.routineId == null && options.tripId == null && !options.calendarOnly && matchByTodoAll[options.id] == null,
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

    if (profileOpen) ProfileSheet(vm, LookA) { profileOpen = false }
    if (matchAddOpen && footballOn) MatchAddSheet(vm) { matchAddOpen = false }
    val resultTodo = dayTodos.firstOrNull { it.id == resultTodoId }
    val resultMatch = resultTodo?.let { matchByTodo[it.id] }
    if (resultTodo != null && resultMatch != null) {
        MatchResultSheet(vm, resultMatch, resultTodo) { resultTodoId = null }
    }
    if (routineAddOpen) RoutineAddSheet(categories, sundayFirst, onAdd = vm::addRoutine, onDismiss = { routineAddOpen = false })
    if (routineListOpen) {
        RoutineListSheet(
            vm = vm,
            categories = categories,
            onAdd = {
                routineListOpen = false
                routineAddOpen = true
            },
            onDismiss = { routineListOpen = false },
        )
    }

    if (archiveOpen) ArchiveSheet(vm, categories, sundayFirst) { archiveOpen = false }
    if (overduePickOpen) {
        OverduePickSheet(
            vm = vm,
            todos = overdue,
            older = overdueOlder,
            categories = categories,
            onDismiss = { overduePickOpen = false },
        )
    }

    if (copyOpen && dayTodos.isNotEmpty()) {
        CopyTodosSheet(
            vm = vm,
            source = selectedDate,
            // 홈에 보이는 순서(카테고리 묶음 → 순서)대로, 숨긴 완료 할 일도 함께
            todos = buildGroups(categories, dayTodos, dayTodos).flatMap { it.todos },
            categories = categories,
            sundayFirst = sundayFirst,
            look = LookA,
            onDismiss = { copyOpen = false },
        )
    }
}

/** 아래 칸을 위로 겹치게 올립니다 (올린 만큼 자리도 줄여서 빈칸이 안 생겨요) */
private fun Modifier.overlapUp(dp: Int) = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val up = dp.dp.roundToPx()
    layout(p.width, (p.height - up).coerceAtLeast(0)) { p.place(0, -up) }
}

/** 파란 헤더: 날짜 줄 / 프로필(동그라미 + 이름) / 한 줄 소개, 오른쪽에 진행 링 */
@Composable
private fun HeaderA(
    today: LocalDate,
    selected: LocalDate,
    dayTodos: List<Todo>,
    month: MonthProgress,
    name: String,
    intro: String,
    onProfile: () -> Unit,
    onRoutineAdd: () -> Unit,
    onRoutineList: () -> Unit,
    onFootball: (() -> Unit)?,
    routineAlert: Boolean = false,
    onArchive: (() -> Unit)? = null,
    archiveCount: Int = 0,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(A.Header),
    ) {
    // 날짜 위 작은 줄: 오른쪽 끝 ☰ (루틴 추가 · 루틴 목록 · 보관함)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .padding(end = 8.dp),
    ) {
        Spacer(Modifier.weight(1f))
        RoutineMenuButton(onAdd = onRoutineAdd, onList = onRoutineList, onFootball = onFootball, alert = routineAlert, onArchive = onArchive, archiveCount = archiveCount)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 0.dp, bottom = 40.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "%d년 %02d월 %02d일 %s".format(today.year, today.monthValue, today.dayOfMonth, today.koDayFull()),
                color = A.HeaderSub,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onProfile)
                    .padding(end = 8.dp),
            ) {
                Avatar(name, 40.dp, Color.White, A.Primary)
                Spacer(Modifier.width(10.dp))
                Text(
                    name.ifBlank { NAME_HINT },
                    color = if (name.isBlank()) Color.White.copy(alpha = 0.7f) else Color.White,
                    fontSize = if (name.isBlank()) 17.sp else 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                intro.ifBlank { INTRO_HINT },
                color = Color.White.copy(alpha = if (intro.isBlank()) 0.65f else 0.92f),
                fontSize = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClick = onProfile),
            )
        }
        Spacer(Modifier.width(8.dp))
        // 달성률: 왼쪽은 고른 날, 오른쪽은 달력에 보이는 달
        val isToday = selected == today
        RateRing(
            done = dayTodos.count { it.isDone },
            total = dayTodos.size,
            label = if (isToday) "오늘" else "${selected.monthValue}/${selected.dayOfMonth}",
            what = if (isToday) "오늘" else "${selected.monthValue}월 ${selected.dayOfMonth}일",
            color = A.Yellow,
        )
        Spacer(Modifier.width(4.dp))
        RateRing(
            done = month.done,
            total = month.total,
            label = "${month.month.monthValue}월",
            what = "${month.month.year}년 ${month.month.monthValue}월",
            color = RateMint,
        )
    }
    }
}

private val RateMint = Color(0xFF63E6BE)

/**
 * 달 이름 옆 동그라미 + : 누르면 일기 추가 / 여행 추가.
 * 일기는 달력이 열려 쓸 날을 고르고(오늘까지만), 여행은 날짜 상관없이 만들어요.
 */
@Composable
private fun AddMenuButton(
    onDiary: () -> Unit,
    onTrip: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (open) A.Primary else A.LightBlue)
                .clickable { open = true }
                .semantics { contentDescription = "일기 추가 또는 여행 추가" },
        ) {
            Text("+", color = if (open) Color.White else A.Primary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = A.Card,
        ) {
            // 일기 추가: 달력이 열려 일기 쓸 날을 골라요 (오늘까지만)
            DropdownMenuItem(
                leadingIcon = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(A.LightBlue),
                    ) { StrokeIcon(IconPaths.EDIT, A.Primary, size = 17.dp) }
                },
                text = {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Text("일기 추가", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
                        Text("날짜를 골라 일기를 써요 (오늘까지)", fontSize = 12.sp, color = A.Sub)
                    }
                },
                onClick = {
                    open = false
                    onDiary()
                },
            )
            DropdownMenuItem(
                leadingIcon = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(A.LightBlue),
                    ) { Text("🧳", fontSize = 15.sp) }
                },
                text = {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Text("여행 추가", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
                        Text("이름과 기간을 정해 여행을 만들어요", fontSize = 12.sp, color = A.Sub)
                    }
                },
                onClick = {
                    open = false
                    onTrip()
                },
            )
        }
    }
}

/** 달성률 동그라미 하나: 가운데 %, 아래 "오늘 2/6" 처럼 이름과 끝낸 수 / 전체 */
@Composable
private fun RateRing(done: Int, total: Int, label: String, what: String, color: Color) {
    val ratio = if (total == 0) 0f else done.toFloat() / total
    val progress by animateFloatAsState(ratio, tween(500), label = "rate")
    val pct = if (total == 0) "–" else "${(ratio * 100).roundToInt()}%"
    val spoken = "$what 달성률 " + (if (total == 0) "할 일 없음" else "${(ratio * 100).roundToInt()}%") + ", ${total}개 중 ${done}개 끝냄"
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(min = 50.dp)
            .clearAndSetSemantics { contentDescription = spoken },
    ) {
        val track = A.RingTrack
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(46.dp)) {
            Canvas(Modifier.size(46.dp)) {
                val stroke = 5.5.dp.toPx()
                val inset = stroke / 2
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                // 0%일 때 둥근 끝이 점처럼 보이지 않게 아무것도 그리지 않아요
                if (done > 0 && progress > 0f) {
                    drawArc(color, -90f, 360f * progress, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
            Text(pct, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            "$label $done/$total",
            color = A.HeaderSub,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * 할 일 카드: 체크 + (★) 제목 + 하위 할 일 배지 / 알람 / 메모 / 하위 할 일 / 인증 사진(큰 사진, 따로 한 줄).
 * 카드를 누르면 옵션 시트 (지우기도 옵션의 '삭제하기'에서만, 잘못 눌러 바로 지워지지 않게).
 */
@Composable
private fun TodoCardA(
    todo: Todo,
    lifted: Boolean,
    subs: List<Subtask>,
    color: Color,
    match: Match?,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onToggleSub: (Subtask) -> Unit,
    onAddSub: () -> Unit,
    modifier: Modifier = Modifier,
    editing: InlineEdit? = null,
) {
    val shape = RoundedCornerShape(16.dp)
    val memo = todo.memoLines()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = if (lifted) 1.03f else 1f
                scaleX = s
                scaleY = s
            }
            .shadow(if (lifted) 14.dp else 3.dp, shape, ambientColor = Color(0x402B4ACB), spotColor = Color(0x402B4ACB))
            .clip(shape)
            .background(A.Card)
            .clickable(onClick = onOpen)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.Top, modifier = Modifier.heightIn(min = 32.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (todo.isDone) color else Color.Transparent)
                    .border(2.5.dp, color, CircleShape)
                    .clickable(onClick = onToggle),
            ) {
                if (todo.isDone) Text("✓", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f).padding(top = 2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        if (todo.starred) {
                            Text("★ ", fontSize = 15.sp, color = Color(0xFFE67700))
                        }
                        if (editing != null) {
                            // 그 자리에서 제목 고치기: 완료를 누르면 저장
                            val focus = remember { FocusRequester() }
                            LaunchedEffect(Unit) {
                                delay(120)
                                runCatching { focus.requestFocus() }
                            }
                            HintField(
                                value = editing.text,
                                onValueChange = editing.onText,
                                hint = "무엇을 할까요?",
                                textColor = A.Text,
                                hintColor = A.Sub,
                                cursorColor = color,
                                focusRequester = focus,
                                onDone = editing.onDone,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(A.Bg)
                                    .border(1.5.dp, color.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        } else {
                            Text(
                                todo.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = A.Text,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            ScoreBadge(match)
                            SubsBadge(subs, color)
                        }
                    }
                    // 알람 시각은 제목 줄 오른쪽 끝에
                    if (editing == null) AlarmTag(todo)
                }
                TripTagLine(todo)
                MatchRoundTag(match)
                memo.forEach { line ->
                    Text(
                        "· $line",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = A.Memo,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                if (subs.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    SubtaskList(subs, color, A.Text, A.Text, onToggleSub)
                    Text(
                        "+ 하위 할 일 추가",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = A.Sub,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onAddSub)
                            .padding(vertical = 4.dp),
                    )
                }
            }
        }
        if (todo.photo != null) {
            Spacer(Modifier.height(10.dp))
            PhotoBlock(todo.photo, Modifier.padding(start = 38.dp))
        }
    }
}

/** 카드에서 그 자리에서 제목 고치기 상태 */
private class InlineEdit(val text: String, val onText: (String) -> Unit, val onDone: () -> Unit)

/** 묶음 제목줄: 알약(색 점 + 이름) + "완료/전체" + 접기 화살표 + 오른쪽 + 버튼. 이름 쪽을 누르면 접고 펼쳐요 */
@Composable
private fun GroupHeaderA(
    name: String,
    count: String,
    fg: Color,
    bg: Color,
    collapsed: Boolean,
    onToggle: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    lifted: Boolean = false,
) {
    // 꾹 눌러 끄는 중이면 카드처럼 떠 보이게 (바탕·그림자, 조금 크게). 높이는 그대로라 목록이 흔들리지 않아요
    val lift by animateFloatAsState(if (lifted) 1f else 0f, tween(120), label = "headLift")
    val card = RoundedCornerShape(18.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (lift > 0f) {
                    Modifier
                        .graphicsLayer {
                            scaleX = 1f + 0.03f * lift
                            scaleY = 1f + 0.03f * lift
                        }
                        .shadow((14 * lift).dp, card, clip = false)
                        .clip(card)
                        .background(A.Card.copy(alpha = lift))
                        .padding(horizontal = (6 * lift).dp)
                } else {
                    Modifier
                },
            ),
    ) {
        val arrowColor = A.Sub
    val arrow by animateFloatAsState(if (collapsed) -90f else 0f, tween(180), label = "fold")
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onToggle)
                .semantics { contentDescription = "$name ${if (collapsed) "펼치기" else "접기"}" },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(bg)
                    .padding(horizontal = 12.dp),
            ) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(fg),
                )
                Spacer(Modifier.width(7.dp))
                Text(name, color = fg, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.width(8.dp))
            Text(count, color = A.Sub, fontSize = 13.sp)
            Spacer(Modifier.width(4.dp))
            // 펼침 ▾ / 접힘 ▸
            Canvas(
                Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = arrow },
            ) {
                val w = size.width
                val sw = 2.dp.toPx()
                drawLine(arrowColor, Offset(w * 0.3f, w * 0.4f), Offset(w * 0.5f, w * 0.6f), sw, StrokeCap.Round)
                drawLine(arrowColor, Offset(w * 0.5f, w * 0.6f), Offset(w * 0.7f, w * 0.4f), sw, StrokeCap.Round)
            }
            Spacer(Modifier.weight(1f))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(fg)
                .clickable(onClick = onAdd),
        ) {
            Text("+", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/**
 * 그 자리에서 할 일 추가: 묶음 맨 아래에 뜨는 입력칸. 카테고리는 그 묶음으로 정해져요.
 * 완료(엔터)나 "추가"를 누르면 넣고 입력칸은 그대로 열려 있어 이어서 적을 수 있어요. 빈 칸에서 완료하면 닫혀요.
 * 메모는 여기서 쓰지 않고, 할 일을 누른 뒤 "메모 쓰기"에서 적어요.
 */
@Composable
internal fun InlineAddA(
    text: String,
    onText: (String) -> Unit,
    color: Color,
    onAdd: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focus.requestFocus() }
    }
    val shape = RoundedCornerShape(16.dp)
    val submit = { if (text.isNotBlank()) onAdd() else onClose() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .shadow(3.dp, shape, ambientColor = Color(0x402B4ACB), spotColor = Color(0x402B4ACB))
            .clip(shape)
            .background(A.Card)
            .border(1.5.dp, color.copy(alpha = 0.5f), shape)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .border(2.5.dp, color.copy(alpha = 0.45f), CircleShape),
        )
        Spacer(Modifier.width(14.dp))
        HintField(
            value = text,
            onValueChange = onText,
            hint = "할 일 입력",
            textColor = A.Text,
            hintColor = A.Sub,
            cursorColor = color,
            focusRequester = focus,
            onDone = { submit() },
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp),
        )
        Text(
            if (text.isBlank()) "닫기" else "추가",
            color = if (text.isBlank()) A.Sub else color,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(CircleShape)
                .clickable { submit() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

/** 빈 화면: 연한 파랑 메모 그림 */
@Composable
private fun EmptyA(modifier: Modifier = Modifier) {
    Column(
        modifier.padding(bottom = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(Modifier.size(width = 84.dp, height = 100.dp)) {
            val r = CornerRadius(14.dp.toPx())
            drawRoundRect(dk(Color(0xFFDDE3FB), Color(0xFF262E52)), cornerRadius = r)
            val left = 16.dp.toPx()
            val lineH = 6.dp.toPx()
            listOf(0.62f, 0.5f, 0.62f, 0.38f).forEachIndexed { i, frac ->
                drawRoundRect(
                    dk(Color(0xFFB9C5F5), Color(0xFF3B4A86)),
                    topLeft = Offset(left, 22.dp.toPx() + i * 17.dp.toPx()),
                    size = Size(size.width * frac, lineH),
                    cornerRadius = CornerRadius(lineH / 2),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "이 날은 비어 있어요.\n+ 를 눌러 추가해 보세요",
            color = A.Sub,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp,
        )
    }
}


@Composable
private fun SheetLabel(text: String) {
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = A.Sub)
    Spacer(Modifier.height(8.dp))
}

/** 제목 입력칸 (2dp 파란 테두리) */
private val titleFieldModifier
    @Composable get() = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(A.Bg)
        .border(2.dp, A.Primary, RoundedCornerShape(14.dp))
        .padding(horizontal = 16.dp, vertical = 15.dp)

/** 메모 입력칸 (배경 #F3F4FB) */
private val memoFieldModifier
    @Composable get() = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(A.Bg)
        .padding(horizontal = 16.dp, vertical = 13.dp)

@Composable
private fun PrimaryButtonA(text: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = A.Primary,
            disabledContainerColor = A.Primary.copy(alpha = 0.35f),
            disabledContentColor = Color.White,
        ),
        modifier = modifier.height(52.dp),
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

/** 할 일을 누르면 열리는 "할 일 자세히" 시트: 제목·메모·카테고리 고치기, 삭제 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DetailSheetA(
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
    val close = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }
    // 열리면 제목 칸에 바로 키보드를 띄워요 (글자 끝에 커서)
    val titleFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(250)
        runCatching { titleFocus.requestFocus() }
    }
    // 카테고리는 여기서 고르지 않아요 (할 일을 누른 뒤 '카테고리 바꾸기'에서)
    val save = {
        if (title.isNotBlank()) {
            onSave(title, memo, todo.categoryId)
            close()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            Text("할 일 자세히", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
            Spacer(Modifier.height(16.dp))
            HintField(
                value = title,
                onValueChange = { title = it },
                hint = "무엇을 할까요?",
                textColor = A.Text,
                hintColor = A.Sub,
                cursorColor = A.Primary,
                // 키보드의 "완료"를 누르면 바로 저장하고 닫아요
                onDone = { save() },
                focusRequester = titleFocus,
                modifier = titleFieldModifier,
            )
            Spacer(Modifier.height(18.dp))
            SheetLabel("메모")
            HintField(
                value = memo,
                onValueChange = { memo = it },
                hint = "한 줄에 하나씩 적으면 할 일 아래에 목록처럼 보여요",
                textColor = A.Text,
                hintColor = A.Sub,
                cursorColor = A.Primary,
                lines = 4,
                fontSize = 15,
                modifier = memoFieldModifier,
            )
            Spacer(Modifier.height(22.dp))
            Row {
                OutlinedButton(
                    onClick = {
                        onDelete()
                        close()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, DangerRed.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .width(96.dp)
                        .height(52.dp),
                ) {
                    Text("삭제", color = DangerRed, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                PrimaryButtonA("저장", title.isNotBlank(), Modifier.weight(1f)) { save() }
            }
        }
    }
}

// ───────────────────────── 꾹 눌러 옮기기 ─────────────────────────

/** 목록에서 묶음 제목 칸의 키 */
private val TodoGroup.key: String get() = "h-${category?.id ?: "none"}"

/** 끄는 동안의 순서(제목 키와 할 일 id)대로 묶음을 다시 짜요. 개수(완료/전체)도 옮긴 만큼 고쳐요. */
/** 카테고리 제목을 끄는 동안: 제목 키 순서대로 묶음을 줄 세워요 ("분류 없음"·새 묶음은 뒤에 그대로) */
private fun reorderGroups(groups: List<TodoGroup>, keys: List<String>): List<TodoGroup> {
    val rank = keys.withIndex().associate { (i, k) -> k to i }
    return groups.sortedBy { rank[it.key] ?: Int.MAX_VALUE }
}

private fun regroup(groups: List<TodoGroup>, order: List<Any>, visible: List<Todo>): List<TodoGroup> {
    val byId = visible.associateBy { it.id }
    val byKey = groups.associateBy { it.key }
    val result = mutableListOf<TodoGroup>()
    var head: TodoGroup? = null
    val todos = mutableListOf<Todo>()
    fun flush() {
        val g = head ?: return
        val now = todos.toList()
        result += TodoGroup(
            g.category,
            now,
            done = g.done - g.todos.count { it.isDone } + now.count { it.isDone },
            total = g.total - g.todos.size + now.size,
        )
        todos.clear()
    }
    order.forEach { k ->
        when (k) {
            is String -> {
                flush()
                head = byKey[k]
            }
            is Long -> byId[k]?.let { todos += it }
        }
    }
    flush()
    // 끄는 동안 새로 생긴 묶음은 뒤에 그대로
    return result + groups.filter { g -> result.none { it.key == g.key } }
}

/** 놓은 자리: 그 묶음의 할 일 id 순서와 카테고리 id (분류 없음이면 null) */
private fun dropResult(order: List<Any>, movedId: Long, groups: List<TodoGroup>): Pair<List<Long>, Long?>? {
    val at = order.indexOf(movedId)
    if (at < 0) return null
    val headAt = (at downTo 0).firstOrNull { order[it] is String } ?: return null
    val headKey = order[headAt] as String
    val group = groups.firstOrNull { it.key == headKey } ?: return null
    val ids = order.drop(headAt + 1).takeWhile { it is Long }.map { it as Long }
    return ids to group.category?.id
}
