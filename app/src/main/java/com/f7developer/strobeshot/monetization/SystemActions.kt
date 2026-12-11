package com.f7developer.strobeshot.monetization

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.android.play.core.review.ReviewManagerFactory
import java.io.File

object SystemActions {

    fun shareApplication(context: Context) {
        val text = "StrobeShot turns fast action into one stabilized stroboscopic sequence photo. " +
            "Get it on Google Play: https://play.google.com/store/apps/details?id=" + context.packageName
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "StrobeShot: Motion Camera")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share StrobeShot"))
    }

    fun shareFile(context: Context, uri: Uri, mimeType: String, title: String = "Share creation") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun openPlayStore(context: Context) {
        val uri = Uri.parse("market://details?id=" + context.packageName)
        val intent = Intent(Intent.ACTION_VIEW, uri)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + context.packageName))
            )
        }
    }


    fun openAppSettings(context: Context) {
        val intent = Intent(
            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
        context.startActivity(intent)
    }

    fun openPrivacyPolicy(context: Context) {
        val url = "https://github.com/fareza777/strobeshot-motion-camera/blob/main/PRIVACY_POLICY.md"
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    fun requestInAppReview(activity: Activity) {
        runCatching {
            val manager = ReviewManagerFactory.create(activity)
            val request = manager.requestReviewFlow()
            request.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    manager.launchReviewFlow(activity, task.result)
                } else {
                    openPlayStore(activity)
                }
            }
        }.onFailure {
            openPlayStore(activity)
        }
    }
}
