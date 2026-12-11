package com.f7developer.strobeshot.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.f7developer.strobeshot.BuildConfig
import com.f7developer.strobeshot.monetization.StrobeBannerAd
import com.f7developer.strobeshot.monetization.SystemActions
import com.f7developer.strobeshot.ui.components.ScreenHeader
import com.f7developer.strobeshot.ui.components.StrobeLogoMark
import com.f7developer.strobeshot.viewmodel.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AboutScreen(
    appViewModel: AppViewModel,
    onBack: () -> Unit,
) {
    val progress by appViewModel.progress.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ScreenHeader(
            title = "About",
            subtitle = "StrobeShot • F7 Developer",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(shape = RoundedCornerShape(28.dp)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                    ) {
                        StrobeLogoMark(diameter = 118.dp, rotationDegrees = 22f)
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            "STROBESHOT",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            "Stroboscopic Motion Camera",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "StrobeShot turns rapid action into a layered photographic sequence. It captures controlled bursts, extracts motion-only regions, aligns frames, and composites them into a single chronophotographic image with exportable stills, GIFs, and MP4 sequences.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Justify,
                        )
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(24.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        F7BrandImage()
                        Spacer(modifier = Modifier.width(15.dp))
                        Column {
                            Text(
                                "F7 Developer",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                "Version ${BuildConfig.VERSION_NAME} • build ${BuildConfig.VERSION_CODE}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                AboutTextCard(
                    title = "Privacy and local processing",
                    body = "Camera frames are analyzed in memory and composited on the device. StrobeShot does not operate a cloud backend, does not require an account, and does not upload captured photos. Optional advertising and purchase services are provided by Google Play components under their respective privacy terms. Saved composites remain in app storage unless you explicitly share or export them.",
                )
            }

            item {
                AboutTextCard(
                    title = "Open-source foundation",
                    body = "This application builds upon the MIT-licensed MotionShot project by Ahmad Hassan and contributors. StrobeShot substantially extends that foundation with the F7 product system, persistent data layer, library management, creative exports, onboarding, settings, rewards, achievements, monetization controls, accessibility improvements, and a distinct visual identity.",
                )
            }

            item {
                AboutTextCard(
                    title = "Design principles",
                    body = "The interface uses abstract optical shapes rather than faces or eyes. Motion is represented as physical energy: layered frames, aperture rings, luminous trails, and precise mechanical controls. The default light theme follows F7 Developer standards and dark mode remains available through Settings.",
                )
            }

            item {
                OutlinedButton(
                    onClick = { SystemActions.openPrivacyPolicy(context) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open privacy policy")
                }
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
private fun F7BrandImage() {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("brand/f7_splash_final_frame.png").use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    Box(
        modifier = Modifier
            .width(96.dp)
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        image?.let {
            Image(
                bitmap = it,
                contentDescription = "F7 Developer brand",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun AboutTextCard(title: String, body: String) {
    Card(shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Justify,
            )
        }
    }
}
