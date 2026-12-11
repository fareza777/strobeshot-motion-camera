package com.f7developer.strobeshot.viewmodel

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.viewModelScope
import com.f7developer.strobeshot.data.CreationRepository
import com.f7developer.strobeshot.data.PersistentSaveRepository
import com.f7developer.strobeshot.data.PreferencesRepository
import com.f7developer.strobeshot.data.SavedCreation
import com.f7developer.strobeshot.data.ThemeMode
import com.f7developer.strobeshot.export.GifSequenceEncoder
import com.f7developer.strobeshot.export.Mp4SequenceEncoder
import com.f7developer.strobeshot.monetization.AdsController
import com.f7developer.strobeshot.monetization.BillingManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Application-level progression, settings, library, monetization, and reward orchestration. */
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesRepository(application)
    val saveRepository = PersistentSaveRepository(application)
    val creationRepository = CreationRepository(application)
    val adsController = AdsController(application)
    val billingManager = BillingManager(application) { owned ->
        saveRepository.setAdsRemoved(owned)
    }

    val progress = saveRepository.state
    val creations = creationRepository.creations
    val billingState = billingManager.state
    val rewardedReady = adsController.rewardedReady

    private val _themeMode = MutableStateFlow(prefs.themeMode)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _onboardingComplete = MutableStateFlow(prefs.onboardingComplete)
    val onboardingComplete: StateFlow<Boolean> = _onboardingComplete.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(prefs.hapticsEnabled)
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    private val _tactileSoundEnabled = MutableStateFlow(prefs.tactileSoundEnabled)
    val tactileSoundEnabled: StateFlow<Boolean> = _tactileSoundEnabled.asStateFlow()

    private val _busyOperation = MutableStateFlow<String?>(null)
    val busyOperation: StateFlow<String?> = _busyOperation.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val processObserver = LifecycleEventObserver { _, event ->
        when (event) {
            Lifecycle.Event.ON_START -> saveRepository.recordAppOpen()
            Lifecycle.Event.ON_STOP -> saveRepository.recordAppClose()
            else -> Unit
        }
    }

    init {
        saveRepository.recordAppOpen()
        ProcessLifecycleOwner.get().lifecycle.addObserver(processObserver)
        viewModelScope.launch(Dispatchers.IO) {
            adsController.initialize()
        }
        billingManager.start()
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.themeMode = mode
        _themeMode.value = mode
    }

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.hapticsEnabled = enabled
        _hapticsEnabled.value = enabled
    }

    fun setTactileSoundEnabled(enabled: Boolean) {
        prefs.tactileSoundEnabled = enabled
        _tactileSoundEnabled.value = enabled
    }

    fun completeOnboarding() {
        prefs.onboardingComplete = true
        _onboardingComplete.value = true
    }

    fun resetOnboardingForPreview() {
        prefs.onboardingComplete = false
        _onboardingComplete.value = false
    }

    fun recordCapture(manualControlsUsed: Boolean) {
        val unlocked = saveRepository.recordCapture(manualControlsUsed)
        unlocked.forEach {
            emitMessage("Achievement unlocked: ${it.title} (+${it.rewardCredits} credits)")
            awardAchievementCredits(it.rewardCredits)
        }
    }

    fun recordShare() {
        val unlocked = saveRepository.recordShare()
        unlocked.forEach {
            emitMessage("Achievement unlocked: ${it.title} (+${it.rewardCredits} credits)")
            awardAchievementCredits(it.rewardCredits)
        }
    }

    private fun awardAchievementCredits(amount: Int) {
        saveRepository.addCredits(amount)
    }

    suspend fun saveComposite(bitmap: Bitmap, frameCount: Int): SavedCreation? = withContext(Dispatchers.IO) {
        _busyOperation.value = "Saving composite"
        try {
            val creation = creationRepository.saveComposite(bitmap, frameCount)
            recordExportInternal()
            emitMessage("Composite saved to your StrobeShot library.")
            creation
        } catch (error: Exception) {
            emitMessage(error.message ?: "Unable to save this composite.")
            null
        } finally {
            _busyOperation.value = null
        }
    }

    suspend fun exportGif(frames: List<Bitmap>, creationId: String?): File? = withContext(Dispatchers.IO) {
        _busyOperation.value = "Rendering GIF"
        try {
            val output = creationRepository.newExportFile("gif")
            GifSequenceEncoder.encode(frames, output)
            creationRepository.publishExport(output, "image/gif")
            creationId?.let { creationRepository.registerExport(it, output, "gif") }
            recordExportInternal()
            emitMessage("Animated GIF exported.")
            output
        } catch (error: Exception) {
            emitMessage(error.message ?: "GIF export failed on this device.")
            null
        } finally {
            _busyOperation.value = null
        }
    }

    suspend fun exportMp4(frames: List<Bitmap>, creationId: String?): File? = withContext(Dispatchers.IO) {
        _busyOperation.value = "Rendering MP4"
        try {
            val output = creationRepository.newExportFile("mp4")
            Mp4SequenceEncoder.encode(frames, output)
            creationRepository.publishExport(output, "video/mp4")
            creationId?.let { creationRepository.registerExport(it, output, "mp4") }
            recordExportInternal()
            emitMessage("MP4 flipbook exported.")
            output
        } catch (error: Exception) {
            emitMessage(error.message ?: "MP4 export is not supported by this device encoder.")
            null
        } finally {
            _busyOperation.value = null
        }
    }

    fun deleteCreation(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            creationRepository.deleteCreation(id)
            emitMessage("Creation deleted.")
        }
    }

    fun claimDailyReward() {
        val result = saveRepository.claimDailyReward()
        if (result.changed) {
            emitMessage("Daily reward claimed: +${result.creditsAwarded} credits.")
            result.newlyUnlocked.forEach {
                emitMessage("Achievement unlocked: ${it.title} (+${it.rewardCredits} credits)")
                saveRepository.addCredits(it.rewardCredits)
            }
        } else {
            emitMessage("Today's reward has already been claimed.")
        }
    }

    fun claimOfflineReward(multiplier: Int = 1) {
        val result = saveRepository.claimOfflineReward(multiplier)
        if (result.changed) {
            val label = if (multiplier > 1) "doubled offline reward" else "offline reward"
            emitMessage("Claimed $label: +${result.creditsAwarded} credits.")
            result.newlyUnlocked.forEach {
                emitMessage("Achievement unlocked: ${it.title} (+${it.rewardCredits} credits)")
                saveRepository.addCredits(it.rewardCredits)
            }
        } else {
            emitMessage("No offline reward is waiting yet.")
        }
    }

    fun claimDoubleOfflineWithRewardedAd(activity: Activity) {
        adsController.showRewardedForDouble(
            activity = activity,
            adsRemoved = progress.value.adsRemoved,
            onRewardEarned = { claimOfflineReward(2) },
            onUnavailable = { emitMessage("Rewarded ad is not ready yet.") },
        )
    }

    fun maybeShowInterstitial(activity: Activity) {
        adsController.maybeShowInterstitial(
            activity = activity,
            exportCount = progress.value.totalExports,
            adsRemoved = progress.value.adsRemoved,
        )
    }

    fun purchaseRemoveAds(activity: Activity) {
        billingManager.launchRemoveAdsPurchase(activity)
    }

    fun restorePurchases() {
        billingManager.restorePurchases()
        emitMessage("Checking Google Play purchases…")
    }

    private fun recordExportInternal() {
        val unlocked = saveRepository.recordExport()
        unlocked.forEach {
            emitMessage("Achievement unlocked: ${it.title} (+${it.rewardCredits} credits)")
            saveRepository.addCredits(it.rewardCredits)
        }
    }

    private fun emitMessage(message: String) {
        _messages.tryEmit(message)
    }

    override fun onCleared() {
        ProcessLifecycleOwner.get().lifecycle.removeObserver(processObserver)
        saveRepository.recordAppClose()
        billingManager.end()
        super.onCleared()
    }
}
