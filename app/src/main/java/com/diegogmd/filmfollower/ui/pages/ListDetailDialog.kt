package com.diegogmd.filmfollower.ui.pages

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavHostController
import com.diegogmd.filmfollower.R
import com.diegogmd.filmfollower.ui.components.CardAction
import com.diegogmd.filmfollower.ui.components.ContentCard
import com.diegogmd.filmfollower.ui.components.ContentCardUi
import com.diegogmd.filmfollower.ui.components.DialogButton
import com.diegogmd.filmfollower.ui.components.MediaType
import com.diegogmd.filmfollower.ui.components.MenuItem
import com.diegogmd.filmfollower.ui.components.ScreenTopBar
import com.diegogmd.filmfollower.ui.components.StyledDropdownMenu
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun ListDetailDialog(
    title: String,
    author: String?,
    cards: List<ContentCardUi>,
    navController: NavHostController,
    importList: Boolean = false,
    canDelete: Boolean = false,
    onSave: (List<ContentCardUi>) -> Unit = {},
    onShare: () -> Unit = {},
    onDownload: () -> Unit = {},
    onImport: () -> Unit = {},
    onDelete: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var editMode by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Local copy the user can reorder/remove from. Reset whenever the source list changes
    // (e.g. after saving, or when imported cards finish loading).
    val orderedCards = remember(cards) { cards.toMutableStateList() }

    Dialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column {
                ScreenTopBar(
                    title = title,
                    subtitle = author?.let { "by $it" },
                    onBackClick = onDismiss,
                ) {
                    if (importList) {
                        IconButton(
                            onClick = onImport,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Import list",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    } else {
                        ListOptionsMenu(
                            canDelete = canDelete,
                            onShare = onShare,
                            onDownload = onDownload,
                            onDelete = { showDeleteConfirm = true },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 10.dp)
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    ReorderableCardList(
                        cards = orderedCards,
                        editMode = editMode,
                        onCardClick = { ui ->
                            onDismiss() // close before going somewhere else
                            navController.navigate(
                                when (ui.mediaType) {
                                    MediaType.Film -> "film/${ui.id}"
                                    MediaType.TvShow -> "show/${ui.id}"
                                }
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (!importList) {
                        EditModeButton(
                            editMode = editMode,
                            onClick = {
                                if (editMode) onSave(orderedCards.toList()) // keep the new order
                                editMode = !editMode
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp)
                        )
                    }
                }
            }

            if (showDeleteConfirm) {
                DeleteListDialog(
                    title = title,
                    onConfirm = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    onDismiss = { showDeleteConfirm = false }
                )
            }
        }
    }
}

@Composable
private fun ListOptionsMenu(
    canDelete: Boolean,
    onShare: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Menu",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        }

        StyledDropdownMenu(expanded = expanded, onDismiss = { expanded = false }) {
            MenuItem(Icons.Default.Share, stringResource(R.string.list_share)) {
                expanded = false
                onShare()
            }
            MenuItem(Icons.Default.Download, stringResource(R.string.list_download)) {
                expanded = false
                onDownload()
            }
            if (canDelete) { // hidden for the favourite lists (list_id 0 and 1)
                MenuItem(Icons.Default.Delete, stringResource(R.string.list_erase)) {
                    expanded = false
                    onDelete()
                }
            }
        }
    }
}

@Composable
private fun ReorderableCardList(
    cards: SnapshotStateList<ContentCardUi>,
    editMode: Boolean,
    onCardClick: (ContentCardUi) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        cards.add(to.index, cards.removeAt(from.index))
    }

    LazyColumn(state = listState, modifier = modifier) {
        items(cards, key = { it.key }) { card ->
            ReorderableItem(reorderState, key = card.key) { isDragging ->
                val elevation by animateDpAsState(if (isDragging) 8.dp else 0.dp, label = "drag")

                ContentCard(
                    content = card,
                    orientation = false,
                    action = if (editMode) removeAction(onRemove = { cards.remove(card) }) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(elevation, RoundedCornerShape(12.dp))
                        .longPressDraggableHandle(enabled = editMode),
                    onClick = { ui ->
                        if (!editMode) onCardClick(ui) // don't navigate while editing
                    }
                )
            }
        }
    }
}

@Composable
private fun EditModeButton(
    editMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    FloatingActionButton(
        onClick = onClick,
        containerColor = if (editMode) colors.primaryContainer else colors.primary,
        contentColor = if (editMode) colors.primary else colors.primaryContainer,
        modifier = modifier.border(
            1.dp,
            if (editMode) colors.primary else colors.primaryContainer,
            RoundedCornerShape(12.dp)
        )
    ) {
        Icon(
            imageVector = if (editMode) Icons.Filled.Check else Icons.Filled.Edit,
            contentDescription = if (editMode) "Exit edit mode" else "Enter edit mode"
        )
    }
}

@Composable
private fun DeleteListDialog(
    title: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.primary,
        titleContentColor = MaterialTheme.colorScheme.onPrimary,
        textContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
        title = { Text(stringResource(R.string.delete_list, title)) },
        text = { Text(stringResource(R.string.delete_list_support_text)) },
        confirmButton = { DialogButton(stringResource(R.string.delete_button), onConfirm) },
        dismissButton = { DialogButton(stringResource(R.string.dismiss_button), onDismiss) }
    )
}

private val ContentCardUi.key: String
    get() = "$mediaType-$id"

private fun removeAction(onRemove: () -> Unit) = CardAction(
    active = true,
    activeIcon = R.drawable.ic_delete_24px,
    inactiveIcon = R.drawable.ic_delete_24px,
    activeDescription = "Remove from list",
    inactiveDescription = "Remove from list",
    onClick = onRemove
)