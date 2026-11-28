package com.example.antivirusingithub

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ScanUiState {
    object Loading : ScanUiState
    data class Success(val scanResults: List<ScanResult>, val isScanning: Boolean = false) : ScanUiState
    data class Error(val message: String) : ScanUiState
    object Empty : ScanUiState
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow<ScanUiState>(ScanUiState.Loading)
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    private val database = AppDatabase.getDatabase(application)

    init {
        loadCachedOrScan()
    }

    fun loadCachedOrScan() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = ScanUiState.Loading
            try {
                val cachedEntities = database.scanCacheDao().getAllCaches()
                if (cachedEntities.isNotEmpty()) {
                    val context = getApplication<Application>()
                    val pm = context.packageManager
                    val results = cachedEntities.map { entity ->
                        val isSystemApp = try {
                            val appInfo = pm.getApplicationInfo(entity.packageName, 0)
                            ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) ||
                            ((appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0) ||
                            (entity.packageName == context.packageName)
                        } catch (e: Exception) {
                            entity.packageName == context.packageName
                        }

                        ScanResult(
                            packageName = entity.packageName,
                            appName = getAppName(context, entity.packageName),
                            riskScore = entity.riskScore,
                            threatSummary = entity.threatSummary,
                            signatureReasons = entity.signatureReasons.split("||").filter { it.isNotBlank() },
                            manifestReasons = entity.manifestReasons.split("||").filter { it.isNotBlank() },
                            heuristicReasons = entity.heuristicReasons.split("||").filter { it.isNotBlank() },
                            isThreat = entity.isThreat,
                            isSystemApp = isSystemApp
                        )
                    }.sortedByDescending { it.riskScore }
                    _uiState.value = ScanUiState.Success(results)
                } else {
                    runFullScan()
                }
            } catch (e: Exception) {
                _uiState.value = ScanUiState.Error("Failed to load scan data: ${e.message}")
            }
        }
    }

    fun runFullScan() {
        viewModelScope.launch(Dispatchers.IO) {
            val currentState = _uiState.value
            if (currentState is ScanUiState.Success) {
                _uiState.value = currentState.copy(isScanning = true)
            } else {
                _uiState.value = ScanUiState.Loading
            }

            try {
                val results = ScannerEngine.scanAllInstalledApps(getApplication(), database)
                if (results.isEmpty()) {
                    _uiState.value = ScanUiState.Empty
                } else {
                    _uiState.value = ScanUiState.Success(results, isScanning = false)
                }
            } catch (e: Exception) {
                _uiState.value = ScanUiState.Error("Scan failed: ${e.message}")
            }
        }
    }

    private fun getAppName(context: android.content.Context, packageName: String): String {
        return try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        } catch (e: Exception) {
            packageName
        }
    }
}
