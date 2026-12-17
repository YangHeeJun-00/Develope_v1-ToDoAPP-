package com.example.todo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * 다크 모드인지. TodoTheme이 설정(시스템 따르기 / 밝게 / 어둡게)을 보고 정해요.
 * 아래 색들은 이 값을 읽는 getter라서, 바뀌면 색을 쓰는 화면이 저절로 다시 그려져요.
 */
object ThemeState {
    var dark by mutableStateOf(false)
}

private val dark: Boolean get() = ThemeState.dark

/** 밝을 때 색, 어두울 때 색 */
fun dk(light: Color, dark: Color): Color = if (ThemeState.dark) dark else light

/** 진한 색(글자·아이콘)을 다크 모드에서 조금 밝게 */
fun brightFg(color: Color): Color = if (dark) lerp(color, Color.White, 0.38f) else color

/** 연한 배경(카테고리 칩 등): 다크 모드에서는 카드 위에 진한 색을 살짝 섞은 색 */
fun softBg(fg: Color, lightBg: Color): Color = if (dark) lerp(A.Card, fg, 0.26f) else lightBg

/** 앱 색: 또렷한 카드형 (파란 헤더 + 흰 카드). 다크 모드에서는 남색 바탕 + 어두운 카드 */
object A {
    /** 강조색: 글자·아이콘·채운 버튼 */
    val Primary: Color get() = dk(Color(0xFF2B4ACB), Color(0xFF5570F0))
    /** 홈 위쪽 파란 헤더 */
    val Header: Color get() = dk(Color(0xFF2B4ACB), Color(0xFF26337F))
    val Bg: Color get() = dk(Color(0xFFF3F4FB), Color(0xFF121420))
    /** 카드·시트·메뉴 바탕 (밝을 때 흰색) */
    val Card: Color get() = dk(Color.White, Color(0xFF1C1F2C))
    val Text: Color get() = dk(Color(0xFF1B1F33), Color(0xFFE9EBF3))
    val Sub: Color get() = dk(Color(0xFF6B7080), Color(0xFFA3A8BA))
    val HeaderSub = Color(0xFFC7D0F5)
    val RingTrack: Color get() = dk(Color(0xFF4E69DA), Color(0xFF3A4AA0))
    val Yellow = Color(0xFFFFD43B)
    val Border: Color get() = dk(Color(0xFFC9CFEA), Color(0xFF3A3F57))
    val Divider: Color get() = dk(Color(0xFFE6E8F2), Color(0xFF2A2E3E))
    val LightBlue: Color get() = dk(Color(0xFFEAEEFD), Color(0xFF232B52))
    val Memo: Color get() = dk(Color(0xFF5A5F73), Color(0xFFB7BBCB))
    val MemoDone: Color get() = dk(Color(0xFF9599A8), Color(0xFF6F7487))

    /** 카테고리 색 7가지 (밝을 때): (진한 글자색, 연한 배경색) */
    private val CatLight = listOf(
        Color(0xFFC2410C) to Color(0xFFFFF1E8),
        Color(0xFF2B4ACB) to Color(0xFFEAEEFD),
        Color(0xFF237032) to Color(0xFFEBF7EE),
        Color(0xFF862E9C) to Color(0xFFF6ECFA),
        Color(0xFFA61E4D) to Color(0xFFFDEDF2),
        Color(0xFF0B7285) to Color(0xFFE6F6F8),
        Color(0xFF7A5C00) to Color(0xFFFFF6D6),
    )

    /** 카테고리 색 7가지: (진한 글자색, 연한 배경색). 다크 모드에서는 글자는 밝게, 배경은 어둡게 */
    val Cat: List<Pair<Color, Color>> get() = CatLight.map { (fg, bg) -> brightFg(fg) to softBg(fg, bg) }

    /** 분류 없음 */
    val None: Pair<Color, Color> get() = dk(Color(0xFF6B7080), Color(0xFFA3A8BA)) to dk(Color(0xFFEEEFF4), Color(0xFF2A2E3E))

    /**
     * 카테고리 색 값 → (진한 글자색, 연한 배경색).
     * 0~6 은 정해 둔 7가지 색, 음수는 색상 선택에서 고른 색 0xFFRRGGBB (1.5.3, DB 구조는 그대로).
     * 고른 색이 밝으면 글자색만 흰 바탕에서 읽힐 만큼 어둡게 하고, 배경은 그 색을 흰색 쪽으로 85% 섞어요.
     */
    fun cat(code: Int?): Pair<Color, Color> {
        if (code == null) return None
        // 1.5.10: 카테고리 색은 글자에만, 글자 뒤 바탕은 모든 카테고리가 같은 옅은 회색
        if (code < 0) {
            val rgb = code and 0xFFFFFF
            val fg = Color(catColorCode(readableOnWhite(rgb)))
            return brightFg(fg) to CatBg
        }
        val (fg, _) = CatLight[code.mod(CatLight.size)]
        return brightFg(fg) to CatBg
    }

    /** 카테고리 글자 뒤 바탕: 옅은 회색 고정 */
    val CatBg: Color get() = dk(Color(0xFFF0F1F4), Color(0xFF2A2E3E))

    /** 점·색상 칸에 보이는 카테고리 색: 고른 색은 고른 그대로, 정해 둔 색은 글자색 */
    fun catSwatch(code: Int?): Color = if (code != null && code < 0) Color(catColorCode(code)) else cat(code).first

    /** 색상 선택을 열 때 처음 보일 색 (0xRRGGBB, 밝은 화면 기준) */
    fun catRgb(code: Int): Int = if (code < 0) code and 0xFFFFFF else CatLight[code.mod(CatLight.size)].first.toArgb() and 0xFFFFFF
}

/**
 * 카테고리에 저장하는 직접 고른 색 값: 0xFFRRGGBB.
 * 불투명한 색은 맨 앞 비트가 켜져 있어 늘 음수라서 정해 둔 색 0~6 과 겹치지 않아요.
 */
fun catColorCode(rgb: Int): Int = (0xFF shl 24) or (rgb and 0xFFFFFF)

/** 두 색(0xRRGGBB)을 RGB 그대로 섞어요 (t = 0 이면 a, 1 이면 b) */
fun mixRgbInt(a: Int, b: Int, t: Float): Int {
    fun m(shift: Int): Int {
        val x = (a shr shift) and 255
        val y = (b shr shift) and 255
        return (x + (y - x) * t).roundToInt().coerceIn(0, 255)
    }
    return (m(16) shl 16) or (m(8) shl 8) or m(0)
}

/** 색(0xRRGGBB)의 상대 밝기 (WCAG) */
private fun relLum(rgb: Int): Double {
    fun ch(v: Int): Double {
        val c = v / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * ch((rgb shr 16) and 255) + 0.7152 * ch((rgb shr 8) and 255) + 0.0722 * ch(rgb and 255)
}

/** 흰 바탕과의 대비가 4.5 이상이 될 때까지 검정을 5%씩 섞어 어둡게 (미리보기와 같은 계산) */
private fun readableOnWhite(rgb: Int): Int {
    var step = 0
    var f = rgb
    while (1.05 / (relLum(f) + 0.05) < 4.5 && step < 18) {
        step++
        f = mixRgbInt(rgb, 0x000000, step * 0.05f)
    }
    return f
}

/** 삭제 버튼 글자색 */
val DangerRed: Color get() = dk(Color(0xFFB42318), Color(0xFFFF7A6E))

/** 토요일·일요일 글자색 */
val SatBlue: Color get() = dk(Color(0xFF1971C2), Color(0xFF6AAEF2))
val SunRed: Color get() = dk(Color(0xFFE03131), Color(0xFFFF7B7B))

/** 여러 화면(옵션 시트·달력·알람 등)이 같이 쓰는 겉모양 */
class Look(
    val primary: Color,
    val text: Color,
    val sub: Color,
    val divider: Color,
    /** 입력칸·보조 버튼 배경 */
    val fieldBg: Color,
    /** 달력에서 고른 날 뒤의 옅은 회색 동그라미 */
    val selectedDisk: Color,
    /** 날짜 옮기기 달력의 오늘 배경 */
    val todaySoft: Color,
    val cornerRadius: Int,
    val sheetCorner: Int,
    val cat: (Int?) -> Color,
    /** 카드·시트 바탕 */
    val card: Color,
)

val LookA: Look
    get() = Look(
        primary = A.Primary,
        text = A.Text,
        sub = A.Sub,
        divider = A.Divider,
        fieldBg = A.Bg,
        selectedDisk = dk(Color(0xFFE6E8EE), Color(0xFF2F3346)),
        todaySoft = A.LightBlue,
        cornerRadius = 14,
        sheetCorner = 24,
        cat = { A.cat(it).first },
        card = A.Card,
    )

val CurrentLook: Look get() = LookA

/** 정해 둔 카테고리 색은 7가지 (그 밖의 색은 색상 선택에서 골라 0xFFRRGGBB 로 저장) */
const val CATEGORY_COLOR_COUNT = 7

private val LightScheme = lightColorScheme(
    primary = Color(0xFF2B4ACB),
    onPrimary = Color.White,
    background = Color(0xFFF3F4FB),
    surface = Color.White,
    surfaceContainerLow = Color.White,
    onSurface = Color(0xFF1B1F33),
    onSurfaceVariant = Color(0xFF6B7080),
    outline = Color(0xFFC9CFEA),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF5570F0),
    onPrimary = Color.White,
    background = Color(0xFF121420),
    surface = Color(0xFF1C1F2C),
    surfaceContainerLowest = Color(0xFF1C1F2C),
    surfaceContainerLow = Color(0xFF1C1F2C),
    surfaceContainer = Color(0xFF1C1F2C),
    surfaceContainerHigh = Color(0xFF232736),
    surfaceContainerHighest = Color(0xFF2A2E3E),
    onSurface = Color(0xFFE9EBF3),
    onSurfaceVariant = Color(0xFFA3A8BA),
    outline = Color(0xFF3A3F57),
)

/**
 * 앱 테마. themeMode: 0 시스템 설정 따르기, 1 밝게, 2 어둡게.
 * 여기서 정한 다크 여부를 ThemeState에 넣어 두면 A.* 색이 모두 따라 바뀌어요.
 */
@Composable
fun TodoTheme(themeMode: Int = 0, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        1 -> false
        2 -> true
        else -> systemDark
    }
    if (ThemeState.dark != isDark) ThemeState.dark = isDark
    MaterialTheme(colorScheme = if (isDark) DarkScheme else LightScheme, content = content)
}
