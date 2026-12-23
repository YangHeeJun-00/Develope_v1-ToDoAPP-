package com.example.todo.ui.a

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.data.Category
import com.example.todo.data.Todo
import com.example.todo.data.alarmText
import com.example.todo.data.memoLines
import com.example.todo.ui.ColorDot
import com.example.todo.ui.MovePickerCalendar
import com.example.todo.ui.OVERDUE_DAYS
import com.example.todo.ui.PickCircle
import com.example.todo.ui.TodoGroup
import com.example.todo.ui.TodoViewModel
import com.example.todo.ui.UNCATEGORIZED
import com.example.todo.ui.buildGroups
import com.example.todo.ui.byId
import com.example.todo.ui.doneHaptic
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.DangerRed
import com.example.todo.ui.theme.LookA
import com.example.todo.ui.theme.dk
import kotlinx.coroutines.launch
import java.time.LocalDate

/** 밀린 할 일 알림 색 (주황) */
private val OverdueFg = Color(0xFFE8590C)

// ────────────────────────────── 보관함 ──────────────────────────────

/**
 * 0.5.24 보관함: 홈 ☰ 메뉴에서 열어요.
 * 카테고리를 홈 순서대로 모두 보여 주고(비어 있어도), 묶음마다 + 로 홈의 '할 일 추가'처럼 바로 적어 넣어요.
 * 입력칸 바깥을 누르면 적던 글자는 버리고 닫아요 (홈과 같은 규칙).
 * 할 일을 누르면 날짜 정하기(오늘 / 내일 / 달력) → 그날 할 일로 옮겨져요. 끝낸 것은 아래에 접어 둬요.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ArchiveSheet(
    vm: TodoViewModel,
    categories: List<Category>,
    sundayFirst: Boolean,
    onDismiss: () -> Unit,
) {
    val items by vm.archived.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val view = LocalView.current
    val keyboard = LocalSoftwareKeyboardController.current
    // 입력칸을 연 묶음 ("h-3", 분류 없음 "h-none"), 날짜를 고르는 할 일, 메뉴를 연 할 일
    var addingKey by rememberSaveable { mutableStateOf<String?>(null) }
    var addText by rememberSaveable { mutableStateOf("") }
    var pickFor by rememberSaveable { mutableStateOf<Long?>(null) }
    var menuFor by remember { mutableStateOf<Long?>(null) }
    var doneOpen by rememberSaveable { mutableStateOf(false) }
    var addBounds by remember { mutableStateOf<Rect?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var closedByTap by remember { mutableStateOf<Pair<String, Long>?>(null) }

    val closeAdd = {
        addingKey = null
        addText = ""
        addBounds = null
        keyboard?.hide()
        Unit
    }
    val openAdd = { key: String ->
        // 바깥 누르기로 방금 닫힌 그 + 를 누른 거면 다시 열지 않아요 (= 한 번 더 눌러 닫기)
        val justClosed = closedByTap?.let { (k, t) -> k == key && System.currentTimeMillis() - t < 600 } == true
        closedByTap = null
        when {
            justClosed -> Unit
            addingKey == key -> closeAdd()
            else -> {
                addingKey = key
                addText = ""
            }
        }
    }

    val undone = items.filterNot { it.isDone }
    val done = items.filter { it.isDone }
    val groups = buildGroups(categories, undone, undone).ifEmpty { listOf(TodoGroup(null, emptyList(), 0, 0)) }
    val picking = items.firstOrNull { it.id == pickFor }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = A.Bg,
        shape = RoundedCornerShape(topStart = LookA.sheetCorner.dp, topEnd = LookA.sheetCorner.dp),
    ) {
        Column(
            Modifier
                .onGloballyPositioned { origin = it.positionInRoot() }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val key = addingKey ?: return@awaitEachGesture
                        if (addBounds?.contains(origin + down.position) == true) return@awaitEachGesture
                        closedByTap = key to System.currentTimeMillis()
                        closeAdd()
                    }
                }
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
                .navigationBarsPadding(),
        ) {
            if (picking != null) {
                // 날짜 정하기: 달력에서 고르면 그날 할 일로 꺼내요
                Text(
                    "‹ 보관함",
                    color = A.Primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { pickFor = null }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "'${picking.title}' 언제 할까요?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = A.Text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(A.Card)
                        .padding(8.dp),
                ) {
                    MovePickerCalendar(
                        current = LocalDate.now(),
                        today = LocalDate.now(),
                        sundayFirst = sundayFirst,
                        look = LookA,
                        todosBetween = vm::todosBetween,
                        onPick = { d ->
                            vm.unarchive(picking, d)
                            pickFor = null
                        },
                    )
                }
            } else {
                Text("보관함", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = A.Text, modifier = Modifier.padding(horizontal = 4.dp))
                Spacer(Modifier.height(4.dp))
                Text(
                    "날짜를 정하지 않은 할 일을 카테고리별로 모아 둬요. 할 일을 눌러 날짜를 정하면 그날 할 일로 옮겨져요.",
                    fontSize = 13.sp,
                    color = A.Sub,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Spacer(Modifier.height(14.dp))

                groups.forEachIndexed { gi, g ->
                    val key = "h-${g.category?.id ?: "none"}"
                    val (fg, bg) = A.cat(g.category?.colorIndex)
                    ArchiveGroupHeader(
                        name = g.category?.name ?: UNCATEGORIZED,
                        count = g.todos.size,
                        fg = fg,
                        bg = bg,
                        onAdd = { openAdd(key) },
                        modifier = Modifier.padding(top = if (gi == 0) 0.dp else 16.dp),
                    )
                    if (g.todos.isEmpty() && addingKey != key) {
                        Text(
                            "+ 를 눌러 날짜 없이 적어 둘 수 있어요",
                            fontSize = 12.sp,
                            color = A.Sub,
                            modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                        )
                    }
                    g.todos.forEach { t ->
                        ArchiveRow(
                            todo = t,
                            color = fg,
                            menuOpen = menuFor == t.id,
                            onToggle = {
                                view.doneHaptic()
                                vm.toggleDone(t)
                            },
                            onOpen = { menuFor = t.id },
                            onMenuDismiss = { menuFor = null },
                            onToday = {
                                menuFor = null
                                vm.unarchive(t, LocalDate.now())
                            },
                            onTomorrow = {
                                menuFor = null
                                vm.unarchive(t, LocalDate.now().plusDays(1))
                            },
                            onCalendar = {
                                menuFor = null
                                closeAdd()
                                pickFor = t.id
                            },
                            onDelete = {
                                menuFor = null
                                vm.deleteTodo(t)
                            },
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    if (addingKey == key) {
                        InlineAddA(
                            text = addText,
                            onText = { addText = it },
                            color = fg,
                            onAdd = {
                                vm.addArchived(addText, g.category?.id)
                                addText = ""
                            },
                            onClose = closeAdd,
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .onGloballyPositioned { addBounds = it.boundsInRoot() },
                        )
                    }
                }

                // 끝낸 것: 접어 두고, 펼치면 체크를 풀거나 지울 수 있어요 (통계에는 안 들어가요)
                if (done.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    val arrow by animateFloatAsState(if (doneOpen) 0f else -90f, tween(180), label = "doneFold")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { doneOpen = !doneOpen }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                    ) {
                        Text("끝낸 것 ${done.size}개", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = A.Sub)
                        Spacer(Modifier.width(4.dp))
                        val arrowColor = A.Sub
                        Canvas(Modifier.size(18.dp).graphicsLayer { rotationZ = arrow }) {
                            val w = size.width
                            val sw = 2.dp.toPx()
                            drawLine(arrowColor, Offset(w * 0.3f, w * 0.4f), Offset(w * 0.5f, w * 0.6f), sw, StrokeCap.Round)
                            drawLine(arrowColor, Offset(w * 0.5f, w * 0.6f), Offset(w * 0.7f, w * 0.4f), sw, StrokeCap.Round)
                        }
                    }
                    if (doneOpen) {
                        done.forEach { t ->
                            val (fg, _) = A.cat(categories.byId(t.categoryId)?.colorIndex)
                            DoneRow(
                                todo = t,
                                color = fg,
                                onToggle = { vm.toggleDone(t) },
                                onDelete = { vm.deleteTodo(t) },
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 보관함 카테고리 제목: 색 칩 + 개수, 오른쪽에 + */
@Composable
private fun ArchiveGroupHeader(name: String, count: Int, fg: Color, bg: Color, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(bg)
                .padding(horizontal = 12.dp),
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(fg))
            Spacer(Modifier.width(7.dp))
            Text(name, color = fg, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        }
        if (count > 0) {
            Spacer(Modifier.width(8.dp))
            Text("$count", color = A.Sub, fontSize = 13.sp)
        }
        Spacer(Modifier.weight(1f))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(fg)
                .clickable(onClick = onAdd),
        ) {
            Text("+", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/** 보관함 할 일 한 줄: 체크 · 제목(메모 첫 줄, 알람 시각) · '날짜 정하기'. 누르면 오늘 / 내일 / 달력 / 지우기 */
@Composable
private fun ArchiveRow(
    todo: Todo,
    color: Color,
    menuOpen: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onMenuDismiss: () -> Unit,
    onToday: () -> Unit,
    onTomorrow: () -> Unit,
    onCalendar: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    val memo = todo.memoLines().firstOrNull()
    val alarm = todo.alarmText()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(A.Card)
            .clickable(onClick = onOpen)
            .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .border(2.5.dp, color, CircleShape)
                .clickable(onClick = onToggle),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(todo.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = A.Text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val sub = listOfNotNull(memo?.let { "· $it" }, alarm?.let { "🔔 $it" }).joinToString("  ")
            if (sub.isNotEmpty()) {
                Text(sub, fontSize = 12.sp, color = A.Sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(8.dp))
        Box {
            Text(
                "날짜 정하기",
                color = A.Primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(A.LightBlue)
                    .clickable(onClick = onOpen)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = onMenuDismiss,
                shape = RoundedCornerShape(16.dp),
                containerColor = A.Card,
            ) {
                MenuLine("오늘", A.Text, onToday)
                MenuLine("내일", A.Text, onTomorrow)
                MenuLine("달력에서 고르기", A.Text, onCalendar)
                MenuLine("지우기", DangerRed, onDelete)
            }
        }
    }
}

@Composable
private fun MenuLine(label: String, color: Color, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = color) },
        onClick = onClick,
    )
}

/** 끝낸 보관함 할 일: 채운 체크(누르면 풀기) · 줄 그은 제목 · 지우기 */
@Composable
private fun DoneRow(todo: Todo, color: Color, onToggle: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(A.Card.copy(alpha = 0.6f))
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.7f))
                .clickable(onClick = onToggle),
        ) {
            Text("✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            todo.title,
            fontSize = 14.sp,
            color = A.Sub,
            textDecoration = TextDecoration.LineThrough,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            "지우기",
            color = DangerRed,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onDelete)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}

// ────────────────────────────── 밀린 할 일 ──────────────────────────────

/**
 * 0.5.24 밀린 할 일 알림: 오늘을 보고 있을 때 홈 맨 위(할 일 제목 위)에 떠요.
 * 오늘로 옮기기(모두) / 골라서 / 넘기기(오늘은 다시 안 보여요).
 */
@Composable
internal fun OverdueBanner(
    todos: List<Todo>,
    onAllToday: () -> Unit,
    onPick: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val names = todos.take(3).joinToString(" · ") { it.title }
    val more = todos.size - 3
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(dk(Color(0xFFFFF4E6), Color(0xFF3A2A1A)))
            .border(1.dp, OverdueFg.copy(alpha = 0.35f), shape)
            .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("⏰ 밀린 할 일 ", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
            Text("${todos.size}개", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = OverdueFg)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            if (more > 0) "$names 외 ${more}개" else names,
            fontSize = 13.sp,
            color = A.Sub,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 6.dp),
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "오늘로 옮기기",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(OverdueFg)
                    .clickable(onClick = onAllToday)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
            Text(
                "골라서",
                color = OverdueFg,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(A.Card)
                    .border(1.dp, OverdueFg.copy(alpha = 0.5f), CircleShape)
                    .clickable(onClick = onPick)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(
                "넘기기",
                color = A.Sub,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
    }
}

/**
 * 밀린 할 일 골라서: 지난 7일 동안 끝내지 못한 할 일을 골라 오늘 / 내일로 옮기거나 지워요.
 * 7일보다 오래된 것은 개수만 글로 알려 줘요. 다 정리하면 창이 닫혀요.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OverduePickSheet(
    vm: TodoViewModel,
    todos: List<Todo>,
    older: Int,
    categories: List<Category>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var picked by rememberSaveable { mutableStateOf(listOf<Long>()) }
    var confirmDelete by remember { mutableStateOf(false) }
    val chosen = todos.filter { it.id in picked }
    val close = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }
    // 고른 것을 다 옮기거나 지워서 남은 게 없으면 닫아요
    var acted by remember { mutableStateOf(false) }
    LaunchedEffect(todos.isEmpty(), acted) {
        if (acted && todos.isEmpty()) close()
    }
    val today = LocalDate.now()
    val act = { block: (List<Todo>) -> Unit ->
        block(chosen)
        picked = emptyList()
        acted = true
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = LookA.sheetCorner.dp, topEnd = LookA.sheetCorner.dp),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
                .navigationBarsPadding(),
        ) {
            Text("밀린 할 일", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
            Spacer(Modifier.height(4.dp))
            Text(
                "지난 ${OVERDUE_DAYS}일 동안 끝내지 못한 할 일이에요. 골라서 오늘이나 내일로 옮기거나 지울 수 있어요.",
                fontSize = 13.sp,
                color = A.Sub,
            )
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("고른 할 일 ", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = A.Sub)
                Text("${chosen.size}/${todos.size}", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = A.Primary)
                Spacer(Modifier.weight(1f))
                val all = todos.isNotEmpty() && chosen.size == todos.size
                Text(
                    if (all) "모두 풀기" else "모두 고르기",
                    color = A.Primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { picked = if (all) emptyList() else todos.map { it.id } }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            todos.forEach { t ->
                val on = t.id in picked
                val category = categories.byId(t.categoryId)
                val d = LocalDate.ofEpochDay(t.date)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { picked = if (on) picked - t.id else picked + t.id }
                        .padding(horizontal = 4.dp, vertical = 9.dp),
                ) {
                    PickCircle(on, LookA)
                    Spacer(Modifier.width(12.dp))
                    ColorDot(LookA.cat(category?.colorIndex), 8.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        t.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (on) A.Text else A.Sub,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("${d.monthValue}/${d.dayOfMonth}", fontSize = 12.sp, color = A.Sub)
                }
            }
            if (older > 0) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "${OVERDUE_DAYS}일보다 더 오래된 것 ${older}개는 여기 안 보여요. 달력에서 그날을 눌러 정리할 수 있어요.",
                    fontSize = 12.sp,
                    color = A.Sub,
                )
            }
            Spacer(Modifier.height(16.dp))
            val ready = chosen.isNotEmpty()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PickAction("오늘로", ready, Color.White, A.Primary, Modifier.weight(1f)) { act { vm.moveAll(it, today) } }
                PickAction("내일로", ready, A.Primary, A.LightBlue, Modifier.weight(1f)) { act { vm.moveAll(it, today.plusDays(1)) } }
                PickAction("지우기", ready, DangerRed, dk(Color(0xFFFDEDF2), Color(0xFF3B1F2B)), Modifier.weight(1f)) { confirmDelete = true }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = A.Card,
            title = { Text("고른 할 일 ${chosen.size}개를 지울까요?", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = A.Text) },
            text = { Text("지운 할 일은 되돌릴 수 없어요.", fontSize = 14.sp, color = A.Sub) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    act { vm.deleteAll(it) }
                }) { Text("지우기", color = DangerRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("취소", color = A.Sub) }
            },
        )
    }
}

@Composable
private fun PickAction(label: String, enabled: Boolean, fg: Color, bg: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) bg else bg.copy(alpha = 0.4f))
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (enabled) fg else fg.copy(alpha = 0.5f))
    }
}
