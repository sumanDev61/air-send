package com.samant.airsend.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransferHistoryDao {
    @Query("SELECT * FROM transfer_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<TransferHistoryEntity>>

    @Query("SELECT * FROM transfer_history WHERE id = :id")
    suspend fun getHistoryById(id: Long): TransferHistoryEntity?

    @Query("SELECT * FROM transfer_history WHERE transferId = :transferId")
    suspend fun getHistoryByTransferId(transferId: String): List<TransferHistoryEntity>

    @Query("SELECT * FROM transfer_history WHERE direction = :direction ORDER BY timestamp DESC")
    fun getHistoryByDirection(direction: com.samant.airsend.domain.model.TransferDirection): Flow<List<TransferHistoryEntity>>

    @Query("SELECT * FROM transfer_history WHERE fileName LIKE :query OR deviceName LIKE :query ORDER BY timestamp DESC")
    fun searchHistory(query: String): Flow<List<TransferHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: TransferHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllHistory(history: List<TransferHistoryEntity>)

    @Update
    suspend fun updateHistory(history: TransferHistoryEntity)

    @Query("DELETE FROM transfer_history WHERE id = :id")
    suspend fun deleteHistory(id: Long)

    @Query("DELETE FROM transfer_history")
    suspend fun clearAllHistory()

    @Query("SELECT COUNT(*) FROM transfer_history")
    suspend fun getHistoryCount(): Int

    @Query("SELECT SUM(fileSize) FROM transfer_history WHERE direction = :direction")
    suspend fun getTotalBytesTransferred(direction: com.samant.airsend.domain.model.TransferDirection): Long?
}
