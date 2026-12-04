package com.lazydevs.gravel.ui.store

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lazydevs.gravel.res.*
import com.lazydevs.gravel.apps.LockerAppKind
import com.lazydevs.gravel.store.StoreApp
import com.lazydevs.gravel.store.StoreCollection
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.SettingRow

// ---------- Store front: type toggle, search, shelves ----------

@Composable
fun StoreScreen(
    state: StoreState,
    onBack: () -> Unit,
    onKind: (LockerAppKind) -> Unit,
    onQuery: (String) -> Unit,
    onSource: (String) -> Unit,
    onRetry: () -> Unit,
    onOpenApp: (id: String) -> Unit,
    onOpenCollection: (title: String, url: String) -> Unit,
) {
    Scaffold(
        topBar = {
            GravelTopBar(stringResource(Res.string.store_title), onBack) {
                SourceMenu(state, onSource)
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                LockerAppKind.entries.forEachIndexed { i, k ->
                    SegmentedButton(
                        selected = state.kind == k,
                        onClick = { onKind(k) },
                        shape = SegmentedButtonDefaults.itemShape(i, LockerAppKind.entries.size),
                    ) { Text(stringResource(if (k == LockerAppKind.Watchface) Res.string.apps_watchfaces else Res.string.apps_watchapps)) }
                }
            }
            OutlinedTextField(
                value = state.query,
                onValueChange = onQuery,
                singleLine = true,
                shape = CircleShape,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) IconButton(onClick = { onQuery("") }) { Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.action_clear)) }
                },
                placeholder = {
                    Text(stringResource(if (state.kind == LockerAppKind.Watchface) Res.string.store_search_faces else Res.string.store_search_apps))
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            )
            val results = state.results
            when {
                results != null -> SearchResults(results, state.searching, onOpenApp)
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                state.error -> Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(Res.string.store_error), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = onRetry) { Text(stringResource(Res.string.action_retry)) }
                }
                else -> Shelves(state.collections, onOpenApp, onOpenCollection)
            }
        }
    }
}

@Composable
private fun SourceMenu(state: StoreState, onSource: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, contentDescription = stringResource(Res.string.store_source)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Text(stringResource(Res.string.store_source), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            state.sources.forEach { s ->
                DropdownMenuItem(
                    text = { Text(s.name) },
                    leadingIcon = { RadioButton(selected = s.id == state.source?.id, onClick = null) },
                    onClick = { open = false; onSource(s.id) },
                )
            }
        }
    }
}

@Composable
private fun Shelves(collections: List<StoreCollection>, onOpenApp: (String) -> Unit, onOpenCollection: (String, String) -> Unit) {
    if (collections.isEmpty()) { Hint(stringResource(Res.string.store_empty)); return }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        items(collections, key = { it.slug }) { c ->
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(c.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                c.moreUrl?.let { url -> TextButton(onClick = { onOpenCollection(c.name, url) }) { Text(stringResource(Res.string.action_see_all)) } }
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(c.apps, key = { it.id }) { app -> ShelfCard(app) { onOpenApp(app.id) } }
            }
        }
    }
}

@Composable
private fun ShelfCard(app: StoreApp, onClick: () -> Unit) {
    Column(Modifier.width(132.dp).clickable(onClick = onClick)) {
        Thumb(app, Modifier.size(132.dp))
        Spacer(Modifier.height(6.dp))
        Text(app.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Favorite, contentDescription = null, Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(4.dp))
            Text(app.hearts.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** List image (a watchface screenshot or app banner) with a soft placeholder; watchapps get rounded icon corners. */
@Composable
private fun Thumb(app: StoreApp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Box(modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
        if (app.listImageUrl != null) {
            AsyncImage(model = app.listImageUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Text(app.title.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SearchResults(results: List<StoreApp>, searching: Boolean, onOpenApp: (String) -> Unit) {
    if (searching && results.isEmpty()) { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }
    if (results.isEmpty()) { Hint(stringResource(Res.string.store_no_results)); return }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        items(results, key = { it.id }) { app -> AppRow(app) { onOpenApp(app.id) } }
    }
}

@Composable
fun AppRow(app: StoreApp, onClick: () -> Unit) {
    SettingRow(
        headline = app.title,
        supporting = listOf(app.author, app.hearts.toString() + " ♥").filter { it.isNotBlank() }.joinToString(" · "),
        leading = { Thumb(app, Modifier.size(56.dp)) },
        onClick = onClick,
    )
}

// ---------- One shelf in full ----------

@Composable
fun StoreCollectionScreen(title: String, state: CollectionState, onBack: () -> Unit, onLoadMore: () -> Unit, onOpenApp: (String) -> Unit) {
    Scaffold(topBar = { GravelTopBar(title, onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            itemsIndexed(state.apps, key = { _, a -> a.id }) { i, app ->
                if (i >= state.apps.size - 5 && state.hasMore && !state.loading) LaunchedEffect(i) { onLoadMore() }
                AppRow(app) { onOpenApp(app.id) }
            }
            if (state.loading) item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            if (state.error) item {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(Res.string.store_error), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = onLoadMore) { Text(stringResource(Res.string.action_retry)) }
                }
            }
        }
    }
}

// ---------- App detail ----------

@Composable
fun StoreAppScreen(state: StoreAppState, onBack: () -> Unit, onInstall: () -> Unit, onMessageShown: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); onMessageShown() } }
    val app = state.app
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { GravelTopBar(stringResource(Res.string.store_title), onBack) },
    ) { padding ->
        when {
            state.loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            app == null -> Hint(stringResource(Res.string.store_not_found), Modifier.padding(padding))
            else -> LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 32.dp)) {
                item {
                    val shots = app.screenshots.ifEmpty { listOfNotNull(app.listImageUrl) }
                    if (shots.isNotEmpty()) {
                        LazyRow(contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(shots) { url ->
                                AsyncImage(
                                    model = url, contentDescription = null, contentScale = ContentScale.Fit,
                                    modifier = Modifier.height(220.dp).aspectRatio(if (app.kind == LockerAppKind.Watchface) 1f else 0.86f)
                                        .clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                )
                            }
                        }
                    }
                }
                item {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Text(app.title, style = MaterialTheme.typography.headlineSmall)
                        Text(app.author, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(onClick = {}, label = { Text(app.hearts.toString()) }, leadingIcon = { Icon(Icons.Filled.Favorite, contentDescription = null, Modifier.size(16.dp)) })
                            if (app.category.isNotBlank()) AssistChip(onClick = {}, label = { Text(app.category) })
                        }
                        Spacer(Modifier.height(16.dp))
                        InstallButton(state, onInstall)
                        if (!state.compatible) {
                            Text(stringResource(Res.string.store_incompatible), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(app.description, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun InstallButton(state: StoreAppState, onInstall: () -> Unit) {
    val enabled = state.compatible && state.phase != InstallPhase.Installing && state.phase != InstallPhase.Installed
    Button(onClick = onInstall, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        when (state.phase) {
            InstallPhase.Installing -> {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(8.dp)); Text(stringResource(Res.string.store_installing))
            }
            InstallPhase.Installed -> { Icon(Icons.Filled.Check, contentDescription = null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(Res.string.store_installed)) }
            else -> { Icon(Icons.Outlined.Download, contentDescription = null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(Res.string.action_install)) }
        }
    }
}
