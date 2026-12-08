package com.example.todo.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** 하위 할 일: 할 일(todoId) 아래에 붙는 작은 체크 목록 한 줄. 할 일을 지우면 같이 지워져요. */
@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = Todo::class,
            parentColumns = ["id"],
            childColumns = ["todoId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("todoId")],
)
data class Subtask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val todoId: Long,
    val title: String,
    val isDone: Boolean = false,
    val position: Long = System.currentTimeMillis(),
)
