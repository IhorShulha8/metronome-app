package com.example.data

import kotlinx.coroutines.flow.Flow

class MetronomeRepository(private val dao: MetronomeDao) {
    val allSinglePresets: Flow<List<SinglePreset>> = dao.getAllSinglePresets()
    val allChainPresets: Flow<List<ChainPreset>> = dao.getAllChainPresets()

    suspend fun insertSinglePreset(preset: SinglePreset) {
        dao.insertSinglePreset(preset)
    }

    suspend fun deleteSinglePreset(id: Int) {
        dao.deleteSinglePresetById(id)
    }

    suspend fun insertChainPreset(preset: ChainPreset) {
        dao.insertChainPreset(preset)
    }

    suspend fun deleteChainPreset(id: Int) {
        dao.deleteChainPresetById(id)
    }
}
