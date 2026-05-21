package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.data.*
import com.example.ui.YukiViewModel
import com.example.ui.theme.MyApplicationTheme
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private val viewModel: YukiViewModel by viewModels {
        YukiViewModel.Factory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainScreen(viewModel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainScreen(viewModel: YukiViewModel) {
    val context = LocalContext.current
    val servers by viewModel.servers.collectAsState()
    val teams by viewModel.teams.collectAsState()
    val userProfiles by viewModel.userProfiles.collectAsState()
    val inviteLinks by viewModel.inviteLinks.collectAsState()
    val teamMembers by viewModel.teamMembers.collectAsState()

    val currentProfile = viewModel.selectedProfile
    val showTermsDialog = viewModel.showTermsDialog
    val notificationGranted = viewModel.notificationPermissionGranted
    val snackbarMsg = viewModel.snackbarMessage
    val successMsg = viewModel.showSuccessMessage
    val isOnline = viewModel.isOnline

    var activeTab by remember { mutableStateOf(0) }

    // Dialog controllers
    var showAddServerDialog by remember { mutableStateOf(false) }
    var serverToEdit by remember { mutableStateOf<ServerInstance?>(null) }
    var showAddTeamDialog by remember { mutableStateOf(false) }
    var showProfileSelector by remember { mutableStateOf(false) }
    var showDeveloperDialog by remember { mutableStateOf(false) }

    // Bootloader Simulator states
    var activeBootloaderServer by remember { mutableStateOf<ServerInstance?>(null) }
    var bootloaderActionType by remember { mutableStateOf("") }
    var simulateBootloaderTask by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.setNotificationPermission(isGranted)
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val status = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            viewModel.setNotificationPermission(status)
        } else {
            viewModel.setNotificationPermission(true)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().testTag("main_scaffold"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CloudQueue,
                                contentDescription = "YukiHost Cloud Logo",
                                tint = if (isOnline) MaterialTheme.colorScheme.primary else Color(0xFFEF4444),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "YukiHost",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isOnline) MaterialTheme.colorScheme.primary else Color(0xFFEF4444),
                                letterSpacing = 0.5.sp
                            )
                        }
                        Text(
                            text = if (isOnline) "Cloud Control Panel" else "🛡️ Offline Safe Terminal",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOnline) MaterialTheme.colorScheme.secondary else Color(0xFFEF4444).copy(alpha = 0.8f),
                            letterSpacing = 1.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 1. Connection Toggle (Data On/Off)
                        IconButton(
                            onClick = { viewModel.toggleOnlineState() },
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    color = if (isOnline) Color(0xFF10B981).copy(alpha = 0.15f) else Color(0xFFEF4444).copy(alpha = 0.15f),
                                    shape = CircleShape
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isOnline) Color(0xFF10B981) else Color(0xFFEF4444),
                                    shape = CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = if (isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                                contentDescription = "Toggle Network Connection Simulation",
                                tint = if (isOnline) Color(0xFF10B981) else Color(0xFFEF4444),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // 2. Info Card ("About Creator")
                        IconButton(
                            onClick = { showDeveloperDialog = true },
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    shape = CircleShape
                                )
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "About Creator Sudeep",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // 3. Current Profile Switcher
                        currentProfile?.let { profile ->
                            Card(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showProfileSelector = true }
                                    .testTag("profile_switcher_badge"),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                border = BorderStroke(1.dp, Color(profile.avatarColorArg).copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(Color(profile.avatarColorArg), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = profile.name.split(" ")[0],
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.SwapHoriz,
                                        contentDescription = "Switch Profile",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = if (notificationGranted) MaterialTheme.colorScheme.surface.copy(alpha = 0.3f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, if (notificationGranted) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (notificationGranted) Icons.Default.Shield else Icons.Default.Warning,
                                contentDescription = "Shield Status",
                                tint = if (notificationGranted) Color(0xFF10B981) else Color(0xFFF59E0B),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (notificationGranted) "Notifications Allowed • Running Safely" else "System Permissions Interrupted • Posts Offline",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (!notificationGranted) {
                            TextButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.setNotificationPermission(true)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("GRANT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Default.Cloud, contentDescription = "VPS Nodes") },
                    label = { Text("VPS Nodes") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.testTag("nav_servers")
                )
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = { Icon(Icons.Default.Link, contentDescription = "Invites Hub") },
                    label = { Text("Invites") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.testTag("nav_invites")
                )
                NavigationBarItem(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    icon = { Icon(Icons.Default.Group, contentDescription = "Teams Hub") },
                    label = { Text("Teams") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.testTag("nav_teams")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            Color(0xFF020617)
                        )
                    )
                )
        ) {
            if (!isOnline) {
                OfflineGridOverlay()
            }

            when (activeTab) {
                0 -> ServerListTab(
                    servers = servers,
                    teamMembers = teamMembers,
                    userProfiles = userProfiles,
                    currentProfile = currentProfile,
                    viewModel = viewModel,
                    onAddServerClick = { showAddServerDialog = true },
                    onEditServerClick = { server ->
                        serverToEdit = server
                    },
                    onActionTriggered = { server, actionType ->
                        activeBootloaderServer = server
                        bootloaderActionType = actionType
                        simulateBootloaderTask = true
                    }
                )
                1 -> InvitesTab(
                    inviteLinks = inviteLinks,
                    teams = teams,
                    currentProfile = currentProfile,
                    viewModel = viewModel
                )
                2 -> TeamsTab(
                    teams = teams,
                    profiles = userProfiles,
                    teamMembers = teamMembers,
                    currentProfile = currentProfile,
                    viewModel = viewModel,
                    onAddTeamClick = { showAddTeamDialog = true }
                )
            }

            AnimatedVisibility(
                visible = successMsg != null,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Surface(
                        color = Color(0xFF10B981),
                        contentColor = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth().testTag("success_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Success", tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = successMsg ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = Color.White,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { viewModel.dismissSuccess() }
                            )
                        }
                    }
                }
                LaunchedEffect(successMsg) {
                    kotlinx.coroutines.delay(3500)
                    viewModel.dismissSuccess()
                }
            }

            AnimatedVisibility(
                visible = snackbarMsg != null,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth().testTag("error_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Security, contentDescription = "Alert", tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = snackbarMsg ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = Color.White,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { viewModel.dismissSnackbar() }
                            )
                        }
                    }
                }
                LaunchedEffect(snackbarMsg) {
                    kotlinx.coroutines.delay(5500)
                    viewModel.dismissSnackbar()
                }
            }
        }
    }

    // --- DIALOGS ENGINE ---

    // 1. FIRST OPEN POPUP: Terms & Conditions and Made By Sudeep
    if (showTermsDialog) {
        var dontShowAgain by remember { mutableStateOf(false) }
        Dialog(onDismissRequest = { /* Force explicit Accept decision */ }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("terms_dialog"),
                tonalElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FactCheck,
                            contentDescription = "Lock Agreement",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "YukiHost Terms",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 1.dp)

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "1. Role Enforcement: Regular server operators cannot tamper with bots associated with other accounts.\n\n" +
                               "2. Resource Integrity: Respect root permission boundaries. Root is the absolute owner of host configurations.\n\n" +
                               "3. Expiration Policies: Custom team invite URLs carry rigid time-to-live restrictions to avoid leaks.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Start,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "❤️ Created with supreme dedication by Sudeep.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { dontShowAgain = !dontShowAgain }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Checkbox(
                            checked = dontShowAgain,
                            onCheckedChange = { dontShowAgain = it },
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Don't show this on startup again",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { viewModel.acceptTerms(dontShowAgain) },
                        modifier = Modifier.fillMaxWidth().testTag("accept_terms_btn")
                    ) {
                        Text("ACCEPT & ENTER", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // 2. SIMULATED PROFILE SWITCHER POPUP
    if (showProfileSelector) {
        Dialog(onDismissRequest = { showProfileSelector = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("profile_selector_dialog")
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Switch Sim Perspective",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Simulate active users to test custom security & role blocks live.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(userProfiles) { profile ->
                            val isSelected = currentProfile?.id == profile.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
                                    .clickable {
                                        viewModel.selectUserProfile(profile)
                                        showProfileSelector = false
                                    }
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(Color(profile.avatarColorArg), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = profile.name.take(1).uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = profile.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Role ID: ${profile.role}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (profile.role == "ROOT") Color(0xFF10B981) else MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 3. EDIT PORT / ADD SERVER INSTANCE DIALOG
    if (showAddServerDialog || serverToEdit != null) {
        val editing = serverToEdit != null
        var name by remember { mutableStateOf(serverToEdit?.name ?: "") }
        var ip by remember { mutableStateOf(serverToEdit?.ipAddress ?: "") }
        var cpu by remember { mutableStateOf(serverToEdit?.cpuCount?.toString() ?: "4") }
        var ram by remember { mutableStateOf(serverToEdit?.ramGb?.toString() ?: "8") }
        var botName by remember { mutableStateOf(serverToEdit?.botName ?: "") }
        var selectedTeamId by remember { mutableStateOf(serverToEdit?.assignedTeamId) }

        var teamDropdownExpanded by remember { mutableStateOf(false) }

        Dialog(onDismissRequest = {
            showAddServerDialog = false
            serverToEdit = null
        }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().testTag("server_form_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = if (editing) "Configure Server Node" else "Provision Host Node",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("VPS Label") },
                        modifier = Modifier.fillMaxWidth().testTag("input_vps_name"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = ip,
                        onValueChange = { ip = it },
                        label = { Text("IP Address / Hostname") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = cpu,
                            onValueChange = { cpu = it },
                            label = { Text("CPU Cores") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = ram,
                            onValueChange = { ram = it },
                            label = { Text("RAM (GB)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = botName,
                        onValueChange = { botName = it },
                        label = { Text("Bot Container name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("Assigned Team Scope", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable { teamDropdownExpanded = true }
                            .padding(12.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(viewModel.getTeamName(selectedTeamId))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                        }

                        DropdownMenu(
                            expanded = teamDropdownExpanded,
                            onDismissRequest = { teamDropdownExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Root Only (Global)") },
                                onClick = {
                                    selectedTeamId = null
                                    teamDropdownExpanded = false
                                }
                            )
                            teams.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text(t.name) },
                                    onClick = {
                                        selectedTeamId = t.id
                                        teamDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(onClick = {
                            showAddServerDialog = false
                            serverToEdit = null
                        }) {
                            Text("CANCEL")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val c = cpu.toIntOrNull() ?: 4
                                val r = ram.toIntOrNull() ?: 8
                                if (editing) {
                                    viewModel.updateServerDetails(
                                        server = serverToEdit!!,
                                        name = name,
                                        ip = ip,
                                        cpu = c,
                                        ram = r,
                                        teamId = selectedTeamId,
                                        botName = botName
                                    )
                                } else {
                                    viewModel.createServer(
                                        name = name,
                                        ipAddress = ip,
                                        cpu = c,
                                        ram = r,
                                        teamId = selectedTeamId,
                                        botName = botName
                                    )
                                }
                                showAddServerDialog = false
                                serverToEdit = null
                            },
                            enabled = name.isNotBlank() && ip.isNotBlank()
                        ) {
                            Text("SAVE")
                        }
                    }
                }
            }
        }
    }

    // 4. ADD TEAM NETWORK DIALOG
    if (showAddTeamDialog) {
        var teamName by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showAddTeamDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().testTag("team_form_dialog")
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Form Team Network",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = teamName,
                        onValueChange = { teamName = it },
                        label = { Text("Team Network Name") },
                        modifier = Modifier.fillMaxWidth().testTag("input_team_name"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { showAddTeamDialog = false }) {
                            Text("CANCEL")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.createTeam(teamName)
                                showAddTeamDialog = false
                            },
                            enabled = teamName.isNotBlank()
                        ) {
                            Text("FORM TEAM")
                        }
                    }
                }
            }
        }
    }

    // 5. HYPERVISOR CONSOLE LOADER DIALOG
    if (simulateBootloaderTask && activeBootloaderServer != null) {
        Dialog(onDismissRequest = { simulateBootloaderTask = false }) {
            ConsoleBootloaderScreen(
                server = activeBootloaderServer!!,
                actionType = bootloaderActionType,
                onCompleted = {
                    if (bootloaderActionType == "POWER_STATE") {
                        viewModel.toggleServerPower(activeBootloaderServer!!)
                    } else if (bootloaderActionType == "BOT_STATE") {
                        viewModel.toggleServerBot(activeBootloaderServer!!)
                    }
                    simulateBootloaderTask = false
                    activeBootloaderServer = null
                }
            )
        }
    }

    // 6. CREATOR PROFILE INFO DIALOG (MADE BY SUDEEP)
    if (showDeveloperDialog) {
        DeveloperDialogSudeep(onDismiss = { showDeveloperDialog = false })
    }
}

// --- TAB 1: SERVERS & BOTS LIST ---

@Composable
fun ServerListTab(
    servers: List<ServerInstance>,
    teamMembers: List<TeamMember>,
    userProfiles: List<UserProfile>,
    currentProfile: UserProfile?,
    viewModel: YukiViewModel,
    onAddServerClick: () -> Unit,
    onEditServerClick: (ServerInstance) -> Unit,
    onActionTriggered: (ServerInstance, String) -> Unit = { _, _ -> }
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "VPS Server Nodes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${servers.size} total instances configured",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            if (currentProfile?.role == "ROOT" || currentProfile?.role == "ADMIN") {
                Button(
                    onClick = onAddServerClick,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("add_server_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add VPS")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ADD", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (servers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Dns,
                        contentDescription = "Empty",
                        tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No custom server nodes found.",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("servers_list")
            ) {
                items(servers) { server ->
                    ServerCardItem(
                        server = server,
                        teamMembers = teamMembers,
                        userProfiles = userProfiles,
                        currentProfile = currentProfile,
                        viewModel = viewModel,
                        onEditClick = { onEditServerClick(server) },
                        onActionTriggered = onActionTriggered
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
fun ServerCardItem(
    server: ServerInstance,
    teamMembers: List<TeamMember>,
    userProfiles: List<UserProfile>,
    currentProfile: UserProfile?,
    viewModel: YukiViewModel,
    onEditClick: () -> Unit,
    onActionTriggered: (ServerInstance, String) -> Unit = { _, _ -> }
) {
    var detailsExpanded by remember { mutableStateOf(false) }

    // Dynamic, database-driven security rules with active anti-tampering (chhed-chaad shield)
    val hasEditAccess = remember(currentProfile, server, teamMembers) {
        currentProfile?.let { profile ->
            if (profile.role == "ROOT") {
                true
            } else if (profile.role == "VISITOR") {
                false
            } else {
                val assignedTeamId = server.assignedTeamId
                if (assignedTeamId == null) {
                    false // Global root-only resources
                } else {
                    val isMemberOfTeam = teamMembers.any { it.teamId == assignedTeamId && it.userId == profile.id }
                    if (profile.role == "ADMIN") {
                        isMemberOfTeam
                    } else if (profile.role == "MEMBER") {
                        isMemberOfTeam && (server.ownerUserId == profile.id)
                    } else {
                        false
                    }
                }
            }
        } ?: false
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (hasEditAccess) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { detailsExpanded = !detailsExpanded }
            .testTag("server_card_${server.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    when (server.status) {
                                        "ONLINE" -> Color(0xFF10B981)
                                        "OFFLINE" -> Color(0xFFEF4444)
                                        else -> Color(0xFFF59E0B)
                                    },
                                    CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = server.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "IP: ${server.ipAddress} • ${viewModel.getTeamName(server.assignedTeamId)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                IconButton(
                    onClick = { onActionTriggered(server, "POWER_STATE") },
                    modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                ) {
                    Icon(
                        imageVector = if (server.status == "ONLINE") Icons.Default.PowerSettingsNew else Icons.Default.PlayArrow,
                        contentDescription = "Power Trigger",
                        tint = if (server.status == "ONLINE") Color(0xFF10B981) else Color(0xFFEF4444),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Anti-Interference Shield Badge displaying Owner Name and exact locks!
            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val ownerProfileState = viewModel.userProfiles.collectAsState()
                val ownerProfile = ownerProfileState.value.firstOrNull { it.id == server.ownerUserId }
                val ownerName = ownerProfile?.name ?: "System Master"
                
                Icon(
                    imageVector = if (hasEditAccess) Icons.Default.VerifiedUser else Icons.Default.GppBad,
                    contentDescription = "Shield State icon",
                    tint = if (hasEditAccess) Color(0xFF10B981) else Color(0xFFF59E0B),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (hasEditAccess) "🔓 Configurable by You (Owner: $ownerName)" else "🛡️ Non-Interference Lock Active (Owner: $ownerName)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasEditAccess) Color(0xFF10B981) else Color(0xFFF59E0B),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("CPU cores", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        Text("${server.cpuCount} vCPUs", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { if (server.status == "ONLINE") 0.35f else 0f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("RAM Allocation", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        Text("${server.ramGb} GB", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { if (server.status == "ONLINE") 0.58f else 0f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SmartToy,
                                contentDescription = "Active Bot",
                                tint = if (server.botStatus == "RUNNING") Color(0xFF10B981) else MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = server.botName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = if (server.botStatus == "RUNNING") "Status: ACTIVE & SAFE" else "Status: STOPPED",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (server.botStatus == "RUNNING") Color(0xFF10B981) else MaterialTheme.colorScheme.secondary
                        )
                    }

                    Button(
                        onClick = { onActionTriggered(server, "BOT_STATE") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (server.botStatus == "RUNNING") MaterialTheme.colorScheme.error.copy(alpha = 0.15f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            contentColor = if (server.botStatus == "RUNNING") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp).testTag("bot_toggle_btn_${server.id}")
                    ) {
                        Text(
                            text = if (server.botStatus == "RUNNING") "STOP BOT" else "RUN BOT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            AnimatedVisibility(visible = detailsExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.padding(bottom = 12.dp))

                    if (!hasEditAccess) {
                        val ownerName = remember(server, userProfiles) {
                            userProfiles.firstOrNull { it.id == server.ownerUserId }?.name ?: "another member"
                        }
                        val blockWarning = when {
                            currentProfile?.role == "VISITOR" ->
                                "📋 Visitor Read-Only: You have view-only access to this team space."
                            server.assignedTeamId == null ->
                                "🔒 System Core Locked: Only Sudeep (Root Owner) can modify core server hosts."
                            else ->
                                "🛡️ Anti-Interference Active: This VPS belongs to $ownerName. For safety, you cannot tamper with another member's bot deployments!"
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Security, contentDescription = "Security Alert", tint = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = blockWarning,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (hasEditAccess) {
                                Button(
                                    onClick = onEditClick,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp).testTag("edit_server_btn_${server.id}")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Node", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Edit Node", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (currentProfile?.role == "ROOT") {
                                Button(
                                    onClick = { viewModel.deleteServer(server) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp).testTag("delete_server_btn")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Decom Node", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Delete VPS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        IconButton(
                            onClick = { detailsExpanded = false },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.ExpandLess, contentDescription = "Close detailed view")
                        }
                    }
                }
            }
        }
    }
}

// --- TAB 2: INVITE LINKS HUB ---

@Composable
fun InvitesTab(
    inviteLinks: List<InviteLink>,
    teams: List<Team>,
    currentProfile: UserProfile?,
    viewModel: YukiViewModel
) {
    var maxUsesText by remember { mutableStateOf("5") }
    var durationText by remember { mutableStateOf("60") }
    var selectedTeamId by remember { mutableStateOf(teams.firstOrNull()?.id ?: 1) }
    var teamDropdownExpanded by remember { mutableStateOf(false) }

    val activeTeam = teams.firstOrNull { it.id == selectedTeamId } ?: teams.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Invite Link Generator",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Generate restricted, time-bounded custom access tokens.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "Shield Authority",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "🔐 Sudeep Owner Access: Link management rules",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "यहाँ आप तय कर सकते हैं कि कितने लोग आ सकते हैं और कितने समय तक लिंक एक्टिव रहेगा (Manage slots and duration bounds active below):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                BulletRuleItem("Maximum Slots (कितने लोग आएंगे):", "उपर slider को adjust करें. Defaults to 5, max 32 users. इसके बाद लिंक का इस्तेमाल बंद हो जाता है और token de-authenticate हो जाता है।")
                BulletRuleItem("Duration Expiry (कितना समय):", "1 min, 10 min, 1 hour या 24 hours का duration Preset चुनें. Realtime countdown timer 0 पर आते ही database link revoke कर देता है।")
                BulletRuleItem("Anti-Tamper Lock (सुरक्षित सर्वर):", "Root (Sudeep Owner) के अलावा कोई भी member global team networks को delete या edit नहीं कर सकता।")
            }
        }

        if (currentProfile?.role == "ROOT" || currentProfile?.role == "ADMIN") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth().testTag("invite_generation_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "NEW ACCESS TOKEN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Associated Team Scope", style = MaterialTheme.typography.labelSmall)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable { teamDropdownExpanded = true }
                            .padding(10.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(activeTeam?.name ?: "Select Team Network")
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                        }

                        DropdownMenu(
                            expanded = teamDropdownExpanded,
                            onDismissRequest = { teamDropdownExpanded = false }
                        ) {
                            teams.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text(t.name) },
                                    onClick = {
                                        selectedTeamId = t.id
                                        teamDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Max Uses Limit ($maxUsesText users)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Slider(
                                    value = maxUsesText.toFloatOrNull() ?: 5f,
                                    onValueChange = { maxUsesText = it.roundToInt().toString() },
                                    valueRange = 1f..32f,
                                    steps = 30,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag("max_uses_slider")
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Duration Expiry Limit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf("1", "10", "60", "1440").forEach { min ->
                                        val isSelected = durationText == min
                                        val label = when(min) {
                                            "1" -> "1m"
                                            "10" -> "10m"
                                            "60" -> "1h"
                                            "1440" -> "24h"
                                            else -> "${min}m"
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .border(
                                                    width = 1.dp,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .background(
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent,
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .clickable { durationText = min }
                                                .padding(vertical = 10.dp)
                                                .testTag("duration_preset_${min}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            val uses = maxUsesText.toIntOrNull() ?: 5
                            val dur = durationText.toIntOrNull() ?: 60
                            viewModel.generateInviteLink(selectedTeamId, uses, dur)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("generate_invite_btn")
                    ) {
                        Icon(Icons.Default.ContactMail, contentDescription = "Generate Key")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("GENERATE ACCESS KEY", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lock, contentDescription = "Locked", tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Invite Generator restricted. Sudeep or Team Admin authorization required to release new invite links.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Active & Expired Keys",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (inviteLinks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No invite keys recorded locally.",
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                inviteLinks.forEach { link ->
                    InviteLinkItem(link = link, currentProfile = currentProfile, viewModel = viewModel)
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun InviteLinkItem(
    link: InviteLink,
    currentProfile: UserProfile?,
    viewModel: YukiViewModel
) {
    var currentTickTime by remember { mutableStateOf(System.currentTimeMillis()) }
    // Ticker to decrement countdown real-time
    LaunchedEffect(key1 = link.id) {
        while (currentTickTime <= link.expiryTimestamp && link.usedCount < link.maxUses) {
            kotlinx.coroutines.delay(1000)
            currentTickTime = System.currentTimeMillis()
        }
    }

    val isExpired = currentTickTime > link.expiryTimestamp || link.usedCount >= link.maxUses

    val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    val formattedExpiry = sdf.format(Date(link.expiryTimestamp))

    val remainingMillis = link.expiryTimestamp - currentTickTime
    val remainingString = if (remainingMillis <= 0) {
        "Expired"
    } else {
        val seconds = (remainingMillis / 1000) % 60
        val minutes = (remainingMillis / (1000 * 60)) % 60
        val hours = (remainingMillis / (1000 * 3600))
        String.format("%02d:%02d:%02d left", hours, minutes, seconds)
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isExpired) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
        ),
        modifier = Modifier.fillMaxWidth().testTag("invite_item_${link.code}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = link.code,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = if (isExpired) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = if (isExpired) Color.Red.copy(alpha = 0.15f) else Color.Green.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = if (isExpired) "EXPIRED/USED" else "ACTIVE",
                                color = if (isExpired) Color.Red else Color.Green,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Assigned Team: ${viewModel.getTeamName(link.teamId)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                if (currentProfile?.role == "ROOT") {
                    IconButton(
                        onClick = { viewModel.deleteInviteLink(link.id) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Revoke Key",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Redeem Status: ${link.usedCount} / ${link.maxUses} uses",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = if (isExpired) "Expired: $formattedExpiry" else "Time Remaining: $remainingString (Ends $formattedExpiry)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isExpired) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        fontWeight = if (isExpired) FontWeight.Normal else FontWeight.Bold
                    )
                }

                if (!isExpired) {
                    Button(
                        onClick = { viewModel.simulateRedeemInvite(link) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), contentColor = MaterialTheme.colorScheme.primary),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp).testTag("sim_redeem_${link.code}")
                    ) {
                        Text("SIMULATE REDEEM", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- TAB 3: TEAMS & ACCESS RULES ---

@Composable
fun TeamsTab(
    teams: List<Team>,
    profiles: List<UserProfile>,
    teamMembers: List<TeamMember>,
    currentProfile: UserProfile?,
    viewModel: YukiViewModel,
    onAddTeamClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Team Networks (Scopes)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Hierarchical boundaries for VPS bot safety.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            if (currentProfile?.role == "ROOT") {
                Button(
                    onClick = onAddTeamClick,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("form_team_btn")
                ) {
                    Icon(Icons.Default.GroupAdd, contentDescription = "Form Network")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("FORM", fontWeight = FontWeight.Bold)
                }
            }
        }

        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.VerifiedUser, contentDescription = "Shield", tint = Color(0xFF10B981))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Root Bypass Engaged",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF10B981)
                    )
                    Text(
                        text = "As requested, Root Team Sudeep has administrative edit authorization on all team networks. Standard teams only edit their specific instances, shielding other bots from tampering.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        }

        Text(
            text = "Active Scopes",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (teams.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No team network scopes configured.")
            }
        } else {
            teams.forEach { team ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("team_card_${team.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.FolderSpecial, contentDescription = "Scope Folder", tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = team.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            if (currentProfile?.role == "ROOT") {
                                IconButton(onClick = { viewModel.deleteTeam(team.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Enrolled Members & Operators:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        val enrolledMemNames = remember(team.id, teamMembers, profiles) {
                            teamMembers
                                .filter { it.teamId == team.id }
                                .mapNotNull { tm ->
                                    profiles.firstOrNull { it.id == tm.userId }?.let { p ->
                                        "${p.name} (${p.role})"
                                    }
                                }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            enrolledMemNames.forEach { name ->
                                SuggestionChip(
                                    onClick = { },
                                    label = { Text(name, fontSize = 10.sp) }
                                )
                            }
                            if (enrolledMemNames.isEmpty()) {
                                Text("No regular members yet. Use invite link to enroll.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun BulletRuleItem(boldPrefix: String, bodyText: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text("• ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(4.dp))
        Column {
            Text(
                text = boldPrefix,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = bodyText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun OfflineGridOverlay() {
    val infiniteTransition = rememberInfiniteTransition(label = "Laser Scanner")
    val animOffsetY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Scanner Path"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // 1. Cyber Security Grid Lines
        val steps = 14
        val stepX = width / steps
        val stepY = height / steps

        for (i in 0..steps) {
            val progressAlpha = 0.05f + (i % 2) * 0.03f
            // Horizontal lines
            drawLine(
                color = Color(0xFFEF4444).copy(alpha = progressAlpha),
                start = androidx.compose.ui.geometry.Offset(0f, i * stepY),
                end = androidx.compose.ui.geometry.Offset(width, i * stepY),
                strokeWidth = 1f
            )
            // Vertical lines
            drawLine(
                color = Color(0xFFEF4444).copy(alpha = progressAlpha),
                start = androidx.compose.ui.geometry.Offset(i * stepX, 0f),
                end = androidx.compose.ui.geometry.Offset(i * stepX, height),
                strokeWidth = 1f
            )
        }

        // 2. Sweeping Laser bar
        val laserY = animOffsetY * height
        drawLine(
            color = Color(0xFFEF4444),
            start = androidx.compose.ui.geometry.Offset(0f, laserY),
            end = androidx.compose.ui.geometry.Offset(width, laserY),
            strokeWidth = 3f
        )

        // 3. Ambient laser flare glow
        drawRect(
            brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFEF4444).copy(alpha = 0.15f),
                    Color.Transparent
                )
            ),
            topLeft = androidx.compose.ui.geometry.Offset(0f, laserY - 60f),
            size = androidx.compose.ui.geometry.Size(width, 60f)
        )
    }
}

@Composable
fun ConsoleBootloaderScreen(
    server: ServerInstance,
    actionType: String,
    onCompleted: () -> Unit
) {
    var progress by remember { mutableFloatStateOf(0f) }
    var currentLogIndex by remember { mutableIntStateOf(0) }
    
    val logMessages = remember(server, actionType) {
        if (actionType == "POWER_STATE") {
            listOf(
                "🔧 [SYS] Accessing virtualization cluster node host...",
                "🔒 [AUTH] Validating anti-tamper credentials...",
                "🛡️ [SECURITY] Verification successful. Intercept shields OK.",
                "🔋 [POWER] Switching ACPI host power distribution metrics...",
                "⚡ [STATUS] Power grid re-allocated completely! Syncing DB."
            )
        } else {
            listOf(
                "🔍 [CORE] Warming dockerized cluster controller environment...",
                "🌐 [NET] Securing microservice bridge routing maps...",
                "🤖 [BOT] Injecting yuki-runner environment configurations...",
                "📈 [MONITOR] Measuring memory footprints and execution logs...",
                "🚀 [SUCCESS] Bot '${server.botName}' process group established!"
            )
        }
    }

    LaunchedEffect(Unit) {
        for (i in 0..4) {
            currentLogIndex = i
            // Animate progress incrementally
            val targetProgress = (i + 1) * 0.2f
            while (progress < targetProgress) {
                progress += 0.02f
                kotlinx.coroutines.delay(16)
            }
            kotlinx.coroutines.delay(350)
        }
        onCompleted()
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF030712), // Deep pure black
        border = BorderStroke(2.dp, Color(0xFF38BDF8).copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(Color(0xFF38BDF8), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "HYPERVISOR CONSOLE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        fontFamily = FontFamily.Monospace
                    )
                }
                Text(
                    text = "${(progress * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF38BDF8),
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Pulsing cyber radar spinner
            Box(
                modifier = Modifier.size(100.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = { progress },
                    color = Color(0xFF38BDF8),
                    strokeWidth = 6.dp,
                    modifier = Modifier.size(100.dp)
                )
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "Console Action",
                    tint = Color(0xFF38BDF8).copy(alpha = 0.8f),
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Executing Target Instructions...",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Monospace logger terminal screen
            Surface(
                color = Color(0xFF111827),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .border(1.dp, Color(0xFF1F2937), RoundedCornerShape(8.dp))
            ) {
                Column(
                    modifier = Modifier
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    for (index in 0..currentLogIndex) {
                        Text(
                            text = logMessages[index],
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = if (index == currentLogIndex) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DeveloperDialogSudeep(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0F172A), // Premium luxurious slate
            border = BorderStroke(2.dp, Color(0xFF38BDF8)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Holographic Crest Badge Header
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(Color(0xFF38BDF8).copy(alpha = 0.1f), CircleShape)
                        .border(1.dp, Color(0xFF38BDF8), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "Master Owner Crest",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "SUDEEP MANDAL",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Root Owner & Chief Architect",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF38BDF8),
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = Color(0xFF334155), thickness = 1.dp)
                Spacer(modifier = Modifier.height(18.dp))

                // Credentials Panel
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DeveloperCredentialItem(label = "Security License ID", value = "★ S-7999 MASTER ★")
                    DeveloperCredentialItem(label = "Environment", value = "100% Jetpack Compose Native")
                    DeveloperCredentialItem(label = "Isolation Storage", value = "SQLite Room Reactive Hooks")
                    DeveloperCredentialItem(label = "Tamper Lock Status", value = "Chhed-chaad Shield OK [Secure]")
                }

                Spacer(modifier = Modifier.height(24.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E293B), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "This terminal is built under the direct system licensing of Owner Sudeep Mandal. All role operations, non-interference boundaries, and local encryption storage components are validated and certified secure in real time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF0F172A)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text(
                        text = "CLOSE SYSTEM PROFILE",
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

@Composable
fun DeveloperCredentialItem(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFF94A3B8)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            fontFamily = FontFamily.Monospace
        )
    }
}
