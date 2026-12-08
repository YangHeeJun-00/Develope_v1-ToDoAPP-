package com.example.todo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.todo.ui.AppRoot
import com.example.todo.ui.theme.TodoTheme

/** 앱의 시작점. 화면 그리기는 전부 Compose(AppRoot)에 맡깁니다. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TodoTheme {
                AppRoot()
            }
        }
    }
}
