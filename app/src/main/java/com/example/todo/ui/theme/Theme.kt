package com.example.todo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.todo.BuildConfig

/** 디자인 시안. 어떤 시안인지는 빌드할 때(designA / designB) 정해집니다. */
enum class AppDesign(val label: String) {
    A("시안 A · 또렷한 카드형"),
    B("시안 B · 따뜻한 하루 노트"),
}

val CurrentDesign: AppDesign = if (BuildConfig.DESIGN == "B") AppDesign.B else AppDesign.A
val IsDesignA: Boolean get() = CurrentDesign == AppDesign.A

/** 시안 A: 또렷한 카드형 */
object A {
    val Primary = Color(0xFF2B4ACB)
    val Bg = Color(0xFFF3F4FB)
    val Text = Color(0xFF1B1F33)
    val Sub = Color(0xFF6B7080)
    val HeaderSub = Color(0xFFC7D0F5)
    val RingTrack = Color(0xFF4E69DA)
    val Yellow = Color(0xFFFFD43B)
    val Border = Color(0xFFC9CFEA)
    val Divider = Color(0xFFE6E8F2)
    val LightBlue = Color(0xFFEAEEFD)
    val Memo = Color(0xFF5A5F73)
    val MemoDone = Color(0xFF9599A8)

    /** 카테고리 색 7가지: (진한 글자색, 연한 배경색) */
    val Cat = listOf(
        Color(0xFFC2410C) to Color(0xFFFFF1E8),
        Color(0xFF2B4ACB) to Color(0xFFEAEEFD),
        Color(0xFF237032) to Color(0xFFEBF7EE),
        Color(0xFF862E9C) to Color(0xFFF6ECFA),
        Color(0xFFA61E4D) to Color(0xFFFDEDF2),
        Color(0xFF0B7285) to Color(0xFFE6F6F8),
        Color(0xFF7A5C00) to Color(0xFFFFF6D6),
    )
    /** 분류 없음 */
    val None = Color(0xFF6B7080) to Color(0xFFEEEFF4)

    fun cat(index: Int?): Pair<Color, Color> = if (index == null) None else Cat[index.mod(Cat.size)]
}

/** 시안 B: 따뜻한 하루 노트 */
object B {
    val Bg = Color.White
    val Text = Color(0xFF22201F)
    val Coral = Color(0xFFC93A1C)
    val Sub = Color(0xFF6B6662)
    val Yellow = Color(0xFFF5B700)
    val LightYellow = Color(0xFFFFF6D6)
    val Track = Color(0xFFFBE7A1)
    val Divider = Color(0xFFF1ECE8)
    val InputBg = Color(0xFFF4F2F0)
    val TileBorder = Color(0xFFEDE8E4)
    val CheckBorder = Color(0xFFB8B0AA)
    val PillBg = Color(0xFFFFF0EB)
    val Brown = Color(0xFF6E5800)

    val Cat = listOf(
        Color(0xFFD9531E),
        Color(0xFF3B6FD8),
        Color(0xFF2F9E44),
        Color(0xFF9C4DCC),
        Color(0xFFD6336C),
        Color(0xFF1098AD),
        Color(0xFFE0A400),
    )
    /** 묶음 제목 글자용 진한 색 (Cat과 같은 순서) */
    val CatDark = listOf(
        Color(0xFFB8431A),
        Color(0xFF2F5FC4),
        Color(0xFF237A35),
        Color(0xFF8640B5),
        Color(0xFFB8265A),
        Color(0xFF0B7285),
        Color(0xFF8A6500),
    )

    /** 분류 없음 */
    val None = Color(0xFF9A938E)
    val NoneDark = Color(0xFF6B6662)

    val Memo = Color(0xFF6B6662)
    val MemoDone = Color(0xFFA39D98)

    fun cat(index: Int?): Color = if (index == null) None else Cat[index.mod(Cat.size)]
    fun catDark(index: Int?): Color = if (index == null) NoneDark else CatDark[index.mod(CatDark.size)]
}

/** 삭제 버튼 글자색 (두 시안 공통) */
val DangerRed = Color(0xFFB42318)

/** 토요일·일요일 글자색 (두 시안 공통) */
val SatBlue = Color(0xFF1971C2)
val SunRed = Color(0xFFE03131)

/** 두 시안이 같이 쓰는 화면(옵션 시트·달력·알람 등)의 겉모양 */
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
)

val LookA = Look(
    primary = A.Primary,
    text = A.Text,
    sub = A.Sub,
    divider = A.Divider,
    fieldBg = A.Bg,
    selectedDisk = Color(0xFFE6E8EE),
    todaySoft = A.LightBlue,
    cornerRadius = 14,
    sheetCorner = 24,
    cat = { A.cat(it).first },
)

val LookB = Look(
    primary = B.Coral,
    text = B.Text,
    sub = B.Sub,
    divider = B.Divider,
    fieldBg = B.InputBg,
    selectedDisk = Color(0xFFEAE6E2),
    todaySoft = B.PillBg,
    cornerRadius = 25,
    sheetCorner = 28,
    cat = { B.cat(it) },
)

val CurrentLook: Look get() = if (IsDesignA) LookA else LookB

/** 카테고리 색은 7가지 */
const val CATEGORY_COLOR_COUNT = 7

private val AScheme = lightColorScheme(
    primary = A.Primary,
    onPrimary = Color.White,
    background = A.Bg,
    surface = Color.White,
    surfaceContainerLow = Color.White,
    onSurface = A.Text,
    onSurfaceVariant = A.Sub,
    outline = A.Border,
)

private val BScheme = lightColorScheme(
    primary = B.Coral,
    onPrimary = Color.White,
    background = B.Bg,
    surface = Color.White,
    surfaceContainerLow = Color.White,
    onSurface = B.Text,
    onSurfaceVariant = B.Sub,
    outline = B.TileBorder,
)

@Composable
fun TodoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (IsDesignA) AScheme else BScheme, content = content)
}
