package com.example.todo.ui

import androidx.activity.compose.BackHandler
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.data.Diary
import com.example.todo.data.KoreaMap
import com.example.todo.data.MapRegion
import com.example.todo.data.Photos
import com.example.todo.data.RegionMark
import com.example.todo.data.Trip
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.CurrentLook
import com.example.todo.ui.theme.Look
import com.example.todo.ui.theme.SunRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import com.example.todo.ui.theme.dk

// ───────────────────────── 지도 색 ─────────────────────────

/** 지도 탭에서 쓰는 색 */
private class MapLook(
    val sea: Color,
    val regionLine: Color,
    val provinceLine: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val soft: Color,
    val dashed: Color,
    val field: Color,
    /** 아직 안 칠한 땅 */
    val land: Color,
    /** 처음 쓰는 색 6가지 (최근 쓴 색이 없을 때) */
    val palette: List<Int>,
)

private val MapA: MapLook get() = MapLook(
    sea = dk(Color(0xFFE3EAF8), Color(0xFF182036)),
    regionLine = dk(Color(0xFFD3D9EA), Color(0xFF2C3350)),
    provinceLine = dk(Color(0xFF8C94B0), Color(0xFF6B7394)),
    ink = A.Text,
    muted = A.Sub,
    line = dk(Color(0xFFD5D9E8), Color(0xFF2F3346)),
    soft = A.LightBlue,
    dashed = dk(Color(0xFFAEB8E6), Color(0xFF4A5794)),
    field = A.Bg,
    land = dk(Color.White, Color(0xFF2B3045)),
    palette = listOf(0xFF4C6EF5, 0xFF12B886, 0xFFFAB005, 0xFFFD7E14, 0xFFE64980, 0xFF7950F2).map { it.toInt() },
)

private val CurrentMapLook: MapLook get() = MapA

// ───────────────────────── 지도 모양 ─────────────────────────

/** 지역마다 미리 만들어 둔 경계 Path */
private class MapPaths(val regions: List<Path>, val borders: Path, val provinces: Path)

private fun ringsPath(rings: List<FloatArray>, into: Path = Path()): Path = into.apply {
    rings.forEach { r ->
        moveTo(r[0], r[1])
        var i = 2
        while (i + 1 < r.size) {
            lineTo(r[i], r[i + 1])
            i += 2
        }
        close()
    }
}

private fun buildPaths(map: KoreaMap): MapPaths {
    val regions = map.regions.map { r -> ringsPath(r.rings).apply { fillType = PathFillType.EvenOdd } }
    val borders = Path()
    map.regions.forEach { ringsPath(it.rings, borders) }
    val provinces = ringsPath(map.provinceRings)
    return MapPaths(regions, borders, provinces)
}

private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

/** 사진을 지역 상자에 꽉 차게 (남는 쪽은 잘라서) 그려요. 지역 모양으로 잘린 채로. */
private fun DrawScope.drawCover(bmp: Bitmap, box: FloatArray) {
    val bw = box[2] - box[0]
    val bh = box[3] - box[1]
    val ar = if (bmp.height > 0) bmp.width.toFloat() / bmp.height else 4f / 3f
    var w = bw
    var h = bw / ar
    if (h < bh) {
        h = bh
        w = bh * ar
    }
    val x = box[0] - (w - bw) / 2
    val y = box[1] - (h - bh) / 2
    drawIntoCanvas { it.nativeCanvas.drawBitmap(bmp, null, RectF(x, y, x + w, y + h), bitmapPaint) }
}

/** 한 지역 채우기: 사진이 있으면 사진, 아니면 색 */
private fun DrawScope.fillRegion(path: Path, box: FloatArray, color: Color, photo: Bitmap?) {
    if (photo != null) {
        clipPath(path) { drawCover(photo, box) }
    } else {
        drawPath(path, color)
    }
}

private fun epochDate(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

private fun hex(c: Int): String = "#%02X%02X%02X".format((c shr 16) and 255, (c shr 8) and 255, c and 255)

private fun rgb(r: Int, g: Int, b: Int): Int = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

/** 사진 여러 장을 한 번에 읽어 둬요 (지도에 사진으로 채운 지역용) */
@Composable
private fun rememberCoverBitmaps(names: Set<String>): Map<String, Bitmap> {
    val context = LocalContext.current
    val state = produceState(emptyMap<String, Bitmap>(), names) {
        val prev = value
        val next = HashMap<String, Bitmap>()
        names.forEach { n ->
            val bmp = prev[n] ?: Photos.load(context, n, 640)
            if (bmp != null) next[n] = bmp
        }
        value = next
    }
    return state.value
}

// ───────────────────────── 지도 탭 ─────────────────────────

/**
 * 지도 탭: 국내(시·군 162곳, 울릉도·독도 따로) / 세계(대륙을 누르면 그 대륙의 나라들).
 * 지역·나라를 누르면 색·사진을 넣는 창이 열려요.
 * 두 손가락으로 확대, 끌어서 이동. 오른쪽 아래 + − 전체 버튼.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapScreen(vm: TodoViewModel, records: RecordsUi, modifier: Modifier = Modifier) {
    val ml = CurrentMapLook
    val look = CurrentLook
    val marks by vm.regions.collectAsStateWithLifecycle()
    val trips by vm.trips.collectAsStateWithLifecycle()
    val diaries by vm.diaries.collectAsStateWithLifecycle()
    // 보는 지도: "kr" 국내, "world" 세계(대륙 고르기), "cont:asia" 같은 대륙별 나라 지도
    var scope by rememberSaveable { mutableStateOf("kr") }
    val context = LocalContext.current
    val asset = when {
        scope == "kr" -> "korea_map.json"
        scope == "world" -> "world_map.json"
        scope == "jp" -> "map_japan.json"
        else -> "map_${scope.removePrefix("cont:")}.json"
    }
    val km by produceState<KoreaMap?>(null, asset) {
        value = null
        value = withContext(Dispatchers.Default) { KoreaMap.get(context, asset) }
    }
    val map = km
    val paths = remember(map) { map?.let(::buildPaths) }
    val isWorld = scope == "world"
    // 위로 한 칸: 일본 지역 → 아시아, 대륙 → 세계
    val upScope = when {
        scope == "jp" -> "cont:asia"
        scope.startsWith("cont:") -> "world"
        else -> null
    }
    BackHandler(enabled = upScope != null) { upScope?.let { scope = it } }

    var zoom by rememberSaveable(scope) { mutableFloatStateOf(1f) }
    var panX by rememberSaveable(scope) { mutableStateOf<Float?>(null) }
    var panY by rememberSaveable(scope) { mutableStateOf<Float?>(null) }
    var view by remember { mutableStateOf(IntSize.Zero) }
    var editId by rememberSaveable(scope) { mutableStateOf<String?>(null) }

    // 일본은 지역(도도부현)별로 기록해요. 일본 안에서 칠한 곳이 있으면 아시아·세계 지도에서도 일본이 칠해져 보여요
    val jpMark = remember(marks) { marks.values.filter { it.regionId.startsWith("jp:") }.maxByOrNull { it.paintedAt } }
    fun markOf(id: String) = marks[id] ?: if (id == JAPAN_ID) jpMark else null
    val covers = remember(marks) { marks.values.mapNotNull { it.coverPhoto() }.toSet() }
    val bitmaps = rememberCoverBitmaps(covers)

    val density = LocalContext.current.resources.displayMetrics.density
    val margin = 30f * density

    fun s0(): Float = if (map == null || view.width == 0) 1f else min(view.width / map.width, view.height / map.height)
    fun clampL(v: Float, z: Float): Float {
        val w = (map?.width ?: 1f) * s0() * z
        return if (w <= view.width) (view.width - w) / 2 else v.coerceIn(view.width - w - margin, margin)
    }
    fun clampT(v: Float, z: Float): Float {
        val h = (map?.height ?: 1f) * s0() * z
        return if (h <= view.height) (view.height - h) / 2 else v.coerceIn(view.height - h - margin, margin)
    }
    fun curL(): Float = clampL(panX ?: ((view.width - (map?.width ?: 0f) * s0() * zoom) / 2), zoom)
    fun curT(): Float = clampT(panY ?: ((view.height - (map?.height ?: 0f) * s0() * zoom) / 2), zoom)
    fun zoomTo(target: Float, fx: Float = view.width / 2f, fy: Float = view.height / 2f) {
        val z2 = target.coerceIn(1f, 6f)
        val f = z2 / zoom
        val l = curL()
        val t = curT()
        zoom = z2
        panX = clampL(fx - (fx - l) * f, z2)
        panY = clampT(fy - (fy - t) * f, z2)
    }
    fun focus(r: MapRegion) {
        val s = s0()
        val bw = max(8f, r.box[2] - r.box[0])
        val bh = max(8f, r.box[3] - r.box[1])
        val z = min(view.width * 0.45f / (bw * s), view.height * 0.45f / (bh * s)).coerceIn(1f, 4f)
        val cx = (r.box[0] + r.box[2]) / 2
        val cy = (r.box[1] + r.box[3]) / 2
        zoom = z
        panX = clampL(view.width / 2f - cx * s * z, z)
        panY = clampT(view.height / 2f - cy * s * z, z)
    }
    val labelPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER } }
    val haloPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            color = android.graphics.Color.WHITE
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(A.Bg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp, bottom = 12.dp),
    ) {
        // 제목 + 다녀온 곳 수
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Text(
                "지도",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = A.Text,
                modifier = Modifier.weight(1f),
            )
            val ids = remember(map) { map?.regions?.map { it.id }?.toSet().orEmpty() }
            Text(
                "다녀온 곳 ${ids.count { markOf(it) != null }} / ${ids.size}",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = look.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(ml.soft)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        // 국내 / 세계, 대륙 안에서는 ‹ 세계 + 대륙 이름
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModePill("국내", scope == "kr", ml, look) { scope = "kr" }
            ModePill("세계", scope != "kr", ml, look) { if (scope == "kr") scope = "world" }
            if (upScope != null) {
                Text(
                    "‹ " + (if (scope == "jp") "일본" else CONTINENT_NAMES[scope.removePrefix("cont:")] ?: ""),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ml.ink,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { upScope?.let { scope = it } }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            } else if (isWorld) {
                Text("대륙을 눌러 나라별로 기록해요", fontSize = 13.sp, color = ml.muted)
            }
        }
        Spacer(Modifier.height(10.dp))

        // 지도
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(ml.sea),
        ) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .onSizeChanged { view = it }
                    .semantics { contentDescription = "우리나라 지도. 지역을 누르면 색과 사진을 넣는 창이 열려요" }
                    .pointerInput(map) {
                        detectTapGestures { p ->
                            val m = map ?: return@detectTapGestures
                            val s = s0() * zoom
                            val hit = m.hit((p.x - curL()) / s, (p.y - curT()) / s)
                            if (hit != null) {
                                // 세계 지도에서는 누른 나라의 대륙 지도로 들어가요
                                when {
                                    scope == "world" -> scope = "cont:" + hit.prov
                                    // 아시아 지도에서 일본을 누르면 일본 지역 지도로
                                    hit.id == JAPAN_ID && scope.startsWith("cont:") -> scope = "jp"
                                    else -> editId = hit.id
                                }
                            }
                        }
                    }
                    .pointerInput(map) {
                        detectTransformGestures { centroid, pan, zoomChange, _ ->
                            val z = zoom
                            val z2 = (z * zoomChange).coerceIn(1f, 6f)
                            val f = z2 / z
                            val l = curL()
                            val t = curT()
                            zoom = z2
                            panX = clampL(centroid.x - (centroid.x - l) * f + pan.x, z2)
                            panY = clampT(centroid.y - (centroid.y - t) * f + pan.y, z2)
                        }
                    },
            ) {
                val m = map ?: return@Canvas
                val p = paths ?: return@Canvas
                val z = zoom
                val s = s0() * z
                val l = curL()
                val t = curT()
                val sel = editId
                withTransform({
                    translate(l, t)
                    scale(s, s, Offset.Zero)
                }) {
                    m.regions.forEachIndexed { i, r ->
                        val mark = markOf(r.id)
                        val photo = mark?.coverPhoto()?.let { bitmaps[it] }
                        fillRegion(p.regions[i], r.box, if (mark != null) Color(mark.color) else ml.land, photo)
                    }
                    drawPath(p.borders, ml.regionLine, style = Stroke(0.8.dp.toPx() / s, join = StrokeJoin.Round))
                    drawPath(p.provinces, ml.provinceLine, style = Stroke(1.3.dp.toPx() / s, join = StrokeJoin.Round))
                    val ins = m.inset
                    if (ins[2] > 0f) drawRoundRect(
                        ml.provinceLine,
                        topLeft = Offset(ins[0], ins[1]),
                        size = Size(ins[2], ins[3]),
                        cornerRadius = CornerRadius(8f),
                        style = Stroke(
                            1.dp.toPx() / s,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx() / s, 3.dp.toPx() / s)),
                        ),
                    )
                    val si = m.regions.indexOfFirst { it.id == sel }
                    if (si >= 0) drawPath(p.regions[si], ml.ink, style = Stroke(2.6.dp.toPx() / s, join = StrokeJoin.Round))
                }
                // 이름표: 칠한 곳·고른 곳은 늘, 나머지는 크게 확대했을 때만
                val showAll = z >= 2.5f
                drawIntoCanvas { c ->
                    val nc = c.nativeCanvas
                    if (isWorld) {
                        // 세계: 대륙 이름만 (그 대륙에서 다녀온 나라 수와 함께)
                        m.regions.groupBy { it.prov }.forEach { (key, rs) ->
                            val total = rs.sumOf { it.area.toDouble() }.toFloat().coerceAtLeast(1f)
                            val big = rs.filter { it.area > 400f }.ifEmpty { rs }
                            val bt = big.sumOf { it.area.toDouble() }.toFloat().coerceAtLeast(1f)
                            val cx = big.sumOf { (it.cx * it.area).toDouble() }.toFloat() / bt
                            val cy = big.sumOf { (it.cy * it.area).toDouble() }.toFloat() / bt
                            if (total <= 0f) return@forEach
                            val done = rs.map { it.id }.distinct().count { markOf(it) != null }
                            val label = (CONTINENT_NAMES[key] ?: key) + if (done > 0) " $done" else ""
                            val fs = 13.sp.toPx()
                            labelPaint.textSize = fs
                            labelPaint.typeface = Typeface.DEFAULT_BOLD
                            labelPaint.color = ml.ink.toArgb()
                            haloPaint.textSize = fs
                            haloPaint.typeface = Typeface.DEFAULT_BOLD
                            haloPaint.strokeWidth = 3.dp.toPx()
                            val x = l + cx * s
                            val y = t + cy * s + fs * 0.35f
                            nc.drawText(label, x, y, haloPaint)
                            nc.drawText(label, x, y, labelPaint)
                        }
                        return@drawIntoCanvas
                    }
                    m.regions.forEach { r ->
                        val on = markOf(r.id) != null || r.id == sel
                        if (!showAll && !on) return@forEach
                        val x = l + r.cx * s
                        val y = t + r.cy * s
                        if (x < -40 || y < -20 || x > size.width + 40 || y > size.height + 20) return@forEach
                        val fs = (if (on) (if (z >= 4f) 13 else if (z >= 1.6f) 12 else 10) else (if (z >= 4f) 11 else 10)).sp.toPx()
                        val tf = if (on) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                        labelPaint.textSize = fs
                        labelPaint.typeface = tf
                        labelPaint.color = (if (on) ml.ink else ml.muted.copy(alpha = 0.85f)).toArgb()
                        haloPaint.textSize = fs
                        haloPaint.typeface = tf
                        haloPaint.strokeWidth = 3.dp.toPx()
                        val by = y + fs * 0.35f
                        nc.drawText(r.base, x, by, haloPaint)
                        nc.drawText(r.base, x, by, labelPaint)
                    }
                }
            }
            Text(
                when (scope) {
                    "kr" -> "경계 © 통계청 2018"
                    "jp" -> "경계 © 지구지도 일본(국토지리원)"
                    else -> "경계 © Natural Earth"
                },
                fontSize = 10.sp,
                color = ml.muted,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(A.Card.copy(alpha = 0.75f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
            ) {
                ZoomButton("+", "확대", zoom < 6f, ml) { zoomTo(zoom * 1.6f) }
                ZoomButton("−", "축소", zoom > 1f, ml) { zoomTo(zoom / 1.6f) }
                ZoomButton("전체", "전체 보기", zoom > 1f, ml, small = true) {
                    zoom = 1f
                    panX = null
                    panY = null
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // 아래 안내 카드: 여행 기록에 나온 곳 / 최근에 칠한 곳
        val today = LocalDate.now()
        val suggestions = remember(map, trips, diaries, marks) {
            if (map == null || scope != "kr") emptyList() else buildList {
                val seen = HashSet<String>()
                trips.filter { !it.start.isAfter(today) }.forEach { t ->
                    map.matching(t.name).forEach { r -> if (r.id !in marks && seen.add(r.id)) add(r to t.name) }
                }
                diaries.values.filter { it.day <= today.toEpochDay() }.sortedBy { it.day }.forEach { d ->
                    d.placeList().forEach { place ->
                        map.matching(place).forEach { r -> if (r.id !in marks && seen.add(r.id)) add(r to place) }
                    }
                }
            }.take(4)
        }
        val recent = remember(map, marks) {
            if (map == null) emptyList() else marks.values.sortedByDescending { it.paintedAt }.mapNotNull { map.region(it.regionId) }.take(3)
        }
        val cardShape = RoundedCornerShape(20.dp)
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
                .shadow(3.dp, cardShape, ambientColor = Color(0x402B4ACB), spotColor = Color(0x402B4ACB))
                .clip(cardShape)
                .background(A.Card)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Text("다녀온 곳을 칠해 보세요", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = ml.ink)
            Text(
                when {
                    isWorld -> "대륙을 누르면 그 대륙의 나라 지도가 열려요. 나라를 눌러 색과 사진을 넣어요."
                    scope == "kr" -> "지역을 누르면 색과 사진을 넣는 창이 열려요. 두 손가락으로 확대, 끌어서 이동해요."
                    scope == "jp" -> "지역(도도부현)을 누르면 색과 사진을 넣는 창이 열려요. 뒤로 가기나 ‹ 를 누르면 아시아 지도로 돌아가요."
                    scope == "cont:asia" -> "나라를 누르면 색과 사진을 넣는 창이 열려요. 일본은 누르면 지역별 지도가 열려요. 작은 섬나라는 점 모양이에요."
                    else -> "나라를 누르면 색과 사진을 넣는 창이 열려요. 작은 섬나라는 점 모양이에요. 뒤로 가기나 ‹ 를 누르면 세계 지도로 돌아가요."
                },
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = ml.muted,
            )
            if (suggestions.isNotEmpty() || recent.isNotEmpty()) {
                Text(
                    if (suggestions.isNotEmpty()) "여행 기록에 나온 곳" else "최근에 칠한 곳",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ml.ink,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (suggestions.isNotEmpty()) {
                        suggestions.forEach { (r, from) ->
                            MapChip(
                                name = r.name,
                                sub = from,
                                dot = null,
                                dotPhoto = null,
                                dashed = true,
                                ml = ml,
                                look = look,
                            ) {
                                focus(r)
                                editId = r.id
                            }
                        }
                    } else {
                        recent.forEach { r ->
                            val mk = marks[r.id]
                            MapChip(
                                name = r.name,
                                sub = "",
                                dot = mk?.let { Color(it.color) },
                                dotPhoto = mk?.coverPhoto(),
                                dashed = false,
                                ml = ml,
                                look = look,
                            ) {
                                focus(r)
                                editId = r.id
                            }
                        }
                    }
                }
            }
        }
    }

    val editing = map?.region(editId)
    val pathIndex = if (map != null && editing != null) map.regions.indexOf(editing) else -1
    if (editing != null && paths != null && pathIndex >= 0) {
        RegionSheet(
            vm = vm,
            region = editing,
            path = paths.regions[pathIndex],
            old = marks[editing.id],
            trips = trips,
            diaries = diaries,
            ml = ml,
            look = look,
            onOpenTrip = { records.openTrip(it) },
            onOpenDiary = { records.openDiary(it) },
            onDismiss = { editId = null },
        )
    }
}

/** 세계·아시아 지도의 일본 (누르면 지역별 지도) */
private const val JAPAN_ID = "w:JPN"

/** 대륙 이름 */
private val CONTINENT_NAMES = mapOf(
    "asia" to "아시아", "europe" to "유럽", "africa" to "아프리카",
    "namerica" to "북아메리카", "samerica" to "남아메리카", "oceania" to "오세아니아",
)

@Composable
private fun ZoomButton(text: String, label: String, enabled: Boolean, ml: MapLook, small: Boolean = false, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .shadow(3.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(A.Card)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        Text(
            text,
            fontSize = if (small) 12.sp else 22.sp,
            fontWeight = if (small) FontWeight.ExtraBold else FontWeight.Bold,
            color = if (enabled) ml.ink else dk(Color(0xFFC5C9D6), Color(0xFF4A4F63)),
        )
    }
}

@Composable
private fun MapChip(
    name: String,
    sub: String,
    dot: Color?,
    dotPhoto: String?,
    dashed: Boolean,
    ml: MapLook,
    look: Look,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(A.Card)
            .then(
                if (dashed) {
                    Modifier.dashedBorder(ml.dashed, 18.dp.value)
                } else {
                    Modifier.border(1.dp, ml.line, RoundedCornerShape(18.dp))
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        if (dotPhoto != null) {
            val bmp = rememberPhoto(dotPhoto, 80)
            Box(Modifier.size(12.dp).clip(CircleShape).background(dk(Color(0xFFEEF0F4), Color(0xFF2A2E3E)))) {
                if (bmp != null) Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(6.dp))
        } else if (dot != null) {
            ColorDot(dot, 12.dp)
            Spacer(Modifier.width(6.dp))
        }
        Text(name, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = if (dashed) look.primary else ml.ink, maxLines = 1)
        if (sub.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Text(sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ml.muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 120.dp))
        }
    }
}

/** 점선 테두리 (둥근 모서리) */
private fun Modifier.dashedBorder(color: Color, radiusDp: Float, widthDp: Float = 1.5f): Modifier = drawBehind {
    val w = widthDp.dp.toPx()
    val r = radiusDp.dp.toPx()
    drawRoundRect(
        color,
        topLeft = Offset(w / 2, w / 2),
        size = Size(size.width - w, size.height - w),
        cornerRadius = CornerRadius(r - w / 2),
        style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
    )
}

// ───────────────────────── 지역 창 ─────────────────────────

/** 지역 창 아래 "이곳의 여행 기록" 한 줄 */
private class PlaceLink(val emoji: String, val title: String, val sub: String, val open: () -> Unit)

/** 지역을 눌렀을 때 여는 창: 색(RGB 0~255) 또는 사진, 메모, 이곳의 여행 기록 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RegionSheet(
    vm: TodoViewModel,
    region: MapRegion,
    path: Path,
    old: RegionMark?,
    trips: List<Trip>,
    diaries: Map<Long, Diary>,
    ml: MapLook,
    look: Look,
    onOpenTrip: (Long) -> Unit,
    onOpenDiary: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val recentColors by vm.settings.mapColors.collectAsStateWithLifecycle()
    val start = old?.color ?: recentColors.firstOrNull() ?: ml.palette[0]
    var red by rememberSaveable(region.id) { mutableIntStateOf((start shr 16) and 255) }
    var green by rememberSaveable(region.id) { mutableIntStateOf((start shr 8) and 255) }
    var blue by rememberSaveable(region.id) { mutableIntStateOf(start and 255) }
    var photoMode by rememberSaveable(region.id) { mutableStateOf(old?.mode == RegionMark.MODE_PHOTO) }
    val photos = remember(region.id) { mutableStateListOf<String>().apply { addAll(old?.photoList().orEmpty()) } }
    val added = remember(region.id) { mutableStateListOf<String>() }
    var cover by rememberSaveable(region.id) { mutableIntStateOf(old?.cover ?: 0) }
    var memo by rememberSaveable(region.id) { mutableStateOf(old?.memo.orEmpty()) }
    val color = rgb(red, green, blue)
    val coverIndex = cover.coerceIn(0, max(0, photos.size - 1))
    val showPhoto = photoMode && photos.isNotEmpty()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(6)) { uris ->
        uris.forEach { uri ->
            vm.importPhoto(uri) { name ->
                if (photos.isEmpty()) {
                    photoMode = true
                    cover = 0
                }
                photos.add(name)
                added.add(name)
            }
        }
    }

    fun close() {
        vm.discardPhotos(added.toList())
        onDismiss()
    }

    // 이곳의 여행 기록: 이름에 지역이 들어간 여행 + 장소에 지역이 들어간 기록
    val links: List<PlaceLink> = remember(region.id, trips, diaries) {
        val tr = trips.filter { region.matches(it.name) }
        val dl = diaries.values
            .filter { d -> d.placeList().any { region.matches(it) } && tr.none { t -> t.contains(d.day) } }
            .sortedByDescending { it.day }
        tr.map { t -> PlaceLink("🧳", t.name, t.shortRange()) { onOpenTrip(t.id) } } +
            dl.map { d ->
                val date = LocalDate.ofEpochDay(d.day)
                PlaceLink(
                    d.emoji ?: "📍",
                    d.placeList().filter { region.matches(it) }.joinToString(", "),
                    "${date.monthValue}월 ${date.dayOfMonth}일",
                ) { onOpenDiary(date) }
            }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { close() },
        sheetState = sheetState,
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = look.sheetCorner.dp, topEnd = look.sheetCorner.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            // 머리: 모양 미리보기 + 이름 + 색으로/사진으로 + 닫기
            Row(verticalAlignment = Alignment.CenterVertically) {
                val coverBmp = if (showPhoto) rememberPhoto(photos[coverIndex], 640) else null
                Canvas(
                    Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ml.sea)
                        .semantics { contentDescription = "${region.name} 모양 미리보기" },
                ) {
                    val b = region.box
                    val pad = max(b[2] - b[0], b[3] - b[1]) * 0.08f + 2f
                    val x0 = b[0] - pad
                    val y0 = b[1] - pad
                    val w = b[2] - b[0] + pad * 2
                    val h = b[3] - b[1] + pad * 2
                    val s = min(size.width * 0.78f / w, size.height * 0.78f / h)
                    val ox = (size.width - w * s) / 2 - x0 * s
                    val oy = (size.height - h * s) / 2 - y0 * s
                    withTransform({
                        translate(ox, oy)
                        scale(s, s, Offset.Zero)
                    }) {
                        fillRegion(path, b, Color(color), coverBmp)
                        drawPath(path, ml.ink, style = Stroke(1.5.dp.toPx() / s, join = StrokeJoin.Round))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(region.name, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = ml.ink)
                    Spacer(Modifier.height(4.dp))
                    val prov = if (region.city) "" else (KoreaMap.ProvinceFull[region.prov] ?: region.prov) + " · "
                    val painted = old?.let { val d = epochDate(it.paintedAt); "${d.monthValue}월 ${d.dayOfMonth}일에 칠했어요" } ?: "아직 안 칠했어요"
                    Text(prov + painted, fontSize = 13.sp, color = ml.muted)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ModePill("색으로", !photoMode, ml, look) { photoMode = false }
                        ModePill("사진으로", photoMode, ml, look) { photoMode = true }
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.Top)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ml.field)
                        .clickable { close() }
                        .semantics { contentDescription = "닫기" },
                ) {
                    Text("✕", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ml.muted)
                }
            }

            // 색 만들기: R G B 0~255
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("색 만들기", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = ml.ink, modifier = Modifier.weight(1f))
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(color))
                            .border(1.dp, dk(Color(0x1F000000), Color(0x2EFFFFFF)), RoundedCornerShape(8.dp)),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(hex(color), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ml.ink)
                }
                ColorChannelRow("R", "빨강", Color(0xFFE03131), red, Color(rgb(0, green, blue)), Color(rgb(255, green, blue)), ml.ink, ml.line) {
                    red = it
                    photoMode = false
                }
                ColorChannelRow("G", "초록", Color(0xFF2F9E44), green, Color(rgb(red, 0, blue)), Color(rgb(red, 255, blue)), ml.ink, ml.line) {
                    green = it
                    photoMode = false
                }
                ColorChannelRow("B", "파랑", Color(0xFF1971C2), blue, Color(rgb(red, green, 0)), Color(rgb(red, green, 255)), ml.ink, ml.line) {
                    blue = it
                    photoMode = false
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("최근 쓴 색", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ml.muted)
                    recentColors.ifEmpty { ml.palette }.take(8).forEach { c ->
                        val on = (c and 0xFFFFFF) == (color and 0xFFFFFF)
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable {
                                    red = (c shr 16) and 255
                                    green = (c shr 8) and 255
                                    blue = c and 255
                                    photoMode = false
                                }
                                .semantics { contentDescription = "최근 색 ${hex(c)}" }
                                .border(1.dp, ml.line, CircleShape)
                                .padding(1.dp)
                                .clip(CircleShape)
                                .background(if (on) ml.ink else A.Card)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(Color(c)),
                        )
                    }
                }
            }

            // 사진
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("사진", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = ml.ink)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            photos.isEmpty() -> "사진을 넣으면 지도 칸을 사진으로 채울 수 있어요"
                            photoMode -> "눌러서 대표 사진을 골라요"
                            else -> "'사진으로'를 고르면 지도에 사진이 채워져요"
                        },
                        fontSize = 12.sp,
                        color = ml.muted,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 6.dp, end = 6.dp),
                ) {
                    photos.forEachIndexed { i, name ->
                        val isCover = i == coverIndex && photoMode
                        Box(Modifier.size(72.dp)) {
                            val bmp = rememberPhoto(name, 200)
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(dk(Color(0xFFEEF0F4), Color(0xFF2A2E3E)))
                                    .clickable {
                                        cover = i
                                        photoMode = true
                                    }
                                    .semantics { contentDescription = if (isCover) "대표 사진" else "사진 ${i + 1}, 눌러서 대표로" },
                            ) {
                                if (bmp != null) {
                                    Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                                if (isCover) {
                                    Box(Modifier.fillMaxSize().border(3.dp, look.primary, RoundedCornerShape(12.dp)))
                                    Text(
                                        "대표",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.Black.copy(alpha = 0.55f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 6.dp, y = (-6).dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(A.Card)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(ml.ink)
                                    .clickable {
                                        photos.removeAt(i)
                                        cover = 0
                                        if (photos.isEmpty()) photoMode = false
                                    }
                                    .semantics { contentDescription = "사진 빼기" },
                            ) {
                                Text("✕", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            }
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .dashedBorder(ml.dashed, 12f)
                            .clickable {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                    ) {
                        Text("+", fontSize = 22.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = look.primary)
                        Text("사진 넣기", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = look.primary)
                    }
                }
            }

            // 메모
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ml.field)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                HintField(
                    value = memo,
                    onValueChange = { memo = it },
                    hint = "이곳에서의 기억을 한 줄 남겨요 (선택)",
                    textColor = ml.ink,
                    hintColor = ml.muted,
                    cursorColor = look.primary,
                    lines = 2,
                    fontSize = 15,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // 이곳의 여행 기록
            if (links.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("이곳의 여행 기록", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ml.muted)
                    links.take(3).forEach { link ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ml.field)
                                .clickable(onClick = link.open)
                                .padding(horizontal = 12.dp),
                        ) {
                            Text(link.emoji, fontSize = 16.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                link.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = ml.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text("${link.sub} ›", fontSize = 12.sp, color = ml.muted)
                        }
                    }
                }
            }

            // 지우기 / 칠하기·저장
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (old != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, ml.line, RoundedCornerShape(14.dp))
                            .clickable {
                                vm.deleteRegion(region.id)
                                vm.discardPhotos(added.toList())
                                onDismiss()
                            }
                            .padding(horizontal = 18.dp),
                    ) {
                        Text("지우기", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = SunRed)
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(look.primary)
                        .clickable {
                            val list = photos.toList()
                            vm.saveRegion(
                                RegionMark(
                                    regionId = region.id,
                                    color = color,
                                    mode = if (photoMode && list.isNotEmpty()) RegionMark.MODE_PHOTO else RegionMark.MODE_COLOR,
                                    photos = list.joinToString("\n"),
                                    cover = coverIndex,
                                    memo = memo.trim(),
                                    paintedAt = old?.paintedAt ?: System.currentTimeMillis(),
                                ),
                            )
                            vm.discardPhotos(added.filter { it !in list })
                            onDismiss()
                        },
                ) {
                    Text(if (old != null) "저장" else "칠하기", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            }
        }
    }
}

/** 색으로 / 사진으로 */
@Composable
private fun ModePill(text: String, on: Boolean, ml: MapLook, look: Look, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (on) look.primary else A.Card)
            .then(if (on) Modifier else Modifier.border(1.dp, ml.line, RoundedCornerShape(16.dp)))
            .clickable(onClick = onClick)
            .semantics {
                role = Role.RadioButton
                selected = on
            }
            .padding(horizontal = 14.dp),
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = if (on) Color.White else ml.ink)
    }
}

/** R / G / B 한 줄: 글자 + 색 막대 + 숫자 칸 (0~255). 지도 칸 색과 여행 색 만들기에서 함께 써요 */
@Composable
internal fun ColorChannelRow(
    key: String,
    name: String,
    keyColor: Color,
    value: Int,
    from: Color,
    to: Color,
    ink: Color,
    line: Color,
    onChange: (Int) -> Unit,
) {
    val change by rememberUpdatedState(onChange)
    var text by remember { mutableStateOf(value.toString()) }
    // 막대로 바꾸면 숫자 칸도 따라가요 (칸을 비워 둔 동안은 그대로)
    val shown = if (text.toIntOrNull() == value || (text.isEmpty() && value == 0)) text else value.toString()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(key, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = keyColor, modifier = Modifier.width(14.dp))
        Spacer(Modifier.width(10.dp))
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Brush.horizontalGradient(listOf(from, to)))
                .border(1.dp, dk(Color(0x14000000), Color(0x24FFFFFF)), RoundedCornerShape(13.dp))
                .pointerInput(Unit) {
                    val thumb = 24.dp.toPx()
                    fun at(x: Float) = (((x - thumb / 2) / (size.width - thumb)) * 255f).roundToInt().coerceIn(0, 255)
                    detectTapGestures { change(at(it.x)) }
                }
                .pointerInput(Unit) {
                    val thumb = 24.dp.toPx()
                    fun at(x: Float) = (((x - thumb / 2) / (size.width - thumb)) * 255f).roundToInt().coerceIn(0, 255)
                    detectHorizontalDragGestures(onDragStart = { change(at(it.x)) }) { c, _ ->
                        c.consume()
                        change(at(c.position.x))
                    }
                }
                .semantics {
                    contentDescription = "$name 0~255"
                    progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), 0f..255f, steps = 254)
                    setProgress { v ->
                        change(v.roundToInt().coerceIn(0, 255))
                        true
                    }
                },
        ) {
            val travel = maxWidth - 26.dp
            Box(
                Modifier
                    .offset(x = 1.dp + travel * (value / 255f))
                    .align(Alignment.CenterStart)
                    .size(24.dp)
                    .shadow(2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, Color(0x40000000), CircleShape),
            )
        }
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = shown,
            onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }.take(3)
                if (digits.isEmpty()) {
                    text = ""
                    change(0)
                } else {
                    val n = digits.toInt().coerceIn(0, 255)
                    text = n.toString()
                    change(n)
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ink, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(ink),
            modifier = Modifier
                .width(58.dp)
                .height(36.dp)
                .border(1.dp, line, RoundedCornerShape(10.dp))
                .semantics { contentDescription = "$name 값" },
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) { inner() }
            },
        )
    }
}
