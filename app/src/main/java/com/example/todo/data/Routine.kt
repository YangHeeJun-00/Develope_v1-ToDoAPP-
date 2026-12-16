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
 * 루틴(반복 할 일): 정한 요일마다 같은 할 일을 그날 목록에 넣어 줘요.
 * [days]는 요일 비트 (월=1, 화=2, 수=4 … 일=64). [startDay]부터 만들어요.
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
) {
    fun runsOn(date: LocalDate): Boolean =
        date.toEpochDay() >= startDay && (days shr (date.dayOfWeek.value - 1)) and 1 == 1

    companion object {
        const val ALL_DAYS = 0b1111111
        const val WEEKDAYS = 0b0011111
        const val WEEKEND = 0b1100000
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

    @Query("DELETE FROM routine_log WHERE routineId = :id")
    suspend fun deleteLogs(id: Long)

    /** 루틴을 지워도 이미 만들어진 할 일은 남겨 둬요 */
    @Transaction
    suspend fun deleteRoutine(id: Long) {
        deleteLogs(id)
        deleteRoutineRow(id)
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun log(entry: RoutineLog): Long

    @Insert
    suspend fun insertTodo(todo: Todo): Long

    /** 그날 아직 넣지 않은 루틴들을 할 일로 넣어요. 넣은 할 일 목록을 돌려줘요 (알람 걸기용) */
    @Transaction
    suspend fun fillDay(date: LocalDate): List<Todo> {
        val day = date.toEpochDay()
        val made = mutableListOf<Todo>()
        allRoutines().filter { it.runsOn(date) }.forEach { r ->
            if (log(RoutineLog(r.id, day)) != -1L) {
                val todo = Todo(
                    title = r.title,
                    date = day,
                    categoryId = r.categoryId,
                    alarmMinute = r.alarmMinute,
                    routineId = r.id,
                    position = System.currentTimeMillis() + made.size,
                )
                made += todo.copy(id = insertTodo(todo))
            }
        }
        return made
    }
}
