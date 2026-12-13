package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CardInstance
import com.example.model.GameEvent
import com.example.model.MapNode
import com.example.model.MapNodeType
import com.example.model.Relic
import com.example.model.ShopOffer
import com.example.ui.components.GothicCardView
import com.example.ui.components.GothicParchmentButton
import com.example.ui.components.SoulFlaskWidget
import com.example.ui.theme.BoneParchment
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.CovenantGold
import com.example.ui.theme.CrimsonBlood
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ObsidianDark
import com.example.ui.theme.PlagueEmerald
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmVellum

@Composable
fun MapScreen(
    nodes: List<MapNode>,
    souls: Int,
    rerolls: Int,
    altarIntegrity: Int,
    maxAltarIntegrity: Int,
    deck: List<CardInstance>,
    relics: List<Relic>,
    statusBanner: String?,
    onSelectNode: (MapNode) -> Unit,
    onOpenSettings: () -> Unit,
    onRetreatToTitle: () -> Unit
) {
    BackHandler(onBack = onRetreatToTitle)
    var showLegend by remember { mutableStateOf(false) }

    val nodesByRow = remember(nodes) {
        nodes.groupBy { it.row }.toSortedMap(compareByDescending { it })
    }

    Box(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
        Image(
            painter = painterResource(id = R.drawable.img_battle_backdrop_1797170729962),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(VoidBlack.copy(alpha = 0.45f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Legend Toggle, Title, Settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { showLegend = !showLegend },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(CharcoalPanel)
                        .border(1.5.dp, StoneBorder, CircleShape)
                        .testTag("map_legend_button")
                ) {
                    Icon(
                        imageVector = if (showLegend) Icons.Filled.Close else Icons.Filled.Info,
                        contentDescription = "Map legend",
                        tint = BoneParchment
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "The Bone Road",
                        style = MaterialTheme.typography.titleLarge.copy(color = BoneParchment)
                    )
                    Text(
                        text = "Altar Integrity: ♥ $altarIntegrity/$maxAltarIntegrity",
                        style = MaterialTheme.typography.labelSmall.copy(color = CrimsonGlow)
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(CharcoalPanel)
                        .border(1.5.dp, StoneBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = BoneParchment
                    )
                }
            }

            if (!statusBanner.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = CharcoalPanel,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CovenantGold),
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()
                ) {
                    Text(
                        text = statusBanner,
                        style = MaterialTheme.typography.bodyMedium.copy(color = BoneParchment),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Parchment Road with Thorny Borders matching Screenshot 7
            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = WarmVellum,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(5.dp, InkBlack)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFFC5B9A1),
                                        WarmVellum,
                                        Color(0xFFBBA990)
                                    )
                                )
                            )
                            .border(2.dp, CrimsonBlood.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                    ) {
                        val scrollState = rememberScrollState()
                        val nodeCenters = remember(nodes) { mutableMapOf<String, Offset>() }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .padding(vertical = 20.dp, horizontal = 18.dp)
                        ) {
                            // Draw path connectors behind rows
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((nodesByRow.size * 86).dp)
                            ) {
                                val rowHeightPx = size.height / nodesByRow.size.coerceAtLeast(1)
                                nodes.forEach { n ->
                                    val rowNodes = nodesByRow[n.row] ?: emptyList()
                                    val idx = rowNodes.indexOfFirst { it.id == n.id }.coerceAtLeast(0)
                                    val yIndex = (nodesByRow.size - 1) - n.row
                                    val startX = size.width * ((idx + 1f) / (rowNodes.size + 1f))
                                    val startY = rowHeightPx * (yIndex + 0.5f)
                                    nodeCenters[n.id] = Offset(startX, startY)
                                }
                                nodes.forEach { n ->
                                    val start = nodeCenters[n.id] ?: return@forEach
                                    n.nextIds.forEach { nextId ->
                                        val end = nodeCenters[nextId] ?: return@forEach
                                        val activeEdge = n.completed && nodes.any { it.id == nextId && (it.available || it.completed) }
                                        drawLine(
                                            color = if (activeEdge) CrimsonBlood else InkMuted.copy(alpha = 0.55f),
                                            start = start,
                                            end = end,
                                            strokeWidth = if (activeEdge) 5f else 3f,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(22.dp)
                            ) {
                                nodesByRow.forEach { (_, rowNodes) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(64.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        rowNodes.forEach { node ->
                                            MapNodeButton(
                                                node = node,
                                                onClick = { onSelectNode(node) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Map Legend Panel on top-left when toggled
                if (showLegend) {
                    Surface(
                        color = ObsidianDark.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.5.dp, BoneParchment),
                        modifier = Modifier
                            .padding(10.dp)
                            .width(175.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MapNodeType.entries.forEach { type ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = nodeGlyph(type),
                                        fontSize = 15.sp,
                                        color = CrimsonGlow,
                                        modifier = Modifier.width(24.dp)
                                    )
                                    Text(
                                        text = type.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(color = BoneParchment)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Footer HUD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                SoulFlaskWidget(souls = souls, rerolls = rerolls)
                Surface(
                    color = CharcoalPanel,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.5.dp, StoneBorder)
                ) {
                    Text(
                        text = "Deck: ${deck.size}  •  Relics: ${relics.size}",
                        style = MaterialTheme.typography.labelMedium.copy(color = BoneParchment),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MapNodeButton(
    node: MapNode,
    onClick: () -> Unit
) {
    val bgColor = when {
        node.available -> BoneParchment
        node.completed -> InkMuted.copy(alpha = 0.35f)
        else -> WarmVellum.copy(alpha = 0.7f)
    }
    val borderColor = when {
        node.available -> CrimsonGlow
        node.completed -> CrimsonBlood
        else -> InkMuted
    }
    val glyphColor = when {
        node.available -> CrimsonBlood
        node.completed -> InkBlack.copy(alpha = 0.55f)
        else -> InkBlack
    }

    Surface(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .clickable(enabled = node.available, onClick = onClick)
            .testTag("map_node_${node.id}"),
        color = bgColor,
        shape = CircleShape,
        border = BorderStroke(if (node.available) 3.dp else 1.5.dp, borderColor),
        shadowElevation = if (node.available) 8.dp else 0.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (node.completed) "✓" else nodeGlyph(node.type),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = glyphColor
            )
            Text(
                text = node.type.label.take(5),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = glyphColor,
                    fontSize = 8.sp
                )
            )
        }
    }
}

private fun nodeGlyph(type: MapNodeType): String = when (type) {
    MapNodeType.BOSS -> "☠"
    MapNodeType.BATTLE -> "⚔"
    MapNodeType.ELITE -> "♛"
    MapNodeType.EVENT -> "?"
    MapNodeType.TREASURE -> "⛃"
    MapNodeType.SHOP -> "⚖"
    MapNodeType.UPGRADE -> "⚒"
}

@Composable
fun EventScreen(
    event: GameEvent,
    outcomeText: String?,
    souls: Int,
    rerolls: Int,
    onChoose: (String) -> Unit,
    onContinue: () -> Unit
) {
    BackHandler(enabled = outcomeText != null, onBack = onContinue)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 500.dp).fillMaxWidth(),
            color = BoneParchment,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(3.dp, InkBlack)
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "?",
                    style = MaterialTheme.typography.displayLarge.copy(color = CrimsonBlood)
                )
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.headlineMedium.copy(color = InkBlack),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = outcomeText ?: event.narrative,
                    style = MaterialTheme.typography.bodyLarge.copy(color = InkBlack),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))

                if (outcomeText == null) {
                    event.choices.forEach { choice ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onChoose(choice.id) }
                                .testTag("event_choice_${choice.id}"),
                            color = WarmVellum,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.5.dp, InkBlack)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = choice.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = InkBlack,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = choice.outcomePreview,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = CrimsonBlood)
                                )
                            }
                        }
                    }
                } else {
                    GothicParchmentButton(
                        text = "Return to Bone Road",
                        onClick = onContinue,
                        accentHighlight = true,
                        testTag = "event_continue_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Souls: $souls  •  Rerolls: $rerolls",
                    style = MaterialTheme.typography.labelMedium.copy(color = InkMuted)
                )
            }
        }
    }
}

@Composable
fun ShopScreen(
    offers: List<ShopOffer>,
    souls: Int,
    rerolls: Int,
    statusBanner: String?,
    onBuy: (String) -> Unit,
    onLeave: () -> Unit
) {
    BackHandler(onBack = onLeave)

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
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Merchant of Ash",
                    style = MaterialTheme.typography.headlineMedium.copy(color = BoneParchment)
                )
                Text(
                    text = statusBanner ?: "Trade Souls for new fiends, Meat, or Rerolls.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = CovenantGold),
                    textAlign = TextAlign.Center
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(offers.filter { it.card != null }, key = { it.id }) { offer ->
                    val card = offer.card!!
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        GothicCardView(
                            definition = card,
                            showViewButton = false,
                            onClick = if (!offer.sold) { { onBuy(offer.id) } } else null,
                            modifier = Modifier.size(width = 136.dp, height = 216.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        GothicParchmentButton(
                            text = if (offer.sold) "Sold" else "${offer.price} Souls",
                            enabled = !offer.sold && souls >= offer.price,
                            onClick = { onBuy(offer.id) },
                            modifier = Modifier.width(136.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                offers.filter { it.card == null }.forEach { offer ->
                    val label = when {
                        offer.isRerollPack -> "+2 Rerolls (${offer.price}S)"
                        else -> "+1 Integrity (${offer.price}S)"
                    }
                    GothicParchmentButton(
                        text = if (offer.sold) "Sold" else label,
                        enabled = !offer.sold && souls >= offer.price,
                        onClick = { onBuy(offer.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                SoulFlaskWidget(souls = souls, rerolls = rerolls)
                GothicParchmentButton(
                    text = "Leave Shop",
                    onClick = onLeave,
                    accentHighlight = true,
                    testTag = "shop_leave_button",
                    modifier = Modifier.width(150.dp)
                )
            }
        }
    }
}

@Composable
fun UpgradeScreen(
    deck: List<CardInstance>,
    onUpgradeCard: (String) -> Unit,
    onSkip: () -> Unit
) {
    BackHandler(onBack = onSkip)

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
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Crimson Anvil",
                    style = MaterialTheme.typography.headlineMedium.copy(color = BoneParchment)
                )
                Text(
                    text = "Select a card to forge (+5 ATK & +20% SPD, or Covenant Bless Meat).",
                    style = MaterialTheme.typography.bodyMedium.copy(color = WarmVellum),
                    textAlign = TextAlign.Center
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(deck, key = { it.instanceId }) { card ->
                    GothicCardView(
                        definition = card.definition,
                        instance = card,
                        showViewButton = false,
                        onClick = { onUpgradeCard(card.instanceId) },
                        testTag = "upgrade_card_${card.instanceId}",
                        modifier = Modifier.size(width = 144.dp, height = 228.dp)
                    )
                }
            }

            GothicParchmentButton(
                text = "Skip Anvil",
                onClick = onSkip,
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            )
        }
    }
}

@Composable
fun RunEndScreen(
    victory: Boolean,
    souls: Int,
    deckSize: Int,
    relicsCount: Int,
    onPlayAgain: () -> Unit,
    onReturnTitle: () -> Unit
) {
    BackHandler(onBack = onReturnTitle)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            color = CharcoalPanel,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(2.dp, if (victory) CovenantGold else CrimsonBlood)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (victory) "SERAPH VANQUISHED" else "ALTAR SHATTERED",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = if (victory) CovenantGold else CrimsonGlow
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (victory) {
                        "The tattered wings fall silent. Your Covenant reigns over the Bone Road."
                    } else {
                        "The encroaching choir overwhelmed your 4x4 grid. Rise again with a sharper pact."
                    },
                    style = MaterialTheme.typography.bodyLarge.copy(color = BoneParchment),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Souls Harvested: $souls  •  Deck: $deckSize  •  Relics: $relicsCount",
                    style = MaterialTheme.typography.labelMedium.copy(color = PlagueEmerald),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))
                GothicParchmentButton(
                    text = "New Covenant Run",
                    onClick = onPlayAgain,
                    accentHighlight = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                GothicParchmentButton(
                    text = "Title Screen",
                    onClick = onReturnTitle,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
