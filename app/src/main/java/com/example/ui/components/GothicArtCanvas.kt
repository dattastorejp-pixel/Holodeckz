package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.scale
import com.example.model.CardArtType
import com.example.model.CardDefinition
import com.example.model.EnemyArchetype
import com.example.model.CardInstance
import com.example.model.CardKind
import com.example.ui.theme.BoneParchment
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.CovenantGold
import com.example.ui.theme.CrimsonBlood
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ObsidianDark
import com.example.ui.theme.PlagueEmerald
import com.example.ui.theme.SoulCyan
import com.example.ui.theme.SoulCyanDeep
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.WarmVellum

private val GothicRibbonShape = GenericShape { size, _ ->
    val notch = size.height * 0.24f
    moveTo(notch, 0f)
    lineTo(size.width - notch, 0f)
    lineTo(size.width, size.height * 0.5f)
    lineTo(size.width - notch, size.height)
    lineTo(notch, size.height)
    lineTo(0f, size.height * 0.5f)
    close()
}

@Composable
fun GothicParchmentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "gothic_button",
    enabled: Boolean = true,
    accentHighlight: Boolean = false
) {
    val bgColor = when {
        !enabled -> Color(0xFF6B6559)
        accentHighlight -> Color(0xFFF0E7D0)
        else -> BoneParchment
    }
    val borderColor = if (accentHighlight) CrimsonBlood else InkBlack

    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(GothicRibbonShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        shape = GothicRibbonShape,
        color = bgColor,
        border = BorderStroke(2.dp, borderColor),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (accentHighlight) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(CrimsonBlood)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) InkBlack else Color(0xFF2E2A24)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun HelldeckSwordEyeLogo(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(110.dp, 86.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f

            // Radiating lashes above the eye
            for (i in -3..3) {
                val angleOffset = i * 11f
                drawLine(
                    color = InkBlack,
                    start = Offset(cx + angleOffset * 0.9f, h * 0.34f),
                    end = Offset(cx + angleOffset * 1.45f, h * 0.14f + kotlin.math.abs(i) * 3f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }

            // Outer Eye Almond
            val eyePath = Path().apply {
                moveTo(cx - w * 0.28f, h * 0.44f)
                quadraticTo(cx, h * 0.18f, cx + w * 0.28f, h * 0.44f)
                quadraticTo(cx, h * 0.68f, cx - w * 0.28f, h * 0.44f)
                close()
            }
            drawPath(eyePath, color = BoneParchment)
            drawPath(eyePath, color = InkBlack, style = Stroke(width = 4.5f))

            // Glowing Crimson Iris
            drawOval(
                color = CrimsonGlow,
                topLeft = Offset(cx - w * 0.10f, h * 0.31f),
                size = Size(w * 0.20f, h * 0.25f)
            )
            drawOval(
                color = InkBlack,
                topLeft = Offset(cx - w * 0.028f, h * 0.34f),
                size = Size(w * 0.056f, h * 0.19f)
            )

            // Broadsword Pommel & Blade pointing up into the eye
            drawRect(
                color = InkBlack,
                topLeft = Offset(cx - 5f, h * 0.62f),
                size = Size(10f, h * 0.34f)
            )
            // Crossguard
            drawRect(
                color = InkBlack,
                topLeft = Offset(cx - w * 0.16f, h * 0.78f),
                size = Size(w * 0.32f, 8f)
            )
        }
        Text(
            text = "HELLDECK",
            style = MaterialTheme.typography.displayLarge.copy(
                color = InkBlack,
                fontSize = 36.sp,
                letterSpacing = 3.sp
            )
        )
    }
}

@Composable
fun SoulFlaskWidget(
    souls: Int,
    rerolls: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom
    ) {
        Box(
            modifier = Modifier.size(66.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Cork & Neck
                drawRect(
                    color = Color(0xFF7B6B54),
                    topLeft = Offset(w * 0.38f, h * 0.06f),
                    size = Size(w * 0.24f, h * 0.14f)
                )
                // Glass Flask Bulb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SoulCyan.copy(alpha = 0.75f), SoulCyanDeep, ObsidianDark),
                        center = Offset(w * 0.5f, h * 0.62f),
                        radius = w * 0.42f
                    ),
                    radius = w * 0.40f,
                    center = Offset(w * 0.5f, h * 0.60f)
                )
                drawCircle(
                    color = StoneBorder,
                    radius = w * 0.40f,
                    center = Offset(w * 0.5f, h * 0.60f),
                    style = Stroke(width = 4f)
                )
                // Cyan spirit wisp
                val wisp = Path().apply {
                    moveTo(w * 0.35f, h * 0.48f)
                    quadraticTo(w * 0.25f, h * 0.34f, w * 0.40f, h * 0.32f)
                    quadraticTo(w * 0.48f, h * 0.42f, w * 0.36f, h * 0.56f)
                    close()
                }
                drawPath(wisp, color = SoulCyan)
            }
            Text(
                text = souls.toString(),
                style = MaterialTheme.typography.titleLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.padding(top = 12.dp)
            )
        }
        Spacer(Modifier.width(6.dp))
        Surface(
            color = ObsidianDark.copy(alpha = 0.88f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, StoneBorder)
        ) {
            Text(
                text = "↻ x$rerolls",
                style = MaterialTheme.typography.labelMedium.copy(color = BoneParchment),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun GothicCardView(
    definition: CardDefinition,
    modifier: Modifier = Modifier,
    instance: CardInstance? = null,
    selected: Boolean = false,
    showViewButton: Boolean = true,
    onClick: (() -> Unit)? = null,
    onViewClick: (() -> Unit)? = null,
    testTag: String = "card_${definition.id}"
) {
    val atk = instance?.displayAtk ?: definition.baseAtk
    val blessed = instance?.covenantBlessed == true
    val borderColor = when {
        selected -> CrimsonGlow
        blessed -> CovenantGold
        else -> InkBlack
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .testTag(testTag),
        color = BoneParchment,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(if (selected || blessed) 3.dp else 2.dp, borderColor),
        shadowElevation = if (selected) 10.dp else 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
                .border(1.dp, InkMuted.copy(alpha = 0.6f))
                .padding(6.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: ATK badge + Blessed tag
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    if (definition.kind != CardKind.RESOURCE || atk > 0) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = atk.toString(),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = InkBlack,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            )
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(CrimsonBlood),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "⚔",
                                    color = BoneParchment,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.size(18.dp))
                    }

                    if (blessed) {
                        Surface(
                            color = InkBlack,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "COVENANT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = CovenantGold,
                                    fontSize = 8.sp
                                ),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                // Artwork
                UnitStickerArt(
                    artType = definition.artType,
                    modifier = Modifier
                        .size(64.dp)
                        .padding(vertical = 2.dp)
                )

                // Ribbon Nameplate
                Surface(
                    color = WarmVellum,
                    border = BorderStroke(1.dp, InkBlack),
                    shape = RoundedCornerShape(2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = definition.name,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = InkBlack,
                            fontSize = 12.sp
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 2.dp, horizontal = 4.dp)
                    )
                }

                // Effect Text
                Text(
                    text = definition.effectSummary,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = InkBlack,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )

                // View Pill
                if (showViewButton && onViewClick != null) {
                    Surface(
                        color = ObsidianDark,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onViewClick)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = "View card",
                                tint = BoneParchment,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "View",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = BoneParchment,
                                    fontSize = 9.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UnitStickerArt(
    artType: CardArtType,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        // Subtle Bone Sticker Backing Halo
        drawCircle(
            color = BoneParchment.copy(alpha = 0.25f),
            radius = w * 0.44f,
            center = Offset(cx, cy)
        )

        when (artType) {
            CardArtType.FLATERRER -> drawFlaterrer(w, h)
            CardArtType.DEMON -> drawDemon(w, h)
            CardArtType.MEAT -> drawMeat(w, h)
            CardArtType.HELLBAT -> drawHellbat(w, h)
            CardArtType.HELLHOUND -> drawHellhound(w, h)
            CardArtType.SKULL -> drawSkull(w, h)
            CardArtType.GLUTTON_IMP -> drawGluttonImp(w, h)
            CardArtType.BONE_ARCHER -> drawBoneArcher(w, h)
            CardArtType.SOUL_LANTERN -> drawSoulLantern(w, h)
            CardArtType.BLOOD_ALTAR -> drawBloodAltar(w, h)
            CardArtType.PLAGUE_CROW_UNIT -> drawPlagueCrowUnit(w, h)
            CardArtType.ABYSSAL_KNIGHT -> drawAbyssalKnight(w, h)
        }
    }
}

private fun DrawScope.drawFlaterrer(w: Float, h: Float) {
    // Jester Hood Horns
    val hood = Path().apply {
        moveTo(w * 0.5f, h * 0.26f)
        quadraticTo(w * 0.20f, h * 0.14f, w * 0.16f, h * 0.42f)
        lineTo(w * 0.34f, h * 0.45f)
        lineTo(w * 0.25f, h * 0.85f)
        lineTo(w * 0.75f, h * 0.85f)
        lineTo(w * 0.66f, h * 0.45f)
        lineTo(w * 0.84f, h * 0.42f)
        quadraticTo(w * 0.80f, h * 0.14f, w * 0.5f, h * 0.26f)
        close()
    }
    drawPath(hood, color = CrimsonBlood)
    drawPath(hood, color = InkBlack, style = Stroke(width = 3f, join = StrokeJoin.Round))
    // Pale Clown Face
    drawCircle(color = BoneParchment, radius = w * 0.16f, center = Offset(w * 0.5f, h * 0.43f))
    drawCircle(color = InkBlack, radius = w * 0.16f, center = Offset(w * 0.5f, h * 0.43f), style = Stroke(2.5f))
    // Eyes & Bell tips
    drawCircle(color = InkBlack, radius = 2.5f, center = Offset(w * 0.44f, h * 0.41f))
    drawCircle(color = InkBlack, radius = 2.5f, center = Offset(w * 0.56f, h * 0.41f))
    drawCircle(color = BoneParchment, radius = 4f, center = Offset(w * 0.16f, h * 0.44f))
    drawCircle(color = BoneParchment, radius = 4f, center = Offset(w * 0.84f, h * 0.44f))
}

private fun DrawScope.drawDemon(w: Float, h: Float) {
    val body = Path().apply {
        moveTo(w * 0.35f, h * 0.36f)
        lineTo(w * 0.22f, h * 0.16f) // Left horn
        lineTo(w * 0.44f, h * 0.28f)
        lineTo(w * 0.56f, h * 0.28f)
        lineTo(w * 0.78f, h * 0.16f) // Right horn
        lineTo(w * 0.65f, h * 0.36f)
        lineTo(w * 0.74f, h * 0.82f)
        lineTo(w * 0.54f, h * 0.72f)
        lineTo(w * 0.46f, h * 0.86f)
        lineTo(w * 0.26f, h * 0.78f)
        close()
    }
    drawPath(body, color = BoneParchment, style = Stroke(width = 6f, join = StrokeJoin.Round))
    drawPath(body, color = InkBlack)
    // Glowing Red Eye
    drawCircle(color = CrimsonGlow, radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.41f))
    drawCircle(color = InkBlack, radius = w * 0.025f, center = Offset(w * 0.50f, h * 0.41f))
}

private fun DrawScope.drawMeat(w: Float, h: Float) {
    val steak = Path().apply {
        moveTo(w * 0.20f, h * 0.52f)
        cubicTo(w * 0.18f, h * 0.22f, w * 0.74f, h * 0.14f, w * 0.82f, h * 0.42f)
        cubicTo(w * 0.88f, h * 0.70f, w * 0.42f, h * 0.86f, w * 0.20f, h * 0.52f)
        close()
    }
    drawPath(steak, color = BoneParchment, style = Stroke(width = 6f))
    drawPath(steak, color = CrimsonBlood)
    drawPath(steak, color = InkBlack, style = Stroke(width = 3f))
    // Bone T-cut
    drawLine(
        color = BoneParchment,
        start = Offset(w * 0.44f, h * 0.34f),
        end = Offset(w * 0.54f, h * 0.66f),
        strokeWidth = 6f,
        cap = StrokeCap.Round
    )
    drawCircle(color = BoneParchment, radius = 5f, center = Offset(w * 0.56f, h * 0.46f))
}

private fun DrawScope.drawHellbat(w: Float, h: Float) {
    val wings = Path().apply {
        moveTo(w * 0.5f, h * 0.34f)
        lineTo(w * 0.12f, h * 0.22f)
        lineTo(w * 0.18f, h * 0.55f)
        lineTo(w * 0.34f, h * 0.72f)
        lineTo(w * 0.50f, h * 0.82f)
        lineTo(w * 0.66f, h * 0.72f)
        lineTo(w * 0.82f, h * 0.55f)
        lineTo(w * 0.88f, h * 0.22f)
        close()
    }
    drawPath(wings, color = BoneParchment, style = Stroke(width = 6f, join = StrokeJoin.Round))
    drawPath(wings, color = InkBlack)
    drawPath(wings, color = BoneParchment.copy(alpha = 0.4f), style = Stroke(width = 2f))
    // Central Red Eye
    drawCircle(color = CrimsonGlow, radius = w * 0.09f, center = Offset(w * 0.50f, h * 0.46f))
    drawCircle(color = InkBlack, radius = w * 0.03f, center = Offset(w * 0.50f, h * 0.46f))
}

private fun DrawScope.drawHellhound(w: Float, h: Float) {
    val hound = Path().apply {
        moveTo(w * 0.24f, h * 0.78f)
        lineTo(w * 0.28f, h * 0.48f)
        lineTo(w * 0.46f, h * 0.36f)
        lineTo(w * 0.42f, h * 0.18f) // Crest horn
        lineTo(w * 0.60f, h * 0.28f)
        lineTo(w * 0.80f, h * 0.34f) // Snout
        lineTo(w * 0.72f, h * 0.52f)
        lineTo(w * 0.74f, h * 0.80f)
        lineTo(w * 0.58f, h * 0.80f)
        lineTo(w * 0.56f, h * 0.60f)
        lineTo(w * 0.38f, h * 0.62f)
        lineTo(w * 0.36f, h * 0.80f)
        close()
    }
    drawPath(hound, color = BoneParchment)
    drawPath(hound, color = InkBlack, style = Stroke(width = 3f, join = StrokeJoin.Round))
    drawCircle(color = CrimsonGlow, radius = 4.5f, center = Offset(w * 0.64f, h * 0.38f))
    drawCircle(color = CrimsonBlood, radius = 5f, center = Offset(w * 0.48f, h * 0.25f))
}

private fun DrawScope.drawSkull(w: Float, h: Float) {
    // Crossed femur behind
    drawLine(
        color = BoneParchment,
        start = Offset(w * 0.20f, h * 0.24f),
        end = Offset(w * 0.80f, h * 0.78f),
        strokeWidth = 7f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = InkBlack,
        start = Offset(w * 0.20f, h * 0.24f),
        end = Offset(w * 0.80f, h * 0.78f),
        strokeWidth = 2f
    )
    // Cranium
    drawCircle(color = BoneParchment, radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.46f))
    drawCircle(color = InkBlack, radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.46f), style = Stroke(3f))
    // Jaw
    drawRect(
        color = BoneParchment,
        topLeft = Offset(w * 0.38f, h * 0.64f),
        size = Size(w * 0.24f, h * 0.14f)
    )
    drawRect(
        color = InkBlack,
        topLeft = Offset(w * 0.38f, h * 0.64f),
        size = Size(w * 0.24f, h * 0.14f),
        style = Stroke(2.5f)
    )
    // Glowing Eye Sockets
    drawCircle(color = CrimsonGlow, radius = 5.5f, center = Offset(w * 0.42f, h * 0.47f))
    drawCircle(color = CrimsonGlow, radius = 5.5f, center = Offset(w * 0.58f, h * 0.47f))
}

private fun DrawScope.drawGluttonImp(w: Float, h: Float) {
    drawCircle(color = CrimsonBlood, radius = w * 0.26f, center = Offset(w * 0.5f, h * 0.56f))
    drawCircle(color = InkBlack, radius = w * 0.26f, center = Offset(w * 0.5f, h * 0.56f), style = Stroke(3f))
    // Wide toothed grin
    drawArc(
        color = BoneParchment,
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = true,
        topLeft = Offset(w * 0.32f, h * 0.48f),
        size = Size(w * 0.36f, h * 0.22f)
    )
    drawCircle(color = EmberOrange, radius = 4f, center = Offset(w * 0.41f, h * 0.42f))
    drawCircle(color = EmberOrange, radius = 4f, center = Offset(w * 0.59f, h * 0.42f))
}

private fun DrawScope.drawBoneArcher(w: Float, h: Float) {
    // Bow arc
    drawArc(
        color = BoneParchment,
        startAngle = -75f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(w * 0.30f, h * 0.16f),
        size = Size(w * 0.48f, h * 0.68f),
        style = Stroke(width = 5f, cap = StrokeCap.Round)
    )
    // Arrow
    drawLine(
        color = CrimsonGlow,
        start = Offset(w * 0.22f, h * 0.50f),
        end = Offset(w * 0.84f, h * 0.50f),
        strokeWidth = 3.5f
    )
    drawCircle(color = BoneParchment, radius = w * 0.13f, center = Offset(w * 0.36f, h * 0.38f))
    drawCircle(color = InkBlack, radius = 3f, center = Offset(w * 0.40f, h * 0.37f))
}

private fun DrawScope.drawSoulLantern(w: Float, h: Float) {
    // Iron cage
    drawRoundRect(
        color = InkBlack,
        topLeft = Offset(w * 0.28f, h * 0.24f),
        size = Size(w * 0.44f, h * 0.54f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = BoneParchment,
        topLeft = Offset(w * 0.28f, h * 0.24f),
        size = Size(w * 0.44f, h * 0.54f),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(3f)
    )
    // Cyan Wisp Core
    drawCircle(color = SoulCyan, radius = w * 0.13f, center = Offset(w * 0.50f, h * 0.52f))
    drawCircle(color = Color.White, radius = w * 0.05f, center = Offset(w * 0.50f, h * 0.50f))
}

private fun DrawScope.drawBloodAltar(w: Float, h: Float) {
    val pedestal = Path().apply {
        moveTo(w * 0.20f, h * 0.34f)
        lineTo(w * 0.80f, h * 0.34f)
        lineTo(w * 0.66f, h * 0.80f)
        lineTo(w * 0.34f, h * 0.80f)
        close()
    }
    drawPath(pedestal, color = CharcoalPanel)
    drawPath(pedestal, color = BoneParchment, style = Stroke(width = 3f))
    drawOval(
        color = CrimsonGlow,
        topLeft = Offset(w * 0.28f, h * 0.24f),
        size = Size(w * 0.44f, h * 0.14f)
    )
}

private fun DrawScope.drawPlagueCrowUnit(w: Float, h: Float) {
    val crow = Path().apply {
        moveTo(w * 0.24f, h * 0.78f)
        lineTo(w * 0.34f, h * 0.40f)
        lineTo(w * 0.52f, h * 0.24f)
        lineTo(w * 0.84f, h * 0.32f) // Sharp beak
        lineTo(w * 0.62f, h * 0.44f)
        lineTo(w * 0.66f, h * 0.78f)
        close()
    }
    drawPath(crow, color = BoneParchment, style = Stroke(width = 5f))
    drawPath(crow, color = InkBlack)
    drawCircle(color = PlagueEmerald, radius = 5f, center = Offset(w * 0.52f, h * 0.34f))
}

private fun DrawScope.drawAbyssalKnight(w: Float, h: Float) {
    val helm = Path().apply {
        moveTo(w * 0.30f, h * 0.80f)
        lineTo(w * 0.32f, h * 0.34f)
        lineTo(w * 0.22f, h * 0.18f)
        lineTo(w * 0.44f, h * 0.26f)
        lineTo(w * 0.56f, h * 0.26f)
        lineTo(w * 0.78f, h * 0.18f)
        lineTo(w * 0.68f, h * 0.34f)
        lineTo(w * 0.70f, h * 0.80f)
        close()
    }
    drawPath(helm, color = StoneBorder)
    drawPath(helm, color = BoneParchment, style = Stroke(width = 3f))
    // Crimson visor slit
    drawLine(
        color = CrimsonGlow,
        start = Offset(w * 0.38f, h * 0.44f),
        end = Offset(w * 0.62f, h * 0.44f),
        strokeWidth = 4f
    )
}

@Composable
fun EnemyStickerArt(
    archetype: EnemyArchetype,
    facingLeft: Boolean,
    isHit: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        scale(scaleX = if (facingLeft) -1f else 1f, scaleY = 1f, pivot = Offset(w / 2f, h / 2f)) {
            if (isHit) {
                drawCircle(
                    color = CrimsonGlow.copy(alpha = 0.45f),
                    radius = w * 0.48f,
                    center = Offset(w * 0.5f, h * 0.5f)
                )
            }
            when (archetype) {
                EnemyArchetype.ZEALOT -> {
                    // Cloaked crimson zealot running with curved blade
                    val cloak = Path().apply {
                        moveTo(w * 0.46f, h * 0.16f)
                        lineTo(w * 0.72f, h * 0.44f)
                        lineTo(w * 0.64f, h * 0.84f)
                        lineTo(w * 0.28f, h * 0.84f)
                        lineTo(w * 0.24f, h * 0.46f)
                        close()
                    }
                    drawPath(cloak, color = BoneParchment, style = Stroke(width = 6f, join = StrokeJoin.Round))
                    drawPath(cloak, color = CrimsonBlood)
                    drawPath(cloak, color = InkBlack, style = Stroke(width = 2.5f))
                    // Hood eye
                    drawCircle(color = BoneParchment, radius = 3.5f, center = Offset(w * 0.54f, h * 0.34f))
                    // Forward dagger
                    drawLine(
                        color = BoneParchment,
                        start = Offset(w * 0.60f, h * 0.56f),
                        end = Offset(w * 0.90f, h * 0.42f),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }
                EnemyArchetype.BONE_STALKER -> {
                    // Skeleton warrior with bone shield & dark blade (like Screenshot 6)
                    drawCircle(color = BoneParchment, radius = w * 0.18f, center = Offset(w * 0.48f, h * 0.30f))
                    drawCircle(color = InkBlack, radius = w * 0.18f, center = Offset(w * 0.48f, h * 0.30f), style = Stroke(2.5f))
                    drawCircle(color = CrimsonGlow, radius = 3.5f, center = Offset(w * 0.54f, h * 0.29f))
                    // Rib torso
                    drawRect(
                        color = InkBlack,
                        topLeft = Offset(w * 0.36f, h * 0.48f),
                        size = Size(w * 0.24f, h * 0.34f)
                    )
                    drawRect(
                        color = BoneParchment,
                        topLeft = Offset(w * 0.36f, h * 0.48f),
                        size = Size(w * 0.24f, h * 0.34f),
                        style = Stroke(2.5f)
                    )
                    // Raised broadsword
                    drawLine(
                        color = BoneParchment,
                        start = Offset(w * 0.62f, h * 0.58f),
                        end = Offset(w * 0.86f, h * 0.22f),
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round
                    )
                }
                EnemyArchetype.SERAPH_ACOLYTE -> {
                    // Winged dark executioner
                    val wings = Path().apply {
                        moveTo(w * 0.50f, h * 0.45f)
                        lineTo(w * 0.10f, h * 0.18f)
                        lineTo(w * 0.22f, h * 0.60f)
                        lineTo(w * 0.50f, h * 0.78f)
                        lineTo(w * 0.78f, h * 0.60f)
                        lineTo(w * 0.90f, h * 0.18f)
                        close()
                    }
                    drawPath(wings, color = BoneParchment, style = Stroke(width = 6f))
                    drawPath(wings, color = InkBlack)
                    drawCircle(color = CrimsonGlow, radius = w * 0.12f, center = Offset(w * 0.50f, h * 0.42f))
                }
                EnemyArchetype.ASH_BOSS -> {
                    // Crowned Seraph of Ash
                    val wings = Path().apply {
                        moveTo(w * 0.50f, h * 0.42f)
                        lineTo(w * 0.06f, h * 0.14f)
                        lineTo(w * 0.18f, h * 0.68f)
                        lineTo(w * 0.50f, h * 0.88f)
                        lineTo(w * 0.82f, h * 0.68f)
                        lineTo(w * 0.94f, h * 0.14f)
                        close()
                    }
                    drawPath(wings, color = CovenantGold, style = Stroke(width = 6f))
                    drawPath(wings, color = InkBlack)
                    drawCircle(color = CrimsonGlow, radius = w * 0.15f, center = Offset(w * 0.50f, h * 0.44f))
                    // Crown spikes
                    drawLine(
                        color = CovenantGold,
                        start = Offset(w * 0.34f, h * 0.26f),
                        end = Offset(w * 0.50f, h * 0.10f),
                        strokeWidth = 4f
                    )
                    drawLine(
                        color = CovenantGold,
                        start = Offset(w * 0.66f, h * 0.26f),
                        end = Offset(w * 0.50f, h * 0.10f),
                        strokeWidth = 4f
                    )
                }
            }
        }
    }
}

