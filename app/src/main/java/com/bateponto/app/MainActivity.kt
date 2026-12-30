package com.bateponto.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bateponto.app.ads.AdConfig
import com.bateponto.app.ads.ConsentManager
import com.bateponto.app.billing.BillingEvent
import com.bateponto.app.billing.BillingManager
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
    private lateinit var billingManager: BillingManager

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

        billingManager = BillingManager(applicationContext)
        billingManager.start()

        setContent {
            BatePontoTheme {
                val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()
                val gameState by viewModel.state.collectAsStateWithLifecycle()
                val billingState by billingManager.uiState.collectAsStateWithLifecycle()
                val canRequestAds by consentManager.canRequestAds.collectAsStateWithLifecycle()
                val isPrivacyOptionsRequired by consentManager.isPrivacyOptionsRequired
                    .collectAsStateWithLifecycle()

                LaunchedEffect(billingManager) {
                    billingManager.events.collect { event ->
                        val msgRes = when (event) {
                            BillingEvent.PURCHASE_SUCCESS -> R.string.billing_purchase_success
                            BillingEvent.PURCHASE_PENDING -> R.string.billing_purchase_pending
                            BillingEvent.ALREADY_OWNED -> R.string.billing_already_owned
                            BillingEvent.PRODUCT_UNAVAILABLE -> R.string.billing_product_unavailable
                            BillingEvent.PURCHASE_FAILED -> R.string.billing_purchase_failed
                            BillingEvent.RESTORE_SUCCESS -> R.string.billing_restore_success
                            BillingEvent.RESTORE_NOTHING_FOUND -> R.string.billing_restore_nothing
                        }
                        Toast.makeText(this@MainActivity, getString(msgRes), Toast.LENGTH_LONG).show()
                    }
                }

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
                                billingState = billingState,
                                canRequestAds = canRequestAds && billingState.isEntitlementLoaded && !billingState.isAdFree,
                                isPrivacyOptionsRequired = isPrivacyOptionsRequired,
                                onAddPlayer = viewModel::addPlayer,
                                onRemoveLastPlayer = viewModel::removeLastPlayer,
                                onRemovePlayer = viewModel::removePlayer,
                                onUpdatePlayerName = viewModel::updatePlayerName,
                                onUpdatePlayerColor = viewModel::updatePlayerColor,
                                onStartOrSaveMatch = viewModel::startMatch,
                                onRemoveAdsClick = {
                                    billingManager.launchRemoveAdsPurchase(this@MainActivity)
                                },
                                onOpenPrivacyPolicy = ::openPrivacyPolicy,
                                onOpenPrivacyOptions = {
                                    consentManager.showPrivacyOptionsForm(this@MainActivity)
                                },
                            )
                        }

                        ScreenPhase.GAME -> {
                            GameScreen(
                                players = gameState.players,
                                billingState = billingState,
                                isPrivacyOptionsRequired = isPrivacyOptionsRequired,
                                onIncrementScore = viewModel::incrementScore,
                                onSetExactScore = viewModel::setExactScore,
                                onMovePlayer = viewModel::movePlayer,
                                onOpenEditPlayers = viewModel::openEditPlayers,
                                onResetScores = viewModel::resetScores,
                                onNewMatch = viewModel::resetToNewMatch,
                                onRemoveAdsClick = {
                                    billingManager.launchRemoveAdsPurchase(this@MainActivity)
                                },
                                onRestorePurchaseClick = {
                                    billingManager.refreshPurchases(userInitiated = true)
                                },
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

    override fun onResume() {
        super.onResume()
        if (::billingManager.isInitialized) {
            billingManager.refreshPurchases(userInitiated = false)
        }
    }

    override fun onDestroy() {
        if (::billingManager.isInitialized) {
            billingManager.destroy()
        }
        super.onDestroy()
    }

    private fun openPrivacyPolicy() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(AdConfig.PRIVACY_POLICY_URL))
        runCatching { startActivity(intent) }
    }
}
