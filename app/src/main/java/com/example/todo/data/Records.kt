package com.example.todo.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * 여행 하나: 이름, 시작·끝 날짜(LocalDate.toEpochDay), 색(0~3은 정해 둔 색, 음수는 직접 만든 0xFFRRGGBB).
 * 여행 기간의 할 일·사진·일기는 따로 옮기지 않고 날짜로 묶어서 보여 줘요.
 */
@Entity(tableName = "trips")
data class Trip(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val startDay: Long,
    val endDay: Long,
    val colorIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val start: LocalDate get() = LocalDate.ofEpochDay(startDay)
    val end: LocalDate get() = LocalDate.ofEpochDay(endDay)
    val days: Int get() = (endDay - startDay + 1).toInt()
    fun contains(day: Long) = day in startDay..endDay
    fun contains(date: LocalDate) = contains(date.toEpochDay())
}

/**
 * 하루 기록(일기): 그날의 기분 이모지, 한 줄(또는 여러 줄) 글, 다녀온 장소들.
 * 장소는 줄마다 하나씩 저장해요.
 */
@Entity(tableName = "diaries")
data class Diary(
    @PrimaryKey val day: Long,
    val emoji: String? = null,
    @ColumnInfo(defaultValue = "") val text: String = "",
    @ColumnInfo(defaultValue = "") val places: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val date: LocalDate get() = LocalDate.ofEpochDay(day)
    fun placeList(): List<String> = places.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val isEmpty: Boolean get() = emoji.isNullOrEmpty() && text.isBlank() && placeList().isEmpty()
}

/**
 * 지도에 칠한 지역 하나. regionId는 지도 데이터의 id (예: "11" 서울, "32:강릉시").
 * mode가 "photo"이고 사진이 있으면 대표 사진(cover)으로 지역을 채워요. 사진은 줄마다 파일 이름 하나.
 */
@Entity(tableName = "regions")
data class RegionMark(
    @PrimaryKey val regionId: String,
    val color: Int,
    @ColumnInfo(defaultValue = "color") val mode: String = MODE_COLOR,
    @ColumnInfo(defaultValue = "") val photos: String = "",
    @ColumnInfo(defaultValue = "0") val cover: Int = 0,
    @ColumnInfo(defaultValue = "") val memo: String = "",
    val paintedAt: Long = System.currentTimeMillis(),
) {
    fun photoList(): List<String> = photos.lines().map { it.trim() }.filter { it.isNotEmpty() }
    /** 지도에 사진으로 채울 때 쓸 사진 (없으면 null → 색으로) */
    fun coverPhoto(): String? {
        if (mode != MODE_PHOTO) return null
        val list = photoList()
        return if (list.isEmpty()) null else list[cover.coerceIn(0, list.size - 1)]
    }

    companion object {
        const val MODE_COLOR = "color"
        const val MODE_PHOTO = "photo"
    }
}
