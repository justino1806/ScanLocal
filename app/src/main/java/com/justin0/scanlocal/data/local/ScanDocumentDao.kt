package com.justin0.scanlocal.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanDocumentDao {
    @Query("SELECT * FROM scan_documents ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<ScanDocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(doc: ScanDocumentEntity): Long

    @Query("UPDATE scan_documents SET title = :title WHERE id = :id")
    suspend fun updateTitle(id: Long, title: String)

    @Query("SELECT * FROM scan_documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ScanDocumentEntity?

    @Query("DELETE FROM scan_documents WHERE id = :id")
    suspend fun deleteById(id: Long)
}