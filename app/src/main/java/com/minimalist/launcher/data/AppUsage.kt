package com.minimalist.launcher.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_usage")
data class AppUsage(
    @PrimaryKey val packageName: String,
    val lastUsed: Long = System.currentTimeMillis(),
    val launchCount: Int = 0,
    val totalTimeMs: Long = 0
)