package com.example.todo.ui

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todo.ui.theme.Look
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private fun pad(v: Int) = "%02d".format(v)

/**
 * 알람 시각 고르기: 위에 "HH : MM" (눌러서 직접 입력도 돼요), 아래에 둥근 시계.
 * 시는 24칸(01~23, 00), 분은 0~59 (5분마다 숫자). 시계를 끌어서 고르고, 시를 놓으면 분으로 넘어가요.
 */
@Composable
fun ClockPicker(
    initialMinute: Int?,
    look: Look,
    onMinuteChange: (Int) -> Unit,
) {
    val start = initialMinute ?: 9 * 60
    var hour by remember { mutableIntStateOf(start / 60) }
    var minute by remember { mutableIntStateOf(start % 60) }
    var hourMode by remember { mutableStateOf(true) }
    var hText by remember { mutableStateOf(TextFieldValue(pad(hour))) }
    var mText by remember { mutableStateOf(TextFieldValue(pad(minute))) }
    var hFocused by remember { mutableStateOf(false) }
    var mFocused by remember { mutableStateOf(false) }
    val minuteFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    fun publish() = onMinuteChange(hour * 60 + minute)

    fun setHour(h: Int) {
        hour = h
        if (!hFocused) hText = TextFieldValue(pad(h))
        publish()
    }

    fun setMinute(m: Int) {
        minute = m
        if (!mFocused) mText = TextFieldValue(pad(m))
        publish()
    }

    /** 입력 글자 정리: 숫자만, 3자 이상이면 마지막에 친 숫자만 남김 */
    fun clean(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length > 2) digits.takeLast(1) else digits
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TimeField(
                value = hText,
                active = hourMode,
                look = look,
                onFocus = { focused ->
                    hFocused = focused
                    if (focused) {
                        hourMode = true
                        hText = hText.copy(selection = TextRange(0, hText.text.length))
                    } else {
                        hText = TextFieldValue(pad(hour))
                    }
                },
                onChange = { v ->
                    val t = clean(v.text)
                    hText = TextFieldValue(t, TextRange(t.length))
                    t.toIntOrNull()?.let { n ->
                        val h = when {
                            n == 24 -> 0
                            n > 23 -> 23
                            else -> n
                        }
                        hour = h
                        publish()
                    }
                    if (t.length == 2) runCatching { minuteFocus.requestFocus() }
                },
                modifier = Modifier,
            )
            Text(" : ", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = look.sub)
            TimeField(
                value = mText,
                active = !hourMode,
                look = look,
                onFocus = { focused ->
                    mFocused = focused
                    if (focused) {
                        hourMode = false
                        mText = mText.copy(selection = TextRange(0, mText.text.length))
                    } else {
                        mText = TextFieldValue(pad(minute))
                    }
                },
                onChange = { v ->
                    val t = clean(v.text)
                    mText = TextFieldValue(t, TextRange(t.length))
                    t.toIntOrNull()?.let { n ->
                        minute = if (n > 59) 59 else n
                        publish()
                    }
                },
                modifier = Modifier.focusRequester(minuteFocus),
                onNext = {
                    focusManager.clearFocus()
                    keyboard?.hide()
                },
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            if (hourMode) "시계를 끌어서 시를 고르세요" else "시계를 끌어서 분을 고르세요",
            fontSize = 12.sp,
            color = look.sub,
        )
        Spacer(Modifier.height(10.dp))
        ClockDial(
            hourMode = hourMode,
            value = if (hourMode) hour else minute,
            look = look,
            onValue = { v -> if (hourMode) setHour(v) else setMinute(v) },
            onRelease = { if (hourMode) hourMode = false },
        )
    }
}

@Composable
private fun TimeField(
    value: TextFieldValue,
    active: Boolean,
    look: Look,
    onFocus: (Boolean) -> Unit,
    onChange: (TextFieldValue) -> Unit,
    modifier: Modifier,
    onNext: (() -> Unit)? = null,
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(
            fontSize = 40.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (active) look.primary else look.text,
            textAlign = TextAlign.Center,
        ),
        cursorBrush = SolidColor(look.primary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next),
        // 분 칸에서 "다음"을 누르면 입력을 끝내고 키보드를 내려요
        keyboardActions = if (onNext != null) KeyboardActions(onNext = { onNext() }) else KeyboardActions.Default,
        modifier = modifier
            .width(88.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) look.primary.copy(alpha = 0.10f) else look.fieldBg)
            .then(if (active) Modifier.border(2.dp, look.primary, RoundedCornerShape(16.dp)) else Modifier)
            .padding(vertical = 6.dp)
            .onFocusChanged { onFocus(it.isFocused) },
    )
}

/** 둥근 시계판: 끌거나 눌러서 값 고르기. 각도 = atan2(dx, -dy) (12시 방향이 0) */
@Composable
private fun ClockDial(
    hourMode: Boolean,
    value: Int,
    look: Look,
    onValue: (Int) -> Unit,
    onRelease: () -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val steps = if (hourMode) 24 else 60
    fun pick(pos: Offset, w: Float, h: Float) {
        val dx = pos.x - w / 2
        val dy = pos.y - h / 2
        var deg = Math.toDegrees(atan2(dx.toDouble(), -dy.toDouble()))
        if (deg < 0) deg += 360.0
        onValue((deg / (360.0 / steps)).roundToInt() % steps)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(260.dp),
    ) {
        Canvas(
            Modifier
                .size(260.dp)
                .pointerInput(hourMode) {
                    detectTapGestures(
                        onTap = {
                            pick(it, size.width.toFloat(), size.height.toFloat())
                            onRelease()
                        },
                    )
                }
                .pointerInput(hourMode) {
                    detectDragGestures(
                        onDragStart = { pick(it, size.width.toFloat(), size.height.toFloat()) },
                        onDrag = { change, _ -> pick(change.position, size.width.toFloat(), size.height.toFloat()) },
                        onDragEnd = onRelease,
                    )
                },
        ) {
            val c = Offset(size.width / 2, size.height / 2)
            val r = size.minDimension / 2
            drawCircle(look.fieldBg, radius = r, center = c)
            val labelR = r - 22.dp.toPx()
            // 바늘
            val a = 2 * PI * value / steps
            val tip = Offset(c.x + (labelR * sin(a)).toFloat(), c.y - (labelR * cos(a)).toFloat())
            drawLine(look.primary, c, tip, strokeWidth = 2.5.dp.toPx())
            drawCircle(look.primary, radius = 4.dp.toPx(), center = c)
            drawCircle(look.primary, radius = 17.dp.toPx(), center = tip)
            // 분 모드에서 5분 단위가 아닌 값은 작은 점만
            if (!hourMode && value % 5 != 0) drawCircle(Color.White, radius = 3.dp.toPx(), center = tip)
            // 숫자
            val labels = if (hourMode) (0 until 24).toList() else (0 until 60 step 5).toList()
            labels.forEach { v ->
                val ang = 2 * PI * v / steps
                val p = Offset(c.x + (labelR * sin(ang)).toFloat(), c.y - (labelR * cos(ang)).toFloat())
                val selected = v == value
                val layout = measurer.measure(
                    pad(v),
                    TextStyle(
                        fontSize = if (hourMode) 12.sp else 14.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (selected) Color.White else look.text,
                    ),
                )
                drawText(layout, topLeft = Offset(p.x - layout.size.width / 2, p.y - layout.size.height / 2))
            }
        }
    }
}
