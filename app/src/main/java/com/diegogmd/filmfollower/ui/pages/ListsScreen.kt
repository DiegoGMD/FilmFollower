package com.diegogmd.filmfollower.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.diegogmd.filmfollower.R
import com.diegogmd.filmfollower.model.ContentList
import com.diegogmd.filmfollower.model.getAllContentListData
import com.diegogmd.filmfollower.ui.components.EmptyContentCard
import com.diegogmd.filmfollower.ui.components.toCardUiOrNull
import com.diegogmd.filmfollower.ui.theme.DarkCoffee
import com.diegogmd.filmfollower.ui.theme.FilmTypography
import com.diegogmd.filmfollower.ui.theme.OliveWood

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

    Column {
        ListsHeader(navController, onAddClick = { showCreateDialog = true })

        if (lists != null) {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(lists, key = { it.first }) { (name, cards) ->
                    //if (cards.isNotEmpty()) {
                    CarouselSection(
                        title = name,
                        itemCount = cards.size,
                        content = cards,
                        navController = navController
                    ) { refreshTick++ }
                    //}
                }

            }
        } else {
            EmptyContentCard(modifier, 4)
        }

        if (showCreateDialog) {
            CreateListDialog(
                onCreate = { name ->
                    val ok = ContentList(0, name).insertNewContentList(context)
                    if (ok) {
                        refreshTick++
                        showCreateDialog = false
                    }
                    ok
                },
                onDismiss = { showCreateDialog = false }
            )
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
    onCreate: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New list") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    error = null
                },
                isError = error != null,
                label = { Text("List name") },
                supportingText = {
                    error?.let { Text(it, color = Color.Red) }
                },
                modifier = Modifier
                    .fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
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
        }
    )
}

@Composable
@Preview(showBackground = true)
fun ListsScreenPreview() {
    ListsScreen(
        modifier = Modifier,
        navController = rememberNavController()
    )
}