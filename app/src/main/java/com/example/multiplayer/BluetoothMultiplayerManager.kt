package com.example.multiplayer

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.engine.BoardState
import com.example.engine.GameMode
import com.example.engine.MoveStep
import com.example.engine.Player
import com.example.engine.TurnPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID

enum class BtConnectionStatus {
    IDLE,
    HOSTING_WAITING,
    CONNECTING,
    PENDING_INVITE_APPROVAL,
    CONNECTED,
    RECONNECTING,
    DISCONNECTED,
    UNAVAILABLE
}

data class BtPeerDevice(
    val name: String,
    val address: String,
    val isPaired: Boolean
)

sealed interface BtGameMessage {
    data class MatchHello(
        val hostName: String,
        val mode: GameMode,
        val targetPoints: Int,
        val useDoublingCube: Boolean,
        val useCrawfordRule: Boolean
    ) : BtGameMessage

    data class OpeningRoll(val whiteDie: Int, val blackDie: Int) : BtGameMessage
    data class DiceRolled(val die1: Int, val die2: Int) : BtGameMessage
    data class MoveApplied(val step: MoveStep) : BtGameMessage
    data object UndoRequested : BtGameMessage
    data object EndTurn : BtGameMessage
    data object DoubleOffer : BtGameMessage
    data class DoubleResponse(val accepted: Boolean) : BtGameMessage
    data object RematchRequest : BtGameMessage
    data class FullStateSync(val stateJson: String) : BtGameMessage
}

data class BluetoothUiState(
    val isSupported: Boolean = false,
    val isEnabled: Boolean = false,
    val hasPermissions: Boolean = false,
    val isDiscovering: Boolean = false,
    val status: BtConnectionStatus = BtConnectionStatus.IDLE,
    val localDeviceName: String = "This Device",
    val pairedDevices: List<BtPeerDevice> = emptyList(),
    val discoveredDevices: List<BtPeerDevice> = emptyList(),
    val connectedPeer: BtPeerDevice? = null,
    val pendingIncomingPeer: BtPeerDevice? = null,
    val isHost: Boolean = false,
    val statusNote: String = ""
)

class BluetoothMultiplayerManager(context: Context) {

    companion object {
        private val SERVICE_UUID: UUID = UUID.fromString("fa87c0d0-afac-11de-8a39-0800200c9a66")
        private const val SERVICE_NAME = "RoyalBackgammonP2P"
    }

    private val appContext = context.applicationContext
    private val btManager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = btManager?.adapter
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _uiState = MutableStateFlow(BluetoothUiState())
    val uiState: StateFlow<BluetoothUiState> = _uiState.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<BtGameMessage>(extraBufferCapacity = 32)
    val incomingMessages: SharedFlow<BtGameMessage> = _incomingMessages.asSharedFlow()

    private var serverSocket: BluetoothServerSocket? = null
    private var activeSocket: BluetoothSocket? = null
    private var pendingSocket: BluetoothSocket? = null
    private var writer: BufferedWriter? = null
    private var acceptJob: Job? = null
    private var readJob: Job? = null
    private var receiverRegistered = false
    private var lastPeerAddress: String? = null
    private var manualDisconnect = false

    private val discoveryReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (device != null && hasBtPermissions()) {
                        val name = runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Bluetooth Device"
                        val peer = BtPeerDevice(name, device.address, device.bondState == BluetoothDevice.BOND_BONDED)
                        _uiState.update { st ->
                            if (st.discoveredDevices.any { it.address == peer.address }) st
                            else st.copy(discoveredDevices = st.discoveredDevices + peer)
                        }
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _uiState.update { it.copy(isDiscovering = false) }
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    refreshStatus()
                }
            }
        }
    }

    init {
        refreshStatus()
    }

    fun hasBtPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                android.Manifest.permission.BLUETOOTH_CONNECT,
                android.Manifest.permission.BLUETOOTH_SCAN,
                android.Manifest.permission.BLUETOOTH_ADVERTISE
            )
        } else {
            arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshStatus() {
        val supported = adapter != null
        val enabled = adapter?.isEnabled == true
        val perms = hasBtPermissions()
        val paired = if (supported && enabled && perms) {
            runCatching {
                adapter?.bondedDevices?.map {
                    BtPeerDevice(
                        name = it.name?.takeIf { n -> n.isNotBlank() } ?: "Paired Device",
                        address = it.address,
                        isPaired = true
                    )
                }?.sortedBy { it.name } ?: emptyList()
            }.getOrDefault(emptyList())
        } else emptyList()

        val localName = if (supported && perms) {
            runCatching { adapter?.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Android Player"
        } else "Android Player"

        _uiState.update {
            it.copy(
                isSupported = supported,
                isEnabled = enabled,
                hasPermissions = perms,
                localDeviceName = localName,
                pairedDevices = paired,
                status = if (!supported) BtConnectionStatus.UNAVAILABLE else it.status
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery() {
        refreshStatus()
        val btAdapter = adapter ?: return
        if (!btAdapter.isEnabled || !hasBtPermissions()) return
        ensureReceiverRegistered()
        _uiState.update { it.copy(discoveredDevices = emptyList(), isDiscovering = true, statusNote = "Scanning for nearby tables...") }
        runCatching {
            if (btAdapter.isDiscovering) btAdapter.cancelDiscovery()
            btAdapter.startDiscovery()
        }
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        if (!hasBtPermissions()) return
        runCatching { adapter?.cancelDiscovery() }
        _uiState.update { it.copy(isDiscovering = false) }
    }

    @SuppressLint("MissingPermission")
    fun startHosting() {
        refreshStatus()
        if (adapter == null || !adapter.isEnabled || !hasBtPermissions()) {
            _uiState.update { it.copy(statusNote = "Enable Bluetooth & grant permissions to host a table.") }
            return
        }
        manualDisconnect = false
        closeSockets()
        _uiState.update {
            it.copy(
                status = BtConnectionStatus.HOSTING_WAITING,
                isHost = true,
                statusNote = "Listening for opponent invitation..."
            )
        }
        acceptJob = scope.launch {
            try {
                val srv = adapter.listenUsingRfcommWithServiceRecord(SERVICE_NAME, SERVICE_UUID)
                serverSocket = srv
                val sock = srv.accept() // blocks until peer connects
                runCatching { srv.close() }
                serverSocket = null
                pendingSocket = sock
                val remote = sock.remoteDevice
                val peer = BtPeerDevice(
                    name = runCatching { remote.name }.getOrNull() ?: "Challenger",
                    address = remote.address,
                    isPaired = remote.bondState == BluetoothDevice.BOND_BONDED
                )
                _uiState.update {
                    it.copy(
                        status = BtConnectionStatus.PENDING_INVITE_APPROVAL,
                        pendingIncomingPeer = peer,
                        statusNote = "Connection request from ${peer.name}"
                    )
                }
            } catch (e: Throwable) {
                if (!manualDisconnect) {
                    _uiState.update {
                        it.copy(
                            status = BtConnectionStatus.IDLE,
                            statusNote = "Host listener stopped: ${e.message ?: "Cancelled"}"
                        )
                    }
                }
            }
        }
    }

    fun acceptIncomingInvite() {
        val sock = pendingSocket ?: return
        val peer = _uiState.value.pendingIncomingPeer ?: return
        pendingSocket = null
        _uiState.update { it.copy(pendingIncomingPeer = null) }
        attachConnectedSocket(sock, peer, asHost = true)
    }

    fun rejectIncomingInvite() {
        runCatching { pendingSocket?.close() }
        pendingSocket = null
        _uiState.update {
            it.copy(
                pendingIncomingPeer = null,
                status = BtConnectionStatus.IDLE,
                statusNote = "Invitation declined."
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToPeer(peer: BtPeerDevice) {
        refreshStatus()
        if (adapter == null || !adapter.isEnabled || !hasBtPermissions()) return
        stopDiscovery()
        manualDisconnect = false
        closeSockets()
        lastPeerAddress = peer.address

        _uiState.update {
            it.copy(
                status = BtConnectionStatus.CONNECTING,
                isHost = false,
                statusNote = "Connecting to ${peer.name}..."
            )
        }

        scope.launch {
            try {
                val device = adapter.getRemoteDevice(peer.address)
                val sock = device.createRfcommSocketToServiceRecord(SERVICE_UUID)
                sock.connect()
                attachConnectedSocket(sock, peer, asHost = false)
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        status = BtConnectionStatus.DISCONNECTED,
                        statusNote = "Connection failed: ${e.message ?: "Peer unreachable"}"
                    )
                }
            }
        }
    }

    private fun attachConnectedSocket(socket: BluetoothSocket, peer: BtPeerDevice, asHost: Boolean) {
        activeSocket = socket
        lastPeerAddress = peer.address
        writer = BufferedWriter(OutputStreamWriter(socket.outputStream, Charsets.UTF_8))

        _uiState.update {
            it.copy(
                status = BtConnectionStatus.CONNECTED,
                connectedPeer = peer,
                isHost = asHost,
                statusNote = "Connected to ${peer.name}"
            )
        }

        readJob = scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(socket.inputStream, Charsets.UTF_8))
                while (isActive) {
                    val line = reader.readLine() ?: break
                    parseMessage(line)?.let { msg ->
                        _incomingMessages.emit(msg)
                    }
                }
            } catch (_: Throwable) {
            } finally {
                if (!manualDisconnect) {
                    handleUnexpectedDisconnect(peer)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleUnexpectedDisconnect(peer: BtPeerDevice) {
        runCatching { activeSocket?.close() }
        activeSocket = null
        writer = null
        _uiState.update {
            it.copy(
                status = BtConnectionStatus.RECONNECTING,
                statusNote = "Connection lost with ${peer.name}. Attempting to reconnect..."
            )
        }
        scope.launch {
            if (_uiState.value.isHost) {
                // Re-open host listener briefly for reconnection
                startHosting()
                return@launch
            }
            val addr = lastPeerAddress ?: return@launch
            repeat(3) { attempt ->
                if (manualDisconnect) return@launch
                delay(1800L)
                val ok = runCatching {
                    val device = adapter?.getRemoteDevice(addr) ?: return@runCatching false
                    val sock = device.createRfcommSocketToServiceRecord(SERVICE_UUID)
                    sock.connect()
                    attachConnectedSocket(sock, peer, asHost = false)
                    true
                }.getOrDefault(false)
                if (ok) return@launch
                _uiState.update {
                    it.copy(statusNote = "Reconnect attempt ${attempt + 1}/3 failed...")
                }
            }
            _uiState.update {
                it.copy(
                    status = BtConnectionStatus.DISCONNECTED,
                    statusNote = "${peer.name} disconnected."
                )
            }
        }
    }

    fun sendMessage(msg: BtGameMessage) {
        val w = writer ?: return
        val json = encodeMessage(msg)
        scope.launch {
            runCatching {
                w.write(json)
                w.newLine()
                w.flush()
            }
        }
    }

    fun disconnect() {
        manualDisconnect = true
        closeSockets()
        _uiState.update {
            it.copy(
                status = BtConnectionStatus.IDLE,
                connectedPeer = null,
                pendingIncomingPeer = null,
                statusNote = "Disconnected"
            )
        }
    }

    private fun closeSockets() {
        acceptJob?.cancel()
        readJob?.cancel()
        runCatching { serverSocket?.close() }
        runCatching { pendingSocket?.close() }
        runCatching { activeSocket?.close() }
        serverSocket = null
        pendingSocket = null
        activeSocket = null
        writer = null
    }

    private fun ensureReceiverRegistered() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        appContext.registerReceiver(discoveryReceiver, filter)
        receiverRegistered = true
    }

    fun release() {
        manualDisconnect = true
        stopDiscovery()
        closeSockets()
        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(discoveryReceiver) }
            receiverRegistered = false
        }
    }

    // --- Wire Protocol Serialization ---

    private fun encodeMessage(msg: BtGameMessage): String {
        val obj = JSONObject()
        when (msg) {
            is BtGameMessage.MatchHello -> {
                obj.put("type", "HELLO")
                obj.put("hostName", msg.hostName)
                obj.put("mode", msg.mode.name)
                obj.put("target", msg.targetPoints)
                obj.put("cube", msg.useDoublingCube)
                obj.put("crawford", msg.useCrawfordRule)
            }
            is BtGameMessage.OpeningRoll -> {
                obj.put("type", "OPENING")
                obj.put("w", msg.whiteDie)
                obj.put("b", msg.blackDie)
            }
            is BtGameMessage.DiceRolled -> {
                obj.put("type", "ROLL")
                obj.put("d1", msg.die1)
                obj.put("d2", msg.die2)
            }
            is BtGameMessage.MoveApplied -> {
                obj.put("type", "MOVE")
                obj.put("player", msg.step.player.name)
                obj.put("from", msg.step.from)
                obj.put("to", msg.step.to)
                obj.put("die", msg.step.dieUsed)
                obj.put("hit", msg.step.isHit)
            }
            BtGameMessage.UndoRequested -> obj.put("type", "UNDO")
            BtGameMessage.EndTurn -> obj.put("type", "END_TURN")
            BtGameMessage.DoubleOffer -> obj.put("type", "DOUBLE_OFFER")
            is BtGameMessage.DoubleResponse -> {
                obj.put("type", "DOUBLE_RESP")
                obj.put("acc", msg.accepted)
            }
            BtGameMessage.RematchRequest -> obj.put("type", "REMATCH")
            is BtGameMessage.FullStateSync -> {
                obj.put("type", "SYNC")
                obj.put("payload", msg.stateJson)
            }
        }
        return obj.toString()
    }

    private fun parseMessage(line: String): BtGameMessage? {
        return runCatching {
            val obj = JSONObject(line)
            when (obj.getString("type")) {
                "HELLO" -> BtGameMessage.MatchHello(
                    hostName = obj.getString("hostName"),
                    mode = GameMode.valueOf(obj.getString("mode")),
                    targetPoints = obj.getInt("target"),
                    useDoublingCube = obj.getBoolean("cube"),
                    useCrawfordRule = obj.getBoolean("crawford")
                )
                "OPENING" -> BtGameMessage.OpeningRoll(obj.getInt("w"), obj.getInt("b"))
                "ROLL" -> BtGameMessage.DiceRolled(obj.getInt("d1"), obj.getInt("d2"))
                "MOVE" -> BtGameMessage.MoveApplied(
                    MoveStep(
                        player = Player.valueOf(obj.getString("player")),
                        from = obj.getInt("from"),
                        to = obj.getInt("to"),
                        dieUsed = obj.getInt("die"),
                        isHit = obj.getBoolean("hit")
                    )
                )
                "UNDO" -> BtGameMessage.UndoRequested
                "END_TURN" -> BtGameMessage.EndTurn
                "DOUBLE_OFFER" -> BtGameMessage.DoubleOffer
                "DOUBLE_RESP" -> BtGameMessage.DoubleResponse(obj.getBoolean("acc"))
                "REMATCH" -> BtGameMessage.RematchRequest
                "SYNC" -> BtGameMessage.FullStateSync(obj.getString("payload"))
                else -> null
            }
        }.getOrNull()
    }

    fun serializeBoardState(state: BoardState): String {
        val obj = JSONObject()
        obj.put("points", JSONArray(state.points))
        obj.put("wBar", state.whiteBar)
        obj.put("bBar", state.blackBar)
        obj.put("wOff", state.whiteOff)
        obj.put("bOff", state.blackOff)
        obj.put("mode", state.mode.name)
        obj.put("turn", state.currentTurn.name)
        obj.put("phase", state.turnPhase.name)
        obj.put("dice", JSONArray(state.dice))
        obj.put("rem", JSONArray(state.remainingDice))
        obj.put("cube", state.cubeValue)
        obj.put("cubeOwner", state.cubeOwner?.name ?: "")
        obj.put("wScore", state.whiteScore)
        obj.put("bScore", state.blackScore)
        return obj.toString()
    }

    fun deserializeBoardState(raw: String, current: BoardState): BoardState? {
        return runCatching {
            val obj = JSONObject(raw)
            val ptsArr = obj.getJSONArray("points")
            val pts = List(24) { idx -> ptsArr.getInt(idx) }
            val diceArr = obj.getJSONArray("dice")
            val dice = List(diceArr.length()) { idx -> diceArr.getInt(idx) }
            val remArr = obj.getJSONArray("rem")
            val rem = List(remArr.length()) { idx -> remArr.getInt(idx) }
            val ownerStr = obj.optString("cubeOwner", "")
            current.copy(
                points = pts,
                whiteBar = obj.getInt("wBar"),
                blackBar = obj.getInt("bBar"),
                whiteOff = obj.getInt("wOff"),
                blackOff = obj.getInt("bOff"),
                mode = GameMode.valueOf(obj.getString("mode")),
                currentTurn = Player.valueOf(obj.getString("turn")),
                turnPhase = TurnPhase.valueOf(obj.getString("phase")),
                dice = dice,
                remainingDice = rem,
                cubeValue = obj.getInt("cube"),
                cubeOwner = if (ownerStr.isEmpty()) null else Player.valueOf(ownerStr),
                whiteScore = obj.getInt("wScore"),
                blackScore = obj.getInt("bScore")
            )
        }.getOrNull()
    }
}
