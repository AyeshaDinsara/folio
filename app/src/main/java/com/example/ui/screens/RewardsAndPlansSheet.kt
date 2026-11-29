package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.AdMobTestConfig
import com.example.data.MonetizationDefaults
import com.example.data.PremiumPerk
import com.example.data.ProfilePhotoHelper
import com.example.data.SubscriptionPlan
import com.example.data.UserMonetizationState
import com.example.ui.theme.LocalFolioColors
import kotlinx.coroutines.delay

@Composable
fun UserAvatarImage(
    photoPath: String?,
    initials: String,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = photoPath) {
        value = ProfilePhotoHelper.loadProfileImageBitmap(photoPath)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.36f).sp,
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
fun TopBarProfileAndCoinsCluster(
    photoPath: String?,
    initials: String,
    coinBalance: Int,
    isSubscribed: Boolean,
    onProfileClick: () -> Unit,
    onCoinsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(start = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(CircleShape)
                .clickable(onClick = onProfileClick)
                .testTag("topbar_profile_button")
        ) {
            UserAvatarImage(
                photoPath = photoPath,
                initials = initials,
                size = 38.dp,
            )
        }

        Surface(
            color = if (isSubscribed) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                Color(0xFFFFF8E1)
            },
            shape = CircleShape,
            border = BorderStroke(
                1.dp,
                if (isSubscribed) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                else Color(0xFFF59E0B).copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .defaultMinSize(minHeight = 36.dp)
                .clip(CircleShape)
                .clickable(onClick = onCoinsClick)
                .testTag("topbar_coins_badge")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = if (isSubscribed) Icons.Rounded.WorkspacePremium else Icons.Rounded.MonetizationOn,
                    contentDescription = "Coin balance",
                    tint = if (isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFD97706),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isSubscribed) "PRO • $coinBalance" else "$coinBalance",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isSubscribed) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF92400E),
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RewardsAndPlansSheet(
    monetizationState: UserMonetizationState,
    onWatchRewardedAd: () -> Unit,
    onSimulateRewardedAd: () -> Unit,
    onUnlockPerk: (PremiumPerk) -> Unit,
    onUnlockCustomBuilder: () -> Unit,
    onOpenThemes: () -> Unit,
    onActivateSubscription: (SubscriptionPlan) -> Unit,
    onDevAddCoins: (Int) -> Unit,
    onDevResetCoins: () -> Unit,
    onDevResetUnlocks: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val folioColors = LocalFolioColors.current
    var showDevPanel by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "Coins & Folio Pass",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            // 1. Coin Wallet Hero
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "YOUR COIN WALLET",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                            Text(
                                text = "${monetizationState.coinBalance} Coins",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("sheet_coin_balance_text")
                            )
                        }
                        Surface(
                            color = if (monetizationState.isSubscribed) folioColors.healthyContainer else MaterialTheme.colorScheme.surface,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = monetizationState.subscriptionPlan.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (monetizationState.isSubscribed) folioColors.onHealthyContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Text(
                        text = if (monetizationState.isSubscribed) {
                            "Folio Pass active: all themes & features are unlocked, with an ad-free experience."
                        } else {
                            "Watch a short rewarded ad to earn +${MonetizationDefaults.REWARDED_AD_COIN_REWARD} coins per view. Two ads unlock any preset theme (10 coins), or 3 ads unlock custom colors or pro perks (15 coins)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                    )

                    Button(
                        onClick = onWatchRewardedAd,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("watch_ad_collect_coins_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Watch Ad to Collect +${MonetizationDefaults.REWARDED_AD_COIN_REWARD} Coins")
                    }
                }
            }

            // 2. Subscription Plans
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Upgrade to Folio Pass",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Unlock every preset & custom theme, unlimited goals & category budgets, Work calendar sync, ad-free mode, plus +${MonetizationDefaults.SUBSCRIPTION_BONUS_COINS} bonus coins.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SubscriptionPlanCard(
                        plan = SubscriptionPlan.SIX_MONTHS,
                        isActive = monetizationState.subscriptionPlan == SubscriptionPlan.SIX_MONTHS,
                        onSelect = { onActivateSubscription(SubscriptionPlan.SIX_MONTHS) },
                        testTag = "subscribe_six_months_button",
                        modifier = Modifier.weight(1f),
                    )
                    SubscriptionPlanCard(
                        plan = SubscriptionPlan.TWELVE_MONTHS,
                        isActive = monetizationState.subscriptionPlan == SubscriptionPlan.TWELVE_MONTHS,
                        onSelect = { onActivateSubscription(SubscriptionPlan.TWELVE_MONTHS) },
                        testTag = "subscribe_twelve_months_button",
                        modifier = Modifier.weight(1f),
                    )
                }

                if (monetizationState.isSubscribed) {
                    TextButton(
                        onClick = { onActivateSubscription(SubscriptionPlan.FREE) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Switch back to Free Plan (Testing)")
                    }
                }
            }

            // 3. Spend Coins on Practical Perks & Themes
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Spend Coins to Unlock",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                PremiumPerk.entries.forEach { perk ->
                    val unlocked = monetizationState.isPerkUnlocked(perk)
                    UnlockableFeatureRow(
                        title = perk.title,
                        subtitle = "${perk.featureArea} • ${perk.description}",
                        coinCost = perk.coinCost,
                        unlocked = unlocked,
                        viaPass = monetizationState.isSubscribed,
                        onUnlock = { onUnlockPerk(perk) },
                        testTag = "unlock_perk_${perk.id}",
                    )
                }

                UnlockableFeatureRow(
                    title = "Custom Color Studio",
                    subtitle = "Themes • Build & save unlimited custom hex/HSV palettes",
                    coinCost = MonetizationDefaults.CUSTOM_THEME_BUILDER_COIN_COST,
                    unlocked = monetizationState.canUseCustomThemeBuilder,
                    viaPass = monetizationState.isSubscribed,
                    onUnlock = onUnlockCustomBuilder,
                    testTag = "unlock_custom_studio_button",
                )

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenThemes()
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("browse_preset_themes_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Browse Preset Themes (${MonetizationDefaults.PRESET_THEME_COIN_COST} Coins each)")
                }
            }

            // 4. Developer Test Panel (Safe Testing Controls)
            DeveloperTestPanelCard(
                expanded = showDevPanel,
                onToggleExpanded = { showDevPanel = !showDevPanel },
                monetizationState = monetizationState,
                onSimulateRewardedAd = onSimulateRewardedAd,
                onAddCoins = onDevAddCoins,
                onResetCoins = onDevResetCoins,
                onResetUnlocks = onDevResetUnlocks,
                onSelectPlan = onActivateSubscription,
            )
        }
    }
}

@Composable
private fun SubscriptionPlanCard(
    plan: SubscriptionPlan,
    isActive: Boolean,
    onSelect: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val isBestValue = plan.badgeText != null
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer
            } else if (isBestValue) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            }
        ),
        border = BorderStroke(
            width = if (isActive || isBestValue) 1.5.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary
            else if (isBestValue) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onSelect)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.height(22.dp), contentAlignment = Alignment.CenterStart) {
                if (plan.badgeText != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = plan.badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Text(
                text = plan.label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = plan.priceLabel,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = plan.durationLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Text(
                        text = if (isActive) "Active" else "Choose",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun UnlockableFeatureRow(
    title: String,
    subtitle: String,
    coinCost: Int,
    unlocked: Boolean,
    viaPass: Boolean,
    onUnlock: () -> Unit,
    testTag: String,
) {
    val folioColors = LocalFolioColors.current
    Surface(
        color = if (unlocked) {
            folioColors.healthyContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (unlocked) {
                Surface(
                    color = folioColors.healthyContainer,
                    shape = CircleShape
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Unlocked",
                            tint = folioColors.healthy,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (viaPass) "Pass" else "Unlocked",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = folioColors.onHealthyContainer
                        )
                    }
                }
            } else {
                FilledTonalButton(
                    onClick = onUnlock,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag(testTag)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("$coinCost")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeveloperTestPanelCard(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    monetizationState: UserMonetizationState,
    onSimulateRewardedAd: () -> Unit,
    onAddCoins: (Int) -> Unit,
    onResetCoins: () -> Unit,
    onResetUnlocks: () -> Unit,
    onSelectPlan: (SubscriptionPlan) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("developer_test_panel_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClick = onToggleExpanded)
                    .padding(vertical = 4.dp)
                    .testTag("developer_test_panel_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BugReport,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Developer Test Panel (Testing Only)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Simulate ads, coins & subscription plans safely",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse test panel" else "Expand test panel"
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider()
                    Text(
                        text = "AdMob App ID: ${AdMobTestConfig.TEST_APP_ID}\nRewarded Unit: ${AdMobTestConfig.TEST_REWARDED_AD_UNIT_ID}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onSimulateRewardedAd,
                            modifier = Modifier.testTag("dev_simulate_ad_button")
                        ) {
                            Text("Simulate Ad (+${MonetizationDefaults.REWARDED_AD_COIN_REWARD})")
                        }
                        FilledTonalButton(
                            onClick = { onAddCoins(15) },
                            modifier = Modifier.testTag("dev_add_coins_button")
                        ) {
                            Text("+15 Coins")
                        }
                        OutlinedButton(
                            onClick = onResetCoins,
                            modifier = Modifier.testTag("dev_reset_coins_button")
                        ) {
                            Text("Reset Coins (0)")
                        }
                        OutlinedButton(
                            onClick = onResetUnlocks,
                            modifier = Modifier.testTag("dev_reset_unlocks_button")
                        ) {
                            Text("Reset All Unlocks")
                        }
                    }

                    Text(
                        text = "Toggle Subscription State:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SubscriptionPlan.entries.forEach { plan ->
                            val active = monetizationState.subscriptionPlan == plan
                            if (active) {
                                Button(
                                    onClick = { onSelectPlan(plan) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("dev_plan_${plan.id}")
                                ) {
                                    Text("${plan.label} (${plan.priceLabel})")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onSelectPlan(plan) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("dev_plan_${plan.id}")
                                ) {
                                    Text("${plan.label} (${plan.priceLabel})")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SimulatedRewardedAdDialog(
    rewardCoins: Int = MonetizationDefaults.REWARDED_AD_COIN_REWARD,
    onClaimReward: () -> Unit,
    onCancel: () -> Unit,
) {
    var secondsLeft by remember { mutableIntStateOf(4) }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }
    val progress = ((4 - secondsLeft).toFloat() / 4f).coerceIn(0f, 1f)

    AlertDialog(
        onDismissRequest = onCancel,
        icon = {
            Icon(
                imageVector = Icons.Rounded.PlayCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = { Text("Simulated Test Rewarded Ad") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Preview fallback for AdMob Rewarded Test Unit:\n${AdMobTestConfig.TEST_REWARDED_AD_UNIT_ID}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (secondsLeft > 0) {
                                "Reward unlocks in ${secondsLeft}s…"
                            } else {
                                "Reward ready! Claim +$rewardCoins Coins."
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onClaimReward,
                enabled = secondsLeft == 0,
                modifier = Modifier.testTag("claim_simulated_ad_reward_button")
            ) {
                Text("Claim +$rewardCoins Coins")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("Close")
            }
        }
    )
}

@Composable
fun FeatureUnlockPromptDialog(
    title: String,
    description: String,
    coinCost: Int,
    currentCoins: Int,
    onUnlockWithCoins: () -> Unit,
    onWatchAdForCoins: () -> Unit,
    onOpenPlans: () -> Unit,
    onDismiss: () -> Unit,
) {
    val canAfford = currentCoins >= coinCost
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (canAfford) Icons.Rounded.AutoAwesome else Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cost: $coinCost Coins",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "You have: $currentCoins Coins",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (canAfford) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                }
                if (!canAfford) {
                    Text(
                        text = "Watch rewarded ads (+${MonetizationDefaults.REWARDED_AD_COIN_REWARD} coins each) or upgrade to Folio Pass ($0.99 / $1.99) to unlock everything.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (canAfford) {
                Button(
                    onClick = onUnlockWithCoins,
                    modifier = Modifier.testTag("confirm_unlock_with_coins_button")
                ) {
                    Text("Unlock ($coinCost Coins)")
                }
            } else {
                Button(
                    onClick = onWatchAdForCoins,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("prompt_watch_ad_button")
                ) {
                    Text("Watch Ad (+${MonetizationDefaults.REWARDED_AD_COIN_REWARD})")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onOpenPlans) {
                    Text("Plans")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
