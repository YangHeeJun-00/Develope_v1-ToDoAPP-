package com.example.todo.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** 여행·일기·지도 기록용 DAO */
@Dao
interface RecordDao {

    // ── 여행 ──

    @Query("SELECT * FROM trips ORDER BY startDay, id")
    fun getTrips(): Flow<List<Trip>>

    @Insert
    suspend fun insertTrip(trip: Trip): Long

    @Query("DELETE FROM trips WHERE id = :id")
    suspend fun deleteTripRow(id: Long)

    @Query("UPDATE todos SET tripId = NULL WHERE tripId = :id")
    suspend fun clearTrip(id: Long)

    /** 여행을 지워도 할 일·일기·사진은 그대로 남아요. 준비할 일에 붙은 여행 표시만 지워요. */
    @Transaction
    suspend fun deleteTrip(id: Long) {
        clearTrip(id)
        deleteTripRow(id)
    }

    /** 여행 모아보기용: 기간 안의 할 일 + 그 여행의 준비할 일 */
    @Query("SELECT * FROM todos WHERE calendarOnly = 0 AND archived = 0 AND ((date BETWEEN :from AND :to) OR tripId = :tripId) ORDER BY date, createdAt")
    fun getTripTodos(tripId: Long, from: Long, to: Long): Flow<List<Todo>>

    // ── 일기 ──

    @Query("SELECT * FROM diaries")
    fun getDiaries(): Flow<List<Diary>>

    @Upsert
    suspend fun upsertDiary(diary: Diary)

    @Query("DELETE FROM diaries WHERE day = :day")
    suspend fun deleteDiary(day: Long)

    // ── 지도 ──

    @Query("SELECT * FROM regions")
    fun getRegions(): Flow<List<RegionMark>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putRegion(mark: RegionMark)

    @Query("DELETE FROM regions WHERE regionId = :id")
    suspend fun deleteRegion(id: String)
}
