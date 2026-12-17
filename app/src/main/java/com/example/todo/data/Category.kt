package com.example.todo.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 사용자가 직접 추가·수정·삭제하는 카테고리.
 * colorIndex는 색 값이에요. 0~6 은 정해 둔 7가지 색 중 몇 번째인지,
 * 음수는 색상 선택에서 고른 색 0xFFRRGGBB 그대로예요 (0.5.3부터, DB 구조는 그대로).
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
