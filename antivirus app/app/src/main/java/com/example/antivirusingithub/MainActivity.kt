package com.example.antivirusingithub

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.antivirusingithub.ui.theme.AntivirusInGitHubTheme

fun uninstallApp(context: android.content.Context, packageName: String, isSystemApp: Boolean = false) {
    if (packageName.isBlank()) return
    val isSystemOrSelf = isSystemApp || packageName == context.packageName || try {
        val appInfo = context.packageManager.getApplicationInfo(packageName, 0)
        ((appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0) ||
        ((appInfo.flags and android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0)
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }

    if (isSystemOrSelf) {
        Toast.makeText(context, "Cannot uninstall system or self app", Toast.LENGTH_SHORT).show()
        return
    }

    val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        e.printStackTrace()
        Toast.makeText(context, "Unable to uninstall app", Toast.LENGTH_SHORT).show()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AntivirusInGitHubTheme {
                AntivirusMainScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AntivirusMainScreen(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.runFullScan()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    // 1. Root layout is Box(modifier = Modifier.fillMaxSize())
    Box(modifier = modifier.fillMaxSize()) {
        // 2. Layer 1 (Background Image)
        Image(
            painter = painterResource(R.drawable.bg_antivirus_3d),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // 3. Layer 2 (Dark Scrim Overlay)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xE60D1527))
        )

        // 4. Layer 3 (Scrollable Foreground)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header / Title & Refresh Action
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Antivirus Security",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF8FAFC),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Real-time malware & permission inspection",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { viewModel.runFullScan() }) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Run Full Scan",
                            tint = Color(0xFF38BDF8)
                        )
                    }
                }
            }

            // Scanning progress banner if scanning
            if (uiState is ScanUiState.Success && (uiState as ScanUiState.Success).isScanning) {
                item {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFF38BDF8),
                        trackColor = Color(0xFF1E293B)
                    )
                }
            }

            // Search and Filter Bar
            if (uiState is ScanUiState.Success) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    "Search apps or package names...",
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8)
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            Icons.Rounded.Clear,
                                            contentDescription = "Clear search",
                                            tint = Color(0xFF94A3B8)
                                        )
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF38BDF8),
                                unfocusedBorderColor = Color(0x3342A5F5),
                                focusedTextColor = Color(0xFFF8FAFC),
                                unfocusedTextColor = Color(0xFFF8FAFC),
                                focusedContainerColor = Color(0x99101828),
                                unfocusedContainerColor = Color(0x99101828)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedFilter == "All",
                                onClick = { selectedFilter = "All" },
                                label = {
                                    Text(
                                        "All",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Apps,
                                        contentDescription = null,
                                        tint = if (selectedFilter == "All") Color(0xFF0F172A) else Color(0xFF38BDF8)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF38BDF8),
                                    selectedLabelColor = Color(0xFF0F172A),
                                    containerColor = Color(0x99101828),
                                    labelColor = Color(0xFFF8FAFC)
                                )
                            )
                            FilterChip(
                                selected = selectedFilter == "Threats",
                                onClick = { selectedFilter = "Threats" },
                                label = {
                                    Text(
                                        "Threats",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = if (selectedFilter == "Threats") Color(0xFFFFFFFF) else Color(0xFFEF4444)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFFEF4444),
                                    selectedLabelColor = Color(0xFFFFFFFF),
                                    containerColor = Color(0x99101828),
                                    labelColor = Color(0xFFF8FAFC)
                                )
                            )
                            FilterChip(
                                selected = selectedFilter == "Secure",
                                onClick = { selectedFilter = "Secure" },
                                label = {
                                    Text(
                                        "Secure",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (selectedFilter == "Secure") Color(0xFF0F172A) else Color(0xFF34D399)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF34D399),
                                    selectedLabelColor = Color(0xFF0F172A),
                                    containerColor = Color(0x99101828),
                                    labelColor = Color(0xFFF8FAFC)
                                )
                            )
                        }
                    }
                }
            }

            // Content State Handling
            when (val state = uiState) {
                is ScanUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(48.dp),
                                    color = Color(0xFF38BDF8),
                                    trackColor = Color(0xFF1E293B)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Scanning installed applications & analyzing threats...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                is ScanUiState.Error -> {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, Color(0x3342A5F5)),
                            colors = CardDefaults.cardColors(containerColor = Color(0x99101828))
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Rounded.Error,
                                    contentDescription = null,
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = state.message,
                                    color = Color(0xFFFEF2F2),
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { viewModel.loadCachedOrScan() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFEF4444),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(
                                        "Retry Scan",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                is ScanUiState.Empty -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF34D399),
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "No scanned applications found",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFF8FAFC),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { viewModel.runFullScan() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF38BDF8),
                                        contentColor = Color(0xFF0F172A)
                                    )
                                ) {
                                    Text(
                                        "Start Full Device Scan",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                is ScanUiState.Success -> {
                    val filteredList = state.scanResults.filter { result ->
                        val matchesSearch = result.appName.contains(searchQuery, ignoreCase = true) ||
                                result.packageName.contains(searchQuery, ignoreCase = true)
                        val matchesFilter = when (selectedFilter) {
                            "Threats" -> result.isThreat || result.riskScore >= 40
                            "Secure" -> !result.isThreat && result.riskScore < 40
                            else -> true
                        }
                        matchesSearch && matchesFilter
                    }

                    if (filteredList.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No apps match your filter criteria.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        items(filteredList, key = { it.packageName }) { result ->
                            AppScanRow(
                                result = result,
                                onAppInfoClick = {
                                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${result.packageName}")
                                    }
                                    context.startActivity(intent)
                                },
                                onUninstallClick = {
                                    if (result.packageName.isNotBlank()) {
                                        uninstallApp(context, result.packageName, result.isSystemApp)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Floating Action Button anchored at bottom-end
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .navigationBarsPadding()
        ) {
            ExtendedFloatingActionButton(
                onClick = { viewModel.runFullScan() },
                icon = {
                    Icon(
                        Icons.Rounded.Security,
                        contentDescription = null,
                        tint = Color(0xFF0F172A)
                    )
                },
                text = {
                    Text(
                        text = "Scan All Apps",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                containerColor = Color(0xFF38BDF8),
                contentColor = Color(0xFF0F172A)
            )
        }
    }
}

/**
 * App list item composable (`AppScanRow` / `ScanResultCard`).
 * Places the app status badges ("System App" / "User App" / Risk level) in a vertical column
 * directly under the app name.
 */
@Composable
fun AppScanRow(
    result: ScanResult,
    onAppInfoClick: () -> Unit,
    onUninstallClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ScanResultCard(
        result = result,
        onAppInfoClick = onAppInfoClick,
        onUninstallClick = onUninstallClick,
        modifier = modifier
    )
}

@Composable
fun ScanResultCard(
    result: ScanResult,
    onAppInfoClick: () -> Unit,
    onUninstallClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val riskColor = when {
        result.riskScore >= 70 -> Color(0xFFEF4444) // High Risk - Red
        result.riskScore >= 40 -> Color(0xFFF59E0B) // Medium Risk - Amber
        else -> Color(0xFF34D399) // Secure - Emerald
    }

    val severityLabel = when {
        result.riskScore >= 70 -> "High Risk"
        result.riskScore >= 40 -> "Medium Risk"
        else -> "Secure"
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color(0x3342A5F5)),
        colors = CardDefaults.cardColors(
            containerColor = Color(0x99101828)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Vertical column containing app title, package name, and status badges directly under app name
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = result.appName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = result.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Vertical column of status badges directly under the app name
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        // Status badge 1: App Type ("System App" / "User App")
                        val isSys = result.isSystemApp
                        val appTypeLabel = if (isSys) "System App" else "User App"
                        val appTypeBg = if (isSys) Color(0xFF3B82F6).copy(alpha = 0.2f) else Color(0xFF10B981).copy(alpha = 0.2f)
                        val appTypeTxt = if (isSys) Color(0xFF60A5FA) else Color(0xFF34D399)

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = appTypeBg
                        ) {
                            Text(
                                text = appTypeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = appTypeTxt,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        // Status badge 2: Risk level ("High Risk" / "Medium Risk" / "Secure")
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = riskColor.copy(alpha = 0.2f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (result.isThreat) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = riskColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = severityLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = riskColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Risk Score Badge on top-right
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = riskColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, riskColor.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (result.isThreat) Icons.Rounded.Warning else Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = riskColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${result.riskScore}/100",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = riskColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Threat summary & Details Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = result.threatSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFCBD5E1),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                AssistChip(
                    onClick = { expanded = !expanded },
                    label = {
                        Text(
                            text = if (expanded) "Hide Details" else "Details",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            color = Color(0xFF38BDF8)
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8)
                        )
                    },
                    border = AssistChipDefaults.assistChipBorder(
                        enabled = true,
                        borderColor = Color(0xFF38BDF8).copy(alpha = 0.4f)
                    ),
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = Color(0x99101828)
                    )
                )
            }

            // Expandable Threat Breakdown Details
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x99101828))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Threat & Permission Breakdown",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )

                    BreakdownSection(
                        title = "Signature & Hash Analysis",
                        reasons = result.signatureReasons
                    )
                    BreakdownSection(
                        title = "Manifest Permissions",
                        reasons = result.manifestReasons
                    )
                    BreakdownSection(
                        title = "DEX Heuristics",
                        reasons = result.heuristicReasons
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            if (result.isSystemApp) {
                                Toast.makeText(context, "Cannot uninstall system or self app", Toast.LENGTH_SHORT).show()
                            } else if (result.packageName.isNotBlank()) {
                                uninstallApp(context, result.packageName, result.isSystemApp)
                            }
                        },
                        enabled = !result.isSystemApp,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFEF4444),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFF334155),
                            disabledContentColor = Color(0xFF94A3B8).copy(alpha = 0.5f)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (result.isSystemApp) "System App (Protected)" else "Uninstall Threat (From Breakdown)",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFF38BDF8).copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons Row cleanly aligned
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onAppInfoClick,
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFF38BDF8)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "App Info",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = {
                        if (result.isSystemApp) {
                            Toast.makeText(context, "Cannot uninstall system or self app", Toast.LENGTH_SHORT).show()
                        } else if (result.packageName.isNotBlank()) {
                            onUninstallClick()
                        }
                    },
                    enabled = !result.isSystemApp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEF4444),
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFF334155),
                        disabledContentColor = Color(0xFF94A3B8).copy(alpha = 0.5f)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (result.isSystemApp) "Protected" else "Uninstall",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun BreakdownSection(title: String, reasons: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFF8FAFC),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        reasons.forEach { reason ->
            Row(
                modifier = Modifier.padding(start = 4.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "• ",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF38BDF8)
                )
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AntivirusMainScreenPreview() {
    AntivirusInGitHubTheme {
        AntivirusMainScreen()
    }
}
