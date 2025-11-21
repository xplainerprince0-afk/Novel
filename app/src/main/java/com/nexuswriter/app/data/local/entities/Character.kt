package com.nexuswriter.app.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "characters",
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
data class Character(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val universeId: Int,
    val name: String,
    val role: String, // "Protagonist", "Antagonist", "Support"
    val bio: String,
    val localImagePath: String?
)
