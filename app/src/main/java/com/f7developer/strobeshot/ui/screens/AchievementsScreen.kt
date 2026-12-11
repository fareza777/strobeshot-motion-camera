package com.f7developer.strobeshot.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.f7developer.strobeshot.data.AchievementCatalog
import com.f7developer.strobeshot.monetization.StrobeBannerAd
import com.f7developer.strobeshot.ui.components.ScreenHeader
import com.f7developer.strobeshot.viewmodel.AppViewModel

@Composable
fun AchievementsScreen(
    appViewModel: AppViewModel,
    onBack: () -> Unit,
) {
    val progress by appViewModel.progress.collectAsStateWithLifecycle()
    val rewardedReady by appViewModel.rewardedReady.collectAsStateWithLifecycle()
    val activity = LocalContext.current as? Activity

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ScreenHeader(
            title = "Rewards",
            subtitle = "${progress.credits} creative credits",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                RewardHubCard(
                    credits = progress.credits,
                    streak = progress.currentStreak,
                    canClaimDaily = appViewModel.saveRepository.canClaimDaily(),
                    pendingOfflineMinutes = progress.pendingOfflineMinutes,
                    rewardedReady = rewardedReady,
                    onClaimDaily = appViewModel::claimDailyReward,
                    onClaimOffline = { appViewModel.claimOfflineReward(1) },
                    onDoubleOffline = { activity?.let(appViewModel::claimDoubleOfflineWithRewardedAd) },
                )
            }

            item {
                Text(
                    "Achievements",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            items(AchievementCatalog.all, key = { it.id }) { definition ->
                val unlocked = definition.id in progress.unlockedAchievements
                val current = appViewModel.saveRepository.achievementProgress(definition, progress)
                AchievementRow(
                    title = definition.title,
                    description = definition.description,
                    reward = definition.rewardCredits,
                    progress = current,
                    target = definition.target,
                    unlocked = unlocked,
                )
            }

            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    StrobeBannerAd(adsRemoved = progress.adsRemoved)
                }
            }
        }
    }
}

@Composable
private fun RewardHubCard(
    credits: Int,
    streak: Int,
    canClaimDaily: Boolean,
    pendingOfflineMinutes: Int,
    rewardedReady: Boolean,
    onClaimDaily: () -> Unit,
    onClaimOffline: () -> Unit,
    onDoubleOffline: () -> Unit,
) {
    Card(shape = RoundedCornerShape(26.dp)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        "$credits credits",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        "Deterministic rewards • no random prizes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                for (day in 1..7) {
                    val active = day <= ((streak - 1).coerceAtLeast(0) % 7) + 1 && streak > 0
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (active) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "D$day",
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            Text(
                "Daily rewards follow a fixed seven-day cycle: 25, 35, 50, 65, 80, 100, then 150 credits. Missing a day simply restarts the streak; there is no randomness and no paid lottery mechanic.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Justify,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Button(
                    onClick = onClaimDaily,
                    enabled = canClaimDaily,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Redeem, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (canClaimDaily) "Claim daily" else "Daily claimed")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Offline focus reward",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            if (pendingOfflineMinutes > 0) "$pendingOfflineMinutes credits waiting" else "Return after a break to accumulate up to 180 credits.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = onClaimOffline,
                        enabled = pendingOfflineMinutes > 0,
                    ) { Text("Claim") }
                    OutlinedButton(
                        onClick = onDoubleOffline,
                        enabled = pendingOfflineMinutes > 0 && rewardedReady,
                    ) { Text("2x") }
                }
            }
        }
    }
}

@Composable
private fun AchievementRow(
    title: String,
    description: String,
    reward: Int,
    progress: Int,
    target: Int,
    unlocked: Boolean,
) {
    Card(shape = RoundedCornerShape(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (unlocked) Icons.Default.CheckCircle else Icons.Default.Lock,
                contentDescription = null,
                tint = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(30.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(7.dp))
                DeterminateProgress(progress / target.toFloat())
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text("+$reward", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                Text("$progress/$target", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DeterminateProgress(fraction: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(7.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}
