package com.f7developer.strobeshot.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.f7developer.strobeshot.BuildConfig
import com.f7developer.strobeshot.data.ThemeMode
import com.f7developer.strobeshot.monetization.MonetizationConfig
import com.f7developer.strobeshot.monetization.StrobeBannerAd
import com.f7developer.strobeshot.monetization.SystemActions
import com.f7developer.strobeshot.ui.components.ScreenHeader
import com.f7developer.strobeshot.viewmodel.AppViewModel

@Composable
fun SettingsScreen(
    appViewModel: AppViewModel,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val themeMode by appViewModel.themeMode.collectAsStateWithLifecycle()
    val haptics by appViewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val tactileSound by appViewModel.tactileSoundEnabled.collectAsStateWithLifecycle()
    val progress by appViewModel.progress.collectAsStateWithLifecycle()
    val billing by appViewModel.billingState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    val adsStatus = when {
        progress.adsRemoved -> "removed by purchase"
        MonetizationConfig.useTestAdUnits -> "using test units"
        MonetizationConfig.bannerUnitId == null -> "disabled until production units are configured"
        else -> "using production units"
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ScreenHeader(
            title = "Settings",
            subtitle = "Appearance, feedback, purchases, and privacy",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SettingsGroup(title = "Appearance") {
                    Text(
                        "Theme",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { appViewModel.setThemeMode(mode) },
                                label = {
                                    Text(
                                        when (mode) {
                                            ThemeMode.LIGHT -> "Light"
                                            ThemeMode.DARK -> "Dark"
                                            ThemeMode.SYSTEM -> "System"
                                        }
                                    )
                                },
                            )
                        }
                    }
                    Text(
                        "Light mode is the default F7 Developer experience. Dark mode keeps the same optical accent language while reducing glare during night capture sessions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Justify,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            item {
                SettingsGroup(title = "Feedback") {
                    SwitchRow(
                        title = "Haptic feedback",
                        subtitle = "Short tactile confirmation for capture and important actions.",
                        checked = haptics,
                        onCheckedChange = appViewModel::setHapticsEnabled,
                    )
                    SwitchRow(
                        title = "Sound effects",
                        subtitle = "Uses restrained non-musical tactile system sounds only.",
                        checked = tactileSound,
                        onCheckedChange = appViewModel::setTactileSoundEnabled,
                    )
                }
            }

            item {
                SettingsGroup(title = "Purchases") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Block, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Remove Ads",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                if (progress.adsRemoved) "Owned — banner and interstitial ads are disabled permanently."
                                else "One-time non-consumable purchase • ${billing.priceText}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Button(
                            onClick = { activity?.let(appViewModel::purchaseRemoveAds) },
                            enabled = !progress.adsRemoved && billing.productAvailable,
                            modifier = Modifier.weight(1f),
                        ) { Text(if (progress.adsRemoved) "Owned" else "Buy ${billing.priceText}") }
                        OutlinedButton(
                            onClick = appViewModel::restorePurchases,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Restore")
                        }
                    }
                    billing.message?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    if (!billing.productAvailable && !progress.adsRemoved) {
                        Text(
                            "The production product \"${MonetizationConfig.REMOVE_ADS_PRODUCT_ID}\" must be configured in Play Console before purchase becomes available.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Justify,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }

            item {
                SettingsGroup(title = "Support") {
                    ActionRow(Icons.Default.Star, "Rate StrobeShot", "Open the Google Play in-app review flow.") {
                        activity?.let(SystemActions::requestInAppReview)
                    }
                    ActionRow(Icons.Default.Share, "Share StrobeShot", "Send the app link through the native Android share sheet.") {
                        SystemActions.shareApplication(context)
                    }
                    ActionRow(Icons.Default.PrivacyTip, "Privacy policy", "Read how camera frames, purchases, ads, and local files are handled.") {
                        SystemActions.openPrivacyPolicy(context)
                    }
                    ActionRow(Icons.Default.Info, "About F7 Developer", "Version, credits, and technical principles.", trailing = true) {
                        onOpenAbout()
                    }
                }
            }

            item {
                SettingsGroup(title = "Diagnostics") {
                    Text(
                        "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • ads are $adsStatus. Use this action if you want to review the capture workflow.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Justify,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(onClick = appViewModel::resetOnboardingForPreview) {
                        Text("Replay onboarding")
                    }
                }
            }

            item {
                androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    StrobeBannerAd(adsRemoved = progress.adsRemoved)
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Card(shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(17.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: Boolean = false,
    onClick: () -> Unit,
) {
    ListItem(
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        headlineContent = { Text(title, fontWeight = FontWeight.Bold) },
        supportingContent = { Text(subtitle) },
        trailingContent = { Icon(if (trailing) Icons.Default.ChevronRight else Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        tonalElevation = 0.dp,
    )
}
