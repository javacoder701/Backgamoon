package com.example.ui.customization

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.customization.BoardLighting
import com.example.customization.BoardSkin
import com.example.customization.CheckerSkin
import com.example.customization.CustomizationConfig
import com.example.customization.DiceSkin
import com.example.customization.TabletopEnvironment
import com.example.data.BoardPerspective
import com.example.dice.DicePhysics
import com.example.engine.BackgammonRules
import com.example.engine.GameMode
import com.example.ui.GameViewModel
import com.example.ui.board.BackgammonBoardCanvas
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.MahoganyContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizationScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit
) {
    val savedConfig by viewModel.customization.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var draft by remember(savedConfig) { mutableStateOf(savedConfig) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSavePresetDialog by remember { mutableStateOf(false) }

    val previewBoard = remember { BackgammonRules.createInitialBoard(GameMode.SHORT_BACKGAMMON) }
    val previewDice = remember { DicePhysics.createRestingPair(6, 5, x1 = 0.68f, y1 = 0.50f, x2 = 0.80f, y2 = 0.52f) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Atelier & Table Skins", style = MaterialTheme.typography.headlineLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showSavePresetDialog = true }) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = "Save Preset")
                    }
                    Button(
                        onClick = {
                            viewModel.playClickSound()
                            viewModel.saveCustomization(draft)
                            onBack()
                        },
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("apply_customization_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Apply")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            // Live Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(215.dp)
                    .background(Brush.verticalGradient(listOf(draft.environment.topColor, draft.environment.bottomColor)))
                    .padding(12.dp)
            ) {
                BackgammonBoardCanvas(
                    board = previewBoard,
                    customization = draft,
                    perspective = settings.boardPerspective,
                    leftHanded = settings.leftHandedMode,
                    showLegalHighlights = false,
                    selectedPoint = null,
                    legalSources = emptySet(),
                    legalDestinations = emptySet(),
                    diceBodies = previewDice,
                    isRollingDice = false,
                    isHoldingDice = false,
                    throwVector = Offset.Zero,
                    animatingCheckers = emptyList(),
                    manualDiceEnabled = false,
                    canRollNow = false,
                    onPointTapped = {},
                    onDiceHoldStart = {},
                    onDiceDrag = { _, _, _, _ -> },
                    onDiceRelease = { _, _, _, _ -> },
                    onDiceTapRoll = {}
                )
                Surface(
                    color = Color(0xAA14110F),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                ) {
                    Text(
                        text = "LIVE PREVIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = BurnishedGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                listOf("Boards", "Checkers", "Dice", "Studio").forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        items(BoardSkin.entries) { skin ->
                            val selected = draft.boardSkinId == skin.id
                            SkinChoiceCard(
                                title = skin.displayName,
                                subtitle = skin.subtitle,
                                swatches = listOf(skin.frameOuter, skin.surfaceColor, skin.pointLight, skin.pointDark),
                                selected = selected,
                                onClick = {
                                    viewModel.playClickSound()
                                    draft = draft.copy(
                                        boardSkinId = skin.id,
                                        customSurfaceArgb = null,
                                        customFrameArgb = null,
                                        customPointLightArgb = null,
                                        customPointDarkArgb = null
                                    )
                                }
                            )
                        }
                    }
                    1 -> {
                        items(CheckerSkin.entries) { skin ->
                            val selected = draft.checkerSkinId == skin.id
                            SkinChoiceCard(
                                title = skin.displayName,
                                subtitle = skin.subtitle,
                                swatches = listOf(skin.p1Base, skin.p1Rim, skin.p2Base, skin.p2Rim),
                                selected = selected,
                                onClick = {
                                    viewModel.playClickSound()
                                    draft = draft.copy(
                                        checkerSkinId = skin.id,
                                        customP1CheckerArgb = null,
                                        customP2CheckerArgb = null
                                    )
                                }
                            )
                        }
                    }
                    2 -> {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MahoganyContainer)) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        "Dice Size (${String.format("%.2f", draft.diceSizeScale)}×)",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Slider(
                                        value = draft.diceSizeScale,
                                        onValueChange = { draft = draft.copy(diceSizeScale = it) },
                                        valueRange = 0.80f..1.30f
                                    )
                                }
                            }
                        }
                        items(DiceSkin.entries) { skin ->
                            val selected = draft.diceSkinId == skin.id
                            SkinChoiceCard(
                                title = skin.displayName,
                                subtitle = "${skin.subtitle} • Acoustic: ${skin.material.name.lowercase()}",
                                swatches = listOf(skin.bodyColor, skin.pipColor, skin.pipSixAccent, skin.borderColor),
                                selected = selected,
                                onClick = {
                                    viewModel.playClickSound()
                                    draft = draft.copy(diceSkinId = skin.id, customDiceArgb = null)
                                }
                            )
                        }
                    }
                    3 -> {
                        // Independent surface, frame, point, checker, dice color overrides + lighting + environment + presets
                        item {
                            Text("Board Lighting", style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(BoardLighting.entries) { light ->
                                    FilterChip(
                                        selected = draft.lightingId == light.id,
                                        onClick = { draft = draft.copy(lightingId = light.id) },
                                        label = { Text(light.displayName) }
                                    )
                                }
                            }
                        }
                        item {
                            Text("Tabletop Environment", style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(TabletopEnvironment.entries) { env ->
                                    FilterChip(
                                        selected = draft.environmentId == env.id,
                                        onClick = { draft = draft.copy(environmentId = env.id) },
                                        label = { Text(env.displayName) }
                                    )
                                }
                            }
                        }
                        item {
                            ColorOverrideRow(
                                label = "Playing Surface Color",
                                currentArgb = draft.customSurfaceArgb,
                                palette = listOf(0xFF2D211A, 0xFF124D36, 0xFF132642, 0xFF421A17, 0xFFDDC7A0, 0xFFE8E4DC),
                                onSelect = { draft = draft.copy(customSurfaceArgb = it) }
                            )
                        }
                        item {
                            ColorOverrideRow(
                                label = "Board Frame Color",
                                currentArgb = draft.customFrameArgb,
                                palette = listOf(0xFF21140E, 0xFF4A2B18, 0xFF0E0E10, 0xFF3D1310, 0xFF101D33, 0xFF3B2314),
                                onSelect = { draft = draft.copy(customFrameArgb = it) }
                            )
                        }
                        item {
                            ColorOverrideRow(
                                label = "Light Point Color",
                                currentArgb = draft.customPointLightArgb,
                                palette = listOf(0xFF8C6239, 0xFFD4AF37, 0xFFC93A3A, 0xFF4B7BB8, 0xFF248C8E, 0xFFD8D0C1),
                                onSelect = { draft = draft.copy(customPointLightArgb = it) }
                            )
                        }
                        item {
                            ColorOverrideRow(
                                label = "Dark Point Color",
                                currentArgb = draft.customPointDarkArgb,
                                palette = listOf(0xFF14100D, 0xFF26262B, 0xFF0A1424, 0xFF2B2019, 0xFFA8332E, 0xFFE6DEC8),
                                onSelect = { draft = draft.copy(customPointDarkArgb = it) }
                            )
                        }
                        item {
                            ColorOverrideRow(
                                label = "Player 1 Checker Color",
                                currentArgb = draft.customP1CheckerArgb,
                                palette = listOf(0xFFF2EAD9, 0xFFD6AC3A, 0xFFB9262B, 0xFFD8EFFA, 0xFFE7CFA8, 0xFFF5F6F7),
                                onSelect = { draft = draft.copy(customP1CheckerArgb = it) }
                            )
                        }
                        item {
                            ColorOverrideRow(
                                label = "Player 2 Checker Color",
                                currentArgb = draft.customP2CheckerArgb,
                                palette = listOf(0xFF1D1B1C, 0xFF3E2216, 0xFF1C4236, 0xFF4D2B7A, 0xFFC2C9D1, 0xFF3B414A),
                                onSelect = { draft = draft.copy(customP2CheckerArgb = it) }
                            )
                        }
                        item {
                            ColorOverrideRow(
                                label = "Dice Color Override",
                                currentArgb = draft.customDiceArgb,
                                palette = listOf(0xFFF3EAD8, 0xFF1A191B, 0xFFD9AE3B, 0xFFB31B26, 0xFF7B4326, 0xFF102421),
                                onSelect = { draft = draft.copy(customDiceArgb = it) }
                            )
                        }
                        item {
                            OutlinedButton(
                                onClick = { draft = CustomizationConfig() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Reset to Default Theme")
                            }
                        }
                        if (presets.isNotEmpty()) {
                            item {
                                Text("Saved Configurations", style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                            }
                            items(presets) { preset ->
                                Card(colors = CardDefaults.cardColors(containerColor = MahoganyContainer)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                draft = CustomizationConfig(
                                                    boardSkinId = preset.boardSkinId,
                                                    checkerSkinId = preset.checkerSkinId,
                                                    diceSkinId = preset.diceSkinId,
                                                    diceSizeScale = preset.diceSizeScale,
                                                    lightingId = preset.lightingId,
                                                    environmentId = preset.environmentId,
                                                    customSurfaceArgb = preset.customSurfaceArgb,
                                                    customFrameArgb = preset.customFrameArgb,
                                                    customPointLightArgb = preset.customPointLightArgb,
                                                    customPointDarkArgb = preset.customPointDarkArgb,
                                                    customP1CheckerArgb = preset.customP1CheckerArgb,
                                                    customP2CheckerArgb = preset.customP2CheckerArgb,
                                                    customDiceArgb = preset.customDiceArgb
                                                )
                                            }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(preset.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${BoardSkin.fromId(preset.boardSkinId).displayName} • ${DiceSkin.fromId(preset.diceSkinId).displayName}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { viewModel.deletePreset(preset.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Preset")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSavePresetDialog) {
        var presetName by remember { mutableStateOf("My Royal Table") }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text("Save Custom Configuration") },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Preset Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCustomizationPreset(presetName, draft)
                    showSavePresetDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SkinChoiceCard(
    title: String,
    subtitle: String,
    swatches: List<Color>,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MahoganyContainer
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) BurnishedGold else MaterialTheme.colorScheme.outline
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                swatches.forEach { col ->
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(col)
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    )
                }
                if (selected) {
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = BurnishedGold)
                }
            }
        }
    }
}

@Composable
private fun ColorOverrideRow(
    label: String,
    currentArgb: Long?,
    palette: List<Long>,
    onSelect: (Long?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            if (currentArgb != null) {
                TextButton(onClick = { onSelect(null) }) { Text("Default") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            palette.forEach { hex ->
                val active = currentArgb == hex
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (active) 3.dp else 1.dp,
                            color = if (active) BurnishedGold else Color.White.copy(alpha = 0.25f),
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}
