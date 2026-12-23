package com.minimalist.launcher.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppUsageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(usage: AppUsage)

    @Update
    suspend fun update(usage: AppUsage)

    @Query("SELECT * FROM app_usage WHERE packageName = :packageName")
    fun getByPackageName(packageName: String): LiveData<AppUsage?>

    @Query("SELECT * FROM app_usage ORDER BY lastUsed DESC LIMIT :limit")
    fun getRecentApps(limit: Int): LiveData<List<AppUsage>>

    @Query("SELECT * FROM app_usage ORDER BY launchCount DESC LIMIT :limit")
    fun getMostUsedApps(limit: Int): LiveData<List<AppUsage>>

    @Query("DELETE FROM app_usage WHERE lastUsed < :threshold")
    suspend fun deleteOldEntries(threshold: Long)
}