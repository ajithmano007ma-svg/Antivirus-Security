package com.example.antivirusingithub

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class PackageScanWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val KEY_PACKAGE_NAME = "package_name"
        const val CHANNEL_ID = "security_alerts_channel"
        const val NOTIFICATION_ID = 1001
    }

    override suspend fun doWork(): Result {
        val packageName = inputData.getString(KEY_PACKAGE_NAME) ?: return Result.failure()

        val scanResult = ScannerEngine.scanPackage(applicationContext, packageName)

        if (scanResult.isThreat || scanResult.riskScore >= 70) {
            postSecurityAlertNotification(scanResult)
        }

        return Result.success()
    }

    private fun postSecurityAlertNotification(scanResult: ScanResult) {
        val context = applicationContext
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Security Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts for high-risk installed or updated apps"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("scan_result_package", scanResult.packageName)
            putExtra("scan_result_score", scanResult.riskScore)
            putExtra("scan_result_summary", scanResult.threatSummary)
        }

        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            scanResult.packageName.hashCode(),
            intent,
            pendingIntentFlags
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Security Alert: Threat Detected in ${scanResult.appName}")
            .setContentText("Risk Score: ${scanResult.riskScore}/100. ${scanResult.threatSummary}")
            .setStyle(NotificationCompat.BigTextStyle().bigText("App: ${scanResult.appName} (${scanResult.packageName})\nRisk Score: ${scanResult.riskScore}/100\nDetails: ${scanResult.threatSummary}"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(NOTIFICATION_ID + scanResult.packageName.hashCode(), notification)
    }
}
