package com.nexuswriter.app.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "books",
    foreignKeys = [
        ForeignKey(
            entity = Universe::class,
            parentColumns = ["id"],
            childColumns = ["universeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("universeId")]
)
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val universeId: Int,
    val title: String,
    val synopsis: String,
    val localCoverPath: String?,
    val status: String, // "Draft", "Published", "Completed"
    val lastUpdated: Long,
    val targetWordCount: Int = 50000
)
