package ru.course.cityservices.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Очередь состоит из строк requests с sync != SYNCED. */
@Entity(
    tableName = "requests",
    indices = [
        Index("owner_id", "created_at"),
        Index("owner_id", "server_id", unique = true),
    ],
)
internal data class RequestRow(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "owner_id") val ownerId: String,
    @ColumnInfo(name = "service_id") val serviceId: Long,
    val comment: String,
    val address: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    val status: String,
    val sync: String,
    @ColumnInfo(name = "server_id") val serverId: Long?,
    @ColumnInfo(name = "confirmed_at") val confirmedAt: Long?,
)

@Entity(
    tableName = "notices",
    indices = [Index("owner_id", "created_at"), Index("request_id")],
    foreignKeys = [
        ForeignKey(
            entity = RequestRow::class,
            parentColumns = ["id"],
            childColumns = ["request_id"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
)
internal data class NoticeRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "owner_id") val ownerId: String,
    @ColumnInfo(name = "request_id") val requestId: String,
    @ColumnInfo(name = "service_id") val serviceId: Long,
    val text: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "is_read") val isRead: Boolean = false,
)

/** Независимый журнал имитатора сервера, сохраняемый между запусками. */
@Entity(
    tableName = "server_requests",
    indices = [Index("owner_id", "client_id", unique = true)],
)
internal data class ServerRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "owner_id") val ownerId: String,
    @ColumnInfo(name = "client_id") val clientId: String,
    @ColumnInfo(name = "service_id") val serviceId: Long,
    val comment: String,
    val address: String,
    @ColumnInfo(name = "accepted_at") val acceptedAt: Long,
    val status: String,
)
