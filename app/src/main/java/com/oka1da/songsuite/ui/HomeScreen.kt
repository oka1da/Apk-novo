package com.oka1da.songsuite.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oka1da.songsuite.data.Library
import com.oka1da.songsuite.data.Playlist
import com.oka1da.songsuite.data.Song
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import java.text.Normalizer

private val ACCENTS = Regex("\\p{Mn}+")
private val CARD_MODIFIER = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
private val ALL_SONGS_KEY_COLOR = Color(0xFFF97316)

internal fun searchable(text: String) =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(ACCENTS, "").lowercase()

internal fun songCount(count: Int) = if (count == 1) "1 música" else "$count músicas"

internal fun groupLabel(pill: String, song: Song) = when (pill) {
    "Estilo" -> song.style.ifBlank { "Outros" }
    "Afinação" -> tuningLabel(song.tuning)
    "Tom" -> song.key.ifBlank { "Sem tom" }
    else -> song.artist.ifBlank { "Sem artista" }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    library: Library,
    loading: Boolean,
    onOpenSong: (Song) -> Unit,
    onEditSong: (Song) -> Unit = {},
    onDeleteSong: (Song) -> Unit = {},
    onToggleFavorite: (Song) -> Unit = {},
    onToggleQueueSong: (Song) -> Unit = {},
    onAddSongToPlaylist: (Song, Playlist) -> Unit = { _, _ -> },
    onCreatePlaylistWithSong: (Song) -> Unit = {},
    onOpenPlaylist: (Playlist) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onEditPlaylist: (Playlist) -> Unit = {},
    onDeletePlaylist: (Playlist) -> Unit = {},
    onEnqueuePlaylist: (Playlist) -> Unit = {},
    onDuplicatePlaylist: (Playlist) -> Unit = {},
    onNewPlaylist: () -> Unit,
    onExport: () -> Unit = {},
    searching: Boolean,
    onSearchingChange: (Boolean) -> Unit,
    onOpenMenu: () -> Unit,
    onCreateTab: (String) -> Unit,
    onRenameTab: (String, String) -> Unit,
    onDeleteTab: (String) -> Unit,
    onAddToTab: (String) -> Unit,
    focusTabId: String?,
    onTabFocused: () -> Unit,
    homeRequest: Int, accountName: String, accountPhoto: String?, onOpenAccount: () -> Unit,
    onSearchHistory: (List<String>) -> Unit,
    onSortChange: (String, String) -> Unit,
    drawerOpen: Boolean = false,
) {
    val savedPills = library.settings.normalized().pillOrder
    val songsInSetlists = remember(library.playlists) { library.playlists.flatMap { it.songIds }.toSet() }
    val looseSongs = remember(library.songs, songsInSetlists) { library.songs.filter { it.id !in songsInSetlists } }
    val pillNames = buildList {
        add("Todas")
        add("Setlists")
        if (looseSongs.isNotEmpty()) add("Sem setlist")
        addAll(savedPills.filter { it != "Todas" && it != "Setlists" && it != "Sem setlist" })
    }
    var lastHomeRequest by rememberSaveable { mutableStateOf(homeRequest) }
    // "" = criando uma pílula; um id = renomeando
    var naming by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    var contextSongId by remember { mutableStateOf<String?>(null) }
    var contextPlaylistId by remember { mutableStateOf<String?>(null) }
    var pickingPlaylistSongId by remember { mutableStateOf<String?>(null) }
    var deletingSong by remember { mutableStateOf<Song?>(null) }
    var deletingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val openSongMenu: (Song) -> Unit = { song ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        contextSongId = song.id
    }
    val openPlaylistMenu: (Playlist) -> Unit = { playlist ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        contextPlaylistId = playlist.id
    }
    val tabs = library.customTabs
    var query by rememberSaveable { mutableStateOf("") }
    // Cada aba guarda a própria pesquisa
    var tabQueries by rememberSaveable { mutableStateOf(mapOf<String, String>()) }
    var selectedGroupPill by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedGroupName by rememberSaveable { mutableStateOf<String?>(null) }
    val pager = rememberPagerState { 1 + pillNames.size + library.customTabs.size }
    val pills = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val sorted = remember(library.songs) { sortedSongs(library.songs, "az") }
    var collapsedTabs by remember { mutableStateOf(mapOf<String, Boolean>()) }
    var pageReset by rememberSaveable { mutableIntStateOf(0) }

    val recentSearches = remember(library.settings.recentSearches) { RecentSearches(library.settings.recentSearches, onSearchHistory) }
    val focus = LocalFocusManager.current
    val searchFocus = remember { FocusRequester() }
    val overview = pager.targetPage == 0
    val pagePosition = (pager.currentPage + pager.currentPageOffsetFraction).coerceAtLeast(0f)
    val tabProgress = pagePosition.coerceIn(0f, 1f)
    val overviewAlpha = (1f - tabProgress / 0.65f).coerceIn(0f, 1f)
    val searchAlpha = ((tabProgress - 0.60f) / 0.40f).coerceIn(0f, 1f)
    val tab = pager.targetPage - 1
    val tabKey = pillNames.getOrNull(tab) ?: "custom:${tabs.getOrNull(tab - pillNames.size)?.id}"
    val tabQuery = tabQueries[tabKey].orEmpty()
    val activePill = pillNames.getOrNull(tab) ?: tabs.getOrNull(tab - pillNames.size)?.name.orEmpty()
    val sortMode = library.settings.pillSorts[tabKey] ?: "az"
    val sortAtTop = !overview && collapsedTabs[tabKey] == true

    fun pillOverflowOptions(pill: String, customTabId: String? = null, inGroup: Boolean = false): List<Pair<String, () -> Unit>> =
        buildList {
            if (tabQueries[tabKey]?.isNotEmpty() == true) {
                add("Limpar pesquisa" to { tabQueries = tabQueries - tabKey; focus.clearFocus() })
            }
            when {
                customTabId != null -> {
                    add("Editar conteúdo" to { onAddToTab(customTabId) })
                    add("Renomear pílula" to { naming = customTabId })
                    add("Excluir pílula" to { deleting = customTabId })
                }
                pill == "Todas" -> {
                    add("Exportar backup" to onExport)
                    add("Backup na nuvem" to onOpenAccount)
                    add("Ir para Início" to { scope.launch { pager.animateScrollToPage(0) } })
                }
                pill == "Setlists" || pill == "Favoritas" -> {
                    add("Exportar backup" to onExport)
                    add("Ir para Início" to { scope.launch { pager.animateScrollToPage(0) } })
                }
                inGroup -> {
                    add("Voltar aos grupos" to { selectedGroupPill = null; selectedGroupName = null })
                    add("Ir para Início" to { scope.launch { pager.animateScrollToPage(0) } })
                }
                else -> {
                    add("Exportar backup" to onExport)
                    add("Ir para Início" to { scope.launch { pager.animateScrollToPage(0) } })
                }
            }
        }

    var pillSearchFocused by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    var imeWasVisible by remember { mutableStateOf(false) }
    LaunchedEffect(imeVisible) {
        if (imeWasVisible && !imeVisible && pillSearchFocused) {
            pillSearchFocused = false
            focus.clearFocus()
        }
        imeWasVisible = imeVisible
    }

    fun closeSearch() {
        recentSearches.add(query)
        query = ""
        onSearchingChange(false)
    }
    BackHandler(enabled = (searching || pillSearchFocused || selectedGroupName != null || tabQuery.isNotEmpty() || pager.currentPage != 0) && !drawerOpen) {
        when {
            searching -> closeSearch()
            pillSearchFocused -> {
                pillSearchFocused = false
                focus.clearFocus()
            }
            selectedGroupName != null -> { selectedGroupName = null; selectedGroupPill = null }
            tabQuery.isNotEmpty() -> {
                tabQueries = tabQueries - tabKey
                focus.clearFocus()
            }
            pager.currentPage != 0 -> scope.launch { pager.animateScrollToPage(0) }
        }
    }
    LaunchedEffect(homeRequest) {
        if (lastHomeRequest != homeRequest) {
            selectedGroupName = null
            selectedGroupPill = null
            tabQueries = emptyMap()
            collapsedTabs = emptyMap()
            pageReset++
            query = ""
            onSearchingChange(false)
            pager.scrollToPage(0)
            pills.scrollToItem(0)
            lastHomeRequest = homeRequest
        }
    }
    LaunchedEffect(pager.targetPage) {
        focus.clearFocus()
        if (selectedGroupPill != pillNames.getOrNull(pager.targetPage - 1)) {
            selectedGroupName = null
            selectedGroupPill = null
        }
        if (pager.targetPage > 0) pills.animateScrollToItem((pager.targetPage - 2).coerceAtLeast(0))
    }
    LaunchedEffect(focusTabId, tabs) {
        val index = tabs.indexOfFirst { it.id == focusTabId }
        if (index >= 0) {
            onTabFocused()
            pager.scrollToPage(1 + pillNames.size + index)
        }
    }
    Scaffold(
        topBar = {
            if (searching) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().height(64.dp).padding(start = 4.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = ::closeSearch) { Icon(AppIcons.Back, contentDescription = "Fechar busca") }
                    PillSearch(
                        query,
                        { query = it },
                        Modifier.weight(1f),
                        searchFocus,
                        onSearch = { recentSearches.add(query) },
                    )
                    // Dentro do topBar porque o campo precisa existir antes do foco.
                    // O teclado só abre numa busca nova, não ao voltar de uma música.
                    LaunchedEffect(Unit) { if (query.isEmpty()) searchFocus.requestFocus() }
                }
            } else {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onOpenMenu) { Icon(AppIcons.Menu, contentDescription = "Abrir menu") }
                    },
                    title = {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            if (overviewAlpha > 0f) {
                                Text(
                                    "SongSuite",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.graphicsLayer { alpha = overviewAlpha },
                                )
                            }
                            if (searchAlpha > 0f) {
                                PillSearch(
                                    tabQuery,
                                    { tabQueries = if (it.isEmpty()) tabQueries - tabKey else tabQueries + (tabKey to it) },
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(end = 12.dp)
                                        .graphicsLayer { alpha = searchAlpha }
                                        .onFocusChanged { pillSearchFocused = it.isFocused },
                                    onClear = { pillSearchFocused = false },
                                )
                            }
                        }
                    },
                    actions = {
                        if (overviewAlpha > 0f) {
                            Row(
                                Modifier.graphicsLayer { alpha = overviewAlpha },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { onSearchingChange(true) },
                                    enabled = overviewAlpha > 0.1f,
                                ) { Icon(AppIcons.Search, "Pesquisar") }
                                IconButton(
                                    onClick = onOpenAccount,
                                    enabled = overviewAlpha > 0.1f,
                                    modifier = Modifier.semantics {
                                        contentDescription = if (accountName == "Convidado") "Abrir perfil local" else "Abrir conta Google"
                                    },
                                ) {
                                    AccountAvatar(accountName, accountPhoto)
                                }
                            }
                        }
                        AnimatedVisibility(visible = sortAtTop && !pillSearchFocused,
                            enter = expandHorizontally(tween(450, easing = FastOutSlowInEasing)) + fadeIn(tween(450, easing = FastOutSlowInEasing)),
                            exit = shrinkHorizontally(tween(350, easing = FastOutSlowInEasing)) + fadeOut(tween(300))) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PillSortMenu(activePill, sortMode) { onSortChange(tabKey, it) }
                                val activeCustomId = tabs.getOrNull(tab - pillNames.size)?.id
                                val inGroup = selectedGroupPill == activePill && selectedGroupName != null
                                PillOverflowMenu(activePill, pillOverflowOptions(activePill, activeCustomId, inGroup))
                            }
                        }
                    },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            if (loading) {
                Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            } else {
                Box(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize()) {
                        val pillColors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                        )
                        LazyRow(
                            state = pills,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(pillNames + tabs.map { it.name }) { index, label ->
                                val chipLabel = if (label == "Sem setlist") "Sem setlist (${looseSongs.size})" else label
                                FilterChip(
                                    selected = pager.targetPage == index + 1,
                                    onClick = { scope.launch { pager.animateScrollToPage(index + 1) } },
                                    label = { Text(chipLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium) },
                                    shape = CircleShape,
                                    border = null,
                                    colors = pillColors,
                                )
                            }
                            if (tabs.size < Library.MAX_TABS) {
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = { naming = "" },
                                        label = { Icon(AppIcons.Plus, contentDescription = "Nova pílula", Modifier.size(18.dp)) },
                                        shape = CircleShape,
                                        border = null,
                                        colors = pillColors,
                                    )
                                }
                            }
                        }
                        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { outerPage ->
                            if (outerPage == 0) {
                                StartOverview(
                                    library,
                                    onOpenSong,
                                    onOpenPlaylist,
                                    onPlayPlaylist,
                                    onNewPlaylist,
                                    onLongPressSong = openSongMenu,
                                    onLongPressPlaylist = openPlaylistMenu,
                                )
                            } else {
                            val page = outerPage - 1
                            val pageKey = pillNames.getOrNull(page) ?: "custom:${tabs.getOrNull(page - pillNames.size)?.id}"
                            val rawPageQuery = tabQueries[pageKey].orEmpty()
                            val term = searchable(rawPageQuery.trim())
                            fun matches(song: Song) = matchesQuery(term, song.title, song.artist)
                            val pagePill = pillNames.getOrNull(page) ?: tabs.getOrNull(page - pillNames.size)?.name.orEmpty()
                            val pageSort = library.settings.pillSorts[pageKey] ?: "az"
                            val sortAction: @Composable () -> Unit = {
                                PillSortMenu(pagePill, pageSort) { onSortChange(pageKey, it) }
                            }
                            val pageCustomId = tabs.getOrNull(page - pillNames.size)?.id
                            val moreAction: @Composable () -> Unit = {
                                PillOverflowMenu(pagePill, pillOverflowOptions(pagePill, pageCustomId))
                            }
                            val contentKey = "$pageReset:$pageKey:${selectedGroupName.takeIf { selectedGroupPill == pagePill }}"
                            val collapsePx = with(LocalDensity.current) { 56.dp.toPx() }
                            Page(contentKey = contentKey, collapsePx = collapsePx, searchQuery = rawPageQuery, onScrollChanged = { scrolled ->
                                if (collapsedTabs[pageKey] != scrolled) collapsedTabs = collapsedTabs + (pageKey to scrolled)
                            }) { listState ->
                                val headerFade: () -> Float = {
                                    if (listState.firstVisibleItemIndex > 0) 0f
                                    else (1f - listState.firstVisibleItemScrollOffset / collapsePx).coerceIn(0f, 1f)
                                }
                                val playlists =
                                    if (pillNames.getOrNull(page) == "Setlists") {
                                        library.playlists.filter { matchesQuery(term, it.name) }
                                    } else {
                                        library.playlists
                                    }
                                val noMatch = "Nada encontrado."
                                when (pillNames.getOrNull(page)) {
                                    "Todas" -> {
                                        val songs = sortedSongs(library.songs.filter(::matches), pageSort, library.recents)
                                        header("Todas as músicas", songs.size, sort = sortAction, more = moreAction, fade = headerFade)
                                        songRows(
                                            songs,
                                            if (term.isEmpty()) "Nenhuma música ainda." else noMatch,
                                            onOpenSong,
                                            openSongMenu,
                                            keyColor = ALL_SONGS_KEY_COLOR,
                                            highlightQuery = rawPageQuery,
                                        )
                                    }
                                    "Setlists" -> {
                                        val orderedPlaylists = sortedPlaylists(playlists, pageSort)
                                        header("Meus setlists", playlists.size, sort = sortAction, more = moreAction, fade = headerFade)
                                        if (playlists.isEmpty()) empty(if (term.isEmpty()) "Nenhum setlist ainda." else noMatch)
                                        items(orderedPlaylists, key = { "pl:${it.id}" }) { playlist ->
                                            PlaylistRow(
                                                playlist,
                                                library.songsOf(playlist),
                                                onOpen = { onOpenPlaylist(playlist) },
                                                onPlay = { onPlayPlaylist(playlist) },
                                                onLongPress = { openPlaylistMenu(playlist) },
                                                highlightQuery = rawPageQuery,
                                            )
                                        }
                                    }
                                    "Sem setlist" -> {
                                        val filteredLoose = sortedSongs(looseSongs.filter(::matches), pageSort, library.recents)
                                        header("Sem setlist", filteredLoose.size, sort = sortAction, more = moreAction, fade = headerFade)
                                        if (filteredLoose.isEmpty()) empty(if (term.isEmpty()) "Todas as músicas estão em setlists." else noMatch)
                                        items(filteredLoose, key = { "loose:${it.id}" }) { song ->
                                            SongRow(
                                                song,
                                                showArt = true,
                                                onLongPress = { openSongMenu(song) },
                                                keyColor = ALL_SONGS_KEY_COLOR,
                                                highlightQuery = rawPageQuery,
                                            ) { onOpenSong(song) }
                                        }
                                    }
                                    "Favoritas" -> {
                                        val favorites = sortedSongs(library.songsByIds(library.favorites).filter(::matches), pageSort, library.recents)
                                        header("Favoritas", favorites.size, sort = sortAction, more = moreAction, fade = headerFade)
                                        songRows(
                                            favorites,
                                            if (term.isEmpty()) "Toque em ☆ numa cifra para favoritar." else noMatch,
                                            onOpenSong,
                                            openSongMenu,
                                            highlightQuery = rawPageQuery,
                                        )
                                    }
                                    "Estilo", "Afinação", "Tom", "Artista" -> groups(
                                        pillNames[page], sorted, term, pageSort, sortAction, moreAction,
                                        groupMoreAction = {
                                            PillOverflowMenu(pillNames[page], pillOverflowOptions(pillNames[page], inGroup = true))
                                        },
                                        fade = headerFade,
                                        selectedGroupName.takeIf { selectedGroupPill == pillNames[page] },
                                        onSelect = { name -> selectedGroupPill = pillNames[page]; selectedGroupName = name },
                                        onBack = { selectedGroupPill = null; selectedGroupName = null },
                                        onOpen = onOpenSong,
                                        onLongPress = openSongMenu,
                                        highlightQuery = rawPageQuery,
                                    )
                                    else -> {
                                        val pill = tabs.getOrNull(page - pillNames.size) ?: return@Page
                                        val songs = sortedSongs(library.songsByIds(pill.songIds), pageSort, library.recents)
                                        val lists = sortedPlaylists(library.playlists.filter { it.id in pill.playlistIds }, pageSort)
                                        header(pill.name, songs.size + lists.size, sort = sortAction, more = moreAction, fade = headerFade)
                                        val foundLists = lists.filter { matchesQuery(term, it.name) }
                                        val foundSongs = songs.filter(::matches)
                                        if (foundLists.isEmpty() && foundSongs.isEmpty()) {
                                            empty(if (term.isEmpty()) "Pílula vazia. Use o menu (⋮) para adicionar." else noMatch)
                                        }
                                        items(foundLists, key = { "pl:${it.id}" }) { playlist ->
                                            PlaylistCard(
                                                playlist,
                                                library.songsOf(playlist),
                                                onOpen = { onOpenPlaylist(playlist) },
                                                onPlay = { onPlayPlaylist(playlist) },
                                                onLongPress = { openPlaylistMenu(playlist) },
                                                highlightQuery = rawPageQuery,
                                            )
                                        }
                                        items(foundSongs, key = { "song:${it.id}" }) { song ->
                                            SongCard(
                                                song,
                                                onClick = { onOpenSong(song) },
                                                onLongPress = { openSongMenu(song) },
                                                highlightQuery = rawPageQuery,
                                            )
                                        }
                                    }
                                }
                            }
                            }
                        }
                    }
                    if (searching) {
                        Surface(Modifier.fillMaxSize().imePadding(), color = MaterialTheme.colorScheme.background) {
                            val term = searchable(query.trim())
                            Page {
                                if (term.isEmpty()) {
                                    if (recentSearches.terms.isNotEmpty()) {
                                        item { RecentHeader(recentSearches::clear) }
                                        items(recentSearches.terms) { recent ->
                                            RecentRow(recent, onPick = { query = recent }, onRemove = { recentSearches.remove(recent) })
                                        }
                                    }
                                } else {
                                    val songs = sorted.filter { matchesQuery(term, it.title, it.artist) }
                                    val playlists = library.playlists
                                        .filter { matchesQuery(term, it.name) }
                                        .sortedBy { searchable(it.name) }
                                    if (songs.isEmpty() && playlists.isEmpty()) empty("Nenhuma música encontrada no repertório.")
                                    if (songs.isNotEmpty()) {
                                        header("Músicas", songs.size)
                                        songRows(songs, "", {
                                            recentSearches.add(query)
                                            onOpenSong(it)
                                        }, openSongMenu, highlightQuery = query)
                                    }
                                    if (playlists.isNotEmpty()) {
                                        header("Setlists", playlists.size)
                                        items(playlists) { playlist ->
                                            PlaylistCard(
                                                playlist,
                                                library.songsOf(playlist),
                                                onOpen = {
                                                    recentSearches.add(query)
                                                    onOpenPlaylist(playlist)
                                                },
                                                onPlay = { onPlayPlaylist(playlist) },
                                                onLongPress = { openPlaylistMenu(playlist) },
                                                highlightQuery = query,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    naming?.let { id ->
        NameDialog(
            title = if (id.isEmpty()) "Nova pílula" else "Renomear pílula",
            initial = tabs.firstOrNull { it.id == id }?.name.orEmpty(),
            onConfirm = {
                naming = null
                if (id.isEmpty()) onCreateTab(it) else onRenameTab(id, it)
            },
            onDismiss = { naming = null },
        )
    }
    deleting?.let { id ->
        ConfirmDialog(
            "Excluir pílula",
            "As músicas e os setlists continuam na biblioteca.",
            "Excluir",
            onConfirm = {
                deleting = null
                // As pesquisas são guardadas por posição, que muda ao excluir
                tabQueries = tabQueries.filterKeys { it in pillNames }
                scope.launch {
                    pager.scrollToPage(0)
                    onDeleteTab(id)
                }
            },
            onDismiss = { deleting = null },
        )
    }

    library.song(contextSongId)?.let { song ->
        val isFav = song.id in library.favorites
        val inQueue = song.id in library.quickQueue
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { contextSongId = null },
            sheetState = sheetState,
            dragHandle = null,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            contentWindowInsets = { WindowInsets(0) },
            properties = ModalBottomSheetProperties(shouldDismissOnBackPress = true),
        ) {
            BackHandler { contextSongId = null }
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = 16.dp),
            ) {
                ListItem(
                    leadingContent = { RoundedArt(song.coverUrl.ifBlank { song.artistImageUrl }) },
                    headlineContent = { Text(song.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = {
                        Text(
                            listOf(song.artist, song.duration, song.key).filter { it.isNotBlank() }.joinToString(" · "),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailingContent = {
                        IconButton(onClick = { contextSongId = null }) {
                            Icon(AppIcons.Close, contentDescription = "Fechar")
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                SheetActionRow(AppIcons.Note, "Abrir cifra") {
                    contextSongId = null
                    onOpenSong(song)
                }
                SheetActionRow(AppIcons.Plus, if (inQueue) "Remover da fila rápida" else "Adicionar à fila rápida") {
                    contextSongId = null
                    onToggleQueueSong(song)
                }
                SheetActionRow(AppIcons.Star, if (isFav) "Remover dos favoritos" else "Favoritar") {
                    contextSongId = null
                    onToggleFavorite(song)
                }
                SheetActionRow(
                    AppIcons.NewPlaylist,
                    if (library.playlists.isNotEmpty()) "Adicionar a um setlist" else "Criar setlist com esta música",
                ) {
                    contextSongId = null
                    if (library.playlists.isNotEmpty()) pickingPlaylistSongId = song.id else onCreatePlaylistWithSong(song)
                }
                SheetActionRow(AppIcons.NewSong, "Editar cifra") {
                    contextSongId = null
                    onEditSong(song)
                }
                SheetActionRow(AppIcons.Share, "Compartilhar cifra") {
                    contextSongId = null
                    val body = listOfNotNull(
                        listOf(song.title, song.artist).filter { it.isNotBlank() }.joinToString(" - "),
                        song.key.takeIf { it.isNotBlank() }?.let { "Tom: $it" },
                        "",
                        song.content,
                    ).joinToString("\n")
                    context.startActivity(
                        Intent.createChooser(
                            Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, body),
                            "Compartilhar cifra",
                        ),
                    )
                }
                SheetActionRow(AppIcons.Close, "Excluir música", destructive = true) {
                    contextSongId = null
                    deletingSong = song
                }
            }
        }
    }

    library.playlists.firstOrNull { it.id == contextPlaylistId }?.let { playlist ->
        val songs = library.songsOf(playlist)
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { contextPlaylistId = null },
            sheetState = sheetState,
            dragHandle = null,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            contentWindowInsets = { WindowInsets(0) },
            properties = ModalBottomSheetProperties(shouldDismissOnBackPress = true),
        ) {
            BackHandler { contextPlaylistId = null }
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = 16.dp),
            ) {
                ListItem(
                    leadingContent = {
                        RotatingRoundedArt(songs.mapNotNull { it.coverUrl.ifBlank { it.artistImageUrl }.ifBlank { null } }.distinct())
                    },
                    headlineContent = { Text(playlist.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = { Text(songCount(songs.size), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    trailingContent = {
                        IconButton(onClick = { contextPlaylistId = null }) {
                            Icon(AppIcons.Close, contentDescription = "Fechar")
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                if (songs.isNotEmpty()) {
                    SheetActionRow(AppIcons.Note, "Tocar setlist") {
                        contextPlaylistId = null
                        onPlayPlaylist(playlist)
                    }
                }
                SheetActionRow(AppIcons.NewSong, "Editar setlist") {
                    contextPlaylistId = null
                    onEditPlaylist(playlist)
                }
                if (songs.isNotEmpty()) {
                    SheetActionRow(AppIcons.Plus, "Adicionar músicas à fila rápida") {
                        contextPlaylistId = null
                        onEnqueuePlaylist(playlist)
                    }
                }
                SheetActionRow(AppIcons.NewPlaylist, "Duplicar setlist") {
                    contextPlaylistId = null
                    onDuplicatePlaylist(playlist)
                }
                if (songs.isNotEmpty()) {
                    SheetActionRow(AppIcons.Share, "Compartilhar setlist") {
                        contextPlaylistId = null
                        val lines = songs.mapIndexed { i, s ->
                            val meta = listOf(s.artist, s.key).filter { it.isNotBlank() }.joinToString(" · ")
                            if (meta.isNotBlank()) "${i + 1}. ${s.title} ($meta)" else "${i + 1}. ${s.title}"
                        }
                        val text = "${playlist.name}\n\n${lines.joinToString("\n")}"
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text),
                                "Compartilhar setlist",
                            ),
                        )
                    }
                }
                SheetActionRow(AppIcons.Close, "Excluir setlist", destructive = true) {
                    contextPlaylistId = null
                    deletingPlaylist = playlist
                }
            }
        }
    }

    library.song(pickingPlaylistSongId)?.let { song ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { pickingPlaylistSongId = null },
            sheetState = sheetState,
            dragHandle = null,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            contentWindowInsets = { WindowInsets(0) },
            properties = ModalBottomSheetProperties(shouldDismissOnBackPress = true),
        ) {
            BackHandler { pickingPlaylistSongId = null }
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = 16.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Adicionar \"${song.title}\" ao setlist",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { pickingPlaylistSongId = null }) {
                        Icon(AppIcons.Close, contentDescription = "Fechar")
                    }
                }
                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                library.playlists.forEach { playlist ->
                    val plSongs = library.songsOf(playlist)
                    ListItem(
                        leadingContent = {
                            RotatingRoundedArt(plSongs.mapNotNull { it.coverUrl.ifBlank { it.artistImageUrl }.ifBlank { null } }.distinct())
                        },
                        headlineContent = { Text(playlist.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = { Text(songCount(plSongs.size), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable {
                            pickingPlaylistSongId = null
                            onAddSongToPlaylist(song, playlist)
                        },
                    )
                }
                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                SheetActionRow(AppIcons.NewPlaylist, "Criar novo setlist com esta música") {
                    pickingPlaylistSongId = null
                    onCreatePlaylistWithSong(song)
                }
            }
        }
    }

    deletingSong?.let { song ->
        ConfirmDialog(
            "Excluir música",
            "Excluir \"${song.title}\" da biblioteca e dos setlists?",
            "Excluir",
            onConfirm = {
                deletingSong = null
                onDeleteSong(song)
            },
            onDismiss = { deletingSong = null },
        )
    }

    deletingPlaylist?.let { playlist ->
        ConfirmDialog(
            "Excluir setlist",
            "Excluir \"${playlist.name}\"? As músicas continuam na biblioteca.",
            "Excluir",
            onConfirm = {
                deletingPlaylist = null
                onDeletePlaylist(playlist)
            },
            onDismiss = { deletingPlaylist = null },
        )
    }
}

@Composable
private fun NameDialog(title: String, initial: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(Library.MAX_TAB_NAME) },
                label = { Text("Nome da pílula") },
                placeholder = { Text("Ex: Barzinho, Acústico, Igreja...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

private fun LazyListScope.groups(
    pill: String,
    songs: List<Song>,
    term: String,
    sortMode: String,
    sortAction: @Composable () -> Unit,
    moreAction: @Composable () -> Unit,
    groupMoreAction: @Composable () -> Unit,
    fade: () -> Float,
    selectedGroup: String?,
    onSelect: (String) -> Unit,
    onBack: () -> Unit,
    onOpen: (Song) -> Unit,
    onLongPress: (Song) -> Unit = {},
    highlightQuery: String = "",
) {
    val allGroups = songs.groupBy { groupLabel(pill, it) }

    if (selectedGroup != null) {
        val members = sortedSongs(
            allGroups[selectedGroup].orEmpty().filter { matchesQuery(term, it.title, it.artist) },
            if (sortMode == "za") "za" else "az",
        )
        header(selectedGroup, members.size, sort = sortAction, more = groupMoreAction, fade = fade, onBack = onBack)
        songRows(members, if (term.isEmpty()) "Nenhuma música neste grupo." else "Nada encontrado.", onOpen, onLongPress, highlightQuery = highlightQuery)
        return
    }
    val groups = allGroups.filterKeys { matchesQuery(term, it) }
    header(pill, groups.size, sort = sortAction, more = moreAction, fade = fade)
    if (groups.isEmpty()) empty(if (term.isEmpty()) "Nenhuma música ainda." else "Nada encontrado.")
    sortedGroups(groups, sortMode).forEach { (name, members) ->
        val id = "$pill:$name"
        item(key = id) {
            Card(
                onClick = { onSelect(name) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                ListItem(
                    leadingContent = if (pill == "Artista") {
                        {
                            val art = members.firstNotNullOfOrNull {
                                it.artistImageUrl.ifBlank { it.coverUrl }.ifBlank { null }
                            }.orEmpty()
                            RoundedArt(art)
                        }
                    } else null,
                    headlineContent = {
                        Text(highlightQueryText(name, highlightQuery), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    supportingContent = { Text(songCount(members.size), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    trailingContent = { Icon(AppIcons.Chevron, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }
    }
}

@Composable
private fun RoundedArt(imageUrl: String, fallbackInitial: String = "") {
    val shape = RoundedCornerShape(10.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (fallbackInitial.isNotBlank()) {
                Text(
                    fallbackInitial,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Icon(
                    AppIcons.Note,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (imageUrl.isNotBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(shape),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentCarouselCard(
    song: Song,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    val artUrl = song.coverUrl.ifBlank { song.artistImageUrl }
    val initial = song.artist.trim().firstOrNull()?.uppercase().orEmpty()
    val artShape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .width(104.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress),
    ) {
        Surface(
            shape = artShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(104.dp),
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (initial.isNotBlank()) {
                        Text(
                            initial,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Icon(
                            AppIcons.Note,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                if (artUrl.isNotBlank()) {
                    AsyncImage(
                        model = artUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(artShape),
                        contentScale = ContentScale.Crop,
                    )
                }
                if (song.key.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(5.dp),
                    ) {
                        Text(
                            song.key,
                            color = ALL_SONGS_KEY_COLOR,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            song.title,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        if (song.artist.isNotBlank()) {
            Text(
                song.artist,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun songSubtitle(song: Song): String =
    listOf(song.artist, song.duration).filter { it.isNotBlank() }.joinToString(" · ")

@Composable
private fun SheetActionRow(icon: ImageVector, label: String, destructive: Boolean = false, onClick: () -> Unit) {
    val tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    ListItem(
        leadingContent = { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp)) },
        headlineContent = { Text(label, color = tint, fontWeight = FontWeight.Medium) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongCard(song: Song, onClick: () -> Unit, onLongPress: () -> Unit = {}, highlightQuery: String = "") {
    Card(
        modifier = CARD_MODIFIER
            .clip(CardDefaults.shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress),
    ) {
        ListItem(
            headlineContent = { Text(highlightQueryText(song.title, highlightQuery), fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            supportingContent = {
                Text(highlightQueryText(songSubtitle(song), highlightQuery), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            trailingContent = {
                Text(song.key, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}

@Composable
private fun Page(
    contentKey: Any = Unit,
    collapsePx: Float = 0f,
    searchQuery: String = "",
    onScrollChanged: (Boolean) -> Unit = {},
    content: LazyListScope.(LazyListState) -> Unit,
) {
    key(contentKey) {
        val state = rememberLazyListState()
        val currentOnScrollChanged by rememberUpdatedState(onScrollChanged)
        val currentQuery by rememberUpdatedState(searchQuery)
        var lastUnfilteredScroll by remember { mutableStateOf(0 to 0) }
        var wasSearching by remember { mutableStateOf(false) }
        LaunchedEffect(state) {
            snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
                .collect { pos -> if (currentQuery.isEmpty()) lastUnfilteredScroll = pos }
        }
        LaunchedEffect(searchQuery) {
            val isSearching = searchQuery.isNotEmpty()
            if (!isSearching && wasSearching) {
                state.scrollToItem(lastUnfilteredScroll.first, lastUnfilteredScroll.second)
            }
            wasSearching = isSearching
        }
        LaunchedEffect(state, collapsePx) {
            if (collapsePx > 0f) {
                snapshotFlow { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset >= collapsePx }
                    .collect { currentOnScrollChanged(it) }
            }
        }
        LazyColumn(Modifier.fillMaxSize().fadingEdges(), state = state,
            contentPadding = PaddingValues(bottom = 104.dp)) { content(state) } // espaço do dock
    }
}

private fun LazyListScope.header(title: String, count: Int, action: String? = null,
    onAction: () -> Unit = {}, sort: (@Composable () -> Unit)? = null, more: (@Composable () -> Unit)? = null,
    fade: (() -> Float)? = null, onBack: (() -> Unit)? = null) {
    item(key = "header:$title:${onBack != null}") {
        Row(
            // Altura mínima igual com ou sem botão, para as margens das seções ficarem iguais
            Modifier
                .fillMaxWidth()
                .padding(start = if (onBack != null) 4.dp else 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)
                .heightIn(min = 42.dp)
                .graphicsLayer { if (fade != null) alpha = fade() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(AppIcons.Back, contentDescription = "Voltar") }
            }
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(title) }
                    withStyle(
                        SpanStyle(
                            fontSize = MaterialTheme.typography.titleSmall.fontSize,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    ) {
                        append(" ($count)")
                    }
                },
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (action != null) TextButton(onClick = onAction) { Text(action) }
            sort?.invoke()
            more?.invoke()
        }
    }
}

private fun LazyListScope.empty(text: String) {
    item {
        Text(
            text,
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

private fun LazyListScope.songRows(
    songs: List<Song>,
    emptyText: String,
    onOpen: (Song) -> Unit,
    onLongPress: (Song) -> Unit = {},
    keyColor: Color? = null,
    highlightQuery: String = "",
) {
    if (songs.isEmpty()) empty(emptyText)
    items(songs) { song ->
        SongRow(song, onLongPress = { onLongPress(song) }, keyColor = keyColor, highlightQuery = highlightQuery) {
            onOpen(song)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SongRow(
    song: Song,
    showArt: Boolean = false,
    onLongPress: () -> Unit = {},
    keyColor: Color? = null,
    highlightQuery: String = "",
    onClick: () -> Unit,
) {
    CompactRow(
        title = song.title,
        subtitle = songSubtitle(song),
        modifier = Modifier.combinedClickable(onClick = onClick, onLongClick = onLongPress),
        highlightQuery = highlightQuery,
        leading = if (showArt) {
            {
                RoundedArt(
                    imageUrl = song.coverUrl.ifBlank { song.artistImageUrl },
                    fallbackInitial = song.artist.trim().firstOrNull()?.uppercase().orEmpty(),
                )
            }
        } else null,
        trailing = if (song.key.isNotBlank()) {
            {
                Text(
                    song.key,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelLarge,
                    color = keyColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else null,
    )
}

@Composable
private fun RotatingRoundedArt(arts: List<String>) {
    if (arts.size <= 1) {
        RoundedArt(arts.firstOrNull().orEmpty())
        return
    }
    var index by remember(arts) { mutableIntStateOf(0) }
    LaunchedEffect(arts) {
        while (true) {
            delay(4000)
            index = (index + 1) % arts.size
        }
    }
    val shape = RoundedCornerShape(10.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.size(44.dp),
    ) {
        Crossfade(
            targetState = arts[index],
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            label = "PlaylistArtCrossfade",
        ) { url ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    AppIcons.Note,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(shape),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

@Composable
private fun PlaylistListItem(
    playlist: Playlist,
    songs: List<Song>,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    transparent: Boolean = false,
    highlightQuery: String = "",
) {
    val arts = remember(songs) {
        songs.mapNotNull { it.coverUrl.ifBlank { it.artistImageUrl }.ifBlank { null } }.distinct()
    }
    ListItem(
        leadingContent = { RotatingRoundedArt(arts) },
        headlineContent = { Text(highlightQueryText(playlist.name, highlightQuery), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(songCount(songs.size), color = MaterialTheme.colorScheme.onSurfaceVariant) },
        trailingContent = { if (songs.isNotEmpty()) TextButton(onClick = onPlay) { Text("▶") } },
        colors = if (transparent) ListItemDefaults.colors(containerColor = Color.Transparent) else ListItemDefaults.colors(),
        modifier = modifier,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaylistRow(
    playlist: Playlist,
    songs: List<Song>,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onLongPress: () -> Unit = {},
    highlightQuery: String = "",
) {
    PlaylistListItem(
        playlist,
        songs,
        onPlay,
        modifier = Modifier.combinedClickable(onClick = onOpen, onLongClick = onLongPress),
        highlightQuery = highlightQuery,
    )
}

private fun parseDurationSeconds(text: String): Int {
    val parts = text.trim().split(":").mapNotNull { it.toIntOrNull() }
    return when (parts.size) {
        2 -> parts[0] * 60 + parts[1]
        3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
        else -> 0
    }
}

private fun formatTotalDuration(songs: List<Song>): String {
    val totalSec = songs.sumOf { parseDurationSeconds(it.duration) }
    if (totalSec <= 0) return ""
    val totalMin = (totalSec + 30) / 60
    if (totalMin <= 0) return "${totalSec}s"
    val hours = totalMin / 60
    val mins = totalMin % 60
    return if (hours > 0) "${hours}h ${mins} min" else "$totalMin min"
}

@Composable
private fun StackedRoundCovers(arts: List<String>) {
    val count = minOf(maxOf(arts.size, 1), 3)
    var startIndex by remember(arts) { mutableIntStateOf(0) }
    LaunchedEffect(arts) {
        if (arts.size > 1) {
            while (true) {
                delay(4000)
                startIndex = (startIndex + 1) % arts.size
            }
        }
    }
    val circleSize = 26.dp
    val step = 16.dp
    val ringColor = MaterialTheme.colorScheme.surfaceContainerHigh
    Box(Modifier.width(circleSize + step * (count - 1)).height(circleSize)) {
        for (i in 0 until count) {
            val url = if (arts.isEmpty()) "" else arts[(startIndex + i) % arts.size]
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .offset(x = step * i)
                    .size(circleSize)
                    .border(1.5.dp, ringColor, CircleShape),
            ) {
                Crossfade(
                    targetState = url,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                    label = "StackedCoverCrossfade$i",
                ) { activeUrl ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            AppIcons.Note,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp),
                        )
                        if (activeUrl.isNotBlank()) {
                            AsyncImage(
                                model = activeUrl,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaylistGridCard(
    playlist: Playlist,
    songs: List<Song>,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onLongPress: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val arts = remember(songs) {
        songs.mapNotNull { it.coverUrl.ifBlank { it.artistImageUrl }.ifBlank { null } }.distinct()
    }
    val totalTime = remember(songs) { formatTotalDuration(songs) }
    val subtitle = remember(songs.size, totalTime) {
        if (totalTime.isNotEmpty()) "${songCount(songs.size)} · $totalTime" else songCount(songs.size)
    }
    Card(
        modifier = modifier
            .clip(CardDefaults.shape)
            .combinedClickable(onClick = onOpen, onLongClick = onLongPress),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    playlist.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StackedRoundCovers(arts)
                if (songs.isNotEmpty()) {
                    Surface(
                        onClick = onPlay,
                        shape = RoundedCornerShape(11.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                AppIcons.Play,
                                contentDescription = "Tocar ${playlist.name}",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaylistCard(
    playlist: Playlist,
    songs: List<Song>,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onLongPress: () -> Unit = {},
    highlightQuery: String = "",
) {
    Card(
        modifier = CARD_MODIFIER
            .clip(CardDefaults.shape)
            .combinedClickable(onClick = onOpen, onLongClick = onLongPress),
    ) {
        PlaylistListItem(playlist, songs, onPlay, transparent = true, highlightQuery = highlightQuery)
    }
}

private suspend fun LazyListState.smoothScrollToSection(targetIndex: Int) {
    androidx.compose.runtime.withFrameNanos { }
    val visible = layoutInfo.visibleItemsInfo
    val targetItem = visible.firstOrNull { it.index == targetIndex }
    val delta = if (targetItem != null) {
        targetItem.offset.toFloat()
    } else {
        val avgItemPx = visible.takeIf { it.isNotEmpty() }
            ?.let { items -> items.sumOf { it.size }.toFloat() / items.size } ?: 180f
        (targetIndex - firstVisibleItemIndex) * avgItemPx - firstVisibleItemScrollOffset
    }
    if (kotlin.math.abs(delta) > 1f) {
        animateScrollBy(delta, tween(durationMillis = 600, easing = FastOutSlowInEasing))
    }
    val atBottom = !canScrollForward && targetIndex > firstVisibleItemIndex
    if (!atBottom && (firstVisibleItemIndex != targetIndex || firstVisibleItemScrollOffset != 0)) {
        animateScrollToItem(targetIndex)
    }
}

private fun LazyListScope.expandToggle(
    hiddenCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    if (hiddenCount <= 0 && !expanded) return
    item {
        Box(Modifier.fillMaxWidth().padding(vertical = 2.dp), contentAlignment = Alignment.Center) {
            TextButton(onClick = onToggle) {
                Text(if (expanded) "Ver menos" else "Ver mais ($hiddenCount)")
            }
        }
    }
}

/** Dock landing page; the pill strip deliberately has no extra "Início" pill. */
@Composable
private fun StartOverview(
    library: Library, onSong: (Song) -> Unit, onPlaylist: (Playlist) -> Unit, onPlayPlaylist: (Playlist) -> Unit,
    onNewPlaylist: () -> Unit,
    onLongPressSong: (Song) -> Unit = {},
    onLongPressPlaylist: (Playlist) -> Unit = {},
) {
    if (library.songs.isEmpty() && library.playlists.isEmpty()) {
        Box(
            Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(bottom = 96.dp),
            contentAlignment = Alignment.Center,
        ) {
            Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                AppIcons.Note,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        "Seu repertório começa aqui",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Importe suas cifras ou monte um setlist para tocar ao vivo com rolagem automática e transposição.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = onNewPlaylist, modifier = Modifier.fillMaxWidth()) {
                        Text("Criar setlist")
                    }
                }
            }
        }
        return
    }

    var expandedPlaylists by rememberSaveable { mutableStateOf(false) }
    var gridPlaylists by rememberSaveable { mutableStateOf(false) }
    var expandedRecent by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val recentSongs = remember(library.songs, library.recents) {
        library.songsByIds(library.recents).distinctBy { it.id }.take(10)
    }

    Page { listState ->
        var nextIndex = 0
        if (library.settings.showRecent && recentSongs.isNotEmpty()) {
            header(
                "Últimas tocadas",
                recentSongs.size,
                action = if (recentSongs.size > 3) {
                    if (expandedRecent) "Recolher" else "Ver todas"
                } else null,
                onAction = { expandedRecent = !expandedRecent },
            )
            nextIndex += 1
            if (expandedRecent) {
                // Grade de 3 colunas: limita a 9 (3x3) quando há 10 para fechar o layout inteiro
                val gridRecent = if (recentSongs.size == 10) recentSongs.take(9) else recentSongs
                val rows = gridRecent.chunked(3)
                items(rows, key = { row -> "recent-grid:${row.joinToString(":") { it.id }}" }) { row ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        row.forEach { song ->
                            Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                                RecentCarouselCard(
                                    song = song,
                                    onClick = { onSong(song) },
                                    onLongPress = { onLongPressSong(song) },
                                )
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                nextIndex += rows.size
            } else {
                item(key = "overview-recent-carousel") {
                    LazyRow(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 0.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(recentSongs, key = { "recent:${it.id}" }) { song ->
                            RecentCarouselCard(
                                song = song,
                                onClick = { onSong(song) },
                                onLongPress = { onLongPressSong(song) },
                            )
                        }
                    }
                }
                nextIndex += 1
            }
        }
        if (library.playlists.isNotEmpty()) {
            val headerIndex = nextIndex
            val visiblePlaylists = if (expandedPlaylists) library.playlists else library.playlists.take(4)
            header(
                "Meus setlists",
                library.playlists.size,
                sort = {
                    IconButton(onClick = { gridPlaylists = !gridPlaylists }) {
                        Icon(
                            if (gridPlaylists) AppIcons.ListView else AppIcons.GridView,
                            contentDescription = if (gridPlaylists) "Visualizar em lista" else "Visualizar em grade",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
            )
            nextIndex += 1
            if (gridPlaylists) {
                val rows = visiblePlaylists.chunked(2)
                items(rows, key = { row -> "overview-grid:${row.joinToString(":") { it.id }}" }) { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { playlist ->
                            PlaylistGridCard(
                                playlist,
                                library.songsOf(playlist),
                                onOpen = { onPlaylist(playlist) },
                                onPlay = { onPlayPlaylist(playlist) },
                                onLongPress = { onLongPressPlaylist(playlist) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                nextIndex += rows.size
            } else {
                items(visiblePlaylists, key = { "overview:${it.id}" }) { playlist ->
                    PlaylistCard(
                        playlist,
                        library.songsOf(playlist),
                        { onPlaylist(playlist) },
                        { onPlayPlaylist(playlist) },
                        onLongPress = { onLongPressPlaylist(playlist) },
                    )
                }
                nextIndex += visiblePlaylists.size
            }
            if (library.playlists.size > 4 || expandedPlaylists) nextIndex += 1
            expandToggle((library.playlists.size - 4).coerceAtLeast(0), expandedPlaylists) {
                expandedPlaylists = !expandedPlaylists
                scope.launch { listState.smoothScrollToSection(headerIndex) }
            }
        }
    }
}
