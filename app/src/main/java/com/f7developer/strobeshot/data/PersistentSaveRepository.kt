package com.f7developer.strobeshot.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.min

private const val SAVE_VERSION = 1
private const val DAY_MS = 86_400_000L
private const val OFFLINE_CAP_MINUTES = 180
private const val OFFLINE_MINIMUM_MINUTES = 10

data class AchievementDefinition(
    val id: String,
    val title: String,
    val description: String,
    val rewardCredits: Int,
    val target: Int,
)

object AchievementCatalog {
    val all = listOf(
        AchievementDefinition("first_capture", "First Light Trail", "Create your first stroboscopic sequence.", 40, 1),
        AchievementDefinition("capture_10", "Sequence Builder", "Create 10 stroboscopic sequences.", 120, 10),
        AchievementDefinition("manual_capture", "Pro Optics", "Create a sequence using manual shutter or ISO control.", 80, 1),
        AchievementDefinition("first_export", "Export Ready", "Save or export one finished creation.", 50, 1),
        AchievementDefinition("export_5", "Studio Pipeline", "Save or export five finished creations.", 150, 5),
        AchievementDefinition("first_share", "Signal Shared", "Share one creation with another app.", 50, 1),
        AchievementDefinition("streak_3", "Three Day Focus", "Claim daily rewards on three consecutive days.", 90, 3),
        AchievementDefinition("streak_7", "Seven Day Focus", "Complete a seven day daily reward streak.", 220, 7),
        AchievementDefinition("credits_500", "Photon Reserve", "Earn 500 lifetime creative credits.", 100, 500),
    )

    fun byId(id: String): AchievementDefinition? = all.firstOrNull { it.id == id }
}

data class ProgressState(
    val credits: Int = 0,
    val lifetimeCredits: Int = 0,
    val totalCaptures: Int = 0,
    val manualCaptures: Int = 0,
    val totalExports: Int = 0,
    val totalShares: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastDailyClaimEpochDay: Long = -1L,
    val pendingOfflineMinutes: Int = 0,
    val lastSeenAtMs: Long = System.currentTimeMillis(),
    val adsRemoved: Boolean = false,
    val unlockedAchievements: Set<String> = emptySet(),
)

data class ClaimResult(
    val changed: Boolean,
    val creditsAwarded: Int = 0,
    val streak: Int = 0,
    val newlyUnlocked: List<AchievementDefinition> = emptyList(),
)

/** Versioned JSON save store with atomic replacement so progression survives crashes and force closes. */
class PersistentSaveRepository(context: Context) {

    private val saveFile = File(context.filesDir, "strobeshot_save.json")
    private val tempFile = File(context.filesDir, "strobeshot_save.json.tmp")

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<ProgressState> = _state.asStateFlow()

    @Synchronized
    fun recordAppOpen() {
        val now = System.currentTimeMillis()
        val current = _state.value
        val elapsedMinutes = ((now - current.lastSeenAtMs) / 60_000L).toInt().coerceAtLeast(0)
        val additional = if (elapsedMinutes >= OFFLINE_MINIMUM_MINUTES) {
            min(elapsedMinutes, OFFLINE_CAP_MINUTES)
        } else 0
        mutate {
            it.copy(
                pendingOfflineMinutes = (it.pendingOfflineMinutes + additional).coerceAtMost(OFFLINE_CAP_MINUTES),
                lastSeenAtMs = now,
            )
        }
    }

    @Synchronized
    fun recordAppClose() {
        mutate { it.copy(lastSeenAtMs = System.currentTimeMillis()) }
    }

    @Synchronized
    fun recordCapture(manualControls: Boolean): List<AchievementDefinition> {
        var unlocked = emptyList<AchievementDefinition>()
        mutate { current ->
            val next = current.copy(
                totalCaptures = current.totalCaptures + 1,
                manualCaptures = current.manualCaptures + if (manualControls) 1 else 0,
            )
            unlocked = unlockEarned(next)
            next.copy(unlockedAchievements = next.unlockedAchievements + unlocked.map { it.id })
        }
        return unlocked
    }

    @Synchronized
    fun recordExport(): List<AchievementDefinition> {
        var unlocked = emptyList<AchievementDefinition>()
        mutate { current ->
            val next = current.copy(totalExports = current.totalExports + 1)
            unlocked = unlockEarned(next)
            next.copy(unlockedAchievements = next.unlockedAchievements + unlocked.map { it.id })
        }
        return unlocked
    }

    @Synchronized
    fun recordShare(): List<AchievementDefinition> {
        var unlocked = emptyList<AchievementDefinition>()
        mutate { current ->
            val next = current.copy(totalShares = current.totalShares + 1)
            unlocked = unlockEarned(next)
            next.copy(unlockedAchievements = next.unlockedAchievements + unlocked.map { it.id })
        }
        return unlocked
    }

    @Synchronized
    fun claimDailyReward(): ClaimResult {
        val today = System.currentTimeMillis() / DAY_MS
        val current = _state.value
        if (current.lastDailyClaimEpochDay == today) return ClaimResult(false)

        val nextStreak = if (current.lastDailyClaimEpochDay == today - 1L) current.currentStreak + 1 else 1
        val boundedStreakDay = ((nextStreak - 1) % 7) + 1
        val award = dailyRewardForDay(boundedStreakDay)
        var unlocked = emptyList<AchievementDefinition>()

        mutate { state ->
            var next = state.copy(
                credits = state.credits + award,
                lifetimeCredits = state.lifetimeCredits + award,
                currentStreak = nextStreak,
                bestStreak = maxOf(state.bestStreak, nextStreak),
                lastDailyClaimEpochDay = today,
            )
            unlocked = unlockEarned(next)
            next = next.copy(unlockedAchievements = next.unlockedAchievements + unlocked.map { it.id })
            next
        }
        return ClaimResult(true, award, nextStreak, unlocked)
    }

    @Synchronized
    fun claimOfflineReward(multiplier: Int = 1): ClaimResult {
        val minutes = _state.value.pendingOfflineMinutes
        if (minutes <= 0) return ClaimResult(false)
        val award = minutes * multiplier.coerceIn(1, 2)
        var unlocked = emptyList<AchievementDefinition>()
        mutate { state ->
            var next = state.copy(
                credits = state.credits + award,
                lifetimeCredits = state.lifetimeCredits + award,
                pendingOfflineMinutes = 0,
            )
            unlocked = unlockEarned(next)
            next = next.copy(unlockedAchievements = next.unlockedAchievements + unlocked.map { it.id })
            next
        }
        return ClaimResult(true, award, _state.value.currentStreak, unlocked)
    }


    @Synchronized
    fun addCredits(amount: Int) {
        if (amount <= 0) return
        mutate { state ->
            state.copy(
                credits = state.credits + amount,
                lifetimeCredits = state.lifetimeCredits + amount,
            )
        }
    }

    @Synchronized
    fun setAdsRemoved(removed: Boolean) {
        mutate { it.copy(adsRemoved = removed) }
    }

    fun canClaimDaily(nowMs: Long = System.currentTimeMillis()): Boolean {
        return _state.value.lastDailyClaimEpochDay != nowMs / DAY_MS
    }

    fun dailyRewardForDay(day: Int): Int = when (((day - 1) % 7) + 1) {
        1 -> 25
        2 -> 35
        3 -> 50
        4 -> 65
        5 -> 80
        6 -> 100
        else -> 150
    }

    fun achievementProgress(definition: AchievementDefinition, state: ProgressState = _state.value): Int {
        return when (definition.id) {
            "first_capture", "capture_10" -> state.totalCaptures
            "manual_capture" -> state.manualCaptures
            "first_export", "export_5" -> state.totalExports
            "first_share" -> state.totalShares
            "streak_3", "streak_7" -> state.bestStreak
            "credits_500" -> state.lifetimeCredits
            else -> 0
        }.coerceAtMost(definition.target)
    }

    private fun unlockEarned(state: ProgressState): List<AchievementDefinition> {
        return AchievementCatalog.all.filter { definition ->
            definition.id !in state.unlockedAchievements && achievementProgress(definition, state) >= definition.target
        }
    }

    @Synchronized
    private fun mutate(transform: (ProgressState) -> ProgressState) {
        val next = transform(_state.value)
        _state.value = next
        writeAtomic(next)
    }

    private fun loadState(): ProgressState {
        if (!saveFile.exists()) return ProgressState()
        return runCatching {
            val root = JSONObject(saveFile.readText())
            if (root.optInt("version", 0) > SAVE_VERSION) return ProgressState()
            val unlockedArray = root.optJSONArray("unlockedAchievements") ?: JSONArray()
            val unlocked = buildSet {
                for (i in 0 until unlockedArray.length()) add(unlockedArray.optString(i))
            }
            ProgressState(
                credits = root.optInt("credits", 0),
                lifetimeCredits = root.optInt("lifetimeCredits", 0),
                totalCaptures = root.optInt("totalCaptures", 0),
                manualCaptures = root.optInt("manualCaptures", 0),
                totalExports = root.optInt("totalExports", 0),
                totalShares = root.optInt("totalShares", 0),
                currentStreak = root.optInt("currentStreak", 0),
                bestStreak = root.optInt("bestStreak", 0),
                lastDailyClaimEpochDay = root.optLong("lastDailyClaimEpochDay", -1L),
                pendingOfflineMinutes = root.optInt("pendingOfflineMinutes", 0),
                lastSeenAtMs = root.optLong("lastSeenAtMs", System.currentTimeMillis()),
                adsRemoved = root.optBoolean("adsRemoved", false),
                unlockedAchievements = unlocked,
            )
        }.getOrElse { ProgressState() }
    }

    private fun writeAtomic(state: ProgressState) {
        val root = JSONObject()
            .put("version", SAVE_VERSION)
            .put("credits", state.credits)
            .put("lifetimeCredits", state.lifetimeCredits)
            .put("totalCaptures", state.totalCaptures)
            .put("manualCaptures", state.manualCaptures)
            .put("totalExports", state.totalExports)
            .put("totalShares", state.totalShares)
            .put("currentStreak", state.currentStreak)
            .put("bestStreak", state.bestStreak)
            .put("lastDailyClaimEpochDay", state.lastDailyClaimEpochDay)
            .put("pendingOfflineMinutes", state.pendingOfflineMinutes)
            .put("lastSeenAtMs", state.lastSeenAtMs)
            .put("adsRemoved", state.adsRemoved)
            .put("unlockedAchievements", JSONArray(state.unlockedAchievements.toList()))
        tempFile.writeText(root.toString())
        if (!tempFile.renameTo(saveFile)) {
            saveFile.writeText(root.toString())
            tempFile.delete()
        }
    }
}
