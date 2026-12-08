package com.example.todo.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 사용자가 직접 추가·삭제하는 카테고리.
 * colorIndex는 시안마다 정해 둔 7가지 색 중 몇 번째인지(0~6)입니다.
 */
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorIndex: Int,
)

/** 카테고리별 할 일 개수 (설정 > 카테고리 관리의 "할 일 N개") */
data class CategoryCount(val categoryId: Long, val count: Int)

/** 날짜별 전체·완료 개수 (주간 줄의 점/막대) */
data class DayStat(val date: Long, val total: Int, val done: Int)
