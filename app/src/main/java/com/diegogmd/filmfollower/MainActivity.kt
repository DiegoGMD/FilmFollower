package com.diegogmd.filmfollower

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.diegogmd.filmfollower.data.local.archiveStaleContent
import com.diegogmd.filmfollower.ui.pages.MainScreen
import com.diegogmd.filmfollower.ui.pages.StartScreen
import com.diegogmd.filmfollower.ui.theme.FilmFollowerTheme
import com.diegogmd.filmfollower.util.NotificationHelper
import com.diegogmd.filmfollower.util.NotificationPrefs
import com.diegogmd.filmfollower.util.ReleaseCheckWorker

class MainActivity : AppCompatActivity() {
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted && NotificationPrefs.isEnabled(this)) {
                ReleaseCheckWorker.start(this)
            } else if (!granted) {
                NotificationPrefs.setEnabled(this, false) // user said no -> stay off
                ReleaseCheckWorker.cancel(this)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            //statusBarStyle = SystemBarStyle.dark(MaterialTheme.colorScheme.primaryContainer.toArgb())
        )

        archiveStaleContent(this)

        val enabled = NotificationPrefs.isEnabled(this)
        val missingPermission = Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED

        if (enabled && missingPermission) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (enabled) {
            ReleaseCheckWorker.start(this)
        }

        setContent {
            FilmFollowerTheme {
                val rootNavController = rememberNavController()
                val startDestination = remember {
                    if (SecureStorage.hasCredentials(applicationContext)) "Main" else "Start"
                }

                Box (Modifier.fillMaxSize()) {
                    NavHost(navController = rootNavController,
                        startDestination = startDestination,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable("Start") {
                            StartScreen(modifier = Modifier.fillMaxSize(), navController = rootNavController)
                        }
                        composable("Main") {
                            MainScreen()
                        }
                    }

                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .windowInsetsTopHeight(WindowInsets.statusBars)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    )
                }
            }
        }
    }
}