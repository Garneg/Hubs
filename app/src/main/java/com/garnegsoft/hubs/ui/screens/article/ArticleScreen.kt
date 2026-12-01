package com.garnegsoft.hubs.ui.screens.article

import android.content.Intent
import android.util.Log
import androidx.activity.compose.LocalActivity
import androidx.collection.intIntMapOf
import androidx.compose.animation.*
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Share
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.ui.compose.state.rememberPlayPauseButtonState
import androidx.room.util.TableInfo
import com.garnegsoft.hubs.GoogleFontProvider
import com.garnegsoft.hubs.R
import com.garnegsoft.hubs.api.dataStore.AuthDataController
import com.garnegsoft.hubs.api.dataStore.HubsDataStore
import com.garnegsoft.hubs.api.dataStore.LastReadArticleController
import com.garnegsoft.hubs.api.dataStore.collectPreferenceAsState
import com.garnegsoft.hubs.api.history.HistoryController
import com.garnegsoft.hubs.api.tts.LocalMediaController
import com.garnegsoft.hubs.api.tts.toArticleMetadata
import com.garnegsoft.hubs.ui.common.HubsTopAppBar
import kotlinx.coroutines.delay
import com.garnegsoft.hubs.ui.common.BaseMenuContainer
import com.garnegsoft.hubs.ui.common.MenuItem
import com.garnegsoft.hubs.ui.common.PlayerDialog
import com.garnegsoft.hubs.ui.common.PlayerSnackbar
import com.garnegsoft.hubs.ui.screens.settings.ArticleSettingsSheetContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import kotlin.math.roundToInt


@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArticleScreen(
    modifier: Modifier = Modifier,
    articleId: Int,
    onBackButtonClicked: () -> Unit,
    onCommentsClick: () -> Unit,
    onAuthorClick: (alias: String) -> Unit,
    onHubClick: (alias: String) -> Unit,
    onCompanyClick: (alias: String) -> Unit,
    onViewImageRequest: (url: String) -> Unit,
    onArticleClick: (id: Int) -> Unit,
    navigationTransition: Transition<EnterExitState>,
    viewModelStoreOwner: ViewModelStoreOwner,
    lastRead: Boolean = false
) {
    val context = LocalContext.current
    var ttsMediaController by remember { mutableStateOf<MediaController?>(null) }

    val activity = LocalActivity.current
    val userAuthenticated by AuthDataController.isAuthorizedFlow(context).collectAsState(false)
    val fontSizePreference by collectPreferenceAsState(HubsDataStore.Settings.ArticleScreen.FontSize)
    var fontSize by rememberSaveable { mutableStateOf<Float?>(null) }

    val lastReadArticlePosition by collectPreferenceAsState(HubsDataStore.LastRead.LastArticleReadPosition)

    val lineHeightPreference by collectPreferenceAsState(HubsDataStore.Settings.ArticleScreen.LineHeightFactor)
    var lineHeight by rememberSaveable { mutableStateOf<Float?>(null) }
    val fontFamilyPreference by collectPreferenceAsState(HubsDataStore.Settings.ArticleScreen.FontFamily)


    val viewModel = viewModel<ArticleScreenViewModel>(viewModelStoreOwner)
    val article by viewModel.article.observeAsState()
    val company by viewModel.company.observeAsState()

    var revealArticleContent by rememberSaveable { mutableStateOf(false) }

    var firstVisibleItemIndex by rememberSaveable { mutableIntStateOf(0) }
    var firstVisibleItemOffset by rememberSaveable { mutableIntStateOf(0) }

    val lazyListState = rememberSaveable(saver = LazyListState.Saver) {
        LazyListState(firstVisibleItemIndex, firstVisibleItemOffset)
    }

    Log.i("LAZYLISTSTATE", firstVisibleItemIndex.toString())

    // cache
    LifecycleEventEffect(event = Lifecycle.Event.ON_PAUSE) {
        firstVisibleItemIndex = lazyListState.firstVisibleItemIndex
        firstVisibleItemOffset = lazyListState.firstVisibleItemScrollOffset
    }

    LaunchedEffect(lazyListState.layoutInfo.totalItemsCount) {
        if (lazyListState.layoutInfo.totalItemsCount > 0 && lazyListState.firstVisibleItemIndex == 0 && firstVisibleItemIndex > 0) {
            lazyListState.scrollToItem(firstVisibleItemIndex, firstVisibleItemOffset)
            revealArticleContent = true
        }
    }

    LaunchedEffect(lazyListState.firstVisibleItemIndex) {
        val position = lazyListState.firstVisibleItemIndex
        withContext(Dispatchers.IO) {
            delay(4000)
            if (position != lazyListState.firstVisibleItemIndex || position == lastReadArticlePosition) {
                Log.e(
                    "LAZYLISTSTATE",
                    "Cancel coroutine scope jobs because value changed witin 700ms or it's been already wrote"
                )
                this.cancel()

            }
            Log.i(
                "lazyliststate",
                "Wrote a current position to memory: ${lazyListState.firstVisibleItemIndex}"
            )
            HubsDataStore.LastRead.LastArticleReadPosition.edit(
                context,
                lazyListState.firstVisibleItemIndex
            )
        }
    }

    var showPlayerDialog by remember { mutableStateOf(false) }
//    TtsTestDialog(showTtsDialog, {showTtsDialog = false}, binder = ttsBinder, mediaController = LocalMediaController.current)

    val mediaController = LocalMediaController.current
    mediaController?.let {
        PlayerDialog(
            show = showPlayerDialog,
            onDismissRequest = { showPlayerDialog = false },
            mediaController = mediaController.value,
            onTitleClick = {},
            onAuthorClick = { onAuthorClick(mediaController.value!!.mediaMetadata.toArticleMetadata().author) },
            article = article,
            onCurrentPlayingClick = { onArticleClick(mediaController.value!!.mediaMetadata.toArticleMetadata().articleId) }
        )
    }

    LaunchedEffect(key1 = Unit, block = {
        if (!viewModel.article.isInitialized) {
            viewModel.loadArticle(articleId)
        }
        if (!viewModel.mostReadingArticles.isInitialized) {
            viewModel.loadMostReading()
        }
    })
    // cache
    LaunchedEffect(fontSizePreference) {
        if (fontSizePreference != null && fontSize != fontSizePreference) {
            fontSize = fontSizePreference
        }
    }
    // cache :(
    LaunchedEffect(lineHeightPreference) {
        if (lineHeightPreference != null && lineHeight != lineHeightPreference) {
            lineHeight = lineHeightPreference
        }
    }


    val shareIntent = remember(article?.title) {
        val sendIntent = Intent(Intent.ACTION_SEND)

        sendIntent.putExtra(
            Intent.EXTRA_TEXT,
            "${article?.title ?: ""} — https://habr.com/p/${articleId}/"
        )
        sendIntent.setType("text/plain")
        Intent.createChooser(sendIntent, null)
    }
    val articleSaved by viewModel.articleExists(LocalContext.current, articleId)
        .collectAsState(false)
    var articleContentParsed by rememberSaveable {
        mutableStateOf(false)
    }
    val bottomSheetState = rememberModalBottomSheetState(initialValue = ModalBottomSheetValue.Hidden, skipHalfExpanded = true)
    ModalBottomSheetLayout(
        sheetState = bottomSheetState,
        sheetContent = {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 100.dp)
            ) {
                ArticleSettingsSheetContent(
                    onFontSizeChange = { fontSize = it.value },
                    onLineHeightChange = {},
                    onFontFamilyChange = {}
                )
            }
        },
        scrimColor = Color.Black.copy(0.5f)
    ) {
        Scaffold(
            modifier = modifier,
            topBar = {
                HubsTopAppBar(
                    title = { Text(text = "Публикация") },
                    elevation = 0.dp,
                    navigationIcon = {
                        IconButton(onClick = { onBackButtonClicked() }) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "")
                        }
                    },
                    actions = {
                        var showMoreMenu by remember { mutableStateOf(false) }

                        val showMoreTransition = updateTransition(showMoreMenu)
                        val showMoreMenuAlphaAnimated by showMoreTransition.animateFloat(
                            { tween(durationMillis = 150) }
                        ) {
                            if (it) 1f else 0f
                        }
                        val showMoreMenuScaleAnimated by showMoreTransition.animateFloat(
                            { tween(durationMillis = 150) }
                        ) {
                            if (it) 1f else 0.9f
                        }
                        val showMoreMenuOffsetAnimated by showMoreTransition.animateDp(
                            { tween(durationMillis = 150) }
                        ) {
                            if (it) 0.dp else (0).dp
                        }

                        Box {

                            IconButton(
                                onClick = { showMoreMenu = true }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "more"
                                )
                            }
                            if (showMoreMenu || showMoreTransition.currentState) {
                                Popup(
                                    properties = PopupProperties(
                                        focusable = true,
                                        dismissOnBackPress = true,
                                        dismissOnClickOutside = true
                                    ),
                                    popupPositionProvider = object : PopupPositionProvider {
                                        override fun calculatePosition(
                                            anchorBounds: IntRect,
                                            windowSize: IntSize,
                                            layoutDirection: LayoutDirection,
                                            popupContentSize: IntSize
                                        ): IntOffset {
                                            return IntOffset(
                                                x = anchorBounds.right,
                                                y = anchorBounds.bottom
                                            )
                                        }

                                    },
                                    onDismissRequest = { showMoreMenu = false }
                                ) {
                                    BaseMenuContainer(
                                        modifier = Modifier
                                            .graphicsLayer {
                                                alpha = showMoreMenuAlphaAnimated
//                                            translationX = (((1f - showMoreMenuScaleAnimated) * size.width))
                                                translationY =
                                                    showMoreMenuOffsetAnimated.toPx() - (((1f - showMoreMenuScaleAnimated) * (size.height - 32.dp.toPx())))
                                                scaleY = showMoreMenuScaleAnimated
//                                            scaleX = showMoreMenuScaleAnimated
                                            }
                                    ) {
                                        MenuItem(
                                            title = "Поделиться",
                                            icon = {
                                                Icon(Icons.Outlined.Share, contentDescription = "")
                                            },
                                            onClick = {
                                                if (article != null) context.startActivity(
                                                    shareIntent
                                                )
                                                showMoreMenu = false
                                            }
                                        )
                                        val coroutineScope = rememberCoroutineScope()
                                        MenuItem(
                                            title = "Внешний вид",
                                            icon = {
                                                Icon(
                                                    painterResource(R.drawable.views_icon),
                                                    contentDescription = "appearance"
                                                )
                                            },
                                            onClick = {
                                                coroutineScope.launch {
                                                    bottomSheetState.show()
                                                    showMoreMenu = false
                                                }
                                            }
                                        )
                                        if (articleSaved) {
                                            MenuItem(
                                                title = "Удалить из загруженных",
                                                icon = {
                                                    Icon(
                                                        Icons.Outlined.Delete,
                                                        contentDescription = ""
                                                    )
                                                },
                                                onClick = {
                                                    viewModel.deleteSavedArticle(
                                                        id = articleId,
                                                        context = context
                                                    )
                                                    showMoreMenu = false

                                                }
                                            )
                                        } else {
                                            MenuItem(
                                                title = "Загрузить",
                                                icon = {
                                                    Icon(
                                                        painterResource(R.drawable.article_download),
                                                        contentDescription = "download article"
                                                    )
                                                },
                                                onClick = {
                                                    viewModel.saveArticle(
                                                        id = articleId,
                                                        context = context
                                                    )
                                                    showMoreMenu = false
                                                }
                                            )
                                        }

                                        MenuItem(
                                            title = "Послушать",
                                            icon = {
                                                Icon(
                                                    painterResource(id = R.drawable.headphones),
                                                    contentDescription = ""
                                                )
                                            },
                                            onClick = {
                                                showPlayerDialog = true
                                                showMoreMenu = false
                                            }
                                        )

                                    }
                                }
                            }
                        }
                    })
            },
            backgroundColor = if (MaterialTheme.colors.isLight) MaterialTheme.colors.surface else MaterialTheme.colors.background,
            snackbarHost = {
                val mediaController = LocalMediaController.current
                var showPlayerSnackBar by remember {
                    mutableStateOf(mediaController.value?.run { playbackState != Player.STATE_IDLE }
                        ?: false)
                }
                val playPauseButtonState = rememberPlayPauseButtonState(mediaController.value)

                LaunchedEffect(mediaController) {
                    mediaController.value?.addListener(object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            showPlayerSnackBar = playbackState != Player.STATE_IDLE
                            super.onPlaybackStateChanged(playbackState)
                        }
                    })
                }

                if (showPlayerSnackBar) {
                    PlayerSnackbar(
                        mediaController = mediaController.value,
                        playPauseButtonState = playPauseButtonState,
                        onClick = { showPlayerDialog = true }
                    )
                }

            },
            bottomBar = {
                article?.let { article ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AnimatedVisibility(
                            modifier = Modifier.widthIn(max = 600.dp).align(Alignment.CenterEnd),
                            visible = revealArticleContent && articleContentParsed,
                            enter = slideInVertically { it } + fadeIn()
                        ) {
                            ArticleScreenBottomBar(
                                article = article,
                                enableBookmarkButton = userAuthenticated,
                                onCommentsClick = onCommentsClick
                            )
                        }
                    }

                }
            }
        ) {
            val coroutineScope = rememberCoroutineScope()
            LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
                coroutineScope.launch {
                    delay(400) // minimal amount of time for article content to wait before appearing on screen (made to avoid flickering)
                    revealArticleContent = true
                }
            }
            val hideContent by remember { derivedStateOf { article == null || !articleContentParsed || (article?.isCorporative == true && company == null) || !revealArticleContent } }
            val skeletonOffsetAnimated by animateDpAsState(
                if (hideContent) 0.dp else -16.dp
            )
            val googleFont = when (fontFamilyPreference) {
                "" -> null
                null -> null
                else -> {
                    GoogleFont(fontFamilyPreference!!)
                }
            }

            val fontFamily = googleFont?.let {
                FontFamily(
                    Font(googleFont = googleFont, GoogleFontProvider),
                )
            } ?: FontFamily.Default

            RevealContainer(
                hideContent = hideContent,
                overlappingContent = {
                    GenericSkeleton(
                        modifier = Modifier
                            .graphicsLayer {
                                translationY = skeletonOffsetAnimated.toPx()
                            }
                            .fillMaxSize()
                            .then(if (revealArticleContent) Modifier else Modifier.pointerInput(Unit) {}),
                        articleId
                    )
//				Box(modifier = Modifier.fillMaxSize().background(Color.Red).pointerInput(Unit) {})
                }
            ) {
                article?.let { article ->
                    val color = MaterialTheme.colors.onSurface
                    val spanStyle = remember(fontSize, color) {
                        SpanStyle(
                            fontSize = fontSize?.sp ?: 16.sp,
                            fontFamily = fontFamily
                        )
                    }

                    LaunchedEffect(key1 = Unit, block = {
                        LastReadArticleController.setLastArticle(context, articleId)
                        HistoryController.insertArticle(articleId, context)

                        if (!viewModel.parsedArticleContent.isInitialized && fontSize != null) {
                            val element =
                                Jsoup.parse(article!!.contentHtml).getElementsByTag("body")
                                    .first()!!
                                    .child(0)
                                    ?: Element("")

                            viewModel.parsedArticleContent.postValue(
                                parseChildElements(
                                    element,
                                    spanStyle,
                                    onViewImageRequest
                                ).second
                            )
                            articleContentParsed = true
                        }
                        if (lastRead) {
                            delay(500)
                            Log.e("Lazylist", "last article position $lastReadArticlePosition")
                            lazyListState.scrollToItem(lastReadArticlePosition ?: 0)
                        }
                    })
                    val density = LocalDensity.current

                    Box(
                        modifier = Modifier
                            .padding(it)
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                this.detectVerticalDragGestures { change, dragAmount ->
                                    lazyListState.dispatchRawDelta(
                                        change.scrollDelta.y
                                    )
                                }
                            }) {
                        AnimatedVisibility(
                            modifier = Modifier.align(Alignment.TopCenter),
                            visible = articleContentParsed &&
                                    fontSize != null &&
                                    lineHeight != null &&
//                                (navigationTransition.currentState == EnterExitState.Visible ) &&
                                    !(article.isCorporative == true && company == null) &&
                                    revealArticleContent,
                            enter =
                                fadeIn(
                                    animationSpec = tween(durationMillis = 200, easing = EaseOut)
                                ) +
                                        slideInVertically(
                                            animationSpec = tween(
                                                durationMillis = 250,
                                                easing = EaseOut
                                            )
                                        ) { (density.density * 32f).roundToInt() }
                        ) {

                            SelectionContainer(modifier = Modifier.widthIn(max = 632.dp)) {
                                ArticleContent(
                                    article = article,
                                    onAuthorClicked = { onAuthorClick(article.author!!.alias) },
                                    onHubClicked = onHubClick,
                                    onCompanyClick = onCompanyClick,
                                    onViewImageRequest = onViewImageRequest,
                                    onArticleClick = onArticleClick,
                                    fontSize = fontSize!!.sp,
                                    fontFamily = fontFamily,
                                    lineHeight = lineHeight!!.em,
                                    lazyListState = lazyListState
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
