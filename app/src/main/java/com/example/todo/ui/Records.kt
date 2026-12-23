package com.example.todo.ui

import androidx.compose.ui.platform.LocalView
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.data.Diary
import com.example.todo.data.Places
import com.example.todo.data.Todo
import com.example.todo.data.Trip
import com.example.todo.ui.theme.DangerRed
import com.example.todo.ui.theme.Look
import com.example.todo.ui.theme.SatBlue
import com.example.todo.ui.theme.SunRed
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.dk
import com.example.todo.ui.theme.brightFg
import com.example.todo.ui.theme.softBg

// ───────────────────────── 여행 공통 ─────────────────────────

/** 여행 색 4가지: (진한 색, 연한 배경) */
private val TripColorsLight = listOf(
    Color(0xFF0B7285) to Color(0xFFD3F0F4),
    Color(0xFFE8590C) to Color(0xFFFFE8D6),
    Color(0xFF7048E8) to Color(0xFFE9E3FF),
    Color(0xFF2F9E44) to Color(0xFFDDF5E2),
)

/** 여행 색 4가지: (진한 글자색, 연한 배경색). 다크 모드에서는 글자는 밝게, 배경은 어둡게 */
val TripColors: List<Pair<Color, Color>>
    get() = TripColorsLight.map { (fg, bg) -> brightFg(fg) to softBg(fg, bg) }

/** 여행 색 만들기의 빠른 색: 정해 둔 4가지 + 분홍, 노랑 (0xRRGGBB) */
val TripQuickColors: List<Int> = listOf(0x0B7285, 0xE8590C, 0x7048E8, 0x2F9E44, 0xE64980, 0xFAB005)

/**
 * 여행에 저장하는 색 값(Trip.colorIndex).
 * 0~3 은 예전부터 쓰던 정해 둔 4가지 색이고, RGB로 직접 만든 색은 0xFFRRGGBB 를 그대로 담아요.
 * 불투명한 색은 맨 앞 비트가 켜져 있어 늘 음수라서 0~3 과 겹치지 않아요. (DB 구조는 그대로)
 */
fun tripColorCode(rgb: Int): Int = (0xFF shl 24) or (rgb and 0xFFFFFF)

fun rgbOf(r: Int, g: Int, b: Int): Int = (r shl 16) or (g shl 8) or b

fun rgbHexOf(rgb: Int): String = "#%06X".format(rgb and 0xFFFFFF)

/** 두 색을 RGB 그대로 섞어요 (t = 0 이면 a, 1 이면 b) */
private fun mixRgb(a: Int, b: Int, t: Float): Int {
    fun m(shift: Int): Int {
        val x = (a shr shift) and 255
        val y = (b shr shift) and 255
        return (x + (y - x) * t).roundToInt().coerceIn(0, 255)
    }
    return rgbOf(m(16), m(8), m(0))
}

/**
 * 여행 색 값 → (진한 글자색, 연한 배경색).
 * 직접 만든 색이 너무 밝으면(노랑 같은) 흰 글자가 안 보이니 글자색만 조금 어둡게 하고,
 * 배경은 그 색을 흰색 쪽으로 82% 섞어 연하게 써요. 다크 모드 처리는 정해 둔 색과 같아요.
 */
fun tripColorsOf(code: Int): Pair<Color, Color> {
    if (code >= 0) return TripColors[code.mod(TripColorsLight.size)]
    val rgb = code and 0xFFFFFF
    val fgRgb = if (Color(tripColorCode(rgb)).luminance() > 0.55f) mixRgb(rgb, 0x000000, 0.45f) else rgb
    val fg = Color(tripColorCode(fgRgb))
    val bg = Color(tripColorCode(mixRgb(rgb, 0xFFFFFF, 0.82f)))
    return brightFg(fg) to softBg(fg, bg)
}

fun Trip.colors(): Pair<Color, Color> = tripColorsOf(colorIndex)

/** 화면 어디서나 여행 목록을 읽을 수 있게 (할 일 카드의 여행 표시용) */
val LocalTrips = compositionLocalOf { emptyList<Trip>() }

private fun days(a: LocalDate, b: LocalDate) = ChronoUnit.DAYS.between(a, b).toInt()

fun LocalDate.koLabel(): String = "${monthValue}월 ${dayOfMonth}일 (${koDayShort()})"

/** "12월 2일 (화) – 12월 3일 (수) · 1박 2일" */
fun Trip.rangeText(): String {
    val n = days
    return start.koLabel() + (if (n > 1) " – " + end.koLabel() else "") + " · " + (if (n > 1) "${n - 1}박 ${n}일" else "당일")
}

/** "12.2–3" */
fun Trip.shortRange(): String {
    val a = start
    val b = end
    return "${a.monthValue}.${a.dayOfMonth}" + if (b != a) "–" + (if (b.monthValue == a.monthValue) "" else "${b.monthValue}.") + b.dayOfMonth else ""
}

/** 여행 상태: D-9 / 여행 중 · 2일째 / 다녀온 여행 */
fun Trip.status(today: LocalDate): String {
    val d = days(today, start)
    return when {
        d > 0 -> "D-$d"
        !today.isAfter(end) -> "여행 중 · ${days(start, today) + 1}일째"
        else -> "다녀온 여행"
    }
}

/** 짧은 표시: D-9 / 2일째 / 다녀옴 */
fun Trip.tag(today: LocalDate): String {
    val d = days(today, start)
    return when {
        d > 0 -> "D-$d"
        !today.isAfter(end) -> "${days(start, today) + 1}일째"
        else -> "다녀옴"
    }
}

fun List<Trip>.at(date: LocalDate): Trip? = firstOrNull { it.contains(date) }

/** 할 일 카드 안의 여행 표시 (준비할 일일 때): 🧳 제주 여행 · D-9 */
@Composable
fun TripTagLine(todo: Todo, modifier: Modifier = Modifier) {
    val id = todo.tripId ?: return
    val trip = LocalTrips.current.firstOrNull { it.id == id } ?: return
    val (fg, bg) = trip.colors()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text("🧳 ", fontSize = 11.sp)
        Text("${trip.name} · ${trip.tag(LocalDate.now())}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = fg)
    }
}

/** 달력 아래: 이 달의 여행 칩들 + "+ 여행 만들기" (가운데 정렬, 넘치면 다음 줄) */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TripChipsRow(
    trips: List<Trip>,
    month: YearMonth,
    look: Look,
    onOpen: (Trip) -> Unit,
    onNew: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val first = month.atDay(1)
    val last = month.atEndOfMonth()
    val shown = trips.filter { !it.end.isBefore(first) && !it.start.isAfter(last) }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier.fillMaxWidth().padding(top = 8.dp),
    ) {
        shown.forEach { t ->
            val (fg, bg) = t.colors()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(30.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .clickable { onOpen(t) }
                    .padding(horizontal = 10.dp),
            ) {
                Text("🧳", fontSize = 11.sp)
                Spacer(Modifier.width(4.dp))
                Text(t.name, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1)
                Spacer(Modifier.width(4.dp))
                Text(t.shortRange(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = fg.copy(alpha = 0.85f), maxLines = 1)
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .height(30.dp)
                .clip(CircleShape)
                .border(1.5.dp, look.primary.copy(alpha = 0.4f), CircleShape)
                .clickable(onClick = onNew)
                .padding(horizontal = 10.dp),
        ) {
            Text("+ 여행 만들기", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = look.primary)
        }
    }
}

/** 고른 날이 여행 기간이면 목록 위에: 🧳 강릉 1박 2일 · 2일째   모아보기 › */
@Composable
fun TripBanner(trip: Trip, date: LocalDate, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val (fg, bg) = trip.colors()
    val nth = days(trip.start, date) + 1
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(32.dp).clip(CircleShape).background(fg),
        ) {
            Text("🧳", fontSize = 15.sp)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("${trip.name} · ${nth}일째", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("할 일과 기록이 여행 일지로 모여요", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = fg.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("모아보기 ›", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = fg)
    }
}

/** 장소 칩: 📍 강릉 경포해변 (✕ 있으면 빼기) */
@Composable
fun PlaceChip(text: String, onRemove: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(dk(Color(0xFFE7F1FC), Color(0xFF1E2D44)))
            .padding(start = 8.dp, end = if (onRemove != null) 2.dp else 9.dp, top = 4.dp, bottom = 4.dp),
    ) {
        Text("📍", fontSize = 11.sp)
        Spacer(Modifier.width(3.dp))
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SatBlue)
        if (onRemove != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove),
            ) {
                Text("✕", fontSize = 11.sp, color = SatBlue)
            }
        }
    }
}

// ───────────────────────── 홈: 오늘의 기록 카드 ─────────────────────────

/**
 * 홈 목록 아래 "오늘의 기록" 카드.
 * 끝낸 일·사진은 자동으로 모이고, 기분 이모지와 한 줄은 직접 남겨요.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayRecordCard(
    date: LocalDate,
    today: LocalDate,
    diary: Diary?,
    dayTodos: List<Todo>,
    trip: Trip?,
    recentEmojis: List<String>,
    look: Look,
    onWrite: (emoji: String?, picker: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val doneN = dayTodos.count { it.isDone }
    val photoN = dayTodos.count { it.photo != null }
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (date == today) "오늘의 기록" else "${date.monthValue}월 ${date.dayOfMonth}일의 기록",
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = look.text,
            )
            if (trip != null) {
                Spacer(Modifier.width(8.dp))
                val (fg, bg) = trip.colors()
                Text(
                    "🧳 ${trip.name}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(bg)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }
        if (doneN > 0 || photoN > 0) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (doneN > 0) AutoChip("✓ 끝낸 일 ${doneN}개", look)
                if (photoN > 0) AutoChip("📷 사진 ${photoN}장", look)
            }
        }
        Spacer(Modifier.height(10.dp))
        when {
            diary != null && !diary.isEmpty -> {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onWrite(null, false) },
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        if (!diary.emoji.isNullOrEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(look.primary.copy(alpha = 0.1f)),
                            ) { Text(diary.emoji, fontSize = 28.sp) }
                            Spacer(Modifier.width(12.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                diary.text.ifBlank { "한 줄은 아직 없어요. 눌러서 적어요" },
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                                color = if (diary.text.isBlank()) look.sub else look.text,
                            )
                            Text("눌러서 고치기", fontSize = 12.sp, color = look.sub, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                    val places = diary.placeList()
                    if (places.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            places.forEach { PlaceChip(it) }
                        }
                    }
                }
            }
            date.isAfter(today) -> {
                Text(
                    "아직 오지 않은 날이에요. 그날이 되면 기분과 한 줄을 남길 수 있어요.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = look.sub,
                )
            }
            else -> {
                Text(
                    if (date == today) "오늘 기분은 어땠어요?" else "이날 기분은 어땠어요?",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = look.text,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    recentEmojis.ifEmpty { DefaultRecentEmojis }.take(6).forEach { em ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(look.fieldBg)
                                .clickable { onWrite(em, false) },
                        ) { Text(em, fontSize = 22.sp) }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, look.primary.copy(alpha = 0.4f), CircleShape)
                            .clickable { onWrite(null, true) },
                    ) { Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = look.primary) }
                }
                Spacer(Modifier.height(6.dp))
                Text("최근에 고른 이모지예요. + 를 누르면 전체에서 골라요", fontSize = 12.sp, color = look.sub)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onWrite(null, false) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, look.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                ) {
                    Text("한 줄 남기기", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = look.primary)
                }
            }
        }
    }
}

@Composable
private fun AutoChip(text: String, look: Look) {
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = look.sub,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(look.fieldBg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

// ───────────────────────── 기록 창 / 여행 창 상태 ─────────────────────────

/** 홈·지도에서 여는 기록 창, 여행 창 상태 */
class RecordsUi {
    var diaryDay by mutableStateOf<Long?>(null)
    var diaryEmoji by mutableStateOf<String?>(null)
    var diaryPicker by mutableStateOf(false)
    var tripId by mutableStateOf<Long?>(null)
    var tripNew by mutableStateOf(false)

    /** 일기 쓸 날 고르기 창이 처음 보여 줄 달 (null 이면 닫힘) */
    var diaryPickMonth by mutableStateOf<YearMonth?>(null)

    /** 홈 + > 일기 추가: 고른 날의 달부터 보여 줘요. 앞으로 올 날을 골라 뒀으면 이번 달부터 */
    fun pickDiaryDay(from: LocalDate) {
        val today = LocalDate.now()
        diaryPickMonth = YearMonth.from(if (from.isAfter(today)) today else from)
    }

    fun openDiary(date: LocalDate, emoji: String? = null, picker: Boolean = false) {
        diaryEmoji = emoji
        diaryPicker = picker
        diaryDay = date.toEpochDay()
    }

    fun openTrip(id: Long) {
        tripNew = false
        tripId = id
    }
}

@Composable
fun rememberRecordsUi(): RecordsUi = remember { RecordsUi() }

/** 기록 창·일기 쓸 날 고르기·새 여행 창·여행 모아보기를 화면 위에 띄워요. */
@Composable
fun RecordsOverlays(vm: TodoViewModel, ui: RecordsUi, look: Look, sundayFirst: Boolean) {
    val trips by vm.trips.collectAsStateWithLifecycle()
    val trip = trips.firstOrNull { it.id == ui.tripId }
    if (ui.tripId != null && trip != null) {
        TripOverview(vm, trip, look, onOpenDiary = { ui.openDiary(it) }, onDismiss = { ui.tripId = null })
    }
    if (ui.tripNew) {
        TripNewSheet(vm, look, sundayFirst, onCreated = { ui.openTrip(it) }, onDismiss = { ui.tripNew = false })
    }
    val pickMonth = ui.diaryPickMonth
    if (pickMonth != null) {
        DiaryDayPickerSheet(
            vm,
            pickMonth,
            look,
            sundayFirst,
            onPick = { date ->
                ui.diaryPickMonth = null
                ui.openDiary(date)
            },
            onDismiss = { ui.diaryPickMonth = null },
        )
    }
    val day = ui.diaryDay
    if (day != null) {
        DiarySheet(vm, LocalDate.ofEpochDay(day), ui.diaryEmoji, ui.diaryPicker, look) { ui.diaryDay = null }
    }
}

// ───────────────────────── 기록 창 ─────────────────────────

/** 하루 기록 창: 기분 이모지, 한 줄, 장소(지금 위치 / 직접 적기) */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiarySheet(vm: TodoViewModel, date: LocalDate, startEmoji: String?, startPicker: Boolean, look: Look, onDismiss: () -> Unit) {
    val diaries by vm.diaries.collectAsStateWithLifecycle()
    val trips by vm.trips.collectAsStateWithLifecycle()
    val recent by vm.settings.recentEmojis.collectAsStateWithLifecycle()
    val old = diaries[date.toEpochDay()]
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var emoji by rememberSaveable(date) { mutableStateOf(startEmoji ?: old?.emoji) }
    var picker by rememberSaveable(date) { mutableStateOf(startPicker) }
    var text by rememberSaveable(date) { mutableStateOf(old?.text ?: "") }
    var places by rememberSaveable(date) { mutableStateOf(old?.placeList() ?: emptyList()) }
    var placeDraft by rememberSaveable(date) { mutableStateOf("") }
    var finding by remember { mutableStateOf(false) }
    var placeMsg by remember { mutableStateOf<String?>(null) }
    val trip = trips.at(date)
    val close = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }
    val addPlace = { p: String ->
        val v = p.trim()
        if (v.isNotEmpty() && v !in places) places = places + v
    }
    val findHere = {
        finding = true
        placeMsg = null
        scope.launch {
            when (val r = Places.here(context)) {
                is Places.Result.Found -> addPlace(r.place)
                is Places.Result.Failed -> placeMsg = r.reason
            }
            finding = false
        }
    }
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) findHere() else placeMsg = "위치 권한을 허용하면 지금 있는 곳을 바로 넣을 수 있어요"
    }
    val canSave = !emoji.isNullOrEmpty() || text.isNotBlank() || places.isNotEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = look.sheetCorner.dp, topEnd = look.sheetCorner.dp),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${date.koLabel()} 기록", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = look.text)
                if (trip != null) {
                    Spacer(Modifier.width(8.dp))
                    val (fg, bg) = trip.colors()
                    Text(
                        "🧳 ${trip.name}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(bg)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(if (emoji != null) look.primary.copy(alpha = 0.1f) else Color.Transparent)
                        .then(if (emoji == null) Modifier.border(2.dp, look.primary.copy(alpha = 0.4f), CircleShape) else Modifier)
                        .clickable { picker = !picker },
                ) {
                    if (emoji != null) Text(emoji!!, fontSize = 34.sp) else Text("+", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = look.primary)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("기분", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = look.text)
                    Text(
                        if (emoji == null) "눌러서 기분 이모지를 골라요" else "눌러서 바꿀 수 있어요",
                        fontSize = 13.sp,
                        color = look.sub,
                    )
                }
                if (emoji != null) {
                    Text(
                        "빼기",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = look.sub,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { emoji = null }
                            .padding(8.dp),
                    )
                }
            }
            if (picker) {
                Spacer(Modifier.height(12.dp))
                EmojiPicker(emoji, recent, look) {
                    emoji = it
                    picker = false
                }
            }
            Spacer(Modifier.height(16.dp))
            HintField(
                value = text,
                onValueChange = { text = it },
                hint = if (date == LocalDate.now()) "오늘 하루를 한 줄로 남겨요" else "이날 있었던 일을 한 줄로 남겨요",
                textColor = look.text,
                hintColor = look.sub,
                cursorColor = look.primary,
                lines = 3,
                fontSize = 15,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(look.fieldBg)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
            Spacer(Modifier.height(18.dp))
            Text("장소", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = look.text)
            Spacer(Modifier.height(8.dp))
            if (places.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    places.forEach { p -> PlaceChip(p) { places = places - p } }
                }
                Spacer(Modifier.height(8.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(dk(Color(0xFFE7F1FC), Color(0xFF1E2D44)))
                        .clickable(enabled = !finding) {
                            if (Places.hasPermission(context)) {
                                findHere()
                            } else {
                                askLocation.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                            }
                        }
                        .padding(horizontal = 12.dp),
                ) {
                    Text("📍", fontSize = 13.sp)
                    Spacer(Modifier.width(4.dp))
                    Text(if (finding) "찾는 중…" else "지금 위치", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = SatBlue)
                }
                Spacer(Modifier.width(8.dp))
                HintField(
                    value = placeDraft,
                    onValueChange = { placeDraft = it },
                    hint = "직접 적기",
                    textColor = look.text,
                    hintColor = look.sub,
                    cursorColor = look.primary,
                    fontSize = 15,
                    onDone = {
                        addPlace(placeDraft)
                        placeDraft = ""
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(look.fieldBg)
                        .padding(horizontal = 12.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "추가",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (placeDraft.isNotBlank()) Color.White else look.sub,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (placeDraft.isNotBlank()) look.primary else look.fieldBg)
                        .clickable(enabled = placeDraft.isNotBlank()) {
                            addPlace(placeDraft)
                            placeDraft = ""
                        }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                )
            }
            placeMsg?.let {
                Text(it, fontSize = 12.sp, color = DangerRed, modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "끝낸 일과 인증 사진은 따로 적지 않아도 함께 모여요.",
                fontSize = 12.sp,
                color = look.sub,
            )
            Spacer(Modifier.height(18.dp))
            Row {
                if (old != null) {
                    OutlinedButton(
                        onClick = {
                            vm.deleteDiary(date)
                            close()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, look.divider),
                        modifier = Modifier.height(52.dp),
                    ) { Text("지우기", color = DangerRed, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(10.dp))
                }
                Button(
                    onClick = {
                        vm.saveDiary(date, emoji, text, places + listOfNotNull(placeDraft.trim().takeIf { it.isNotEmpty() }))
                        close()
                    },
                    enabled = canSave || placeDraft.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = look.primary,
                        disabledContainerColor = look.primary.copy(alpha = 0.35f),
                        disabledContentColor = Color.White,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) { Text("기록 저장", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold) }
            }
        }
    }
}

// ───────────────────────── 일기 쓸 날 고르기 ─────────────────────────

/** 홈 + > 일기 추가: 달력에서 일기 쓸 날을 골라요. 앞으로 올 날은 고를 수 없어요 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryDayPickerSheet(
    vm: TodoViewModel,
    start: YearMonth,
    look: Look,
    sundayFirst: Boolean,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val diaries by vm.diaries.collectAsStateWithLifecycle()
    val today = LocalDate.now()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = look.sheetCorner.dp, topEnd = look.sheetCorner.dp),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            Text("일기 쓸 날 고르기", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = look.text)
            Text(
                "오늘까지만 고를 수 있어요. 이미 일기가 있는 날을 누르면 고쳐요.",
                fontSize = 13.sp,
                color = look.sub,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
            )
            DiaryDayPickerCalendar(start, today, sundayFirst, look, diaries) { date ->
                scope.launch { sheetState.hide() }.invokeOnCompletion { onPick(date) }
            }
        }
    }
}

// ───────────────────────── 새 여행 창 ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TripNewSheet(vm: TodoViewModel, look: Look, sundayFirst: Boolean, onCreated: (Long) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var startDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var endDay by rememberSaveable { mutableStateOf<Long?>(null) }
    // 색은 R G B 0~255로 직접 만들어요. 처음 색은 정해 둔 4가지를 여행 수에 따라 돌아가며
    val trips by vm.trips.collectAsStateWithLifecycle()
    val firstRgb = TripQuickColors[trips.size % 4]
    var red by rememberSaveable { mutableIntStateOf((firstRgb shr 16) and 255) }
    var green by rememberSaveable { mutableIntStateOf((firstRgb shr 8) and 255) }
    var blue by rememberSaveable { mutableIntStateOf(firstRgb and 255) }
    val rgb = rgbOf(red, green, blue)
    var month by rememberSaveable { mutableStateOf(YearMonth.now()) }
    val today = LocalDate.now()
    val start = startDay?.let { LocalDate.ofEpochDay(it) }
    val end = endDay?.let { LocalDate.ofEpochDay(it) }
    val (fg, bg) = tripColorsOf(tripColorCode(rgb))
    val canMake = name.isNotBlank() && start != null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = look.sheetCorner.dp, topEnd = look.sheetCorner.dp),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            Text("새 여행", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = look.text)
            Spacer(Modifier.height(14.dp))
            HintField(
                value = name,
                onValueChange = { name = it },
                hint = "여행 이름 (예: 제주 여행)",
                textColor = look.text,
                hintColor = look.sub,
                cursorColor = look.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(look.fieldBg)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text("날짜", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = look.text)
            Text(
                when {
                    start == null -> "떠나는 날과 돌아오는 날을 차례로 눌러요"
                    end == null -> "${start.koLabel()} 부터 · 돌아오는 날을 눌러요 (당일이면 그대로)"
                    else -> Trip(name = "", startDay = start.toEpochDay(), endDay = end.toEpochDay()).rangeText()
                },
                fontSize = 13.sp,
                color = look.sub,
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
            )
            MonthNav(month, look, onPrev = { month = month.minusMonths(1) }, onNext = { month = month.plusMonths(1) })
            Spacer(Modifier.height(4.dp))
            WeekdayHeader(sundayFirst, look)
            MonthGrid(month, sundayFirst) { date, inMonth ->
                val isStart = date == start
                val isEnd = date == end
                val inRange = start != null && end != null && !date.isBefore(start) && !date.isAfter(end)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .padding(vertical = 3.dp),
                ) {
                    if (inRange && start != end) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .padding(start = if (isStart) 4.dp else 0.dp, end = if (isEnd) 4.dp else 0.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = if (isStart) 18.dp else 0.dp, bottomStart = if (isStart) 18.dp else 0.dp,
                                        topEnd = if (isEnd) 18.dp else 0.dp, bottomEnd = if (isEnd) 18.dp else 0.dp,
                                    ),
                                )
                                .background(bg),
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isStart || isEnd) fg else Color.Transparent)
                            .clickable {
                                val d = date.toEpochDay()
                                val s = startDay
                                when {
                                    s == null || endDay != null -> {
                                        startDay = d
                                        endDay = null
                                    }
                                    d < s -> startDay = d
                                    else -> endDay = d
                                }
                            },
                    ) {
                        Text(
                            "${date.dayOfMonth}",
                            fontSize = 14.sp,
                            fontWeight = if (isStart || isEnd || date == today) FontWeight.ExtraBold else FontWeight.Medium,
                            color = when {
                                isStart || isEnd -> Color.White
                                date == today -> look.primary
                                date.dayOfWeek == DayOfWeek.SUNDAY -> SunRed
                                date.dayOfWeek == DayOfWeek.SATURDAY -> SatBlue
                                else -> look.text
                            }.let { if (inMonth) it else it.copy(alpha = 0.35f) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            // 색 만들기: 지도 칸 색처럼 R G B 0~255
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("색 만들기", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = look.text, modifier = Modifier.weight(1f))
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(tripColorCode(rgb)))
                            .border(1.dp, dk(Color(0x1F000000), Color(0x2EFFFFFF)), RoundedCornerShape(8.dp)),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(rgbHexOf(rgb), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = look.text)
                }
                ColorChannelRow(
                    "R", "여행 색 빨강", Color(0xFFE03131), red,
                    Color(tripColorCode(rgbOf(0, green, blue))), Color(tripColorCode(rgbOf(255, green, blue))),
                    look.text, look.divider,
                ) { red = it }
                ColorChannelRow(
                    "G", "여행 색 초록", Color(0xFF2F9E44), green,
                    Color(tripColorCode(rgbOf(red, 0, blue))), Color(tripColorCode(rgbOf(red, 255, blue))),
                    look.text, look.divider,
                ) { green = it }
                ColorChannelRow(
                    "B", "여행 색 파랑", Color(0xFF1971C2), blue,
                    Color(tripColorCode(rgbOf(red, green, 0))), Color(tripColorCode(rgbOf(red, green, 255))),
                    look.text, look.divider,
                ) { blue = it }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("빠른 색", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = look.sub)
                    TripQuickColors.forEach { c ->
                        val on = c == rgb
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable {
                                    red = (c shr 16) and 255
                                    green = (c shr 8) and 255
                                    blue = c and 255
                                }
                                .semantics {
                                    contentDescription = "빠른 색 ${rgbHexOf(c)}"
                                    selected = on
                                }
                                .border(1.dp, look.divider, CircleShape)
                                .padding(1.dp)
                                .clip(CircleShape)
                                .background(if (on) look.text else A.Card)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(Color(tripColorCode(c))),
                        )
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = {
                    val s = start ?: return@Button
                    vm.addTrip(name, s, end ?: s, tripColorCode(rgb)) { id -> onCreated(id) }
                    scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                },
                enabled = canMake,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = look.primary,
                    disabledContainerColor = look.primary.copy(alpha = 0.35f),
                    disabledContentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) { Text("여행 만들기", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold) }
        }
    }
}

// ───────────────────────── 여행 모아보기 ─────────────────────────

/** 여행 모아보기: 기간·숫자 요약, 준비할 일, 날짜별 기록(기분·사진·장소·한 줄·끝낸 일) */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TripOverview(vm: TodoViewModel, trip: Trip, look: Look, onOpenDiary: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val view = LocalView.current
    val diaries by vm.diaries.collectAsStateWithLifecycle()
    val flow = remember(trip.id, trip.startDay, trip.endDay) { vm.tripTodos(trip) }
    val todos by flow.collectAsState(initial = emptyList())
    val today = LocalDate.now()
    val (fg, bg) = trip.colors()
    val inRange = todos.filter { trip.contains(it.date) }
    val prep = todos.filter { it.tripId == trip.id && it.date < trip.startDay }
    val dayList = (0 until trip.days).map { trip.start.plusDays(it.toLong()) }
    val dayDiaries = dayList.mapNotNull { diaries[it.toEpochDay()] }.filter { !it.isEmpty }
    val placeCount = dayDiaries.flatMap { it.placeList() }.distinct().size
    val photoCount = inRange.count { it.photo != null }
    val allTodos = inRange + prep
    val ended = today.isAfter(trip.end)
    var prepDraft by rememberSaveable(trip.id) { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    val prepDate = vm.prepDate(trip)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(look.fieldBg)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(A.Card)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                ) { Text("‹", fontSize = 28.sp, color = look.text) }
                Text("여행 모아보기", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = look.text)
            }
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(fg)
                        .padding(20.dp),
                ) {
                    Text(
                        trip.status(today),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = fg,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(A.Card.copy(alpha = 0.9f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(trip.name, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    Spacer(Modifier.height(4.dp))
                    Text(trip.rangeText(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.9f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox("기록", "${dayDiaries.size}/${trip.days}일", look, Modifier.weight(1f))
                    StatBox("사진", "${photoCount}장", look, Modifier.weight(1f))
                    StatBox("장소", "${placeCount}곳", look, Modifier.weight(1f))
                    StatBox("할 일", "${allTodos.count { it.isDone }}/${allTodos.size}", look, Modifier.weight(1f))
                }
                if (!ended || prep.isNotEmpty()) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(A.Card)
                            .padding(16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("준비할 일 ", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = look.text)
                            if (prep.isNotEmpty()) Text("${prep.count { it.isDone }}/${prep.size}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = look.sub)
                        }
                        prep.forEach { t ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 40.dp)
                                    .clickable {
                                        if (!t.isDone) view.doneHaptic()
                                        vm.toggleDone(t)
                                    },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (t.isDone) fg else Color.Transparent)
                                        .border(1.5.dp, fg, RoundedCornerShape(7.dp)),
                                ) { if (t.isDone) Text("✓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    t.title,
                                    fontSize = 15.sp,
                                    color = if (t.isDone) look.sub else look.text,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    "${LocalDate.ofEpochDay(t.date).monthValue}/${LocalDate.ofEpochDay(t.date).dayOfMonth}",
                                    fontSize = 12.sp,
                                    color = look.sub,
                                )
                            }
                        }
                        if (!ended) {
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                HintField(
                                    value = prepDraft,
                                    onValueChange = { prepDraft = it },
                                    hint = "${prepDate.monthValue}월 ${prepDate.dayOfMonth}일 할 일로 추가돼요",
                                    textColor = look.text,
                                    hintColor = look.sub,
                                    cursorColor = fg,
                                    fontSize = 15,
                                    onDone = {
                                        vm.addPrep(trip, prepDraft)
                                        prepDraft = ""
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(look.fieldBg)
                                        .padding(horizontal = 12.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "추가",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (prepDraft.isNotBlank()) Color.White else look.sub,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (prepDraft.isNotBlank()) fg else look.fieldBg)
                                        .clickable(enabled = prepDraft.isNotBlank()) {
                                            vm.addPrep(trip, prepDraft)
                                            prepDraft = ""
                                        }
                                        .padding(horizontal = 16.dp, vertical = 11.dp),
                                )
                            }
                        }
                    }
                }
                Text("날짜별 기록", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = look.text, modifier = Modifier.padding(start = 4.dp))
                dayList.forEachIndexed { i, d ->
                    val dv = diaries[d.toEpochDay()]
                    val dayTodos = inRange.filter { it.date == d.toEpochDay() }
                    val photos = dayTodos.mapNotNull { it.photo }
                    val done = dayTodos.filter { it.isDone }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(A.Card)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${i + 1}일째",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = fg,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(d.koLabel(), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = look.sub, modifier = Modifier.weight(1f))
                            if (!dv?.emoji.isNullOrEmpty()) Text(dv!!.emoji!!, fontSize = 24.sp)
                        }
                        if (photos.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                photos.forEach { PhotoThumb(it, 84.dp) }
                            }
                        }
                        val places = dv?.placeList().orEmpty()
                        if (places.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                places.forEach { PlaceChip(it) }
                            }
                        }
                        if (!dv?.text.isNullOrBlank()) {
                            Text(dv!!.text, fontSize = 14.sp, lineHeight = 21.sp, color = look.text)
                        }
                        if (done.isNotEmpty()) {
                            Text("끝낸 일 · " + done.joinToString(", ") { it.title }, fontSize = 12.sp, color = look.sub)
                        }
                        if (!d.isAfter(today)) {
                            OutlinedButton(
                                onClick = { onOpenDiary(d) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, look.divider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp),
                            ) {
                                Text(
                                    if (dv == null || dv.isEmpty) "기록 남기기" else "기록 고치기",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = look.text,
                                )
                            }
                        } else if (dv == null && photos.isEmpty() && done.isEmpty()) {
                            Text("아직 오지 않은 날이에요", fontSize = 13.sp, color = look.sub)
                        }
                    }
                }
                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("여행 지우기", color = DangerRed, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("'${trip.name}' 여행을 지울까요?") },
                text = { Text("여행만 지워지고, 그 기간의 할 일·사진·기록은 그대로 남아요.") },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = false
                        vm.deleteTrip(trip)
                        onDismiss()
                    }) { Text("지우기", color = DangerRed) }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("취소", color = Color.Gray) } },
                containerColor = A.Card,
            )
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, look: Look, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(A.Card)
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        Text(label, fontSize = 12.sp, color = look.sub)
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = look.text, maxLines = 1)
    }
}

/** 날짜 칸 위에 그리는 여행 띠의 모양 (시작·끝은 둥글게) */
fun tripBandShape(isStart: Boolean, isEnd: Boolean) = RoundedCornerShape(
    topStart = if (isStart) 17.dp else 0.dp, bottomStart = if (isStart) 17.dp else 0.dp,
    topEnd = if (isEnd) 17.dp else 0.dp, bottomEnd = if (isEnd) 17.dp else 0.dp,
)

/** 다른 파일에서 쓰는 CompositionLocalProvider 줄임 */
@Composable
fun ProvideTrips(trips: List<Trip>, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalTrips provides trips, content = content)
}
