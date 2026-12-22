package com.diegogmd.filmfollower.ui.pages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.diegogmd.filmfollower.R
import com.diegogmd.filmfollower.model.Film
import com.diegogmd.filmfollower.model.getAllFilmStatus
import com.diegogmd.filmfollower.ui.components.CardType
import com.diegogmd.filmfollower.ui.components.ContentCard
import com.diegogmd.filmfollower.ui.components.EmptyContentCard
import com.diegogmd.filmfollower.ui.theme.FilmTypography

@Composable
fun FilmsScreen(modifier: Modifier, navController: NavHostController) {
    val tabs = listOf(R.string.watch_list, R.string.upcoming)
    var selectedTab by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = stringResource(id = title),
                            style = FilmTypography.labelMedium
                        )
                    }
                )
            }
        }

        var refreshTick by remember { mutableIntStateOf(0) }
        val watchlistedReleasedFilms =
            remember(refreshTick) { getAllFilmStatus(context, "watchlist", 1) }
        val watchlistedUpcomingFilms =
            remember(refreshTick) { getAllFilmStatus(context, "watchlist", 0) }
        val archivedReleasedFilms =
            remember(refreshTick) { getAllFilmStatus(context, "archived", 1) }

        when (selectedTab) {
            0 -> if (watchlistedReleasedFilms != null) {
                FilmList(
                    Modifier.weight(1f),
                    films = watchlistedReleasedFilms,
                    archivedFilms = archivedReleasedFilms,
                    navController,
                    onChanged = { refreshTick++ }
                )
            } else {
                EmptyContentCard(modifier, 1)
            }

            1 -> if (watchlistedUpcomingFilms != null) {
                FilmList(
                    Modifier.weight(1f),
                    films = watchlistedUpcomingFilms,
                    archivedFilms = null,
                    navController,
                    onChanged = { refreshTick++ }
                )
            } else {
                EmptyContentCard(modifier, 1)
            }
        }
    }
}

@Composable
private fun FilmList(
    modifier: Modifier,
    films: List<Film>,
    archivedFilms: List<Film>? = null,
    navController: NavHostController,
    onChanged: () -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth()
    ) {
        items(films, key = { it.filmId }) { film ->
            ContentCard(
                content = film,
                cardType = CardType.SEEN_TOGGLE,
                onClick = { item -> navController.navigate("film/${film.filmId}") },
                onChanged = onChanged
            )
        }

        if(!archivedFilms.isNullOrEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.archived_films),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    HorizontalDivider(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            items(archivedFilms, key = { it.filmId }) { film ->
                ContentCard(
                    content = film,
                    cardType = CardType.SEEN_TOGGLE,
                    onClick = { item -> navController.navigate("film/${film.filmId}") },
                    onChanged = onChanged
                )
            }
        }
    }
}

@Composable
@Preview(showBackground = true)
fun FilmsScreenPreview() {
    val navController = NavHostController(LocalContext.current)
    FilmsScreen(
        modifier = Modifier,
        navController = navController
    )
}