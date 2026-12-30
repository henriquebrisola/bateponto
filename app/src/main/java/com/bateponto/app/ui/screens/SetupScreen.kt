package com.bateponto.app.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bateponto.app.R
import com.bateponto.app.billing.BillingUiState
import com.bateponto.app.domain.PlayerColorPalette
import com.bateponto.app.domain.SmartInitials
import com.bateponto.app.domain.model.GameState
import com.bateponto.app.domain.model.Player
import com.bateponto.app.ui.components.AdMobBanner
import com.bateponto.app.ui.components.ColorPickerDialog
import com.bateponto.app.ui.theme.BrandAmber
import com.bateponto.app.ui.theme.BrandCobalt
import com.bateponto.app.ui.theme.BrandCoral
import com.bateponto.app.ui.theme.BrandEmerald

@Composable
fun SetupScreen(
    state: GameState,
    billingState: BillingUiState,
    canRequestAds: Boolean,
    isPrivacyOptionsRequired: Boolean,
    onAddPlayer: () -> Unit,
    onRemoveLastPlayer: () -> Unit,
    onRemovePlayer: (String) -> Unit,
    onUpdatePlayerName: (String, String) -> Unit,
    onUpdatePlayerColor: (String, Long) -> Boolean,
    onStartOrSaveMatch: () -> Unit,
    onRemoveAdsClick: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenPrivacyOptions: () -> Unit,
) {
    val fallbackPrefix = stringResource(R.string.setup_fallback_prefix)
    val smartLabels = remember(state.players, fallbackPrefix) {
        SmartInitials.compute(state.players, fallbackPrefix)
    }

    var colorPickerPlayerId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // Header (Minimalist Swiss Flat — Proposta 1)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MiniBrandMark()
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.isEditingActiveMatch) {
                        stringResource(R.string.setup_edit_title)
                    } else {
                        stringResource(R.string.app_name)
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (state.isEditingActiveMatch) {
                        stringResource(R.string.setup_edit_subtitle)
                    } else {
                        stringResource(R.string.app_subtitle)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (isPrivacyOptionsRequired && !billingState.isAdFree) {
                IconButton(onClick = onOpenPrivacyOptions) {
                    Icon(
                        imageVector = Icons.Rounded.PrivacyTip,
                        contentDescription = stringResource(R.string.menu_privacy_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onOpenPrivacyPolicy) {
                Icon(
                    imageVector = Icons.Rounded.Policy,
                    contentDescription = stringResource(R.string.menu_privacy_policy),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Player count stepper card
        PlayerCountCard(
            playerCount = state.players.size,
            onDecrement = onRemoveLastPlayer,
            onIncrement = onAddPlayer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Scrollable player list
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(
                items = state.players,
                key = { _, player -> player.id },
            ) { index, player ->
                PlayerSetupRow(
                    index = index,
                    player = player,
                    smartLabel = smartLabels[player.id].orEmpty(),
                    showScoreBadge = state.isEditingActiveMatch,
                    canRemove = state.players.size > 1,
                    onNameChange = { onUpdatePlayerName(player.id, it) },
                    onColorClick = { colorPickerPlayerId = player.id },
                    onRemoveClick = { onRemovePlayer(player.id) },
                )
            }
        }

        // Primary CTA button
        Button(
            onClick = onStartOrSaveMatch,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(
                text = if (state.isEditingActiveMatch) {
                    stringResource(R.string.setup_save_changes)
                } else {
                    stringResource(R.string.setup_start_game)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        // Remove Ads one-time purchase strip + AdMob Banner (hidden once unlocked)
        if (billingState.isEntitlementLoaded && !billingState.isAdFree) {
            RemoveAdsStrip(
                formattedPrice = billingState.formattedPrice,
                isPurchasePending = billingState.isPurchasePending,
                isBusy = billingState.isBusy,
                onClick = onRemoveAdsClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 10.dp),
            )

            AdMobBanner(
                canRequestAds = canRequestAds,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    // Color picker modal
    val activePlayer = state.players.firstOrNull { it.id == colorPickerPlayerId }
    if (activePlayer != null) {
        val usedByOthers = remember(state.players, activePlayer.id) {
            state.players
                .filter { it.id != activePlayer.id }
                .map { it.colorArgb }
                .toSet()
        }
        ColorPickerDialog(
            currentColorArgb = activePlayer.colorArgb,
            usedByOtherPlayers = usedByOthers,
            onSelectColor = { chosenColor ->
                if (onUpdatePlayerColor(activePlayer.id, chosenColor)) {
                    colorPickerPlayerId = null
                }
            },
            onDismiss = { colorPickerPlayerId = null },
        )
    }
}

@Composable
private fun MiniBrandMark() {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
            .padding(2.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 7.dp))
                        .background(BrandCoral)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topEnd = 7.dp))
                        .background(BrandCobalt)
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(bottomStart = 7.dp))
                        .background(BrandAmber)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(bottomEnd = 7.dp))
                        .background(BrandEmerald)
                )
            }
        }
    }
}

@Composable
private fun PlayerCountCard(
    playerCount: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Text(
                text = stringResource(R.string.setup_players_section),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CircleStepperButton(
                    icon = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.setup_remove_player),
                    enabled = playerCount > 1,
                    onClick = onDecrement,
                )

                Text(
                    text = if (playerCount == 1) {
                        stringResource(R.string.setup_player_count_one)
                    } else {
                        stringResource(R.string.setup_player_count_many, playerCount)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                CircleStepperButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.setup_add_player),
                    enabled = true,
                    onClick = onIncrement,
                )
            }
        }
    }
}

@Composable
private fun CircleStepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                },
            )
        }
    }
}

@Composable
private fun PlayerSetupRow(
    index: Int,
    player: Player,
    smartLabel: String,
    showScoreBadge: Boolean,
    canRemove: Boolean,
    onNameChange: (String) -> Unit,
    onColorClick: () -> Unit,
    onRemoveClick: () -> Unit,
) {
    val swatchColor = Color(player.colorArgb)
    val labelContentColor = Color(PlayerColorPalette.contentColorArgb(player.colorArgb))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Color swatch button (clickable to pick a distinct color)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(1.dp, Color.Black.copy(alpha = 0.1f), CircleShape)
                    .clickable(onClick = onColorClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = smartLabel,
                    color = labelContentColor,
                    fontSize = if (smartLabel.length <= 2) 12.sp else 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Optional player name field
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (player.name.isEmpty()) {
                    Text(
                        text = stringResource(R.string.setup_player_name_hint, index + 1),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = player.name,
                    onValueChange = { if (it.length <= 30) onNameChange(it) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (showScoreBadge) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = stringResource(R.string.setup_player_score_badge, player.score),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (canRemove) {
                IconButton(
                    onClick = onRemoveClick,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.setup_remove_player),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RemoveAdsStrip(
    formattedPrice: String?,
    isPurchasePending: Boolean,
    isBusy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = when {
        isPurchasePending -> stringResource(R.string.remove_ads_pending)
        !formattedPrice.isNullOrBlank() -> stringResource(R.string.remove_ads_cta_with_price, formattedPrice)
        else -> stringResource(R.string.remove_ads_cta)
    }

    Surface(
        onClick = onClick,
        enabled = !isBusy && !isPurchasePending,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.WorkspacePremium,
                contentDescription = null,
                tint = BrandCobalt,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
