package com.example.todo.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.ui.platform.LocalView
import android.graphics.Bitmap
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.todo.data.Photos
import com.example.todo.data.Subtask
import com.example.todo.data.Todo
import com.example.todo.data.alarmText
import com.example.todo.data.timeText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.example.todo.ui.theme.dk

/** 할 일을 끝낸 것으로 체크할 때의 짧고 약한 진동. 폰의 터치 진동 설정을 따르고, 진동 권한은 필요 없어요. */
fun View.doneHaptic() {
    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
}

/** 옵션 아이콘 색 */
object OptColors {
    val Alarm = Color(0xFFD6336C)
    val Photo = Color(0xFF12B886)
    val Subs = Color(0xFF4C6EF5)
    val Postpone = Color(0xFFE8590C)
    val Again = Color(0xFF1C7ED6)
    val Date = Color(0xFF7048E8)
    val Copy = Color(0xFF9C36B5)
    val Category = Color(0xFF0C8599)
    val Star = Color(0xFFE67700)
    val Memo = Color(0xFF2F9E44)
    val Proof = Color(0xFF2F9E44)
    val Archive = Color(0xFF9C6644)
}

/** 카드에 붙는 알람 줄: 🔔 08:30 */
@Composable
fun AlarmLine(todo: Todo, modifier: Modifier = Modifier) {
    val t = todo.alarmText() ?: return
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.padding(top = 3.dp)) {
        StrokeIcon(IconPaths.BELL, OptColors.Alarm, 13.dp, strokeWidth = 2.6f)
        Spacer(Modifier.width(4.dp))
        Text(t, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = OptColors.Alarm)
    }
}

/** 제목 줄 오른쪽 끝의 알람 시각 ("🔔 09:00" 또는 소요 시간이 있으면 "🔔 09:00~10:00") */
@Composable
fun AlarmTag(todo: Todo, modifier: Modifier = Modifier) {
    val t = todo.timeText() ?: return
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.padding(start = 8.dp)) {
        StrokeIcon(IconPaths.BELL, OptColors.Alarm, 13.dp, strokeWidth = 2.6f)
        Spacer(Modifier.width(3.dp))
        Text(t, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = OptColors.Alarm, maxLines = 1, softWrap = false)
    }
}

/** 소요 시간 고르기 칩: 없음 / 30분 / 1시간 / 1시간 30분 / 2시간 / 3시간 */
val DURATION_CHOICES: List<Pair<String, Int?>> = listOf(
    "없음" to null, "30분" to 30, "1시간" to 60, "1시간 30분" to 90, "2시간" to 120, "3시간" to 180,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DurationChips(selected: Int?, primary: Color, text: Color, fieldBg: Color, onSelect: (Int?) -> Unit) {
    // "직접": 시간·분을 숫자로 적어 원하는 만큼 정해요 (최대 24시간)
    var custom by remember { mutableStateOf(selected != null && DURATION_CHOICES.none { it.second == selected }) }
    var hText by remember { mutableStateOf(if (custom && selected != null) "${selected / 60}" else "") }
    var mText by remember { mutableStateOf(if (custom && selected != null) "${selected % 60}" else "") }
    fun publish() {
        val total = ((hText.toIntOrNull() ?: 0) * 60 + (mText.toIntOrNull() ?: 0)).coerceAtMost(24 * 60)
        onSelect(if (total > 0) total else null)
    }
    Column {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DURATION_CHOICES.forEach { (label, v) ->
            val on = !custom && v == selected
            Text(
                label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (on) Color.White else text,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (on) primary else fieldBg)
                    .clickable {
                        custom = false
                        onSelect(v)
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
        Text(
            "직접",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (custom) Color.White else text,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (custom) primary else fieldBg)
                .clickable {
                    custom = true
                    if (selected != null) {
                        hText = "${selected / 60}"
                        mText = "${selected % 60}"
                    }
                    publish()
                }
                .padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
    if (custom) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            NumberBox(hText, primary, text, fieldBg) {
                hText = it.filter(Char::isDigit).take(2)
                publish()
            }
            Text(" 시간  ", fontSize = 14.sp, color = text)
            NumberBox(mText, primary, text, fieldBg) {
                mText = it.filter(Char::isDigit).take(3)
                publish()
            }
            Text(" 분", fontSize = 14.sp, color = text)
        }
    }
    }
}

@Composable
private fun NumberBox(value: String, primary: Color, text: Color, fieldBg: Color, onChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = text, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(primary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier
            .width(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(fieldBg)
            .border(1.5.dp, primary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp),
    )
}

/** 제목 옆 하위 할 일 개수 배지 "2/3" */
@Composable
fun SubsBadge(subs: List<Subtask>, color: Color) {
    if (subs.isEmpty()) return
    Text(
        "${subs.count { it.isDone }}/${subs.size}",
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = Modifier
            .padding(start = 6.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 7.dp, vertical = 1.dp),
    )
}

/** 할 일 아래의 하위 할 일 목록 (18dp 체크, 카테고리 색) */
@Composable
fun SubtaskList(subs: List<Subtask>, color: Color, textColor: Color, doneColor: Color, onToggle: (Subtask) -> Unit) {
    val view = LocalView.current
    Column {
        subs.forEach { s ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        if (!s.isDone) view.doneHaptic()
                        onToggle(s)
                    },
            ) {
                SmallCheck(s.isDone, color, 18.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    s.title,
                    fontSize = 14.sp,
                    color = if (s.isDone) doneColor else textColor,
                )
            }
        }
    }
}

@Composable
fun SmallCheck(done: Boolean, color: Color, size: Dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(5.dp))
            .background(if (done) color else Color.Transparent)
            .border(1.5.dp, color, RoundedCornerShape(5.dp)),
    ) {
        if (done) StrokeIcon(IconPaths.CHECK, Color.White, size - 4.dp, strokeWidth = 3f)
    }
}

@Composable
internal fun rememberPhoto(name: String, maxSide: Int): Bitmap? {
    val context = LocalContext.current
    val bmp by produceState<Bitmap?>(null, name, maxSide) { value = Photos.load(context, name, maxSide) }
    return bmp
}

/** 카드 아래 큰 인증 사진: 168dp, 모서리 12dp, 오른쪽 아래 "✓ 인증" */
@Composable
fun PhotoBlock(name: String, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val bmp = rememberPhoto(name, 900)
    Box(
        modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(dk(Color(0xFFE9EAEE), Color(0xFF2F3346)))
            .clickable { open = true },
    ) {
        if (bmp != null) {
            Image(
                bmp.asImageBitmap(),
                contentDescription = "인증 사진",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Text(
            "✓ 인증",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(OptColors.Proof)
                .padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
    if (open) PhotoViewer(name) { open = false }
}

/** 작은 사진 (옵션 시트의 오른쪽 값) */
@Composable
fun PhotoThumb(name: String, size: Dp) {
    val bmp = rememberPhoto(name, 200)
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(dk(Color(0xFFE9EAEE), Color(0xFF2F3346))),
    ) {
        if (bmp != null) {
            Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

/** 사진 크게 보기 (아무 데나 누르면 닫혀요) */
@Composable
fun PhotoViewer(name: String, onDismiss: () -> Unit) {
    val bmp = rememberPhoto(name, 1600)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            if (bmp != null) {
                Image(bmp.asImageBitmap(), "인증 사진", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            }
        }
    }
}
