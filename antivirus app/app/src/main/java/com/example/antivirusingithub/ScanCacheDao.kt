package com.example.antivirusingithub

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ScanCacheDao {
    @Query("SELECT * FROM scan_cache WHERE packageName = :packageName")
    suspend fun getCacheForPackage(packageName: String): ScanCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCache(cache: ScanCacheEntity)

    @Query("SELECT * FROM scan_cache")
    suspend fun getAllCaches(): List<ScanCacheEntity>

    @Query("DELETE FROM scan_cache WHERE packageName = :packageName")
    suspend fun deleteCache(packageName: String)
}
