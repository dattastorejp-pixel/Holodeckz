package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.RunPhase
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.CollectionScreen
import com.example.ui.screens.CursorSelectScreen
import com.example.ui.screens.EventScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.RunEndScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.StarterRevealScreen
import com.example.ui.screens.TitleScreen
import com.example.ui.screens.UpgradeScreen
import com.example.ui.theme.HelldeckTheme
import com.example.viewmodel.HelldeckViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HelldeckTheme {
                HelldeckApp()
            }
        }
    }
}

@Composable
fun HelldeckApp(
    viewModel: HelldeckViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Track whether Settings was opened mid-run so Back returns cleanly to Battle or Map
    var settingsReturnPhase by remember { mutableStateOf<RunPhase?>(null) }

    when (state.phase) {
        RunPhase.TITLE -> {
            TitleScreen(
                runsCompleted = state.settings.runsCompleted,
                bestWave = state.settings.bestWaveReached,
                onStart = viewModel::openCursorSelect,
                onSettings = {
                    settingsReturnPhase = RunPhase.TITLE
                    viewModel.openSettings()
                },
                onCollection = viewModel::openCollection
            )
        }

        RunPhase.CURSOR_SELECT -> {
            CursorSelectScreen(
                selectedIdol = state.selectedIdol,
                onSelectIdol = viewModel::selectIdol,
                onConfirm = viewModel::confirmIdolAndStartRun,
                onBack = viewModel::returnToTitle
            )
        }

        RunPhase.STARTER_REVEAL -> {
            StarterRevealScreen(
                starters = state.deck,
                onStartBattle = viewModel::startOpeningBattleFromReveal,
                onBack = viewModel::openCursorSelect
            )
        }

        RunPhase.BATTLE -> {
            val battle = state.battle
            if (battle != null) {
                BattleScreen(
                    battle = battle,
                    selectedIdol = state.selectedIdol,
                    souls = state.souls,
                    enemyMoney = state.enemyMoney,
                    rerolls = state.rerolls,
                    altarIntegrity = state.altarIntegrity,
                    maxAltarIntegrity = state.maxAltarIntegrity,
                    deck = state.deck,
                    relics = state.relics,
                    onBoardTileTap = viewModel::onBoardTileTapped,
                    onSelectHandCard = viewModel::selectHandCard,
                    onTriggerCursorAbility = viewModel::triggerCursorAbility,
                    onTogglePause = viewModel::togglePause,
                    onCycleSpeed = viewModel::cycleSpeed,
                    onToggleDeckSheet = viewModel::toggleDeckSheet,
                    onInspectCard = viewModel::inspectCard,
                    onChooseCovenant = viewModel::chooseCovenantCard,
                    onRerollCovenant = viewModel::rerollCovenantOffer,
                    onSkipCovenant = viewModel::skipCovenantOffer,
                    onSelectWaveReward = viewModel::selectWaveRewardCard,
                    onRerollWaveReward = viewModel::rerollWaveReward,
                    onSkipWaveReward = viewModel::skipWaveReward,
                    onClaimSouls = viewModel::claimLootSouls,
                    onClaimRerolls = viewModel::claimLootRerolls,
                    onClaimRelic = viewModel::claimLootRelic,
                    onContinueToMap = viewModel::finishBattleToMap,
                    onOpenSettings = {
                        settingsReturnPhase = RunPhase.BATTLE
                        viewModel.togglePause()
                        viewModel.openSettings()
                    },
                    onRetreatToTitle = viewModel::returnToTitle
                )
            }
        }

        RunPhase.MAP -> {
            MapScreen(
                nodes = state.mapNodes,
                souls = state.souls,
                rerolls = state.rerolls,
                altarIntegrity = state.altarIntegrity,
                maxAltarIntegrity = state.maxAltarIntegrity,
                deck = state.deck,
                relics = state.relics,
                statusBanner = state.statusBanner,
                onSelectNode = viewModel::selectMapNode,
                onOpenSettings = {
                    settingsReturnPhase = RunPhase.MAP
                    viewModel.openSettings()
                },
                onRetreatToTitle = viewModel::returnToTitle
            )
        }

        RunPhase.EVENT -> {
            state.currentEvent?.let { event ->
                EventScreen(
                    event = event,
                    outcomeText = state.eventOutcomeText,
                    souls = state.souls,
                    rerolls = state.rerolls,
                    onChoose = viewModel::chooseEventOption,
                    onContinue = viewModel::leaveEventToMap
                )
            }
        }

        RunPhase.SHOP -> {
            ShopScreen(
                offers = state.shopOffers,
                souls = state.souls,
                rerolls = state.rerolls,
                statusBanner = state.statusBanner,
                onBuy = viewModel::buyShopOffer,
                onLeave = viewModel::leaveShopToMap
            )
        }

        RunPhase.UPGRADE -> {
            UpgradeScreen(
                deck = state.deck,
                onUpgradeCard = viewModel::upgradeCardInDeck,
                onSkip = viewModel::skipUpgradeToMap
            )
        }

        RunPhase.COLLECTION -> {
            CollectionScreen(
                discoveredIds = state.settings.discoveredCardIds,
                onBack = viewModel::returnToTitle
            )
        }

        RunPhase.SETTINGS -> {
            SettingsScreen(
                settings = state.settings,
                onToggleSoundHaptics = viewModel::setSoundHaptics,
                onSetDefaultSpeed = viewModel::setDefaultSpeed,
                onToggleDamageNumbers = viewModel::setShowDamageNumbers,
                onResetProgress = viewModel::resetProgress,
                onBack = viewModel::returnFromSettings
            )
        }

        RunPhase.VICTORY -> {
            RunEndScreen(
                victory = true,
                souls = state.souls,
                deckSize = state.deck.size,
                relicsCount = state.relics.size,
                onPlayAgain = viewModel::openCursorSelect,
                onReturnTitle = viewModel::returnToTitle
            )
        }

        RunPhase.DEFEAT -> {
            RunEndScreen(
                victory = false,
                souls = state.souls,
                deckSize = state.deck.size,
                relicsCount = state.relics.size,
                onPlayAgain = viewModel::openCursorSelect,
                onReturnTitle = viewModel::returnToTitle
            )
        }
    }
}
