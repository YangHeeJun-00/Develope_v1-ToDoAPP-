package com.example.todo.ui.a

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todo.ui.ReleaseNote
import com.example.todo.ui.ReleaseNotes
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.LookA
import com.example.todo.ui.theme.ThemeState
import com.example.todo.ui.theme.brightFg
import com.example.todo.ui.theme.dk
import kotlin.math.sin

// ───────────────────────── 업데이트 히스토리 지도 ─────────────────────────

/** 정거장 한 줄 높이, 지도 위아래 여백 */
private val ROW: Dp = 64.dp
private val TOP: Dp = 10.dp

/** 버전대(1.0, 1.1, …)마다 색: 1.0 회색, 1.1 초록, 1.2 주황, 1.3 청록, 1.4 보라, 1.5 파랑, 그다음은 분홍·노랑으로 돌아가요 */
private val SeriesColors = listOf(
    Color(0xFF6B7080),
    Color(0xFF2F9E44),
    Color(0xFFE8590C),
    Color(0xFF0B7285),
    Color(0xFF7048E8),
    Color(0xFF2B4ACB),
    Color(0xFFE64980),
    Color(0xFFF08C00),
)

/** "1.5.2" → "1.5" */
private fun seriesOf(version: String): String = version.split('.').take(2).joinToString(".")

private fun seriesBase(version: String): Color {
    val minor = version.split('.').getOrNull(1)?.toIntOrNull() ?: 0
    return SeriesColors[minor.mod(SeriesColors.size)]
}

/** 1.1.0, 1.2.0 같은 큰 업데이트는 큰 정거장 */
private fun isMajor(version: String): Boolean = version.endsWith(".0")

/** 정거장 가로 위치(dp): 길이 왼쪽 띠 안에서 구불구불 내려가요 */
private fun stationX(i: Int): Float = 50f + 22f * sin(i * 0.95f)

private fun tagOf(i: Int, count: Int): String? = when (i) {
    0 -> "지금 버전"
    count - 1 -> "출발"
    else -> null
}

/**
 * 설정 > 업데이트 내역: 긴 목록 대신 버전을 정거장으로 이은 지도.
 * 맨 아래 1.0.0에서 출발해 위로 갈수록 최근이고, 정거장을 누르면 아래 창에 그 버전에서 바뀐 내용이 떠요.
 */
@Composable
fun ReleaseHistoryA(modifier: Modifier, onBack: () -> Unit) {
    val notes = ReleaseNotes
    var open by rememberSaveable { mutableStateOf<Int?>(null) }

    Column(
        modifier
            .fillMaxSize()
            .background(A.Bg)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClickLabel = "설정으로 돌아가기", onClick = onBack),
            ) { Text("‹", fontSize = 28.sp, color = A.Text) }
            Spacer(Modifier.width(4.dp))
            Text("업데이트 히스토리", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
        }
        Text(
            "정거장을 누르면 그 버전에서 바뀐 내용을 볼 수 있어요.",
            fontSize = 14.sp,
            color = A.Sub,
            lineHeight = 20.sp,
            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 14.dp),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(A.Card)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            HistoryMap(notes, selected = open) { open = it }
        }
        Text(
            "맨 아래 1.0.0에서 출발해 위로 올라올수록 최근이에요. 큰 정거장은 1.1, 1.2 같은 큰 업데이트예요.",
            fontSize = 12.sp,
            color = A.Sub,
            lineHeight = 18.sp,
            modifier = Modifier.padding(start = 4.dp, top = 10.dp, end = 4.dp),
        )
    }

    open?.let { i ->
        ReleaseDetailSheet(notes, i.coerceIn(0, notes.lastIndex), onMove = { open = it }, onDismiss = { open = null })
    }
}

@Composable
private fun HistoryMap(notes: List<ReleaseNote>, selected: Int?, onOpen: (Int) -> Unit) {
    val count = notes.size
    // 같은 버전대끼리 연한 띠로 묶어요 (지도의 구역처럼)
    val bands = remember(notes) {
        buildList {
            var from = 0
            for (i in 1..count) {
                if (i == count || seriesOf(notes[i].version) != seriesOf(notes[from].version)) {
                    add(from to i - 1)
                    from = i
                }
            }
        }
    }
    val road = dk(Color(0xFFC5CAD8), Color(0xFF4A4F63))
    val roadLine = A.Card
    val bandAlpha = if (ThemeState.dark) 0.13f else 0.07f

    Box(
        Modifier
            .fillMaxWidth()
            .height(TOP * 2 + ROW * count),
    ) {
        bands.forEach { (from, to) ->
            Box(
                Modifier
                    .offset(y = TOP + ROW * from + 3.dp)
                    .fillMaxWidth()
                    .height(ROW * (to - from + 1) - 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(brightFg(seriesBase(notes[from].version)).copy(alpha = bandAlpha)),
            )
        }
        // 길: 정거장 사이를 부드러운 곡선으로 잇고, 가운데에 점선
        Canvas(Modifier.fillMaxWidth().height(TOP * 2 + ROW * count)) {
            if (count < 2) return@Canvas
            val half = (ROW / 2).toPx()
            fun x(i: Int) = stationX(i).dp.toPx()
            fun y(i: Int) = (TOP + ROW * i).toPx() + half
            val path = Path().apply {
                moveTo(x(0), y(0))
                for (i in 1 until count) {
                    cubicTo(x(i - 1), y(i - 1) + half, x(i), y(i) - half, x(i), y(i))
                }
            }
            drawPath(path, road, style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round))
            drawPath(
                path,
                roadLine,
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 7.dp.toPx())),
                ),
            )
        }
        notes.forEachIndexed { i, note ->
            val tag = tagOf(i, count)
            val big = isMajor(note.version)
            val r = if (big) 17.dp else 10.dp
            Box(
                Modifier
                    .offset(y = TOP + ROW * i)
                    .fillMaxWidth()
                    .height(ROW)
                    .clickable(onClickLabel = "자세히 보기") { onOpen(i) },
            ) {
                Station(
                    big = big,
                    label = seriesOf(note.version),
                    base = seriesBase(note.version),
                    on = selected == i,
                    now = i == 0,
                    modifier = Modifier.offset(x = stationX(i).dp - r - 7.dp, y = ROW / 2 - r - 7.dp),
                )
                Column(
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 100.dp, end = 6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            note.version,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (i == 0) A.Primary else A.Text,
                        )
                        if (tag != null) {
                            Spacer(Modifier.width(6.dp))
                            Tag(tag, now = i == 0)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        note.title,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        color = A.Sub,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** 정거장 동그라미: 큰 업데이트는 색을 채우고 "1.5"처럼 적어요. 고른 정거장은 바깥 고리 */
@Composable
private fun Station(big: Boolean, label: String, base: Color, on: Boolean, now: Boolean, modifier: Modifier) {
    val r = if (big) 17.dp else 10.dp
    val bright = brightFg(base)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(r * 2 + 14.dp)
            .clearAndSetSemantics { },
    ) {
        when {
            on -> Box(Modifier.size(r * 2 + 14.dp).border(3.dp, bright, CircleShape))
            now -> Box(Modifier.size(r * 2 + 8.dp).clip(CircleShape).background(bright.copy(alpha = 0.2f)))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(r * 2)
                .clip(CircleShape)
                .background(if (big) base else A.Card)
                .then(if (big) Modifier else Modifier.border(3.5.dp, bright, CircleShape)),
        ) {
            if (big) Text(label, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
    }
}

@Composable
private fun Tag(text: String, now: Boolean) {
    Text(
        text,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        color = if (now) Color.White else A.Sub,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (now) A.Primary else A.None.second)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

/** 정거장을 누르면 뜨는 창: 버전, 짧은 제목, 바뀐 내용, ‹ 이전 / 다음 › 버전으로 옮기기 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReleaseDetailSheet(notes: List<ReleaseNote>, index: Int, onMove: (Int) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val note = notes[index]
    val base = seriesBase(note.version)
    val bright = brightFg(base)
    val tag = tagOf(index, notes.size)
    val older = notes.getOrNull(index + 1)
    val newer = if (index > 0) notes[index - 1] else null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = LookA.sheetCorner.dp, topEnd = LookA.sheetCorner.dp),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    note.version,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(base)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                )
                if (tag != null) {
                    Spacer(Modifier.width(8.dp))
                    Tag(tag, now = index == 0)
                }
                Spacer(Modifier.weight(1f))
                Text("${notes.size - index}번째 버전", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = A.Sub)
            }
            Spacer(Modifier.height(12.dp))
            Text(note.title, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = A.Text, lineHeight = 26.sp)
            Spacer(Modifier.height(12.dp))
            note.note.split('\n').filter { it.isNotBlank() }.forEach { line ->
                Row(Modifier.padding(bottom = 8.dp)) {
                    Box(
                        Modifier
                            .padding(top = 7.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(bright),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(line, fontSize = 14.sp, lineHeight = 21.sp, color = A.Text, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(4.dp))
            Row {
                MoveButton(
                    text = if (older != null) "‹ 이전 ${older.version}" else "처음 버전이에요",
                    enabled = older != null,
                    modifier = Modifier.weight(1f),
                ) { onMove(index + 1) }
                Spacer(Modifier.width(8.dp))
                MoveButton(
                    text = if (newer != null) "다음 ${newer.version} ›" else "가장 최근이에요",
                    enabled = newer != null,
                    modifier = Modifier.weight(1f),
                ) { onMove(index - 1) }
            }
        }
    }
}

@Composable
private fun MoveButton(text: String, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (enabled) A.Border else A.Divider),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = A.Primary,
            disabledContentColor = A.Sub.copy(alpha = 0.6f),
        ),
        modifier = modifier.height(46.dp),
    ) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}
