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

    fun cat(index: Int?): Pair<Color, Color> {
        if (index == null) return None
        val (fg, bg) = CatLight[index.mod(CatLight.size)]
        return brightFg(fg) to softBg(fg, bg)
    }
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

/** 카테고리 색은 7가지 */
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
