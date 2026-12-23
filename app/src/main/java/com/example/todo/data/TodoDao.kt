package com.example.todo.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** DAO(Data Access Object): DB에 무엇을 묻고 무엇을 바꿀지 정의하는 곳 */
@Dao
interface TodoDao {

    // ── 할 일 ──

    /** 특정 날짜의 할 일. Flow라서 DB가 바뀌면 화면이 자동으로 갱신됩니다. 정렬은 ViewModel에서. */
    @Query("SELECT * FROM todos WHERE date = :date AND calendarOnly = 0 AND archived = 0")
    fun getTodosByDate(date: Long): Flow<List<Todo>>

    /** 기간 안의 모든 할 일 (달력의 날짜별 동그라미용) */
    @Query("SELECT * FROM todos WHERE date BETWEEN :from AND :to AND calendarOnly = 0 AND archived = 0")
    fun getTodosBetween(from: Long, to: Long): Flow<List<Todo>>

    /** 기간 안의 캘린더 전용 일정 (캘린더를 할 일과 따로 쓸 때) */
    @Query("SELECT * FROM todos WHERE date BETWEEN :from AND :to AND calendarOnly = 1 AND archived = 0")
    fun getCalendarItemsBetween(from: Long, to: Long): Flow<List<Todo>>

    /** 0.5.24 보관함: 날짜 없이 모아 둔 할 일 (끝낸 것은 아래로) */
    @Query("SELECT * FROM todos WHERE archived = 1 ORDER BY isDone, position, id")
    fun getArchived(): Flow<List<Todo>>

    /**
     * 0.5.24 밀린 할 일: 기간 안에서 끝내지 않은 할 일.
     * 루틴·축구 경기·캘린더 전용 일정·보관함은 빼요.
     */
    @Query(
        "SELECT * FROM todos WHERE date BETWEEN :from AND :to AND isDone = 0 AND calendarOnly = 0 AND archived = 0 " +
            "AND routineId IS NULL AND id NOT IN (SELECT todoId FROM matches) ORDER BY date, position, id",
    )
    fun getOverdue(from: Long, to: Long): Flow<List<Todo>>

    /** 밀린 할 일 중 :before보다 더 오래된 것의 개수 */
    @Query(
        "SELECT COUNT(*) FROM todos WHERE date < :before AND isDone = 0 AND calendarOnly = 0 AND archived = 0 " +
            "AND routineId IS NULL AND id NOT IN (SELECT todoId FROM matches)",
    )
    fun countOverdueBefore(before: Long): Flow<Int>

    @Query("SELECT * FROM todos WHERE id = :id")
    suspend fun getTodo(id: Long): Todo?

    /** 알람이 있는 할 일 (폰을 다시 켰을 때 알람 다시 걸기용) */
    @Query("SELECT * FROM todos WHERE alarmMinute IS NOT NULL AND date >= :fromDate AND archived = 0")
    suspend fun getTodosWithAlarm(fromDate: Long): List<Todo>

    @Insert
    suspend fun insert(todo: Todo): Long

    @Update
    suspend fun update(todo: Todo)

    @Delete
    suspend fun delete(todo: Todo)

    // ── 하위 할 일 ──

    /** 그날 할 일들에 붙은 하위 할 일 전부 */
    @Query(
        "SELECT s.* FROM subtasks s JOIN todos t ON s.todoId = t.id " +
            "WHERE t.date = :date ORDER BY s.position, s.id",
    )
    fun getSubtasksByDate(date: Long): Flow<List<Subtask>>

    @Query("SELECT * FROM subtasks WHERE todoId = :todoId ORDER BY position, id")
    suspend fun getSubtasksOf(todoId: Long): List<Subtask>

    @Insert
    suspend fun insertSubtask(subtask: Subtask)

    @Update
    suspend fun updateSubtask(subtask: Subtask)

    @Delete
    suspend fun deleteSubtask(subtask: Subtask)

    @Query("DELETE FROM subtasks WHERE todoId = :todoId")
    suspend fun deleteSubtasksOf(todoId: Long)

    /** 그날 가장 위 순서 (중요 표시하면 그보다 위로) */
    @Query("SELECT MIN(position) FROM todos WHERE date = :date AND archived = 0")
    suspend fun minPosition(date: Long): Long?

    @Query("UPDATE todos SET position = :position WHERE id = :id")
    suspend fun setPosition(id: Long, position: Long)

    @Query("UPDATE todos SET categoryId = :categoryId WHERE id = :id")
    suspend fun setCategoryOf(id: Long, categoryId: Long?)

    /** 꾹 눌러 옮긴 뒤: 보이는 순서대로 0, 1, 2 … 를 매기고, 옮긴 할 일의 카테고리를 바꿔요. */
    @Transaction
    suspend fun reorder(orderedIds: List<Long>, movedId: Long, categoryId: Long?) {
        setCategoryOf(movedId, categoryId)
        orderedIds.forEachIndexed { i, id -> setPosition(id, i.toLong()) }
    }

    /** 할 일을 지우면 하위 할 일도 같이 지웁니다. */
    @Transaction
    suspend fun deleteTodoWithSubtasks(todo: Todo) {
        deleteSubtasksOf(todo.id)
        delete(todo)
    }

    /** 할 일을 다른 날에 복사 (하위 할 일은 체크를 풀고 같이 복사) */
    @Transaction
    suspend fun copyTodo(todo: Todo, newTodo: Todo): Long {
        val newId = insert(newTodo)
        getSubtasksOf(todo.id).forEach { s ->
            insertSubtask(Subtask(todoId = newId, title = s.title, isDone = false, position = s.position))
        }
        return newId
    }

    // ── 카테고리 ──

    @Query("SELECT * FROM categories ORDER BY id")
    fun getCategories(): Flow<List<Category>>

    @Query("SELECT categoryId, COUNT(*) AS count FROM todos WHERE categoryId IS NOT NULL GROUP BY categoryId")
    fun getCategoryCounts(): Flow<List<CategoryCount>>

    @Insert
    suspend fun insertCategory(category: Category)

    /** 카테고리 이름·색 고치기 (할 일은 id로 이어져 있어서 그대로 따라가요) */
    @Query("UPDATE categories SET name = :name, colorIndex = :colorIndex WHERE id = :id")
    suspend fun updateCategory(id: Long, name: String, colorIndex: Int)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryRow(id: Long)

    @Query("UPDATE todos SET categoryId = NULL WHERE categoryId = :id")
    suspend fun clearCategory(id: Long)

    /** 카테고리를 지우면 그 할 일들은 "분류 없음"이 됩니다. */
    @Transaction
    suspend fun deleteCategory(id: Long) {
        clearCategory(id)
        deleteCategoryRow(id)
    }
}
