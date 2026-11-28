package com.example.antivirusingithub

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_cache")
data class ScanCacheEntity(
    @PrimaryKey
    val packageName: String,
    val sha256Hash: String,
    val riskScore: Int,
    val threatSummary: String,
    val signatureReasons: String,
    val manifestReasons: String,
    val heuristicReasons: String,
    val isThreat: Boolean,
    val timestamp: Long
)
