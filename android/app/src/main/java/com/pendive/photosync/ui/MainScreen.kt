package com.pendive.photosync.ui

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pendive.photosync.AccessLevel
import com.pendive.photosync.MediaItem
import com.pendive.photosync.MediaLibrary
import com.pendive.photosync.Preset
import com.pendive.photosync.SyncViewModel
import com.pendive.photosync.formatBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Chooses between the consent notice, the privacy policy and the app itself. */
@Composable
fun AppScreen(model: SyncViewModel, onDecline: () -> Unit) {
    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    when {
        showPrivacy -> PrivacyScreen(
            canForget = model.consented && !model.syncing,
            onForget = {
                model.forgetEverything()
                showPrivacy = false
            },
            onClose = { showPrivacy = false }
        )
        !model.consented -> ConsentScreen(
            onAccept = model::accept,
            onDecline = onDecline,
            onReadPolicy = { showPrivacy = true }
        )
        else -> MainScreen(model, onPrivacy = { showPrivacy = true })
    }
}

@Composable
private fun MainScreen(model: SyncViewModel, onPrivacy: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    SideEffect { view.keepScreenOn = model.syncing }

    val askAccess = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { model.refresh() }
    val pickFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? -> if (uri != null) model.chooseDrive(uri) }

    // Notice a pendrive being plugged in or pulled out while the app is open.
    LaunchedEffect(model.syncing) {
        while (!model.syncing) {
            delay(2500)
            model.refreshDrive()
        }
    }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column {
            Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(Indigo))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Header(model.syncing, onPrivacy)
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    model.error?.let { Notice(it) }
                    when {
                        model.syncing -> SyncingCard(model)
                        model.result != null -> ResultCard(model)
                        else -> {
                            if (model.access != AccessLevel.FULL) {
                                AccessCard(
                                    partial = model.access == AccessLevel.PARTIAL,
                                    onAllow = { askAccess.launch(MediaLibrary.permissions) },
                                    onSettings = { openSettings(context) }
                                )
                            }
                            DatesCard(model)
                            DriveCard(model, onChoose = { pickFolder.launch(null) })
                        }
                    }
                }
            }
            BottomAction(
                model,
                onAllow = { askAccess.launch(MediaLibrary.permissions) },
                onChoose = { pickFolder.launch(null) }
            )
        }
    }
}

private fun openSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
    )
}

@Composable
private fun Header(syncing: Boolean, onPrivacy: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .background(HeaderBrush)
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "PhotoSync",
                Modifier.weight(1f),
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black
            )
            TextButton(onClick = onPrivacy) { Text("Privacy", color = Color.White) }
        }
        Text("Your memories, safe on a pendrive", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
        HeroIllustration(syncing, Modifier.fillMaxWidth().height(150.dp).padding(top = 8.dp))
    }
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Animated inside the card, so the card's shadow is not clipped.
        Column(Modifier.animateContentSize().padding(18.dp), content = content)
    }
}

@Composable
private fun Title(text: String) {
    Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun Muted(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier,
        fontSize = 13.sp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    )
}

@Composable
private fun Notice(text: String) {
    Text(
        text,
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(Coral.copy(alpha = 0.16f))
            .padding(14.dp)
    )
}

@Composable
private fun AccessCard(partial: Boolean, onAllow: () -> Unit, onSettings: () -> Unit) {
    Panel {
        Title(if (partial) "Only selected items" else "Allow photo access")
        Muted(
            if (partial) "You shared only some photos, so only those can be synced."
            else "PhotoSync needs access to copy your photos by date. You can share all of them or only some."
        )
        Row {
            TextButton(onClick = onAllow) { Text(if (partial) "Change selection" else "Allow") }
            TextButton(onClick = onSettings) { Text("Open settings") }
        }
    }
}

@Composable
private fun DatesCard(model: SyncViewModel) {
    val context = LocalContext.current
    Panel {
        Title("Which dates?")
        Row(
            Modifier.padding(vertical = 10.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val today = LocalDate.now()
            for (preset in Preset.entries) {
                Chip(preset.label, selected = preset.range(today) == model.from to model.to) {
                    model.choosePreset(preset)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            DateTile("FROM", model.from, Modifier.weight(1f)) {
                pickDate(context, model.from, model::chooseFrom)
            }
            Text("→", Modifier.padding(horizontal = 10.dp), fontSize = 22.sp, color = Violet)
            DateTile("TO", model.to, Modifier.weight(1f)) {
                pickDate(context, model.to, model::chooseTo)
            }
        }
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Include videos", Modifier.weight(1f))
            Switch(
                checked = model.includeVideos,
                onCheckedChange = model::chooseVideos,
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Violet)
            )
        }
        if (model.hasAccess) Matches(model.matches)
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val brush: Brush =
        if (selected) ActionBrush else SolidColor(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(brush)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) Color.White else MaterialTheme.colorScheme.primary
        )
    }
}

private val weekday = DateTimeFormatter.ofPattern("EEEE")
private val monthYear = DateTimeFormatter.ofPattern("MMM yyyy")

@Composable
private fun DateTile(label: String, date: LocalDate, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(date.dayOfMonth.toString(), fontSize = 34.sp, fontWeight = FontWeight.Black)
        Text(monthYear.format(date), fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Muted(weekday.format(date))
    }
}

private fun pickDate(context: Context, current: LocalDate, onPick: (LocalDate) -> Unit) {
    DatePickerDialog(
        context,
        { _, year, month, day -> onPick(LocalDate.of(year, month + 1, day)) },
        current.year,
        current.monthValue - 1,
        current.dayOfMonth
    ).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
}

private const val PREVIEW_LIMIT = 24

@Composable
private fun Matches(matches: List<MediaItem>?) {
    if (matches == null) {
        LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
        return
    }
    val count by animateIntAsState(matches.size, tween(500), label = "count")
    Row(Modifier.padding(top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
        Text("$count", fontSize = 28.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
        Muted(
            if (matches.isEmpty()) "  items in these dates"
            else "  items · ${formatBytes(matches.sumOf { it.sizeBytes })}",
            Modifier.padding(bottom = 5.dp)
        )
    }
    if (matches.isEmpty()) return
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(matches.take(PREVIEW_LIMIT), key = { it.uri.toString() }) {
            Thumbnail(it, Modifier.size(76.dp))
        }
        if (matches.size > PREVIEW_LIMIT) {
            item {
                Box(
                    Modifier.size(76.dp).clip(MaterialTheme.shapes.small).background(ActionBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Text("+${matches.size - PREVIEW_LIMIT}", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun Thumbnail(item: MediaItem, modifier: Modifier) {
    val context = LocalContext.current.applicationContext
    val bitmap by produceState(MediaLibrary.cachedThumbnail(item), item.uri) {
        value = withContext(Dispatchers.IO) { MediaLibrary.loadThumbnail(context, item) }
    }
    Box(
        modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        bitmap?.let {
            Image(it.asImageBitmap(), item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        if (item.isVideo) {
            Box(
                Modifier.size(26.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Text("▶", color = Color.White, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun DriveCard(model: SyncViewModel, onChoose: () -> Unit) {
    val drive = model.drive
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DriveGlyph(drive != null, Modifier.size(52.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Title(drive?.label ?: "No pendrive yet")
                Muted(
                    drive?.let { "Folder: ${it.folder}" }
                        ?: "Plug it in, then choose a folder on it."
                )
            }
            TextButton(onClick = onChoose) { Text(if (drive == null) "Choose" else "Change") }
        }
        val free = drive?.freeBytes
        val total = drive?.totalBytes
        if (free != null && total != null && total > 0) {
            val used = 1f - free.toFloat() / total
            LinearProgressIndicator(
                progress = { used },
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp).height(8.dp),
                color = Teal
            )
            Muted("${formatBytes(free)} free of ${formatBytes(total)}", Modifier.padding(top = 6.dp))
            val selected = model.matches?.sumOf { it.sizeBytes } ?: 0L
            if (selected > free) {
                Text(
                    "These dates may not fit on the drive.",
                    color = Coral,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SyncingCard(model: SyncViewModel) {
    val progress = model.progress
    val total = progress?.total ?: 0
    val done = progress?.done ?: 0
    val fraction by animateFloatAsState(
        if (total == 0) 0f else done.toFloat() / total,
        tween(400),
        label = "progress"
    )

    Panel {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                ProgressRing(fraction, Modifier.size(180.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${(fraction * 100).toInt()}%", fontSize = 40.sp, fontWeight = FontWeight.Black)
                    Muted("$done of $total")
                }
            }
            progress?.current?.let {
                Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Thumbnail(it, Modifier.size(52.dp))
                    Column(Modifier.padding(start = 12.dp).width(200.dp)) {
                        Text(it.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Muted(formatBytes(it.sizeBytes))
                    }
                }
            }
            Muted(
                "${progress?.copied ?: 0} copied · ${progress?.skipped ?: 0} already there",
                Modifier.padding(top = 14.dp)
            )
            Muted("Keep the app open and the drive plugged in.", Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun ResultCard(model: SyncViewModel) {
    val result = model.result ?: return
    Panel {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            ResultMark(result.success, Modifier.size(120.dp))
            Spacer(Modifier.height(12.dp))
            Title(result.title)
            Text(result.detail, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
            model.progress?.failures?.take(20)?.forEach {
                Text(it, color = Coral, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun BottomAction(model: SyncViewModel, onAllow: () -> Unit, onChoose: () -> Unit) {
    val count = model.matches?.size ?: 0
    val label: String
    var action: (() -> Unit)? = null
    when {
        model.syncing -> { label = "Stop"; action = model::stop }
        model.result != null -> { label = "Done"; action = model::dismissResult }
        !model.hasAccess -> { label = "Allow photo access"; action = onAllow }
        model.drive == null -> { label = "Choose pendrive folder"; action = onChoose }
        model.matches == null -> label = "Looking for photos…"
        count == 0 -> label = "Nothing in these dates"
        else -> { label = "Sync $count items to pendrive"; action = model::start }
    }
    val brush: Brush = when {
        model.syncing -> Brush.horizontalGradient(listOf(Coral, Color(0xFFFF8A5B)))
        action != null -> ActionBrush
        else -> SolidColor(Color.Gray.copy(alpha = 0.45f))
    }
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(16.dp)
            .height(58.dp)
            .clip(RoundedCornerShape(50))
            .background(brush)
            .clickable(enabled = action != null) { action?.invoke() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}
