package com.example.todo.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todo.data.Category
import com.example.todo.data.Todo
import java.time.LocalDate
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.dk

/**
 * 업데이트 내역 한 줄: 버전, 히스토리 지도에 쓰는 짧은 제목, 바뀐 내용(줄마다 하나씩).
 * 설정 > 업데이트 내역에서 버전마다 정거장으로 보여 줘요.
 */
data class ReleaseNote(val version: String, val title: String, val note: String)

/**
 * 실험실 기능 하나: 설정 > 실험실에서 켜고 끄는 아직 다듬는 중인 기능.
 * 버전은 앱 버전과 따로 T.0.0.1부터 매겨요. notes는 최근 것이 위.
 */
data class LabFeature(val key: String, val emoji: String, val name: String, val summary: String, val notes: List<ReleaseNote>) {
    val version: String get() = notes.first().version
}

/** 실험실 기능 목록 (새 실험 기능은 여기에 추가) */
val LabFeatures = listOf(
    LabFeature(
        key = "football",
        emoji = "⚽",
        name = "EPL 경기 기록",
        summary = "응원팀 EPL 경기를 할 일로 넣고, 스코어와 경기 요약을 남겨요",
        notes = listOf(
            ReleaseNote(
                "T.0.0.11",
                "통계 분리, 알람 정리, 키 안내",
                "경기 할 일은 이제 달성률·연속 달성·리마인더에 세지 않아요. 축구 설정 > 통계에 포함을 켜면 예전처럼 세요.\n" +
                    "실험실에서 EPL 경기 기록을 끄면 앞으로 남은 킥오프 알람도 울리지 않아요. 다시 켜면 다시 걸어요.\n" +
                    "API 키가 구글 드라이브 자동 백업과 기기 간 이전에도 들어가지 않게 따로 보관해요.\n" +
                    "축구 설정에 '무료 키 받기' 링크와 '연결 확인' 버튼이 생겼어요."
            ),
            ReleaseNote(
                "T.0.0.10",
                "최다 득점 빼고 팀 이름 한글로",
                "축구 기록의 최다 득점 칸을 뺐어요.\n" +
                    "예전에 영어로 저장된 팀 이름(예: Hull City)을 경기 기록과 할 일 제목 모두 한글로 바꿔요."
            ),
            ReleaseNote(
                "T.0.0.9",
                "경기 요약 한 칸",
                "경기 결과 창의 득점자·한줄평을 '경기 요약' 한 칸으로 합쳤어요. 예전에 적은 내용은 요약에 그대로 보여요."
            ),
            ReleaseNote(
                "T.0.0.8",
                "EPL 순위표",
                "축구 기록 > EPL 일정 아래에 EPL 순위표가 생겼어요: 순위, 경기, 승·무·패, 득실, 승점. 응원팀 줄은 파랗게, 챔스권(1~4위)과 강등권(18~20위)은 왼쪽 띠로 보여요."
            ),
            ReleaseNote(
                "T.0.0.7",
                "경기 기록 목록 정리",
                "축구 기록의 경기 기록이 1R부터 위에서 아래로 쌓여요. 날짜 대신 라운드(1R)로 보여요.\n" +
                    "'홈 · 첼시' 대신 '맨유 vs 첼시'(홈), '첼시 vs 맨유'(원정)처럼 홈 팀을 앞에 적어요.\n" +
                    "응원팀이 이기면 스코어가 초록색, 지면 빨간색으로 보여요."
            ),
            ReleaseNote(
                "T.0.0.6",
                "킥오프 알림, 홈·원정 표기, 실험실 정리",
                "경기 할 일은 2시간 일정 없이 킥오프 시각 하나로, 알림도 그 시각에 와요. 예전에 넣은 경기도 바뀌어요.\n" +
                    "축구 기록 목록에서 vs·@ 대신 '홈 · 상대', '원정 · 상대'로 보여요.\n" +
                    "설정 > 실험실은 사용 여부(켜기/끄기)만 보여 줘요."
            ),
            ReleaseNote(
                "T.0.0.5",
                "앱이 열리지 않던 문제 고침",
                "T.0.0.3부터 앱을 켜자마자 꺼지던 문제를 고쳤어요 (앱을 열 때 경기를 맞추는 순서가 잘못돼 있었어요).\n" +
                    "경기를 불러오다 실패해도 앱이 꺼지지 않고 화면에 이유를 보여 줘요."
            ),
            ReleaseNote(
                "T.0.0.4",
                "EPL 일정 화면",
                "내 정보 > 축구 기록 > EPL 일정에서 리그 전체 경기와 결과를 라운드별로 봐요 (‹ › 로 라운드 넘기기). 할 일로는 응원팀 경기만 넣어요.\n" +
                    "응원팀 경기는 파랗게 보이고, 다른 경기도 꾹 누르면 그 경기만 할 일로 넣을 수 있어요."
            ),
            ReleaseNote(
                "T.0.0.3",
                "응원팀 경기 자동으로 모두 넣기",
                "응원팀을 고르면 그 팀의 이번 시즌 EPL 경기가 지난 경기까지 모두 '⚽ 해외축구' 할 일로 들어와요. 끝난 경기는 스코어와 함께 끝낸 할 일로 들어가요.\n" +
                    "앱을 열 때마다 새 경기를 더하고, 리그가 킥오프 시각을 바꾸면 할 일 날짜와 알람도 옮기고, 끝난 경기 스코어를 채워요.\n" +
                    "홈 ☰ 메뉴 이름이 'EPL 경기 불러오기'로 바뀌었어요. 열면 다시 불러오고 다가오는 경기 5개를 보여 줘요."
            ),
            ReleaseNote(
                "T.0.0.2",
                "카테고리 이름과 라운드 표시",
                "경기 할 일이 '⚽ 해외축구' 카테고리에 모여요. 예전 '축구' 카테고리는 앱을 열면 새 이름으로 바뀌어요.\n" +
                    "할 일 카드 제목 아래에 \"⚽ EPL 17R\"처럼 라운드가 보여요."
            ),
            ReleaseNote(
                "T.0.0.1",
                "EPL 경기 기록 시작",
                "홈 ☰ > EPL 경기 추가에서 응원팀의 다가오는 EPL 경기를 가까운 순으로 보고, 눌러서 할 일로 넣어요. 킥오프 알림과 2시간 일정이 같이 들어가고 '축구' 카테고리에 모여요. 시각이 아직 안 정해진 경기는 '시간 미정'이 붙어요.\n" +
                    "앱을 열 때 끝난 경기 스코어를 자동으로 채우고(football-data.org, 조금 늦게 반영), 할 일 카드에 \"2–1\" 스코어가 붙어요.\n" +
                    "경기 할 일을 체크하면 결과 창이 떠요: 스코어, 득점자(줄마다 한 명), 한줄평.\n" +
                    "내 정보 > 축구 기록에서 시즌별 득점·실점, 기록한 경기 수, 최다 득점자와 경기 목록을 봐요. 오른쪽 위 톱니바퀴에서 API 키와 응원팀을 정해요."
            ),
        ),
    ),
)

/** 업데이트 내역 (새 버전을 낼 때 맨 위에 추가) */
val ReleaseNotes = listOf(
    ReleaseNote(
        "0.5.24",
        "보관함과 밀린 할 일",
        "홈 ☰ > 보관함에 날짜를 정하지 않은 할 일을 카테고리별로 모아 둬요. 묶음 옆 + 로 바로 적어 넣고, 할 일을 눌러 날짜(오늘 / 내일 / 달력)를 정하면 그날 할 일로 옮겨져요.\n" +
            "할 일 옵션의 '보관함으로'를 누르면 날짜를 떼고 같은 카테고리로 보관해요 (알람은 꺼 두고, 날짜를 다시 정하면 켜져요).\n" +
            "오늘 화면에서 지난 7일 동안 끝내지 못한 할 일이 있으면 주황 알림이 떠요. 오늘로 옮기기 / 골라서(오늘·내일·지우기) / 넘기기 중에 고르면 돼요."
    ),
    ReleaseNote(
        "0.5.23",
        "캘린더에서 일정과 할 일 구분",
        "설정 > 할 일 > 캘린더에 할 일 목록 보여 주기를 켜면, 캘린더에서 만든 일정도 할 일과 같이 보여요.\n" +
            "일정은 카테고리 색으로 채운 막대, 할 일은 체크 동그라미가 있는 흰 카드로 보여서 한눈에 나뉘어요. 화면 아래에 안내가 떠요.\n" +
            "일정만 보여 줄 때(기본)는 예전 모양 그대로예요."
    ),
    ReleaseNote(
        "0.5.22",
        "완료 체크 진동",
        "할 일을 끝낸 것으로 체크하면 짧고 약한 진동이 울려요 (홈, 캘린더, 여행 준비할 일, 하위 할 일, 경기 결과 저장).\n" +
            "체크를 풀 때는 울리지 않고, 폰의 터치 진동 설정을 따라요."
    ),
    ReleaseNote(
        "0.5.21",
        "루틴 +3개월 늘리기",
        "루틴 목록 각 줄에 끝나는 날(예: 3월 20일까지)이 보여요.\n" +
            "끝나기 7일 전부터 주황색 'N일 남음'과 +3개월 버튼이 생기고, 홈 ☰ 에 작은 점이 붙어요. 누르면 끝나는 날이 3개월 늘고 그 기간의 할 일도 바로 생겨요.\n" +
            "이미 끝난 루틴은 흐리게 남고, 다시 시작을 누르면 오늘부터 3개월로 다시 돌아요.\n" +
            "알람은 앞으로 2주 치만 걸어 두고 이어서 걸어서, 루틴이 많아도 폰의 알람 개수 한도를 넘지 않아요."
    ),
    ReleaseNote(
        "0.5.18",
        "루틴 지우기 전에 확인",
        "루틴 목록에서 ✕를 누르면 바로 지우지 않고, 같이 지워질 할 일 수를 알려 주는 확인 창이 떠요.\n" +
            "같이 지워지는 할 일은 오늘을 포함해 앞으로 남은 안 끝낸 할 일이에요. 지난 할 일과 끝낸 할 일은 남아요."
    ),
    ReleaseNote(
        "0.5.17",
        "새 앱 아이콘",
        "홈 화면 앱 아이콘을 파란 바탕에 할 일 카드와 체크 표시가 있는 새 로고로 바꿨어요."
    ),
    ReleaseNote(
        "0.5.16",
        "루틴에 기간 정하기",
        "루틴을 만들 때 시작일과 끝나는 날을 정해요 (최대 3개월, 넘기면 알림창이 떠요). 1주 / 한 달 / 3개월로 빠르게 고를 수도 있어요.\n" +
            "저장하는 순간 그 기간의 할 일을 한 번에 만들어서, 앱을 안 연 날에도 리마인더 개수와 루틴 알람이 맞게 와요.\n" +
            "루틴을 지우면 오늘 이후의 안 끝낸 할 일도 같이 지워져요. 지난 할 일과 끝낸 할 일은 남아요.\n" +
            "이미 만든 루틴은 오늘부터 한 달로 정해져요."
    ),
    ReleaseNote(
        "0.5.15",
        "내 정보에 이번 주 그래프",
        "내 정보의 통계 칸을 넓혀서 이번 주 달성률, 지난주와 비교, 요일마다 끝낸 일 막대 그래프를 바로 보여 줘요. 누르면 전체 통계가 열려요."
    ),
    ReleaseNote(
        "0.5.14",
        "일본 지역별 기록",
        "세계 지도 > 아시아에서 일본을 누르면 47개 도도부현으로 나뉜 일본 지도가 열려요. 지역마다 색과 사진, 메모를 넣을 수 있어요.\n" +
            "일본 안에서 칠한 곳이 있으면 아시아·세계 지도에서도 일본이 칠해져 보여요."
    ),
    ReleaseNote(
        "0.5.13",
        "계정에 저장, 다른 폰에서 불러오기",
        "로그인하면 할 일·카테고리·여행·일기·지도·설정·사진이 계정에 통째로 저장돼요. 앱에서 나갈 때마다 바뀐 내용이 자동으로 저장돼요.\n" +
            "다른 폰이나 앱을 다시 깐 뒤 같은 계정으로 로그인하면 \"계정에 저장된 기록이 있어요\" 창이 떠서 그대로 불러올 수 있어요.\n" +
            "내 정보 > 로그인 줄 > 계정에서 지금 저장, 계정에서 불러오기를 직접 할 수도 있어요.\n" +
            "다른 폰에서 더 나중에 저장한 기록이 있으면 이 폰이 덮어쓰지 않고 먼저 물어봐요."
    ),
    ReleaseNote(
        "0.5.12",
        "세계 지도, 독도, 로그인",
        "지도 위에 국내 / 세계를 고를 수 있어요. 세계 지도에서 대륙(아시아·유럽·아프리카·북아메리카·남아메리카·오세아니아)을 누르면 그 대륙의 나라별 지도가 열리고, 나라마다 다녀온 기록을 남길 수 있어요.\n" +
            "국내 지도에서 울릉도와 독도를 따로 나눠 기록할 수 있어요.\n" +
            "내 정보에서 로그인할 수 있어요. 이메일로 회원가입·로그인하거나 구글 계정으로 로그인해요.\n" +
            "테스트 버전이라 버전 번호 맨 앞을 0으로 바꿨어요 (1.5.11 → 0.5.11)."
    ),
    ReleaseNote(
        "0.5.11",
        "카테고리 색 그대로",
        "직접 고른 카테고리 색이 홈·캘린더에서 어둡게 바뀌어 보이던 문제를 고쳤어요. 이제 카테고리 관리의 색 점과 똑같은 색으로 글자·체크·+ 버튼이 보여요."
    ),
    ReleaseNote(
        "0.5.10",
        "아이콘 메뉴와 내 정보, 카테고리 글자색, 소요 시간 직접",
        "아래 메뉴를 그림만 남기고, 맨 오른쪽을 사람 모양(내 정보)으로 바꿨어요. 내 정보에는 로그인 상태와 통계가 있고, 오른쪽 위 톱니바퀴를 누르면 설정이 열려요.\n" +
            "카테고리 색이 글자 색으로 보이고, 글자 뒤 바탕은 모두 옅은 회색이에요.\n" +
            "소요 시간에 '직접'을 고르면 시간·분을 원하는 만큼 적을 수 있어요 (캘린더에서 추가할 때와 알람 정할 때)."
    ),
    ReleaseNote(
        "0.5.9",
        "루틴, 소요 시간, 그 자리에서 고치기",
        "홈 맨 위 날짜 위쪽 오른쪽의 ☰ 를 누르면 '루틴 추가'로 매일 · 평일 · 주말 · 고른 요일마다 반복되는 할 일을 만들 수 있어요. '루틴 목록'에서 지워요.\n" +
            "알람을 정할 때 소요 시간(30분 ~ 3시간)도 고를 수 있어요. 캘린더에 시작~종료(예: 09:00~10:30)로 그 길이만큼 보여요.\n" +
            "할 일의 알람 시각이 제목 줄 오른쪽 끝에 보여요.\n" +
            "할 일을 누르고 '수정하기'를 고르면 새 창 없이 목록의 그 자리에서 제목을 고쳐요. 완료나 바깥을 누르면 저장돼요.\n" +
            "알람 시각을 키보드로 적을 때 분까지 적고 '다음'을 누르면 키보드가 내려가요."
    ),
    ReleaseNote(
        "0.5.8",
        "캘린더 따로 쓰기, 메뉴 가운데, 수정 시 키보드",
        "캘린더를 홈 할 일과 따로 쓸 수 있어요. 설정 > 할 일 > '캘린더에 할 일 목록 보여 주기'를 끄면(기본) 캘린더에서 추가한 일정만 캘린더에 보이고, 켜면 홈 할 일이 그대로 보여요.\n" +
            "아래 메뉴의 아이콘과 이름이 메뉴 칸 세로 가운데에 오도록 내렸어요.\n" +
            "할 일 수정을 열면 제목 칸에 키보드가 바로 떠요.\n" +
            "설정 순서를 알림 → 화면 → 할 일로 바꿨어요."
    ),
    ReleaseNote(
        "0.5.7",
        "펼친 폴드에서 캘린더 일주일 보기",
        "갤럭시 Z 폴드처럼 화면을 펼쳐 넓어지면 캘린더가 하루가 아니라 일주일(7칸)을 나란히 보여 줘요.\n" +
            "옆으로 밀면 한 주씩 넘어가고, 위아래로 밀면 0시~24시 시간표예요. 한 주의 시작은 설정을 따라요.\n" +
            "요일·날짜를 누르면 그날을 고르고, 빈 시간 칸을 누르면 그날 그 시각으로 할 일을 추가해요."
    ),
    ReleaseNote(
        "0.5.6",
        "수정 바로 저장, 바깥 눌러 취소, 작은 메뉴",
        "할 일 수정 화면에서 제목을 고친 뒤 키보드의 '완료'를 누르면 바로 저장돼요.\n" +
            "할 일 수정 화면에서 카테고리 고르기를 뺐어요. 카테고리는 할 일을 누른 뒤 '카테고리 바꾸기'에서 바꿔요.\n" +
            "할 일 입력칸이 열려 있을 때 화면의 다른 곳을 누르면 적던 글자는 버리고 닫혀요.\n" +
            "아래 메뉴(홈 / 캘린더 / 지도 / 통계 / 설정)를 더 낮고 작게 줄였어요."
    ),
    ReleaseNote(
        "0.5.5",
        "캘린더 탭, 백업 · 복원, 덮어쓰기 업데이트",
        "아래 메뉴에 캘린더가 생겼어요 (홈 / 캘린더 / 지도 / 통계 / 설정). 옆으로 밀면 전날 · 다음 날, 위아래로 밀면 0시~24시 시간표예요.\n" +
            "시각(알람)을 정한 할 일은 그 시각 칸에, 시각이 없는 할 일은 맨 위 '시간 없음'에 보여요. 빈 시간 칸을 누르면 그 시각으로 할 일을 추가해요.\n" +
            "설정 > 계정에서 할 일 · 기록 · 설정 · 사진을 파일 하나로 백업하고, 그 파일로 복원할 수 있어요.\n" +
            "이제 같은 서명 키로 빌드해서, 새 버전을 지우지 않고 그대로 덮어 깔 수 있어요."
    ),
    ReleaseNote(
        "0.5.4",
        "카테고리 접기, 그 자리에서 추가, 리마인더",
        "홈의 카테고리 이름을 누르면 그 묶음을 접고 펼 수 있어요. 접은 상태는 앱을 다시 열어도 그대로예요.\n" +
            "할 일을 끝내도 줄(취소선)이 그어지거나 흐려지지 않아요. 체크 표시로만 보여요.\n" +
            "카테고리 옆 + 를 누르면 창이 뜨지 않고 그 카테고리 맨 아래에 입력칸이 열려요. 카테고리는 고르지 않아도 돼요. 오른쪽 아래 + 는 첫 카테고리에 열려요.\n" +
            "메모는 할 일을 누른 뒤 '메모 쓰기'에서 적어요.\n" +
            "설정 > 알림 > 리마인더에서 시각을 원하는 만큼 추가하면, 그 시각마다 매일 오늘 남은 할 일을 알려 줘요."
    ),
    ReleaseNote(
        "0.5.3",
        "카테고리 고치기, 색상 선택",
        "설정 > 카테고리 관리에서 카테고리를 누르면 이름과 색상을 고칠 수 있어요. 할 일은 그대로 그 카테고리에 남아요.\n" +
            "색상 칸을 누르면 '색상 선택'이 열려요. 첫 쪽은 빨주노초파남보와 점점 옅어지는 색 35가지(7열×5행), " +
            "옆으로 넘긴 둘째 쪽은 사각형과 색조 막대로 직접 고르거나 색 코드(#RRGGBB)를 적을 수 있어요.\n" +
            "새 카테고리를 만들 때도 같은 색상 선택을 써요."
    ),
    ReleaseNote(
        "0.5.2",
        "+ 메뉴, 일기 날짜 고르기, 여행 색 RGB, 히스토리 지도",
        "홈 위쪽 달성률 동그라미를 조금 작게 줄였어요.\n" +
            "홈 맨 아래의 '오늘의 기록' 카드와 달력 아래 설명·여행 칩을 뺐어요. 달력 숫자 아래 기분 이모지는 그대로 보여요.\n" +
            "달 이름 옆 + 를 누르면 일기 추가, 여행 추가를 고를 수 있어요. 일기는 달력에서 날짜를 골라 써요(오늘까지만).\n" +
            "여행 색을 RGB 0~255로 직접 만들 수 있어요.\n" +
            "설정의 업데이트 내역을 누르면 버전마다 정거장으로 이어진 히스토리 지도로 볼 수 있어요.\n" +
            "할 일 오른쪽의 ✕(누르면 바로 지워지던 버튼)를 뺐어요. 지우려면 할 일을 누르고 '삭제하기'를 골라요.\n" +
            "설정 > 할 일 > 달력 빈칸에서 달의 첫 주·마지막 주 빈칸에 지난달·다음 달 날짜도 흐리게 보이게 할 수 있어요 (기본은 이번 달 날짜만). 다음 달 날짜로만 채워지는 줄은 비워 둬요.\n" +
            "홈 달력에서 오늘은 파랗게 채운 동그라미, 고른 날은 파란 테두리 칸으로 더 잘 보여요.\n" +
            "할 일 목록에서 카테고리 제목을 꾹 누른 채 끌면 카테고리 순서를 바꿀 수 있어요.\n" +
            "폴더블 폰을 펼치는 것처럼 화면이 넓으면 홈이 왼쪽 달력, 오른쪽 할 일 두 칸으로 나뉘어요."
    ),
    ReleaseNote(
        "0.5.1",
        "달력 밀어서 넘기기, 달성률",
        "홈 달력을 옆으로 밀면 다음 달 / 이전 달로 넘어가요.\n" +
            "홈 위쪽에 고른 날과 달력에 보이는 달의 달성률(%)이 함께 보여요.\n" +
            "설정 > 할 일에서 '날짜를 누르면 할 일로 내려가기'를 끌 수 있어요."
    ),
    ReleaseNote(
        "0.5.0",
        "다른 날에 복사",
        "할 일을 다른 날에 복사할 수 있어요.\n" +
            "할 일을 누르고 '다른 날에 복사'를 고르면 달력에서 여러 날을 한 번에 골라 넣어요 (내일 / 다음 7일 / 매주 같은 요일 4번도 바로 골라요).\n" +
            "홈의 '할 일' 제목 옆 '복사'를 누르면 그날 할 일 중 원하는 것만 골라 여러 날에 복사해요. 완료 표시와 인증 사진은 빼고, 하위 할 일은 체크를 풀고 복사돼요."
    ),
    ReleaseNote(
        "0.4.1",
        "닫기 전에 한 번 더 묻기",
        "할 일을 적다가 바깥을 누르거나 끌어내리거나 뒤로 가기를 하면, 한 글자라도 적었을 때는 바로 닫지 않고 정말 닫을지 물어봐요."
    ),
    ReleaseNote(
        "0.4.0",
        "통계, 꾹 눌러 옮기기, 다크 모드",
        "아래 메뉴에 통계가 생겼어요. 주·월마다 달성률, 날마다 끝낸 일, 카테고리별 달성률, 연속 달성 기록을 보여 줘요.\n" +
            "할 일을 꾹 누르면 끌어서 순서를 바꾸거나 다른 카테고리로 옮길 수 있어요.\n" +
            "설정 > 화면 모드에서 다크 모드를 고를 수 있어요 (시스템 설정 따르기 / 밝게 / 어둡게)."
    ),
    ReleaseNote(
        "0.3.3",
        "디자인 정리, 앱 이름 '할 일'",
        "디자인을 하나(또렷한 카드형)로 정리했어요. 앱 이름이 '할 일'로 바뀌어요."
    ),
    ReleaseNote(
        "0.3.2",
        "맨 위로 · 맨 아래로 버튼",
        "홈 화면 오른쪽에 맨 위로·맨 아래로 가는 동그란 버튼 두 개가 생겼어요."
    ),
    ReleaseNote(
        "0.3.1",
        "날짜 누르면 할 일로 내려가기",
        "달력에서 날짜를 누르면 그날 할 일 부분까지 자동으로 내려가요."
    ),
    ReleaseNote(
        "0.3.0",
        "지도, 하루 기록, 여행",
        "가운데 메뉴에 지도가 생겼어요. 우리나라 시·군을 누르면 창이 열리고, 색(RGB 0~255로 직접 만들기)이나 사진으로 다녀온 곳을 채우고 메모를 남길 수 있어요.\n" +
            "하루 기록: 기분 이모지, 한 줄, 장소(지금 위치 또는 직접 적기)를 남기면 달력 숫자 아래에 이모지가 보여요.\n" +
            "여행: 이름·기간·색을 정해 만들면 달력에 색 띠가 생기고, 여행 모아보기에서 준비할 일과 날짜별 기록을 한눈에 봐요."
    ),
    ReleaseNote(
        "0.2.1",
        "의견 받는 주소",
        "의견 보내기 받는 주소 설정, 제목에 [TodoAPP] 붙이기"
    ),
    ReleaseNote(
        "0.2.0",
        "한 달 달력 홈, 할 일 옵션",
        "홈이 한 달 달력으로 바뀌었어요. 날짜마다 카테고리 색 동그라미로 끝낸 일·남은 일을 보여줘요.\n" +
            "할 일을 누르면 옵션이 나와요: 알람, 인증 사진, 하위 할 일, 내일로 미루기, 내일도 하기, 날짜 옮기기, 카테고리 바꾸기, 중요 표시, 메모 쓰기.\n" +
            "알람은 둥근 시계로 고르거나 숫자로 적을 수 있어요.\n" +
            "설정에서 의견을 보낼 수 있어요.\n위쪽에 프로필(이름 · 한 줄 소개)이 생겼어요."
    ),
    ReleaseNote(
        "0.1.0",
        "카테고리, 메모",
        "카테고리별로 묶어 보여요. 할 일에 메모를 적을 수 있어요. 아래 메뉴에 홈과 설정이 생겼어요."
    ),
    ReleaseNote(
        "0.0.0",
        "첫 버전",
        "첫 버전. 날짜별 할 일 추가, 완료 체크, 삭제."
    ),
)

const val UNCATEGORIZED = "분류 없음"

fun LocalDate.koDayShort(): String = dayOfWeek.getDisplayName(DateTextStyle.SHORT, Locale.KOREAN)
fun LocalDate.koDayFull(): String = dayOfWeek.getDisplayName(DateTextStyle.FULL, Locale.KOREAN)

fun List<Category>.byId(id: Long?): Category? = if (id == null) null else firstOrNull { it.id == id }

@Composable
fun ColorDot(color: Color, size: Dp = 8.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
    )
}

/** 힌트 글자가 있는 한 줄 입력칸. 겉모양(테두리·배경·여백)은 modifier로 정합니다. */
@Composable
fun HintField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    textColor: Color,
    hintColor: Color,
    cursorColor: Color,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    lines: Int = 1,
    fontSize: Int = 16,
    onDone: () -> Unit = {},
) {
    val multi = lines > 1
    // 처음 열 때 커서를 글자 끝에 두려고 TextFieldValue로 들고 있어요 (밖에서 글자가 바뀌면 따라가요)
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val shown = if (field.text == value) field else TextFieldValue(value, TextRange(value.length))
    BasicTextField(
        value = shown,
        onValueChange = {
            field = it
            if (it.text != value) onValueChange(it.text)
        },
        singleLine = !multi,
        minLines = lines,
        maxLines = if (multi) lines else 1,
        textStyle = TextStyle(fontSize = fontSize.sp, lineHeight = (fontSize + 7).sp, color = textColor),
        cursorBrush = SolidColor(cursorColor),
        keyboardOptions = if (multi) KeyboardOptions.Default else KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = if (multi) KeyboardActions.Default else KeyboardActions(onDone = { onDone() }),
        modifier = (if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier).then(modifier),
        decorationBox = { inner ->
            Box(contentAlignment = if (multi) Alignment.TopStart else Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(hint, color = hintColor, fontSize = fontSize.sp, lineHeight = (fontSize + 7).sp)
                }
                inner()
            }
        },
    )
}

/** 라디오 버튼 한 줄 (줄 전체를 눌러도 선택돼요) */
@Composable
fun RadioRow(label: String, selected: Boolean, accent: Color, textColor: Color, onSelect: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton),
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = accent, unselectedColor = dk(Color(0xFFB0B3BF), Color(0xFF6F7487))),
        )
        Spacer(Modifier.width(10.dp))
        Text(label, fontSize = 15.sp, color = textColor)
    }
}

/** 홈 목록의 카테고리 묶음 하나 */
class TodoGroup(val category: Category?, val todos: List<Todo>, val done: Int, val total: Int) {
    /** 제목줄 옆 개수: "완료/전체", 할 일이 없으면 빈 글자 */
    val countText: String get() = if (total == 0) "" else "$done/$total"
}

/**
 * 카테고리 관리 순서대로 모든 카테고리 묶음(할 일이 없어도 보임) +
 * "분류 없음" 묶음(그런 할 일이 있을 때만, 맨 아래).
 */
fun buildGroups(categories: List<Category>, visible: List<Todo>, all: List<Todo>): List<TodoGroup> {
    val ids = categories.map { it.id }.toSet()
    fun isNone(t: Todo) = t.categoryId == null || t.categoryId !in ids
    val groups = categories.map { c ->
        val inAll = all.filter { it.categoryId == c.id }
        TodoGroup(c, visible.filter { it.categoryId == c.id }, inAll.count { it.isDone }, inAll.size)
    }
    val noneAll = all.filter(::isNone)
    return if (noneAll.isEmpty()) {
        groups
    } else {
        groups + TodoGroup(null, visible.filter(::isNone), noneAll.count { it.isDone }, noneAll.size)
    }
}

/** 카테고리 색 고르기: 동그라미 7개, 고른 것은 바깥 고리 표시 */
@Composable
fun ColorPicker(colors: List<Color>, selected: Int, ringColor: Color, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        colors.forEachIndexed { i, c ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .then(if (i == selected) Modifier.border(2.5.dp, ringColor, CircleShape) else Modifier)
                    .clickable { onSelect(i) },
            ) {
                Box(
                    Modifier
                        .size(if (i == selected) 24.dp else 30.dp)
                        .clip(CircleShape)
                        .background(c),
                )
            }
        }
    }
}

/** 카테고리 삭제 확인 (할 일이 붙어 있을 때만 띄움) */
@Composable
fun DeleteCategoryDialog(
    category: Category,
    count: Int,
    accent: Color,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("'${category.name}' 카테고리를 지울까요?") },
        text = { Text("이 카테고리의 할 일 ${count}개는 '$UNCATEGORIZED'으로 바뀌어요.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("지우기", color = accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소", color = Color.Gray) } },
        containerColor = A.Card,
    )
}
