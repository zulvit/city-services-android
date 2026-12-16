package ru.course.cityservices.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [RequestRow::class, NoticeRow::class, ServerRow::class],
    version = 2,
    exportSchema = true,
)
internal abstract class CityDatabase : RoomDatabase() {
    abstract fun requests(): RequestDao
    abstract fun server(): ServerDao

    companion object {
        fun open(context: Context, name: String = "city-services.db"): CityDatabase =
            Room.databaseBuilder(context.applicationContext, CityDatabase::class.java, name)
                .addMigrations(MIGRATION_1_2)
                .build()

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE requests RENAME TO requests_v1")
                db.execSQL(
                    """CREATE TABLE requests (
                       id TEXT PRIMARY KEY NOT NULL, owner_id TEXT NOT NULL, service_id INTEGER NOT NULL,
                       comment TEXT NOT NULL, address TEXT NOT NULL, created_at INTEGER NOT NULL,
                       status TEXT NOT NULL, sync TEXT NOT NULL, server_id INTEGER, confirmed_at INTEGER)"""
                )
                db.execSQL("CREATE INDEX index_requests_owner_id_created_at ON requests(owner_id,created_at)")
                db.execSQL("CREATE UNIQUE INDEX index_requests_owner_id_server_id ON requests(owner_id,server_id)")
                db.execSQL(
                    """CREATE TABLE notices (
                       id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, owner_id TEXT NOT NULL,
                       request_id TEXT NOT NULL, service_id INTEGER NOT NULL, text TEXT NOT NULL,
                       created_at INTEGER NOT NULL, is_read INTEGER NOT NULL,
                       FOREIGN KEY(request_id) REFERENCES requests(id) ON DELETE CASCADE)"""
                )
                db.execSQL("CREATE INDEX index_notices_request_id ON notices(request_id)")
                db.execSQL("CREATE INDEX index_notices_owner_id_created_at ON notices(owner_id,created_at)")
                db.execSQL(
                    """CREATE TABLE server_requests (
                       id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, owner_id TEXT NOT NULL,
                       client_id TEXT NOT NULL, service_id INTEGER NOT NULL, comment TEXT NOT NULL,
                       address TEXT NOT NULL, accepted_at INTEGER NOT NULL, status TEXT NOT NULL)"""
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX index_server_requests_owner_id_client_id ON server_requests(owner_id,client_id)"
                )

                // В исходном FakeApi номера начинались со 100001, а при тайм-ауте
                // клиент подставлял System.currentTimeMillis(). В v1 нет метки отправки.
                db.execSQL(
                    """INSERT INTO requests
                       SELECT 'v1-' || id, 'demo:' || userId, serviceId, comment, address, createdAt, status,
                           CASE WHEN id >= 1000000000000 THEN 'FAILED' ELSE 'SYNCED' END,
                           CASE WHEN id < 1000000000000 THEN id END,
                           CASE WHEN id < 1000000000000 THEN createdAt END
                       FROM requests_v1"""
                )
                db.execSQL(
                    """INSERT INTO server_requests
                       SELECT server_id, owner_id, id, service_id, comment, address, confirmed_at, status
                       FROM requests WHERE server_id IS NOT NULL"""
                )
                db.execSQL("DROP TABLE requests_v1")
            }
        }
    }
}
