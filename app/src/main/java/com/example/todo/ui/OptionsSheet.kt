package com.example.todo.ui

import androidx.compose.ui.platform.LocalView
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.todo.data.Category
import com.example.todo.data.Photos
import com.example.todo.data.Subtask
import com.example.todo.data.Todo
import com.example.todo.data.alarmText
import com.example.todo.ui.theme.DangerRed
import com.example.todo.ui.theme.Look
import kotlinx.coroutines.launch
import java.time.LocalDate
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.dk

private enum class OptPage { MAIN, ALARM, PHOTO, SUBS, MOVE, COPY, CATEGORY, MEMO }

/**
 * 할 일을 누르면 올라오는 옵션 시트.
 * 위: 알람 / 인증 사진 / 하위 할 일 (오른쪽에 지금 값), 가운데: 2열 버튼 6개, 아래: 수정하기 · 삭제하기.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoOptionsSheet(
    vm: TodoViewModel,
    todo: Todo,
    subs: List<Subtask>,
    categories: List<Category>,
    sundayFirst: Boolean,
    look: Look,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
    startPage: String? = null,
    /** 0.5.24: '보관함으로' 버튼을 보일지 (홈의 보통 할 일만. 루틴·경기·여행 준비·캘린더 일정은 빼요) */
    canArchive: Boolean = false,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var page by rememberSaveable(todo.id) { mutableStateOf(startPage?.let { OptPage.valueOf(it) } ?: OptPage.MAIN) }
    val close = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }
    val category = categories.byId(todo.categoryId)
    val catColor = look.cat(category?.colorIndex)
    val date = LocalDate.ofEpochDay(todo.date)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = look.sheetCorner.dp, topEnd = look.sheetCorner.dp),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
                .navigationBarsPadding(),
        ) {
            // 제목 + 카테고리 · 날짜
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    todo.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = look.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ColorDot(catColor, 8.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "${category?.name ?: UNCATEGORIZED} · ${date.monthValue}월 ${date.dayOfMonth}일",
                        fontSize = 13.sp,
                        color = look.sub,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            if (page != OptPage.MAIN) {
                Text(
                    "‹ 옵션으로",
                    color = look.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { page = OptPage.MAIN }
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                )
                Spacer(Modifier.height(8.dp))
            }

            when (page) {
                OptPage.MAIN -> MainPage(
                    vm, todo, subs, look,
                    go = { page = it },
                    onEdit = onEdit,
                    close = { close() },
                    canArchive = canArchive,
                )
                OptPage.ALARM -> AlarmPage(vm, todo, look) { page = OptPage.MAIN }
                OptPage.PHOTO -> PhotoPage(vm, todo, look)
                OptPage.SUBS -> SubsPage(vm, todo, subs, catColor, look)
                OptPage.MOVE -> {
                    Text("어느 날로 옮길까요?", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = look.text)
                    Spacer(Modifier.height(10.dp))
                    MovePickerCalendar(
                        current = date,
                        today = LocalDate.now(),
                        sundayFirst = sundayFirst,
                        look = look,
                        todosBetween = vm::todosBetween,
                        onPick = { d ->
                            if (d != date) vm.moveTo(todo, d)
                            close()
                        },
                    )
                }
                OptPage.COPY -> {
                    // 다른 날에 복사: 여러 날을 골라 한 번에
                    val context = LocalContext.current
                    var days by rememberSaveable(todo.id) { mutableStateOf(listOf<Long>()) }
                    val dates = days.map { LocalDate.ofEpochDay(it) }.toSet()
                    Text("어느 날에 복사할까요?", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = look.text)
                    Spacer(Modifier.height(2.dp))
                    Text("여러 날을 고를 수 있어요. 완료 표시와 인증 사진은 빼고 복사돼요.", fontSize = 12.sp, color = look.sub)
                    Spacer(Modifier.height(10.dp))
                    CopyDatesSection(
                        source = date,
                        selected = dates,
                        sundayFirst = sundayFirst,
                        look = look,
                        todosBetween = vm::todosBetween,
                        onChange = { set -> days = set.map { it.toEpochDay() }.sorted() },
                    )
                    Spacer(Modifier.height(14.dp))
                    CopyButton(
                        if (dates.isEmpty()) "복사할 날짜를 골라 주세요" else "${dates.size}일에 복사",
                        enabled = dates.isNotEmpty(),
                        look = look,
                    ) {
                        vm.copyToDates(listOf(todo), dates)
                        context.toastCopied(1, dates.size)
                        close()
                    }
                }
                OptPage.CATEGORY -> CategoryPage(categories, todo.categoryId, look) {
                    vm.setCategory(todo, it)
                    page = OptPage.MAIN
                }
                OptPage.MEMO -> MemoPage(todo, look) {
                    vm.setMemo(todo, it)
                    page = OptPage.MAIN
                }
            }
        }
    }
}

@Composable
private fun MainPage(
    vm: TodoViewModel,
    todo: Todo,
    subs: List<Subtask>,
    look: Look,
    go: (OptPage) -> Unit,
    onEdit: () -> Unit,
    close: () -> Unit,
    canArchive: Boolean = false,
) {
    val tomorrow = LocalDate.ofEpochDay(todo.date).plusDays(1)
    // 위 3줄: 알람 / 인증 사진 / 하위 할 일
    WideRow(IconPaths.BELL, OptColors.Alarm, "알람", look, onClick = { go(OptPage.ALARM) }) {
        val t = todo.alarmText()
        if (t != null) {
            Text(
                t,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = OptColors.Alarm,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(OptColors.Alarm.copy(alpha = 0.1f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        } else {
            NoneText(look)
        }
    }
    WideRow(IconPaths.CAMERA, OptColors.Photo, "인증 사진", look, onClick = { go(OptPage.PHOTO) }) {
        if (todo.photo != null) PhotoThumb(todo.photo, 36.dp) else NoneText(look)
    }
    WideRow(IconPaths.SUBS, OptColors.Subs, "하위 할 일", look, onClick = { go(OptPage.SUBS) }) {
        if (subs.isNotEmpty()) {
            Text("${subs.count { it.isDone }}/${subs.size}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = OptColors.Subs)
        } else {
            NoneText(look)
        }
    }
    Spacer(Modifier.height(8.dp))
    Box(Modifier.fillMaxWidth().height(1.dp).background(look.divider))
    Spacer(Modifier.height(8.dp))

    // 2열 버튼 (보관함으로까지 8개)
    val items = listOf(
        Triple("내일로 미루기", IconPaths.POSTPONE, OptColors.Postpone) to { vm.moveTo(todo, tomorrow); close() },
        Triple("내일도 하기", IconPaths.AGAIN, OptColors.Again) to { vm.copyTo(todo, tomorrow); close() },
        Triple("날짜 옮기기", IconPaths.DATE, OptColors.Date) to { go(OptPage.MOVE) },
        Triple("다른 날에 복사", IconPaths.COPY, OptColors.Copy) to { go(OptPage.COPY) },
        Triple("카테고리 바꾸기", IconPaths.CATEGORY, OptColors.Category) to { go(OptPage.CATEGORY) },
        Triple(if (todo.starred) "중요 표시 해제" else "중요 표시", IconPaths.STAR, OptColors.Star) to { vm.toggleStar(todo); close() },
        Triple("메모 쓰기", IconPaths.MEMO, OptColors.Memo) to { go(OptPage.MEMO) },
    ) + if (canArchive) {
        // 0.5.24: 날짜를 떼고 보관함(같은 카테고리)으로. 알람은 꺼 두고, 날짜를 다시 정하면 켜져요
        listOf(Triple("보관함으로", IconPaths.ARCHIVE, OptColors.Archive) to { vm.archive(todo); close() })
    } else {
        emptyList()
    }
    items.chunked(2).forEach { rowItems ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            rowItems.forEach { (info, action) ->
                val (label, icon, color) = info
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = action)
                        .padding(horizontal = 6.dp),
                ) {
                    IconDisk(icon, color)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        label,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = look.text,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // 버튼이 홀수 개라 마지막 줄에 하나만 남으면 반 칸만 차지하게
            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    Spacer(Modifier.height(16.dp))

    // 수정하기 · 삭제하기
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BottomButton(
            "수정하기", IconPaths.EDIT,
            fg = look.primary,
            bg = A.LightBlue,
            border = null, look = look,
            modifier = Modifier.weight(1f),
        ) { onEdit() }
        BottomButton(
            "삭제하기", IconPaths.TRASH,
            fg = DangerRed,
            bg = dk(Color(0xFFFDEDF2), Color(0xFF3B1F2B)),
            border = null, look = look,
            modifier = Modifier.weight(1f),
        ) {
            vm.deleteTodo(todo)
            close()
        }
    }
}

@Composable
private fun NoneText(look: Look) {
    Text("없음", fontSize = 14.sp, color = look.sub)
}

@Composable
private fun IconDisk(icon: String, color: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(color),
    ) { StrokeIcon(icon, Color.White, 17.dp, strokeWidth = 2.4f) }
}

@Composable
private fun WideRow(
    icon: String,
    color: Color,
    label: String,
    look: Look,
    onClick: () -> Unit,
    value: @Composable RowScope.() -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        IconDisk(icon, color)
        Spacer(Modifier.width(12.dp))
        Text(label, Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = look.text)
        value()
        Spacer(Modifier.width(8.dp))
        Text("›", fontSize = 20.sp, color = look.sub)
    }
}

@Composable
private fun BottomButton(
    text: String,
    icon: String?,
    fg: Color,
    bg: Color,
    border: Color?,
    look: Look,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(look.cornerRadius.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .background(if (enabled) bg else bg.copy(alpha = 0.4f))
            .then(if (border != null) Modifier.border(1.5.dp, border, shape) else Modifier)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        if (icon != null) {
            StrokeIcon(icon, fg, 18.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = fg)
    }
}

@Composable
private fun PrimaryBottom(text: String, look: Look, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    BottomButton(text, null, Color.White, look.primary, null, look, modifier, enabled, onClick)

@Composable
private fun SecondaryBottom(text: String, look: Look, modifier: Modifier, fg: Color? = null, onClick: () -> Unit) =
    BottomButton(text, null, fg ?: look.text, look.fieldBg, null, look, modifier, true, onClick)

/** 알람: 시계 + 알람 끄기/취소 + 알람 저장 */
@Composable
private fun AlarmPage(vm: TodoViewModel, todo: Todo, look: Look, back: () -> Unit) {
    val context = LocalContext.current
    var minute by rememberSaveable(todo.id) { mutableIntStateOf(todo.alarmMinute ?: 9 * 60) }
    var duration by rememberSaveable(todo.id) { mutableStateOf(todo.durationMinutes) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    ClockPicker(todo.alarmMinute, look) { minute = it }
    Spacer(Modifier.height(14.dp))
    // 소요 시간: 캘린더에 시작~종료로 보여요
    Text("소요 시간", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = look.sub)
    Spacer(Modifier.height(6.dp))
    DurationChips(duration, look.primary, look.text, look.fieldBg) { duration = it }
    Spacer(Modifier.height(18.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (todo.alarmMinute != null) {
            SecondaryBottom("알람 끄기", look, Modifier.weight(1f), fg = DangerRed) {
                vm.setAlarm(todo, null)
                back()
            }
        } else {
            SecondaryBottom("취소", look, Modifier.weight(1f)) { back() }
        }
        PrimaryBottom("알람 저장", look, Modifier.weight(1f)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            vm.setAlarm(todo, minute, duration)
            back()
        }
    }
}

/** 인증 사진: 사진 찍기 / 앨범에서 고르기 / 지우기 */
@Composable
private fun PhotoPage(vm: TodoViewModel, todo: Todo, look: Look) {
    val context = LocalContext.current
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = cameraUri
        if (ok && u != null) vm.setPhoto(todo, Uri.parse(u))
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setPhoto(todo, uri)
    }
    if (todo.photo != null) {
        PhotoBlock(todo.photo)
        Spacer(Modifier.height(10.dp))
        Text(
            "사진 지우기",
            color = DangerRed,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { vm.removePhoto(todo) }
                .padding(vertical = 6.dp, horizontal = 2.dp),
        )
    } else {
        Text(
            "한 일을 사진으로 남겨 보세요. 사진을 붙여도 완료 체크는 따로 해요.",
            fontSize = 14.sp,
            color = look.sub,
            lineHeight = 20.sp,
        )
    }
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BottomButton("사진 찍기", IconPaths.CAMERA, Color.White, OptColors.Photo, null, look, Modifier.weight(1f)) {
            val uri = Photos.newCameraUri(context)
            cameraUri = uri.toString()
            takePicture.launch(uri)
        }
        SecondaryBottom("앨범에서 고르기", look, Modifier.weight(1f)) {
            pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
}

/** 하위 할 일: 체크 · ✕ 목록 + 입력칸 */
@Composable
private fun SubsPage(vm: TodoViewModel, todo: Todo, subs: List<Subtask>, color: Color, look: Look) {
    val view = LocalView.current
    var text by rememberSaveable { mutableStateOf("") }
    val add = {
        if (text.isNotBlank()) {
            vm.addSubtask(todo, text)
            text = ""
        }
    }
    if (subs.isEmpty()) {
        Text("아직 하위 할 일이 없어요. 아래에 적어 보세요.", fontSize = 14.sp, color = look.sub)
        Spacer(Modifier.height(6.dp))
    }
    subs.forEach { s ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                    if (!s.isDone) view.doneHaptic()
                    vm.toggleSubtask(s)
                }
                .padding(start = 4.dp),
        ) {
            SmallCheck(s.isDone, color, 20.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                s.title,
                Modifier.weight(1f),
                fontSize = 15.sp,
                color = if (s.isDone) look.sub else look.text,
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { vm.deleteSubtask(s) },
            ) { Text("✕", color = look.sub, fontSize = 15.sp) }
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        HintField(
            value = text,
            onValueChange = { text = it },
            hint = "하위 할 일 적기",
            textColor = look.text,
            hintColor = look.sub,
            cursorColor = look.primary,
            onDone = { add() },
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(look.cornerRadius.dp))
                .background(look.fieldBg)
                .padding(horizontal = 16.dp),
        )
        Spacer(Modifier.width(8.dp))
        PrimaryBottom("추가", look, Modifier.width(76.dp), enabled = text.isNotBlank()) { add() }
    }
}

/** 카테고리 바꾸기: 고르면 바로 바뀌어요 (같은 걸 다시 누르면 분류 없음) */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryPage(categories: List<Category>, current: Long?, look: Look, onPick: (Long?) -> Unit) {
    Text("어느 카테고리로 바꿀까요?", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = look.text)
    Spacer(Modifier.height(12.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        categories.forEach { c ->
            val sel = c.id == current
            val color = look.cat(c.colorIndex)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (sel) color else A.Card)
                    .border(1.5.dp, color, CircleShape)
                    .clickable { onPick(if (sel) null else c.id) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                if (!sel) {
                    ColorDot(color, 8.dp)
                    Spacer(Modifier.width(6.dp))
                }
                Text(c.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else look.text)
            }
        }
    }
    Spacer(Modifier.height(8.dp))
}

/** 메모 쓰기 */
@Composable
private fun MemoPage(todo: Todo, look: Look, onSave: (String) -> Unit) {
    var memo by rememberSaveable(todo.id) { mutableStateOf(todo.memo) }
    HintField(
        value = memo,
        onValueChange = { memo = it },
        hint = "한 줄에 하나씩 적으면 할 일 아래에 목록처럼 보여요",
        textColor = look.text,
        hintColor = look.sub,
        cursorColor = look.primary,
        lines = 5,
        fontSize = 15,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(look.fieldBg)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    )
    Spacer(Modifier.height(14.dp))
    PrimaryBottom("메모 저장", look, Modifier.fillMaxWidth()) { onSave(memo) }
}
