package com.diegogmd.filmfollower.ui.pages

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.diegogmd.filmfollower.R
import com.diegogmd.filmfollower.SecureStorage
import com.diegogmd.filmfollower.ui.components.CarouselCard
import com.diegogmd.filmfollower.ui.components.DialogButton
import com.diegogmd.filmfollower.ui.components.MenuItem
import com.diegogmd.filmfollower.ui.components.ScreenTopBar
import com.diegogmd.filmfollower.ui.components.StyledDropdownMenu
import com.diegogmd.filmfollower.viewmodels.FilmViewModel
import com.diegogmd.filmfollower.viewmodels.FilmViewModelFactory
import com.diegogmd.filmfollower.viewmodels.ListsViewModel
import com.diegogmd.filmfollower.viewmodels.ListsViewModelFactory
import com.diegogmd.filmfollower.viewmodels.TvShowViewModel
import com.diegogmd.filmfollower.viewmodels.TvShowViewModelFactory
import java.io.File

@Composable
fun ListsScreen(
    modifier: Modifier,
    navController: NavHostController,
    viewModel: ListsViewModel = viewModel(factory = ListsViewModelFactory())
) {
    val context = LocalContext.current
    val username = SecureStorage.getUsername(context)

    val lists by viewModel.lists.collectAsState()
    val pendingImport by viewModel.pendingImport.collectAsState()

    // only needed so the import can add missing films/shows to the watchlist
    val filmVm: FilmViewModel = viewModel(factory = FilmViewModelFactory())
    val showVm: TvShowViewModel = viewModel(factory = TvShowViewModelFactory())

    var showCreateDialog by remember { mutableStateOf(false) }
    var openedListName by remember { mutableStateOf<String?>(null) }
    var pendingDownloadListId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) { viewModel.load(context) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.readImportFile(context, uri) {
                Toast.makeText(
                    context,
                    R.string.not_valid_list,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val downloadLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val listId = pendingDownloadListId
        pendingDownloadListId = null
        if (uri != null && listId != null) {
            viewModel.saveListToUri(context, listId, uri) { ok ->
                Toast.makeText(
                    context,
                    if (ok) R.string.list_saved else R.string.list_not_saved,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Column {
        ListsHeader(
            onBackClick = { navController.popBackStack() },
            onAddClick = { showCreateDialog = true },
            onImportClick = { importLauncher.launch(arrayOf("*/*")) }
        )

        lists?.let { all ->
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(all, key = { it.name }) { item ->
                    CarouselCard(
                        title = item.name,
                        itemCount = item.cards.size,
                        content = item.cards,
                        navController = navController,
                        onClick = { openedListName = item.name }
                    )
                }
            }
        }

        if (showCreateDialog) {
            CreateListDialog(
                onCreate = { name, onResult ->
                    viewModel.createList(context, name, username) { ok ->
                        onResult(ok)
                        if (ok) showCreateDialog = false
                    }
                },
                onDismiss = { showCreateDialog = false }
            )
        }

        openedListName?.let { name ->
            val openedList = lists?.firstOrNull { it.name == name }
            val listId = openedList?.list?.listId
            val cards = openedList?.cards.orEmpty()

            ListDetailDialog(
                title = name,
                author = openedList?.list?.author?.takeIf { it.isNotBlank() && it != username },
                cards = cards,
                navController = navController,
                canDelete = listId != null && listId > 1,
                onSave = { newOrder ->
                    if (listId != null) {
                        viewModel.saveOrder(context, listId, cards, newOrder) { ok ->
                            if (!ok) {
                                Toast.makeText(
                                    context,
                                    R.string.changes_not_saved,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                },
                onShare = {
                    if (listId != null) {
                        viewModel.prepareShareFile(context, listId, name) { file ->
                            if (file != null) {
                                context.shareFile(file)
                            } else {
                                Toast.makeText(
                                    context,
                                    R.string.file_not_prepared,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                },
                onDownload = {
                    if (listId != null) {
                        pendingDownloadListId = listId
                        downloadLauncher.launch("FilmFollower-list-$name.sqlite")
                    }
                },
                onDelete = {
                    if (listId != null) {
                        viewModel.deleteList(context, listId) { ok ->
                            if (ok) {
                                openedListName = null
                            } else {
                                Toast.makeText(
                                    context,
                                    R.string.list_not_erased,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                },
                onDismiss = { openedListName = null })
        }

        pendingImport?.let { pending ->
            ListDetailDialog(
                title = pending.list.name,
                author = pending.list.author?.takeIf { it.isNotBlank() && it != username },
                cards = pending.cards,
                navController = navController,
                importList = true,
                onImport = {
                    viewModel.confirmImport(context, filmVm, showVm) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) {
                                R.string.list_import
                            } else {
                                R.string.list_not_imported
                            },
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onDismiss = viewModel::dismissImport
            )
        }
    }
}

@Composable
private fun ListsHeader(
    onBackClick: () -> Unit,
    onAddClick: () -> Unit,
    onImportClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ScreenTopBar(title = stringResource(R.string.lists), onBackClick = onBackClick) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
        ) {
            IconButton(onClick = { expanded = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add", modifier = Modifier.size(32.dp))
            }
            StyledDropdownMenu(expanded = expanded, onDismiss = { expanded = false }) {
                MenuItem(Icons.Default.Add, stringResource(R.string.new_list)) {
                    expanded = false
                    onAddClick()
                }
                MenuItem(Icons.Default.Share, stringResource(R.string.import_from_file)) {
                    expanded = false
                    onImportClick()
                }
            }
        }
    }
}

private fun Context.shareFile(file: File) {
    val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/octet-stream"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    startActivity(Intent.createChooser(send, null))
}

@Composable
private fun CreateListDialog(
    onCreate: (String, (Boolean) -> Unit) -> Unit, onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val notCreatedText = stringResource(R.string.list_not_created)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_list)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    error = null
                },
                isError = error != null,
                label = { Text(stringResource(R.string.list_name)) },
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
        DialogButton(
            text = stringResource(R.string.create_button),
            enabled = name.isNotBlank(),
            onClick = {
                onCreate(name.trim()) { ok ->
                    if (!ok) error = notCreatedText // Error
                }
            }
        )
    }, dismissButton = {
        TextButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface)
        ) { Text(stringResource(R.string.cancel_button)) }
    })
}

@Composable
@Preview(showBackground = true)
fun ListsScreenPreview() {
    ListsScreen(
        modifier = Modifier, navController = rememberNavController()
    )
}