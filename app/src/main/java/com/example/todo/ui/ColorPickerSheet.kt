package com.example.todo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.catColorCode
import com.example.todo.ui.theme.mixRgbInt
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** 색상 선택 1쪽 맨 윗줄: 빨주노초파남보 (0xRRGGBB) */
val PaletteBase: List<Pair<String, Int>> = listOf(
    "빨강" to 0xE03131,
    "주황" to 0xF76707,
    "노랑" to 0xFAB005,
    "초록" to 0x2F9E44,
    "파랑" to 0x1C7ED6,
    "남색" to 0x2B3990,
    "보라" to 0x7B2FBE,
)

/** 아래 줄로 갈수록 흰색과 섞는 정도 (5줄) */
private val PaletteMix = listOf(0f, 0.2f, 0.4f, 0.6f, 0.78f)
private val PaletteStep = listOf("", " 조금 옅게", " 옅게", " 더 옅게", " 아주 옅게")

/** 색상 선택 1쪽의 35가지 색: 5줄 × 7칸, (읽어 줄 이름, 0xRRGGBB) */
val PaletteColors: List<List<Pair<String, Int>>> = PaletteMix.mapIndexed { row, t ->
    PaletteBase.map { (name, rgb) -> (name + PaletteStep[row]) to mixRgbInt(rgb, 0xFFFFFF, t) }
}

/** HSV(색조 0~360, 채도 0~1, 밝기 0~1) → 0xRRGGBB */
fun hsvToRgb(h: Float, s: Float, v: Float): Int {
    val hh = if (h >= 360f) 359.9f else max(0f, h)
    fun f(n: Int): Int {
        val k = (n + hh / 60f) % 6f
        val x = v - v * s * max(0f, min(min(k, 4f - k), 1f))
        return (x * 255f).roundToInt().coerceIn(0, 255)
    }
    return (f(5) shl 16) or (f(3) shl 8) or f(1)
}

/** 0xRRGGBB → HSV (색조 0~360, 채도 0~1, 밝기 0~1) */
fun rgbToHsv(rgb: Int): FloatArray {
    val r = ((rgb shr 16) and 255) / 255f
    val g = ((rgb shr 8) and 255) / 255f
    val b = (rgb and 255) / 255f
    val mx = max(r, max(g, b))
    val mn = min(r, min(g, b))
    val d = mx - mn
    var h = 0f
    if (d > 0f) {
        h = when (mx) {
            r -> ((g - b) / d) % 6f
            g -> (b - r) / d + 2f
            else -> (r - g) / d + 4f
        } * 60f
        if (h < 0f) h += 360f
    }
    return floatArrayOf(h, if (mx > 0f) d / mx else 0f, mx)
}

fun rgbHex(rgb: Int): String = "#%06X".format(rgb and 0xFFFFFF)

/** 색 코드 칸에 적은 글자를 '#' + 16진수 6자리 이내로 다듬어요 */
private fun cleanHex(text: String): String =
    "#" + text.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6)

/** 화면에 칠할 색 (0xRRGGBB → Color) */
private fun rgbColor(rgb: Int): Color = Color(catColorCode(rgb))

/**
 * 색상 선택 (1.5.3): 아래에서 올라오는 시트, 옆으로 넘기는 2쪽.
 * 1쪽은 7열×5행 색 표 (맨 윗줄이 빨주노초파남보, 아래로 갈수록 옅게),
 * 2쪽은 사각형(가로 채도, 세로 밝기) + 색조 막대 + 색 코드(#RRGGBB) 칸.
 * '확인'을 누르면 고른 색(0xRRGGBB)을 onPick으로 넘겨요.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPickerSheet(initialRgb: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val start = remember(initialRgb) { rgbToHsv(initialRgb and 0xFFFFFF) }
    var rgb by rememberSaveable { mutableIntStateOf(initialRgb and 0xFFFFFF) }
    var hue by rememberSaveable { mutableFloatStateOf(start[0]) }
    var sat by rememberSaveable { mutableFloatStateOf(start[1]) }
    var value by rememberSaveable { mutableFloatStateOf(start[2]) }
    var hexText by rememberSaveable { mutableStateOf(rgbHex(initialRgb)) }
    val pager = rememberPagerState(pageCount = { 2 })

    fun setRgb(c: Int, keepText: Boolean = false) {
        rgb = c and 0xFFFFFF
        val hsv = rgbToHsv(rgb)
        // 회색(채도 0)이나 검정(밝기 0)이면 색조를 그대로 둬요
        if (hsv[1] > 0f && hsv[2] > 0f) hue = hsv[0]
        sat = hsv[1]
        value = hsv[2]
        if (!keepText) hexText = rgbHex(rgb)
    }

    fun setHsv(h: Float, s: Float, v: Float) {
        hue = h
        sat = s
        value = v
        rgb = hsvToRgb(h, s, v)
        hexText = rgbHex(rgb)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        // 사각형·막대를 끌 때 시트가 같이 내려가지 않게
        sheetGesturesEnabled = false,
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            Modifier
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("색상 선택", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
            Spacer(Modifier.height(12.dp))
            HorizontalPager(
                state = pager,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(304.dp),
            ) { page ->
                if (page == 0) {
                    PaletteGrid(rgb) { setRgb(it) }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        SatValSquare(hue, sat, value) { s, v -> setHsv(hue, s, v) }
                        HueBar(hue) { h -> setHsv(h, sat, value) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(rgbColor(rgb))
                                    .border(1.dp, Color.Black.copy(alpha = 0.12f), CircleShape),
                            )
                            Spacer(Modifier.width(12.dp))
                            HintField(
                                value = hexText,
                                onValueChange = { t ->
                                    val v = cleanHex(t)
                                    hexText = v
                                    if (v.length == 7) setRgb(v.substring(1).toInt(16), keepText = true)
                                },
                                hint = "#RRGGBB",
                                textColor = A.Text,
                                hintColor = A.Sub,
                                cursorColor = A.Primary,
                                fontSize = 17,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(A.Bg)
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .semantics { contentDescription = "색 코드" },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            // 쪽 표시 점: 눌러도 넘어가요
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf("색 표", "직접 고르기").forEachIndexed { i, label ->
                    val on = pager.currentPage == i
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .selectable(selected = on, role = Role.Tab) { scope.launch { pager.animateScrollToPage(i) } }
                            .semantics { contentDescription = label },
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (on) A.Text else A.Border),
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    val picked = rgb
                    scope.launch { sheetState.hide() }.invokeOnCompletion { onPick(picked) }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = A.Primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) { Text("확인", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

/** 1쪽: 7열 × 5행 색 동그라미 */
@Composable
private fun PaletteGrid(selected: Int, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
        PaletteColors.forEach { row ->
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                row.forEach { (name, c) ->
                    val on = c == selected
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(if (on) 2.5.dp else 1.dp, if (on) A.Text else A.Divider, CircleShape)
                            .selectable(selected = on, role = Role.RadioButton) { onPick(c) }
                            .semantics { contentDescription = name },
                    ) {
                        Box(
                            Modifier
                                .size(if (on) 30.dp else 38.dp)
                                .clip(CircleShape)
                                .background(rgbColor(c)),
                        )
                    }
                }
            }
        }
    }
}

/** 2쪽 위: 가로는 채도(왼쪽 흰색 → 오른쪽 그 색조), 세로는 밝기(아래로 갈수록 검정) */
@Composable
private fun SatValSquare(hue: Float, sat: Float, value: Float, onChange: (Float, Float) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val pure = rgbColor(hsvToRgb(hue, 1f, 1f))
    val change by rememberUpdatedState(onChange)
    Box(
        Modifier
            .fillMaxWidth()
            .height(200.dp)
            .semantics {
                contentDescription = "채도와 밝기"
                stateDescription = "채도 ${(sat * 100).roundToInt()}%, 밝기 ${(value * 100).roundToInt()}%"
            }
            .pointerInput(Unit) {
                fun at(o: Offset) {
                    val s = (o.x / size.width).coerceIn(0f, 1f)
                    val v = 1f - (o.y / size.height).coerceIn(0f, 1f)
                    change(s, v)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    at(down.position)
                    drag(down.id) {
                        it.consume()
                        at(it.position)
                    }
                }
            },
    ) {
        Box(
            Modifier
                .matchParentSize()
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(Color.White, pure)))
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black))),
        )
        Canvas(Modifier.matchParentSize()) {
            val p = Offset(sat * size.width, (1f - value) * size.height)
            drawCircle(Color.Black.copy(alpha = 0.35f), radius = 11.5.dp.toPx(), center = p, style = Stroke(1.dp.toPx()))
            drawCircle(Color.White, radius = 9.5.dp.toPx(), center = p, style = Stroke(3.dp.toPx()))
        }
    }
}

/** 2쪽 가운데: 색조 막대 (빨강 → 노랑 → 초록 → 하늘 → 파랑 → 자홍 → 빨강) */
@Composable
private fun HueBar(hue: Float, onChange: (Float) -> Unit) {
    val rainbow = listOf(0xFF0000, 0xFFFF00, 0x00FF00, 0x00FFFF, 0x0000FF, 0xFF00FF, 0xFF0000).map { rgbColor(it) }
    val change by rememberUpdatedState(onChange)
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(28.dp)
            .semantics {
                contentDescription = "색조"
                stateDescription = "${hue.roundToInt()}도"
            }
            .pointerInput(Unit) {
                fun at(o: Offset) = change((o.x / size.width).coerceIn(0f, 1f) * 360f)
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    at(down.position)
                    drag(down.id) {
                        it.consume()
                        at(it.position)
                    }
                }
            },
    ) {
        Box(
            Modifier
                .matchParentSize()
                .padding(vertical = 4.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.horizontalGradient(rainbow)),
        )
        Canvas(Modifier.matchParentSize()) {
            val p = Offset(hue / 360f * size.width, size.height / 2f)
            drawCircle(rgbColor(hsvToRgb(hue, 1f, 1f)), radius = 12.dp.toPx(), center = p)
            drawCircle(Color.White, radius = 12.dp.toPx(), center = p, style = Stroke(4.dp.toPx()))
            drawCircle(Color.Black.copy(alpha = 0.3f), radius = 14.dp.toPx(), center = p, style = Stroke(1.dp.toPx()))
        }
    }
}
