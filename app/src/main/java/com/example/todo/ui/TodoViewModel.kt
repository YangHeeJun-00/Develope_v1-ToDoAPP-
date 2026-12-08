package com.example.todo.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.todo.data.Alarms
import com.example.todo.data.Category
import com.example.todo.data.Photos
import com.example.todo.data.SettingsStore
import com.example.todo.data.Subtask
import com.example.todo.data.Todo
import com.example.todo.data.TodoDatabase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** 주의 첫날: 설정에 따라 월요일 또는 일요일 */
fun weekStartOf(date: LocalDate, sundayFirst: Boolean): LocalDate =
    if (sundayFirst) date.minusDays((date.dayOfWeek.value % 7).toLong()) else date.with(DayOfWeek.MONDAY)

/** 달력 첫 칸 날짜 (항상 6줄 × 7칸 = 42칸) */
fun monthGridStart(month: YearMonth, sundayFirst: Boolean): LocalDate = weekStartOf(month.atDay(1), sundayFirst)

const val GRID_CELLS = 42

/** 목록 정렬: [완료한 일 아래로(설정 시)] → 중요 표시 위 → 추가한 순서 */
private val doneBottomOrder = compareBy<Todo>({ it.isDone }, { !it.starred }, { it.createdAt })
private val addedOrder = compareBy<Todo>({ !it.starred }, { it.createdAt })

/**
 * ViewModel: 화면(Composable)과 데이터(Room·설정) 사이의 중간 관리자.
 * 화면이 회전돼도 살아남고, DB 작업은 viewModelScope 코루틴에서 처리합니다.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TodoViewModel(private val app: Application) : AndroidViewModel(app) {

    private val dao = TodoDatabase.get(app).todoDao()
    val settings = SettingsStore.get(app)

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    /** 달력에 보이는 달 (화살표로 넘기면 선택한 날은 그대로) */
    private val _shownMonth = MutableStateFlow(YearMonth.now())
    val shownMonth: StateFlow<YearMonth> = _shownMonth.asStateFlow()

    /** 선택한 날짜의 모든 할 일 (진행률 계산용, 정렬됨) */
    val dayTodos: StateFlow<List<Todo>> =
        combine(
            _selectedDate.flatMapLatest { dao.getTodosByDate(it.toEpochDay()) },
            settings.completedToBottom,
        ) { list, bottom -> list.sortedWith(if (bottom) doneBottomOrder else addedOrder) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 목록에 보일 할 일: '완료한 할 일 숨기기' 설정 적용 */
    val visibleTodos: StateFlow<List<Todo>> =
        combine(dayTodos, settings.hideCompleted) { list, hide ->
            if (hide) list.filterNot { it.isDone } else list
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 선택한 날의 하위 할 일: 할 일 id → 목록 */
    val daySubtasks: StateFlow<Map<Long, List<Subtask>>> = _selectedDate
        .flatMapLatest { dao.getSubtasksByDate(it.toEpochDay()) }
        .map { list -> list.groupBy { it.todoId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** 보이는 달력 42칸의 날짜별 할 일 */
    val monthTodos: StateFlow<Map<LocalDate, List<Todo>>> =
        combine(_shownMonth, settings.weekStartsSunday) { m, sunday -> monthGridStart(m, sunday) }
            .flatMapLatest { start -> todosBetween(start, start.plusDays(GRID_CELLS - 1L)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val categories: StateFlow<List<Category>> = dao.getCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 카테고리 id → 할 일 개수 */
    val categoryCounts: StateFlow<Map<Long, Int>> = dao.getCategoryCounts()
        .map { list -> list.associate { it.categoryId to it.count } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    init {
        // 앱을 켤 때 알람을 다시 걸어 둡니다 (업데이트·강제 종료 뒤에도 울리도록)
        viewModelScope.launch {
            dao.getTodosWithAlarm(LocalDate.now().toEpochDay()).forEach { Alarms.schedule(app, it) }
        }
    }

    /** 기간 안의 날짜별 할 일 (날짜 옮기기 달력의 점 표시에도 사용) */
    fun todosBetween(from: LocalDate, to: LocalDate): Flow<Map<LocalDate, List<Todo>>> =
        dao.getTodosBetween(from.toEpochDay(), to.toEpochDay())
            .map { list -> list.groupBy { LocalDate.ofEpochDay(it.date) } }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        _shownMonth.value = YearMonth.from(date)
    }

    fun showMonth(month: YearMonth) {
        _shownMonth.value = month
    }

    fun addTodo(title: String, categoryId: Long?, memo: String = "") {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            dao.insert(
                Todo(
                    title = trimmed,
                    date = _selectedDate.value.toEpochDay(),
                    categoryId = categoryId,
                    memo = memo.trim(),
                ),
            )
        }
    }

    /** 바꾼 할 일을 저장하고 알람을 다시 맞춥니다. */
    private fun save(todo: Todo) {
        viewModelScope.launch {
            dao.update(todo)
            Alarms.schedule(app, todo)
        }
    }

    /** 수정하기 시트에서 저장: 제목·메모·카테고리 */
    fun updateTodo(todo: Todo, title: String, memo: String, categoryId: Long?) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        save(todo.copy(title = trimmed, memo = memo.trim(), categoryId = categoryId))
    }

    fun toggleDone(todo: Todo) = save(todo.copy(isDone = !todo.isDone))

    fun toggleStar(todo: Todo) = save(todo.copy(starred = !todo.starred))

    fun setMemo(todo: Todo, memo: String) = save(todo.copy(memo = memo.trim()))

    fun setCategory(todo: Todo, categoryId: Long?) = save(todo.copy(categoryId = categoryId))

    /** 알람 시각 (하루 중 몇 분째), null이면 알람 끄기 */
    fun setAlarm(todo: Todo, minute: Int?) = save(todo.copy(alarmMinute = minute))

    /** 다른 날로 옮기기 (내일로 미루기 포함) */
    fun moveTo(todo: Todo, date: LocalDate) = save(todo.copy(date = date.toEpochDay()))

    /** 내일도 하기: 내일에 같은 할 일을 하나 더 (완료·사진은 빼고, 하위 할 일은 체크를 풀고) */
    fun copyTo(todo: Todo, date: LocalDate) {
        viewModelScope.launch {
            val copy = todo.copy(
                id = 0,
                date = date.toEpochDay(),
                isDone = false,
                createdAt = System.currentTimeMillis(),
                photo = null,
                photoAt = null,
            )
            val newId = dao.copyTodo(todo, copy)
            Alarms.schedule(app, copy.copy(id = newId))
        }
    }

    fun deleteTodo(todo: Todo) {
        viewModelScope.launch {
            Alarms.cancel(app, todo.id)
            Photos.delete(app, todo.photo)
            dao.deleteTodoWithSubtasks(todo)
        }
    }

    // ── 인증 사진 ──

    fun setPhoto(todo: Todo, uri: Uri) {
        viewModelScope.launch {
            val name = Photos.save(app, uri) ?: return@launch
            Photos.delete(app, todo.photo)
            dao.update(todo.copy(photo = name, photoAt = System.currentTimeMillis()))
        }
    }

    fun removePhoto(todo: Todo) {
        viewModelScope.launch {
            Photos.delete(app, todo.photo)
            dao.update(todo.copy(photo = null, photoAt = null))
        }
    }

    // ── 하위 할 일 ──

    fun addSubtask(todo: Todo, title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { dao.insertSubtask(Subtask(todoId = todo.id, title = trimmed)) }
    }

    fun toggleSubtask(s: Subtask) {
        viewModelScope.launch { dao.updateSubtask(s.copy(isDone = !s.isDone)) }
    }

    fun deleteSubtask(s: Subtask) {
        viewModelScope.launch { dao.deleteSubtask(s) }
    }

    // ── 카테고리 ──

    fun addCategory(name: String, colorIndex: Int) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { dao.insertCategory(Category(name = trimmed, colorIndex = colorIndex)) }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch { dao.deleteCategory(category.id) }
    }
}
