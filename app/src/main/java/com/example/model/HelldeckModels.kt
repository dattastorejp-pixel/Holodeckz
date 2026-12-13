package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.EldritchViolet
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.MawBlue
import com.example.ui.theme.PlagueEmerald

enum class RunPhase {
    TITLE,
    CURSOR_SELECT,
    STARTER_REVEAL,
    BATTLE,
    MAP,
    EVENT,
    SHOP,
    UPGRADE,
    COLLECTION,
    SETTINGS,
    VICTORY,
    DEFEAT
}

enum class CursorIdol(
    val id: String,
    val title: String,
    val abilityName: String,
    val description: String,
    val cooldownSec: Float,
    val accentColor: Color
) {
    FRENZIED_MAW(
        id = "frenzied_maw",
        title = "Idol of the Maw",
        abilityName = "Frenzied Bite",
        description = "Tap any tile to bite the wave for 28 DMG and grant +50% ATK SPD to that unit for 5s.",
        cooldownSec = 8f,
        accentColor = MawBlue
    ),
    THORNY_OWL(
        id = "thorny_owl",
        title = "Thorny Owl",
        abilityName = "Gaze of Thorns",
        description = "Tap to pierce the wave for 18 DMG and curse foes (+30% damage taken) for 6s.",
        cooldownSec = 9f,
        accentColor = EldritchViolet
    ),
    BLOOD_HARE(
        id = "blood_hare",
        title = "Crimson Hare",
        abilityName = "Blood Harvest",
        description = "Tap to draw +18 Covenant charge, +12 Souls, and +3 temporary ATK to all units for 5s.",
        cooldownSec = 10f,
        accentColor = CrimsonGlow
    ),
    ELDRITCH_CULTIST(
        id = "eldritch_cultist",
        title = "Hollow Cultist",
        abilityName = "Eldritch Pact",
        description = "Tap to trigger an immediate bonus volley from every placed unit on the 4x4 board.",
        cooldownSec = 11f,
        accentColor = EmberOrange
    ),
    PLAGUE_CROW(
        id = "plague_crow",
        title = "Plague Crow",
        abilityName = "Pestilent Orb",
        description = "Tap to drench the wave in blight (22 DMG/s for 5s) and slow enemy advance by 40%.",
        cooldownSec = 8f,
        accentColor = PlagueEmerald
    )
}

enum class CardKind {
    UNIT,
    RESOURCE,
    STRUCTURE
}

enum class CardArchetype {
    JESTER,
    FIEND,
    UNDEAD,
    BEAST,
    FLESH,
    RELIC
}

enum class CardArtType {
    FLATERRER,
    DEMON,
    MEAT,
    HELLBAT,
    HELLHOUND,
    SKULL,
    GLUTTON_IMP,
    BONE_ARCHER,
    SOUL_LANTERN,
    BLOOD_ALTAR,
    PLAGUE_CROW_UNIT,
    ABYSSAL_KNIGHT
}

enum class CardRarity {
    STARTER,
    COMMON,
    RARE,
    COVENANT
}

data class CardDefinition(
    val id: String,
    val name: String,
    val kind: CardKind,
    val archetype: CardArchetype,
    val artType: CardArtType,
    val rarity: CardRarity,
    val baseAtk: Int,
    val baseAttacksPerSec: Float,
    val effectSummary: String,
    val lore: String,
    val shopCost: Int = 55
)

data class CardInstance(
    val instanceId: String,
    val definition: CardDefinition,
    val bonusAtk: Int = 0,
    val bonusSpdPct: Int = 0,
    val covenantBlessed: Boolean = false,
    val unitHp: Int = 60,
    val unitMaxHp: Int = 60,
    val attackRangeTiles: Float = 3.2f,
    val level: Int = 1
) {
    val displayAtk: Int
        get() = if (definition.kind == CardKind.RESOURCE && definition.baseAtk == 0) {
            0
        } else {
            definition.baseAtk + bonusAtk + if (covenantBlessed) 4 else 0
        }
}

data class EffectiveUnitStats(
    val atk: Int,
    val attacksPerSec: Float,
    val rangeTiles: Float = 3.2f,
    val buffNotes: List<String> = emptyList()
)

data class BoardSlot(
    val row: Int,
    val col: Int,
    val card: CardInstance? = null,
    val effectiveAtk: Int = 0,
    val effectiveAttacksPerSec: Float = 0f,
    val effectiveRangeTiles: Float = 3.2f,
    val buffNotes: List<String> = emptyList(),
    val attackCharge: Float = 0f,
    val statusEffects: List<StatusEffectInstance> = emptyList(),
    val pulseTick: Long = 0L
)

data class FloatingNumber(
    val id: Long,
    val text: String,
    val row: Int,
    val col: Int,
    val isBuff: Boolean = false,
    val isSoul: Boolean = false,
    val isCrit: Boolean = false,
    val createdAtMs: Long
)

data class Relic(
    val id: String,
    val name: String,
    val description: String
)

enum class MapNodeType(val label: String) {
    BATTLE("Battle"),
    ELITE("Elite"),
    EVENT("Event"),
    TREASURE("Treasure"),
    SHOP("Shop"),
    UPGRADE("Card Upgrade"),
    BOSS("Boss")
}

data class MapNode(
    val id: String,
    val row: Int,
    val col: Int,
    val type: MapNodeType,
    val nextIds: List<String>,
    val completed: Boolean = false,
    val available: Boolean = false
)

data class EventChoice(
    val id: String,
    val title: String,
    val outcomePreview: String
)

data class GameEvent(
    val id: String,
    val title: String,
    val narrative: String,
    val choices: List<EventChoice>
)

data class LootReward(
    val souls: Int,
    val rerolls: Int,
    val bonusRelic: Relic? = null,
    val soulsClaimed: Boolean = false,
    val rerollsClaimed: Boolean = false,
    val relicClaimed: Boolean = false
)

data class ShopOffer(
    val id: String,
    val card: CardDefinition? = null,
    val isRerollPack: Boolean = false,
    val isHealRitual: Boolean = false,
    val price: Int,
    val sold: Boolean = false
)

data class UserSettings(
    val soundHapticsEnabled: Boolean = true,
    val defaultSpeed: Int = 1,
    val showDamageNumbers: Boolean = true,
    val discoveredCardIds: Set<String> = emptySet(),
    val runsCompleted: Int = 0,
    val bestWaveReached: Int = 0
)

enum class EnemyArchetype {
    ZEALOT,
    BONE_STALKER,
    SERAPH_ACOLYTE,
    ASH_BOSS
}

data class BattleEnemy(
    val id: Long,
    val archetype: EnemyArchetype,
    val hp: Int,
    val maxHp: Int,
    val enemyDef: Int = 0,
    val currentPathIdx: Int = 0,
    val pathProgress: Float,
    val speedTilesPerSec: Float,
    val currentSpeed: Float = speedTilesPerSec,
    val states: List<StatusEffectInstance> = emptyList(),
    val enemyMoney: Int = 10,
    val soulDropMultiplier: Float = 1.0f,
    val prefabName: String = archetype.name,
    val grantsEliteReward: Boolean = false,
    val hasGrantedEliteReward: Boolean = false,
    val isSandbagBoss: Boolean = false,
    val isBoss: Boolean = false,
    val hasGrantedDeathReward: Boolean = false,
    val lastHitAtMs: Long = 0L
)

data class AttackStrike(
    val id: Long,
    val fromRow: Float,
    val fromCol: Float,
    val toRow: Float,
    val toCol: Float,
    val createdAtMs: Long
)

data class BattleState(
    val nodeId: String,
    val battlePhase: BattlePhaseState = BattlePhaseState.WAVE_RUNNING,
    val isElite: Boolean = false,
    val isBoss: Boolean = false,
    val enemyTitle: String = "Encroaching Seraph",
    val currentWave: Int = 1,
    val totalWaves: Int = 6,
    val waveHp: Int = 90,
    val waveMaxHp: Int = 90,
    val waveTimerSec: Float = 18f,
    val waveMaxTimerSec: Float = 18f,
    val waveElapsedSec: Float = 0f,
    val board: List<BoardSlot> = emptyList(),
    val hand: List<CardInstance> = emptyList(),
    val selectedHandInstanceId: String? = null,
    val selectedBoardIndex: Int? = null,
    val enemies: List<BattleEnemy> = emptyList(),
    val strikes: List<AttackStrike> = emptyList(),
    val covenantCharge: Int = 0,
    val covenantMax: Int = 100,
    val isPaused: Boolean = false,
    val speedMultiplier: Int = 1,
    val cursorCooldownRemaining: Float = 0f,
    val frenzyTimerSec: Float = 0f,
    val frenzySlotIndex: Int? = null,
    val curseTimerSec: Float = 0f,
    val plagueTimerSec: Float = 0f,
    val bloodAtkBonusTimerSec: Float = 0f,
    val floatingNumbers: List<FloatingNumber> = emptyList(),
    val covenantOffer: List<CardDefinition>? = null,
    val rewardSession: RewardSessionState? = null,
    val lootReward: LootReward? = null,
    val combatLog: List<CombatLogEntry> = emptyList(),
    val killsCount: Int = 0,
    val showDeckSheet: Boolean = false,
    val inspectCard: CardInstance? = null
)

data class HelldeckUiState(
    val phase: RunPhase = RunPhase.TITLE,
    val selectedIdol: CursorIdol = CursorIdol.BLOOD_HARE,
    val souls: Int = 0,
    val enemyMoney: Int = 0,
    val rerolls: Int = 0,
    val altarIntegrity: Int = 3,
    val maxAltarIntegrity: Int = 3,
    val deck: List<CardInstance> = emptyList(),
    val relics: List<Relic> = emptyList(),
    val mapNodes: List<MapNode> = emptyList(),
    val currentEvent: GameEvent? = null,
    val eventOutcomeText: String? = null,
    val shopOffers: List<ShopOffer> = emptyList(),
    val battle: BattleState? = null,
    val settings: UserSettings = UserSettings(),
    val statusBanner: String? = null
)
