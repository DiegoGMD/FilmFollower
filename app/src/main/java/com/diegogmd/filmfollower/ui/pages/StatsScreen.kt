package com.diegogmd.filmfollower.ui.pages

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.diegogmd.filmfollower.R
import com.diegogmd.filmfollower.model.StatsData
import com.diegogmd.filmfollower.model.getStats
import com.diegogmd.filmfollower.ui.components.ScreenTopBar
import com.diegogmd.filmfollower.ui.components.StatCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun StatsScreen(
    modifier: Modifier,
    navController: NavHostController,
) {
    val context = LocalContext.current
    var stats by remember { mutableStateOf<StatsData?>(null) }
    LaunchedEffect(Unit) { stats = withContext(Dispatchers.IO) { getStats(context) } }

    Column {
        ScreenTopBar(
            title = stringResource(R.string.statistics),
            onBackClick = { navController.popBackStack() }
        )

        stats?.let { s ->
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Row(Modifier.fillMaxWidth()) {
                    StatCard(s.showsWatchlist, "Shows in watchlist", Modifier.weight(1f))
                    StatCard(s.filmsWatchlist, "Films in watchlist", Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth()) {
                    StatCard(s.showsSeen, "Shows seen", Modifier.weight(1f))
                    StatCard(s.filmsSeen, "Films seen", Modifier.weight(1f))
                }
            }
        }
    }
}
