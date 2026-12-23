package com.example.todo.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 할 일 하나 = DB 테이블의 한 줄(row).
 * 날짜는 LocalDate.toEpochDay() 값(1970-01-01부터 며칠째인지)으로 저장합니다.
 * categoryId가 null이면 "분류 없음"입니다. starred는 중요 표시.
 */
@Entity(tableName = "todos")
data class Todo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val date: Long,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val categoryId: Long? = null,
    @ColumnInfo(defaultValue = "0") val starred: Boolean = false,
    /** 메모. 빈 줄이 아닌 각 줄이 목록에서 "· 내용"으로 보입니다. */
    @ColumnInfo(defaultValue = "") val memo: String = "",
    /** 알람 시각 (하루 중 몇 분째: 0~1439). null이면 알람 없음. 날짜는 할 일의 날짜. */
    val alarmMinute: Int? = null,
    /** 인증 사진 파일 이름 (앱 저장소 photos 폴더 안). null이면 사진 없음. */
    val photo: String? = null,
    /** 인증 사진을 붙인 시각 (밀리초) */
    val photoAt: Long? = null,
    /** 여행 준비할 일이면 그 여행 id (여행 모아보기의 '준비할 일'에 보여요) */
    val tripId: Long? = null,
    /** 목록 순서 (작을수록 위). 새로 만든 할 일은 지금 시각이라 맨 아래, 꾹 눌러 옮기면 다시 매겨요. */
    @ColumnInfo(defaultValue = "0") val position: Long = System.currentTimeMillis(),
    /** 캘린더 전용 일정이면 true (홈 할 일·통계에는 안 보여요). 설정 > 할 일에서 캘린더를 할 일과 따로 쓸 때 만들어져요. */
    @ColumnInfo(defaultValue = "0") val calendarOnly: Boolean = false,
    /** 소요 시간(분). 알람 시각부터 이만큼 걸려요 (캘린더에 시작~종료로 보여요). null이면 정하지 않음 */
    val durationMinutes: Int? = null,
    /** 루틴(반복)에서 만들어진 할 일이면 그 루틴 id */
    val routineId: Long? = null,
    /** 0.5.24: 보관함에 넣어 둔 할 일 (날짜 없이 카테고리별로 모아 둬요). 홈·캘린더·통계·알람에서 빠져요 */
    @ColumnInfo(defaultValue = "0") val archived: Boolean = false,
)

/** 메모에서 빈 줄을 뺀 각 줄 */
fun Todo.memoLines(): List<String> = memo.lines().map { it.trim() }.filter { it.isNotEmpty() }

/** "08:30" 형태의 알람 글자 */
fun Todo.alarmText(): String? = alarmMinute?.let { "%02d:%02d".format(it / 60, it % 60) }

/** "08:30~09:30" (소요 시간이 있으면 종료 시각까지), 없으면 "08:30" */
fun Todo.timeText(): String? {
    val start = alarmMinute ?: return null
    val d = durationMinutes ?: return alarmText()
    val end = (start + d).coerceAtMost(24 * 60)
    return "%02d:%02d~%02d:%02d".format(start / 60, start % 60, end / 60, end % 60)
}
