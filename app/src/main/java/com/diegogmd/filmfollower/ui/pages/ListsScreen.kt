package com.diegogmd.filmfollower.ui.pages

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.diegogmd.filmfollower.R
import com.diegogmd.filmfollower.SecureStorage
import com.diegogmd.filmfollower.data.local.DatabaseBackupManager
import com.diegogmd.filmfollower.data.local.remote.tmdbApi
import com.diegogmd.filmfollower.data.repository.SearchRepository
import com.diegogmd.filmfollower.model.ContentList
import com.diegogmd.filmfollower.model.ContentListItem
import com.diegogmd.filmfollower.model.eraseContentList
import com.diegogmd.filmfollower.model.eraseContentListItem
import com.diegogmd.filmfollower.model.getAllContentList
import com.diegogmd.filmfollower.model.getAllContentListData
import com.diegogmd.filmfollower.model.getFilm
import com.diegogmd.filmfollower.model.getTvShow
import com.diegogmd.filmfollower.model.readListFromFile
import com.diegogmd.filmfollower.model.saveContentListOrder
import com.diegogmd.filmfollower.ui.components.CardAction
import com.diegogmd.filmfollower.ui.components.CarouselCard
import com.diegogmd.filmfollower.ui.components.ContentCard
import com.diegogmd.filmfollower.ui.components.ContentCardUi
import com.diegogmd.filmfollower.ui.components.EmptyContentCard
import com.diegogmd.filmfollower.ui.components.MediaType
import com.diegogmd.filmfollower.ui.components.toCardUi
import com.diegogmd.filmfollower.ui.components.toCardUiOrNull
import com.diegogmd.filmfollower.ui.theme.FilmTypography
import com.diegogmd.filmfollower.viewmodels.FilmViewModel
import com.diegogmd.filmfollower.viewmodels.FilmViewModelFactory
import com.diegogmd.filmfollower.viewmodels.SearchViewModel
import com.diegogmd.filmfollower.viewmodels.SearchViewModelFactory
import com.diegogmd.filmfollower.viewmodels.TvShowViewModel
import com.diegogmd.filmfollower.viewmodels.TvShowViewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState
import kotlin.coroutines.resume

private suspend fun ContentListItem.toCardUiWithFallback(
    context: Context,
    repo: SearchRepository
): ContentCardUi? {
    toCardUiOrNull(context)?.let { return it }
    return try {
        if (filmId != 0) repo.getFilm(filmId).toCardUi()
        else repo.getTvShow(showId).toCardUi()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}

private suspend fun FilmViewModel.addFilm(context: Context, id: Int): Boolean =
    suspendCancellableCoroutine { cont -> addFilmToWatchlist(context, id) { ok -> cont.resume(ok) } }

private suspend fun TvShowViewModel.addShow(context: Context, id: Int): Boolean =
    suspendCancellableCoroutine { cont -> addTvShowToWatchlist(context, id) { ok -> cont.resume(ok) } }

private suspend fun importList(
    context: Context,
    list: ContentList,
    cards: List<ContentCardUi>,
    filmVm: FilmViewModel,
    showVm: TvShowViewModel
): Boolean {
    // Pass id 0 so SQLite assigns a fresh id. Never reuse the id from the file (could clash with 0/1).
    val created = withContext(Dispatchers.IO) {
        ContentList(0, list.name, list.author).insertNewContentList(context)
    }
    if (!created) return false                       // name already exists

    val newId = withContext(Dispatchers.IO) {
        getAllContentList(context)?.firstOrNull { it.name == list.name.trim() }?.listId
    } ?: return false

    for (card in cards) {
        val isFilm = card.mediaType == MediaType.Film
        val inDb = withContext(Dispatchers.IO) {
            if (isFilm) getFilm(context, card.id) != null else getTvShow(context, card.id) != null
        }
        val ok = inDb || if (isFilm) filmVm.addFilm(context, card.id) else showVm.addShow(context, card.id)
        if (ok) withContext(Dispatchers.IO) {
            ContentListItem(newId, if (isFilm) card.id else 0, if (isFilm) 0 else card.id)
                .insertNewContentListItem(context)
        }
    }
    return true
}

@Composable
fun ListsScreen(modifier: Modifier, navController: NavHostController) {
    val context = LocalContext.current
    val username = SecureStorage.getUsername(context)

    var refreshTick by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    val lists = remember(refreshTick) {
        getAllContentListData(context)?.map { (name, items) ->
            name to items.mapNotNull { it.toCardUiOrNull(context) }
        }
    }
    var openedListName by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val backupManager = remember { DatabaseBackupManager(context.applicationContext) }
    var imported by remember {
        mutableStateOf<Pair<ContentList, List<ContentListItem>?>?>(null)
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) { readListFromFile(context, uri) }
            if (result == null) {
                Toast.makeText(context, "That isn't a FilmFollower list file", Toast.LENGTH_SHORT).show()
            } else imported = result
        }
    }
    var pendingDownloadListId by remember { mutableStateOf<Int?>(null) }
    val downloadLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        val listId = pendingDownloadListId
        pendingDownloadListId = null
        if (uri == null || listId == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                val file = backupManager.exportListToFile(listId, "list.sqlite")
                val copied = file != null && backupManager.copyFileToUri(file, uri)
                file?.delete()
                copied
            }
            Toast.makeText(
                context, if (ok) "List saved" else "Couldn't save the list", Toast.LENGTH_SHORT
            ).show()
        }
    }

    val repo = remember { SearchRepository(tmdbApi) }
    val filmVm: FilmViewModel = viewModel(factory = FilmViewModelFactory())
    val showVm: TvShowViewModel = viewModel(factory = TvShowViewModelFactory())
    var importing by remember { mutableStateOf(false) }

    Column {
        ListsHeader(
            navController,
            onAddClick = { showCreateDialog = true },
            onImportClick = { importLauncher.launch(arrayOf("*/*")) }
        )

        if (lists != null) {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(lists, key = { it.first }) { (name, cards) ->
                    CarouselCard(
                        title = name,
                        itemCount = cards.size,
                        content = cards,
                        navController = navController,
                        //onChanged = { refreshTick++ },
                        onClick = { openedListName = name }
                    )
                }

            }
        } else {
            EmptyContentCard(modifier, 4)
        }

        if (showCreateDialog) {
            CreateListDialog(onCreate = { name ->
                val ok = ContentList(0, name, username).insertNewContentList(context)
                if (ok) {
                    refreshTick++
                    showCreateDialog = false
                }
                ok
            }, onDismiss = { showCreateDialog = false })
        }

        openedListName?.let { name ->
            val cards = lists?.firstOrNull { it.first == name }?.second.orEmpty()
            val openedList = remember(name, refreshTick) {
                getAllContentList(
                    context, favouriteIncluded = true
                )?.firstOrNull { it.name == name }
            }
            val listId = openedList?.listId

            ListDetailDialog(
                title = name,
                author = openedList?.author?.takeIf { it.isNotBlank() && it != username },
                cards = cards,
                navController = navController,
                canDelete = listId != null && listId > 1,
                onSave = { newOrder ->
                    if (listId != null) {
                        val kept = newOrder.map { it.mediaType to it.id }.toSet()
                        val removed = cards.filter { (it.mediaType to it.id) !in kept }

                        var allDeleted = true
                        removed.forEach { ui ->
                            val filmId = if (ui.mediaType == MediaType.Film) ui.id else 0
                            val showId = if (ui.mediaType == MediaType.TvShow) ui.id else 0
                            if (eraseContentListItem(context, listId, filmId, showId) != 1) allDeleted = false
                        }

                        val ok = saveContentListOrder(
                            context, listId,
                            newOrder.map { ui ->
                                if (ui.mediaType == MediaType.Film) ui.id to 0 else 0 to ui.id
                            }
                        )

                        if (ok && allDeleted) refreshTick++
                        else Toast.makeText(context, "Couldn't save the changes", Toast.LENGTH_SHORT).show()
                    }
                },
                onShare = {
                    scope.launch {
                        val file = withContext(Dispatchers.IO) {
                            backupManager.exportTablesToShareFile(
                                listOf("List", "ListItem"), "FilmFollower-lists.sqlite"
                            )
                        }
                        if (file != null) {
                            val uri = FileProvider.getUriForFile(
                                context, "${context.packageName}.fileprovider", file
                            )
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "application/octet-stream"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(send, null))
                        } else {
                            Toast.makeText(context, "Couldn't prepare the file", Toast.LENGTH_SHORT).show()
                        }
                    }
                    backupManager.exportTablesToShareFile(
                        listOf("List", "ListItem"), "FilmFollower-list-${name}.sqlite",
                        filters = mapOf("List" to "list_id = $listId", "ListItem" to "list_id = $listId")
                    )
                },
                onDownload = {
                    if (listId != null) {
                        pendingDownloadListId = listId
                        downloadLauncher.launch("FilmFollower-list-${name}.sqlite")
                    }
                },
                onDelete = {
                    if (listId != null) {
                        if (listId <= 1) {
                            Toast.makeText(
                                context, "You can't delete favourite lists", Toast.LENGTH_SHORT
                            ).show()
                        } else if (eraseContentList(context, listId) == 1) {
                            openedListName = null
                            refreshTick++
                        }
                    }
                },
                onDismiss = { openedListName = null })
        }

        imported?.let { (list, items) ->
            val cards by produceState(emptyList<ContentCardUi>(), imported) {
                value = withContext(Dispatchers.IO) {
                    items.orEmpty().mapNotNull {
                        it.toCardUiOrNull(context) ?: runCatching {
                            if (it.filmId != 0) repo.getFilm(it.filmId).toCardUi()
                            else repo.getTvShow(it.showId).toCardUi()
                        }.getOrNull()
                    }
                }
            }
            ListDetailDialog(
                title = list.name,
                author = list.author?.takeIf { it.isNotBlank() && it != username },
                cards = cards,
                navController = navController,
                importList = true,
                onImport = {
                    if (!importing) scope.launch {
                        importing = true
                        val ok = importList(context, list, cards, filmVm, showVm)
                        importing = false
                        if (ok) { imported = null; refreshTick++ }
                        Toast.makeText(
                            context,
                            if (ok) "List imported" else "Couldn't import. A list with that name may already exist",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onDismiss = { imported = null }
            )
        }
    }
}

@Composable
private fun ListsHeader(
    navController: NavHostController,
    onAddClick: () -> Unit,
    onImportClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(MaterialTheme.colorScheme.onSurface)
    ) {
        Text(
            text = "Lists",
            fontSize = 32.sp,
            lineHeight = 32.sp * 1.2f,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            style = FilmTypography.titleMedium,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 64.dp)
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 10.dp)
                .size(52.dp)
                .clip(CircleShape)
                .clickable { navController.navigate("ProfileScreen") },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                modifier = Modifier.size(32.dp)
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .size(52.dp)
                .clip(CircleShape)
                .clickable { expanded = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add",
                modifier = Modifier.size(32.dp)
            )

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                DropdownMenuItem( // should launch the dialog "showCreateDialog"
                    leadingIcon = {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.surfaceContainer
                        )
                    },
                    text = { Text("New list") },
                    onClick = {
                        expanded = false
                        onAddClick()
                    }
                )
                DropdownMenuItem( // So I can see lists that come as an sqlite file
                    leadingIcon = {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.surfaceContainer
                        )
                    },
                    text = { Text("Import from file") },
                    onClick = {
                        expanded = false
                        onImportClick()
                    }
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.align(Alignment.BottomCenter),
            color = MaterialTheme.colorScheme.primary,
            thickness = 3.dp
        )
    }
}

@Composable
private fun CreateListDialog(
    onCreate: (String) -> Boolean, onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(onDismissRequest = onDismiss, title = { Text("New list") }, text = {
        OutlinedTextField(value = name,
            onValueChange = {
                name = it
                error = null
            },
            isError = error != null,
            label = { Text("List name") },
            supportingText = {
                error?.let { Text(it, color = Color.Red) }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.onSurface,
                unfocusedBorderColor = MaterialTheme.colorScheme.secondaryContainer,
                errorBorderColor = Color.Red,
                focusedLabelColor = MaterialTheme.colorScheme.onSurface,
                unfocusedLabelColor = MaterialTheme.colorScheme.secondaryContainer,
                cursorColor = MaterialTheme.colorScheme.onSurface,
                errorTextColor = Color.Red
            ),
            textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface)
        )
    }, confirmButton = {
        TextButton(
            enabled = name.isNotBlank(), onClick = {
                if (!onCreate(name.trim())) {
                    error = "Couldn't create it. That name may already exist"
                }
            }, shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ), border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface)
        ) { Text("Create") }
    }, dismissButton = {
        TextButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface)
        ) { Text("Cancel") }
    })
}

@Composable
fun ListDetailDialog(
    title: String,
    author: String?,
    cards: List<ContentCardUi>,
    navController: NavHostController,
    readOnly: Boolean = false,
    importList: Boolean = false,
    canDelete: Boolean = false,
    onSave: (List<ContentCardUi>) -> Unit = {},
    onShare: () -> Unit = {},
    onDownload: () -> Unit = {},
    onImport: () -> Unit = {},
    onDelete: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var editMode by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val orderedCards =
        remember(cards) { mutableStateListOf<ContentCardUi>().apply { addAll(cards) } }

    fun resetOrder() {
        orderedCards.clear(); orderedCards.addAll(cards)
    }

    Dialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .background(MaterialTheme.colorScheme.onSurface)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 10.dp)
                            .size(52.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 72.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = title,
                            fontSize = 32.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = FilmTypography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        author?.let {
                            Text(
                                text = "by $it",
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (!readOnly && !importList) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 10.dp)
                                .size(52.dp)
                                .clip(CircleShape)
                                .clickable { expanded = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Menu",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )

                            DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                                containerColor = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.surfaceContainer
                                )
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Share,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.surfaceContainer
                                        )
                                    },
                                    text = { Text("Share") },
                                    onClick = {
                                        expanded = false
                                        onShare()
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.Download,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.surfaceContainer
                                        )
                                    },
                                    text = { Text("Download") },
                                    onClick = {
                                        expanded = false
                                        onDownload()
                                    }
                                )
                                if (canDelete) { // don't show if the list_id is 0 or 1
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.surfaceContainer
                                            )
                                        },
                                        text = { Text("Erase") },
                                        onClick = {
                                            expanded = false
                                            showDeleteConfirm = true
                                        }
                                    )
                                }
                            }
                        }
                    } else if (!readOnly && importList) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 10.dp)
                                .size(52.dp)
                                .clip(CircleShape)
                                .clickable (onClick = onImport),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Import list",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        color = MaterialTheme.colorScheme.primary,
                        thickness = 3.dp
                    )
                }

                val gridState = rememberLazyGridState()
                val reorderState = rememberReorderableLazyGridState(gridState) { from, to ->
                    orderedCards.add(to.index, orderedCards.removeAt(from.index))
                }

                Box(modifier = Modifier.weight(1f)) {

                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(1),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(orderedCards, key = { "${it.mediaType}-${it.id}" }) { card ->
                            ReorderableItem(
                                reorderState, key = "${card.mediaType}-${card.id}"
                            ) { isDragging ->
                                val elevation by animateDpAsState(
                                    if (isDragging) 8.dp else 0.dp, label = "drag"
                                )

                                val removeAction = CardAction(
                                    active = true,
                                    activeIcon = R.drawable.ic_delete_24px,
                                    inactiveIcon = R.drawable.ic_delete_24px,
                                    activeDescription = "Remove from list",
                                    inactiveDescription = "Remove from list",
                                    onClick = { orderedCards.remove(card) }
                                )

                                ContentCard(content = card,
                                    orientation = false,
                                    action = if (editMode) removeAction else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .shadow(elevation, RoundedCornerShape(12.dp))
                                        .longPressDraggableHandle(enabled = editMode),
                                    onClick = { ui ->
                                        if (!editMode) { // don't navigate while editing
                                            onDismiss() // close before going somewhere else
                                            navController.navigate(
                                                when (ui.mediaType) {
                                                    MediaType.Film -> "film/${ui.id}"
                                                    MediaType.TvShow -> "show/${ui.id}"
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (!readOnly && !importList) {
                        FloatingActionButton( // Enables Edit Mode (move to the left)
                            onClick = {
                                if (editMode) {
                                    onSave(orderedCards.toList()) // keep the new order
                                }
                                editMode = !editMode
                            },
                            containerColor = if (editMode) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.primary,
                            contentColor = if (editMode) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp)
                                .border(
                                    1.dp,
                                    if (editMode) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.primaryContainer,
                                    RoundedCornerShape(12.dp)
                                )
                        ) {
                            Icon(
                                imageVector = if (editMode) Icons.Filled.Check else Icons.Filled.Edit,
                                contentDescription = if (editMode) "Exit edit mode" else "Enter edit mode"
                            )
                        }
                    }

                    if (showDeleteConfirm) {
                        AlertDialog(onDismissRequest = { showDeleteConfirm = false },
                            containerColor = MaterialTheme.colorScheme.primary,
                            titleContentColor = MaterialTheme.colorScheme.onPrimary,
                            textContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                            title = { Text("Delete \"$title\"?") },
                            text = { Text("The list and all of its items will be removed. This can't be undone.") },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        showDeleteConfirm = false
                                        onDelete()
                                    }, colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ), border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface)
                                ) { Text("Delete") }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = { showDeleteConfirm = false },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface)
                                ) { Text("Cancel") }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
@Preview(showBackground = true)
fun ListsScreenPreview() {
    ListsScreen(
        modifier = Modifier, navController = rememberNavController()
    )
}