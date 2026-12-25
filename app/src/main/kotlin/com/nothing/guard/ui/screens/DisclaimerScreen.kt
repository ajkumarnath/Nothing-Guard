package com.nothing.guard.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothing.guard.R
import com.nothing.guard.ui.theme.ManropeRegular
import com.nothing.guard.ui.theme.ManropeSemiBold
import kotlinx.coroutines.delay

@Composable
fun DisclaimerScreen(onAcknowledge: () -> Unit) {
    BackHandler(enabled = true) { }

    val remainingSeconds by produceState(initialValue = 30) {
        for (remaining in 30 downTo 1) {
            value = remaining
            delay(1_000L)
        }
        value = 0
    }

    val disclaimerRed = Color(0xFFFF4545)
    val pureBlack = Color.Black
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val collapseDistancePx = with(density) { 156.dp.toPx() }
    val brandRevealDistancePx = with(density) { 48.dp.toPx() }
    val scrollProgress by remember {
        derivedStateOf { (scrollState.value / collapseDistancePx).coerceIn(0f, 1f) }
    }
    val brandHeaderProgress by remember {
        derivedStateOf { (scrollState.value / brandRevealDistancePx).coerceIn(0f, 1f) }
    }
    val headerLogoSize by androidx.compose.animation.core.animateDpAsState(
        targetValue = 44.dp * scrollProgress,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 180),
        label = "disclaimerHeaderLogoSize"
    )
    val headerLogoGap by androidx.compose.animation.core.animateDpAsState(
        targetValue = 14.dp * scrollProgress,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 180),
        label = "disclaimerHeaderLogoGap"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = pureBlack
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(pureBlack)
                .statusBarsPadding()
        ) {
            // The fixed header starts empty. The brand lockup enters only after the
            // thank-you heading has scrolled out, matching the Home screen collapse motion.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .background(pureBlack)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.alpha(brandHeaderProgress)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ng_logo_icon),
                        contentDescription = "Nothing Guard logo",
                        modifier = Modifier
                            .size(headerLogoSize)
                            .graphicsLayer { alpha = scrollProgress }
                    )
                    Spacer(modifier = Modifier.width(headerLogoGap))
                    Text(
                        text = "NOTHING GUARD",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ManropeSemiBold),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (20f - 1f * scrollProgress).sp,
                        maxLines = 1,
                        letterSpacing = (-0.35).sp
                    )
                }
            }

            // Only the main content scrolls. The header and acknowledgement controls
            // remain outside this viewport so neither can cover disclaimer text.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                Text(
                    text = "THANK YOU FOR INSTALLING",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = ManropeSemiBold, fontSize = 20.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFAAAAAA),
                    modifier = Modifier.fillMaxWidth().alpha(1f - brandHeaderProgress),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "NOTHING GUARD",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = ManropeSemiBold),
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFFF3048),
                    modifier = Modifier.fillMaxWidth().alpha(1f - brandHeaderProgress),
                    textAlign = TextAlign.Center
                )

                Image(
                    painter = painterResource(id = R.drawable.nothing_guard_launcher_icon),
                    contentDescription = "Nothing Guard Logo",
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 8.dp)
                        .size(148.dp)
                        .graphicsLayer {
                            val scale = 1f - (0.58f * scrollProgress)
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - scrollProgress
                        }
                )

                Text(
                    text = "INTELLIGENT ANTI-THEFT & DEVICE PROTECTION",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = ManropeSemiBold),
                    color = Color(0xFFAAAAAA),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF242424), RoundedCornerShape(18.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Disclaimer warning",
                            tint = disclaimerRed,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "DISCLAIMER",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = ManropeSemiBold, fontSize = 22.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = disclaimerRed,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = "Nothing Guard is designed to provide an additional layer of device security and protection. It is intended to complement, not replace, the security features and safeguards provided by Android and your device manufacturer.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = ManropeRegular, fontSize = 15.sp, lineHeight = 21.sp),
                        color = disclaimerRed
                    )
                    Text(
                        text = "Nothing Guard cannot guarantee the prevention of theft, unauthorised access or loss of your device. Remaining vigilant and taking appropriate precautions are the most effective ways to reduce the risk of device theft.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = ManropeRegular, fontSize = 15.sp, lineHeight = 21.sp),
                        color = disclaimerRed
                    )
                    Text(
                        text = "The availability, compatibility and performance of individual features depend on your device's hardware, software, Android version, manufacturer-specific restrictions and system permissions. Although Nothing Guard has been specifically designed with support for the Nothing Phone (4a) in mind, certain features may not be available or may function differently on other devices.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = ManropeRegular, fontSize = 15.sp, lineHeight = 21.sp),
                        color = disclaimerRed
                    )
                    Text(
                        text = "By selecting I Understand and proceeding to use Nothing Guard, you acknowledge these limitations and agree that the developer shall not be held liable for device theft, loss, unauthorised access or feature limitations arising from device compatibility or system restrictions.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = ManropeRegular, fontSize = 15.sp, lineHeight = 21.sp),
                        color = disclaimerRed
                    )
                    Text(
                        text = "For assistance, feedback or support, contact the Nothing Guard team using the contact details provided in the About section of the app.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = ManropeRegular, fontSize = 15.sp, lineHeight = 21.sp),
                        color = disclaimerRed
                    )
                    Text(
                        text = "BRAND INDEPENDENCE AND DESIGN INSPIRATION",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = ManropeSemiBold),
                        fontWeight = FontWeight.SemiBold,
                        color = disclaimerRed
                    )
                    Text(
                        text = "Nothing Guard is an independently developed application and is not affiliated with, endorsed by, sponsored by, or officially associated with Nothing Technology Limited, Google LLC, or the Android platform. It does not represent itself as an official product or service of these entities. Its visual presentation draws inspiration from the distinctive design language and user-interface experience of Nothing OS. This is an independent creative choice intended solely as a design reference and does not imply any official partnership, endorsement, or commercial relationship.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = ManropeRegular, fontSize = 15.sp, lineHeight = 21.sp),
                        color = disclaimerRed
                    )
                    Text(
                        text = "PERMISSIONS AND DEVICE ACCESS",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = ManropeSemiBold),
                        fontWeight = FontWeight.SemiBold,
                        color = disclaimerRed
                    )
                    Text(
                        text = "Depending on the features you choose to activate, Nothing Guard may request access to device and SIM information, SMS, contacts, location (including background location), camera, notifications and certain specialised Android settings or services, including Accessibility, Device Administrator, display-over-other-apps and battery-optimisation access. These permissions and access privileges support related functions such as SIM-change alerts, trusted-contact SMS commands, location assistance, Safe Zone monitoring, Intruder Selfie and protection notifications. Some features may be unavailable or operate with limitations if access is denied, revoked, restricted by Android, or limited by your device manufacturer. You can review or revoke permissions through Android settings.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = ManropeRegular, fontSize = 15.sp, lineHeight = 21.sp),
                        color = disclaimerRed
                    )
                    Text(
                        text = "PRIVACY AND DATA HANDLING",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = ManropeSemiBold),
                        fontWeight = FontWeight.SemiBold,
                        color = disclaimerRed
                    )
                    Text(
                        text = "Nothing Guard stores application settings and security configurations locally on your device. Information accessed by individual features is used to provide their associated functions. When Intruder Selfie is activated, captured photographs and videos are saved locally and may also be queued for upload to your personal Google Drive account if it is connected. Settings backups are encrypted before upload and are initiated by you. Location information may be accessed for location-related security functions and shared with configured trusted contacts through supported SMS responses when the relevant remote command is used. SMS and contact information support the application's associated alert and remote-control functions. Google Drive authentication and cloud transfers are handled through Google's services. Information stored in your Google Drive is also subject to Google's applicable terms and privacy policies.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = ManropeRegular, fontSize = 15.sp, lineHeight = 21.sp),
                        color = disclaimerRed
                    )
                }
            }

            // Keep acknowledgement guidance and action clear of gesture and three-button
            // navigation areas. Large text may wrap here without covering the button.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pureBlack)
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Please read the above-mentioned disclaimer carefully before confirming that you understand.",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = ManropeRegular, fontSize = 11.sp, lineHeight = 15.sp),
                    color = Color(0xFFAAAAAA),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (remainingSeconds > 0) "${remainingSeconds} SECONDS REMAINING" else "YOU MAY NOW CONTINUE",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = ManropeSemiBold),
                    color = Color(0xFFAAAAAA),
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onAcknowledge,
                    enabled = remainingSeconds == 0,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    colors = ButtonDefaults.buttonColors(
                        disabledContainerColor = Color(0xFF242424),
                        disabledContentColor = Color(0xFFAAAAAA)
                    )
                ) {
                    Text(
                        text = "I UNDERSTAND",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = ManropeSemiBold),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
