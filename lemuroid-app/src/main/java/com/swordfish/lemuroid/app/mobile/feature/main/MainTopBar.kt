package com.swordfish.lemuroid.app.mobile.feature.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import com.swordfish.lemuroid.R

private const val TITLE_ANIM_DURATION = 350

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTopBar(
    currentRoute: MainRoute,
    navController: NavHostController,
    onUpdateQueryString: (String) -> Unit,
    onSetSearchActive: (Boolean) -> Unit,
    mainUIState: MainViewModel.UiState,
    scrollBehavior: TopAppBarScrollBehavior,
    titleOverride: String? = null,
) {
    Column {
        LemuroidTopAppBar(
            route = currentRoute,
            titleOverride = titleOverride,
            navController = navController,
            mainUIState = mainUIState,
            scrollBehavior = scrollBehavior,
            onUpdateQueryString = onUpdateQueryString,
            onSetSearchActive = onSetSearchActive,
        )

        AnimatedVisibility(mainUIState.operationInProgress) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LemuroidTopAppBar(
    route: MainRoute,
    navController: NavController,
    mainUIState: MainViewModel.UiState,
    scrollBehavior: TopAppBarScrollBehavior,
    onUpdateQueryString: (String) -> Unit,
    onSetSearchActive: (Boolean) -> Unit,
    titleOverride: String? = null,
) {
    val topBarColor = BottomAppBarDefaults.containerColor

    val titleText = titleOverride ?: stringResource(route.titleId)

    // System back should dismiss the search bar rather than leave the screen (or close the app
    // when on the root destination).
    BackHandler(enabled = mainUIState.displaySearch) {
        onSetSearchActive(false)
    }

    LargeTopAppBar(
        scrollBehavior = scrollBehavior,
        title = {
            // The top bar lives outside the NavHost, so its title slot swaps content on route
            // changes without the nav slide. AnimatedContent gives that swap a fade + slide.
            AnimatedContent(
                targetState = mainUIState.displaySearch to titleText,
                transitionSpec = {
                    fadeIn(tween(TITLE_ANIM_DURATION))
                        .togetherWith(fadeOut(tween(TITLE_ANIM_DURATION)))
                },
                label = "topBarTitle",
            ) { (displaySearch, title) ->
                if (displaySearch) {
                    LemuroidSearchView(
                        mainUIState = mainUIState,
                        onUpdateQueryString = onUpdateQueryString,
                    )
                } else {
                    Text(text = title)
                }
            }
        },
        colors =
            TopAppBarDefaults.topAppBarColors(
                scrolledContainerColor = topBarColor,
                containerColor = topBarColor,
            ),
        navigationIcon = {
            AnimatedVisibility(
                visible = mainUIState.displaySearch || route.parent != null,
                // Animate the icon's occupied width too, so the title slides to follow it
                // instead of jumping when the slot appears/disappears.
                enter = fadeIn(tween(TITLE_ANIM_DURATION)) + expandHorizontally(tween(TITLE_ANIM_DURATION)),
                exit = fadeOut(tween(TITLE_ANIM_DURATION)) + shrinkHorizontally(tween(TITLE_ANIM_DURATION)),
            ) {
                IconButton(
                    onClick = {
                        if (mainUIState.displaySearch) {
                            onSetSearchActive(false)
                        } else {
                            navController.popBackStack()
                        }
                    },
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        stringResource(id = R.string.back),
                    )
                }
            }
        },
        actions = {
            LemuroidTopBarActions(
                route = route,
                navController = navController,
                displaySearch = mainUIState.displaySearch,
                onSetSearchActive = onSetSearchActive,
            )
        },
    )
}

@Composable
fun LemuroidTopBarActions(
    route: MainRoute,
    navController: NavController,
    displaySearch: Boolean,
    onSetSearchActive: (Boolean) -> Unit,
) {
    if (displaySearch || !route.showTopLevelActions) {
        return
    }

    Row {
        IconButton(
            onClick = { onSetSearchActive(true) },
        ) {
            Icon(
                Icons.Default.Search,
                stringResource(R.string.title_search),
            )
        }
        IconButton(
            onClick = { navController.navigate(MainRoute.SETTINGS.route) },
        ) {
            Icon(
                Icons.Outlined.Settings,
                stringResource(R.string.settings),
            )
        }
    }
}

@Composable
private fun LemuroidSearchView(
    mainUIState: MainViewModel.UiState,
    onUpdateQueryString: (String) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(56.dp),
    ) {
        Surface(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(top = 8.dp, bottom = 8.dp, end = 8.dp),
            shape = RoundedCornerShape(100),
            tonalElevation = 16.dp,
        ) { }

        TextField(
            value = mainUIState.searchQuery,
            modifier =
                Modifier
                    .fillMaxSize()
                    .focusRequester(focusRequester),
            textStyle = MaterialTheme.typography.bodyMedium,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            onValueChange = { onUpdateQueryString(it) },
            singleLine = true,
            keyboardActions =
                KeyboardActions(
                    onDone = { focusManager.clearFocus(true) },
                ),
            colors =
                TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
        )
    }
}
