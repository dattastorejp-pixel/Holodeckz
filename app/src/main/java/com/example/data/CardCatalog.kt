package com.example.data

import com.example.model.CardArchetype
import com.example.model.CardDefinition
import com.example.model.CardKind
import com.example.model.CardRarity
import com.example.model.CardArtType
import com.example.model.EventChoice
import com.example.model.GameEvent
import com.example.model.Relic

object CardCatalog {

    val flaterrer = CardDefinition(
        id = "flaterrer",
        name = "Flaterrer",
        kind = CardKind.UNIT,
        archetype = CardArchetype.JESTER,
        artType = CardArtType.FLATERRER,
        rarity = CardRarity.STARTER,
        baseAtk = 10,
        baseAttacksPerSec = 0.9f,
        effectSummary = "To adjacent Unit with the highest ATK: ATK SPD (Temp) +40%",
        lore = "A grinning court jester of the pit whose whispered praise drives nearby fiends into frenzy.",
        shopCost = 55
    )

    val demon = CardDefinition(
        id = "demon",
        name = "Demon",
        kind = CardKind.UNIT,
        archetype = CardArchetype.FIEND,
        artType = CardArtType.DEMON,
        rarity = CardRarity.STARTER,
        baseAtk = 10,
        baseAttacksPerSec = 1.0f,
        effectSummary = "[Devour] Meat: ATK +8 permanently.",
        lore = "A horned fledgling bound by hunger. Feed it raw flesh and its claws lengthen.",
        shopCost = 60
    )

    val meat = CardDefinition(
        id = "meat",
        name = "Meat",
        kind = CardKind.RESOURCE,
        archetype = CardArchetype.FLESH,
        artType = CardArtType.MEAT,
        rarity = CardRarity.STARTER,
        baseAtk = 0,
        baseAttacksPerSec = 0f,
        effectSummary = "A valuable resource. Delicious when cooked or devoured by Fiends.",
        lore = "Still warm from the abyssal butcher's block. Beasts and demons fight over a single slab.",
        shopCost = 35
    )

    val hellbat = CardDefinition(
        id = "hellbat",
        name = "Hellbat",
        kind = CardKind.UNIT,
        archetype = CardArchetype.BEAST,
        artType = CardArtType.HELLBAT,
        rarity = CardRarity.COMMON,
        baseAtk = 15,
        baseAttacksPerSec = 1.15f,
        effectSummary = "To Adjacent Hellbat: ATK SPD +35% per neighbor.",
        lore = "One winged eye is a nuisance; a roost of them blots out the seraphic light.",
        shopCost = 65
    )

    val hellhound = CardDefinition(
        id = "hellhound",
        name = "Hellhound",
        kind = CardKind.UNIT,
        archetype = CardArchetype.BEAST,
        artType = CardArtType.HELLHOUND,
        rarity = CardRarity.COMMON,
        baseAtk = 10,
        baseAttacksPerSec = 1.05f,
        effectSummary = "Pack Alpha: Grants +5 ATK to all orthogonally adjacent Units.",
        lore = "Its crimson crest glows brighter whenever another predator stalks beside it.",
        shopCost = 60
    )

    val skull = CardDefinition(
        id = "skull",
        name = "Bone Skull",
        kind = CardKind.UNIT,
        archetype = CardArchetype.UNDEAD,
        artType = CardArtType.SKULL,
        rarity = CardRarity.COMMON,
        baseAtk = 5,
        baseAttacksPerSec = 1.55f,
        effectSummary = "Rapid volley. Gains +3 ATK for each adjacent Undead or Structure.",
        lore = "Chattering jaws bound with femur and sinew, snapping incessantly at approaching wings.",
        shopCost = 45
    )

    val gluttonImp = CardDefinition(
        id = "glutton_imp",
        name = "Glutton Imp",
        kind = CardKind.UNIT,
        archetype = CardArchetype.FIEND,
        artType = CardArtType.GLUTTON_IMP,
        rarity = CardRarity.COMMON,
        baseAtk = 8,
        baseAttacksPerSec = 1.1f,
        effectSummary = "[Devour] Meat: ATK +5 & immediately harvest +25 Souls.",
        lore = "Carries a rusted spit everywhere. Never turns down a fresh cut of Meat.",
        shopCost = 55
    )

    val boneArcher = CardDefinition(
        id = "bone_archer",
        name = "Bone Archer",
        kind = CardKind.UNIT,
        archetype = CardArchetype.UNDEAD,
        artType = CardArtType.BONE_ARCHER,
        rarity = CardRarity.RARE,
        baseAtk = 14,
        baseAttacksPerSec = 1.1f,
        effectSummary = "To adjacent Undead: ATK SPD +25%. Strikes harder from the back row.",
        lore = "Strings its rib-bow with tendon, loosing jagged splinters across the stone grid.",
        shopCost = 75
    )

    val soulLantern = CardDefinition(
        id = "soul_lantern",
        name = "Soul Lantern",
        kind = CardKind.STRUCTURE,
        archetype = CardArchetype.RELIC,
        artType = CardArtType.SOUL_LANTERN,
        rarity = CardRarity.RARE,
        baseAtk = 4,
        baseAttacksPerSec = 0.8f,
        effectSummary = "Generates +3 Covenant charge on every pulse and +10% SPD to neighbors.",
        lore = "A wrought-iron cage brimming with restless cyan wisps.",
        shopCost = 70
    )

    val bloodAltar = CardDefinition(
        id = "blood_altar",
        name = "Blood Altar",
        kind = CardKind.STRUCTURE,
        archetype = CardArchetype.RELIC,
        artType = CardArtType.BLOOD_ALTAR,
        rarity = CardRarity.RARE,
        baseAtk = 0,
        baseAttacksPerSec = 0f,
        effectSummary = "Adjacent Units gain +6 ATK. Does not attack directly.",
        lore = "Carved obsidian stained crimson; every blade sharpened on its rim bites deeper.",
        shopCost = 80
    )

    val plagueCrowUnit = CardDefinition(
        id = "plague_crow_unit",
        name = "Carrion Crow",
        kind = CardKind.UNIT,
        archetype = CardArchetype.BEAST,
        artType = CardArtType.PLAGUE_CROW_UNIT,
        rarity = CardRarity.COVENANT,
        baseAtk = 12,
        baseAttacksPerSec = 1.25f,
        effectSummary = "Each hit yields +1 Soul and grants +2 ATK per adjacent Beast.",
        lore = "Feasts upon fallen seraph feathers and leaves green blight in its wake.",
        shopCost = 85
    )

    val abyssalKnight = CardDefinition(
        id = "abyssal_knight",
        name = "Abyssal Knight",
        kind = CardKind.UNIT,
        archetype = CardArchetype.FIEND,
        artType = CardArtType.ABYSSAL_KNIGHT,
        rarity = CardRarity.COVENANT,
        baseAtk = 22,
        baseAttacksPerSec = 0.85f,
        effectSummary = "Vanguard: Gains +5 ATK for every adjacent Fiend or Undead.",
        lore = "An oathbreaker clad in scarred iron who answers only to the Covenant.",
        shopCost = 95
    )

    val allCards: List<CardDefinition> = listOf(
        flaterrer,
        demon,
        meat,
        hellbat,
        hellhound,
        skull,
        gluttonImp,
        boneArcher,
        soulLantern,
        bloodAltar,
        plagueCrowUnit,
        abyssalKnight
    )

    val starterCardIds: Set<String> = setOf(flaterrer.id, demon.id, meat.id, hellbat.id, hellhound.id, skull.id)

    fun byId(id: String): CardDefinition = allCards.firstOrNull { it.id == id } ?: demon

    val allRelics: List<Relic> = listOf(
        Relic("charred_fang", "Charred Fang", "All Beast and Fiend units gain +3 base ATK."),
        Relic("covenant_chalice", "Covenant Chalice", "Covenant Gauge fills 25% faster from every strike."),
        Relic("bone_dice", "Bone Dice", "Begin every battle with +1 extra Reroll."),
        Relic("seraph_feather", "Tattered Feather", "Start every wave with 15 instant damage dealt to the Threat."),
        Relic("butcher_cleaver", "Butcher's Cleaver", "Devouring Meat grants an additional +4 ATK and +15 Souls."),
        Relic("soul_funnel", "Cyan Funnel", "Earn +25% bonus Souls from every wave clear.")
    )

    val allEvents: List<GameEvent> = listOf(
        GameEvent(
            id = "bleeding_bowl",
            title = "The Bleeding Bowl",
            narrative = "An iron basin rests upon cracked flagstones. A whisper demands tribute before the road continues.",
            choices = listOf(
                EventChoice("offer_integrity", "Spill your vitality (-1 Altar Integrity)", "Gain 120 Souls & a random Relic"),
                EventChoice("offer_souls", "Drop coins into the ash (-45 Souls)", "Upgrade a random card (+5 ATK)"),
                EventChoice("walk_past", "Extinguish the candle and pass", "Gain +1 Reroll")
            )
        ),
        GameEvent(
            id = "wandering_butcher",
            title = "The Hollow Butcher",
            narrative = "A towering silhouette drags a cleaver through tall grass, offering slabs of warm Meat and sharpened fiends.",
            choices = listOf(
                EventChoice("take_meat", "Take two cuts of Meat", "Add 2 Meat cards to your Deck"),
                EventChoice("hire_demon", "Trade 55 Souls for a Demon", "-55 Souls, add Demon to Deck"),
                EventChoice("steal_cleaver", "Mend the altar at his hearth", "Restore +1 Altar Integrity")
            )
        ),
        GameEvent(
            id = "whispering_gallows",
            title = "Whispering Gallows",
            narrative = "Three cages sway in the dead wind. Inside, an Abyssal Knight and a swarm of Hellbats await release.",
            choices = listOf(
                EventChoice("free_knight", "Shatter the iron lock (-70 Souls)", "Add Abyssal Knight to Deck"),
                EventChoice("free_bats", "Open the wicker cage", "Add Hellbat & +20 Souls"),
                EventChoice("pray", "Record the runes", "Gain +2 Rerolls")
            )
        ),
        GameEvent(
            id = "bone_scribe",
            title = "The Bone Scribe",
            narrative = "A hunched figure etches fresh covenants onto parchment using crimson ink.",
            choices = listOf(
                EventChoice("bless_card", "Sign the Covenant", "Bless strongest card (+4 ATK, +15% SPD)"),
                EventChoice("copy_soul", "Collect ink drippings", "Gain +75 Souls")
            )
        )
    )
}
