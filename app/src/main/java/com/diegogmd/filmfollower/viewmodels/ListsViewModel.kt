package com.diegogmd.filmfollower.viewmodels

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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
import com.diegogmd.filmfollower.ui.components.ContentCardUi
import com.diegogmd.filmfollower.ui.components.MediaType
import com.diegogmd.filmfollower.ui.components.toCardUi
import com.diegogmd.filmfollower.ui.components.toCardUiOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume

data class ListUi(
    val name: String,
    val list: ContentList?,
    val cards: List<ContentCardUi>
)

data class PendingImport(
    val list: ContentList,
    val cards: List<ContentCardUi>
)

class ListsViewModel : ViewModel() {
    private val repo = SearchRepository(tmdbApi)

    private val _lists = MutableStateFlow<List<ListUi>?>(null)
    val lists: StateFlow<List<ListUi>?> = _lists.asStateFlow()

    private val _pendingImport = MutableStateFlow<PendingImport?>(null)
    val pendingImport: StateFlow<PendingImport?> = _pendingImport.asStateFlow()

    private val _importing = MutableStateFlow(false)
    val importing: StateFlow<Boolean> = _importing.asStateFlow()

    // Reloads every list. Replaces refreshTick++: call it after any change.
    fun load(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            _lists.value = try {
                withContext(Dispatchers.IO) {
                    val metadata = getAllContentList(appContext, favouriteIncluded = true).orEmpty()
                    getAllContentListData(appContext)?.map { (name, items) ->
                        ListUi(
                            name = name,
                            list = metadata.firstOrNull { it.name == name },
                            cards = items.mapNotNull { it.toCardUiOrNull(appContext) }
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        }
    }

    fun createList(
        context: Context,
        name: String,
        author: String?,
        onResult: (Boolean) -> Unit
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                ContentList(0, name, author).insertNewContentList(appContext)
            }
            if (ok) load(appContext)
            onResult(ok)
        }
    }

    fun deleteList(context: Context, listId: Int, onResult: (Boolean) -> Unit) {
        if (listId <= 1) { // favourite lists can't be deleted
            onResult(false)
            return
        }
        val appContext = context.applicationContext
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { eraseContentList(appContext, listId) == 1 }
            if (ok) load(appContext)
            onResult(ok)
        }
    }

    // Removes the cards that disappeared from [newOrder] and stores the new order.
    fun saveOrder(
        context: Context,
        listId: Int,
        oldCards: List<ContentCardUi>,
        newOrder: List<ContentCardUi>,
        onResult: (Boolean) -> Unit
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                val kept = newOrder.map { it.mediaType to it.id }.toSet()
                val removed = oldCards.filter { (it.mediaType to it.id) !in kept }

                // map first so every removal is attempted even if one fails
                val allDeleted = removed.map { ui ->
                    val filmId = if (ui.mediaType == MediaType.Film) ui.id else 0
                    val showId = if (ui.mediaType == MediaType.TvShow) ui.id else 0
                    eraseContentListItem(appContext, listId, filmId, showId) == 1
                }.all { it }

                val orderSaved = saveContentListOrder(
                    appContext, listId,
                    newOrder.map { ui ->
                        if (ui.mediaType == MediaType.Film) ui.id to 0 else 0 to ui.id
                    }
                )
                orderSaved && allDeleted
            }
            if (ok) load(appContext)
            onResult(ok)
        }
    }

    // Builds the file for ONE list; the screen launches the share chooser with it.
    fun prepareShareFile(
        context: Context,
        listId: Int,
        listName: String,
        onResult: (File?) -> Unit
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                DatabaseBackupManager(appContext).exportTablesToShareFile(
                    listOf("List", "ListItem"),
                    "FilmFollower-list-$listName.sqlite",
                    filters = mapOf("List" to "list_id = $listId", "ListItem" to "list_id = $listId")
                )
            }
            onResult(file)
        }
    }

    // Writes the list into the [uri] the user picked with CreateDocument.
    fun saveListToUri(context: Context, listId: Int, uri: Uri, onResult: (Boolean) -> Unit) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                val manager = DatabaseBackupManager(appContext)
                val file = manager.exportListToFile(listId, "list.sqlite")
                val copied = file != null && manager.copyFileToUri(file, uri)
                file?.delete()
                copied
            }
            onResult(ok)
        }
    }


    // Reads a list file.
    // The dialog can open right away with no cards;
    // they are filled in once resolved.

    fun readImportFile(context: Context, uri: Uri, onInvalid: () -> Unit) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { readListFromFile(appContext, uri) }
            if (result == null) {
                onInvalid()
                return@launch
            }
            val (list, items) = result
            _pendingImport.value = PendingImport(list, emptyList())

            val cards = withContext(Dispatchers.IO) {
                items.orEmpty()
                    .map { async { it.toCardUiFromTmdb(context) } }
                    .awaitAll()
                    .filterNotNull()
            }
            // the user may have dismissed the dialog (or opened another file) meanwhile
            _pendingImport.update { current ->
                if (current?.list === list) current.copy(cards = cards) else current
            }
        }
    }

    fun dismissImport() {
        _pendingImport.value = null
    }

    fun confirmImport(
        context: Context,
        filmVm: FilmViewModel,
        showVm: TvShowViewModel,
        onResult: (Boolean) -> Unit
    ) {
        val pending = _pendingImport.value ?: return
        if (_importing.value) return
        val appContext = context.applicationContext

        viewModelScope.launch {
            _importing.value = true
            val ok = try {
                importList(appContext, pending.list, pending.cards, filmVm, showVm)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            } finally {
                _importing.value = false
            }
            if (ok) {
                _pendingImport.value = null
                load(appContext)
            }
            onResult(ok)
        }
    }

    private suspend fun importList(
        context: Context,
        list: ContentList,
        cards: List<ContentCardUi>,
        filmVm: FilmViewModel,
        showVm: TvShowViewModel
    ): Boolean {
        // Pass id 0 so SQLite assigns a fresh id. Never reuse the id from the file.
        val created = withContext(Dispatchers.IO) {
            ContentList(0, list.name, list.author).insertNewContentList(context)
        }
        if (!created) return false // name already exists

        val newId = withContext(Dispatchers.IO) {
            getAllContentList(context)?.firstOrNull { it.name == list.name.trim() }?.listId
        } ?: return false

        for (card in cards) {
            val isFilm = card.mediaType == MediaType.Film
            val inDb = withContext(Dispatchers.IO) {
                if (isFilm) getFilm(context, card.id) != null
                else getTvShow(context, card.id) != null
            }
            val ok = inDb ||
                    if (isFilm) filmVm.addFilm(context, card.id)
                    else showVm.addShow(context, card.id)

            if (ok) withContext(Dispatchers.IO) {
                ContentListItem(newId, if (isFilm) card.id else 0, if (isFilm) 0 else card.id)
                    .insertNewContentListItem(context)
            }
        }
        return true
    }

    private suspend fun ContentListItem.toCardUiFromTmdb(context: Context): ContentCardUi? =
        try {
            if (filmId != 0) repo.getFilm(filmId).toCardUi()
            else repo.getTvShow(showId).toCardUi()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
}

// Same wrappers you had in ListsScreen.kt, moved here so the screen doesn't need them.
private suspend fun FilmViewModel.addFilm(context: Context, id: Int): Boolean =
    suspendCancellableCoroutine { cont -> addFilmToWatchlist(context, id) { ok -> cont.resume(ok) } }

private suspend fun TvShowViewModel.addShow(context: Context, id: Int): Boolean =
    suspendCancellableCoroutine { cont -> addTvShowToWatchlist(context, id) { ok -> cont.resume(ok) } }

class ListsViewModelFactory : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return ListsViewModel() as T
    }
}