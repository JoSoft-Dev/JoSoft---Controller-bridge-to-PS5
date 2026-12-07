package com.jsoft.controllerbridge.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.jsoft.controllerbridge.model.ConsoleKey
import com.jsoft.controllerbridge.model.PlayStationControllerState
import com.jsoft.controllerbridge.model.PsButton
import com.jsoft.controllerbridge.transport.ConnectionStatus
import com.jsoft.controllerbridge.transport.ConsoleInfo
import com.jsoft.controllerbridge.transport.TransportStats
import com.jsoft.controllerbridge.ui.theme.OledBlack

@Composable
fun MainScreen(vm: MainViewModel) {
    val pages = listOf("Home", "Controller Mapping", "Macros", "Settings", "About")
    var page by rememberSaveable { mutableIntStateOf(0) }
    val status by vm.transport.status.collectAsStateWithLifecycle()
    val sentLog by vm.sentLog.collectAsStateWithLifecycle()
    val drawerState = androidx.compose.material3.rememberDrawerState(androidx.compose.material3.DrawerValue.Closed)
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    androidx.compose.material3.ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            androidx.compose.material3.ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("JOSOFT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text("Controller Bridge", style = MaterialTheme.typography.titleLarge)
                    Text("PLAYSTATION CONTROL CENTER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider()
                pages.forEachIndexed { index, label ->
                    androidx.compose.material3.NavigationDrawerItem(
                        label = { Text(label) },
                        selected = page == index,
                        onClick = {
                            page = index
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                }
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                Text(
                    "JoSOFT  ·  Controller Bridge",
                    modifier = Modifier.padding(20.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {
        Scaffold(
            containerColor = OledBlack,
            contentWindowInsets = WindowInsets(0),
            topBar = {
                Column(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Text("☰", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Column(Modifier.weight(1f).padding(start = 4.dp)) {
                            Text("JOSOFT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(pages[page], style = MaterialTheme.typography.titleLarge)
                        }
                        Surface(
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                            color = if (status == ConnectionStatus.Connected) Color(0xFF173B2A) else MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                if (status == ConnectionStatus.Connected) "Connected" else "Offline",
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (status == ConnectionStatus.Connected) Color(0xFF7BE0A5) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            bottomBar = {
                if (page == 0) {
                    ChatBar(
                        connected = status == ConnectionStatus.Connected,
                        lastSent = sentLog.firstOrNull(),
                        onSend = vm::sendChat,
                        onKey = vm::sendKey,
                    )
                }
            },
        ) { padding ->
            when (page) {
                0 -> DashboardTab(vm, Modifier.padding(padding))
                1 -> RemapScreen(vm, Modifier.padding(padding))
                2 -> MacrosScreen(vm, Modifier.padding(padding))
                3 -> SettingsMenuScreen(vm, Modifier.padding(padding))
                else -> AboutMenuScreen(Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun MacrosScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val connected by vm.transport.status.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionCard("Macro library", action = {
            TextButton(onClick = { editing = -1 }) { Text("+ New macro") }
        }) {
            Text(
                "Save reusable chat messages, then send them to the PS5 keyboard with one tap. Long-press a macro to edit it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (profile.macros.isEmpty()) {
                Text("No macros yet. Create one to get started.")
            }
            profile.macros.forEachIndexed { index, macro ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(macro.label, style = MaterialTheme.typography.titleSmall)
                        Text(macro.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { vm.sendChat(macro.text) }, enabled = connected == ConnectionStatus.Connected) {
                        Text("Send")
                    }
                    TextButton(onClick = { editing = index }) { Text("Edit") }
                }
            }
        }
        SectionCard("Macro behavior") {
            Text(
                "These are text macros for the PS5 on-screen keyboard. They do not yet record timed button sequences or run automatically when a controller button is pressed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    editing?.let { target ->
        val existing = profile.macros.getOrNull(target)
        MacroDialog(
            initial = existing,
            onSave = {
                if (existing == null) vm.addMacro(it) else vm.updateMacro(target, it)
                editing = null
            },
            onDelete = if (existing != null) ({ vm.deleteMacro(target); editing = null }) else null,
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun SettingsMenuScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionCard("Input tuning") {
            Text("Left stick deadzone · ${(profile.leftDeadzone * 100).toInt()}%")
            Text("Right stick deadzone · ${(profile.rightDeadzone * 100).toInt()}%")
            Text("Open Controller Mapping to adjust deadzones and button bindings.")
        }
        SectionCard("Profiles & data") {
            Text("Your current button mapping, deadzones and text macros are saved on this device.")
            OutlinedButton(onClick = vm::resetBindings) { Text("Reset controller mapping") }
        }
    }
}

@Composable
private fun AboutMenuScreen(modifier: Modifier = Modifier) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionCard("About JoSOFT Controller Bridge") {
            Text("A controller and keyboard companion for PlayStation Remote Play.")
            Text("Made by Jonas (@godoftoilets on Discord)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            OutlinedButton(onClick = { uriHandler.openUri("https://paypal.me/JonasTietze2008") }) {
                Text("Support JoSOFT on PayPal ❤️")
            }
            Text(
                "JoSOFT is an independent project and is not affiliated with or endorsed by Sony Interactive Entertainment.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DashboardTab(vm: MainViewModel, modifier: Modifier) {
    val status by vm.transport.status.collectAsStateWithLifecycle()
    val consoles by vm.transport.consoles.collectAsStateWithLifecycle()
    val connected by vm.transport.connectedConsole.collectAsStateWithLifecycle()
    val stats by vm.transport.stats.collectAsStateWithLifecycle()
    val controller by vm.controllerState.collectAsStateWithLifecycle()
    val device by vm.activeDevice.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    // -1 = new macro, >= 0 = editing that index, null = dialog closed
    var macroDialog by remember { mutableStateOf<Int?>(null) }
    var pairingConsole by remember { mutableStateOf<ConsoleInfo?>(null) }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ConnectionCard(
            status = status,
            isSimulation = vm.transport.isSimulation,
            consoles = consoles,
            connectedId = connected?.id,
            stats = stats,
            busy = busy,
            onDiscover = vm::discover,
            onWake = vm::wake,
            onConnect = vm::connect,
            onDisconnect = vm::disconnect,
            onPair = { pairingConsole = it },
            isRegistered = vm::isRegistered,
        )

        SectionCard("Live controller") {
            Text(
                device?.let { "Input: $it" } ?: "Connect a Bluetooth/USB gamepad and press any button",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ControllerPreview(controller)
        }

        SectionCard("Touchpad") {
            TouchpadArea(
                points = controller.touchPoints,
                onTouch = vm::setTouch,
                onClick = vm::pulseTouchpadClick,
            )
        }

        SectionCard(
            "Quick chat",
            action = { TextButton(onClick = { macroDialog = -1 }) { Text("+ Add") } },
        ) {
            if (status != ConnectionStatus.Connected) {
                Text("Connect to a console to send chat.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                profile.macros.forEachIndexed { index, macro ->
                    MacroChip(
                        macro = macro,
                        enabled = status == ConnectionStatus.Connected,
                        onClick = { vm.sendChat(macro.text) },
                        onLongClick = { macroDialog = index },
                    )
                }
            }
            Text("Long-press a chip to edit or delete.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    pairingConsole?.let { console ->
        PairPs5Dialog(
            console = console,
            onDismiss = { pairingConsole = null },
            onPair = { pin, accountId ->
                vm.register(console, pin, accountId)
                pairingConsole = null
            },
        )
    }

    macroDialog?.let { target ->
        val existing = profile.macros.getOrNull(target)
        MacroDialog(
            initial = existing,
            onSave = { if (existing == null) vm.addMacro(it) else vm.updateMacro(target, it); macroDialog = null },
            onDelete = if (existing != null) ({ vm.deleteMacro(target); macroDialog = null }) else null,
            onDismiss = { macroDialog = null },
        )
    }
}

@Composable
private fun ConnectionCard(
    status: ConnectionStatus,
    isSimulation: Boolean,
    consoles: List<ConsoleInfo>,
    connectedId: String?,
    stats: TransportStats,
    busy: Boolean,
    onDiscover: () -> Unit,
    onWake: (ConsoleInfo) -> Unit,
    onConnect: (ConsoleInfo) -> Unit,
    onDisconnect: () -> Unit,
    onPair: (ConsoleInfo) -> Unit,
    isRegistered: (ConsoleInfo) -> Boolean,
) {
    val (dotColor, label) = when (status) {
        ConnectionStatus.Connected -> Color(0xFF45E08A) to "Connected"
        ConnectionStatus.Connecting -> Color(0xFFFFC145) to "Connecting…"
        ConnectionStatus.Discovering -> Color(0xFFFFC145) to "Searching LAN…"
        ConnectionStatus.Error -> MaterialTheme.colorScheme.error to "Error"
        ConnectionStatus.Disconnected -> Color(0xFF6B6B78) to "Disconnected"
    }
    SectionCard(if (isSimulation) "Console · INPUT SIMULATOR" else "Console") {
        if (isSimulation) {
            Text(
                "SIMULATOR MODE — controller and keyboard events are counted locally. No PlayStation is connected and no network controller packets are sent.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusDot(dotColor)
            Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (status == ConnectionStatus.Connected) {
                Text(
                    "${stats.packetsPerSecond} input/s",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
        stats.lastError?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onDiscover, enabled = !busy && status != ConnectionStatus.Connecting) { Text("Discover") }
            if (status == ConnectionStatus.Connected || status == ConnectionStatus.Error || status == ConnectionStatus.Connecting) {
                OutlinedButton(onClick = onDisconnect, enabled = !busy) { Text("Disconnect") }
            }
        }
        if (consoles.isNotEmpty()) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        consoles.forEach { c ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(c.name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "${c.type} · ${c.host} · ${if (c.standby) "standby" else "on"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (c.standby) {
                    OutlinedButton(onClick = { onWake(c) }, enabled = !busy) { Text("Wake") }
                } else if (c.id == connectedId) {
                    Text("Active", color = MaterialTheme.colorScheme.secondary)
                } else if (c.type == com.jsoft.controllerbridge.transport.ConsoleType.PS4) {
                    OutlinedButton(onClick = {}, enabled = false) { Text("PS4 later") }
                } else if (!isRegistered(c)) {
                    Button(
                        onClick = { onPair(c) },
                        enabled = !busy && status != ConnectionStatus.Connected,
                    ) { Text("Pair") }
                } else {
                    Button(
                        onClick = { onConnect(c) },
                        enabled = !busy && status != ConnectionStatus.Connected,
                        colors = ButtonDefaults.buttonColors(),
                    ) { Text("Connect") }
                }
            }
        }
    }
}

@Composable
private fun PairPs5Dialog(
    console: ConsoleInfo,
    onDismiss: () -> Unit,
    onPair: (pin: String, psnAccountIdBase64: String) -> Unit,
) {
    var pin by rememberSaveable(console.host) { mutableStateOf("") }
    var accountId by rememberSaveable(console.host) { mutableStateOf("") }
    var showAccountHelp by rememberSaveable { mutableStateOf(false) }
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pair ${console.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Connect your PS5 to JoSOFT. You only need to do this once.", style = MaterialTheme.typography.bodyMedium)
                Text("1  Get the pairing PIN", style = MaterialTheme.typography.titleSmall)
                Text(
                    "On your PS5, open Settings → System → Remote Play → Link Device. Enter the 8-digit code below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(8) },
                    label = { Text("8-digit PS5 PIN") },
                    singleLine = true,
                )
                HorizontalDivider()
                Text("2  Add your PlayStation account ID", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = accountId,
                    onValueChange = { accountId = it.trim() },
                    label = { Text("Account ID (Base64)") },
                    supportingText = { Text("12-character Base64 value, usually ending in =") },
                    singleLine = true,
                )
                TextButton(onClick = { showAccountHelp = true }) {
                    Text("Where do I find my Account ID?")
                }
                Text(
                    "Never enter your PSN password or share an NPSSO token. Your Online ID (gamertag) is not your Account ID.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onPair(pin, accountId) },
                enabled = pin.length == 8 && accountId.isNotBlank(),
            ) { Text("Pair PS5") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )

    if (showAccountHelp) {
        AlertDialog(
            onDismissRequest = { showAccountHelp = false },
            title = { Text("Find your PSN Account ID") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("You need the Account ID for the same PSN account you use on the console. JoSOFT never needs your PSN password or NPSSO login cookie.")
                    Text("Option 1 — PSNTools: open PSNTools in your browser, choose its PSN Account Checker, search your Online ID, and copy the Base64 value labelled for Remote Play.")
                    TextButton(onClick = { uriHandler.openUri("https://www.psntools.com/") }) { Text("Open PSNTools website") }
                    Text("Only use a lookup flow that does not ask you to paste an NPSSO cookie. An NPSSO cookie is a login credential; do not give it to third-party sites or people.")
                    Text("Option 2 — Chiaki-ng: on a PC, open Chiaki-ng and start registering a console. Choose Public Lookup in the PSN Account-ID section, complete sign-in only on Sony's genuine page, then copy the resulting Base64 Account ID.")
                    Text("Paste the Base64 Account ID here. Do not paste an access token, authorization code, password, or NPSSO cookie.")
                    Text("Finally, enter the PS5's current 8-digit Link Device PIN and tap Pair PS5.")
                    Text(
                        "The Account ID belongs to the PSN user you use on the PS5. It is not your password.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    uriHandler.openUri("https://chiaki-ng.github.io/chiaki-ng/setup/configuration/")
                }) { Text("Open Chiaki-ng guide") }
            },
            dismissButton = {
                TextButton(onClick = { showAccountHelp = false }) { Text("Back to pairing") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControllerPreview(state: PlayStationControllerState) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        StickView("L", state.leftStick)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("L2 ${"%.2f".format(state.l2)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinearProgressIndicator(progress = { state.l2 }, modifier = Modifier.fillMaxWidth())
            Text("R2 ${"%.2f".format(state.r2)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinearProgressIndicator(progress = { state.r2 }, modifier = Modifier.fillMaxWidth())
        }
        StickView("R", state.rightStick)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PsButton.entries.filter { !it.isTrigger }.forEach { ButtonChip(it, state.isPressed(it)) }
    }
}

@Composable
private fun ChatBar(
    connected: Boolean,
    lastSent: String?,
    onSend: (String) -> Boolean,
    onKey: (ConsoleKey) -> Unit,
) {
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf("") }

    fun submit() {
        if (text.isNotBlank() && onSend(text)) text = ""
    }

    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) text = if (text.isBlank()) spoken else "$text $spoken"
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.navigationBarsPadding().imePadding(),
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            lastSent?.let {
                Text(
                    "Sent: $it",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .weight(1f)
                        .onPreviewKeyEvent {
                            if (it.type == KeyEventType.KeyDown && it.key == Key.Enter) { submit(); true } else false
                        },
                    placeholder = { Text(if (connected) "Type or dictate to console…" else "Connect to send") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submit() }),
                )
                TextButton(onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    try { speech.launch(intent) } catch (e: ActivityNotFoundException) {
                        Toast.makeText(context, "Voice input not available on this device", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("🎤") }
                TextButton(onClick = { onKey(ConsoleKey.BACKSPACE) }, enabled = connected) { Text("⌫") }
                IconButton(onClick = { submit() }, enabled = connected && text.isNotBlank()) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.primary.copy(alpha = if (connected && text.isNotBlank()) 1f else 0.35f))
                }
            }
        }
    }
}
