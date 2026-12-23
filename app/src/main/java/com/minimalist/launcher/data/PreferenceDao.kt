package com.minimalist.launcher.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface PreferenceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pref: Preference)

    @Update
    suspend fun update(pref: Preference)

    @Query("SELECT * FROM preferences WHERE key = :key")
    fun getByKey(key: String): LiveData<Preference?>

    @Query("SELECT * FROM preferences")
    fun getAll(): LiveData<List<Preference>>

    @Query("DELETE FROM preferences WHERE key = :key")
    suspend fun delete(key: String)
}