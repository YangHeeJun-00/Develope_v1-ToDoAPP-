package com.example.todo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todo.data.Category
import com.example.todo.data.Diary
import com.example.todo.data.Todo
import com.example.todo.data.Trip
import com.example.todo.ui.theme.Look
import com.example.todo.ui.theme.SatBlue
import com.example.todo.ui.theme.SunRed
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.min

/** 달 이동 줄: ‹  2026년 12월  › (화살표 자리는 늘 같아요) */
@Composable
fun MonthNav(month: YearMonth, look: Look, onPrev: () -> Unit, onNext: () -> Unit, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        NavArrow("‹", look, onPrev)
        Text(
            "${month.year}년 ${month.monthValue}월",
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold,
            color = look.text,
        )
        NavArrow("›", look, onNext)
    }
}

@Composable
private fun NavArrow(symbol: String, look: Look, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, look.divider, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Text(symbol, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = look.primary)
    }
}

private fun dayColor(date: LocalDate, look: Look): Color = when (date.dayOfWeek) {
    DayOfWeek.SATURDAY -> SatBlue
    DayOfWeek.SUNDAY -> SunRed
    else -> look.text
}

/** 요일 머리줄 */
@Composable
fun WeekdayHeader(sundayFirst: Boolean, look: Look) {
    val start = weekStartOf(LocalDate.of(2026, 12, 7), sundayFirst)
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        (0..6).forEach { i ->
            val d = start.plusDays(i.toLong())
            Text(
                d.koDayShort(),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = when (d.dayOfWeek) {
                    DayOfWeek.SATURDAY -> SatBlue
                    DayOfWeek.SUNDAY -> SunRed
                    else -> look.sub
                },
            )
        }
    }
}

/** 6줄 × 7칸 (항상 42칸이라 달마다 높이가 같아요) */
@Composable
fun MonthGrid(
    month: YearMonth,
    sundayFirst: Boolean,
    cell: @Composable (date: LocalDate, inMonth: Boolean) -> Unit,
) {
    val start = monthGridStart(month, sundayFirst)
    Column {
        (0 until 6).forEach { w ->
            Row(Modifier.fillMaxWidth()) {
                (0 until 7).forEach { d ->
                    val date = start.plusDays((w * 7 + d).toLong())
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        cell(date, YearMonth.from(date) == month)
                    }
                }
            }
        }
    }
}

/** 동그라미 한 칸: 카테고리 색, 끝낸 일은 진하게 */
class RingSeg(val color: Color, val done: Boolean)

/** 그날 할 일 → 동그라미 칸들 (카테고리 순서 → 끝낸 일 먼저 → 추가한 순서) */
fun ringSegments(todos: List<Todo>, categories: List<Category>, look: Look): List<RingSeg> {
    val order = categories.mapIndexed { i, c -> c.id to i }.toMap()
    return todos
        .sortedWith(
            compareBy<Todo>(
                { order[it.categoryId] ?: Int.MAX_VALUE },
                { !it.isDone },
                { it.createdAt },
            ),
        )
        .map { t -> RingSeg(look.cat(categories.byId(t.categoryId)?.colorIndex), t.isDone) }
}

/** 홈 달력의 날짜 한 칸 (38dp 고리 + 26dp 숫자 원, 뒤에 여행 띠, 아래에 기분 이모지) */
@Composable
fun RingDayCell(
    date: LocalDate,
    inMonth: Boolean,
    selected: Boolean,
    isToday: Boolean,
    segments: List<RingSeg>,
    look: Look,
    onClick: () -> Unit,
    trip: Trip? = null,
    diary: Diary? = null,
) {
    val fade = if (inMonth) 1f else 0.45f
    Box(Modifier.fillMaxWidth().height(52.dp)) {
        if (trip != null) {
            Box(
                Modifier
                    .padding(top = 6.dp)
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(tripBandShape(date == trip.start, date == trip.end))
                    .background(trip.colors().second.copy(alpha = fade)),
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 2.dp)
                .size(42.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick),
        ) {
            if (segments.isNotEmpty()) {
                Canvas(Modifier.size(38.dp)) {
                    val stroke = 4.5.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val seg = 360f / segments.size
                    val gap = if (segments.size > 1) min(4f, seg * 0.18f) else 0f
                    segments.forEachIndexed { i, s ->
                        drawArc(
                            color = s.color.copy(alpha = (if (s.done) 1f else 0.35f) * fade),
                            startAngle = -90f + i * seg + gap / 2,
                            sweepAngle = seg - gap,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke),
                        )
                    }
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (selected) look.selectedDisk else Color.Transparent),
            ) {
                Text(
                    "${date.dayOfMonth}",
                    fontSize = 13.sp,
                    fontWeight = if (isToday || selected) FontWeight.ExtraBold else FontWeight.Medium,
                    color = when {
                        isToday -> look.primary
                        else -> dayColor(date, look)
                    }.let { if (inMonth) it else it.copy(alpha = 0.35f) },
                )
            }
        }
        if (diary != null) {
            val emoji = diary.emoji
            if (!emoji.isNullOrEmpty()) {
                Text(
                    emoji,
                    fontSize = 12.sp,
                    lineHeight = 13.sp,
                    textAlign = TextAlign.Center,
                    color = Color.Black.copy(alpha = fade),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 38.dp),
                )
            } else {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 44.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(look.primary.copy(alpha = fade)),
                )
            }
        }
    }
}

/** 홈 달력을 옆으로 넘길 때 쓰는 달 번호: 2000년 1월이 0번, 200년 치 */
private val PAGER_BASE: YearMonth = YearMonth.of(2000, 1)
private const val PAGER_MONTHS = 12 * 200

private fun pageOf(month: YearMonth): Int =
    ChronoUnit.MONTHS.between(PAGER_BASE, month).toInt().coerceIn(0, PAGER_MONTHS - 1)

private fun monthOfPage(page: Int): YearMonth = PAGER_BASE.plusMonths(page.toLong())

/** ‹ › 로 넘기는 중인 애니메이션 (밀어서 멈춘 달과 겹치지 않게) */
private class NavJob {
    var job: Job? = null
    val busy: Boolean get() = job?.isActive == true
}

/**
 * 홈 달력: 달 이동 줄 + 요일 + 42칸 + 설명 (+ 아래 칸: 이 달의 여행 칩).
 * 42칸을 옆으로 밀면 다음 달 / 이전 달로 넘어가요. ‹ › 를 눌러도 같은 움직임으로 넘어가요.
 */
@Composable
fun HomeMonthCalendar(
    month: YearMonth,
    selected: LocalDate,
    today: LocalDate,
    sundayFirst: Boolean,
    monthTodos: Map<LocalDate, List<Todo>>,
    categories: List<Category>,
    look: Look,
    onSelect: (LocalDate) -> Unit,
    onMonth: (YearMonth) -> Unit,
    todosBetween: (LocalDate, LocalDate) -> Flow<Map<LocalDate, List<Todo>>>,
    modifier: Modifier = Modifier,
    trips: List<Trip> = emptyList(),
    diaries: Map<Long, Diary> = emptyMap(),
    footer: @Composable () -> Unit = {},
) {
    // 늘 지금 보이는 달에서 시작해요 (다른 화면에서 날짜를 바꾸고 와도 맞게)
    val pager = remember { PagerState(currentPage = pageOf(month)) { PAGER_MONTHS } }
    val scope = rememberCoroutineScope()
    val nav = remember { NavJob() }
    val onMonthNow by rememberUpdatedState(onMonth)
    val goTo: (Int) -> Unit = { target ->
        nav.job?.cancel()
        nav.job = scope.launch {
            pager.animateScrollToPage(target)
            onMonthNow(monthOfPage(target))
        }
    }
    // 밀어서 멈춘 달을 보이는 달로
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { p -> if (!nav.busy) onMonthNow(monthOfPage(p)) }
    }
    // 다른 곳에서 달이 바뀌면 (오늘로, 통계에서 날짜 누르기 등) 그 달로
    LaunchedEffect(month) {
        val p = pageOf(month)
        if (!nav.busy && !pager.isScrollInProgress && pager.currentPage != p) {
            if (abs(pager.currentPage - p) == 1) pager.animateScrollToPage(p) else pager.scrollToPage(p)
        }
    }

    Column(modifier) {
        MonthNav(
            monthOfPage(pager.currentPage),
            look,
            onPrev = { goTo((pager.targetPage - 1).coerceAtLeast(0)) },
            onNext = { goTo((pager.targetPage + 1).coerceAtMost(PAGER_MONTHS - 1)) },
        )
        Spacer(Modifier.height(4.dp))
        WeekdayHeader(sundayFirst, look)
        HorizontalPager(
            state = pager,
            beyondViewportPageCount = 1,
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val pageMonth = monthOfPage(page)
            val start = monthGridStart(pageMonth, sundayFirst)
            // 옆 달도 미리 불러 두어서 밀 때 동그라미가 바로 보여요
            val flow = remember(start) { todosBetween(start, start.plusDays(GRID_CELLS - 1L)) }
            val pageTodos by flow.collectAsState(initial = if (pageMonth == month) monthTodos else emptyMap<LocalDate, List<Todo>>())
            MonthGrid(pageMonth, sundayFirst) { date, inMonth ->
                RingDayCell(
                    date = date,
                    inMonth = inMonth,
                    selected = date == selected,
                    isToday = date == today,
                    segments = ringSegments(pageTodos[date].orEmpty(), categories, look),
                    look = look,
                    onClick = { onSelect(date) },
                    trip = trips.at(date),
                    diary = diaries[date.toEpochDay()],
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "동그라미 한 칸 = 할 일 하나 · 진한 칸은 끝낸 일, 옅은 칸은 남은 일",
            fontSize = 11.sp,
            color = look.sub,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "색 띠는 여행 기간 · 숫자 아래 이모지는 기록을 남긴 날 · 옆으로 밀면 다른 달",
            fontSize = 11.sp,
            color = look.sub,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        )
        footer()
    }
}

/** 날짜 옮기기 달력: 지금 날짜는 채운 원, 오늘은 테두리, 남은 할 일이 있는 날은 점 */
@Composable
fun MovePickerCalendar(
    current: LocalDate,
    today: LocalDate,
    sundayFirst: Boolean,
    look: Look,
    todosBetween: (LocalDate, LocalDate) -> Flow<Map<LocalDate, List<Todo>>>,
    onPick: (LocalDate) -> Unit,
) {
    var month by rememberSaveable { mutableStateOf(YearMonth.from(current)) }
    val start = monthGridStart(month, sundayFirst)
    val flow = remember(start) { todosBetween(start, start.plusDays(GRID_CELLS - 1L)) }
    val data by flow.collectAsState(initial = emptyMap())

    Column {
        MonthNav(month, look, onPrev = { month = month.minusMonths(1) }, onNext = { month = month.plusMonths(1) })
        Spacer(Modifier.height(4.dp))
        WeekdayHeader(sundayFirst, look)
        MonthGrid(month, sundayFirst) { date, inMonth ->
            val isCurrent = date == current
            val isToday = date == today
            val hasOpen = data[date].orEmpty().any { !it.isDone }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(vertical = 2.dp)
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPick(date) },
            ) {
                Spacer(Modifier.height(4.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isCurrent -> look.primary
                                isToday -> look.todaySoft
                                else -> Color.Transparent
                            },
                        )
                        .then(if (isToday && !isCurrent) Modifier.border(1.5.dp, look.primary, CircleShape) else Modifier),
                ) {
                    Text(
                        "${date.dayOfMonth}",
                        fontSize = 14.sp,
                        fontWeight = if (isCurrent || isToday) FontWeight.ExtraBold else FontWeight.Medium,
                        color = (if (isCurrent) Color.White else dayColor(date, look))
                            .let { if (inMonth) it else it.copy(alpha = 0.35f) },
                    )
                }
                Spacer(Modifier.height(3.dp))
                Box(
                    Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (hasOpen) look.primary.copy(alpha = if (inMonth) 1f else 0.4f) else Color.Transparent),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "날짜를 누르면 바로 옮겨져요. 점은 할 일이 남은 날이에요.",
            fontSize = 12.sp,
            color = look.sub,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * 다른 날에 복사 달력: 여러 날을 골라요. 고른 날은 채운 원, 원래 날은 회색 테두리(고를 수 없어요),
 * 오늘은 옅은 배경, 남은 할 일이 있는 날은 점.
 */
@Composable
fun CopyPickerCalendar(
    source: LocalDate,
    today: LocalDate,
    selected: Set<LocalDate>,
    sundayFirst: Boolean,
    look: Look,
    todosBetween: (LocalDate, LocalDate) -> Flow<Map<LocalDate, List<Todo>>>,
    onToggle: (LocalDate) -> Unit,
) {
    var month by rememberSaveable { mutableStateOf(YearMonth.from(source)) }
    val start = monthGridStart(month, sundayFirst)
    val flow = remember(start) { todosBetween(start, start.plusDays(GRID_CELLS - 1L)) }
    val data by flow.collectAsState(initial = emptyMap())

    Column {
        MonthNav(month, look, onPrev = { month = month.minusMonths(1) }, onNext = { month = month.plusMonths(1) })
        Spacer(Modifier.height(4.dp))
        WeekdayHeader(sundayFirst, look)
        MonthGrid(month, sundayFirst) { date, inMonth ->
            val isSource = date == source
            val isPicked = date in selected
            val isToday = date == today
            val hasOpen = data[date].orEmpty().any { !it.isDone }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(vertical = 2.dp)
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .then(if (isSource) Modifier else Modifier.clickable { onToggle(date) }),
            ) {
                Spacer(Modifier.height(4.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isPicked -> look.primary
                                isToday -> look.todaySoft
                                else -> Color.Transparent
                            },
                        )
                        .then(
                            when {
                                isSource -> Modifier.border(1.5.dp, look.sub.copy(alpha = 0.6f), CircleShape)
                                isToday && !isPicked -> Modifier.border(1.5.dp, look.primary, CircleShape)
                                else -> Modifier
                            },
                        ),
                ) {
                    Text(
                        "${date.dayOfMonth}",
                        fontSize = 14.sp,
                        fontWeight = if (isPicked || isToday) FontWeight.ExtraBold else FontWeight.Medium,
                        color = when {
                            isPicked -> Color.White
                            isSource -> look.sub
                            else -> dayColor(date, look)
                        }.let { if (inMonth) it else it.copy(alpha = 0.35f) },
                    )
                }
                Spacer(Modifier.height(3.dp))
                Box(
                    Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (hasOpen) look.primary.copy(alpha = if (inMonth) 1f else 0.4f) else Color.Transparent),
                )
            }
        }
    }
}
