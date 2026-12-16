package ru.course.cityservices.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
internal interface RequestDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(row: RequestRow): Long

    @Update
    suspend fun update(row: RequestRow)

    @Query("SELECT * FROM requests WHERE owner_id = :owner AND id = :id")
    suspend fun find(owner: String, id: String): RequestRow?

    @Query("SELECT * FROM requests WHERE owner_id = :owner ORDER BY created_at DESC, rowid DESC")
    suspend fun history(owner: String): List<RequestRow>

    @Query("SELECT * FROM requests WHERE owner_id = :owner AND sync != 'SYNCED' ORDER BY created_at")
    suspend fun outbox(owner: String): List<RequestRow>

    @Query("UPDATE requests SET sync = 'FAILED' WHERE owner_id = :owner AND sync = 'SENDING'")
    suspend fun recoverInterrupted(owner: String)

    @Insert
    suspend fun insertNotice(row: NoticeRow): Long

    @Query("SELECT * FROM notices WHERE owner_id = :owner ORDER BY created_at DESC, id DESC")
    suspend fun notices(owner: String): List<NoticeRow>

    @Query("UPDATE notices SET is_read = 1 WHERE owner_id = :owner AND (:id IS NULL OR id = :id)")
    suspend fun markRead(owner: String, id: Long?)
}

@Dao
internal interface ServerDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(row: ServerRow): Long

    @Update
    suspend fun update(rows: List<ServerRow>)

    @Query("SELECT * FROM server_requests WHERE owner_id = :owner AND client_id = :clientId")
    suspend fun find(owner: String, clientId: String): ServerRow?

    @Query("SELECT * FROM server_requests WHERE owner_id = :owner")
    suspend fun all(owner: String): List<ServerRow>
}
