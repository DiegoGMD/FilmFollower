package com.diegogmd.filmfollower.ui.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.diegogmd.filmfollower.R
import com.diegogmd.filmfollower.SecureStorage
import com.diegogmd.filmfollower.data.local.FilmFillowerDatabase
import com.diegogmd.filmfollower.ui.theme.DarkCoffee
import com.diegogmd.filmfollower.ui.theme.FilmTypography
import com.diegogmd.filmfollower.ui.theme.LightCaramel
import com.diegogmd.filmfollower.ui.theme.OliveWood

@Composable
fun StartScreen(modifier: Modifier, navController: NavHostController) {
    val context = LocalContext.current
    var username by remember { mutableStateOf("") }
    val (usernameError, setUsernameError) = remember { mutableStateOf(false) }
    var apiReadAccessToken by remember { mutableStateOf("") }
    val (apiReadAccessTokenError, setApiReadAccessTokenError) = remember { mutableStateOf(false) }

    val linkText = buildAnnotatedString {
        append(stringResource(id = R.string.token_info_1))
        withLink(
            LinkAnnotation.Url(
                url = "https://www.themoviedb.org/",
                styles = TextLinkStyles(
                    style = SpanStyle(
                        color = DarkCoffee,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline
                    )
                )
            )
        ) {
            append("TMDB")
        }
        append(stringResource(id = R.string.token_info_2))
    }

    val CourierPrimeFont = FontFamily(
        Font(R.font.courierprime_bold)
    )

    Wallpaper()

    Box(
        modifier = Modifier.fillMaxSize()
        //.background(DarkCoffee.copy(alpha = 0.3f))
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(25.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "FilmFollower",
            color = DarkCoffee,
            textAlign = TextAlign.Center,
            style = FilmTypography.titleMedium,
            fontSize = 45.sp
        )
        Spacer(modifier = Modifier.size(10.dp))
        Text(
            text = stringResource(id = R.string.welcome_text),
            color = DarkCoffee,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 20.dp),
            lineHeight = 20.sp
        )
        Spacer(modifier = Modifier.size(10.dp))
        OutlinedTextField(
            value = username,
            onValueChange = {
                username = it
                setUsernameError(it.isEmpty())
            },
            isError = usernameError,
            label = {
                Text(
                    text = stringResource(id = R.string.username),
                    color = if (usernameError) Color.Red else if (username.isNotEmpty()) DarkCoffee else OliveWood
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 30.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Next
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DarkCoffee,
                unfocusedBorderColor = OliveWood,
                errorBorderColor = Color.Red,
                focusedLabelColor = DarkCoffee,
                unfocusedLabelColor = OliveWood,
                cursorColor = DarkCoffee,
                errorTextColor = Color.Red
            ),
            textStyle = TextStyle(color = DarkCoffee)
        )
        Spacer(modifier = Modifier.size(10.dp))
        OutlinedTextField(
            value = apiReadAccessToken,
            onValueChange = {
                apiReadAccessToken = it
                setApiReadAccessTokenError(it.isEmpty())
            },
            isError = apiReadAccessTokenError,
            label = {
                Text(
                    text = stringResource(id = R.string.arat_text),
                    color = if (usernameError) Color.Red else if (username.isNotEmpty()) DarkCoffee else OliveWood
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 30.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Done
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DarkCoffee,
                unfocusedBorderColor = OliveWood,
                errorBorderColor = Color.Red,
                focusedLabelColor = DarkCoffee,
                unfocusedLabelColor = OliveWood,
                cursorColor = DarkCoffee,
                errorTextColor = Color.Red
            ),
            textStyle = TextStyle(color = DarkCoffee)
        )
        Spacer(modifier = Modifier.size(20.dp))
        Button(
            onClick = {
                val validUser = username.isNotBlank()
                val validKey = apiReadAccessToken.isNotBlank()
                setUsernameError(!validUser)
                setApiReadAccessTokenError(!validKey)

                if (validUser && validKey) {
                    val cleanUser = username.trim()
                    SecureStorage.saveCredentials(context, cleanUser, apiReadAccessToken.trim())
                    FilmFillowerDatabase.getInstance(context).updateFavouritesAuthor(cleanUser)
                    navController.navigate("Main") { popUpTo("Start") { inclusive = true } }
                }
            },
            modifier = Modifier
                .width(150.dp)
                .height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = DarkCoffee, contentColor = LightCaramel
            ),
            shape = RoundedCornerShape(24.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
        ) {
            Text(
                text = stringResource(id = R.string.save_button),
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                fontFamily = CourierPrimeFont
            )
        }
        Spacer(modifier = Modifier.size(20.dp))

        Text(
            text = linkText,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            lineHeight = 16.sp,
            color = DarkCoffee.copy(alpha = 0.7f)
        )
    }
}

@Composable
fun Wallpaper() {
    Image(
        painter = painterResource(id = R.drawable.filmfollower_wallpaper),
        contentDescription = "background image",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
@Preview(showBackground = true)
fun StartScreenPreview() {
    val navController = NavHostController(LocalContext.current)
    StartScreen(
        modifier = Modifier, navController = navController
    )
}