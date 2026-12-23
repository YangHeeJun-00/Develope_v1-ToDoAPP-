package com.example.todo.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 설정값 저장소. 폰 안의 SharedPreferences에 저장하고,
 * StateFlow로 내보내서 값이 바뀌면 화면이 바로 따라 바뀝니다.
 */
class SettingsStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _hideCompleted = MutableStateFlow(prefs.getBoolean(KEY_HIDE_DONE, false))
    val hideCompleted: StateFlow<Boolean> = _hideCompleted.asStateFlow()

    private val _weekStartsSunday = MutableStateFlow(prefs.getBoolean(KEY_SUNDAY_FIRST, false))
    val weekStartsSunday: StateFlow<Boolean> = _weekStartsSunday.asStateFlow()

    /** 완료한 할 일을 묶음 맨 아래로 보낼지 (기본: 보냄) */
    private val _completedToBottom = MutableStateFlow(prefs.getBoolean(KEY_DONE_BOTTOM, true))
    val completedToBottom: StateFlow<Boolean> = _completedToBottom.asStateFlow()

    /** 달력에서 날짜를 누르면 그날 할 일 부분까지 화면을 내릴지 (기본: 내림) */
    private val _scrollOnPick = MutableStateFlow(prefs.getBoolean(KEY_SCROLL_ON_PICK, true))
    val scrollOnPick: StateFlow<Boolean> = _scrollOnPick.asStateFlow()

    fun setScrollOnPick(value: Boolean) {
        _scrollOnPick.value = value
        prefs.edit().putBoolean(KEY_SCROLL_ON_PICK, value).apply()
    }

    /** 홈 달력 첫 주·마지막 주 빈칸에 지난달·다음 달 날짜도 흐리게 보여 줄지 (기본: 이번 달 날짜만) */
    private val _showOtherMonthDays = MutableStateFlow(prefs.getBoolean(KEY_OTHER_MONTH_DAYS, false))
    val showOtherMonthDays: StateFlow<Boolean> = _showOtherMonthDays.asStateFlow()

    /** 카테고리 순서 (id 목록). 비어 있거나 목록에 없는 카테고리는 만든 순서대로 뒤에 붙어요 */
    private val _categoryOrder = MutableStateFlow(parseIds(prefs.getString(KEY_CATEGORY_ORDER, null)))
    val categoryOrder: StateFlow<List<Long>> = _categoryOrder.asStateFlow()

    fun setCategoryOrder(ids: List<Long>) {
        _categoryOrder.value = ids
        prefs.edit().putString(KEY_CATEGORY_ORDER, ids.joinToString(",")).apply()
    }

    /** 캘린더에 홈 할 일 목록을 그대로 보여 줄지 (기본: 따로 씀 → 캘린더 전용 일정만) */
    private val _calendarShowsTodos = MutableStateFlow(prefs.getBoolean(KEY_CALENDAR_TODOS, false))
    val calendarShowsTodos: StateFlow<Boolean> = _calendarShowsTodos.asStateFlow()

    fun setCalendarShowsTodos(value: Boolean) {
        _calendarShowsTodos.value = value
        prefs.edit().putBoolean(KEY_CALENDAR_TODOS, value).apply()
    }

    /** 홈에서 접어 둔 카테고리 묶음 (묶음 키 "h-3", 분류 없음은 "h-none") */
    private val _collapsedGroups = MutableStateFlow(
        (prefs.getString(KEY_COLLAPSED, null) ?: "").split(',').filter { it.isNotBlank() }.toSet(),
    )
    val collapsedGroups: StateFlow<Set<String>> = _collapsedGroups.asStateFlow()

    fun toggleCollapsed(key: String) {
        val now = _collapsedGroups.value
        val next = if (key in now) now - key else now + key
        _collapsedGroups.value = next
        prefs.edit().putString(KEY_COLLAPSED, next.joinToString(",")).apply()
    }

    /** 리마인더: 매일 알림을 보낼 시각들 (하루 중 몇 분째, 켜짐 여부). 개수 제한 없음 */
    private val _reminders = MutableStateFlow(parseReminders(prefs.getString(KEY_REMINDERS, null)))
    val reminders: StateFlow<List<Reminder>> = _reminders.asStateFlow()

    fun setReminders(list: List<Reminder>) {
        val sorted = list.distinctBy { it.minute }.sortedBy { it.minute }
        _reminders.value = sorted
        prefs.edit().putString(KEY_REMINDERS, sorted.joinToString(",") { "${it.minute}:${if (it.enabled) 1 else 0}" }).apply()
    }

    fun setShowOtherMonthDays(value: Boolean) {
        _showOtherMonthDays.value = value
        prefs.edit().putBoolean(KEY_OTHER_MONTH_DAYS, value).apply()
    }

    /** 프로필 (로그인 전까지는 폰 안에만 저장) */
    private val _profileName = MutableStateFlow(prefs.getString(KEY_NAME, "") ?: "")
    val profileName: StateFlow<String> = _profileName.asStateFlow()

    private val _profileIntro = MutableStateFlow(prefs.getString(KEY_INTRO, "") ?: "")
    val profileIntro: StateFlow<String> = _profileIntro.asStateFlow()

    fun setProfile(name: String, intro: String) {
        _profileName.value = name
        _profileIntro.value = intro
        prefs.edit().putString(KEY_NAME, name).putString(KEY_INTRO, intro).apply()
    }

    /** 보낸 의견 기록: "종류\t첫 줄\t날짜" 를 줄마다 하나씩 */
    private val _sentFeedback = MutableStateFlow(
        (prefs.getString(KEY_FEEDBACK, "") ?: "").lines().filter { it.isNotBlank() },
    )
    val sentFeedback: StateFlow<List<String>> = _sentFeedback.asStateFlow()

    fun addSentFeedback(kind: String, firstLine: String, date: String) {
        val line = listOf(kind, firstLine.replace('\t', ' ').replace('\n', ' '), date).joinToString("\t")
        val list = listOf(line) + _sentFeedback.value
        _sentFeedback.value = list
        prefs.edit().putString(KEY_FEEDBACK, list.joinToString("\n")).apply()
    }

    /** 최근에 고른 기분 이모지 (앞이 가장 최근) */
    private val _recentEmojis = MutableStateFlow(
        (prefs.getString(KEY_RECENT_EMOJI, null) ?: "").split('\n').filter { it.isNotEmpty() },
    )
    val recentEmojis: StateFlow<List<String>> = _recentEmojis.asStateFlow()

    fun useEmoji(emoji: String) {
        val list = (listOf(emoji) + _recentEmojis.value.filter { it != emoji }).take(24)
        _recentEmojis.value = list
        prefs.edit().putString(KEY_RECENT_EMOJI, list.joinToString("\n")).apply()
    }

    /** 지도에서 최근 만든 색 (ARGB, 앞이 가장 최근) */
    private val _mapColors = MutableStateFlow(
        (prefs.getString(KEY_MAP_COLORS, null) ?: "").split(',').mapNotNull { it.trim().toLongOrNull()?.toInt() },
    )
    val mapColors: StateFlow<List<Int>> = _mapColors.asStateFlow()

    fun useMapColor(color: Int) {
        val list = (listOf(color) + _mapColors.value.filter { it != color }).take(8)
        _mapColors.value = list
        prefs.edit().putString(KEY_MAP_COLORS, list.joinToString(",") { (it.toLong() and 0xFFFFFFFFL).toString() }).apply()
    }

    /** 화면 모드: 0 시스템 설정 따르기, 1 밝게, 2 어둡게 */
    private val _themeMode = MutableStateFlow(prefs.getInt(KEY_THEME, 0))
    val themeMode: StateFlow<Int> = _themeMode.asStateFlow()

    fun setThemeMode(mode: Int) {
        _themeMode.value = mode
        prefs.edit().putInt(KEY_THEME, mode).apply()
    }

    fun setCompletedToBottom(value: Boolean) {
        _completedToBottom.value = value
        prefs.edit().putBoolean(KEY_DONE_BOTTOM, value).apply()
    }

    fun setHideCompleted(hide: Boolean) {
        _hideCompleted.value = hide
        prefs.edit().putBoolean(KEY_HIDE_DONE, hide).apply()
    }

    fun setWeekStartsSunday(sunday: Boolean) {
        _weekStartsSunday.value = sunday
        prefs.edit().putBoolean(KEY_SUNDAY_FIRST, sunday).apply()
    }

    /** 0.5.24: 밀린 할 일 알림을 '넘기기'한 날 (epochDay). 그날은 다시 안 보여요 */
    private val _overdueSkippedDay = MutableStateFlow(prefs.getLong(KEY_OVERDUE_SKIPPED, -1L))
    val overdueSkippedDay: StateFlow<Long> = _overdueSkippedDay.asStateFlow()

    fun skipOverdue(day: Long) {
        _overdueSkippedDay.value = day
        prefs.edit().putLong(KEY_OVERDUE_SKIPPED, day).apply()
    }

    companion object {
        private const val KEY_HIDE_DONE = "hideCompleted"
        private const val KEY_SUNDAY_FIRST = "weekStartsSunday"
        private const val KEY_DONE_BOTTOM = "completedToBottom"
        private const val KEY_NAME = "profileName"
        private const val KEY_INTRO = "profileIntro"
        private const val KEY_FEEDBACK = "sentFeedback"
        private const val KEY_RECENT_EMOJI = "recentEmojis"
        private const val KEY_MAP_COLORS = "mapColors"
        private const val KEY_THEME = "themeMode"
        private const val KEY_SCROLL_ON_PICK = "scrollOnPick"
        private const val KEY_OTHER_MONTH_DAYS = "showOtherMonthDays"
        private const val KEY_CATEGORY_ORDER = "categoryOrder"
        private const val KEY_COLLAPSED = "collapsedGroups"
        private const val KEY_REMINDERS = "reminders"
        private const val KEY_CALENDAR_TODOS = "calendarShowsTodos"
        private const val KEY_OVERDUE_SKIPPED = "overdueSkippedDay"

        /** "540:1,1260:0" → [09:00 켜짐, 21:00 꺼짐] */
        private fun parseReminders(text: String?): List<Reminder> =
            text.orEmpty().split(',').mapNotNull { part ->
                val bits = part.trim().split(':')
                val m = bits.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
                if (m !in 0 until 24 * 60) return@mapNotNull null
                Reminder(m, bits.getOrNull(1) != "0")
            }.distinctBy { it.minute }.sortedBy { it.minute }

        /** "3,1,2" → [3, 1, 2] */
        private fun parseIds(text: String?): List<Long> =
            text.orEmpty().split(',').mapNotNull { it.trim().toLongOrNull() }

        @Volatile private var instance: SettingsStore? = null

        fun get(context: Context): SettingsStore =
            instance ?: synchronized(this) {
                instance ?: SettingsStore(context.applicationContext).also { instance = it }
            }
    }
}

/** 리마인더 하나: 매일 [minute] (하루 중 몇 분째)에 알림, [enabled]가 꺼져 있으면 쉬어요 */
data class Reminder(val minute: Int, val enabled: Boolean = true)
