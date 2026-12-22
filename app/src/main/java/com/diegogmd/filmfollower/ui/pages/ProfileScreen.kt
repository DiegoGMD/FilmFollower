package com.diegogmd.filmfollower.ui.pages

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.diegogmd.filmfollower.R
import com.diegogmd.filmfollower.SecureStorage
import com.diegogmd.filmfollower.model.getAllFavouriteFilms
import com.diegogmd.filmfollower.model.getAllFavouriteTvShows
import com.diegogmd.filmfollower.model.getAllFilmStatus
import com.diegogmd.filmfollower.model.getAllTvShowStatus
import com.diegogmd.filmfollower.model.getRecentlySeenFilms
import com.diegogmd.filmfollower.model.getRecentlyWatchedTvShows
import com.diegogmd.filmfollower.ui.components.CarouselCard
import com.diegogmd.filmfollower.ui.components.ScreenTopBar
import com.diegogmd.filmfollower.ui.components.toCardUi
import com.diegogmd.filmfollower.ui.theme.FilmTypography
import com.diegogmd.filmfollower.util.NotificationPrefs
import com.diegogmd.filmfollower.util.ReleaseCheckWorker
import com.diegogmd.filmfollower.util.debugTestEpisodeNotifications
import com.diegogmd.filmfollower.util.debugTestFilmNotifications

@Composable
fun ProfileScreen(modifier: Modifier, navController: NavHostController) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val lastSeenContent = remember(refreshTick) {
        val films = getRecentlySeenFilms(context)
            .map { it.watchedDate.toString() to it.toCardUi() }
        val shows = getRecentlyWatchedTvShows(context)
            .map { (show, date) -> date to show.toCardUi() }

        (films + shows)
            .sortedByDescending { it.first }   // ISO dates sort correctly as strings
            .take(20)
            .map { it.second }
            .ifEmpty { null }
    }
    val favouriteFilms =
        remember(refreshTick) { getAllFavouriteFilms(context)?.map { it.toCardUi() } }
    val favouriteShows =
        remember(refreshTick) { getAllFavouriteTvShows(context)?.map { it.toCardUi() } }
    val seenFilms =
        remember(refreshTick) { getAllFilmStatus(context, "seen")?.map { it.toCardUi() } }
    val seenShows =
        remember(refreshTick) { getAllTvShowStatus(context, "completed")?.map { it.toCardUi() } }
    var openedSection by remember { mutableStateOf<String?>(null) }

    Column {
        SecureStorage.getUsername(context)?.let { ProfileHeader(it, navController, context) }

        LazyColumn(modifier = Modifier.weight(1f)) {
            if (lastSeenContent != null) {
                item {
                    CarouselCard(
                        title = stringResource(R.string.last_seen),
                        itemCount = lastSeenContent.count(),
                        content = lastSeenContent,
                        navController = navController,
                        onChanged = { refreshTick++ },
                        onClick = { openedSection = "Last Seen" }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    NavigationCard(
                        label = stringResource(R.string.statistics), modifier = Modifier.weight(1f)
                    ) { navController.navigate("StatsScreen") }

                    NavigationCard(
                        label = stringResource(R.string.lists), modifier = Modifier.weight(1f)
                    ) { navController.navigate("ListsScreen") }
                }
            }

            if (favouriteFilms != null) {
                item {
                    CarouselCard(
                        title = stringResource(R.string.favourite_films),
                        itemCount = favouriteFilms.count(),
                        content = favouriteFilms,
                        navController = navController,
                        onChanged = { refreshTick++ },
                        onClick = { openedSection = "Favourite Films" }
                    )
                }
            }
            if (favouriteShows != null) {
                item {
                    CarouselCard(
                        title = stringResource(R.string.favourite_shows),
                        itemCount = favouriteShows.count(),
                        content = favouriteShows,
                        navController = navController,
                        onChanged = { refreshTick++ },
                        onClick = { openedSection = "Favourite Tv Shows" }
                    )
                }
            }
            if (seenFilms != null) {
                item {
                    CarouselCard(
                        title = stringResource(R.string.seen_films),
                        itemCount = seenFilms.count(),
                        content = seenFilms,
                        navController = navController,
                        onChanged = { refreshTick++ },
                        onClick = { openedSection = "Seen Films" }
                    )
                }
            }
            if (seenShows != null) {
                item {
                    CarouselCard(
                        title = stringResource(R.string.seen_shows),
                        itemCount = seenShows.count(),
                        content = seenShows,
                        navController = navController,
                        onChanged = { refreshTick++ },
                        onClick = { openedSection = "Seen Tv Shows" }
                    )
                }
            }
        }

        openedSection?.let { title ->
            val cards = when (title) {
                "Last Seen" -> lastSeenContent
                "Favourite Films" -> favouriteFilms
                "Favourite Tv Shows" -> favouriteShows
                "Seen Films" -> seenFilms
                "Seen Tv Shows" -> seenShows
                else -> null
            }.orEmpty()

            ListDetailDialog(
                title = title,
                author = null,
                cards = cards,
                navController = navController,
                onDismiss = { openedSection = null }
            )
        }
    }
}

@Composable
fun NavigationCard(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceContainer),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, fontSize = 16.sp)
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Go to $label",
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ProfileHeader(
    username: String,
    navController: NavHostController,
    context: Context,
) {
    val activity = context as? Activity
    val systemAllows = { NotificationManagerCompat.from(context).areNotificationsEnabled() }

    var notificationsOn by remember {
        mutableStateOf(NotificationPrefs.isEnabled(context) && systemAllows())
    }

    val turnOn = {
        NotificationPrefs.setEnabled(context, true)
        notificationsOn = true
        ReleaseCheckWorker.start(context)
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) turnOn() }

    ScreenTopBar(
        title = username,
        titleMaxLines = 3
    ) {
        // Notification (left)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 10.dp)
                .size(52.dp)
                .clip(CircleShape)
                .clickable {
                    when {
                        notificationsOn -> { // turn off
                            notificationsOn = false
                            NotificationPrefs.setEnabled(context, false)
                            ReleaseCheckWorker.cancel(context)
                        }

                        systemAllows() -> turnOn()
                        Build.VERSION.SDK_INT >= 33 && activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                            activity, Manifest.permission.POST_NOTIFICATIONS
                        ) -> launcher.launch(Manifest.permission.POST_NOTIFICATIONS)

                        else -> context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(
                                    Settings.EXTRA_APP_PACKAGE,
                                    context.packageName
                                )
                        )
                    }

                    if (notificationsOn) { // notifications on
                        debugTestFilmNotifications(context, filmId = 11)
                        debugTestEpisodeNotifications(context, showId = 31911)
                        Toast
                            .makeText(
                                context, R.string.notifications_on, Toast.LENGTH_SHORT
                            )
                            .show()
                    } else if (!notificationsOn) { // notifications off
                        Toast
                            .makeText(
                                context, R.string.notifications_off, Toast.LENGTH_SHORT
                            )
                            .show()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_notification_24px),
                contentDescription = "Notifications",
                tint = if (notificationsOn) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(32.dp)
            )
        }

        // Settings (right)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .size(52.dp)
                .clip(CircleShape)
                .clickable { navController.navigate("SettingsScreen") },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Settings",
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
@Preview(showBackground = true)
fun ProfileScreenPreview() {
    ProfileScreen(
        modifier = Modifier,
        navController = rememberNavController()
    )
}