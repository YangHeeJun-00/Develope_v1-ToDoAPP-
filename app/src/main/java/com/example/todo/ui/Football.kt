package com.example.todo.ui

import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.data.EplNames
import com.example.todo.data.Fixture
import com.example.todo.data.FootballApi
import com.example.todo.data.Match
import com.example.todo.data.Standing
import com.example.todo.data.Todo
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.DangerRed
import com.example.todo.ui.theme.dk
import kotlinx.coroutines.launch
import java.time.LocalDate

// ───────────────────────── 축구 기록 (0.5.19) ─────────────────────────

private val KO_DOW = listOf("월", "화", "수", "목", "금", "토", "일")

/** "12.27 (일) 00:00" */
private fun Fixture.whenText(): String {
    val t = time
    return "%02d.%02d (%s) %02d:%02d".format(t.monthValue, t.dayOfMonth, KO_DOW[t.dayOfWeek.value - 1], t.hour, t.minute)
}

/** 할 일 카드 제목 아래: "EPL 17R" 라운드 칩 */
@Composable
fun MatchRoundTag(match: Match?) {
    val m = match ?: return
    Text(
        "⚽ EPL" + (m.round?.let { " ${it}R" } ?: ""),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = A.Sub,
        modifier = Modifier
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(A.CatBg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

/** 할 일 카드에 붙는 스코어 배지 ("2–1"). 승무패 색은 쓰지 않아요 */
@Composable
fun ScoreBadge(match: Match?) {
    val text = match?.scoreText ?: return
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.ExtraBold,
        color = A.Text,
        modifier = Modifier
            .padding(start = 6.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(A.CatBg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

@Composable
private fun SheetTitle(title: String, sub: String? = null) {
    Text(title, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
    if (sub != null) {
        Spacer(Modifier.height(2.dp))
        Text(sub, fontSize = 13.sp, color = A.Sub)
    }
}

@Composable
private fun Label(text: String) {
    Spacer(Modifier.height(16.dp))
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = A.Sub)
    Spacer(Modifier.height(8.dp))
}

private val fieldModifier
    @Composable get() = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(A.Bg)
        .padding(horizontal = 16.dp, vertical = 13.dp)

@Composable
private fun MainButton(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = A.Primary,
            disabledContainerColor = A.Primary.copy(alpha = 0.35f),
            disabledContentColor = Color.White,
        ),
        modifier = modifier.fillMaxWidth().height(52.dp),
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun SmallButton(text: String, filled: Boolean = true, onClick: () -> Unit) {
    Text(
        text,
        fontSize = 13.sp,
        fontWeight = FontWeight.ExtraBold,
        color = if (filled) Color.White else A.Primary,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (filled) A.Primary else A.LightBlue)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

// ───────────────────────── 경기 추가 ─────────────────────────

/** 불러오기 결과 한 줄 */
internal fun syncText(r: TodoViewModel.SyncResult): String =
    if (r.added == 0 && r.moved == 0 && r.scored == 0) "모든 경기가 이미 들어 있어요"
    else listOfNotNull(
        r.added.takeIf { it > 0 }?.let { "새로 넣은 경기 ${it}개" },
        r.moved.takeIf { it > 0 }?.let { "시각이 바뀐 경기 ${it}개" },
        r.scored.takeIf { it > 0 }?.let { "채운 스코어 ${it}개" },
    ).joinToString(" · ")

/**
 * 홈 ☰ > EPL 경기 불러오기 (T.0.0.3): 응원팀 이번 시즌 경기를 지난 경기까지 모두 할 일로 넣어요.
 * 열면 바로 한 번 맞추고, 다가오는 경기 몇 개를 보여 줘요.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchAddSheet(vm: TodoViewModel, onDismiss: () -> Unit) {
    val key by vm.football.apiKey.collectAsStateWithLifecycle()
    val teamId by vm.football.teamId.collectAsStateWithLifecycle()
    val teamName by vm.football.teamName.collectAsStateWithLifecycle()
    val matches by vm.matches.collectAsStateWithLifecycle()
    var settingsOpen by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    val sync = {
        busy = true
        status = null
        vm.syncTeam { r, err ->
            busy = false
            status = err ?: r?.let(::syncText)
        }
    }
    LaunchedEffect(key, teamId) { if (key.isNotBlank() && teamId != null) sync() }
    val now = System.currentTimeMillis()
    val mine = matches.filter { teamId != null && (it.homeId == teamId || it.awayId == teamId) && it.season == currentSeason() }
    val upcoming = mine.filter { it.kickoff > now - 2 * 60 * 60 * 1000L }.sortedBy { it.kickoff }.take(5)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            Modifier
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SheetTitle(
                        "EPL 경기 불러오기",
                        if (teamId != null) "${EplNames.emoji(teamId)} $teamName · ${seasonLabel(currentSeason())} ${mine.size}경기" else "응원팀을 먼저 골라 주세요",
                    )
                }
                SmallButton("설정", filled = false) { settingsOpen = true }
            }
            Spacer(Modifier.height(14.dp))
            if (key.isBlank() || teamId == null) {
                Text(
                    "football-data.org에서 받은 무료 API 키와 응원팀을 설정하면, 그 팀의 이번 시즌 EPL 경기가 지난 경기까지 모두 할 일로 들어와요.",
                    fontSize = 14.sp,
                    color = A.Sub,
                )
                Spacer(Modifier.height(14.dp))
                MainButton("API 키와 응원팀 설정") { settingsOpen = true }
            } else {
                Text(
                    "응원팀의 이번 시즌 경기가 모두 '⚽ 해외축구' 할 일로 들어가 있어요. 끝난 경기는 스코어와 함께 끝낸 할 일로, 남은 경기는 킥오프 시각에 알림이 와요. 앱을 열 때마다 바뀐 시각과 스코어를 맞춰요.",
                    fontSize = 13.sp,
                    color = A.Sub,
                )
                Spacer(Modifier.height(12.dp))
                MainButton(if (busy) "불러오는 중…" else "지금 다시 불러오기", enabled = !busy) { sync() }
                status?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = A.Primary)
                }
                if (upcoming.isNotEmpty()) {
                    Label("다가오는 경기")
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(A.LightBlue)
                            .padding(horizontal = 14.dp),
                    ) {
                        upcoming.forEachIndexed { i, m ->
                            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(A.Card.copy(alpha = 0.7f)))
                            val t = java.time.Instant.ofEpochMilli(m.kickoff).atZone(java.time.ZoneId.systemDefault())
                            Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                                Text(
                                    "%02d.%02d (%s) %02d:%02d".format(t.monthValue, t.dayOfMonth, KO_DOW[t.dayOfWeek.value - 1], t.hour, t.minute),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = A.Text,
                                )
                                Text(
                                    (m.round?.let { "${it}R · " } ?: "") + "${m.home} vs ${m.away}",
                                    fontSize = 13.sp,
                                    color = A.Sub,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (settingsOpen) FootballSettingsSheet(vm) { settingsOpen = false }
}

// ───────────────────────── 설정 (API 키, 응원팀) ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FootballSettingsSheet(vm: TodoViewModel, onDismiss: () -> Unit) {
    val savedKey by vm.football.apiKey.collectAsStateWithLifecycle()
    val teamId by vm.football.teamId.collectAsStateWithLifecycle()
    var key by rememberSaveable { mutableStateOf(savedKey) }
    var teams by remember { mutableStateOf<List<Pair<Long, String>>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var picked by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    var checkResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    val countInStats by vm.football.countInStats.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    // T.0.0.11: 키가 맞는지만 확인 (저장은 하지 않아요). 팀 목록을 한 번 불러 보는 걸로 확인해요
    val check = {
        checking = true
        checkResult = null
        scope.launch {
            checkResult = runCatching { FootballApi.teams(key.trim()) }.fold(
                onSuccess = { true to "연결됐어요. EPL ${it.size}개 팀을 받을 수 있어요." },
                onFailure = { e ->
                    false to when (e) {
                        is java.io.IOException ->
                            "인터넷에 연결되지 않았어요. 연결을 확인하고 다시 해 주세요"
                        else -> e.message ?: "연결하지 못했어요"
                    }
                },
            )
            checking = false
        }
        Unit
    }
    val load = {
        vm.football.setApiKey(key)
        loading = true
        error = null
        scope.launch {
            runCatching { FootballApi.teams(key.trim()) }
                .onSuccess { teams = it }
                .onFailure { error = it.message ?: "불러오지 못했어요" }
            loading = false
        }
        Unit
    }
    LaunchedEffect(Unit) { if (savedKey.isNotBlank()) load() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            Modifier
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            SheetTitle("축구 설정", "EPL 경기 일정과 스코어를 football-data.org에서 불러와요")
            Label("API 키")
            HintField(
                value = key,
                onValueChange = { key = it },
                hint = "football-data.org에서 받은 무료 키",
                textColor = A.Text,
                hintColor = A.Sub,
                cursorColor = A.Primary,
                fontSize = 14,
                onDone = { load() },
                modifier = fieldModifier,
            )
            Spacer(Modifier.height(6.dp))
            Text("키는 이 폰에만 저장되고 백업·계정·구글 드라이브 자동 백업에는 올라가지 않아요.", fontSize = 12.sp, color = A.Sub)
            Spacer(Modifier.height(10.dp))
            // T.0.0.11: 키 받는 곳 안내 + 연결 확인
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                SmallChip("무료 키 받기 ↗", Modifier.weight(1f)) { runCatching { uri.openUri(KEY_SIGNUP_URL) } }
                SmallChip(if (checking) "확인 중…" else "연결 확인", Modifier.weight(1f), enabled = key.isNotBlank() && !checking) { check() }
            }
            checkResult?.let { (ok, msg) ->
                Spacer(Modifier.height(6.dp))
                Text(msg, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (ok) A.Primary else DangerRed)
            }
            Spacer(Modifier.height(6.dp))
            Text("football-data.org에 이메일로 가입하면 키가 메일로 와요. 받은 키를 위 칸에 붙여 넣어 주세요.", fontSize = 12.sp, color = A.Sub)
            Spacer(Modifier.height(12.dp))
            MainButton(if (loading) "불러오는 중…" else "저장하고 팀 불러오기", enabled = key.isNotBlank() && !loading) { load() }
            error?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, fontSize = 13.sp, color = A.Sub)
            }
            val list = teams
            if (list != null) {
                Label("응원팀")
                Text("팀을 고르면 그 팀의 이번 시즌 EPL 경기가 지난 경기까지 모두 할 일로 들어와요.", fontSize = 12.sp, color = A.Sub)
                picked?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = A.Primary)
                }
                Spacer(Modifier.height(8.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(A.Bg)) {
                    list.forEachIndexed { i, (id, name) ->
                        if (i > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(A.Divider))
                        val on = id == teamId
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    vm.football.setTeam(id, name)
                                    picked = "$name 경기를 불러오는 중…"
                                    vm.syncTeam { r, err -> picked = err ?: r?.let { "$name · " + syncText(it) } }
                                }
                                .padding(horizontal = 14.dp),
                        ) {
                            Text(EplNames.emoji(id), fontSize = 16.sp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                name,
                                fontSize = 15.sp,
                                fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (on) A.Primary else A.Text,
                                modifier = Modifier.weight(1f),
                            )
                            if (on) Text("✓", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = A.Primary)
                        }
                    }
                }
            }
            // T.0.0.11: 경기 할 일을 달성률·연속 달성·리마인더에 셀지 (기본: 안 셈)
            Label("통계")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(A.Bg).padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text("통계에 포함", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = A.Text)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (countInStats) "경기도 달성률·연속 달성·리마인더에 세요."
                        else "경기는 목록과 달력에만 보이고, 달성률·연속 달성·리마인더에는 세지 않아요.",
                        fontSize = 12.sp,
                        color = A.Sub,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = countInStats,
                    onCheckedChange = vm.football::setCountInStats,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = A.Primary,
                        checkedThumbColor = Color.White,
                        uncheckedTrackColor = A.Divider,
                        uncheckedThumbColor = Color.White,
                        uncheckedBorderColor = Color.Transparent,
                    ),
                )
            }
        }
    }
}

/** football-data.org 무료 키 받는 곳 */
private const val KEY_SIGNUP_URL = "https://www.football-data.org/client/register"

/** 축구 설정의 작은 버튼 (키 받기, 연결 확인) */
@Composable
private fun SmallChip(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(A.LightBlue)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = if (enabled) A.Primary else A.Sub, maxLines = 1)
    }
}

// ───────────────────────── 결과 기록 ─────────────────────────

@Composable
private fun ScoreStepper(team: String, emoji: String, value: Int?, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(emoji, fontSize = 26.sp)
        Text(team, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = A.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton("−", "$team 1점 빼기") { onChange(((value ?: 0) - 1).coerceAtLeast(0)) }
            Text(
                value?.toString() ?: "–",
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                color = A.Text,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(48.dp),
            )
            StepButton("+", "$team 1점 더하기") { onChange((value ?: 0) + 1) }
        }
    }
}

@Composable
private fun StepButton(text: String, spoken: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(A.LightBlue)
            .clickable(onClick = onClick)
            .semantics { contentDescription = spoken },
    ) { Text(text, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = A.Primary) }
}

/**
 * 경기 결과: 스코어(자동으로 채워졌으면 그대로), 득점자(줄마다 한 명), 한줄평.
 * 홈에서 경기 할 일을 체크하거나, 축구 기록에서 경기를 누르면 열려요. 저장하면 할 일도 끝낸 것으로 바뀌어요.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchResultSheet(vm: TodoViewModel, match: Match, todo: Todo?, onDismiss: () -> Unit) {
    val view = LocalView.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var home by rememberSaveable(match.id) { mutableStateOf(match.homeScore) }
    var away by rememberSaveable(match.id) { mutableStateOf(match.awayScore) }
    var summary by rememberSaveable(match.id) { mutableStateOf(match.summary) }
    val close = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }
    val t = java.time.Instant.ofEpochMilli(match.kickoff).atZone(java.time.ZoneId.systemDefault())
    val sub = (match.round?.let { "EPL ${it}R · " } ?: "") + "%d월 %d일 %02d:%02d".format(t.monthValue, t.dayOfMonth, t.hour, t.minute)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = A.Card,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            Modifier
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { SheetTitle("경기 결과", sub) }
                if (match.hasScore && match.apiId != null) {
                    Text(
                        "스코어 자동 입력됨",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = A.Primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(A.LightBlue)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ScoreStepper(match.home, EplNames.emoji(match.homeId), home, { home = it; if (away == null) away = 0 }, Modifier.weight(1f))
                Text(":", fontSize = 24.sp, fontWeight = FontWeight.Black, color = A.Sub, modifier = Modifier.padding(top = 40.dp))
                ScoreStepper(match.away, EplNames.emoji(match.awayId), away, { away = it; if (home == null) home = 0 }, Modifier.weight(1f))
            }
            if (!match.hasScore && match.apiId != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "경기가 끝나고 조금 지나면 스코어가 자동으로 채워져요. 지금 직접 넣어도 돼요.",
                    fontSize = 12.sp,
                    color = A.Sub,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Label("경기 요약")
            HintField(
                value = summary,
                onValueChange = { summary = it },
                hint = "득점자, 명장면, 한줄평을 자유롭게 (예: 손흥민 23')",
                textColor = A.Text,
                hintColor = A.Sub,
                cursorColor = A.Primary,
                lines = 6,
                fontSize = 15,
                modifier = fieldModifier,
            )
            Spacer(Modifier.height(20.dp))
            MainButton("결과 저장") {
                if (todo != null && !todo.isDone) view.doneHaptic()
                vm.saveMatchResult(match, home, away, "", summary, todo, done = true)
                close()
            }
        }
    }
}

// ───────────────────────── 시즌 계산 ─────────────────────────

/** 응원팀 한 시즌 요약 */
class SeasonSummary(val season: Int, val games: List<Match>, val played: Int, val goalsFor: Int, val goalsAgainst: Int)

/** 득점자 줄에서 이름만: "손흥민 23'" → "손흥민", "케인 45+2' (PK)" → "케인" */
internal fun scorerName(line: String): String =
    line.replace(Regex("""\(.*?\)"""), "")
        .replace(Regex("""\d+(\+\d+)?\s*['’분]?"""), "")
        .replace(",", " ")
        .trim()
        .ifEmpty { line.trim() }

internal fun seasonSummary(matches: List<Match>, teamId: Long?, season: Int): SeasonSummary {
    val games = matches.filter { it.season == season && (teamId == null || it.homeId == teamId || it.awayId == teamId) }
    var gf = 0
    var ga = 0
    if (teamId != null) games.forEach { m -> m.goalsFor(teamId)?.let { (f, a) -> gf += f; ga += a } }
    return SeasonSummary(season, games, games.count { it.hasScore }, gf, ga)
}

internal fun currentSeason(today: LocalDate = LocalDate.now()): Int = if (today.monthValue >= 8) today.year else today.year - 1

private fun seasonLabel(s: Int) = "%02d/%02d 시즌".format(s % 100, (s + 1) % 100)

// ───────────────────────── 내 정보: 축구 기록 카드 ─────────────────────────

/** 내 정보의 "축구 기록" 카드: 이번 시즌 득점·실점, 기록한 경기 수. 누르면 축구 기록 화면 */
@Composable
fun FootballPreview(vm: TodoViewModel, onOpen: () -> Unit) {
    val matches by vm.matches.collectAsStateWithLifecycle()
    val teamId by vm.football.teamId.collectAsStateWithLifecycle()
    val teamName by vm.football.teamName.collectAsStateWithLifecycle()
    val sum = seasonSummary(matches, teamId, currentSeason())
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("⚽ 축구 기록", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = A.Text, modifier = Modifier.weight(1f))
            Text("›", fontSize = 20.sp, color = A.Sub)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            if (teamId == null) "응원팀을 정하고 EPL 경기를 기록해 보세요" else "${EplNames.emoji(teamId)} $teamName · ${seasonLabel(sum.season)}",
            fontSize = 13.sp,
            color = A.Sub,
        )
        if (teamId != null) {
            Spacer(Modifier.height(12.dp))
            Row {
                MiniStat("기록한 경기", "${sum.played}", Modifier.weight(1f))
                MiniStat("득점 · 실점", "${sum.goalsFor} · ${sum.goalsAgainst}", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Black, color = A.Text)
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = A.Sub)
    }
}

// ───────────────────────── 축구 기록 화면 ─────────────────────────

/** 내 정보 > 축구 기록: 응원팀 시즌 요약(득점·실점, 기록한 경기) + 경기 목록 */
@Composable
fun FootballScreen(vm: TodoViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val matches by vm.matches.collectAsStateWithLifecycle()
    val teamId by vm.football.teamId.collectAsStateWithLifecycle()
    val teamName by vm.football.teamName.collectAsStateWithLifecycle()
    val todosFlow = remember { vm.todosIn(LocalDate.now().minusYears(2), LocalDate.now().plusYears(1)) }
    val todos by todosFlow.collectAsStateWithLifecycle(emptyList())
    var season by rememberSaveable { mutableIntStateOf(currentSeason()) }
    var settingsOpen by remember { mutableStateOf(false) }
    var addOpen by remember { mutableStateOf(false) }
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    var leagueOpen by rememberSaveable { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = leagueOpen) { leagueOpen = false }
    var tableOpen by rememberSaveable { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = tableOpen) { tableOpen = false }
    if (leagueOpen) {
        LeagueScreen(vm, onBack = { leagueOpen = false }, modifier = modifier)
        return
    }
    if (tableOpen) {
        StandingsScreen(vm, onBack = { tableOpen = false }, modifier = modifier)
        return
    }
    LaunchedEffect(Unit) {
        vm.syncTeam { _, err -> if (err != null) note = err }
        vm.refreshScores { if (it != null) note = it }
    }
    val sum = seasonSummary(matches, teamId, season)
    val seasons = (matches.map { it.season } + currentSeason()).distinct().sortedDescending()

    Column(
        modifier
            .fillMaxSize()
            .background(A.Bg)
            .statusBarsPadding(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 8.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onBack),
            ) { Text("‹", fontSize = 28.sp, color = A.Text) }
            Text("내 정보", fontSize = 15.sp, color = A.Sub, modifier = Modifier.weight(1f))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(44.dp).clip(CircleShape).clickable { settingsOpen = true },
            ) { Icon(AppIcons.Settings, contentDescription = "축구 설정", tint = A.Text, modifier = Modifier.size(24.dp)) }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text("축구 기록", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
            Spacer(Modifier.height(12.dp))
            // 시즌 칩
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                seasons.take(4).forEach { s ->
                    val on = s == season
                    Text(
                        seasonLabel(s),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (on) Color.White else A.Sub,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (on) A.Primary else A.Card)
                            .clickable { season = s }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Card {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        if (teamId == null) "응원팀을 정하면 득점·실점을 세어 줘요" else "${EplNames.emoji(teamId)} $teamName",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (teamId == null) A.Sub else A.Text,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row {
                        MiniStat("기록한 경기", "${sum.played}", Modifier.weight(1f))
                        MiniStat("득점", "${sum.goalsFor}", Modifier.weight(1f))
                        MiniStat("실점", "${sum.goalsAgainst}", Modifier.weight(1f))
                    }
                }
            }
            note?.let {
                Spacer(Modifier.height(8.dp))
                Text("스코어를 불러오지 못했어요: $it", fontSize = 12.sp, color = A.Sub)
            }
            Spacer(Modifier.height(12.dp))
            // EPL 일정: 리그 전체를 라운드별로 (할 일로는 안 넣어요)
            Card {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { leagueOpen = true }
                        .heightIn(min = 60.dp)
                        .padding(horizontal = 16.dp),
                ) {
                    Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                        Text("📅 EPL 일정", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
                        Text("리그 전체 경기와 결과를 라운드별로 봐요", fontSize = 12.sp, color = A.Sub)
                    }
                    Text("›", fontSize = 20.sp, color = A.Sub)
                }
                Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(A.Divider))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { tableOpen = true }
                        .heightIn(min = 60.dp)
                        .padding(horizontal = 16.dp),
                ) {
                    Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                        Text("🏆 EPL 순위표", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
                        Text("지금 순위와 승점을 봐요", fontSize = 12.sp, color = A.Sub)
                    }
                    Text("›", fontSize = 20.sp, color = A.Sub)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("경기 기록", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = A.Text, modifier = Modifier.weight(1f))
                SmallButton("불러오기") { addOpen = true }
            }
            Spacer(Modifier.height(8.dp))
            Card {
                if (sum.games.isEmpty()) {
                    Text(
                        "아직 경기가 없어요. 오른쪽 위 톱니바퀴에서 API 키와 응원팀을 정하면 이번 시즌 경기가 모두 들어와요.",
                        fontSize = 14.sp,
                        color = A.Sub,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                // 1R가 맨 위, 아래로 라운드 순서대로 쌓여요
                sum.games.sortedWith(compareBy<Match>({ it.round ?: Int.MAX_VALUE }, { it.kickoff })).forEachIndexed { i, m ->
                    if (i > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(A.Divider))
                    MatchRow(m, teamId) { openId = m.id }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (settingsOpen) FootballSettingsSheet(vm) { settingsOpen = false }
    if (addOpen) MatchAddSheet(vm) { addOpen = false }
    matches.firstOrNull { it.id == openId }?.let { m ->
        MatchResultSheet(vm, m, todos.firstOrNull { it.id == m.todoId }) { openId = null }
    }
}

/** 응원팀 결과 색: 이기면 초록, 지면 빨강, 비기면 기본 (글자색, 바탕색) */
@Composable
private fun resultColors(m: Match, teamId: Long?): Pair<Color, Color> {
    val gf = teamId?.let { m.goalsFor(it) } ?: return A.Text to A.CatBg
    return when {
        gf.first > gf.second -> dk(Color(0xFF237032), Color(0xFF6FD383)) to dk(Color(0xFFEBF7EE), Color(0xFF1D3324))
        gf.first < gf.second -> DangerRed to dk(Color(0xFFFDEDEC), Color(0xFF3A2020))
        else -> A.Text to A.CatBg
    }
}

/** 경기 기록 한 줄: "1R  맨유 vs 첼시  2–1" (홈 팀이 앞, 응원팀 결과에 따라 스코어 색) */
@Composable
private fun MatchRow(m: Match, teamId: Long?, onClick: () -> Unit) {
    val d = m.date
    val (fg, bg) = if (m.hasScore) resultColors(m, teamId) else A.Sub to A.CatBg
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            m.round?.let { "${it}R" } ?: "%02d.%02d".format(d.monthValue, d.dayOfMonth),
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = A.Sub,
            modifier = Modifier.width(44.dp),
        )
        Column(Modifier.weight(1f)) {
            Text("${m.home} vs ${m.away}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = A.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (m.summary.isNotBlank()) {
                Text(m.summary.lines().first { it.isNotBlank() }, fontSize = 12.sp, color = A.Sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(
            m.scoreText ?: "예정",
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = fg,
            modifier = Modifier
                .clip(RoundedCornerShape(7.dp))
                .background(bg)
                .padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(A.Card),
    ) { content() }
}

// ───────────────────────── EPL 일정 (T.0.0.4) ─────────────────────────

/** 지금 볼 라운드: 아직 안 끝난 경기가 있는 가장 앞 라운드 (다 끝났으면 마지막) */
private fun currentRound(list: List<Fixture>): Int =
    list.filter { !it.finished }.mapNotNull { it.round }.minOrNull() ?: list.mapNotNull { it.round }.maxOrNull() ?: 1

/**
 * 축구 기록 > EPL 일정: 리그 전체 경기를 라운드별로 (‹ › 로 넘겨요). 할 일로는 넣지 않아요.
 * 응원팀 경기는 파랗게, 경기를 꾹 누르면 그 경기만 할 일로 넣어요.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun LeagueScreen(vm: TodoViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val league by vm.league.collectAsStateWithLifecycle()
    val teamId by vm.football.teamId.collectAsStateWithLifecycle()
    val matches by vm.matches.collectAsStateWithLifecycle()
    var error by remember { mutableStateOf<String?>(null) }
    var round by rememberSaveable { mutableStateOf<Int?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { vm.loadLeague { error = it } }
    val list = league.orEmpty()
    LaunchedEffect(league) { if (round == null && list.isNotEmpty()) round = currentRound(list) }
    val maxRound = list.mapNotNull { it.round }.maxOrNull() ?: 38
    val r = round ?: 1
    val games = list.filter { it.round == r }
    val added = matches.mapNotNull { it.apiId }.toSet()

    Column(modifier.fillMaxSize().background(A.Bg).statusBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onBack),
            ) { Text("‹", fontSize = 28.sp, color = A.Text) }
            Text("축구 기록", fontSize = 15.sp, color = A.Sub, modifier = Modifier.weight(1f))
            SmallButton("새로고침", filled = false) {
                error = null
                vm.loadLeague(force = true) { error = it }
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text("EPL 일정", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = A.Text)
            Spacer(Modifier.height(12.dp))
            when {
                error != null && league == null -> Text(error ?: "", fontSize = 14.sp, color = A.Sub)
                league == null -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = A.Primary, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                }
                else -> {
                    // 라운드 넘기기
                    val first = games.minOfOrNull { it.kickoff }
                    val last = games.maxOfOrNull { it.kickoff }
                    fun md(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).let { "%d.%02d".format(it.monthValue, it.dayOfMonth) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(A.Card).padding(8.dp),
                    ) {
                        StepButton("‹", "이전 라운드") { round = (r - 1).coerceAtLeast(1) }
                        Text(
                            "${r}R" + (if (first != null && last != null) " · ${md(first)}" + (if (md(first) != md(last)) " ~ ${md(last)}" else "") else ""),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = A.Text,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                        StepButton("›", "다음 라운드") { round = (r + 1).coerceAtMost(maxRound) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Card {
                        var lastDay: LocalDate? = null
                        games.forEach { f ->
                            val day = f.time.toLocalDate()
                            if (day != lastDay) {
                                Text(
                                    "${day.monthValue}월 ${day.dayOfMonth}일 (${KO_DOW[day.dayOfWeek.value - 1]})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = A.Sub,
                                    modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 2.dp),
                                )
                                lastDay = day
                            }
                            LeagueRow(
                                f = f,
                                mine = teamId != null && (f.homeId == teamId || f.awayId == teamId),
                                added = f.apiId in added,
                                onLongPress = {
                                    if (f.apiId in added) {
                                        toast = "이미 할 일에 있는 경기예요"
                                    } else {
                                        vm.addMatch(f)
                                        toast = "${f.home} vs ${f.away} 경기를 할 일로 넣었어요"
                                    }
                                },
                            )
                        }
                        if (games.isEmpty()) Text("이 라운드 경기가 없어요.", fontSize = 14.sp, color = A.Sub, modifier = Modifier.padding(16.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        toast ?: "응원팀 경기는 파랗게 보여요. 경기를 꾹 누르면 그 경기만 할 일로 넣어요. ✓는 이미 할 일에 있는 경기예요.",
                        fontSize = 12.sp,
                        fontWeight = if (toast != null) FontWeight.Bold else FontWeight.Normal,
                        color = if (toast != null) A.Primary else A.Sub,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    error?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, fontSize = 12.sp, color = A.Sub, modifier = Modifier.padding(horizontal = 4.dp))
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun LeagueRow(f: Fixture, mine: Boolean, added: Boolean, onLongPress: () -> Unit) {
    val t = f.time
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (mine) A.LightBlue else Color.Transparent)
            .combinedClickable(onClick = {}, onLongClick = onLongPress)
            .heightIn(min = 44.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Text(
            when {
                f.finished -> "종료"
                f.timeTbd -> "미정"
                else -> "%02d:%02d".format(t.hour, t.minute)
            },
            fontSize = 11.sp,
            color = A.Sub,
            modifier = Modifier.width(36.dp),
        )
        Text(f.home, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = A.Text, textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(
            if (f.homeScore != null && f.awayScore != null && f.finished) "${f.homeScore}–${f.awayScore}" else "vs",
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            color = if (f.finished) A.Text else A.Sub,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 6.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(A.CatBg)
                .width(44.dp)
                .padding(vertical = 2.dp),
        )
        Text(f.away, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = A.Text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(if (added) "✓" else "", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = A.Primary, modifier = Modifier.width(14.dp))
    }
}

// ───────────────────────── EPL 순위표 (T.0.0.8) ─────────────────────────

/**
 * 축구 기록 > EPL 순위표: 순위, 팀, 경기, 승, 무, 패, 득실, 승점.
 * 응원팀 줄은 파랗게, 왼쪽 띠는 1~4위(챔스권) 파랑, 18~20위(강등권) 빨강.
 */
@Composable
fun StandingsScreen(vm: TodoViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val table by vm.standings.collectAsStateWithLifecycle()
    val teamId by vm.football.teamId.collectAsStateWithLifecycle()
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { vm.loadStandings { error = it } }

    Column(modifier.fillMaxSize().background(A.Bg).statusBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onBack),
            ) { Text("‹", fontSize = 28.sp, color = A.Text) }
            Text("축구 기록", fontSize = 15.sp, color = A.Sub, modifier = Modifier.weight(1f))
            SmallButton("새로고침", filled = false) {
                error = null
                vm.loadStandings(force = true) { error = it }
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text("EPL 순위표", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = A.Text, modifier = Modifier.padding(start = 4.dp))
            Text(seasonLabel(currentSeason()), fontSize = 13.sp, color = A.Sub, modifier = Modifier.padding(start = 4.dp))
            Spacer(Modifier.height(12.dp))
            val list = table
            when {
                error != null && list == null -> Text(error ?: "", fontSize = 14.sp, color = A.Sub)
                list == null -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = A.Primary, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                }
                else -> {
                    Card {
                        StandingRow(null, false)
                        list.forEach { st ->
                            Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp).height(1.dp).background(A.Divider))
                            StandingRow(st, st.teamId == teamId)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
                        Box(Modifier.size(width = 4.dp, height = 12.dp).clip(RoundedCornerShape(2.dp)).background(A.Primary))
                        Text("  챔피언스리그권(1~4위)    ", fontSize = 12.sp, color = A.Sub)
                        Box(Modifier.size(width = 4.dp, height = 12.dp).clip(RoundedCornerShape(2.dp)).background(DangerRed))
                        Text("  강등권(18~20위)", fontSize = 12.sp, color = A.Sub)
                    }
                    error?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, fontSize = 12.sp, color = A.Sub, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** 순위표 한 줄 (st가 null이면 머리줄) */
@Composable
private fun StandingRow(st: Standing?, mine: Boolean) {
    val head = st == null
    val zone = when {
        st == null -> Color.Transparent
        st.position <= 4 -> A.Primary
        st.position >= 18 -> DangerRed
        else -> Color.Transparent
    }
    val size = if (head) 11.sp else 13.sp
    val color = if (head) A.Sub else A.Text
    val weight = if (head) FontWeight.Bold else FontWeight.Medium
    @Composable
    fun Num(text: String, w: Int, bold: Boolean = false) = Text(
        text,
        fontSize = size,
        fontWeight = if (bold && !head) FontWeight.Black else weight,
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(w.dp),
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (mine) A.LightBlue else Color.Transparent)
            .heightIn(min = if (head) 34.dp else 42.dp)
            .padding(end = 8.dp),
    ) {
        Box(Modifier.width(4.dp).height(if (head) 0.dp else 26.dp).background(zone))
        Num(st?.position?.toString() ?: "순위", 34, bold = true)
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            if (st != null) Text(EplNames.emoji(st.teamId) + " ", fontSize = 12.sp)
            Text(
                st?.team ?: "팀",
                fontSize = size,
                fontWeight = if (mine) FontWeight.ExtraBold else if (head) FontWeight.Bold else FontWeight.SemiBold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Num(st?.played?.toString() ?: "경기", 30)
        Num(st?.won?.toString() ?: "승", 24)
        Num(st?.draw?.toString() ?: "무", 24)
        Num(st?.lost?.toString() ?: "패", 24)
        Num(st?.goalDiff?.let { if (it > 0) "+$it" else "$it" } ?: "득실", 34)
        Num(st?.points?.toString() ?: "승점", 34, bold = true)
    }
}
