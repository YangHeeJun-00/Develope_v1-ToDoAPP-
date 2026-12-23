package com.example.todo.ui

import android.content.Context
import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todo.data.Category
import com.example.todo.data.Todo
import com.example.todo.ui.theme.Look
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * 다른 날에 복사할 날짜 고르기: 바로 고르기 칩(내일 / 다음 7일 / 매주 같은 요일 4번) + 여러 날을 고르는 달력.
 * 고른 날은 아래에 글로 다시 보여 줘요.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CopyDatesSection(
    source: LocalDate,
    selected: Set<LocalDate>,
    sundayFirst: Boolean,
    look: Look,
    todosBetween: (LocalDate, LocalDate) -> Flow<Map<LocalDate, List<Todo>>>,
    onChange: (Set<LocalDate>) -> Unit,
) {
    val quick = listOf(
        "내일" to listOf(source.plusDays(1)),
        "다음 7일" to (1L..7L).map { source.plusDays(it) },
        "매주 ${source.koDayShort()} 4번" to (1L..4L).map { source.plusWeeks(it) },
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        quick.forEach { (label, days) ->
            val on = selected.containsAll(days)
            QuickChip(label, on, look) { onChange(if (on) selected - days.toSet() else selected + days) }
        }
        if (selected.isNotEmpty()) {
            QuickChip("모두 지우기", false, look, quiet = true) { onChange(emptySet()) }
        }
    }
    Spacer(Modifier.height(10.dp))
    CopyPickerCalendar(
        source = source,
        today = LocalDate.now(),
        selected = selected,
        sundayFirst = sundayFirst,
        look = look,
        todosBetween = todosBetween,
        onToggle = { d -> onChange(if (d in selected) selected - d else selected + d) },
    )
    Spacer(Modifier.height(8.dp))
    Text(
        if (selected.isEmpty()) {
            "날짜를 누를 때마다 골라지고 풀려요. 여러 날을 고를 수 있어요."
        } else {
            "고른 날 ${selected.size}일 · ${copyDatesText(selected)}"
        },
        fontSize = 12.sp,
        color = if (selected.isEmpty()) look.sub else look.primary,
        fontWeight = if (selected.isEmpty()) FontWeight.Normal else FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** "12월 12일, 12월 19일, 12월 26일 외 2일" (앞에서 네 날까지) */
fun copyDatesText(dates: Collection<LocalDate>): String {
    val sorted = dates.sorted()
    val head = sorted.take(4).joinToString(", ") { "${it.monthValue}월 ${it.dayOfMonth}일" }
    return if (sorted.size > 4) "$head 외 ${sorted.size - 4}일" else head
}

/** 복사한 뒤 아래에 잠깐 뜨는 알림 */
fun Context.toastCopied(todoCount: Int, dayCount: Int) {
    val text = if (todoCount == 1) "${dayCount}일에 복사했어요" else "할 일 ${todoCount}개를 ${dayCount}일에 복사했어요"
    Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}

@Composable
private fun QuickChip(label: String, on: Boolean, look: Look, quiet: Boolean = false, onClick: () -> Unit) {
    Text(
        label,
        color = when {
            on -> Color.White
            quiet -> look.sub
            else -> look.primary
        },
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (on) look.primary else look.card)
            .border(1.dp, if (on) look.primary else look.divider, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}

/** 복사 시트의 큰 파란 버튼 */
@Composable
fun CopyButton(text: String, enabled: Boolean, look: Look, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = look.primary,
            disabledContainerColor = look.primary.copy(alpha = 0.35f),
            disabledContentColor = Color.White,
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * 홈 "할 일" 제목 옆 '복사'를 누르면 열리는 시트: 그날 할 일 중 복사할 것을 고르고(처음엔 모두),
 * 복사할 날짜를 여러 개 골라 한 번에 넣어요.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CopyTodosSheet(
    vm: TodoViewModel,
    source: LocalDate,
    todos: List<Todo>,
    categories: List<Category>,
    sundayFirst: Boolean,
    look: Look,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    // 고르지 않은 할 일 id (처음엔 모두 골라 둬요)
    var skipped by rememberSaveable(source) { mutableStateOf(listOf<Long>()) }
    var days by rememberSaveable(source) { mutableStateOf(listOf<Long>()) }
    val chosen = todos.filter { it.id !in skipped }
    val dates = days.map { LocalDate.ofEpochDay(it) }.toSet()
    val close = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = look.card,
        shape = RoundedCornerShape(topStart = look.sheetCorner.dp, topEnd = look.sheetCorner.dp),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
                .navigationBarsPadding(),
        ) {
            Text("다른 날에 복사", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = look.text)
            Spacer(Modifier.height(4.dp))
            Text(
                "${source.monthValue}월 ${source.dayOfMonth}일 할 일을 다른 날에도 똑같이 넣어요. 완료 표시와 인증 사진은 빼고 복사돼요.",
                fontSize = 13.sp,
                color = look.sub,
            )
            Spacer(Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("복사할 할 일 ", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = look.sub)
                Text("${chosen.size}/${todos.size}", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = look.primary)
                Spacer(Modifier.weight(1f))
                val all = chosen.size == todos.size
                Text(
                    if (all) "모두 풀기" else "모두 고르기",
                    color = look.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { skipped = if (all) todos.map { it.id } else emptyList() }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            todos.forEach { t ->
                val on = t.id !in skipped
                val category = categories.byId(t.categoryId)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { skipped = if (on) skipped + t.id else skipped - t.id }
                        .padding(horizontal = 4.dp, vertical = 9.dp),
                ) {
                    PickCircle(on, look)
                    Spacer(Modifier.width(12.dp))
                    ColorDot(look.cat(category?.colorIndex), 8.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        t.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (on) look.text else look.sub,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(category?.name ?: UNCATEGORIZED, fontSize = 12.sp, color = look.sub)
                }
            }

            Spacer(Modifier.height(18.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(look.divider))
            Spacer(Modifier.height(16.dp))
            Text("복사할 날짜", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = look.sub)
            Spacer(Modifier.height(10.dp))
            CopyDatesSection(
                source = source,
                selected = dates,
                sundayFirst = sundayFirst,
                look = look,
                todosBetween = vm::todosBetween,
                onChange = { set -> days = set.map { it.toEpochDay() }.sorted() },
            )
            Spacer(Modifier.height(16.dp))
            val ready = chosen.isNotEmpty() && dates.isNotEmpty()
            CopyButton(
                when {
                    chosen.isEmpty() -> "복사할 할 일을 골라 주세요"
                    dates.isEmpty() -> "복사할 날짜를 골라 주세요"
                    else -> "할 일 ${chosen.size}개를 ${dates.size}일에 복사"
                },
                enabled = ready,
                look = look,
            ) {
                vm.copyToDates(chosen, dates)
                context.toastCopied(chosen.size, dates.size)
                close()
            }
        }
    }
}

/** 고르기 동그라미: 고르면 파랗게 채우고 체크 */
@Composable
internal fun PickCircle(on: Boolean, look: Look) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (on) look.primary else Color.Transparent)
            .border(2.dp, if (on) look.primary else look.divider, CircleShape),
    ) {
        if (on) StrokeIcon(IconPaths.CHECK, Color.White, 15.dp, strokeWidth = 3f)
    }
}
