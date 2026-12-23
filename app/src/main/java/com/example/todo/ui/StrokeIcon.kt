package com.example.todo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 24×24 기준 선 아이콘 (SVG path 글자) */
object IconPaths {
    private const val CAL = "M5 5h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM3 10h18M8 3v4M16 3v4"
    const val BELL = "M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 20.5h4"
    const val CAMERA = "M4 8h3l2-3h6l2 3h3v11H4zM12 10a3.5 3.5 0 1 0 0 7a3.5 3.5 0 1 0 0-7z"
    const val SUBS = "M4 6h2M9 6h11M8 12h2M13 12h7M8 18h2M13 18h7"
    const val POSTPONE = "M12 4a8 8 0 1 0 0 16a8 8 0 1 0 0-16zM12 8v4l3 2"
    const val AGAIN = "M5 12h14M13 6l6 6-6 6"
    const val DATE = CAL + "M9 15.5h6M13 13.5l2 2-2 2"
    const val COPY = "M9 9h10v11H9zM5 15V4h10"
    const val CATEGORY = "M3 12V4h8l10 10-8 8zM7.5 7.5h.01"
    const val STAR = "M12 3.5l2.6 5.3 5.9.9-4.3 4.1 1 5.8L12 16.9l-5.2 2.7 1-5.8-4.3-4.1 5.9-.9z"
    const val MEMO = "M7 8h10M7 12h10M7 16h6"
    const val EDIT = "M4 20h4L19 9l-4-4L4 16zM13.5 6.5l4 4"
    const val TRASH = "M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"
    const val CHECK = "M5 12.5l4.5 4.5L19 7.5"
    /** 보관함: 뚜껑 + 상자 + 손잡이 */
    const val ARCHIVE = "M3 5h18v4H3zM5 9v10h14V9M10 13h4"
    /** 맨 위로: 위쪽 막대 + 위로 꺾쇠 */
    const val TO_TOP = "M6 6h12M7 17l5-5 5 5"
    /** 맨 아래로: 아래쪽 막대 + 아래로 꺾쇠 */
    const val TO_BOTTOM = "M6 18h12M7 7l5 5 5-5"
}

@Composable
fun StrokeIcon(path: String, color: Color, size: Dp = 18.dp, strokeWidth: Float = 2.2f, modifier: Modifier = Modifier) {
    val p = remember(path) { PathParser().parsePathString(path).toPath() }
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension / 24f
        scale(s, s, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(p, color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
