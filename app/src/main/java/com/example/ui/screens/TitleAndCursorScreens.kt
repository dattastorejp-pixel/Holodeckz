package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CardInstance
import com.example.model.CursorIdol
import com.example.ui.components.GothicCardView
import com.example.ui.components.GothicParchmentButton
import com.example.ui.components.HelldeckSwordEyeLogo
import com.example.ui.components.SoulFlaskWidget
import com.example.ui.theme.BoneParchment
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.CovenantGold
import com.example.ui.theme.CrimsonBlood
import com.example.ui.theme.InkBlack
import com.example.ui.theme.ObsidianDark
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmVellum

@Composable
fun TitleScreen(
    runsCompleted: Int,
    bestWave: Int,
    onStart: () -> Unit,
    onSettings: () -> Unit,
    onCollection: () -> Unit
) {
    val activity = LocalContext.current as? Activity

    Box(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
        Image(
            painter = painterResource(id = R.drawable.img_title_backdrop_1797170729456),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Dark vignette gradient at bottom for readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.65f to ObsidianDark.copy(alpha = 0.35f),
                        1f to VoidBlack.copy(alpha = 0.85f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(12.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 380.dp)
            ) {
                HelldeckSwordEyeLogo()

                Spacer(Modifier.height(24.dp))

                GothicParchmentButton(
                    text = "Start",
                    onClick = onStart,
                    accentHighlight = true,
                    testTag = "title_start_button",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                GothicParchmentButton(
                    text = "Settings",
                    onClick = onSettings,
                    testTag = "title_settings_button",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                GothicParchmentButton(
                    text = "Collection",
                    onClick = onCollection,
                    testTag = "title_collection_button",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                GothicParchmentButton(
                    text = "Exit",
                    onClick = { activity?.finish() },
                    testTag = "title_exit_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ver 1.0.0",
                    style = MaterialTheme.typography.labelSmall.copy(color = WarmVellum.copy(alpha = 0.8f))
                )
                if (bestWave > 0 || runsCompleted > 0) {
                    Text(
                        text = "Clears: $runsCompleted  •  Best Wave: $bestWave",
                        style = MaterialTheme.typography.labelSmall.copy(color = CovenantGold)
                    )
                }
            }
        }
    }
}

@Composable
fun CursorSelectScreen(
    selectedIdol: CursorIdol,
    onSelectIdol: (CursorIdol) -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Select Your Cursor Ability",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = BoneParchment,
                        fontSize = 22.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tap an idol below the altar to bind its dark blessing.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = WarmVellum.copy(alpha = 0.75f)),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(12.dp))

            // Altar Illustration Showcase
            Box(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, StoneBorder, RoundedCornerShape(12.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_cursor_altar_1797170728563),
                    contentDescription = "Five ritual cursor idols around an offering bowl",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                )
                // Glowing indicator bar at bottom of altar matching selected idol color
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(selectedIdol.accentColor)
                )
            }

            Spacer(Modifier.height(14.dp))

            // 5 Interactive Idol Selector Tokens
            Row(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CursorIdol.entries.forEach { idol ->
                    val isSelected = idol == selectedIdol
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectIdol(idol) }
                            .testTag("idol_${idol.id}"),
                        color = if (isSelected) CharcoalPanel else ObsidianDark,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) idol.accentColor else StoneBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(idol.accentColor)
                                    .border(1.dp, BoneParchment, CircleShape)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = idol.abilityName.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isSelected) BoneParchment else WarmVellum.copy(alpha = 0.7f),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 10.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Selected Idol Description Parchment Card
            Surface(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                color = BoneParchment,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(2.dp, selectedIdol.accentColor)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${selectedIdol.title} — ${selectedIdol.abilityName}",
                        style = MaterialTheme.typography.titleLarge.copy(color = InkBlack),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = selectedIdol.description,
                        style = MaterialTheme.typography.bodyLarge.copy(color = InkBlack),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Cooldown: ${selectedIdol.cooldownSec.toInt()}s",
                        style = MaterialTheme.typography.labelMedium.copy(color = CrimsonBlood)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GothicParchmentButton(
                    text = "Back",
                    onClick = onBack,
                    testTag = "cursor_back_button",
                    modifier = Modifier.weight(1f)
                )
                GothicParchmentButton(
                    text = "Bind Pact",
                    onClick = onConfirm,
                    accentHighlight = true,
                    testTag = "cursor_confirm_button",
                    modifier = Modifier.weight(1.6f)
                )
            }
        }
    }
}

@Composable
fun StarterRevealScreen(
    starters: List<CardInstance>,
    onStartBattle: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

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
                .background(VoidBlack.copy(alpha = 0.65f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(8.dp))

            Text(
                text = "Begin the game with the following cards.",
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = BoneParchment,
                    fontSize = 21.sp
                ),
                textAlign = TextAlign.Center
            )

            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val cardWidth = if (maxWidth > 540.dp) 150.dp else 138.dp
                val cardHeight = 225.dp

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    items(starters, key = { it.instanceId }) { card ->
                        GothicCardView(
                            definition = card.definition,
                            instance = card,
                            showViewButton = false,
                            modifier = Modifier.size(width = cardWidth, height = cardHeight)
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                GothicParchmentButton(
                    text = "Start",
                    onClick = onStartBattle,
                    accentHighlight = true,
                    testTag = "starter_reveal_start_button",
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    SoulFlaskWidget(souls = 0, rerolls = 0)
                    Surface(
                        color = CharcoalPanel,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.5.dp, StoneBorder)
                    ) {
                        Text(
                            text = "Deck (${starters.size})",
                            style = MaterialTheme.typography.labelLarge.copy(color = BoneParchment),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
