package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MetronomeDao {
    @Query("SELECT * FROM single_presets ORDER BY timestamp DESC")
    fun getAllSinglePresets(): Flow<List<SinglePreset>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSinglePreset(preset: SinglePreset)

    @Query("DELETE FROM single_presets WHERE id = :id")
    suspend fun deleteSinglePresetById(id: Int)

    @Query("SELECT * FROM chain_presets ORDER BY timestamp DESC")
    fun getAllChainPresets(): Flow<List<ChainPreset>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChainPreset(preset: ChainPreset)

    @Query("DELETE FROM chain_presets WHERE id = :id")
    suspend fun deleteChainPresetById(id: Int)
}
