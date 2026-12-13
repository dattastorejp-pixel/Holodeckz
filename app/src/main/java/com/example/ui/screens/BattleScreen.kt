package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.engine.SynergyEngine
import com.example.model.BattlePhaseState
import com.example.model.BattleState
import com.example.model.BoardSlot
import com.example.model.CardDefinition
import com.example.model.CardInstance
import com.example.model.CardKind
import com.example.model.CombatLogEntry
import com.example.model.CursorIdol
import com.example.model.LootReward
import com.example.model.Relic
import com.example.model.RewardSessionState
import com.example.model.StatusEffectType
import com.example.ui.components.EnemyStickerArt
import com.example.ui.components.GothicCardView
import com.example.ui.components.GothicParchmentButton
import com.example.ui.components.SoulFlaskWidget
import com.example.ui.components.UnitStickerArt
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import com.example.ui.theme.BoneParchment
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.CovenantGold
import com.example.ui.theme.CrimsonBlood
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.InkBlack
import com.example.ui.theme.ObsidianDark
import com.example.ui.theme.PlagueEmerald
import com.example.ui.theme.SoulCyan
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.StoneTile
import com.example.ui.theme.StoneTileShadow
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmVellum

@Composable
fun BattleScreen(
    battle: BattleState,
    selectedIdol: CursorIdol,
    souls: Int,
    enemyMoney: Int = 0,
    rerolls: Int,
    altarIntegrity: Int,
    maxAltarIntegrity: Int,
    deck: List<CardInstance>,
    relics: List<Relic>,
    onBoardTileTap: (Int) -> Unit,
    onSelectHandCard: (String) -> Unit,
    onTriggerCursorAbility: () -> Unit,
    onTogglePause: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleDeckSheet: (Boolean) -> Unit,
    onInspectCard: (CardInstance?) -> Unit,
    onChooseCovenant: (CardDefinition) -> Unit,
    onRerollCovenant: () -> Unit,
    onSkipCovenant: () -> Unit,
    onSelectWaveReward: (CardDefinition) -> Unit = {},
    onRerollWaveReward: () -> Unit = {},
    onSkipWaveReward: () -> Unit = {},
    onClaimSouls: () -> Unit,
    onClaimRerolls: () -> Unit,
    onClaimRelic: () -> Unit,
    onContinueToMap: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetreatToTitle: () -> Unit
) {
    BackHandler {
        when {
            battle.inspectCard != null -> onInspectCard(null)
            battle.showDeckSheet -> onToggleDeckSheet(false)
            battle.rewardSession != null || battle.covenantOffer != null || battle.lootReward != null -> Unit
            else -> onTogglePause()
        }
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
                .background(VoidBlack.copy(alpha = 0.25f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD: Cursor Ability + Winged Threat Banner + Settings
            BattleTopHud(
                battle = battle,
                selectedIdol = selectedIdol,
                altarIntegrity = altarIntegrity,
                maxAltarIntegrity = maxAltarIntegrity,
                onTriggerCursorAbility = onTriggerCursorAbility,
                onOpenSettings = onOpenSettings
            )

            // Center: 4x4 Bone-Framed Stone Grid + Floating Numbers
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val boardSide = minOf(maxWidth - 8.dp, maxHeight - 8.dp, 380.dp)
                BattleGridBoard(
                    battle = battle,
                    onTileTap = onBoardTileTap,
                    onInspectSlot = { slot -> slot.card?.let(onInspectCard) },
                    modifier = Modifier.size(boardSide)
                )
            }

            // Deck-to-Grid Status Bar (all deck cards are active on grid; no direct placement from deck)
            BoardDeckStatusBar(
                placedCount = battle.board.count { it.card != null },
                deckCount = deck.size,
                hasSelectedBoardUnit = battle.selectedBoardIndex != null
            )

            // Compact Battle Event Log Strip (non-overlapping below hand bar)
            if (battle.combatLog.isNotEmpty()) {
                CombatLogTicker(entries = battle.combatLog)
            }

            Spacer(Modifier.height(4.dp))

            // Bottom Control Bar: Timer, Speed, Covenant Gauge, Soul Flask, Deck
            BattleBottomBar(
                battle = battle,
                souls = souls,
                enemyMoney = enemyMoney,
                rerolls = rerolls,
                deckCount = deck.size,
                relicsCount = relics.size,
                onTogglePause = onTogglePause,
                onCycleSpeed = onCycleSpeed,
                onOpenDeck = { onToggleDeckSheet(true) }
            )
        }

        // Wave-End Reward Selection Modal (Battle Paused)
        battle.rewardSession?.let { session ->
            WaveRewardSelectionOverlay(
                session = session,
                souls = souls,
                remainingTimeSec = battle.waveTimerSec,
                onSelectCard = onSelectWaveReward,
                onReroll = onRerollWaveReward,
                onSkip = onSkipWaveReward
            )
        }

        // Covenant Draft Modal
        battle.covenantOffer?.let { offers ->
            CovenantOfferOverlay(
                offers = offers,
                rerolls = rerolls,
                onChoose = onChooseCovenant,
                onReroll = onRerollCovenant,
                onSkip = onSkipCovenant
            )
        }

        // Loot Modal
        battle.lootReward?.let { loot ->
            LootRewardOverlay(
                loot = loot,
                onClaimSouls = onClaimSouls,
                onClaimRerolls = onClaimRerolls,
                onClaimRelic = onClaimRelic,
                onContinue = onContinueToMap
            )
        }

        // Deck & Relics Drawer Modal
        if (battle.showDeckSheet) {
            DeckOverviewDialog(
                deck = deck,
                relics = relics,
                onInspect = { card ->
                    onToggleDeckSheet(false)
                    onInspectCard(card)
                },
                onDismiss = { onToggleDeckSheet(false) }
            )
        }

        // Card Inspect Modal
        battle.inspectCard?.let { card ->
            CardInspectDialog(
                card = card,
                onDismiss = { onInspectCard(null) }
            )
        }

        // Pause Overlay
        if (battle.isPaused &&
            battle.rewardSession == null &&
            battle.covenantOffer == null &&
            battle.lootReward == null
        ) {
            Dialog(onDismissRequest = onTogglePause) {
                Surface(
                    color = CharcoalPanel,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(2.dp, BoneParchment)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Ritual Paused",
                            style = MaterialTheme.typography.headlineMedium.copy(color = BoneParchment)
                        )
                        Spacer(Modifier.height(16.dp))
                        GothicParchmentButton(
                            text = "Resume Battle",
                            onClick = onTogglePause,
                            accentHighlight = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        GothicParchmentButton(
                            text = "Abandon Run",
                            onClick = onRetreatToTitle,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BattleTopHud(
    battle: BattleState,
    selectedIdol: CursorIdol,
    altarIntegrity: Int,
    maxAltarIntegrity: Int,
    onTriggerCursorAbility: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val isReady = battle.cursorCooldownRemaining <= 0f
    val hpProgress by animateFloatAsState(
        targetValue = (battle.waveHp.toFloat() / battle.waveMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f),
        label = "waveHp"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Cursor Ability Trigger Button (minimum 48dp target)
        Surface(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .clickable(enabled = isReady, onClick = onTriggerCursorAbility)
                .testTag("cursor_ability_button"),
            color = if (isReady) CharcoalPanel else ObsidianDark,
            shape = CircleShape,
            border = BorderStroke(2.dp, if (isReady) selectedIdol.accentColor else StoneBorder)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (isReady) selectedIdol.accentColor else StoneBorder)
                    )
                    Text(
                        text = if (isReady) "CAST" else "${battle.cursorCooldownRemaining.toInt() + 1}s",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isReady) BoneParchment else WarmVellum.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                    )
                }
            }
        }

        // Winged Threat Boss/Wave Header
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_seraph_wings_1797170730863),
                    contentDescription = battle.enemyTitle,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(128.dp, 54.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tierPrefix = when {
                    battle.isBoss -> "[BOSS] "
                    battle.isElite -> "[ELITE] "
                    else -> ""
                }
                Text(
                    text = "$tierPrefix${battle.enemyTitle} • W${battle.currentWave}/${battle.totalWaves}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (battle.isBoss || battle.isElite) CovenantGold else BoneParchment,
                        fontSize = 11.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "♥ $altarIntegrity/$maxAltarIntegrity",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = CrimsonGlow,
                        fontSize = 11.sp
                    )
                )
            }
            Spacer(Modifier.height(3.dp))
            LinearProgressIndicator(
                progress = { hpProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .border(1.dp, InkBlack, RoundedCornerShape(4.dp)),
                color = CrimsonBlood,
                trackColor = ObsidianDark
            )
            Text(
                text = "${battle.waveHp} / ${battle.waveMaxHp} HP",
                style = MaterialTheme.typography.labelSmall.copy(color = WarmVellum, fontSize = 10.sp)
            )
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(ObsidianDark.copy(alpha = 0.75f))
                .border(1.5.dp, StoneBorder, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Settings",
                tint = BoneParchment
            )
        }
    }
}

@Composable
private fun BattleGridBoard(
    battle: BattleState,
    onTileTap: (Int) -> Unit,
    onInspectSlot: (BoardSlot) -> Unit,
    modifier: Modifier = Modifier
) {
    // Bone-framed Outer Perimeter Track surrounding the 4x4 Stone Tile Grid.
    // Enemies walk strictly on the dark border walkway OUTSIDE the 4x4 grid (-0.24f..4.24f).
    val borderWalkway = 32.dp
    val innerFramePad = 4.dp
    val gridOrigin = borderWalkway + innerFramePad

    Surface(
        modifier = modifier,
        color = ObsidianDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(3.dp, BoneParchment),
        shadowElevation = 12.dp
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val gridWidth = (maxWidth - gridOrigin * 2).coerceAtLeast(120.dp)
            val gridHeight = (maxHeight - gridOrigin * 2).coerceAtLeast(120.dp)

            // Outer border patrol track & attack strike beams
            Canvas(modifier = Modifier.fillMaxSize()) {
                val originPx = gridOrigin.toPx()
                val gridWPx = size.width - originPx * 2f
                val gridHPx = size.height - originPx * 2f

                fun mapX(col: Float): Float = originPx + (col / 4f) * gridWPx
                fun mapY(row: Float): Float = originPx + (row / 4f) * gridHPx

                val trackLeft = mapX(-0.24f)
                val trackTop = mapY(-0.24f)
                val trackRight = mapX(4.24f)
                val trackBottom = mapY(4.24f)

                drawRect(
                    color = BoneParchment.copy(alpha = 0.28f),
                    topLeft = Offset(trackLeft, trackTop),
                    size = androidx.compose.ui.geometry.Size(
                        width = (trackRight - trackLeft).coerceAtLeast(0f),
                        height = (trackBottom - trackTop).coerceAtLeast(0f)
                    ),
                    style = Stroke(
                        width = 5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                )

                battle.strikes.forEach { strike ->
                    drawLine(
                        color = CrimsonGlow.copy(alpha = 0.9f),
                        start = Offset(mapX(strike.fromCol), mapY(strike.fromRow)),
                        end = Offset(mapX(strike.toCol), mapY(strike.toRow)),
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Inner Bone-Framed 4x4 Stone Grid
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(borderWalkway),
                color = BoneParchment,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(2.dp, InkBlack)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerFramePad),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    for (r in 0 until 4) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            for (c in 0 until 4) {
                                val idx = r * 4 + c
                                val slot = battle.board[idx]
                                val isSelected = battle.selectedBoardIndex == idx

                                GridTileCell(
                                    slot = slot,
                                    isSelected = isSelected,
                                    canDeployHere = false,
                                    onTap = { onTileTap(idx) },
                                    onLongInfo = { onInspectSlot(slot) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .testTag("grid_slot_${r}_${c}")
                                )
                            }
                        }
                    }
                }
            }

            // Running Enemies circling the border OUTSIDE the 4x4 grid
            val nowMs = System.currentTimeMillis()
            battle.enemies.forEach { enemy ->
                val (eRow, eCol) = SynergyEngine.enemyGridPosition(enemy.pathProgress)
                val facingLeft = SynergyEngine.isEnemyFacingLeft(enemy.pathProgress)
                val bounceDp = (abs(sin(enemy.pathProgress * PI * 3.0)) * 3.0).dp
                val spriteSize = 34.dp
                val xOff = gridOrigin + (gridWidth * (eCol / 4f)) - (spriteSize / 2)
                val yOff = gridOrigin + (gridHeight * (eRow / 4f)) - (spriteSize / 2) - bounceDp
                val isHit = (nowMs - enemy.lastHitAtMs) < 180L

                Box(
                    modifier = Modifier
                        .offset(x = xOff, y = yOff)
                        .size(spriteSize)
                        .testTag("running_enemy_${enemy.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    EnemyStickerArt(
                        archetype = enemy.archetype,
                        facingLeft = facingLeft,
                        isHit = isHit,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Mini HP bar above enemy
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth(0.84f)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(InkBlack)
                    ) {
                        val hpFrac = (enemy.hp.toFloat() / enemy.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(hpFrac)
                                .height(3.5.dp)
                                .background(CrimsonGlow)
                        )
                    }
                    // Status Effect Pips (Burn, Poison, Slow, Stun, Death Splash)
                    if (enemy.states.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(1.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            enemy.states.take(3).forEach { st ->
                                val pipColor = when (st.type) {
                                    StatusEffectType.BURN -> EmberOrange
                                    StatusEffectType.POISON -> PlagueEmerald
                                    StatusEffectType.STUN -> CovenantGold
                                    StatusEffectType.SLOW -> SoulCyan
                                    StatusEffectType.HEAL -> BoneParchment
                                    StatusEffectType.DEATH_SPLASH -> CrimsonGlow
                                }
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(pipColor)
                                        .border(0.5.dp, InkBlack, CircleShape)
                                )
                            }
                        }
                    }
                    // Dark circular HP badge
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(InkBlack)
                            .border(1.dp, CrimsonBlood, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = enemy.hp.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = BoneParchment,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.sp
                            )
                        )
                    }
                }
            }

            // Floating Combat Numbers Overlay
            battle.floatingNumbers.forEach { floater ->
                val xOff = gridOrigin + gridWidth * ((floater.col + 0.5f) / 4f) - 18.dp
                val yOff = gridOrigin + gridHeight * ((floater.row + 0.25f) / 4f) - 10.dp
                Text(
                    text = floater.text,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = when {
                            floater.isSoul -> SoulCyan
                            floater.isBuff -> PlagueEmerald
                            floater.isCrit -> CrimsonGlow
                            else -> EmberOrange
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    modifier = Modifier.offset(x = xOff, y = yOff)
                )
            }
        }
    }
}

@Composable
private fun GridTileCell(
    slot: BoardSlot,
    isSelected: Boolean,
    canDeployHere: Boolean,
    onTap: () -> Unit,
    onLongInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val card = slot.card
    val borderColor = when {
        isSelected -> CrimsonGlow
        canDeployHere -> CovenantGold
        card?.covenantBlessed == true -> CovenantGold.copy(alpha = 0.85f)
        else -> StoneTileShadow
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(StoneTile, StoneTileShadow)
                )
            )
            .border(
                width = if (isSelected || canDeployHere) 2.5.dp else 1.5.dp,
                color = borderColor,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onTap)
    ) {
        if (card != null) {
            // Subtle bottom attack charge bar
            if (slot.effectiveAttacksPerSec > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(slot.attackCharge.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(CrimsonBlood)
                )
            }

            UnitStickerArt(
                artType = card.definition.artType,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            )

            // Bottom-left Black Circle ATK Badge (exact Screenshot 4 aesthetic)
            if (card.definition.kind != CardKind.RESOURCE || slot.effectiveAtk > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(3.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(InkBlack)
                        .border(1.dp, BoneParchment.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = slot.effectiveAtk.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = BoneParchment,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    )
                }
            }

            // Buff indicator dot top-right if adjacency buffs active
            if (slot.buffNotes.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(EmberOrange)
                        .clickable(onClick = onLongInfo)
                )
            }
        } else if (canDeployHere) {
            Text(
                text = "+",
                style = MaterialTheme.typography.titleLarge.copy(color = CovenantGold),
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun BoardDeckStatusBar(
    placedCount: Int,
    deckCount: Int,
    hasSelectedBoardUnit: Boolean
) {
    val hintText = if (hasSelectedBoardUnit) {
        "Tap another tile on the 4x4 grid to reposition & trigger synergies"
    } else {
        "Deck Active on Grid ($placedCount/$deckCount) • Tap two tiles to reposition"
    }
    Text(
        text = hintText,
        style = MaterialTheme.typography.labelSmall.copy(color = WarmVellum.copy(alpha = 0.88f)),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .padding(vertical = 2.dp)
            .testTag("board_deck_status_bar"),
        textAlign = TextAlign.Center
    )
}

@Composable
private fun CombatLogTicker(entries: List<CombatLogEntry>) {
    val latest = entries.takeLast(2)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .padding(top = 3.dp)
            .testTag("combat_log_ticker"),
        color = ObsidianDark.copy(alpha = 0.85f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, StoneBorder.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) {
            latest.forEach { entry ->
                Text(
                    text = "W${entry.waveIdx} • ${entry.message}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = WarmVellum.copy(alpha = 0.9f),
                        fontSize = 10.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BattleBottomBar(
    battle: BattleState,
    souls: Int,
    enemyMoney: Int,
    rerolls: Int,
    deckCount: Int,
    relicsCount: Int,
    onTogglePause: () -> Unit,
    onCycleSpeed: () -> Unit,
    onOpenDeck: () -> Unit
) {
    val covProgress by animateFloatAsState(
        targetValue = (battle.covenantCharge.toFloat() / battle.covenantMax).coerceIn(0f, 1f),
        label = "covenant"
    )
    val secs = battle.waveTimerSec.toInt().coerceAtLeast(0)
    val timerStr = "00:${secs.toString().padStart(2, '0')}"
    val isBattlePaused = battle.battlePhase != BattlePhaseState.WAVE_RUNNING

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .windowInsetsPadding(WindowInsets.navigationBars),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Timer & Speed Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onTogglePause,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(CharcoalPanel)
                    .border(1.5.dp, StoneBorder, CircleShape)
                    .testTag("battle_pause_button")
            ) {
                Icon(
                    imageVector = if (battle.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = "Pause or resume",
                    tint = BoneParchment
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = timerStr,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = if (isBattlePaused) CovenantGold else BoneParchment,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.testTag("wave_timer_text")
                    )
                    if (isBattlePaused) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "PAUSED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = CovenantGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        )
                    }
                }
                Text(
                    text = "Wave ${battle.currentWave}/${battle.totalWaves} • Remaining: ${(battle.totalWaves - battle.currentWave).coerceAtLeast(0)}",
                    style = MaterialTheme.typography.labelSmall.copy(color = WarmVellum)
                )
            }

            Surface(
                modifier = Modifier
                    .height(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCycleSpeed)
                    .testTag("battle_speed_button"),
                color = CharcoalPanel,
                shape = CircleShape,
                border = BorderStroke(1.5.dp, StoneBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.FastForward,
                        contentDescription = "Combat speed",
                        tint = BoneParchment,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${battle.speedMultiplier}x",
                        style = MaterialTheme.typography.labelMedium.copy(color = BoneParchment)
                    )
                }
            }
        }

        // Covenant Progress Gauge
        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            LinearProgressIndicator(
                progress = { covProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .border(1.dp, StoneBorder, RoundedCornerShape(7.dp)),
                color = CovenantGold,
                trackColor = ObsidianDark
            )
            Text(
                text = "Covenant ${battle.covenantCharge}/${battle.covenantMax}",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = BoneParchment,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
            )
        }

        // Flask + Enemy Money + Deck Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                SoulFlaskWidget(souls = souls, rerolls = rerolls)
                if (enemyMoney > 0) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = ObsidianDark.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, StoneBorder)
                    ) {
                        Text(
                            text = "Bounty: $enemyMoney",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = WarmVellum,
                                fontSize = 10.sp
                            ),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenDeck)
                    .testTag("battle_deck_button"),
                color = CharcoalPanel,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.5.dp, BoneParchment)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Deck ($deckCount)",
                        style = MaterialTheme.typography.labelLarge.copy(color = BoneParchment)
                    )
                    if (relicsCount > 0) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "• $relicsCount Relic",
                            style = MaterialTheme.typography.labelSmall.copy(color = CovenantGold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WaveRewardSelectionOverlay(
    session: RewardSessionState,
    souls: Int,
    remainingTimeSec: Float,
    onSelectCard: (CardDefinition) -> Unit,
    onReroll: () -> Unit,
    onSkip: () -> Unit
) {
    val secs = remainingTimeSec.toInt().coerceAtLeast(0)
    val canReroll = !session.selectionCompleted &&
        (session.rerollsRemaining > 0 || souls >= session.rerollCostSouls)
    val rerollLabel = if (session.rerollsRemaining > 0) {
        "Reroll (Free: ${session.rerollsRemaining})"
    } else {
        "Reroll (${session.rerollCostSouls} Souls)"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
            .testTag("wave_reward_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 580.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = ObsidianDark,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.5.dp, CovenantGold)
            ) {
                Text(
                    text = "BATTLE PAUSED • FROZEN AT 00:${secs.toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = CovenantGold,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Wave Cleared — Choose a Reward (+${session.rewardTable.soul} Souls)",
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = BoneParchment,
                    fontSize = 19.sp
                ),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(session.choices, key = { it.id }) { card ->
                    GothicCardView(
                        definition = card,
                        showViewButton = false,
                        onClick = { if (!session.selectionCompleted) onSelectCard(card) },
                        testTag = "wave_reward_card_${card.id}",
                        modifier = Modifier.size(width = 136.dp, height = 220.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            GothicParchmentButton(
                text = rerollLabel,
                onClick = onReroll,
                enabled = canReroll,
                testTag = "wave_reward_reroll_button",
                modifier = Modifier.fillMaxWidth(0.72f)
            )
            Spacer(Modifier.height(10.dp))
            GothicParchmentButton(
                text = "Skip (+15 Souls)",
                onClick = onSkip,
                enabled = !session.selectionCompleted,
                testTag = "wave_reward_skip_button",
                modifier = Modifier.fillMaxWidth(0.72f)
            )
        }
    }
}

@Composable
private fun CovenantOfferOverlay(
    offers: List<CardDefinition>,
    rerolls: Int,
    onChoose: (CardDefinition) -> Unit,
    onReroll: () -> Unit,
    onSkip: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 580.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "The time has come. Choose the one to bear the covenant.",
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = BoneParchment,
                    fontSize = 20.sp
                ),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(offers, key = { it.id }) { card ->
                    GothicCardView(
                        definition = card,
                        showViewButton = false,
                        onClick = { onChoose(card) },
                        testTag = "covenant_card_${card.id}",
                        modifier = Modifier.size(width = 136.dp, height = 220.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            GothicParchmentButton(
                text = "Reroll: $rerolls",
                onClick = onReroll,
                enabled = rerolls > 0,
                testTag = "covenant_reroll_button",
                modifier = Modifier.fillMaxWidth(0.7f)
            )
            Spacer(Modifier.height(10.dp))
            GothicParchmentButton(
                text = "Skip (+15 Souls)",
                onClick = onSkip,
                testTag = "covenant_skip_button",
                modifier = Modifier.fillMaxWidth(0.7f)
            )
        }
    }
}

@Composable
private fun LootRewardOverlay(
    loot: LootReward,
    onClaimSouls: () -> Unit,
    onClaimRerolls: () -> Unit,
    onClaimRelic: () -> Unit,
    onContinue: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.85f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            color = CharcoalPanel,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(2.dp, BoneParchment)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = InkBlack,
                    border = BorderStroke(1.dp, BoneParchment),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "Loot",
                        style = MaterialTheme.typography.headlineMedium.copy(color = BoneParchment),
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 6.dp)
                    )
                }

                Spacer(Modifier.height(18.dp))

                GothicParchmentButton(
                    text = if (loot.rerollsClaimed) "Reroll Claimed" else "↻  Reroll x${loot.rerolls}",
                    onClick = onClaimRerolls,
                    enabled = !loot.rerollsClaimed,
                    testTag = "loot_reroll_button",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                GothicParchmentButton(
                    text = if (loot.soulsClaimed) "Souls Claimed" else "✦  ${loot.souls} Souls",
                    onClick = onClaimSouls,
                    enabled = !loot.soulsClaimed,
                    testTag = "loot_souls_button",
                    modifier = Modifier.fillMaxWidth()
                )

                loot.bonusRelic?.let { relic ->
                    Spacer(Modifier.height(10.dp))
                    GothicParchmentButton(
                        text = if (loot.relicClaimed) "${relic.name} Claimed" else "☨  Relic: ${relic.name}",
                        onClick = onClaimRelic,
                        enabled = !loot.relicClaimed,
                        accentHighlight = !loot.relicClaimed,
                        testTag = "loot_relic_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(20.dp))

                GothicParchmentButton(
                    text = "Continue Road",
                    onClick = onContinue,
                    accentHighlight = true,
                    testTag = "loot_continue_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun DeckOverviewDialog(
    deck: List<CardInstance>,
    relics: List<Relic>,
    onInspect: (CardInstance) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CharcoalPanel,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(2.dp, BoneParchment),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your Deck (${deck.size})",
                        style = MaterialTheme.typography.titleLarge.copy(color = BoneParchment)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = BoneParchment)
                    }
                }
                if (relics.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Relics: " + relics.joinToString { it.name },
                        style = MaterialTheme.typography.bodyMedium.copy(color = CovenantGold)
                    )
                }
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(deck, key = { it.instanceId }) { card ->
                        GothicCardView(
                            definition = card.definition,
                            instance = card,
                            showViewButton = true,
                            onViewClick = { onInspect(card) },
                            onClick = { onInspect(card) },
                            modifier = Modifier.size(width = 132.dp, height = 212.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardInspectDialog(
    card: CardInstance,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = BoneParchment,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(3.dp, InkBlack)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                UnitStickerArt(artType = card.definition.artType, modifier = Modifier.size(84.dp))
                Spacer(Modifier.height(8.dp))
                Text(
                    text = card.definition.name,
                    style = MaterialTheme.typography.headlineMedium.copy(color = InkBlack)
                )
                Text(
                    text = "${card.definition.archetype.name} • ${card.definition.rarity.name}",
                    style = MaterialTheme.typography.labelSmall.copy(color = CrimsonBlood)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = card.definition.effectSummary,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = InkBlack,
                        fontWeight = FontWeight.SemiBold
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = card.definition.lore,
                    style = MaterialTheme.typography.bodyMedium.copy(color = InkBlack.copy(alpha = 0.8f)),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                GothicParchmentButton(
                    text = "Close",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
