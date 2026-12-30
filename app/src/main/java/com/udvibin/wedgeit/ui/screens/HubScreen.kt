package com.udvibin.wedgeit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udvibin.wedgeit.WedgeItContainer
import com.udvibin.wedgeit.domain.CuratedFallbackMovies
import com.udvibin.wedgeit.domain.DeepLinkBuilder
import com.udvibin.wedgeit.domain.MovieParsers
import com.udvibin.wedgeit.domain.SparkRouter
import com.udvibin.wedgeit.domain.SparkType
import com.udvibin.wedgeit.domain.TaskBucket
import com.udvibin.wedgeit.domain.WedgeItUiState
import com.udvibin.wedgeit.ui.components.WedgeIcons
import com.udvibin.wedgeit.ui.theme.LocalTidalPalette
import com.udvibin.wedgeit.ui.theme.tabular
import com.udvibin.wedgeit.widget.WidgetUpdater
import kotlinx.coroutines.launch

private enum class HubSection(val label: String) {
    TASKS("Tasks"),
    SPARKS("Sparks"),
    BRIEF("Brief & Radar"),
    MOVIES("Movies")
}

@Composable
fun HubScreen(
    state: WedgeItUiState,
    container: WedgeItContainer
) {
    val palette = LocalTidalPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var section by remember { mutableStateOf(HubSection.TASKS) }
    var draftText by remember { mutableStateOf("") }
    var draftBucket by remember { mutableStateOf(TaskBucket.DAILY) }
    var copiedBanner by remember { mutableStateOf<String?>(null) }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                }.getOrDefault("")
                val parsed = MovieParsers.parseLetterboxdCsv(raw)
                if (parsed.isNotEmpty()) {
                    val cur = container.store.getCurrent()
                    val merged = (parsed + cur.customWatchlist).distinctBy { MovieParsers.normalizeTitle(it.title) }
                    container.store.saveCustomWatchlist(merged)
                    WidgetUpdater.updateAll(context)
                    copiedBanner = "Imported ${parsed.size} films from CSV"
                }
            }
        }
    }

    val mdExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val md = SparkRouter.exportToMarkdown(
                    sparks = state.sparks,
                    tasks = state.tasks,
                    watchlist = state.customWatchlist + state.cache.letterboxdWatchlist,
                    nowEpochMs = System.currentTimeMillis()
                )
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(md.toByteArray()) }
                    copiedBanner = "Exported Markdown"
                }
            }
        }
    }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HubSection.entries.forEach { s ->
                val sel = s == section
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (sel) palette.accent else palette.card,
                    border = BorderStroke(0.75.dp, if (sel) palette.accent else palette.border),
                    modifier = Modifier.clickable { section = s; copiedBanner = null }
                ) {
                    Text(
                        text = s.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sel) palette.onAccent else palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (copiedBanner != null) {
            Text(
                text = copiedBanner!!,
                style = MaterialTheme.typography.labelMedium,
                color = palette.surf,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp)
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (section) {
                HubSection.TASKS -> {
                    item {
                        HubQuickAddBar(
                            value = draftText,
                            placeholder = "Add task for One-Pager…",
                            onValueChange = { draftText = it },
                            onAdd = {
                                if (draftText.isNotBlank()) {
                                    val t = draftText
                                    draftText = ""
                                    scope.launch { container.routeQuickCapture(t, SparkType.TASK, draftBucket) }
                                }
                            },
                            extraContent = {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TaskBucket.entries.forEach { b ->
                                        val sel = b == draftBucket
                                        Box(
                                            modifier = Modifier
                                                .background(if (sel) palette.accent else palette.pillBg, RoundedCornerShape(999.dp))
                                                .clickable { draftBucket = b }
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(b.label, fontSize = 11.sp, color = if (sel) palette.onAccent else palette.textPrimary)
                                        }
                                    }
                                }
                            }
                        )
                    }
                    items(state.tasks, key = { it.id }) { task ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.card,
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { scope.launch { container.toggleTask(task.id) } }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .background(if (task.completed) palette.surf else palette.pillBg, RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (task.completed) {
                                        Icon(WedgeIcons.Check, null, tint = palette.onAccent, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                        color = if (task.completed) palette.textSecondary else palette.textPrimary
                                    )
                                    Text(
                                        text = task.bucket.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                        color = palette.textSecondary
                                    )
                                }
                                Icon(
                                    imageVector = WedgeIcons.Trash,
                                    contentDescription = "Delete",
                                    tint = palette.textSecondary,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { scope.launch { container.deleteTask(task.id) } }
                                )
                            }
                        }
                    }
                }

                HubSection.SPARKS -> {
                    item {
                        HubQuickAddBar(
                            value = draftText,
                            placeholder = "Drop a floating idea (7d auto-expiry)…",
                            onValueChange = { draftText = it },
                            onAdd = {
                                if (draftText.isNotBlank()) {
                                    val t = draftText
                                    draftText = ""
                                    scope.launch { container.routeQuickCapture(t, SparkType.IDEA, TaskBucket.DAILY) }
                                }
                            },
                            extraContent = {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ActionChip("Copy Markdown") {
                                        val md = SparkRouter.exportToMarkdown(
                                            state.sparks,
                                            state.tasks,
                                            state.customWatchlist + state.cache.letterboxdWatchlist,
                                            System.currentTimeMillis()
                                        )
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("WedgeIt Markdown", md))
                                        copiedBanner = "Copied Markdown — ready for Antigravity!"
                                    }
                                    ActionChip("Export .md") {
                                        mdExportLauncher.launch("wedgeit-sparks.md")
                                    }
                                }
                            }
                        )
                    }
                    items(state.sparks, key = { it.id }) { spark ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.card,
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(spark.text, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ActionChip(if (spark.pinned) "★ Pinned" else "Pin") {
                                        scope.launch { container.togglePinSpark(spark.id) }
                                    }
                                    ActionChip("→ Task") {
                                        scope.launch { container.promoteSparkToTask(spark.id) }
                                    }
                                    ActionChip("Delete") {
                                        scope.launch { container.deleteSpark(spark.id) }
                                    }
                                }
                            }
                        }
                    }
                }

                HubSection.BRIEF -> {
                    item {
                        Text("AI & Release Radar", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                    }
                    val drops = state.cache.radarDrops.filterNot { it.id in state.dismissedRadarIds }
                    if (drops.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.card,
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("All quiet", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                        Text("No major AI or Android drops right now.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                    }
                                    if (state.dismissedRadarIds.isNotEmpty()) {
                                        ActionChip("Restore") { scope.launch { container.resetRadarDismissed() } }
                                    }
                                }
                            }
                        }
                    } else {
                        items(drops, key = { it.id }) { drop ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.card,
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { openBrowser(context, drop.url) }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(drop.tag, style = MaterialTheme.typography.labelMedium, color = palette.accent)
                                        Text(drop.title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                        Text(drop.source, style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp), color = palette.textSecondary)
                                    }
                                    Icon(WedgeIcons.ArrowUpRight, null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("Daily Brief", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                    }
                    if (state.cache.briefItems.isEmpty()) {
                        item {
                            Text("Tap the top-right refresh button to pull Hacker News + Google News India.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                    } else {
                        items(state.cache.briefItems, key = { it.id }) { news ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.card,
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { openBrowser(context, news.url) }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${if (news.isAi) "AI · " else ""}${news.source}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                            color = if (news.isAi) palette.accent else palette.textSecondary
                                        )
                                        Text(news.title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                    }
                                    Icon(WedgeIcons.ArrowUpRight, null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                HubSection.MOVIES -> {
                    item {
                        HubQuickAddBar(
                            value = draftText,
                            placeholder = "Add movie to Watchlist…",
                            onValueChange = { draftText = it },
                            onAdd = {
                                if (draftText.isNotBlank()) {
                                    val t = draftText
                                    draftText = ""
                                    scope.launch { container.routeQuickCapture(t, SparkType.WATCH, TaskBucket.DAILY) }
                                }
                            },
                            extraContent = {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ActionChip("Open ${state.settings.ticketingApp.label}") {
                                        val launch = context.packageManager.getLaunchIntentForPackage(state.settings.ticketingApp.packageName)
                                        if (launch != null) {
                                            context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                        } else {
                                            openBrowser(context, DeepLinkBuilder.ticketingWebUrl(state.settings.ticketingApp, state.settings.manualCityName))
                                        }
                                    }
                                    ActionChip("Import Letterboxd CSV") {
                                        csvLauncher.launch(arrayOf("text/*", "application/octet-stream"))
                                    }
                                }
                            }
                        )
                    }
                    state.cache.tmdbStatusNote?.let { note ->
                        item {
                            Text(note, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                        }
                    }
                    val combined = (state.cache.theatreMovies + state.customWatchlist + state.cache.letterboxdWatchlist)
                        .distinctBy { it.title }
                        .ifEmpty { CuratedFallbackMovies }
                    items(combined, key = { it.id }) { m ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.card,
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val url = if (m.inTheatres) DeepLinkBuilder.ticketingWebUrl(state.settings.ticketingApp, state.settings.manualCityName)
                                        else DeepLinkBuilder.letterboxdFilmUrl(m)
                                        openBrowser(context, url)
                                    }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val badge = when {
                                        m.onWatchlist && m.inTheatres -> "★ WATCHLIST · IN THEATRES"
                                        m.inTheatres -> "IN THEATRES · ${m.language}"
                                        m.onWatchlist -> "WATCHLIST · ${m.language}"
                                        else -> "CURATED · ${m.language}"
                                    }
                                    Text(badge, style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp), color = palette.accent)
                                    Text(
                                        text = "${m.title}${if (m.year.isNotBlank()) " (${m.year})" else ""}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary
                                    )
                                    val sub = buildList {
                                        if (m.director.isNotBlank()) add(m.director)
                                        m.rating?.let { add("★ ${String.format("%.1f", it)}") }
                                    }.joinToString(" · ")
                                    if (sub.isNotBlank()) {
                                        Text(sub, style = MaterialTheme.typography.labelMedium.tabular(), color = palette.textSecondary)
                                    }
                                }
                                if (m.id.startsWith("watch_") || m.id.startsWith("lbcsv_")) {
                                    Icon(
                                        WedgeIcons.Trash,
                                        "Remove",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(18.dp).clickable { scope.launch { container.removeWatchlistItem(m.id) } }
                                    )
                                } else {
                                    Icon(WedgeIcons.ArrowUpRight, null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun HubQuickAddBar(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    onAdd: () -> Unit,
    extraContent: @Composable () -> Unit
) {
    val palette = LocalTidalPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = { Text(placeholder, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    )
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .background(palette.accent, RoundedCornerShape(12.dp))
                        .clickable(onClick = onAdd)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(WedgeIcons.Plus, "Add", tint = palette.onAccent, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            extraContent()
        }
    }
}

@Composable
fun ActionChip(label: String, onClick: () -> Unit) {
    val palette = LocalTidalPalette.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = palette.card,
        border = BorderStroke(0.75.dp, palette.border),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            color = palette.textPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

private fun openBrowser(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
