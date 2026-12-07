package com.diegogmd.filmfollower.ui.pages

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.diegogmd.filmfollower.R
import com.diegogmd.filmfollower.model.ContentList
import com.diegogmd.filmfollower.model.eraseContentList
import com.diegogmd.filmfollower.model.getAllContentList
import com.diegogmd.filmfollower.model.getAllContentListData
import com.diegogmd.filmfollower.ui.components.CarouselCard
import com.diegogmd.filmfollower.ui.components.ContentCard
import com.diegogmd.filmfollower.ui.components.ContentCardUi
import com.diegogmd.filmfollower.ui.components.EmptyContentCard
import com.diegogmd.filmfollower.ui.components.MediaType
import com.diegogmd.filmfollower.ui.components.toCardUiOrNull
import com.diegogmd.filmfollower.ui.theme.FilmTypography
import com.diegogmd.filmfollower.ui.theme.Graphite
import com.diegogmd.filmfollower.ui.theme.Silver

@Composable
fun ListsScreen(modifier: Modifier, navController: NavHostController) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    val lists = remember(refreshTick) {
        getAllContentListData(context)?.map { (name, items) ->
            name to items.mapNotNull { it.toCardUiOrNull(context) }
        }
    }
    var openedListName by remember { mutableStateOf<String?>(null) }

    Column {
        ListsHeader(navController, onAddClick = { showCreateDialog = true })

        if (lists != null) {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(lists, key = { it.first }) { (name, cards) ->
                    //if (cards.isNotEmpty()) {
                    CarouselCard(title = name,
                        itemCount = cards.size,
                        content = cards,
                        navController = navController,
                        //onChanged = { refreshTick++ },
                        onClick = { openedListName = name })
                    //}
                }

            }
        } else {
            EmptyContentCard(modifier, 4)
        }

        if (showCreateDialog) {
            CreateListDialog(onCreate = { name ->
                val ok = ContentList(0, name).insertNewContentList(context)
                if (ok) {
                    refreshTick++
                    showCreateDialog = false
                }
                ok
            }, onDismiss = { showCreateDialog = false })
        }

        openedListName?.let { name ->
            val cards = lists?.firstOrNull { it.first == name }?.second.orEmpty()
            val listId = remember(name, refreshTick) {
                getAllContentList(
                    context,
                    favouriteIncluded = true
                )?.firstOrNull { it.name == name }?.listId
            }

            ListDetailDialog(title = name,
                cards = cards,
                navController = navController,
                canDelete = listId != null && listId != 1,
                onSave = { /* TODO: save modifications */ },
                onDelete = {
                    if (listId != null) {
                        if (listId <= 1) {
                            Toast.makeText(
                                context,
                                "You can't delete favourite lists",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else if (eraseContentList(context, listId) == 1) {
                            openedListName = null
                            refreshTick++
                        }
                    }
                },
                onDismiss = { openedListName = null })
        }
    }
}

@Composable
private fun ListsHeader(navController: NavHostController, onAddClick: () -> Unit) {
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
                .clickable(onClick = onAddClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Back",
                modifier = Modifier.size(32.dp)
            )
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
            }, colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.onSurface)
        ) { Text("Create") }
    }, dismissButton = {
        TextButton(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.onSurface)
        ) { Text("Cancel") }
    })
}

@Composable
private fun ListDetailDialog(
    title: String,
    cards: List<ContentCardUi>,
    navController: NavHostController,
    canDelete: Boolean = false,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var editMode by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Dialog(
        properties = DialogProperties(usePlatformDefaultWidth = false), onDismissRequest = onDismiss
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
                            imageVector = Icons.Default.Close,
                            contentDescription = "Exit",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Text(
                        text = title,
                        fontSize = 32.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = FilmTypography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 72.dp)
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 10.dp)
                            .size(52.dp)
                            .clip(CircleShape)
                            .clickable { editMode = !editMode },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        color = MaterialTheme.colorScheme.primary,
                        thickness = 3.dp
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(cards, key = { "${it.mediaType}-${it.id}" }) { card ->
                        ContentCard(content = card,
                            orientation = true,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { ui ->
                                onDismiss() // Close before exit
                                navController.navigate(
                                    when (ui.mediaType) {
                                        MediaType.Film -> "film/${ui.id}"
                                        MediaType.TvShow -> "show/${ui.id}"
                                    }
                                )
                            })
                    }
                }

                if (editMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onSave()
                                editMode = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface)
                        ) {
                            Text("Save")
                        }

                        if (canDelete) {
                            Button(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface)
                            ) { Text("Delete list") }
                        }
                    }
                }
            }

            if (showDeleteConfirm) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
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
                            )
                        ) { Text("Delete") }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { showDeleteConfirm = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) { Text("Cancel") }
                    }
                )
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