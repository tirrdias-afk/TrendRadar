package kz.trendradar.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kz.trendradar.app.AppContainer
import kz.trendradar.app.R
import kz.trendradar.app.domain.Story
import kz.trendradar.app.ui.detail.DetailScreen
import kz.trendradar.app.ui.detail.DetailViewModel
import kz.trendradar.app.ui.feed.FeedScreen
import kz.trendradar.app.ui.feed.FeedViewModel
import kz.trendradar.app.ui.globe.GlobeScreen
import kz.trendradar.app.ui.globe.GlobeViewModel
import kz.trendradar.app.ui.radar.RadarScreen
import kz.trendradar.app.ui.radar.RadarViewModel
import kz.trendradar.app.ui.saved.SavedScreen
import kz.trendradar.app.ui.saved.SavedViewModel

private enum class Tab(val route: String, val label: Int, val icon: Int) {
    FEED("feed", R.string.tab_feed, R.drawable.ic_feed),
    RADAR("radar", R.string.tab_radar, R.drawable.ic_radar),
    SAVED("saved", R.string.tab_saved, R.drawable.ic_bookmark),
}

private const val DETAIL = "story/{id}"
private const val GLOBE = "globe"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrendRadarRoot(container: AppContainer) {
    val repository = container.repository
    val appViewModel = viewModel { AppViewModel(repository) }
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val currentTab = Tab.entries.firstOrNull { it.route == entry?.destination?.route }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showSettings by rememberSaveable { mutableStateOf(false) }

    MessageEffect(appViewModel, snackbar)

    val openStory: (Story) -> Unit = { story ->
        scope.launch {
            appViewModel.remember(story)
            navController.navigate("story/${story.id}") { launchSingleTop = true }
        }
    }
    val toggleSaved: (Story) -> Unit = { appViewModel.toggleSaved(it) }

    // Көлденең телефонда биіктік аз: жоғарғы және төменгі жолақ орнына бүйірлік мәзір қолданылады.
    val useRail = LocalConfiguration.current.screenHeightDp < 480
    // Бастапқы экран бір рет таңдалады: баптау өзгерсе, келесі ашылғанда күшіне енеді.
    val startRoute = rememberSaveable { if (container.settings.showGlobe.value) GLOBE else Tab.FEED.route }
    val enterFeed: () -> Unit = {
        if (!navController.popBackStack(Tab.FEED.route, inclusive = false)) {
            navController.navigate(Tab.FEED.route) { popUpTo(GLOBE) { inclusive = true } }
        }
    }
    val selectTab: (Tab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(Tab.FEED.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        topBar = {
            if (currentTab != null && !useRail) {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.app_name)) },
                    navigationIcon = {
                        IconButton({ navController.navigate(GLOBE) { launchSingleTop = true } }) {
                            Icon(painterResource(R.drawable.ic_globe), stringResource(R.string.globe_open))
                        }
                    },
                    actions = {
                        IconButton({ showSettings = true }) {
                            Icon(painterResource(R.drawable.ic_tune), stringResource(R.string.settings))
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (currentTab != null && !useRail) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == currentTab,
                            onClick = { selectTab(tab) },
                            icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        // Жазба экранының өз Scaffold-ы бар, сондықтан оған сыртқы шегініс берілмейді.
        val tabModifier = Modifier.padding(padding).consumeWindowInsets(padding)
        val rail: (@Composable () -> Unit)? =
            if (useRail) ({ SideMenu(currentTab, selectTab) { showSettings = true } }) else null
        NavHost(navController, startDestination = startRoute) {
            composable(GLOBE) {
                GlobeScreen(viewModel { GlobeViewModel(repository) }, openStory, enterFeed)
            }
            composable(Tab.FEED.route) {
                TabContent(tabModifier, rail) { FeedScreen(viewModel { FeedViewModel(repository) }, openStory, toggleSaved) }
            }
            composable(Tab.RADAR.route) {
                TabContent(tabModifier, rail) { RadarScreen(viewModel { RadarViewModel(repository) }, openStory) }
            }
            composable(Tab.SAVED.route) {
                TabContent(tabModifier, rail) { SavedScreen(viewModel { SavedViewModel(repository) }, openStory, toggleSaved) }
            }
            composable(DETAIL, arguments = listOf(navArgument("id") { type = NavType.LongType })) { backStackEntry ->
                val id = backStackEntry.arguments!!.getLong("id")
                DetailScreen(
                    viewModel { DetailViewModel(repository, id) },
                    onBack = { navController.popBackStack(DETAIL, inclusive = true) },
                    onToggleSaved = toggleSaved,
                )
            }
        }
    }

    if (showSettings) SettingsSheet(container.settings) { showSettings = false }
}

/** Негізгі бөлімнің мазмұны; [rail] көлденең телефонда ғана сол жақта тұрады. */
@Composable
private fun TabContent(modifier: Modifier, rail: (@Composable () -> Unit)?, content: @Composable () -> Unit) {
    Row(modifier.fillMaxSize()) {
        rail?.invoke()
        Box(Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun SideMenu(currentTab: Tab?, onSelect: (Tab) -> Unit, onSettings: () -> Unit) {
    NavigationRail(windowInsets = WindowInsets(0)) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Tab.entries.forEach { tab ->
                NavigationRailItem(
                    selected = tab == currentTab,
                    onClick = { onSelect(tab) },
                    icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                    label = { Text(stringResource(tab.label)) },
                )
            }
            NavigationRailItem(
                selected = false,
                onClick = onSettings,
                icon = { Icon(painterResource(R.drawable.ic_tune), contentDescription = null) },
                label = { Text(stringResource(R.string.settings)) },
            )
        }
    }
}

@Composable
private fun MessageEffect(viewModel: AppViewModel, snackbar: SnackbarHostState) {
    val resources = LocalResources.current
    LaunchedEffect(viewModel, resources) {
        viewModel.messages.collectLatest { message ->
            when (message) {
                is AppMessage.Saved -> snackbar.showSnackbar(
                    resources.getString(if (message.withComments) R.string.saved_ok else R.string.saved_without_comments)
                )
                is AppMessage.Removed -> {
                    val result = snackbar.showSnackbar(
                        resources.getString(R.string.removed),
                        actionLabel = resources.getString(R.string.undo),
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.restore(message.story)
                }
            }
        }
    }
}
