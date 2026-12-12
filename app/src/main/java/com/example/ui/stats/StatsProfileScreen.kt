package com.example.ui.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.customization.BoardSkin
import com.example.customization.DiceSkin
import com.example.ui.GameViewModel
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldBaize
import com.example.ui.theme.MahoganyContainer
import com.example.ui.theme.RubyCrimson
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsProfileScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val recentMatches by viewModel.recentMatches.collectAsStateWithLifecycle()

    var showEditProfile by remember { mutableStateOf(false) }

    val winRate = if (profile.totalGames > 0) {
        (profile.wins.toFloat() / profile.totalGames.toFloat() * 100f)
    } else 0f

    val favBoard = remember(profile.boardSkinUsageJson) {
        topUsedKey(profile.boardSkinUsageJson)?.let { BoardSkin.fromId(it).displayName } ?: "Dark Walnut"
    }
    val favDice = remember(profile.diceSkinUsageJson) {
        topUsedKey(profile.diceSkinUsageJson)?.let { DiceSkin.fromId(it).displayName } ?: "Classic Ivory"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile & Statistics", style = MaterialTheme.typography.headlineLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            // Player Profile Header
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MahoganyContainer),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_crest_emblem),
                            contentDescription = "Player Crest",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.headlineLarge)
                            Text(
                                text = "${profile.totalGames} Matches • ${formatDuration(profile.totalTimePlayedSec)} Played",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showEditProfile = true },
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = BurnishedGold)
                        }
                    }
                }
            }

            // Donut Win-Rate Chart & Mode Breakdown Chart
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MahoganyContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 18f, cap = StrokeCap.Round)
                                drawArc(
                                    color = RubyCrimson.copy(alpha = 0.35f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = stroke
                                )
                                val sweep = (winRate / 100f) * 360f
                                if (sweep > 0f) {
                                    drawArc(
                                        color = BurnishedGold,
                                        startAngle = -90f,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = stroke
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${winRate.toInt()}%",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = BurnishedGold
                                )
                                Text("Win Rate", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Spacer(Modifier.width(18.dp))

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ModeProgressBar(
                                label = "Short Backgammon (${profile.shortWins}/${profile.shortGames})",
                                ratio = if (profile.shortGames > 0) profile.shortWins.toFloat() / profile.shortGames else 0f,
                                barColor = EmeraldBaize
                            )
                            ModeProgressBar(
                                label = "Long Nərd (${profile.longWins}/${profile.longGames})",
                                ratio = if (profile.longGames > 0) profile.longWins.toFloat() / profile.longGames else 0f,
                                barColor = BurnishedGold
                            )
                        }
                    }
                }
            }

            // Detailed Stats Grid
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatBox("Wins / Losses", "${profile.wins} / ${profile.losses}", Modifier.weight(1f))
                    StatBox("Best Win Streak", "${profile.longestWinStreak}", Modifier.weight(1f))
                    StatBox("Worst Lose Streak", "${profile.longestLoseStreak}", Modifier.weight(1f))
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatBox("Borne Off", "${profile.totalCheckersBorneOff}", Modifier.weight(1f))
                    StatBox("Gammons", "${profile.gammonsWon}", Modifier.weight(1f))
                    StatBox("Backgammons", "${profile.backgammonsWon}", Modifier.weight(1f))
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatBox("Favorite Board", favBoard, Modifier.weight(1f))
                    StatBox("Favorite Dice", favDice, Modifier.weight(1f))
                }
            }

            // Recent Match History
            item {
                Text("Recent Matches", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 6.dp))
            }
            if (recentMatches.isEmpty()) {
                item {
                    Surface(
                        color = MahoganyContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Complete your first game to populate your match ledger and performance charts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(recentMatches, key = { it.id }) { m ->
                    Card(colors = CardDefaults.cardColors(containerColor = MahoganyContainer)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${m.modeName} vs ${m.opponentLabel}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${m.winType} • ${formatDuration(m.durationSec)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (m.won) "VICTORY" else "DEFEAT",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (m.won) EmeraldBaize else RubyCrimson,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("${m.playerScore} - ${m.opponentScore}", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditProfile) {
        var name by remember { mutableStateOf(profile.name) }
        var avatar by remember { mutableIntStateOf(profile.avatarId) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Edit Player Profile") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateProfile(name, avatar)
                    showEditProfile = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MahoganyContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = BurnishedGold, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ModeProgressBar(label: String, ratio: Float, barColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.1f),
                size = size,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
            )
            if (ratio > 0f) {
                drawRoundRect(
                    color = barColor,
                    size = Size(size.width * ratio.coerceIn(0f, 1f), size.height),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
                )
            }
        }
    }
}

private fun topUsedKey(rawJson: String): String? {
    val obj = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
    var bestKey: String? = null
    var bestVal = -1
    val keys = obj.keys()
    while (keys.hasNext()) {
        val k = keys.next()
        val v = obj.optInt(k, 0)
        if (v > bestVal) {
            bestVal = v
            bestKey = k
        }
    }
    return bestKey
}

private fun formatDuration(seconds: Long): String {
    val mins = seconds / 60L
    val hrs = mins / 60L
    return when {
        hrs > 0 -> "${hrs}h ${mins % 60}m"
        mins > 0 -> "${mins}m ${seconds % 60}s"
        else -> "${seconds}s"
    }
}
