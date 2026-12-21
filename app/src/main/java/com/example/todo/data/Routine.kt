package com.example.todo.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * 루틴(반복 할 일): 정한 기간 동안 정한 요일마다 같은 할 일을 넣어 줘요.
 * [days]는 요일 비트 (월=1, 화=2, 수=4 … 일=64). [startDay]~[endDay] (둘 다 포함, 최대 3개월).
 * 루틴을 만들 때 기간 안의 할 일을 한 번에 만들어 둬요 (앱을 안 연 날에도 리마인더·알람·달력에 보이도록).
 */
@Entity(tableName = "routines")
data class Routine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val categoryId: Long? = null,
    val days: Int = ALL_DAYS,
    /** 알람 시각 (하루 중 몇 분째), null이면 시간 없음 */
    val alarmMinute: Int? = null,
    val startDay: Long = LocalDate.now().toEpochDay(),
    val createdAt: Long = System.currentTimeMillis(),
    /** 마지막 날 (포함) */
    val endDay: Long = LocalDate.now().plusMonths(1).toEpochDay(),
) {
    /** 마지막 날이 지났는지 */
    fun endedBy(today: LocalDate): Boolean = endDay < today.toEpochDay()

    /** 끝나기까지 남은 날 (오늘이 마지막 날이면 0). 끝났으면 음수 */
    fun daysLeft(today: LocalDate): Long = endDay - today.toEpochDay()

    /** 끝나기 7일 안쪽 (아직 안 끝남) */
    fun endingSoon(today: LocalDate): Boolean = daysLeft(today) in 0..SOON_DAYS

    fun runsOn(date: LocalDate): Boolean =
        date.toEpochDay() in startDay..endDay && (days shr (date.dayOfWeek.value - 1)) and 1 == 1

    companion object {
        const val ALL_DAYS = 0b1111111
        const val WEEKDAYS = 0b0011111
        const val WEEKEND = 0b1100000

        /** 기간은 시작일부터 최대 3개월까지 */
        const val MAX_MONTHS = 3L
        fun maxEnd(start: LocalDate): LocalDate = start.plusMonths(MAX_MONTHS).minusDays(1)

        /** 끝나기 며칠 전부터 '+3개월' 버튼과 ☰ 점을 보여 줄지 */
        const val SOON_DAYS = 7L
    }
}

/** 루틴을 그날 한 번 넣었다는 기록 (지운 할 일이 다시 생기지 않게) */
@Entity(tableName = "routine_log", primaryKeys = ["routineId", "day"])
data class RoutineLog(val routineId: Long, val day: Long)

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routines ORDER BY createdAt")
    fun getRoutines(): Flow<List<Routine>>

    @Query("SELECT * FROM routines")
    suspend fun allRoutines(): List<Routine>

    @Insert
    suspend fun insertRoutine(routine: Routine): Long

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteRoutineRow(id: Long)

    /** 기간 바꾸기 (+3개월 늘리기, 끝난 루틴 다시 시작) */
    @Query("UPDATE routines SET startDay = :startDay, endDay = :endDay WHERE id = :id")
    suspend fun setRange(id: Long, startDay: Long, endDay: Long)

    @Query("DELETE FROM routine_log WHERE routineId = :id")
    suspend fun deleteLogs(id: Long)

    /** 오늘을 포함해 앞으로 남은 안 끝낸 할 일 수 (지우기 확인 창용) */
    @Query("SELECT COUNT(*) FROM todos WHERE routineId = :id AND isDone = 0 AND date >= :fromDay")
    suspend fun countOpenFrom(id: Long, fromDay: Long): Int

    /** 오늘을 포함해 앞으로 남은 안 끝낸 할 일 (루틴을 지울 때 같이 지울 것) */
    @Query("SELECT * FROM todos WHERE routineId = :id AND isDone = 0 AND date >= :fromDay")
    suspend fun openTodosFrom(id: Long, fromDay: Long): List<Todo>

    @Query("DELETE FROM subtasks WHERE todoId IN (SELECT id FROM todos WHERE routineId = :id AND isDone = 0 AND date >= :fromDay)")
    suspend fun deleteOpenSubtasksFrom(id: Long, fromDay: Long)

    @Query("DELETE FROM todos WHERE routineId = :id AND isDone = 0 AND date >= :fromDay")
    suspend fun deleteOpenTodosFrom(id: Long, fromDay: Long)

    /** 루틴 지우기: 지난 할 일과 끝낸 할 일은 남기고, 오늘을 포함해 앞으로 남은 안 끝낸 할 일은 같이 지워요 */
    @Transaction
    suspend fun deleteRoutine(id: Long, today: LocalDate) {
        deleteOpenSubtasksFrom(id, today.toEpochDay())
        deleteOpenTodosFrom(id, today.toEpochDay())
        deleteLogs(id)
        deleteRoutineRow(id)
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun log(entry: RoutineLog): Long

    @Insert
    suspend fun insertTodo(todo: Todo): Long

    /**
     * 루틴의 기간 중 [from]부터 끝날까지 아직 넣지 않은 날의 할 일을 넣어요. 넣은 할 일 목록을 돌려줘요 (알람 걸기용).
     * 한 번 넣은 날은 기록(routine_log)이 남아서, 사용자가 지운 할 일은 다시 생기지 않아요.
     */
    @Transaction
    suspend fun fillRoutine(r: Routine, from: LocalDate): List<Todo> {
        val made = mutableListOf<Todo>()
        var date = maxOf(from, LocalDate.ofEpochDay(r.startDay))
        val end = LocalDate.ofEpochDay(r.endDay)
        val base = System.currentTimeMillis()
        while (!date.isAfter(end)) {
            val day = date.toEpochDay()
            if (r.runsOn(date) && log(RoutineLog(r.id, day)) != -1L) {
                val todo = Todo(
                    title = r.title,
                    date = day,
                    categoryId = r.categoryId,
                    alarmMinute = r.alarmMinute,
                    routineId = r.id,
                    position = base + made.size,
                )
                made += todo.copy(id = insertTodo(todo))
            }
            date = date.plusDays(1)
        }
        return made
    }

    /** 모든 루틴의 오늘 이후 빈 날 채우기 (업데이트·복원 뒤 한 번 맞춰 두기용, 이미 넣은 날은 건너뛰어요) */
    @Transaction
    suspend fun fillAll(today: LocalDate): List<Todo> =
        allRoutines().filter { it.endDay >= today.toEpochDay() }.flatMap { fillRoutine(it, today) }
}
