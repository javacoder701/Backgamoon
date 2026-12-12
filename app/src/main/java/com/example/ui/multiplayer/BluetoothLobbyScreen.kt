package com.example.ui.multiplayer

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.engine.GameMode
import com.example.engine.MatchConfig
import com.example.engine.MatchOpponent
import com.example.engine.Player
import com.example.multiplayer.BtConnectionStatus
import com.example.ui.GameViewModel
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldBaize
import com.example.ui.theme.MahoganyContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothLobbyScreen(
    viewModel: GameViewModel,
    container: AppContainer,
    onMatchStarted: () -> Unit,
    onBack: () -> Unit
) {
    val btState by viewModel.bluetoothState.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var selectedMode by remember { mutableStateOf(GameMode.SHORT_BACKGAMMON) }
    var targetPoints by remember { mutableIntStateOf(5) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { container.bluetoothManager.refreshStatus() }
    )

    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { container.bluetoothManager.refreshStatus() }
    )

    // Auto-enter match when client receives host's MatchHello
    LaunchedEffect(btState.status, btState.isHost) {
        if (btState.status == BtConnectionStatus.CONNECTED && !btState.isHost) {
            onMatchStarted()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bluetooth P2P Lobby", style = MaterialTheme.typography.headlineLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { container.bluetoothManager.refreshStatus() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Bluetooth")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hardware & Permission Status Banner
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MahoganyContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bluetooth, contentDescription = null, tint = BurnishedGold)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    !btState.isSupported -> "Bluetooth Hardware Unavailable"
                                    !btState.hasPermissions -> "Bluetooth Permissions Required"
                                    !btState.isEnabled -> "Bluetooth Disabled"
                                    else -> "Ready • ${btState.localDeviceName}"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        if (btState.statusNote.isNotBlank()) {
                            Text(
                                text = btState.statusNote,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!btState.isSupported) {
                            Text(
                                text = "This device or emulator lacks a Bluetooth radio. The peer-to-peer RFCOMM layer is ready on physical Android devices.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (!btState.hasPermissions) {
                            Button(
                                onClick = { permLauncher.launch(container.bluetoothManager.requiredPermissions()) },
                                modifier = Modifier.testTag("grant_bt_permissions_button")
                            ) {
                                Text("Grant Bluetooth Permissions")
                            }
                        } else if (!btState.isEnabled) {
                            Button(
                                onClick = { enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }
                            ) {
                                Text("Turn On Bluetooth")
                            }
                        }
                    }
                }
            }

            // Host Match Config & Controls
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MahoganyContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Host a Nearby Table", style = MaterialTheme.typography.titleLarge, color = BurnishedGold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GameMode.entries.forEach { m ->
                                FilterChip(
                                    selected = selectedMode == m,
                                    onClick = { selectedMode = m },
                                    label = { Text(if (m == GameMode.SHORT_BACKGAMMON) "Short" else "Long (Nərd)") }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1, 3, 5, 7).forEach { pts ->
                                FilterChip(
                                    selected = targetPoints == pts,
                                    onClick = { targetPoints = pts },
                                    label = { Text("$pts pts") }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { container.bluetoothManager.startHosting() },
                                enabled = btState.isSupported && btState.isEnabled && btState.hasPermissions,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("host_bt_button")
                            ) {
                                Text(if (btState.status == BtConnectionStatus.HOSTING_WAITING) "Listening..." else "Host Table")
                            }
                            OutlinedButton(
                                onClick = {
                                    val discIntent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                                        putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 180)
                                    }
                                    runCatching { context.startActivity(discIntent) }
                                },
                                enabled = btState.isSupported && btState.isEnabled && btState.hasPermissions
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Discoverable")
                            }
                        }

                        if (btState.status == BtConnectionStatus.CONNECTED && btState.isHost) {
                            Button(
                                onClick = {
                                    val peerName = btState.connectedPeer?.name ?: "Bluetooth Peer"
                                    viewModel.startNewMatch(
                                        MatchConfig(
                                            mode = selectedMode,
                                            opponent = MatchOpponent.BLUETOOTH,
                                            targetPoints = targetPoints,
                                            useDoublingCube = selectedMode == GameMode.SHORT_BACKGAMMON,
                                            useCrawfordRule = true,
                                            player1Name = profile.name,
                                            player2Name = peerName,
                                            localPlayerColor = Player.WHITE
                                        )
                                    )
                                    onMatchStarted()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Start Synced Match with ${btState.connectedPeer?.name}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Scan Nearby Devices
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Nearby & Paired Players", style = MaterialTheme.typography.titleLarge)
                    OutlinedButton(
                        onClick = {
                            if (btState.isDiscovering) container.bluetoothManager.stopDiscovery()
                            else container.bluetoothManager.startDiscovery()
                        },
                        enabled = btState.isSupported && btState.isEnabled && btState.hasPermissions,
                        modifier = Modifier.testTag("scan_bt_button")
                    ) {
                        if (btState.isDiscovering) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("Scanning")
                        } else {
                            Icon(Icons.AutoMirrored.Filled.BluetoothSearching, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scan")
                        }
                    }
                }
            }

            val allPeers = (btState.discoveredDevices + btState.pairedDevices).distinctBy { it.address }
            if (allPeers.isEmpty()) {
                item {
                    Surface(
                        color = MahoganyContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No nearby or paired Bluetooth players found yet. Tap Scan or pair devices in Android Bluetooth settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(allPeers, key = { it.address }) { peer ->
                    Card(colors = CardDefaults.cardColors(containerColor = MahoganyContainer)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(peer.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${peer.address} • ${if (peer.isPaired) "Paired" else "Discovered"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { container.bluetoothManager.connectToPeer(peer) },
                                enabled = btState.status != BtConnectionStatus.CONNECTING
                            ) {
                                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Connect")
                            }
                        }
                    }
                }
            }

            if (btState.status == BtConnectionStatus.CONNECTED || btState.status == BtConnectionStatus.RECONNECTING) {
                item {
                    OutlinedButton(
                        onClick = { container.bluetoothManager.disconnect() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Disconnect Peer")
                    }
                }
            }
        }
    }

    // Incoming Connection Request Dialog (Accept / Reject)
    btState.pendingIncomingPeer?.let { peer ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Bluetooth Match Request") },
            text = { Text("${peer.name} (${peer.address}) wants to join your Backgammon table.") },
            confirmButton = {
                Button(onClick = { container.bluetoothManager.acceptIncomingInvite() }) {
                    Text("Accept")
                }
            },
            dismissButton = {
                TextButton(onClick = { container.bluetoothManager.rejectIncomingInvite() }) {
                    Text("Decline")
                }
            }
        )
    }
}
