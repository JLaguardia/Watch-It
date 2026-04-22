package com.prismsoft.watchit.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val durationMillis: Long,
    val orderIndex: Int
)
