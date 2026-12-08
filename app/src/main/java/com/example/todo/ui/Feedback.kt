package com.example.todo.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.BuildConfig
import com.example.todo.ui.theme.Look
import java.time.LocalDate

/** 의견을 받을 메일 주소: local.properties의 feedback.email (없으면 빈 칸 → 메일 앱에서 직접 적어요) */
val FEEDBACK_EMAIL: String = BuildConfig.FEEDBACK_EMAIL

private val KINDS = listOf("불편해요", "기능 제안", "오류 신고", "기타")

/** 설정 > 의견 보내기 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackPage(vm: TodoViewModel, look: Look, background: Color, modifier: Modifier, onBack: () -> Unit) {
    val context = LocalContext.current
    val sent by vm.settings.sentFeedback.collectAsStateWithLifecycle()
    var kind by rememberSaveable { mutableStateOf("기능 제안") }
    var text by rememberSaveable { mutableStateOf("") }
    var withInfo by rememberSaveable { mutableStateOf(true) }

    val send = {
        val subject = "[TodoAPP] 의견 · $kind (할 일 ${BuildConfig.DESIGN})"
        val body = text.trim() + if (withInfo) {
            "\n\n— 앱 ${BuildConfig.VERSION_NAME} (빌드 ${BuildConfig.VERSION_CODE}) · " +
                "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}"
        } else {
            ""
        }
        val uri = Uri.parse(
            "mailto:" + FEEDBACK_EMAIL +
                "?subject=" + Uri.encode(subject) + "&body=" + Uri.encode(body),
        )
        val intent = Intent(Intent.ACTION_SENDTO, uri)
        try {
            context.startActivity(intent)
            val d = LocalDate.now()
            vm.settings.addSentFeedback(kind, text.trim().lines().first(), "${d.monthValue}월 ${d.dayOfMonth}일")
            text = ""
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "메일 앱이 없어요", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(background)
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
            ) { Text("‹", fontSize = 30.sp, color = look.primary) }
            Spacer(Modifier.width(4.dp))
            Text("의견 보내기", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = look.text)
        }
        Spacer(Modifier.height(6.dp))
        Text("불편한 점이나 바라는 기능을 알려 주세요. 메일 앱이 열려요.", fontSize = 14.sp, color = look.sub)

        Spacer(Modifier.height(18.dp))
        Text("어떤 의견인가요?", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = look.sub)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KINDS.forEach { k ->
                val sel = k == kind
                Text(
                    k,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (sel) Color.White else look.text,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (sel) look.primary else Color.White)
                        .border(1.dp, if (sel) look.primary else look.divider, CircleShape)
                        .clickable { kind = k }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        HintField(
            value = text,
            onValueChange = { text = it },
            hint = "내용을 적어 주세요",
            textColor = look.text,
            hintColor = look.sub,
            cursorColor = look.primary,
            lines = 6,
            fontSize = 15,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(1.dp, look.divider, RoundedCornerShape(16.dp))
                .padding(16.dp),
        )
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable { withInfo = !withInfo },
        ) {
            Text("앱 버전 · 기기 정보 함께 보내기", Modifier.weight(1f), fontSize = 15.sp, color = look.text)
            Switch(
                checked = withInfo,
                onCheckedChange = { withInfo = it },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = look.primary,
                    checkedThumbColor = Color.White,
                    uncheckedTrackColor = look.divider,
                    uncheckedThumbColor = Color.White,
                    uncheckedBorderColor = Color.Transparent,
                ),
            )
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { send() },
            enabled = text.isNotBlank(),
            shape = RoundedCornerShape(look.cornerRadius.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = look.primary,
                disabledContainerColor = look.primary.copy(alpha = 0.35f),
                disabledContentColor = Color.White,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) { Text("보내기", fontSize = 16.sp, fontWeight = FontWeight.Bold) }

        if (sent.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            Text("보낸 의견 ${sent.size}", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = look.text)
            Spacer(Modifier.height(6.dp))
            sent.forEach { line ->
                val parts = line.split("\t")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp),
                ) {
                    Text(
                        parts.getOrElse(0) { "" },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = look.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(look.primary.copy(alpha = 0.1f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        parts.getOrElse(1) { "" },
                        Modifier.weight(1f),
                        fontSize = 14.sp,
                        color = look.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(parts.getOrElse(2) { "" }, fontSize = 12.sp, color = look.sub)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
