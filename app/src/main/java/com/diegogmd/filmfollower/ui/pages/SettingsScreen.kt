package com.diegogmd.filmfollower.ui.pages

import android.app.Activity
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import androidx.core.view.WindowCompat
import com.diegogmd.filmfollower.R
import com.diegogmd.filmfollower.SecureStorage
import com.diegogmd.filmfollower.data.local.DatabaseBackupManager
import com.diegogmd.filmfollower.model.updateListsAuthor
import com.diegogmd.filmfollower.ui.components.ScreenTopBar
import com.diegogmd.filmfollower.ui.theme.Black
import com.diegogmd.filmfollower.ui.theme.BrightGold
import com.diegogmd.filmfollower.ui.theme.CarbonBlack
import com.diegogmd.filmfollower.ui.theme.SlateGrey
import com.diegogmd.filmfollower.ui.theme.DarkCoffee
import com.diegogmd.filmfollower.ui.theme.FilmTypography
import com.diegogmd.filmfollower.ui.theme.GoldenApricot
import com.diegogmd.filmfollower.ui.theme.Graphite
import com.diegogmd.filmfollower.ui.theme.Gunmetal
import com.diegogmd.filmfollower.ui.theme.JetBlack
import com.diegogmd.filmfollower.ui.theme.LightCaramel
import com.diegogmd.filmfollower.ui.theme.PinkMist
import com.diegogmd.filmfollower.ui.theme.RosePunch
import com.diegogmd.filmfollower.ui.theme.ScarletRush
import com.diegogmd.filmfollower.ui.theme.Silver
import com.diegogmd.filmfollower.ui.theme.ThemeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * One entry of the theme carousel.
 *
 * [previewRes] is a screenshot of the app in that theme (drop the PNGs in res/drawable,
 * e.g. R.drawable.theme_coffee). While it is null, a small drawn placeholder is shown
 * using [placeholderBackground] / [placeholderAccent].
 */

data class ThemeOption(
    val id: Int,
    val name: String,
    @DrawableRes val previewRes: Int? = null,
    val placeholderBackground: Color = DarkCoffee,
    val placeholderAccent: Color = LightCaramel
)

// TODO: replace with your real screenshots.
private val themeOptions = listOf(
    ThemeOption(0, "OldFilm", previewRes = R.drawable.theme_preview_oldfilm, DarkCoffee, LightCaramel),
    ThemeOption(1, "OldFilm B&W", previewRes = R.drawable.theme_preview_oldfilmbw, Graphite, Silver),
//    ThemeOption(2, "Yellow", previewRes = null, GoldenApricot, BrightGold),
//    ThemeOption(3, "Blue", previewRes = null, BrilliantAzure, FrozenLake),
//    ThemeOption(4, "Red", previewRes = null, RichMahogany, BurntPeach),
//    ThemeOption(5, "Green", previewRes = null, Evergreen, MintLeaf),
//    ThemeOption(6, "Pink", previewRes = null, PinkMist, RosePunch),
//    ThemeOption(7, "Purple", previewRes = null, DarkAmethyst, BrightLavender),
    ThemeOption(8, "Darkness", previewRes = R.drawable.theme_preview_darkness, Black, Gunmetal),
    ThemeOption(9, "Cold Blue", previewRes = R.drawable.theme_preview_coldblue, JetBlack, SlateGrey),
//    ThemeOption(10, "Red Hacker", previewRes = null, Black, ScarletRush),
    ThemeOption(11, "Movie Time", previewRes = R.drawable.theme_preview_movietime, Black, BrightGold),
)

data class LanguageOption(val tag: String, val label: String)

@Composable
fun SettingsScreen(
    modifier: Modifier,
    onBackClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    var username by remember { mutableStateOf(SecureStorage.getUsername(context).orEmpty()) }
    var usernameError by remember { mutableStateOf(false) }

    var apiToken by remember { mutableStateOf(SecureStorage.getApiReadAccessToken(context).orEmpty()) }
    var apiTokenError by remember { mutableStateOf(false) }
    var showToken by remember { mutableStateOf(false) }

    val selectedThemeId = ThemeManager.themeId
    val selectedTheme = themeOptions.first { it.id == selectedThemeId }
    var showPreviews by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val backupManager = remember { DatabaseBackupManager(context.applicationContext) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        pendingImportUri = uri // null if the user cancelled
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val success = withContext(Dispatchers.IO) {
                    backupManager.exportDatabase(uri)
                }
                Toast.makeText(
                    context,
                    if (success) R.string.backup_message_saved else
                        R.string.backup_message_failed,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(Unit) {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)

            // remember what the theme/other screens had
            val prevStatus = window.statusBarColor
            val prevNav = window.navigationBarColor
            val prevLightStatus = controller.isAppearanceLightStatusBars
            val prevLightNav = controller.isAppearanceLightNavigationBars

            window.statusBarColor = CarbonBlack.toArgb()
            window.navigationBarColor = CarbonBlack.toArgb()
            controller.isAppearanceLightStatusBars = false // light icons on dark bg
            controller.isAppearanceLightNavigationBars = false
            if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false

            onDispose {
                // restore when leaving SettingsScreen
                window.statusBarColor = prevStatus
                window.navigationBarColor = prevNav
                controller.isAppearanceLightStatusBars = prevLightStatus
                controller.isAppearanceLightNavigationBars = prevLightNav
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CarbonBlack)
    ) {
        ScreenTopBar(
            title = stringResource(R.string.settings),
            onBackClick = onBackClick,
            containerColor = CarbonBlack,
            contentColor = Silver
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {

        Spacer(Modifier.height(16.dp))

        // ---------- Account ----------
        ScreenSection(label = stringResource(R.string.account)) {
            SettingsFieldRow(
                title = stringResource(R.string.username),
                value = username,
                onValueChange = {
                    username = it
                    usernameError = it.isBlank()
                },
                isError = usernameError,
                errorText = stringResource(R.string.textfield_error),
                imeAction = ImeAction.Next,
                saveLabel = stringResource(id = R.string.save_button),
                onSave = {
                    val valid = username.isNotBlank()
                    usernameError = !valid
                    if (valid) {
                        val oldName = SecureStorage.getUsername(context).orEmpty()
                        val newName = username.trim()
                        if (newName != oldName) {
                            SecureStorage.changeUsername(context, newName)
                            updateListsAuthor(context, oldName, newName)
                        }
                    }
                }
            )
        }

        Spacer(Modifier.height(16.dp))

        // ---------- Data source ----------
        ScreenSection(label = stringResource(R.string.data_source)) {
            SettingsFieldRow(
                title = stringResource(R.string.arat_text),
                supporting = stringResource(R.string.arat_support_text),
                value = apiToken,
                onValueChange = {
                    apiToken = it
                    apiTokenError = it.isBlank()
                },
                isError = apiTokenError,
                errorText = stringResource(R.string.textfield_error),
                imeAction = ImeAction.Done,
                keyboardType = KeyboardType.Password,
                visualTransformation = if (showToken) VisualTransformation.None
                else PasswordVisualTransformation(),
                trailing = {
                    TextButton(onClick = { showToken = !showToken }) {
                        Text(
                            if (showToken) stringResource(R.string.hide) else stringResource(R.string.show),
                            color = Silver
                        )
                    }
                },
                saveLabel = stringResource(id = R.string.save_button),
                onSave = {
                    val valid = apiToken.isNotBlank()
                    apiTokenError = !valid
                    if (valid) {
                        SecureStorage.changeApiReadAccessToken(context, apiToken.trim())
                    }
                }
            )
        }

        Spacer(Modifier.height(16.dp))

        // ---------- Appearance ----------
        ScreenSection(label = stringResource(R.string.appearance)) {
            LanguageRow()
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.theme), fontSize = 20.sp, color = Silver)
                    Text(
                        text = selectedTheme.name,
                        fontSize = 14.sp,
                        color = Silver.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = { showPreviews = true },
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Silver,
                        contentColor = Graphite
                    )
                ) {
                    Text(stringResource(id = R.string.choose_button), fontSize = 16.sp)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- Import/Export Data ----------
        ScreenSection(label = stringResource(R.string.import_export_data)) {
            Text(stringResource(R.string.backup), fontSize = 20.sp, color = Silver)
            Text(
                text = stringResource(R.string.backup_support_text),
                fontSize = 14.sp,
                color = Silver.copy(alpha = 0.7f)
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        importLauncher.launch(arrayOf("*/*"))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Silver,
                        contentColor = Graphite
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(stringResource(R.string.import_button), fontSize = 16.sp)
                }

                Button(
                    onClick = {
                        exportLauncher.launch("FilmFollower-backup.sqlite")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Silver,
                        contentColor = Graphite
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(stringResource(R.string.export_button), fontSize = 16.sp)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- Credits ----------
        ScreenSection(label = stringResource(R.string.credits)) {
            // Developer
            Image(
                painter = painterResource(R.drawable.diegogmd_logo),
                contentDescription = "Developer logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(40.dp)
                    .clickable { uriHandler.openUri("https://github.com/DiegoGMD") }
            )
            Spacer(Modifier.height(8.dp))
            Text("DiegoGMD", fontSize = 20.sp, color = Silver)
            Text(
                stringResource(R.string.developer),
                fontSize = 14.sp,
                color = Silver.copy(alpha = 0.7f)
            )

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Gunmetal, thickness = 1.dp)
            Spacer(Modifier.height(16.dp))

            // Data source
            Spacer(Modifier.height(8.dp))
            Image(
                painter = painterResource(R.drawable.tmdb_logo),
                contentDescription = "TMDB logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(32.dp)
                    .clickable { uriHandler.openUri("https://www.themoviedb.org") }
            )
            Spacer(Modifier.height(8.dp))
            Text("The Movie Database", fontSize = 20.sp, color = Silver)
            Text(
                stringResource(R.string.tmdb_support_text),
                fontSize = 14.sp,
                color = Silver.copy(alpha = 0.7f)
            )

            Spacer(Modifier.height(30.dp))

            Text(
                text = stringResource(R.string.disclaimer),
                fontSize = 14.sp,
                lineHeight = 16.sp,
                color = Silver.copy(alpha = 0.7f)
            )
        }

        if (showPreviews) {
            ThemePreviewSheet(
                options = themeOptions,
                selectedId = selectedThemeId,
                onSelect = {
                    ThemeManager.setTheme(context, it)
                },
                onDismiss = { showPreviews = false }
            )
        }

        pendingImportUri?.let { uri ->
            AlertDialog(modifier = Modifier.border(1.dp, Gunmetal, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                onDismissRequest = { pendingImportUri = null },
                containerColor = Graphite,
                titleContentColor = Silver,
                textContentColor = Silver.copy(alpha = 0.7f),
                title = { Text(stringResource(R.string.replace_dialog_title)) },
                text = {
                    Text(stringResource(R.string.replace_dialog_text))
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingImportUri = null
                            scope.launch {
                                val success = withContext(Dispatchers.IO) {
                                    backupManager.importDatabase(uri)
                                }
                                Toast.makeText(
                                    context,
                                    if (success) R.string.replace_dialog_message_restored else R.string.replace_dialog_message_failed,
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }, colors = ButtonDefaults.buttonColors(
                            containerColor = Silver, contentColor = Graphite
                        ), modifier = Modifier.height(48.dp), shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            stringResource(R.string.replace_button), color = Graphite
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { pendingImportUri = null }, colors = ButtonDefaults.buttonColors(
                            containerColor = Silver, contentColor = Graphite
                        ), modifier = Modifier.height(48.dp), shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(stringResource(R.string.cancel_button), color = Graphite)
                    }
                })
        }

        Spacer(Modifier.height(5.dp))
        }
    }
}

@Composable
private fun SettingsHeader(onBackClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
    ) {
        Text(
            text = stringResource(R.string.settings),
            fontSize = 32.sp,
            lineHeight = 32.sp * 1.2f,
            textAlign = TextAlign.Center,
            color = Silver,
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
                .clickable(onClick = onBackClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Silver,
                modifier = Modifier.size(24.dp)
            )
        }

        HorizontalDivider(
            modifier = Modifier.align(Alignment.BottomCenter),
            color = Silver,
            thickness = 3.dp
        )
    }
}

@Composable
private fun ScreenSection(
    label: String,
    bleed: Boolean = false,
    containerColor: Color = Graphite,
    contentColor: Color = Gunmetal,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, contentColor)
    ) {
        Column(modifier = Modifier.padding(vertical = 20.dp)) {
            Text(
                text = label,
                fontSize = 14.sp,
                color = Silver,
                style = FilmTypography.titleMedium,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier.padding(horizontal = if (bleed) 0.dp else 24.dp),
                content = content
            )
        }
    }
}

@Composable
private fun LanguageRow() {
    val languages = listOf(
        LanguageOption("", stringResource(R.string.system_default)), // follow phone
        LanguageOption("en", stringResource(R.string.english_text_label)),
        LanguageOption("es", stringResource(R.string.spanish_text_label)),
        LanguageOption("ca", stringResource(R.string.catalan_text_label))
    )

    var expanded by remember { mutableStateOf(false) }

    val currentTag = AppCompatDelegate.getApplicationLocales().get(0)?.language ?: ""
    val current = languages.firstOrNull { it.tag == currentTag } ?: languages.first()

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.language_text), fontSize = 20.sp, color = Silver)
            Text(
                text = current.label,
                fontSize = 14.sp,
                color = Silver.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box {
            Button(
                onClick = { expanded = true },
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Silver,
                    contentColor = Graphite
                )
            ) {
                Text(stringResource(R.string.choose_button), fontSize = 16.sp)
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = Graphite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Gunmetal)
            ) {
                languages.forEach { lang ->
                    val selected = lang.tag == current.tag
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = lang.label,
                                color = if (selected) Silver else Silver.copy(alpha = 0.7f),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            expanded = false
                            AppCompatDelegate.setApplicationLocales(
                                LocaleListCompat.forLanguageTags(lang.tag)
                            )
                        }
                    )
                }
            }
        }
    }
}

// Horizontally snapping carousel of app screenshots; tapping a card selects that theme.
@Composable
private fun ThemeCarousel(
    options: List<ThemeOption>,
    selectedId: Int,
    onSelect: (Int) -> Unit
) {
    val listState = rememberLazyListState()

    LazyRow(
        state = listState,
        flingBehavior = rememberSnapFlingBehavior(lazyListState = listState),
        contentPadding = PaddingValues(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(options, key = { it.id }) { option ->
            ThemeCard(
                option = option,
                selected = option.id == selectedId,
                onClick = { onSelect(option.id) }
            )
        }
    }
}

@Composable
private fun ThemeCard(
    option: ThemeOption,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else CarbonBlack.copy(alpha = 0.5f),
        label = "themeCardBorder"
    )
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier.width(150.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 20f)
                .clip(shape)
                .border(width = if (selected) 3.dp else 1.dp, color = borderColor, shape = shape)
                .clickable(onClick = onClick)
        ) {
            if (option.previewRes != null) {
                Image(
                    painter = painterResource(option.previewRes),
                    contentDescription = "${option.name} theme preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ThemePlaceholder(option)
            }

            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Graphite),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = option.name,
            fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) Silver else Silver.copy(alpha = 0.7f)
        )
    }
}

// Tiny fake app screen, only used until you add real screenshots.
@Composable
private fun ThemePlaceholder(option: ThemeOption) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(option.placeholderBackground)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth(0.5f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(option.placeholderAccent)
        )
        repeat(3) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(option.placeholderAccent.copy(alpha = 0.2f))
            )
        }
    }
}

// Bottom sheet with the screenshot carousel. Tapping a card selects that theme.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemePreviewSheet(
    options: List<ThemeOption>,
    selectedId: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Graphite,
        contentColor = Silver,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Silver) }
    ) {
        Column(modifier = Modifier
            .navigationBarsPadding()
            .padding(bottom = 16.dp)) {
            Text(
                text = stringResource(R.string.theme_previews),
                fontSize = 24.sp,
                color = Silver,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Text(
                text = stringResource(R.string.theme_previews_support_text),
                fontSize = 14.sp,
                color = Silver.copy(alpha = 0.7f),
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(Modifier.height(16.dp))

            ThemeCarousel(options = options, selectedId = selectedId, onSelect = onSelect)

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(horizontal = 24.dp)
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Silver,
                    contentColor = Graphite
                ),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(stringResource(R.string.done_button), fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun SettingsFieldRow(
    title: String,
    supporting: String? = null,
    value: String,
    onValueChange: (String) -> Unit,
    isError: Boolean,
    errorText: String,
    saveLabel: String,
    onSave: () -> Unit,
    imeAction: ImeAction,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(title, fontSize = 20.sp, color = Silver)
        supporting?.let {
            Text(supporting, fontSize = 14.sp, color = Silver.copy(alpha = 0.7f))
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                isError = isError,
                visualTransformation = visualTransformation,
                trailingIcon = trailing,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Silver,
                    unfocusedTextColor = Silver,
                    errorTextColor = MaterialTheme.colorScheme.error,
                    focusedBorderColor = Silver,
                    unfocusedBorderColor = Silver,
                    errorBorderColor = MaterialTheme.colorScheme.error,
                    cursorColor = Silver,
                    errorCursorColor = MaterialTheme.colorScheme.error,
                    errorSupportingTextColor = MaterialTheme.colorScheme.error
                )
            )

            Button(
                onClick = onSave,
                modifier = Modifier.height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Silver,
                    contentColor = Graphite
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(text = saveLabel, fontSize = 16.sp)
            }
        }

        if (isError) {
            Text(
                text = errorText,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )
        }
    }
}

@Composable
@Preview(showBackground = true)
fun SettingsScreenPreview() {
    SettingsScreen(
        modifier = Modifier,
    )
}