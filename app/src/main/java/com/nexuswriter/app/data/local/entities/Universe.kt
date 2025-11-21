package com.nexuswriter.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "universes")
data class Universe(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val themeColorHex: String,
    val localCoverPath: String?
)
