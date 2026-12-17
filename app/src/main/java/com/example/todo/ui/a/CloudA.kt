package com.example.todo.ui.a

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.data.Account
import com.example.todo.data.Backup
import com.example.todo.data.Cloud
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.DangerRed
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 저장 시각을 "오늘 17:30", "12월 17일 17:30"처럼 */
internal fun cloudTime(millis: Long): String {
    val t = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val time = t.format(DateTimeFormatter.ofPattern("HH:mm"))
    return when (t.toLocalDate()) {
        LocalDate.now() -> "오늘 $time"
        LocalDate.now().minusDays(1) -> "어제 $time"
        else -> t.format(DateTimeFormatter.ofPattern("M월 d일", Locale.KOREAN)) + " " + time
    }
}

/**
 * 계정 화면의 "계정에 저장" 카드: 마지막 저장 시각, 지금 저장, 계정에서 불러오기.
 */
@Composable
fun CloudCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val busy by Cloud.busy.collectAsStateWithLifecycle()
    val last by Cloud.lastSaved.collectAsStateWithLifecycle()
    val error by Cloud.error.collectAsStateWithLifecycle()
    var askLoad by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(A.Card).padding(16.dp),
    ) {
        Text("계정에 저장", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = A.Text)
        Spacer(Modifier.height(4.dp))
        Text(
            busy ?: if (last > 0) "마지막 저장: ${cloudTime(last)}" else "아직 저장하지 않았어요",
            fontSize = 14.sp,
            color = if (busy != null) A.Primary else A.Sub,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "할 일, 카테고리, 여행, 일기, 지도, 설정, 사진을 통째로 계정에 저장해요. 앱에서 나갈 때마다 바뀐 내용이 자동으로 저장되고, 다른 폰에서 같은 계정으로 로그인하면 불러올 수 있어요.",
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = A.Sub,
        )
        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, fontSize = 13.sp, lineHeight = 19.sp, color = DangerRed)
        }
        done?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, fontSize = 13.sp, color = A.Primary)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallButton("지금 저장", filled = true, enabled = busy == null, modifier = Modifier.weight(1f)) {
                done = null
                Cloud.clearError()
                scope.launch { Cloud.saveNow(context).onSuccess { done = "계정에 저장했어요." } }
            }
            SmallButton("계정에서 불러오기", filled = false, enabled = busy == null, modifier = Modifier.weight(1f)) {
                done = null
                askLoad = true
            }
        }
    }

    if (askLoad) {
        AlertDialog(
            onDismissRequest = { askLoad = false },
            title = { Text("계정 기록을 불러올까요?", color = A.Text) },
            text = { Text("지금 이 폰의 할 일과 기록은 계정에 저장된 내용으로 바뀌어요. 다 불러오면 앱이 다시 열려요.", color = A.Sub) },
            confirmButton = {
                TextButton(onClick = {
                    askLoad = false
                    Cloud.clearError()
                    scope.launch { Cloud.load(context).onSuccess { Backup.restartApp(context) } }
                }) { Text("불러오기", color = DangerRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { askLoad = false }) { Text("취소", color = A.Primary, fontWeight = FontWeight.Bold) }
            },
            containerColor = A.Card,
        )
    }
}

/**
 * 다른 폰(또는 지우기 전 이 앱)에서 계정에 저장한 기록이 있을 때 한 번 물어보는 창. 앱 어디서나 떠요.
 */
@Composable
fun CloudOfferDialog() {
    val offer by Cloud.offer.collectAsStateWithLifecycle()
    val user by Account.user.collectAsStateWithLifecycle()
    val busy by Cloud.busy.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var askOverwrite by remember { mutableStateOf(false) }
    val copy = offer ?: return
    if (user == null) return

    if (askOverwrite) {
        AlertDialog(
            onDismissRequest = { askOverwrite = false },
            title = { Text("이 폰 기록으로 덮어쓸까요?", color = A.Text) },
            text = { Text("계정에 저장된 기록(${cloudTime(copy.updatedAt)})은 사라지고, 지금 이 폰의 기록이 계정에 저장돼요.", color = A.Sub) },
            confirmButton = {
                TextButton(onClick = {
                    askOverwrite = false
                    scope.launch { Cloud.overwriteWithThisPhone(context) }
                }) { Text("덮어쓰기", color = DangerRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { askOverwrite = false }) { Text("취소", color = A.Primary, fontWeight = FontWeight.Bold) }
            },
            containerColor = A.Card,
        )
        return
    }

    AlertDialog(
        onDismissRequest = { Cloud.dismissOffer() },
        title = { Text("계정에 저장된 기록이 있어요", color = A.Text) },
        text = {
            Column {
                Text(
                    "${cloudTime(copy.updatedAt)}에 저장된 기록이에요. 이 폰으로 불러올까요?\n불러오면 지금 이 폰의 기록은 계정의 기록으로 바뀌고 앱이 다시 열려요.",
                    color = A.Sub,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "이 폰 기록으로 계정 덮어쓰기",
                    fontSize = 14.sp,
                    color = A.Sub,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { askOverwrite = true }
                        .padding(vertical = 6.dp),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = busy == null, onClick = {
                scope.launch { Cloud.load(context).onSuccess { Backup.restartApp(context) } }
            }) { Text(if (busy != null) "불러오는 중…" else "불러오기", color = A.Primary, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = { Cloud.dismissOffer() }) { Text("나중에", color = A.Sub) }
        },
        containerColor = A.Card,
    )
}

@Composable
private fun SmallButton(label: String, filled: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 46.dp)
            .clip(shape)
            .then(
                if (filled) Modifier.background(if (enabled) A.Primary else A.Border)
                else Modifier.background(A.Card).border(BorderStroke(1.dp, A.Border), shape),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
    ) {
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (filled) Color.White else if (enabled) A.Text else A.Sub,
        )
    }
}
