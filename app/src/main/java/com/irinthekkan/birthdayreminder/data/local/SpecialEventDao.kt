package com.irinthekkan.birthdayreminder.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.irinthekkan.birthdayreminder.data.model.SpecialEvent
import kotlinx.coroutines.flow.Flow

@Dao
interface SpecialEventDao {

    @Query("SELECT * FROM special_events ORDER BY month ASC, day ASC, name COLLATE NOCASE ASC")
    fun observeAllEvents(): Flow<List<SpecialEvent>>

    @Query("SELECT * FROM special_events ORDER BY month ASC, day ASC, name COLLATE NOCASE ASC")
    suspend fun getAllEvents(): List<SpecialEvent>

    @Query("SELECT * FROM special_events WHERE id = :id LIMIT 1")
    suspend fun getEventById(id: Long): SpecialEvent?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: SpecialEvent): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<SpecialEvent>)

    @Update
    suspend fun update(event: SpecialEvent)

    @Delete
    suspend fun delete(event: SpecialEvent)

    @Query("DELETE FROM special_events")
    suspend fun deleteAll()
}
