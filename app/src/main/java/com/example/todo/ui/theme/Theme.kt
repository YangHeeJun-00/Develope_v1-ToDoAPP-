package com.example.todo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** 앱 색: 또렷한 카드형 (파란 헤더 + 흰 카드) */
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

/** 삭제 버튼 글자색 */
val DangerRed = Color(0xFFB42318)

/** 토요일·일요일 글자색 */
val SatBlue = Color(0xFF1971C2)
val SunRed = Color(0xFFE03131)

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

val CurrentLook: Look get() = LookA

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

@Composable
fun TodoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AScheme, content = content)
}
