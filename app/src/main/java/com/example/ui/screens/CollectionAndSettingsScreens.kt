package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.CardCatalog
import com.example.model.CardDefinition
import com.example.model.CardKind
import com.example.model.CursorIdol
import com.example.model.UserSettings
import com.example.ui.components.GothicCardView
import com.example.ui.components.GothicParchmentButton
import com.example.ui.components.UnitStickerArt
import com.example.ui.theme.BoneParchment
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.CovenantGold
import com.example.ui.theme.CrimsonBlood
import com.example.ui.theme.InkBlack
import com.example.ui.theme.ObsidianDark
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmVellum

private enum class CollectionTab(val label: String) {
    ALL("All Cards"),
    UNITS("Units"),
    IDOLS("Idols & Relics")
}

@Composable
fun CollectionScreen(
    discoveredIds: Set<String>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableStateOf(CollectionTab.ALL) }
    var inspectedCard by remember { mutableStateOf<CardDefinition?>(null) }

    val cardsToShow = remember(selectedTab) {
        when (selectedTab) {
            CollectionTab.ALL -> CardCatalog.allCards
            CollectionTab.UNITS -> CardCatalog.allCards.filter { it.kind == CardKind.UNIT }
            CollectionTab.IDOLS -> emptyList()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(CharcoalPanel)
                        .border(1.dp, StoneBorder, CircleShape)
                        .testTag("collection_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = BoneParchment
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Grimoire Collection",
                        style = MaterialTheme.typography.headlineMedium.copy(color = BoneParchment)
                    )
                    Text(
                        text = "Discovered: ${discoveredIds.size} / ${CardCatalog.allCards.size} Cards",
                        style = MaterialTheme.typography.labelSmall.copy(color = CovenantGold)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CollectionTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonBlood,
                            selectedLabelColor = BoneParchment,
                            containerColor = CharcoalPanel,
                            labelColor = WarmVellum
                        )
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (selectedTab == CollectionTab.IDOLS) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Cursor Idols",
                        style = MaterialTheme.typography.titleLarge.copy(color = CovenantGold)
                    )
                    CursorIdol.entries.forEach { idol ->
                        Surface(
                            color = CharcoalPanel,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.5.dp, idol.accentColor)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "${idol.title} — ${idol.abilityName} (${idol.cooldownSec.toInt()}s)",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = BoneParchment,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = idol.description,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = WarmVellum)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Relics",
                        style = MaterialTheme.typography.titleLarge.copy(color = CovenantGold)
                    )
                    CardCatalog.allRelics.forEach { relic ->
                        Surface(
                            color = CharcoalPanel,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, StoneBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = relic.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = BoneParchment,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = relic.description,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = WarmVellum)
                                )
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 140.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(cardsToShow, key = { it.id }) { card ->
                        val discovered = card.id in discoveredIds
                        Box(modifier = Modifier.alpha(if (discovered) 1f else 0.55f)) {
                            GothicCardView(
                                definition = card,
                                showViewButton = false,
                                onClick = { inspectedCard = card },
                                modifier = Modifier.height(210.dp)
                            )
                            if (!discovered) {
                                Surface(
                                    color = ObsidianDark.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = "UNSEEN",
                                        style = MaterialTheme.typography.labelSmall.copy(color = WarmVellum),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        inspectedCard?.let { card ->
            Dialog(onDismissRequest = { inspectedCard = null }) {
                Surface(
                    color = BoneParchment,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(3.dp, InkBlack)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        UnitStickerArt(artType = card.artType, modifier = Modifier.size(86.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = card.name,
                            style = MaterialTheme.typography.headlineMedium.copy(color = InkBlack)
                        )
                        Text(
                            text = "${card.archetype.name} • ATK ${card.baseAtk}",
                            style = MaterialTheme.typography.labelMedium.copy(color = CrimsonBlood)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = card.effectSummary,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = InkBlack,
                                fontWeight = FontWeight.SemiBold
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = card.lore,
                            style = MaterialTheme.typography.bodyMedium.copy(color = InkBlack.copy(alpha = 0.8f)),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        GothicParchmentButton(
                            text = "Close",
                            onClick = { inspectedCard = null },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onToggleSoundHaptics: (Boolean) -> Unit,
    onSetDefaultSpeed: (Int) -> Unit,
    onToggleDamageNumbers: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(CharcoalPanel)
                        .border(1.dp, StoneBorder, CircleShape)
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = BoneParchment
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium.copy(color = BoneParchment)
                )
            }

            Surface(
                color = CharcoalPanel,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.5.dp, StoneBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tactile Feedback",
                                style = MaterialTheme.typography.titleMedium.copy(color = BoneParchment)
                            )
                            Text(
                                text = "Subtle pulses on Covenant & Devour triggers.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = WarmVellum.copy(alpha = 0.75f))
                            )
                        }
                        Switch(
                            checked = settings.soundHapticsEnabled,
                            onCheckedChange = onToggleSoundHaptics,
                            colors = SwitchDefaults.colors(checkedThumbColor = BoneParchment, checkedTrackColor = CrimsonBlood)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Floating Damage Numbers",
                                style = MaterialTheme.typography.titleMedium.copy(color = BoneParchment)
                            )
                            Text(
                                text = "Display +ATK and Soul pops above board tiles.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = WarmVellum.copy(alpha = 0.75f))
                            )
                        }
                        Switch(
                            checked = settings.showDamageNumbers,
                            onCheckedChange = onToggleDamageNumbers,
                            colors = SwitchDefaults.colors(checkedThumbColor = BoneParchment, checkedTrackColor = CrimsonBlood)
                        )
                    }

                    Column {
                        Text(
                            text = "Default Battle Speed",
                            style = MaterialTheme.typography.titleMedium.copy(color = BoneParchment)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(1, 2, 3).forEach { speed ->
                                val active = settings.defaultSpeed == speed
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSetDefaultSpeed(speed) },
                                    color = if (active) CrimsonBlood else ObsidianDark,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.5.dp, if (active) BoneParchment else StoneBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${speed}x",
                                            style = MaterialTheme.typography.titleMedium.copy(color = BoneParchment)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                color = CharcoalPanel,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StoneBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Grimoire Stats",
                        style = MaterialTheme.typography.titleMedium.copy(color = CovenantGold)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Runs Completed: ${settings.runsCompleted}  •  Best Wave Reached: ${settings.bestWaveReached}",
                        style = MaterialTheme.typography.bodyMedium.copy(color = BoneParchment)
                    )
                    Spacer(Modifier.height(12.dp))
                    GothicParchmentButton(
                        text = "Reset Grimoire Stats",
                        onClick = onResetProgress,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            GothicParchmentButton(
                text = "Return",
                onClick = onBack,
                accentHighlight = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
