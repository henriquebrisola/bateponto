package com.bateponto.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bateponto.app.ads.AdConfig
import com.bateponto.app.ads.ConsentManager
import com.bateponto.app.data.DataStoreGameStateRepository
import com.bateponto.app.domain.model.ScreenPhase
import com.bateponto.app.ui.GameViewModel
import com.bateponto.app.ui.screens.GameScreen
import com.bateponto.app.ui.screens.SetupScreen
import com.bateponto.app.ui.theme.BatePontoTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels {
        GameViewModel.factory(DataStoreGameStateRepository(applicationContext))
    }

    private lateinit var consentManager: ConsentManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        consentManager = ConsentManager(applicationContext)
        consentManager.gatherConsentAndInitializeAds(this)

        setContent {
            BatePontoTheme {
                val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()
                val gameState by viewModel.state.collectAsStateWithLifecycle()
                val canRequestAds by consentManager.canRequestAds.collectAsStateWithLifecycle()
                val isPrivacyOptionsRequired by consentManager.isPrivacyOptionsRequired
                    .collectAsStateWithLifecycle()

                if (!isLoaded) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                } else {
                    when (gameState.phase) {
                        ScreenPhase.SETUP -> {
                            // Pressing Back while editing an active match returns to GameScreen preserving scores
                            BackHandler(enabled = gameState.isEditingActiveMatch) {
                                viewModel.startMatch()
                            }

                            SetupScreen(
                                state = gameState,
                                canRequestAds = canRequestAds,
                                isPrivacyOptionsRequired = isPrivacyOptionsRequired,
                                onAddPlayer = viewModel::addPlayer,
                                onRemoveLastPlayer = viewModel::removeLastPlayer,
                                onRemovePlayer = viewModel::removePlayer,
                                onUpdatePlayerName = viewModel::updatePlayerName,
                                onUpdatePlayerColor = viewModel::updatePlayerColor,
                                onStartOrSaveMatch = viewModel::startMatch,
                                onOpenPrivacyPolicy = ::openPrivacyPolicy,
                                onOpenPrivacyOptions = {
                                    consentManager.showPrivacyOptionsForm(this@MainActivity)
                                },
                            )
                        }

                        ScreenPhase.GAME -> {
                            GameScreen(
                                players = gameState.players,
                                isPrivacyOptionsRequired = isPrivacyOptionsRequired,
                                onIncrementScore = viewModel::incrementScore,
                                onSetExactScore = viewModel::setExactScore,
                                onMovePlayer = viewModel::movePlayer,
                                onOpenEditPlayers = viewModel::openEditPlayers,
                                onResetScores = viewModel::resetScores,
                                onNewMatch = viewModel::resetToNewMatch,
                                onOpenPrivacyPolicy = ::openPrivacyPolicy,
                                onOpenPrivacyOptions = {
                                    consentManager.showPrivacyOptionsForm(this@MainActivity)
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    private fun openPrivacyPolicy() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(AdConfig.PRIVACY_POLICY_URL))
        runCatching { startActivity(intent) }
    }
}
