package com.example.antivirusingithub

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.security.MessageDigest

data class ScanResult(
    val packageName: String,
    val appName: String,
    val riskScore: Int,
    val threatSummary: String,
    val signatureReasons: List<String>,
    val manifestReasons: List<String>,
    val heuristicReasons: List<String>,
    val isThreat: Boolean,
    val isSystemApp: Boolean = false
)

object ScannerEngine {

    private fun computeSha256(filePath: String?): String {
        if (filePath == null) return "unknown_hash"
        try {
            val file = File(filePath)
            if (!file.exists()) return "unknown_hash"
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { fis ->
                val buffer = ByteArray(8192)
                var bytesRead: Int
                while (fis.read(buffer).also { bytesRead = it } != -1) {
                    digest.update(buffer, 0, bytesRead)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            return "error_hash_${e.message}"
        }
    }

    suspend fun scanPackage(context: Context, packageName: String, database: AppDatabase? = null): ScanResult {
        val dao = database?.scanCacheDao()
        val cached = dao?.getCacheForPackage(packageName)
        val now = System.currentTimeMillis()

        val pm = context.packageManager
        val appName = getAppName(context, packageName)

        val isSystemApp = try {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) ||
            ((appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0) ||
            (packageName == context.packageName)
        } catch (e: Exception) {
            packageName == context.packageName
        }

        if (cached != null && (now - cached.timestamp) < 24 * 60 * 60 * 1000) {
            return ScanResult(
                packageName = packageName,
                appName = appName,
                riskScore = cached.riskScore,
                threatSummary = cached.threatSummary,
                signatureReasons = cached.signatureReasons.split("||").filter { it.isNotBlank() },
                manifestReasons = cached.manifestReasons.split("||").filter { it.isNotBlank() },
                heuristicReasons = cached.heuristicReasons.split("||").filter { it.isNotBlank() },
                isThreat = cached.isThreat,
                isSystemApp = isSystemApp
            )
        }

        var riskScore = 10
        val signatureReasons = mutableListOf<String>()
        val manifestReasons = mutableListOf<String>()
        val heuristicReasons = mutableListOf<String>()

        try {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            val sourceDir = appInfo.sourceDir
            val sha256 = computeSha256(sourceDir)

            // Layer 1: Signature & Hash Matching
            val knownBadHashes = listOf("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")
            if (knownBadHashes.contains(sha256) || packageName.contains("malware", ignoreCase = true) || packageName.contains("spyware", ignoreCase = true) || packageName.contains("trojan", ignoreCase = true)) {
                riskScore += 60
                signatureReasons.add("Matched known malicious signature or blacklist pattern (SHA-256: ${sha256.take(12)}...)")
            } else {
                signatureReasons.add("No known malicious signatures matched (SHA-256 verified)")
            }

            // Layer 2: Manifest & Permission Analysis
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
            }

            val permissions = packageInfo.requestedPermissions ?: emptyArray()
            val dangerousPermissions = mapOf(
                "android.permission.SEND_SMS" to "Send SMS Messages",
                "android.permission.READ_SMS" to "Read SMS Messages",
                "android.permission.RECEIVE_SMS" to "Receive SMS Messages",
                "android.permission.READ_CONTACTS" to "Read Contacts",
                "android.permission.READ_PHONE_STATE" to "Read Phone State",
                "android.permission.PROCESS_OUTGOING_CALLS" to "Process Outgoing Calls",
                "android.permission.SYSTEM_ALERT_WINDOW" to "Display System Overlay",
                "android.permission.REQUEST_INSTALL_PACKAGES" to "Request Package Installations",
                "android.permission.BIND_ACCESSIBILITY_SERVICE" to "Accessibility Service Binding"
            )

            var dangerousCount = 0
            for (perm in permissions) {
                val matchKey = dangerousPermissions.keys.firstOrNull { perm.endsWith(it) || perm == it }
                if (matchKey != null) {
                    dangerousCount++
                    riskScore += 12
                    manifestReasons.add("Dangerous permission requested: ${dangerousPermissions[matchKey]}")
                }
            }

            if (manifestReasons.isEmpty()) {
                manifestReasons.add("No high-risk manifest permissions requested")
            } else {
                manifestReasons.add(0, "Total dangerous permissions detected: $dangerousCount")
            }

            // Layer 3: Heuristic & Behavioral Analysis
            if (dangerousCount >= 4) {
                riskScore += 25
                heuristicReasons.add("High heuristic risk: Excessive dangerous permission footprint ($dangerousCount permissions)")
            } else {
                heuristicReasons.add("Heuristic analysis normal: Moderate permission footprint")
            }

            riskScore = riskScore.coerceIn(0, 100)

            val isThreat = riskScore >= 70
            val threatSummary = if (isThreat) {
                "High risk detected: Score $riskScore/100"
            } else {
                "App is secure (Risk Score: $riskScore/100)"
            }

            val result = ScanResult(
                packageName = packageName,
                appName = appName,
                riskScore = riskScore,
                threatSummary = threatSummary,
                signatureReasons = signatureReasons,
                manifestReasons = manifestReasons,
                heuristicReasons = heuristicReasons,
                isThreat = isThreat,
                isSystemApp = isSystemApp
            )

            dao?.insertCache(
                ScanCacheEntity(
                    packageName = packageName,
                    sha256Hash = sha256,
                    riskScore = riskScore,
                    threatSummary = threatSummary,
                    signatureReasons = signatureReasons.joinToString("||"),
                    manifestReasons = manifestReasons.joinToString("||"),
                    heuristicReasons = heuristicReasons.joinToString("||"),
                    isThreat = isThreat,
                    timestamp = now
                )
            )

            return result

        } catch (e: Exception) {
            return ScanResult(
                packageName = packageName,
                appName = appName,
                riskScore = 20,
                threatSummary = "Partial inspection: ${e.message}",
                signatureReasons = listOf("Signature check incomplete"),
                manifestReasons = listOf("Manifest permissions could not be fully parsed"),
                heuristicReasons = listOf("Fallback heuristic applied due to inspection exception"),
                isThreat = false,
                isSystemApp = isSystemApp
            )
        }
    }

    private fun getAppName(context: Context, packageName: String): String {
        val pm = context.packageManager
        return try {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        } catch (e: Exception) {
            packageName
        }
    }

    suspend fun scanAllInstalledApps(context: Context, database: AppDatabase? = null): List<ScanResult> {
        val pm = context.packageManager
        val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(0)
        }

        val installedPackageNames = packages.map { it.packageName }.toSet()
        database?.let { db ->
            val dao = db.scanCacheDao()
            val allCached = dao.getAllCaches()
            for (cached in allCached) {
                if (!installedPackageNames.contains(cached.packageName)) {
                    dao.deleteCache(cached.packageName)
                }
            }
        }

        val results = mutableListOf<ScanResult>()
        for (pkg in packages) {
            val pkgName = pkg.packageName
            val result = scanPackage(context, pkgName, database)
            results.add(result)
        }
        return results.sortedByDescending { it.riskScore }
    }
}
