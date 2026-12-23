package com.example.todo.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.todo.data.Alarms
import com.example.todo.data.Category
import com.example.todo.data.Diary
import com.example.todo.data.EplNames
import com.example.todo.data.Fixture
import com.example.todo.data.FootballApi
import com.example.todo.data.FootballPrefs
import com.example.todo.data.Match
import com.example.todo.data.KoreaMap
import com.example.todo.data.RegionMark
import com.example.todo.data.Routine
import com.example.todo.data.Trip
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** 주의 첫날: 설정에 따라 월요일 또는 일요일 */
fun weekStartOf(date: LocalDate, sundayFirst: Boolean): LocalDate =
    if (sundayFirst) date.minusDays((date.dayOfWeek.value % 7).toLong()) else date.with(DayOfWeek.MONDAY)

/** 달력 첫 칸 날짜 (항상 6줄 × 7칸 = 42칸) */
fun monthGridStart(month: YearMonth, sundayFirst: Boolean): LocalDate = weekStartOf(month.atDay(1), sundayFirst)

const val GRID_CELLS = 42

/** 한 달의 끝낸 할 일 수 / 전체 할 일 수 */
data class MonthProgress(val month: YearMonth, val done: Int, val total: Int)

/** 목록 정렬: [완료한 일 아래로(설정 시)] → 순서(position: 꾹 눌러 옮긴 순서, 처음엔 추가한 순서) */
private val doneBottomOrder = compareBy<Todo>({ it.isDone }, { it.position }, { it.id })
private val addedOrder = compareBy<Todo>({ it.position }, { it.id })

/** 여행 준비할 일이 들어가는 카테고리 이름 */
const val TRIP_CATEGORY = "여행"

/** 밀린 할 일로 모아 보여 줄 지난 날 수 */
const val OVERDUE_DAYS = 7L

/** 축구 경기 할 일이 들어가는 카테고리 이름 */
const val FOOTBALL_CATEGORY = "⚽ 해외축구"

/** T.0.0.1에서 쓰던 이름: 있으면 새 이름으로 바꿔요 */
private const val OLD_FOOTBALL_CATEGORY = "축구"

/**
 * ViewModel: 화면(Composable)과 데이터(Room·설정) 사이의 중간 관리자.
 * 화면이 회전돼도 살아남고, DB 작업은 viewModelScope 코루틴에서 처리합니다.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TodoViewModel(private val app: Application) : AndroidViewModel(app) {

    private val dao = TodoDatabase.get(app).todoDao()
    private val records = TodoDatabase.get(app).recordDao()
    val settings = SettingsStore.get(app)
    private val matchDao = TodoDatabase.get(app).matchDao()
    val football = FootballPrefs.get(app)
    /** 불러오기가 겹쳐서 같은 경기가 두 번 들어가지 않게 (init에서 바로 쓰니 맨 위에 둬요) */
    private val syncLock = Mutex()

    /** T.0.0.11: 달성률·연속 달성에서 뺄 경기 할 일 id ('통계에 포함'을 켜면 비어 있어요) */
    val statsExcluded: StateFlow<Set<Long>> =
        combine(matchDao.getMatches(), football.countInStats) { list, count ->
            if (count) emptySet() else list.mapTo(HashSet()) { it.todoId }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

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

    /** 고른 날 달성률에 셀 할 일 (경기 할 일은 설정에 따라 빠져요) */
    val dayStatsTodos: StateFlow<List<Todo>> =
        combine(dayTodos, statsExcluded) { list, ex -> if (ex.isEmpty()) list else list.filterNot { it.id in ex } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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

    /** 달력에 보이는 달의 달성률 (홈 위쪽 오른쪽 동그라미) */
    val monthProgress: StateFlow<MonthProgress> = _shownMonth
        .flatMapLatest { m ->
            combine(dao.getTodosBetween(m.atDay(1).toEpochDay(), m.atEndOfMonth().toEpochDay()), statsExcluded) { all, ex ->
                val list = if (ex.isEmpty()) all else all.filterNot { it.id in ex }
                MonthProgress(m, list.count { it.isDone }, list.size)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MonthProgress(YearMonth.now(), 0, 0))

    /** 카테고리 (할 일 목록에서 제목을 꾹 눌러 끌어 바꾼 순서대로) */
    val categories: StateFlow<List<Category>> = combine(dao.getCategories(), settings.categoryOrder) { cats, order -> sortCategories(cats, order) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 할 일 목록에서 카테고리 제목을 끌어 놓은 순서를 저장해요 */
    fun reorderCategories(ids: List<Long>) = settings.setCategoryOrder(ids)

    /** 카테고리 id → 할 일 개수 */
    val categoryCounts: StateFlow<Map<Long, Int>> = dao.getCategoryCounts()
        .map { list -> list.associate { it.categoryId to it.count } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    // ── 여행·일기·지도 ──

    val trips: StateFlow<List<Trip>> = records.getTrips()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 날짜(epochDay) → 그날 기록 */
    val diaries: StateFlow<Map<Long, Diary>> = records.getDiaries()
        .map { list -> list.associateBy { it.day } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** 지역 id → 칠한 기록 */
    val regions: StateFlow<Map<String, RegionMark>> = records.getRegions()
        .map { list -> list.associateBy { it.regionId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** 시·군 경계 지도 (처음 쓸 때 한 번 읽어요) */
    val koreaMap: KoreaMap by lazy { KoreaMap.get(app) }

    /** 여행 기간의 할 일 + 그 여행의 준비할 일 */
    fun tripTodos(trip: Trip): Flow<List<Todo>> = records.getTripTodos(trip.id, trip.startDay, trip.endDay)

    fun saveDiary(date: LocalDate, emoji: String?, text: String, places: List<String>) {
        val d = Diary(
            day = date.toEpochDay(),
            emoji = emoji?.takeIf { it.isNotBlank() },
            text = text.trim(),
            places = places.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("\n"),
        )
        viewModelScope.launch {
            if (d.isEmpty) records.deleteDiary(d.day) else records.upsertDiary(d)
        }
        if (!d.emoji.isNullOrEmpty()) settings.useEmoji(d.emoji)
    }

    fun deleteDiary(date: LocalDate) {
        viewModelScope.launch { records.deleteDiary(date.toEpochDay()) }
    }

    fun addTrip(name: String, start: LocalDate, end: LocalDate, colorIndex: Int, onCreated: (Long) -> Unit = {}) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val (a, b) = if (end.isBefore(start)) end to start else start to end
        viewModelScope.launch {
            val id = records.insertTrip(Trip(name = trimmed, startDay = a.toEpochDay(), endDay = b.toEpochDay(), colorIndex = colorIndex))
            onCreated(id)
        }
    }

    fun deleteTrip(trip: Trip) {
        viewModelScope.launch { records.deleteTrip(trip.id) }
    }

    /** 여행 준비할 일의 날짜: 떠나기 전날 (이미 지났으면 오늘) */
    fun prepDate(trip: Trip): LocalDate {
        val before = trip.start.minusDays(1)
        val today = LocalDate.now()
        return if (before.isBefore(today)) today else before
    }

    /** 준비할 일 추가: '여행' 카테고리(없으면 만들어요)에 넣고 여행 표시를 붙여요. */
    fun addPrep(trip: Trip, title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            var cat = dao.getCategories().first().firstOrNull { it.name == TRIP_CATEGORY }
            if (cat == null) {
                dao.insertCategory(Category(name = TRIP_CATEGORY, colorIndex = 5))
                cat = dao.getCategories().first().firstOrNull { it.name == TRIP_CATEGORY }
            }
            dao.insert(Todo(title = trimmed, date = prepDate(trip).toEpochDay(), categoryId = cat?.id, tripId = trip.id))
        }
    }

    /** 지도에 칠하기 (사진은 미리 photos 폴더에 저장된 이름). 빠진 사진 파일은 지워요. */
    fun saveRegion(mark: RegionMark) {
        viewModelScope.launch {
            val old = regions.value[mark.regionId]
            old?.photoList()?.filter { it !in mark.photoList() }?.forEach { Photos.delete(app, it) }
            records.putRegion(mark)
        }
        settings.useMapColor(mark.color)
    }

    fun deleteRegion(id: String) {
        viewModelScope.launch {
            regions.value[id]?.photoList()?.forEach { Photos.delete(app, it) }
            records.deleteRegion(id)
        }
    }

    /** 지도 창에서 고른 사진을 저장하고 파일 이름을 돌려줘요. */
    fun importPhoto(uri: Uri, onSaved: (String) -> Unit) {
        viewModelScope.launch { Photos.save(app, uri)?.let(onSaved) }
    }

    /** 저장하지 않고 닫은 창에서 새로 넣었던 사진 파일 지우기 */
    fun discardPhotos(names: List<String>) {
        val kept = regions.value.values.flatMap { it.photoList() }.toSet()
        names.filter { it !in kept }.forEach { Photos.delete(app, it) }
    }

    init {
        // 앱을 켤 때 알람을 다시 걸어 둡니다 (업데이트·강제 종료 뒤에도 울리도록)
        viewModelScope.launch {
            Alarms.scheduleUpcoming(app)
        }
    }

    /**
     * 실험실 축구 켜고 끄기 (T.0.0.11). 끄면 앞으로 남은 경기 알람을 모두 취소하고, 켜면 다시 걸어요.
     * 경기 할 일과 기록은 그대로 남아요.
     */
    fun setFootballEnabled(on: Boolean) {
        football.setEnabled(on)
        viewModelScope.launch {
            if (on) Alarms.scheduleUpcoming(app)
            else matchDao.todoIds().forEach { Alarms.cancel(app, it) }
        }
    }

    // ── 루틴 (반복 할 일) ──

    private val routineDao = TodoDatabase.get(app).routineDao()

    val routines: StateFlow<List<Routine>> = routineDao.getRoutines()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        // 루틴: 할 일은 루틴을 만들 때 기간 치를 한 번에 만들어요.
        // 여기서는 업데이트(기존 루틴에 기간이 생김)나 복원 뒤 빠진 날만 맞춰 둬요 (이미 넣은 날·지운 할 일은 건너뛰어요)
        viewModelScope.launch {
            runCatching { routineDao.fillAll(LocalDate.now()) }.getOrNull()?.forEach { Alarms.schedule(app, it) }
        }
    }

    /** 루틴 추가: [start]~[end] 동안 정한 요일마다 할 일을 지금 한 번에 만들어요 (기간은 최대 3개월) */
    fun addRoutine(title: String, categoryId: Long?, days: Int, alarmMinute: Int?, start: LocalDate, end: LocalDate) {
        val trimmed = title.trim()
        if (trimmed.isEmpty() || days == 0 || end.isBefore(start) || end.isAfter(Routine.maxEnd(start))) return
        viewModelScope.launch {
            val routine = Routine(
                title = trimmed,
                categoryId = categoryId,
                days = days,
                alarmMinute = alarmMinute,
                startDay = start.toEpochDay(),
                endDay = end.toEpochDay(),
            )
            val id = routineDao.insertRoutine(routine)
            routineDao.fillRoutine(routine.copy(id = id), start).forEach { Alarms.schedule(app, it) }
        }
    }

    /** 루틴을 지우면 같이 지워질 할 일 수 (오늘 포함, 안 끝낸 것만) */
    /** 곧 끝나는 루틴이 있으면 홈 ☰ 에 작은 점 (0.5.21) */
    val routineEndingSoon: StateFlow<Boolean> = routines
        .map { list -> val today = LocalDate.now(); list.any { it.endingSoon(today) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /**
     * 루틴 +3개월 (0.5.21): 끝나는 날을 3개월 늘리고(3/20 → 6/20), 늘어난 기간의 할 일을 바로 만들어요.
     * 알람은 앞으로 2주 치만 걸고 나머지는 이어서 걸어요 ([Alarms.schedule]).
     */
    fun extendRoutine(routine: Routine) {
        viewModelScope.launch {
            val oldEnd = LocalDate.ofEpochDay(routine.endDay)
            val newEnd = oldEnd.plusMonths(Routine.MAX_MONTHS)
            val r = routine.copy(endDay = newEnd.toEpochDay())
            routineDao.setRange(r.id, r.startDay, r.endDay)
            routineDao.fillRoutine(r, maxOf(oldEnd.plusDays(1), LocalDate.now())).forEach { Alarms.schedule(app, it) }
        }
    }

    /** 끝난 루틴 다시 시작 (0.5.21): 오늘부터 3개월 */
    fun restartRoutine(routine: Routine) {
        viewModelScope.launch {
            val today = LocalDate.now()
            val r = routine.copy(startDay = today.toEpochDay(), endDay = Routine.maxEnd(today).toEpochDay())
            routineDao.setRange(r.id, r.startDay, r.endDay)
            routineDao.fillRoutine(r, today).forEach { Alarms.schedule(app, it) }
        }
    }

    suspend fun routineOpenCount(routine: Routine): Int =
        routineDao.countOpenFrom(routine.id, LocalDate.now().toEpochDay())

    /** 루틴 지우기: 지난 할 일과 끝낸 할 일은 남고, 오늘을 포함해 앞으로 남은 안 끝낸 할 일은 같이 지워져요 */
    fun deleteRoutine(routine: Routine) {
        viewModelScope.launch {
            val today = LocalDate.now()
            routineDao.openTodosFrom(routine.id, today.toEpochDay()).forEach {
                Alarms.cancel(app, it.id)
                Photos.delete(app, it.photo)
            }
            routineDao.deleteRoutine(routine.id, today)
        }
    }

    /** 기간 안의 날짜별 할 일 (날짜 옮기기 달력의 점 표시에도 사용) */
    fun todosBetween(from: LocalDate, to: LocalDate): Flow<Map<LocalDate, List<Todo>>> =
        dao.getTodosBetween(from.toEpochDay(), to.toEpochDay())
            .map { list -> list.groupBy { LocalDate.ofEpochDay(it.date) } }

    // ── 축구 (0.5.19) ──

    /** 모든 경기 (최근 것 먼저) */
    val matches: StateFlow<List<Match>> = matchDao.getMatches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 할 일 id → 경기 */
    val matchByTodo: StateFlow<Map<Long, Match>> = matches.map { list -> list.associateBy { it.todoId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /**
     * 끝났을 경기(킥오프 2시간 뒤가 지난 경기)의 스코어를 API에서 받아 채워요.
     * 앱을 열 때와 축구 기록 화면을 열 때 불러요. 실패하면 조용히 넘어가고(onDone에 이유), 다음에 다시 해요.
     */
    fun refreshScores(onDone: (String?) -> Unit = {}) {
        viewModelScope.launch {
            val key = football.apiKey.value
            if (!football.enabled.value || key.isBlank()) return@launch onDone(null)
            val due = matchDao.unfinished(System.currentTimeMillis() - 2 * 60 * 60 * 1000L)
            if (due.isEmpty()) return@launch onDone(null)
            val result = runCatching { FootballApi.matches(key, due.mapNotNull { it.apiId }) }
            result.getOrNull()?.forEach { f ->
                if (f.finished && f.homeScore != null && f.awayScore != null) {
                    due.firstOrNull { it.apiId == f.apiId }?.let { matchDao.setScore(it.id, f.homeScore, f.awayScore) }
                }
            }
            onDone(result.exceptionOrNull()?.message)
        }
    }

    /** 축구 카테고리 id ('⚽ 해외축구', 없으면 만들고 예전 '축구'면 이름을 바꿔요) */
    private suspend fun footballCategoryId(): Long? {
        val cats = dao.getCategories().first()
        cats.firstOrNull { it.name == FOOTBALL_CATEGORY }?.let { return it.id }
        cats.firstOrNull { it.name == OLD_FOOTBALL_CATEGORY }?.let { old ->
            dao.updateCategory(old.id, FOOTBALL_CATEGORY, old.colorIndex)
            return old.id
        }
        dao.insertCategory(Category(name = FOOTBALL_CATEGORY, colorIndex = 3))
        return dao.getCategories().first().firstOrNull { it.name == FOOTBALL_CATEGORY }?.id
    }

    /** 경기 하나를 할 일 + 경기 줄로 넣어요. 끝난 경기는 스코어를 채우고 끝낸 할 일로 */
    private suspend fun insertMatch(f: Fixture, categoryId: Long?) {
        val t = f.time
        val done = f.finished && f.homeScore != null && f.awayScore != null
        val todo = Todo(
            title = "${f.home} vs ${f.away}",
            date = t.toLocalDate().toEpochDay(),
            categoryId = categoryId,
            alarmMinute = t.hour * 60 + t.minute,
            isDone = done,
        )
        val id = dao.insert(todo)
        Alarms.schedule(app, todo.copy(id = id))
        matchDao.insert(
            Match(
                todoId = id, apiId = f.apiId, homeId = f.homeId, awayId = f.awayId,
                home = f.home, away = f.away, round = f.round, kickoff = f.kickoff,
                homeScore = if (done) f.homeScore else null,
                awayScore = if (done) f.awayScore else null,
            ),
        )
    }

    /** 경기 하나를 할 일로 추가 (예전 경기 추가 화면용) */
    fun addMatch(f: Fixture) {
        viewModelScope.launch { insertMatch(f, footballCategoryId()) }
    }

    /** 불러오기 결과: 새로 넣은 경기, 시각이 바뀐 경기, 채운 스코어 */
    data class SyncResult(val added: Int, val moved: Int, val scored: Int)

    /**
     * 응원팀 이번 시즌 EPL 경기를 맞춰요 (T.0.0.3).
     * 없는 경기는 지난 경기까지 모두 할 일로 넣고, 리그가 시각을 바꾼 경기는 할 일 날짜·알람도 옮기고,
     * 끝난 경기는 스코어를 채워요. 응원팀을 고를 때, 앱을 열 때, 축구 기록 화면을 열 때 불러요.
     */
    fun syncTeam(onDone: (SyncResult?, String?) -> Unit = { _, _ -> }) {
        viewModelScope.launch { syncLock.withLock { try {
            val key = football.apiKey.value
            val team = football.teamId.value
            if (!football.enabled.value || key.isBlank() || team == null) return@launch onDone(null, null)
            val fixtures = runCatching { FootballApi.season(key, team) }
                .getOrElse { return@launch onDone(null, it.message ?: "불러오지 못했어요") }
            val have = matchDao.getMatches().first().filter { it.apiId != null }.associateBy { it.apiId }
            val catId = footballCategoryId()
            var added = 0
            var moved = 0
            var scored = 0
            fixtures.forEach { f ->
                val m = have[f.apiId]
                if (m == null) {
                    insertMatch(f, catId)
                    added++
                    return@forEach
                }
                if (f.finished && f.homeScore != null && f.awayScore != null && !m.hasScore) {
                    matchDao.setScore(m.id, f.homeScore, f.awayScore)
                    scored++
                }
                if (!f.finished && f.kickoff != m.kickoff) {
                    matchDao.update(m.copy(kickoff = f.kickoff, round = f.round ?: m.round))
                    dao.getTodo(m.todoId)?.let { todo ->
                        val t = f.time
                        val moved2 = todo.copy(date = t.toLocalDate().toEpochDay(), alarmMinute = t.hour * 60 + t.minute)
                        dao.update(moved2)
                        Alarms.schedule(app, moved2)
                    }
                    moved++
                }
            }
            onDone(SyncResult(added, moved, scored), null)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            // 불러오다 실패해도 앱이 꺼지지 않게
            onDone(null, e.message ?: "불러오지 못했어요")
        } } }
    }

    /** EPL 일정 화면용 리그 전체 경기 (메모리에만, 화면을 열 때 받아요) */
    private val _league = MutableStateFlow<List<Fixture>?>(null)
    val league: StateFlow<List<Fixture>?> = _league.asStateFlow()
    private var leagueAt = 0L

    /** EPL 순위표 (메모리에만, 화면을 열 때 받아요) */
    private val _standings = MutableStateFlow<List<com.example.todo.data.Standing>?>(null)
    val standings: StateFlow<List<com.example.todo.data.Standing>?> = _standings.asStateFlow()
    private var standingsAt = 0L

    fun loadStandings(force: Boolean = false, onDone: (String?) -> Unit = {}) {
        viewModelScope.launch {
            val key = football.apiKey.value
            if (key.isBlank()) return@launch onDone("API 키를 먼저 넣어 주세요")
            if (!force && _standings.value != null && System.currentTimeMillis() - standingsAt < 10 * 60 * 1000L) return@launch onDone(null)
            runCatching { FootballApi.standings(key) }
                .onSuccess {
                    _standings.value = it
                    standingsAt = System.currentTimeMillis()
                    onDone(null)
                }
                .onFailure { onDone(it.message ?: "불러오지 못했어요") }
        }
    }

    /** 리그 전체 경기를 받아요. 10분 안에 받은 게 있으면 그대로 써요 (force면 다시) */
    fun loadLeague(force: Boolean = false, onDone: (String?) -> Unit = {}) {
        viewModelScope.launch {
            val key = football.apiKey.value
            if (key.isBlank()) return@launch onDone("API 키를 먼저 넣어 주세요")
            if (!force && _league.value != null && System.currentTimeMillis() - leagueAt < 10 * 60 * 1000L) return@launch onDone(null)
            runCatching { FootballApi.league(key) }
                .onSuccess {
                    _league.value = it
                    leagueAt = System.currentTimeMillis()
                    onDone(null)
                }
                .onFailure { onDone(it.message ?: "불러오지 못했어요") }
        }
    }


    /** 결과 저장 (스코어·득점자·한줄평). done이면 할 일도 끝낸 것으로 */
    fun saveMatchResult(match: Match, home: Int?, away: Int?, scorers: String, review: String, todo: Todo?, done: Boolean) {
        viewModelScope.launch {
            matchDao.update(match.copy(homeScore = home, awayScore = away, scorers = scorers.trim(), review = review.trim()))
            if (todo != null && done && !todo.isDone) {
                dao.update(todo.copy(isDone = true))
                Alarms.schedule(app, todo.copy(isDone = true))
            }
        }
    }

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

    /** 캘린더에서 시간 칸을 눌러 추가: 그 날짜·시각(알람)으로 할 일을 만들어요 */
    fun addTodoAt(date: LocalDate, title: String, categoryId: Long?, minute: Int?, duration: Int? = null) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val todo = Todo(
                title = trimmed,
                date = date.toEpochDay(),
                categoryId = categoryId,
                alarmMinute = minute,
                durationMinutes = if (minute == null) null else duration,
                calendarOnly = !settings.calendarShowsTodos.value,
            )
            val id = dao.insert(todo)
            Alarms.schedule(app, todo.copy(id = id))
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

    /** 중요 표시하면 그날 맨 위로 올라가요 (그 뒤로는 꾹 눌러 옮길 수 있어요). */
    fun toggleStar(todo: Todo) {
        if (todo.starred) {
            save(todo.copy(starred = false))
            return
        }
        viewModelScope.launch {
            val top = dao.minPosition(todo.date) ?: 0L
            val starred = todo.copy(starred = true, position = minOf(todo.position, top - 1))
            dao.update(starred)
            Alarms.schedule(app, starred)
        }
    }

    /** 꾹 눌러 옮기기: 보이는 순서(orderedIds)대로 순서를 다시 매기고, 옮긴 할 일은 놓은 카테고리로 */
    fun reorder(orderedIds: List<Long>, movedId: Long, categoryId: Long?) {
        viewModelScope.launch { dao.reorder(orderedIds, movedId, categoryId) }
    }

    /** 통계: 기간 안의 모든 할 일 */
    fun todosIn(from: LocalDate, to: LocalDate): Flow<List<Todo>> = dao.getTodosBetween(from.toEpochDay(), to.toEpochDay())

    /** 통계 화면용 할 일: 경기 할 일은 '통계에 포함'을 켰을 때만 들어가요 (T.0.0.11) */
    fun statsTodosIn(from: LocalDate, to: LocalDate): Flow<List<Todo>> =
        combine(dao.getTodosBetween(from.toEpochDay(), to.toEpochDay()), statsExcluded) { list, ex ->
            if (ex.isEmpty()) list else list.filterNot { it.id in ex }
        }

    /** 캘린더에 보일 것: 설정에 따라 홈 할 일 + 캘린더 전용 일정, 또는 캘린더 전용 일정만 */
    fun calendarItems(from: LocalDate, to: LocalDate): Flow<List<Todo>> =
        settings.calendarShowsTodos.flatMapLatest { shared ->
            if (shared) {
                // 0.5.23: 할 일과 캘린더 전용 일정을 같이 보여 줘요 (모양으로 구분)
                combine(
                    dao.getTodosBetween(from.toEpochDay(), to.toEpochDay()),
                    dao.getCalendarItemsBetween(from.toEpochDay(), to.toEpochDay()),
                ) { todos, events -> todos + events }
            } else {
                dao.getCalendarItemsBetween(from.toEpochDay(), to.toEpochDay())
            }
        }

    /** 캘린더에서 고른 날의 것 (옵션 시트용) */
    val calendarDayTodos: StateFlow<List<Todo>> = _selectedDate
        .flatMapLatest { calendarItems(it, it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setMemo(todo: Todo, memo: String) = save(todo.copy(memo = memo.trim()))

    fun setCategory(todo: Todo, categoryId: Long?) = save(todo.copy(categoryId = categoryId))

    /** 알람 시각 (하루 중 몇 분째), null이면 알람 끄기 */
    fun setAlarm(todo: Todo, minute: Int?) = save(todo.copy(alarmMinute = minute, durationMinutes = if (minute == null) null else todo.durationMinutes))

    /** 알람 시각과 소요 시간(분, null이면 없음)을 같이 저장 */
    fun setAlarm(todo: Todo, minute: Int, duration: Int?) = save(todo.copy(alarmMinute = minute, durationMinutes = duration))

    /** 그 자리에서 제목만 고치기 */
    fun rename(todo: Todo, title: String) {
        val t = title.trim()
        if (t.isNotEmpty() && t != todo.title) save(todo.copy(title = t))
    }

    /** 다른 날로 옮기기 (내일로 미루기 포함) */
    fun moveTo(todo: Todo, date: LocalDate) = save(todo.copy(date = date.toEpochDay(), position = System.currentTimeMillis()))

    /** 내일도 하기: 내일에 같은 할 일을 하나 더 (완료·사진은 빼고, 하위 할 일은 체크를 풀고) */
    fun copyTo(todo: Todo, date: LocalDate) {
        viewModelScope.launch {
            val copy = todo.copy(
                id = 0,
                date = date.toEpochDay(),
                isDone = false,
                createdAt = System.currentTimeMillis(),
                position = System.currentTimeMillis(),
                photo = null,
                photoAt = null,
            )
            val newId = dao.copyTodo(todo, copy)
            Alarms.schedule(app, copy.copy(id = newId))
        }
    }

    /**
     * 다른 날에 복사: 고른 할 일들을 고른 날마다 하나씩 만들어요.
     * 완료·사진은 빼고, 하위 할 일은 체크를 풀고 같이 복사해요. 그날 목록 맨 아래에 고른 순서대로 붙어요.
     */
    fun copyToDates(todos: List<Todo>, dates: Collection<LocalDate>) {
        if (todos.isEmpty() || dates.isEmpty()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            dates.sorted().forEach { d ->
                todos.forEachIndexed { i, todo ->
                    val copy = todo.copy(
                        id = 0,
                        date = d.toEpochDay(),
                        isDone = false,
                        createdAt = now,
                        position = now + i,
                        photo = null,
                        photoAt = null,
                    )
                    val newId = dao.copyTodo(todo, copy)
                    Alarms.schedule(app, copy.copy(id = newId))
                }
            }
        }
    }

    fun deleteTodo(todo: Todo) {
        viewModelScope.launch {
            Alarms.cancel(app, todo.id)
            Photos.delete(app, todo.photo)
            dao.deleteTodoWithSubtasks(todo)
            matchDao.deleteByTodo(todo.id)
        }
    }

    // ── 0.5.24 보관함 ──

    /** 보관함: 날짜 없이 모아 둔 할 일 (끝낸 것은 아래로) */
    val archived: StateFlow<List<Todo>> = dao.getArchived()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 홈 할 일 옵션 '보관함으로': 날짜를 떼고 같은 카테고리로 보관해요 (알람은 꺼 둬요, 시각은 기억) */
    fun archive(todo: Todo) {
        viewModelScope.launch {
            Alarms.cancel(app, todo.id)
            dao.update(todo.copy(archived = true, position = System.currentTimeMillis()))
        }
    }

    /** 보관함에서 카테고리별 + 로 바로 추가 */
    fun addArchived(title: String, categoryId: Long?) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            dao.insert(Todo(title = trimmed, date = LocalDate.now().toEpochDay(), categoryId = categoryId, archived = true))
        }
    }

    /** 보관함에서 날짜 정하기: 그날 할 일로 꺼내요 (알람 시각이 있으면 다시 걸어요) */
    fun unarchive(todo: Todo, date: LocalDate) =
        save(todo.copy(archived = false, date = date.toEpochDay(), position = System.currentTimeMillis()))

    // ── 0.5.24 밀린 할 일 ──

    /** 밀린 할 일: 지난 7일 동안 끝내지 않은 할 일 (루틴·경기·캘린더 일정·보관함은 빼요) */
    val overdue: StateFlow<List<Todo>> = _selectedDate
        .flatMapLatest {
            val today = LocalDate.now()
            dao.getOverdue(today.minusDays(OVERDUE_DAYS).toEpochDay(), today.minusDays(1).toEpochDay())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 7일보다 더 오래된 밀린 할 일 개수 (골라서 창에 글로만 보여요) */
    val overdueOlder: StateFlow<Int> = _selectedDate
        .flatMapLatest { dao.countOverdueBefore(LocalDate.now().minusDays(OVERDUE_DAYS).toEpochDay()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** 밀린 할 일을 한 날로 옮겨요 (알람 시각은 그대로, 고른 순서대로 맨 아래에) */
    fun moveAll(todos: List<Todo>, date: LocalDate) {
        if (todos.isEmpty()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            todos.forEachIndexed { i, t ->
                val moved = t.copy(date = date.toEpochDay(), position = now + i)
                dao.update(moved)
                Alarms.schedule(app, moved)
            }
        }
    }

    /** 밀린 할 일 여러 개 지우기 */
    fun deleteAll(todos: List<Todo>) = todos.forEach { deleteTodo(it) }

    /** 오늘은 밀린 할 일 알림을 다시 안 보여요 */
    fun skipOverdueToday() = settings.skipOverdue(LocalDate.now().toEpochDay())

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

    /** 카테고리 이름·색 고치기. 같은 이름이 이미 있으면 그대로 둬요 */
    fun updateCategory(category: Category, name: String, colorCode: Int) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val clash = dao.getCategories().first().any { it.id != category.id && it.name == trimmed }
            if (!clash) dao.updateCategory(category.id, trimmed, colorCode)
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch { dao.deleteCategory(category.id) }
    }

    // 앱을 열 때 축구 경기 맞추기 (T.0.0.5: 모든 칸이 만들어진 뒤에 돌도록 클래스 맨 끝에 둬요)
    init {
        syncTeam()
        refreshScores()
        // T.0.0.2: 예전 '축구' 카테고리 이름을 '⚽ 해외축구'로 (경기가 들어 있는 카테고리만)
        viewModelScope.launch {
            val withMatch = matchDao.getMatches().first().map { it.todoId }.toSet()
            if (withMatch.isEmpty()) return@launch
            val old = dao.getCategories().first().firstOrNull { it.name == OLD_FOOTBALL_CATEGORY } ?: return@launch
            if (dao.getCategories().first().none { it.name == FOOTBALL_CATEGORY }) dao.updateCategory(old.id, FOOTBALL_CATEGORY, old.colorIndex)
        }
        // T.0.0.6: 경기 할 일은 킥오프 시각 하나만 (예전에 넣은 2시간 일정은 지워요)
        viewModelScope.launch {
            runCatching {
                matchDao.getMatches().first().forEach { m ->
                    dao.getTodo(m.todoId)?.takeIf { it.durationMinutes != null }?.let { dao.update(it.copy(durationMinutes = null)) }
                }
            }
        }
        // T.0.0.10: 예전에 영어로 저장된 팀 이름(예: Hull City)을 한글로 (경기 기록·할 일 제목 둘 다)
        viewModelScope.launch {
            runCatching {
                matchDao.getMatches().first().forEach { m ->
                    val home = EplNames.name(m.homeId ?: 0L, m.home)
                    val away = EplNames.name(m.awayId ?: 0L, m.away)
                    if (home == m.home && away == m.away) return@forEach
                    matchDao.update(m.copy(home = home, away = away))
                    dao.getTodo(m.todoId)?.takeIf { it.title == "${m.home} vs ${m.away}" }
                        ?.let { dao.update(it.copy(title = "$home vs $away")) }
                }
            }
        }
    }
}

/** 저장된 순서대로 카테고리를 줄 세워요. 순서에 없는 카테고리(새로 만든 것)는 만든 순서대로 뒤에 */
internal fun sortCategories(categories: List<Category>, order: List<Long>): List<Category> {
    if (order.isEmpty()) return categories
    val rank = order.withIndex().associate { (i, id) -> id to i }
    return categories.sortedWith(compareBy<Category>({ rank[it.id] ?: Int.MAX_VALUE }, { it.id }))
}
