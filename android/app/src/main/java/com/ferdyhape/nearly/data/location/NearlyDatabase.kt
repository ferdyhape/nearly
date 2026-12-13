package com.ferdyhape.nearly.data.location

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

/** One position waiting to be sent (PRD 02 F6). Deleted once the backend has it. */
@Entity(tableName = "pending_points")
data class PendingPoint(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val latitude: Double,
    val longitude: Double,
    val accuracyM: Float,
    val recordedAtMillis: Long,
    val batteryPct: Int? = null,
    val lastUsedAtMillis: Long? = null,
)

@Dao
interface PendingPointDao {
    @Insert
    suspend fun insert(point: PendingPoint)

    @Query("SELECT * FROM pending_points ORDER BY recordedAtMillis ASC LIMIT :limit")
    suspend fun oldest(limit: Int): List<PendingPoint>

    @Query("DELETE FROM pending_points WHERE id IN (:ids)")
    suspend fun delete(ids: List<Long>)

    @Query("DELETE FROM pending_points")
    suspend fun clear()
}

@Database(entities = [PendingPoint::class], version = 3, exportSchema = false)
abstract class NearlyDatabase : RoomDatabase() {
    abstract fun pendingPointDao(): PendingPointDao
}
