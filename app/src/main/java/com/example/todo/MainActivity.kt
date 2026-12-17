package com.example.todo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.data.Account
import com.example.todo.data.Alarms
import com.example.todo.data.Reminders
import com.example.todo.data.TodoDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import com.example.todo.data.SettingsStore
import com.example.todo.ui.AppRoot
import com.example.todo.ui.theme.TodoTheme

/** 앱의 시작점. 화면 그리기는 전부 Compose(AppRoot)에 맡깁니다. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = SettingsStore.get(this)
        // 로그인(Firebase) 준비
        Account.init(this)
        // 리마인더 알람이 앱 업데이트 등으로 지워졌을 수 있어 열 때마다 다시 걸어 둬요
        Reminders.syncAll(this)
        // 할 일 알람도 다시 걸어 둬요 (백업을 복원했거나 업데이트로 알람이 지워졌을 때)
        val app = applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val today = LocalDate.now().toEpochDay()
                TodoDatabase.get(app).todoDao().getTodosWithAlarm(today).forEach { Alarms.schedule(app, it) }
            }
        }
        setContent {
            // 화면 모드(시스템 따르기 / 밝게 / 어둡게)는 설정에서 바꿔요
            val themeMode by settings.themeMode.collectAsStateWithLifecycle()
            TodoTheme(themeMode = themeMode) {
                AppRoot()
            }
        }
    }
}
