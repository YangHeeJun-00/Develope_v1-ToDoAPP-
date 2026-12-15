package com.example.todo.ui

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.todo.ui.a.CalendarA
import com.example.todo.ui.a.HomeA
import com.example.todo.ui.a.SettingsA
import com.example.todo.ui.theme.A
import com.example.todo.ui.theme.CurrentLook
import com.example.todo.ui.theme.ThemeState

enum class Page(val label: String, val icon: ImageVector) {
    HOME("홈", AppIcons.Home),
    CALENDAR("캘린더", AppIcons.Calendar),
    MAP("지도", AppIcons.Map),
    STATS("통계", AppIcons.Stats),
    SETTINGS("설정", AppIcons.Settings),
}

/** 앱 뼈대: 하단 메뉴(홈 / 지도 / 통계 / 설정)와 그 위의 화면 */
@Composable
fun AppRoot() {
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    val vm: TodoViewModel = viewModel()
    val trips by vm.trips.collectAsStateWithLifecycle()
    val sundayFirst by vm.settings.weekStartsSunday.collectAsStateWithLifecycle()
    val records = rememberRecordsUi()

    // 상태 표시줄 글자색: 홈(파란 헤더)과 다크 모드는 흰 글자, 나머지는 검은 글자
    val activity = LocalActivity.current as? ComponentActivity
    val dark = ThemeState.dark
    val lightStatusIcons = page == Page.HOME || page == Page.CALENDAR || dark
    DisposableEffect(lightStatusIcons, dark) {
        val transparent = android.graphics.Color.TRANSPARENT
        activity?.enableEdgeToEdge(
            statusBarStyle = if (lightStatusIcons) {
                SystemBarStyle.dark(transparent)
            } else {
                SystemBarStyle.light(transparent, transparent)
            },
            navigationBarStyle = if (dark) {
                SystemBarStyle.dark(transparent)
            } else {
                SystemBarStyle.light(transparent, transparent)
            },
        )
        onDispose { }
    }

    // 캘린더·지도·통계·설정 화면에서 뒤로 가기 → 홈
    BackHandler(enabled = page != Page.HOME) { page = Page.HOME }

    ProvideTrips(trips) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0),
            bottomBar = { BottomBar(page) { page = it } },
        ) { inner ->
            val m = Modifier
                .padding(inner)
                .consumeWindowInsets(inner)
            when (page) {
                Page.HOME -> HomeA(vm, records, m)
                Page.CALENDAR -> CalendarA(vm, m)
                Page.MAP -> MapScreen(vm, records, m)
                Page.STATS -> StatsScreen(vm, m) { date ->
                    // 막대를 누르면 그날 할 일로
                    vm.selectDate(date)
                    page = Page.HOME
                }
                Page.SETTINGS -> SettingsA(vm, m)
            }
        }
        // 기록 창 · 새 여행 · 여행 모아보기 (홈과 지도에서 같이 써요)
        RecordsOverlays(vm, records, CurrentLook, sundayFirst)
    }
}

@Composable
private fun BottomBar(current: Page, onSelect: (Page) -> Unit) {
    val selected = A.Primary
    val unselected = A.Sub
    val divider = A.Divider
    Column {
        HorizontalDivider(color = divider)
        NavigationBar(containerColor = A.Card, tonalElevation = 0.dp) {
            Page.entries.forEach { p ->
                NavigationBarItem(
                    selected = p == current,
                    onClick = { onSelect(p) },
                    icon = { Icon(p.icon, contentDescription = p.label) },
                    label = { Text(p.label, fontWeight = if (p == current) FontWeight.Bold else FontWeight.Medium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = selected,
                        selectedTextColor = selected,
                        indicatorColor = Color.Transparent,
                        unselectedIconColor = unselected,
                        unselectedTextColor = unselected,
                    ),
                )
            }
        }
    }
}
