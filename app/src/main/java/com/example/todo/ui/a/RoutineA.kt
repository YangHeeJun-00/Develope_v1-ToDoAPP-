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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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

/** 홈 머리 맨 위 오른쪽 ☰ : 누르면 루틴 추가 / 루틴 목록 */
@Composable
internal fun RoutineMenuButton(onAdd: () -> Unit, onList: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable { open = true }
                .semantics { contentDescription = "메뉴: 루틴 추가" },
        ) {
            Canvas(Modifier.size(20.dp)) {
                val sw = 2.2.dp.toPx()
                listOf(0.25f, 0.5f, 0.75f).forEach { f ->
                    drawLine(Color.White, Offset(size.width * 0.1f, size.height * f), Offset(size.width * 0.9f, size.height * f), sw, StrokeCap.Round)
                }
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
                        Text("만든 루틴을 보고 지워요", fontSize = 12.sp, color = A.Sub)
                    }
                },
                onClick = {
                    open = false
                    onList()
                },
            )
        }
    }
}

/** 루틴 추가 시트: 이름, 반복 요일, 카테고리, 시각(선택) */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun RoutineAddSheet(
    categories: List<Category>,
    onAdd: (String, Long?, Int, Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var title by rememberSaveable { mutableStateOf("") }
    var days by rememberSaveable { mutableIntStateOf(Routine.ALL_DAYS) }
    var categoryId by rememberSaveable { mutableStateOf(categories.firstOrNull()?.id) }
    var useTime by rememberSaveable { mutableStateOf(false) }
    var minute by rememberSaveable { mutableIntStateOf(9 * 60) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(200)
        runCatching { focus.requestFocus() }
    }
    val ok = title.isNotBlank() && days != 0
    val close = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }
    val submit = {
        if (ok) {
            onAdd(title, categoryId, days, if (useTime) minute else null)
            close()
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
}

/** 루틴 목록 시트: 만든 루틴과 지우기 (이미 생긴 할 일은 남아요) */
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
            Text("루틴을 지워도 이미 생긴 할 일은 그대로 남아요", fontSize = 12.sp, color = A.Sub)
            Spacer(Modifier.height(12.dp))
            if (routines.isEmpty()) {
                Text("아직 루틴이 없어요", fontSize = 15.sp, color = A.Sub, modifier = Modifier.padding(vertical = 16.dp))
            }
            routines.forEachIndexed { i, r ->
                if (i > 0) HorizontalDivider(color = A.Divider)
                val (fg, _) = A.cat(categories.firstOrNull { it.id == r.categoryId }?.colorIndex)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(fg))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        Text(r.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val time = r.alarmMinute?.let { " · %02d:%02d".format(it / 60, it % 60) }.orEmpty()
                        Text(routineDaysText(r.days) + time, fontSize = 13.sp, color = A.Sub)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { vm.deleteRoutine(r) }
                            .semantics { contentDescription = "${r.title} 루틴 지우기" },
                    ) { Text("✕", color = A.Sub, fontSize = 16.sp) }
                }
            }
        }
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
