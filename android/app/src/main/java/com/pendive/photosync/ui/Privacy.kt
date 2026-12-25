package com.pendive.photosync.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val POLICY_URL =
    "https://github.com/Divynag210/pendive/blob/android-17/android/privacy/PRIVACY.md"

private fun openPolicyOnline(context: Context) {
    // Opens the browser; the app itself has no internet access.
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(POLICY_URL))) }
}

/** A screen with the dark status bar strip and scrolling content. */
@Composable
private fun Page(content: @Composable () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column {
            Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(Indigo))
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
}

/**
 * Shown before any permission is asked for. Only the agree button counts as
 * consent; going back or leaving does not.
 */
@Composable
fun ConsentScreen(onAccept: () -> Unit, onDecline: () -> Unit, onReadPolicy: () -> Unit) {
    Page {
        Text("Before you start", fontSize = 28.sp, fontWeight = FontWeight.Black)
        Text(
            "PhotoSync accesses your photos and videos, their file names and dates, and any " +
                "location saved inside them, to copy the ones from your chosen dates to a " +
                "pendrive or folder that you pick."
        )
        Heading("Your data stays with you")
        Text(
            "The app has no internet access. Nothing is collected, sent to the developer or " +
                "shared. No account, ads or tracking."
        )
        Heading("Good to know")
        Text(
            "Copies keep the location saved in your photos and are not encrypted, so keep the " +
                "drive safe. Your originals are never changed or deleted."
        )
        TextButton(onClick = onReadPolicy) { Text("Read the privacy policy") }
        Button(onClick = onAccept, modifier = Modifier.fillMaxWidth()) { Text("Agree and continue") }
        OutlinedButton(onClick = onDecline, modifier = Modifier.fillMaxWidth()) { Text("Not now") }
    }
}

/** The full policy, readable offline, with the control to erase saved choices. */
@Composable
fun PrivacyScreen(canForget: Boolean, onForget: () -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val policy = remember {
        context.assets.open("PRIVACY.md").bufferedReader().use { it.readText() }
    }
    BackHandler(onBack = onClose)

    Page {
        TextButton(onClick = onClose) { Text("← Back") }
        for (block in policy.split(Regex("\\r?\\n\\s*\\r?\\n"))) {
            val text = block.trim()
            when {
                text.startsWith("## ") -> Heading(text.removePrefix("## "))
                text.startsWith("# ") -> Text(text.removePrefix("# "), fontSize = 24.sp, fontWeight = FontWeight.Black)
                text.isNotEmpty() -> Text(plain(text))
            }
        }
        TextButton(onClick = { openPolicyOnline(context) }) { Text("View online") }
        if (canForget) {
            Button(onClick = onForget, modifier = Modifier.fillMaxWidth()) { Text("Forget my choices") }
            Text(
                "Removes the saved pendrive folder and your consent. Your photos and copies stay.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }
    }
}

/** Turns the policy's simple Markdown into readable text. */
private fun plain(block: String): String =
    block.lines()
        .joinToString("\n") { it.trim() }
        // Join wrapped lines, but keep each bullet on its own line.
        .replace(Regex("\n(?!- )"), " ")
        .replace("**", "")
        .replace("- ", "• ")
