package com.atuy.scomb.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(tableName = "bulletin_state")
data class BulletinState(
    @PrimaryKey val bulletinId: String,
    val isRead: Boolean = false,
    val isLiked: Boolean = false
)

@Dao
interface BulletinStateDao {
    @Query("SELECT * FROM bulletin_state")
    suspend fun getAll(): List<BulletinState>

    @Query("SELECT * FROM bulletin_state WHERE bulletinId = :id")
    suspend fun get(id: String): BulletinState?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(state: BulletinState)

    @Query("DELETE FROM bulletin_state")
    suspend fun clear()
}
