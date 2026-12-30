package com.justin0.scanlocal.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_documents")
data class ScanDocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val filePath: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val createdAtEpochMs: Long
)