package com.example.todo.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.data.Category
import com.example.todo.data.Todo
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.dk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

// ───────────────────────── 기간 ─────────────────────────

/** 통계 기간: 한 주(7일) 또는 한 달 */
private data class Period(val from: LocalDate, val to: LocalDate, val month: Boolean) {
    /** n만큼 앞(+)·뒤(-) 기간 */
    fun shift(n: Long): Period =
        if (month) {
            val ym = YearMonth.from(from).plusMonths(n)
            Period(ym.atDay(1), ym.atEndOfMonth(), true)
        } else {
            Period(from.plusDays(7 * n), to.plusDays(7 * n), false)
        }

    fun contains(d: LocalDate): Boolean = !d.isBefore(from) && !d.isAfter(to)

    val days: List<LocalDate> get() = generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.toList()
}

private fun periodOf(anchor: LocalDate, month: Boolean, sundayFirst: Boolean): Period =
    if (month) {
        val ym = YearMonth.from(anchor)
        Period(ym.atDay(1), ym.atEndOfMonth(), true)
    } else {
        val start = weekStartOf(anchor, sundayFirst)
        Period(start, start.plusDays(6), false)
    }

/** "12월 8일 – 12월 14일" / "2026년 12월" */
private fun Period.label(today: LocalDate): String =
    if (month) {
        "${from.year}년 ${from.monthValue}월"
    } else {
        val year = if (from.year != today.year || to.year != today.year) "${from.year}년 " else ""
        "$year${from.monthValue}월 ${from.dayOfMonth}일 – ${to.monthValue}월 ${to.dayOfMonth}일"
    }

// ───────────────────────── 계산 ─────────────────────────

private class DayCount(val date: LocalDate, val total: Int, val done: Int)

private class CatStat(val name: String, val fg: Color, val bg: Color, val total: Int, val done: Int)

private class PeriodStats(
    val total: Int,
    val done: Int,
    val days: List<DayCount>,
    val cats: List<CatStat>,
    /** 할 일이 있었고 모두 끝낸 날 수 */
    val perfectDays: Int,
) {
    val rate: Float get() = if (total == 0) 0f else done.toFloat() / total
    val percent: Int get() = (rate * 100).roundToInt()
}

private fun statsOf(period: Period, todos: List<Todo>, categories: List<Category>): PeriodStats {
    val mine = todos.filter { period.contains(LocalDate.ofEpochDay(it.date)) }
    val byDay = mine.groupBy { it.date }
    val days = period.days.map { d ->
        val list = byDay[d.toEpochDay()].orEmpty()
        DayCount(d, list.size, list.count { it.isDone })
    }
    val known = categories.associateBy { it.id }
    val cats = mine.groupBy { it.categoryId?.takeIf { id -> id in known } }
        .map { (id, list) ->
            val c = id?.let { known[it] }
            val (fg, bg) = A.cat(c?.colorIndex)
            CatStat(c?.name ?: UNCATEGORIZED, fg, bg, list.size, list.count { it.isDone })
        }
        .sortedWith(compareByDescending<CatStat> { it.total }.thenByDescending { it.done })
    return PeriodStats(
        total = mine.size,
        done = mine.count { it.isDone },
        days = days,
        cats = cats,
        perfectDays = days.count { it.total > 0 && it.done == it.total },
    )
}

/**
 * 연속 달성: 오늘부터 거꾸로, 할 일을 모두 끝낸 날이 몇 번 이어졌는지.
 * 할 일이 없는 날은 건너뛰고(끊기지 않음), 오늘이 아직 진행 중이면 어제부터 셉니다.
 * 두 번째 값은 기록 안에서 가장 길었던 연속 달성.
 */
private fun streaksOf(history: List<Todo>, today: LocalDate): Pair<Int, Int> {
    val byDay = history.groupBy { it.date }
    val days = byDay.keys.sorted()
    var best = 0
    var run = 0
    days.forEach { d ->
        if (d > today.toEpochDay()) return@forEach
        val list = byDay.getValue(d)
        val allDone = list.all { it.isDone }
        if (d == today.toEpochDay() && !allDone) return@forEach
        run = if (allDone) run + 1 else 0
        if (run > best) best = run
    }
    // 끝에서부터 이어진 만큼이 지금 연속 기록
    var current = 0
    for (d in days.asReversed()) {
        if (d > today.toEpochDay()) continue
        val list = byDay.getValue(d)
        val allDone = list.all { it.isDone }
        if (d == today.toEpochDay() && !allDone) continue
        if (allDone) current++ else break
    }
    return current to best
}

private class Loaded(val period: Period, val todos: List<Todo>)

// ───────────────────────── 화면 ─────────────────────────

/** 통계: 주·월 달성률, 날마다 완료, 카테고리별, 연속 기록 */
@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun StatsScreen(vm: TodoViewModel, modifier: Modifier = Modifier, onOpenDay: (LocalDate) -> Unit) {
    val sundayFirst by vm.settings.weekStartsSunday.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }

    var monthMode by rememberSaveable { mutableStateOf(false) }
    var anchorDay by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    val period = periodOf(LocalDate.ofEpochDay(anchorDay), monthMode, sundayFirst)
    val isCurrent = period.contains(today)

    // 기간이 바뀌면 지난 기간 + 이번 기간 할 일을 한 번에 읽어요 (다 읽을 때까지 앞 화면 유지)
    val periodFlow = remember { MutableStateFlow(period) }
    LaunchedEffect(period) { periodFlow.value = period }
    val loaded by remember(vm) {
        periodFlow.flatMapLatest { p ->
            vm.statsTodosIn(p.shift(-1).from, p.to).map { Loaded(p, it) }
        }
    }.collectAsStateWithLifecycle(initialValue = null)
    val history by remember(vm, today) { vm.statsTodosIn(today.minusDays(730), today) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val data = loaded
    val stats = remember(data, categories) { data?.let { statsOf(it.period, it.todos, categories) } }
    val prevStats = remember(data, categories) { data?.let { statsOf(it.period.shift(-1), it.todos, categories) } }
    val streaks = remember(history, today) { streaksOf(history, today) }
    val unit = if (monthMode) "달" else "주"

    Column(
        modifier
            .fillMaxSize()
            .background(A.Bg)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("통계", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = A.Text, modifier = Modifier.weight(1f))
            Segmented(listOf("주", "월"), if (monthMode) 1 else 0) { monthMode = it == 1 }
        }

        // ‹ 기간 ›
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            NavCircle("‹", "이전 $unit") { anchorDay = period.shift(-1).from.toEpochDay() }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(period.label(today), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
                Spacer(Modifier.height(2.dp))
                if (isCurrent) {
                    Text(if (monthMode) "이번 달" else "이번 주", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = A.Primary)
                } else {
                    Text(
                        if (monthMode) "이번 달로" else "이번 주로",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = A.Primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(A.LightBlue)
                            .clickable { anchorDay = today.toEpochDay() }
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                    )
                }
            }
            NavCircle("›", "다음 $unit") { anchorDay = period.shift(1).from.toEpochDay() }
        }

        // 달성률
        SectionLabel("달성률")
        StatCard {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(18.dp)) {
                AchievementRing(stats?.rate ?: 0f, stats?.percent ?: 0)
                Spacer(Modifier.width(20.dp))
                Column(Modifier.weight(1f)) {
                    if (stats == null || stats.total == 0) {
                        Text("이 기간에는\n할 일이 없어요", fontSize = 15.sp, lineHeight = 21.sp, color = A.Sub)
                    } else {
                        Text("할 일 ${stats.total}개 중", fontSize = 14.sp, color = A.Sub)
                        Text("${stats.done}개 완료", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
                        Spacer(Modifier.height(10.dp))
                        CompareChip(stats, prevStats, unit)
                    }
                }
            }
        }

        // 날마다
        SectionLabel("날마다")
        StatCard {
            Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 12.dp)) {
                DayBars(stats?.days ?: period.days.map { DayCount(it, 0, 0) }, today, monthMode, onOpenDay)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(A.Primary, "완료")
                    Spacer(Modifier.width(14.dp))
                    LegendDot(A.LightBlue, "남음")
                    Spacer(Modifier.weight(1f))
                    Text("막대를 누르면 그날로 가요", fontSize = 12.sp, color = A.Sub)
                }
            }
        }

        // 카테고리별
        SectionLabel("카테고리별")
        StatCard {
            val cats = stats?.cats.orEmpty()
            if (cats.isEmpty()) {
                Text("이 기간에는 할 일이 없어요", fontSize = 15.sp, color = A.Sub, modifier = Modifier.padding(18.dp))
            } else {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    cats.forEach { CategoryBar(it) }
                }
            }
        }

        // 기록
        SectionLabel("기록")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile("다 끝낸 날", "${stats?.perfectDays ?: 0}일", "이 기간", Modifier.weight(1f))
            Tile("연속 달성", "${streaks.first}일", "지금까지", Modifier.weight(1f))
            Tile("최고 기록", "${streaks.second}일", "연속 달성", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "할 일이 없는 날은 연속 기록에서 건너뛰어요.",
            fontSize = 12.sp,
            color = A.Sub,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 24.dp),
        )
    }
}

// ───────────────────────── 조각들 ─────────────────────────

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
private fun StatCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(A.Card),
        content = content,
    )
}

/** 주 / 월 고르기 */
@Composable
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(A.Card)
            .border(1.dp, A.Border, CircleShape)
            .padding(3.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Text(
                label,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (on) Color.White else A.Sub,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (on) A.Primary else Color.Transparent)
                    .clickable { onSelect(i) }
                    .width(46.dp)
                    .padding(vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun NavCircle(text: String, label: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(A.Card)
            .clickable(onClickLabel = label, onClick = onClick),
    ) { Text(text, fontSize = 24.sp, color = A.Text) }
}

/** 큰 동그라미 달성률 */
@Composable
private fun AchievementRing(rate: Float, percent: Int) {
    val sweep by animateFloatAsState(rate, tween(600), label = "ring")
    val track = A.LightBlue
    val fill = A.Primary
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(128.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 14.dp.toPx()
            val inset = w / 2
            val arcSize = Size(size.width - w, size.height - w)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(w))
            if (sweep > 0f) {
                drawArc(fill, -90f, 360f * sweep, false, Offset(inset, inset), arcSize, style = Stroke(w, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$percent%", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
            Text("달성률", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = A.Sub)
        }
    }
}

/** 지난 기간과 비교: "지난주보다 8%p ▲" */
@Composable
private fun CompareChip(now: PeriodStats, prev: PeriodStats?, unit: String) {
    val before = if (unit == "달") "지난달" else "지난주"
    val (text, fg, bg) = when {
        prev == null || prev.total == 0 -> Triple("$before 기록 없음", A.Sub, A.None.second)
        now.percent > prev.percent -> Triple(
            "${before}보다 ${now.percent - prev.percent}%p ▲",
            dk(Color(0xFF237032), Color(0xFF7BD88F)),
            dk(Color(0xFFEBF7EE), Color(0xFF1E3326)),
        )
        now.percent < prev.percent -> Triple(
            "${before}보다 ${prev.percent - now.percent}%p ▼",
            dk(Color(0xFFB42318), Color(0xFFFF8A80)),
            dk(Color(0xFFFDEDF2), Color(0xFF3B1F2B)),
        )
        else -> Triple("${before}와 같아요", A.Sub, A.None.second)
    }
    Text(
        text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = fg,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

/** 날마다 막대: 연한 막대 = 그날 할 일, 진한 부분 = 완료 */
@Composable
private fun DayBars(days: List<DayCount>, today: LocalDate, monthMode: Boolean, onOpenDay: (LocalDate) -> Unit) {
    val max = (days.maxOfOrNull { it.total } ?: 0).coerceAtLeast(1)
    val chartH = 120.dp
    val track = A.LightBlue
    val fill = A.Primary
    val empty = A.Divider
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (monthMode) 2.dp else 8.dp),
    ) {
        days.forEach { d ->
            val isToday = d.date == today
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onOpenDay(d.date) },
            ) {
                if (!monthMode) {
                    Text(
                        if (d.total == 0) "" else "${d.done}/${d.total}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = A.Sub,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartH),
                ) {
                    val barW = if (monthMode) 1f else 0.62f
                    if (d.total == 0) {
                        Box(
                            Modifier
                                .fillMaxWidth(barW)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(empty),
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.BottomCenter,
                            modifier = Modifier
                                .fillMaxWidth(barW)
                                .fillMaxHeight(d.total.toFloat() / max)
                                .clip(RoundedCornerShape(if (monthMode) 3.dp else 8.dp))
                                .background(track),
                        ) {
                            if (d.done > 0) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(d.done.toFloat() / d.total)
                                        .background(fill),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                val label = when {
                    !monthMode -> d.date.koDayShort()
                    d.date.dayOfMonth == 1 || d.date.dayOfMonth % 7 == 1 -> "${d.date.dayOfMonth}"
                    else -> ""
                }
                Text(
                    label,
                    fontSize = if (monthMode) 10.sp else 13.sp,
                    fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (isToday) A.Primary else A.Sub,
                    maxLines = 1,
                    softWrap = false,
                )
                if (!monthMode) {
                    Text(
                        "${d.date.dayOfMonth}",
                        fontSize = 11.sp,
                        color = if (isToday) A.Primary else A.Sub,
                    )
                }
                if (isToday) {
                    Spacer(Modifier.height(3.dp))
                    Box(Modifier.size(4.dp).clip(CircleShape).background(A.Primary))
                } else {
                    Spacer(Modifier.height(7.dp))
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Spacer(Modifier.width(5.dp))
        Text(text, fontSize = 12.sp, color = A.Sub)
    }
}

/** 카테고리 한 줄: 점 · 이름 · 완료/전체 · 막대 */
@Composable
private fun CategoryBar(c: CatStat) {
    val rate = if (c.total == 0) 0f else c.done.toFloat() / c.total
    Column(Modifier.padding(vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ColorDot(c.fg, 10.dp)
            Spacer(Modifier.width(10.dp))
            Text(c.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = A.Text, modifier = Modifier.weight(1f), maxLines = 1)
            Text("${c.done}/${c.total}", fontSize = 13.sp, color = A.Sub)
            Spacer(Modifier.width(8.dp))
            Text(
                "${(rate * 100).roundToInt()}%",
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = c.fg,
                textAlign = TextAlign.End,
                modifier = Modifier.width(44.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(c.bg),
        ) {
            if (rate > 0f) {
                Box(
                    Modifier
                        .fillMaxWidth(rate)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(c.fg),
                )
            }
        }
    }
}

/** 작은 숫자 칸 */
@Composable
private fun Tile(title: String, value: String, sub: String, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(A.Card)
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = A.Sub, maxLines = 1)
        Spacer(Modifier.height(6.dp))
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = A.Text, maxLines = 1)
        Text(sub, fontSize = 11.sp, color = A.Sub, maxLines = 1)
    }
}

// ───────────────────────── 내 정보의 통계 칸 ─────────────────────────

/**
 * 내 정보 화면의 통계 칸: 이번 주 달성률, 지난주와 비교, 날마다 끝낸 일 막대.
 * 누르면 통계 화면이 열려요.
 */
@Composable
fun StatsPreview(vm: TodoViewModel, onOpen: () -> Unit) {
    val sundayFirst by vm.settings.weekStartsSunday.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    val period = periodOf(today, false, sundayFirst)
    val todos by remember(vm, period) { vm.statsTodosIn(period.shift(-1).from, period.to) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val stats = remember(todos, categories, period) { statsOf(period, todos, categories) }
    val prev = remember(todos, categories, period) { statsOf(period.shift(-1), todos, categories) }

    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(36.dp).clip(CircleShape).background(A.LightBlue),
            ) {
                androidx.compose.material3.Icon(
                    AppIcons.Stats,
                    contentDescription = null,
                    tint = A.Primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("통계", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                Text("이번 주 · ${period.label(today)}", fontSize = 13.sp, color = A.Sub)
            }
            Text("›", fontSize = 22.sp, color = A.Sub)
        }

        Spacer(Modifier.height(14.dp))
        // 달성률 + 완료 수 + 지난주와 비교
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (stats.total == 0) "–" else "${stats.percent}%",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = A.Primary,
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    if (stats.total == 0) "이번 주 할 일이 아직 없어요" else "완료 ${stats.done} / ${stats.total}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = A.Text,
                )
                val diff = stats.percent - prev.percent
                Text(
                    when {
                        stats.total == 0 || prev.total == 0 -> "다 끝낸 날 ${stats.perfectDays}일"
                        diff > 0 -> "지난주보다 ${diff}%p 올랐어요"
                        diff < 0 -> "지난주보다 ${-diff}%p 낮아요"
                        else -> "지난주와 같아요"
                    },
                    fontSize = 13.sp,
                    color = if (diff > 0 && prev.total > 0 && stats.total > 0) A.Primary else A.Sub,
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        MiniWeekBars(stats.days, today)
    }
}

/** 한 주 막대: 연한 막대가 그날 할 일 수, 진한 부분이 끝낸 수 */
@Composable
private fun MiniWeekBars(days: List<DayCount>, today: LocalDate) {
    val max = (days.maxOfOrNull { it.total } ?: 0).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        days.forEach { d ->
            val isToday = d.date == today
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(
                    if (d.total == 0) "" else "${d.done}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = A.Sub,
                    maxLines = 1,
                )
                Spacer(Modifier.height(3.dp))
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                ) {
                    if (d.total == 0) {
                        Box(Modifier.fillMaxWidth(0.55f).height(4.dp).clip(CircleShape).background(A.Divider))
                    } else {
                        Box(
                            contentAlignment = Alignment.BottomCenter,
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .fillMaxHeight(d.total.toFloat() / max)
                                .clip(RoundedCornerShape(6.dp))
                                .background(A.LightBlue),
                        ) {
                            if (d.done > 0) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(d.done.toFloat() / d.total)
                                        .background(A.Primary),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    d.date.koDayShort(),
                    fontSize = 12.sp,
                    fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (isToday) A.Primary else A.Sub,
                    maxLines = 1,
                )
            }
        }
    }
}
