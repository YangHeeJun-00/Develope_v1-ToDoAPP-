package com.example.todo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.data.Reminders
import com.example.todo.data.SettingsStore
import com.example.todo.ui.AppRoot
import com.example.todo.ui.theme.TodoTheme

/** 앱의 시작점. 화면 그리기는 전부 Compose(AppRoot)에 맡깁니다. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = SettingsStore.get(this)
        // 리마인더 알람이 앱 업데이트 등으로 지워졌을 수 있어 열 때마다 다시 걸어 둬요
        Reminders.syncAll(this)
        setContent {
            // 화면 모드(시스템 따르기 / 밝게 / 어둡게)는 설정에서 바꿔요
            val themeMode by settings.themeMode.collectAsStateWithLifecycle()
            TodoTheme(themeMode = themeMode) {
                AppRoot()
            }
        }
    }
}
