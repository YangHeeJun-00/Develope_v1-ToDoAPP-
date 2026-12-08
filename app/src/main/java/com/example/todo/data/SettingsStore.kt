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

    companion object {
        private const val KEY_HIDE_DONE = "hideCompleted"
        private const val KEY_SUNDAY_FIRST = "weekStartsSunday"
        private const val KEY_DONE_BOTTOM = "completedToBottom"
        private const val KEY_NAME = "profileName"
        private const val KEY_INTRO = "profileIntro"
        private const val KEY_FEEDBACK = "sentFeedback"

        @Volatile private var instance: SettingsStore? = null

        fun get(context: Context): SettingsStore =
            instance ?: synchronized(this) {
                instance ?: SettingsStore(context.applicationContext).also { instance = it }
            }
    }
}
