package com.example.todo.ui.b

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.BuildConfig
import com.example.todo.data.Category
import com.example.todo.ui.ColorDot
import com.example.todo.ui.FeedbackPage
import com.example.todo.ui.theme.LookB
import com.example.todo.ui.ColorPicker
import com.example.todo.ui.DeleteCategoryDialog
import com.example.todo.ui.HintField
import com.example.todo.ui.RadioRow
import androidx.compose.foundation.selection.selectableGroup
import com.example.todo.ui.ReleaseNotes
import com.example.todo.ui.TodoViewModel
import com.example.todo.ui.theme.B
import com.example.todo.ui.theme.CATEGORY_COLOR_COUNT

/** 시안 B 설정: 카드 없이 구분선 있는 60dp 행 */
@Composable
fun SettingsB(vm: TodoViewModel, modifier: Modifier = Modifier) {
    // 하위 화면: "category" 카테고리 관리, "feedback" 의견 보내기
    var sub by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = sub != null) { sub = null }
    when (sub) {
        "category" -> CategoryManageB(vm, modifier, onBack = { sub = null })
        "feedback" -> FeedbackPage(vm, LookB, B.Bg, modifier, onBack = { sub = null })
        else -> SettingsMainB(vm, modifier, onManage = { sub = "category" }, onFeedback = { sub = "feedback" })
    }
}

@Composable
private fun SettingsMainB(vm: TodoViewModel, modifier: Modifier, onManage: () -> Unit, onFeedback: () -> Unit) {
    val hideCompleted by vm.settings.hideCompleted.collectAsStateWithLifecycle()
    val sundayFirst by vm.settings.weekStartsSunday.collectAsStateWithLifecycle()
    val doneBottom by vm.settings.completedToBottom.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()

    Column(
        modifier
            .fillMaxSize()
            .background(B.Bg)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text("설정", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = B.Coral)

        SectionTitle("할 일")
        RowB(onClick = onManage) {
            Text("카테고리 관리", Modifier.weight(1f), fontSize = 16.sp, color = B.Text)
            categories.take(7).forEach { c ->
                ColorDot(B.cat(c.colorIndex), 10.dp, Modifier.padding(start = 4.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text("›", fontSize = 22.sp, color = B.Sub)
        }
        DividerB()
        RowB(onClick = { vm.settings.setHideCompleted(!hideCompleted) }) {
            Text("완료한 할 일 숨기기", Modifier.weight(1f), fontSize = 16.sp, color = B.Text)
            Switch(
                checked = hideCompleted,
                onCheckedChange = vm.settings::setHideCompleted,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = B.Coral,
                    checkedThumbColor = Color.White,
                    uncheckedTrackColor = B.TileBorder,
                    uncheckedThumbColor = Color.White,
                    uncheckedBorderColor = Color.Transparent,
                ),
            )
        }
        DividerB()
        Column(Modifier.padding(top = 16.dp, bottom = 8.dp)) {
            Text("완료된 할 일 맨 밑으로 이동", fontSize = 16.sp, color = B.Text)
            Spacer(Modifier.height(4.dp))
            Column(Modifier.selectableGroup()) {
                RadioRow("사용 (완료하면 목록 맨 아래로)", doneBottom, B.Coral, B.Text) {
                    vm.settings.setCompletedToBottom(true)
                }
                RadioRow("사용 안 함 (추가한 순서 그대로)", !doneBottom, B.Coral, B.Text) {
                    vm.settings.setCompletedToBottom(false)
                }
            }
        }
        DividerB()
        RowB {
            Text("한 주의 시작", Modifier.weight(1f), fontSize = 16.sp, color = B.Text)
            WeekPill("월요일", !sundayFirst) { vm.settings.setWeekStartsSunday(false) }
            Spacer(Modifier.width(6.dp))
            WeekPill("일요일", sundayFirst) { vm.settings.setWeekStartsSunday(true) }
        }
        DividerB()

        SectionTitle("앱 정보")
        RowB(onClick = onFeedback) {
            Text("의견 보내기", Modifier.weight(1f), fontSize = 16.sp, color = B.Text)
            Text("›", fontSize = 22.sp, color = B.Sub)
        }
        DividerB()
        RowB {
            Text("버전", Modifier.weight(1f), fontSize = 16.sp, color = B.Text)
            Text(BuildConfig.VERSION_NAME, fontSize = 15.sp, color = B.Sub)
        }
        DividerB()
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(B.LightYellow)
                .padding(16.dp),
        ) {
            Text("업데이트 내역", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = B.Sub)
            ReleaseNotes.forEachIndexed { i, (version, note) ->
                Spacer(Modifier.height(12.dp))
                Text(
                    version,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (i == 0) B.Coral else B.Brown,
                )
                Text(note, fontSize = 14.sp, color = B.Text, lineHeight = 20.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** 설정 > 카테고리 관리 */
@Composable
private fun CategoryManageB(vm: TodoViewModel, modifier: Modifier, onBack: () -> Unit) {
    val categories by vm.categories.collectAsStateWithLifecycle()
    val counts by vm.categoryCounts.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf("") }
    var colorIndex by rememberSaveable { mutableStateOf(4) }
    var pendingDelete by rememberSaveable { mutableStateOf<Long?>(null) }
    val add = {
        if (name.isNotBlank()) {
            vm.addCategory(name, colorIndex)
            name = ""
            colorIndex = (colorIndex + 1) % CATEGORY_COLOR_COUNT
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(B.Bg)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
            ) { Text("‹", fontSize = 30.sp, color = B.Coral) }
            Spacer(Modifier.width(4.dp))
            Text("카테고리 관리", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = B.Coral)
        }

        SectionTitle("목록")
        if (categories.isEmpty()) {
            RowB { Text("카테고리가 없어요", color = B.Sub, fontSize = 15.sp) }
            DividerB()
        }
        categories.forEach { c ->
            val count = counts[c.id] ?: 0
            RowB {
                ColorDot(B.cat(c.colorIndex), 12.dp)
                Spacer(Modifier.width(12.dp))
                Text(c.name, Modifier.weight(1f), fontSize = 16.sp, color = B.Text)
                Text("할 일 ${count}개", fontSize = 13.sp, color = B.Sub)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { if (count > 0) pendingDelete = c.id else vm.deleteCategory(c) },
                ) { Text("✕", color = B.Sub, fontSize = 16.sp) }
            }
            DividerB()
        }

        SectionTitle("새 카테고리")
        HintField(
            value = name,
            onValueChange = { name = it },
            hint = "카테고리 이름",
            textColor = B.Text,
            hintColor = B.Sub,
            cursorColor = B.Coral,
            onDone = { add() },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(CircleShape)
                .background(B.InputBg)
                .padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(14.dp))
        ColorPicker(B.Cat, colorIndex, B.Text) { colorIndex = it }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { add() },
            enabled = name.isNotBlank(),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = B.Coral,
                disabledContainerColor = B.Coral.copy(alpha = 0.4f),
                disabledContentColor = Color.White,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) { Text("카테고리 추가", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(16.dp))
    }

    val target: Category? = categories.firstOrNull { it.id == pendingDelete }
    if (target != null) {
        DeleteCategoryDialog(
            category = target,
            count = counts[target.id] ?: 0,
            accent = B.Coral,
            onConfirm = {
                vm.deleteCategory(target)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(22.dp))
    Text(text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = B.Text)
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun RowB(onClick: (() -> Unit)? = null, content: @Composable RowScope.() -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content,
    )
}

@Composable
private fun DividerB() {
    HorizontalDivider(color = B.Divider, thickness = 1.dp)
}

@Composable
private fun WeekPill(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = if (selected) Color.White else B.Sub,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) B.Coral else Color.Transparent)
            .border(1.dp, if (selected) B.Coral else B.TileBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}
