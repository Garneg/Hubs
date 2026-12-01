package com.garnegsoft.hubs.ui.screens.settings

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.Icon
import androidx.compose.material.LocalTextStyle
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Slider
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.glance.LocalContext
import com.garnegsoft.hubs.GoogleFontProvider
import com.garnegsoft.hubs.R
import com.garnegsoft.hubs.api.dataStore.HubsDataStore
import com.garnegsoft.hubs.api.dataStore.collectPreferenceAsState
import com.garnegsoft.hubs.ui.common.BaseTitledDialog
import com.garnegsoft.hubs.ui.common.TitledColumn
import com.garnegsoft.hubs.ui.screens.settings.screens.ArticleScreenSettingsSliderColors
import kotlin.math.round

/**
 * @param onFontFamilyChange Names of font in google font library or null if user want to use system default font
 */
@Composable
fun ArticleSettingsSheetContent(
    modifier: Modifier = Modifier,
    onFontSizeChange: (fontSize: TextUnit) -> Unit,
    onLineHeightChange: (lineHeight: TextUnit) -> Unit,
    onFontFamilyChange: (fontFamily: String?) -> Unit
) {
    val fontFamilyPreference by collectPreferenceAsState(HubsDataStore.Settings.ArticleScreen.FontFamily)
    val preferredLineHeightFactor by collectPreferenceAsState(HubsDataStore.Settings.ArticleScreen.LineHeightFactor)


    val defaultFontSize = MaterialTheme.typography.body1.fontSize.value
    val originalFontSize by collectPreferenceAsState(HubsDataStore.Settings.ArticleScreen.FontSize)
    var fontSize: Float? by remember { mutableStateOf(null) }
    var lineHeightFactor by remember { mutableStateOf(1.5f) }

    val notoSerifGoogle = GoogleFont("Noto Serif")
    val merriweatherGoogle = GoogleFont("Merriweather")
    val ptSansGoogle = GoogleFont("PT Sans")

    val defaultFontFamily = FontFamily.Default
    val notoSerifFamily = FontFamily(Font(notoSerifGoogle, GoogleFontProvider))
    val merriweatherFamily = FontFamily(Font(merriweatherGoogle, GoogleFontProvider))
    val ptSansFamily = FontFamily(Font(ptSansGoogle, GoogleFontProvider))

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
        ) {
            Spacer(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .height(4.dp)
                    .width(32.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colors.onBackground.copy(0.15f))
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            TitledColumn(
                title = "Размер шрифта: ${"%.1f".format(fontSize ?: originalFontSize ?: defaultFontSize)}"
            ) {

                Slider(
                    value = fontSize ?: originalFontSize ?: defaultFontSize,
                    valueRange = 12f..32f,
                    steps = 9,
                    onValueChange = {
                        if (round(it) % 2 == 0f) {
                            fontSize = round(it)
                        }
                    },
                    onValueChangeFinished = {
                        onFontSizeChange(fontSize!!.sp)
                    },
                    colors = ArticleScreenSettingsSliderColors
                )
            }

            val fontsMap = remember {
                mapOf(
                    "Системный" to "",
                    notoSerifGoogle.name to notoSerifGoogle.name,
                    merriweatherGoogle.name to merriweatherGoogle.name,
                    ptSansGoogle.name to ptSansGoogle.name,
                    "Другой..." to ""
                )
            }
            var showSetGoogleFontDialog by remember { mutableStateOf(false) }
            if (showSetGoogleFontDialog) {
                BaseTitledDialog(
                    onDismiss = {
                        showSetGoogleFontDialog = false
                    },
                    title = "Задать другой шрифт (бета)"
                ) {
                    Column {
                        Text(
                            text = "Вы можете указать любой шрифт из открытой библиотеки Google Fonts\n" +
                                    "Имейте ввиду, что некоторые шрифты не поддерживают кириллический набор символов, " +
                                    "в таком случае вместо указанного шрифта будет отображаться установленный в системе\n\n" +
                                    "Просто скопируйте и вставьте название шрифта",
                            fontSize = 14.sp,
                            color = MaterialTheme.colors.onSurface.copy(0.5f),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        var textFieldValue by remember {
                            mutableStateOf(
                                TextFieldValue(
                                    fontFamilyPreference ?: ""
                                )
                            )
                        }
                        TextField(
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)),
                            value = textFieldValue,
                            onValueChange = {
                                textFieldValue = it
                            },
                            keyboardActions = KeyboardActions {
                                onFontFamilyChange(textFieldValue.text)
                                showSetGoogleFontDialog = false
                            },
                            textStyle = LocalTextStyle.current.copy(fontSize = 16.sp),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            shape = RoundedCornerShape(8.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, "https://fonts.google.com/?script=Cyrl".toUri())
//                                context.startActivity(intent)
                            },
                            elevation = null,
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.google_fonts_icon_vectorized),
                                contentDescription = null,
                                tint = Color.Unspecified
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Google Fonts")
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onFontFamilyChange(textFieldValue.text)
                                showSetGoogleFontDialog = false
                            },
                            elevation = null,
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Done,
                                contentDescription = null,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Готово")
                        }


                    }
                }
            }

            SettingsCardItemPicker(
                title = "Шрифт",
                items = fontsMap.keys.toList(),
                pickedItemIndex = if (fontsMap.values.contains(fontFamilyPreference)) {
                    fontsMap.values.indexOf(fontFamilyPreference)
                } else {
                    if (fontFamilyPreference?.length == 0) 0 else fontsMap.keys.size - 1
                },
                onItemPicked = {
                    if (it != fontsMap.keys.size - 1) {
                        onFontFamilyChange(fontsMap.values.elementAtOrNull(it) ?: "")
                    } else {
                        showSetGoogleFontDialog = true
                    }
                }
            )


            preferredLineHeightFactor?.let {
                val lineHeightFactors = remember {
                    mapOf("1.3" to 1.3f, "1.5" to 1.5f, "1.7" to 1.7f)
                }
                SettingsCardItemPicker(
                    title = "Межстрочный интервал",
                    items = lineHeightFactors.keys.toList(),
                    pickedItemIndex = lineHeightFactors.values.indexOf(preferredLineHeightFactor),
                    onItemPicked = {
                        lineHeightFactors.values.elementAtOrNull(it)?.let {
                            onLineHeightChange(it.em)
                        }
                    }
                )
            }
        }

    }
}