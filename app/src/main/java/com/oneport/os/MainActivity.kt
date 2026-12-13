package com.oneport.os

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneport.os.core.RootBridge
import com.oneport.os.model.*
import com.oneport.os.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OnePortTheme {
                OnePortApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnePortApp() {
    val context = LocalContext.current
    var systems by remember { mutableStateOf(DefaultCatalog.systems) }
    var activeSystemId by remember { mutableStateOf("ztos-unofficial") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf("All") }
    var riskyOverride by remember { mutableStateOf(false) }
    var probe by remember { mutableStateOf(RootBridge.probeDevice(context, riskyOverride)) }
    var logs by remember {
        mutableStateOf(
            listOf(
                "[OnePort] Daemon v0.5.0-exp initialized",
                "[OnePort] Loaded ztOS (Unofficial Port), Nothing Arch (Not Recommended), One UI 9.5 (No Device Test Yet)"
            )
        )
    }
    var showAddDialog by remember { mutableStateOf(false) }

    fun appendLog(msg: String) {
        logs = listOf(msg) + logs.take(60)
    }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceGlass),
                title = {
                    Column {
                        Text("OnePort OS", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Multi-OS & Unofficial ROM Switcher", fontSize = 11.sp, color = Color(0xFFA1A1AA))
                    }
                },
                actions = {
                    IconButton(onClick = {
                        probe = RootBridge.probeDevice(context, riskyOverride)
                        appendLog("[Probe] Root=${probe.rootGranted}, Bat=${probe.batteryPct}%, Temp=${probe.tempCelsius}°C, Lock=${probe.screenLockEnabled}")
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Re-run Probe", tint = MintAccent)
                    }
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.AddCircle, contentDescription = "Add Custom OS", tint = CrimsonAccent)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = SurfaceGlass) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Storage, contentDescription = "Systems") },
                    label = { Text("Systems") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.PowerSettingsNew, contentDescription = "Switcher") },
                    label = { Text("Switcher") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Terminal, contentDescription = "Logs") },
                    label = { Text("Logs") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            when (selectedTab) {
                0 -> SystemsTab(
                    systems = systems,
                    activeId = activeSystemId,
                    selectedCategory = selectedCategory,
                    onCategoryChange = { selectedCategory = it },
                    onStage = { sys ->
                        activeSystemId = sys.id
                        appendLog("[Stage] Selected ${sys.name}")
                    },
                    onMarkReady = { sys ->
                        systems = systems.map {
                            if (it.id == sys.id) it.copy(status = InstallStatus.READY, imagePath = "/data/local/oneport/${sys.id}.img")
                            else it
                        }
                        activeSystemId = sys.id
                        appendLog("[Setup] Staged container image for ${sys.name}")
                    },
                    onSwitch = { sys ->
                        val issues = probe.safetyIssues()
                        if (issues.isNotEmpty()) {
                            appendLog("[Blocked] ${issues.first()}")
                            selectedTab = 1
                        } else {
                            val (ok, out) = RootBridge.stageAndSwitch(context, sys.imagePath, sys.id)
                            appendLog(if (ok) "[Switch] $out" else "[Switch Failed] $out")
                        }
                    }
                )
                1 -> SwitcherTab(
                    system = systems.find { it.id == activeSystemId } ?: systems.first(),
                    probe = probe,
                    riskyOverride = riskyOverride,
                    onToggleRisky = {
                        riskyOverride = it
                        probe = probe.copy(riskyOverride = it)
                    },
                    onSwitch = { sys ->
                        val (ok, out) = RootBridge.stageAndSwitch(context, sys.imagePath, sys.id)
                        appendLog(if (ok) "[Switch] $out" else "[Switch Failed] $out")
                    }
                )
                2 -> LogsTab(logs = logs, onClear = { logs = emptyList() })
            }
        }
    }

    if (showAddDialog) {
        AddCustomOsDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { newSys ->
                systems = listOf(newSys) + systems
                activeSystemId = newSys.id
                appendLog("[Custom] Added ${newSys.name} (${newSys.badgeText})")
                showAddDialog = false
            }
        )
    }
}

@Composable
fun SystemsTab(
    systems: List<RomSystem>,
    activeId: String,
    selectedCategory: String,
    onCategoryChange: (String) -> Unit,
    onStage: (RomSystem) -> Unit,
    onMarkReady: (RomSystem) -> Unit,
    onSwitch: (RomSystem) -> Unit
) {
    val categories = listOf("All", "Unofficial Port", "Desktop", "Experimental", "Addable OS", "Custom")
    val filtered = systems.filter {
        selectedCategory == "All" || (selectedCategory == "Custom" && it.isCustom) || it.category == selectedCategory
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onCategoryChange(cat) },
                    label = { Text(cat, fontSize = 12.sp) }
                )
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(filtered, key = { it.id }) { sys ->
                val badgeColor = when (sys.badgeTone) {
                    BadgeTone.RED -> CrimsonAccent
                    BadgeTone.AMBER -> AmberWarn
                    BadgeTone.PURPLE -> PurpleExp
                    BadgeTone.MINT -> MintAccent
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceGlass),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, if (sys.id == activeId) CrimsonAccent else Color(0x22FFFFFF))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sys.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                                Text("${sys.version} • ${sys.sizeGb} GB", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFA1A1AA))
                            }
                            Surface(
                                color = badgeColor.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    sys.badgeText,
                                    color = badgeColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text("Base: ${sys.base}", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFFD4D4D8))
                        Text(sys.warningNote, fontSize = 12.sp, color = Color(0xFFA1A1AA), lineHeight = 17.sp)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (sys.status == InstallStatus.READY) {
                                Button(
                                    onClick = { onSwitch(sys) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MintAccent),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Switch OS", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = { onStage(sys) }) {
                                    Text(if (sys.id == activeId) "Active" else "Stage")
                                }
                            } else {
                                Button(
                                    onClick = { onMarkReady(sys) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF27272A)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Stage Local / GSI Image (${sys.sizeGb} GB)")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SwitcherTab(
    system: RomSystem,
    probe: ProbeState,
    riskyOverride: Boolean,
    onToggleRisky: (Boolean) -> Unit,
    onSwitch: (RomSystem) -> Unit
) {
    val issues = probe.safetyIssues()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceGlass),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Staged Target", fontSize = 11.sp, color = Color(0xFFA1A1AA))
                Text(system.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(system.warningNote, fontSize = 12.sp, color = Color(0xFFD4D4D8))
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceGlass),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pre-Flight Hardware Probe", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Root (KernelSU/su): ${if (probe.rootGranted) "PASS" else "FAIL"}", fontSize = 12.sp, color = if (probe.rootGranted) MintAccent else CrimsonAccent)
                Text("Kernel: ${probe.kernelVersion} • SELinux: ${probe.selinuxMode}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFD4D4D8))
                Text("BinderFS: ${if (probe.hasBinderFs) "Detected" else "Legacy /dev/binder"}", fontSize = 11.sp, color = Color(0xFFA1A1AA))
                Text("Battery: ${probe.batteryPct}% | Temp: ${probe.tempCelsius}°C", fontSize = 12.sp)
                Text("Host Screen Lock: ${if (probe.screenLockEnabled) "SET" else "NONE"}", fontSize = 12.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Risky Override (Allow Lock)", fontSize = 12.sp, color = AmberWarn)
                    Switch(checked = riskyOverride, onCheckedChange = onToggleRisky)
                }
            }
        }

        if (issues.isNotEmpty()) {
            Text("Blocked: ${issues.joinToString(" ")}", color = CrimsonAccent, fontSize = 12.sp)
        }

        if (system.mirrorUrl.isNotBlank()) {
            Text("Mirror: ${system.mirrorUrl}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFA1A1AA))
        }

        Button(
            onClick = { onSwitch(system) },
            enabled = issues.isEmpty() && system.status == InstallStatus.READY,
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Switch Into ${system.name}", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun LogsTab(logs: List<String>, onClear: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Container & Bridge Logs", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            TextButton(onClick = onClear) { Text("Clear", color = CrimsonAccent) }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(logs) { line ->
                Text(line, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color(0xFFD4D4D8))
            }
        }
    }
}

@Composable
fun AddCustomOsDialog(onDismiss: () -> Unit, onAdd: (RomSystem) -> Unit) {
    var name by remember { mutableStateOf("") }
    var version by remember { mutableStateOf("v1.0-port") }
    var base by remember { mutableStateOf("Arch Linux ARM64 / GSI") }
    var note by remember { mutableStateOf("") }
    var selectedTone by remember { mutableStateOf(BadgeTone.AMBER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGlass,
        title = { Text("Add Custom OS / ROM", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("OS Name") }, singleLine = true)
                OutlinedTextField(value = version, onValueChange = { version = it }, label = { Text("Version") }, singleLine = true)
                OutlinedTextField(value = base, onValueChange = { base = it }, label = { Text("Base / Architecture") }, singleLine = true)
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Warning / Port Note") })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = selectedTone == BadgeTone.AMBER, onClick = { selectedTone = BadgeTone.AMBER }, label = { Text("Unofficial", fontSize = 10.sp) })
                    FilterChip(selected = selectedTone == BadgeTone.RED, onClick = { selectedTone = BadgeTone.RED }, label = { Text("Not Rec.", fontSize = 10.sp) })
                    FilterChip(selected = selectedTone == BadgeTone.PURPLE, onClick = { selectedTone = BadgeTone.PURPLE }, label = { Text("Untested", fontSize = 10.sp) })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val badgeLabel = when (selectedTone) {
                            BadgeTone.AMBER -> "Unofficial Port"
                            BadgeTone.RED -> "Not Recommended"
                            BadgeTone.PURPLE -> "No Device Test Yet"
                            BadgeTone.MINT -> "Custom OS"
                        }
                        onAdd(
                            RomSystem(
                                id = "custom-${System.currentTimeMillis()}",
                                name = name.trim(),
                                version = version.trim(),
                                category = "Custom",
                                base = base.trim(),
                                sizeGb = 3.5,
                                badgeText = badgeLabel,
                                badgeTone = selectedTone,
                                warningNote = note.ifBlank { "User-added custom OS port." },
                                testedDevices = listOf("Custom Port"),
                                status = InstallStatus.READY,
                                imagePath = "/data/local/oneport/custom.img",
                                isCustom = true
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
            ) {
                Text("Add OS")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
