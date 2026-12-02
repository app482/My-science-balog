package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.ContactMail
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.ContactMail
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.signOut
import com.example.data.ScienceBlogRepository
import com.example.ui.ArticleDetailOverlay
import com.example.ui.ArticleDetailTarget
import com.example.ui.AuthScreen
import com.example.ui.BlogEditorBottomSheet
import com.example.ui.BlogScreen
import com.example.ui.ContactScreen
import com.example.ui.FactsScreen
import com.example.ui.HomeScreen
import com.example.ui.ScienceBlogViewModel
import com.example.ui.UiState
import com.example.ui.theme.DevanagariFontFamily
import com.example.ui.theme.ScienceBlogTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_FACTS = "facts"
const val ROUTE_BLOG = "blog"
const val ROUTE_CONTACT = "contact"

private enum class ScienceDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME(
        route = ROUTE_HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home_item",
    ),
    FACTS(
        route = ROUTE_FACTS,
        labelRes = R.string.nav_facts,
        selectedIcon = Icons.Rounded.Lightbulb,
        unselectedIcon = Icons.Outlined.Lightbulb,
        testTag = "nav_facts_item",
    ),
    BLOG(
        route = ROUTE_BLOG,
        labelRes = R.string.nav_blog,
        selectedIcon = Icons.Rounded.Article,
        unselectedIcon = Icons.Outlined.Article,
        testTag = "nav_blog_item",
    ),
    CONTACT(
        route = ROUTE_CONTACT,
        labelRes = R.string.nav_contact,
        selectedIcon = Icons.Rounded.ContactMail,
        unselectedIcon = Icons.Outlined.ContactMail,
        testTag = "nav_contact_item",
    ),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ScienceBlogTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            ScienceBlogShell(currentUser = user)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScienceBlogShell(currentUser: FirebaseUser) {
    val uid = currentUser.uid
    val viewModel: ScienceBlogViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ScienceBlogViewModel(
                    repository = ScienceBlogRepository(db),
                    currentUserId = uid,
                )
            }
        },
    )

    val userPostsState by viewModel.userPostsState.collectAsStateWithLifecycle()
    val bookmarkedIdsState by viewModel.bookmarkedFactIdsState.collectAsStateWithLifecycle()
    val selectedFactsCategory by viewModel.selectedFactsCategory.collectAsStateWithLifecycle()
    val showSavedFactsOnly by viewModel.showSavedFactsOnly.collectAsStateWithLifecycle()
    val selectedBlogCategory by viewModel.selectedBlogCategory.collectAsStateWithLifecycle()
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val activeArticleDetail by viewModel.activeArticleDetail.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route ?: ROUTE_HOME

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val message = snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeSnackbarMessage()
        }
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val userPosts = (userPostsState as? UiState.Success)?.data ?: emptyList()
    val savedFactsCount = (bookmarkedIdsState as? UiState.Success)?.data?.size ?: 0

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "🔬 ${stringResource(id = R.string.brand_title)}",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        ScienceDestination.entries.forEach { destination ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == destination.route
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(destination.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = stringResource(id = destination.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(id = destination.labelRes),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = DevanagariFontFamily,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag(destination.testTag),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentRoute == ROUTE_BLOG || currentRoute == ROUTE_HOME) {
                    FloatingActionButton(
                        onClick = { viewModel.openNewPostEditor() },
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                        modifier = Modifier.testTag("fab_write_blog"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Create,
                            contentDescription = stringResource(id = R.string.cd_write_blog),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        Spacer(modifier = Modifier.weight(0.1f))
                        ScienceDestination.entries.forEach { destination ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == destination.route
                            } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(destination.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = stringResource(id = destination.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(id = destination.labelRes),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = DevanagariFontFamily,
                                        ),
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.testTag(destination.testTag),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                userDisplayName = currentUser.displayName.orEmpty(),
                                userPostsCount = userPosts.size,
                                savedFactsCount = savedFactsCount,
                                recentUserPosts = userPosts,
                                onNavigateToFacts = { navigateToTab(ROUTE_FACTS) },
                                onNavigateToWriteBlog = {
                                    navigateToTab(ROUTE_BLOG)
                                    viewModel.openNewPostEditor()
                                },
                                onOpenCuratedArticle = { article ->
                                    viewModel.openArticleDetail(ArticleDetailTarget.Curated(article))
                                },
                                onOpenUserPost = { post ->
                                    viewModel.openArticleDetail(ArticleDetailTarget.UserPost(post))
                                },
                            )
                        }

                        composable(ROUTE_FACTS) {
                            FactsScreen(
                                selectedCategory = selectedFactsCategory,
                                showSavedOnly = showSavedFactsOnly,
                                bookmarkedIdsState = bookmarkedIdsState,
                                onSelectCategory = viewModel::selectFactsCategory,
                                onToggleSavedOnly = viewModel::toggleShowSavedFactsOnly,
                                onToggleBookmark = viewModel::toggleFactBookmark,
                            )
                        }

                        composable(ROUTE_BLOG) {
                            BlogScreen(
                                userPostsState = userPostsState,
                                selectedCategory = selectedBlogCategory,
                                onSelectCategory = viewModel::selectBlogCategory,
                                onOpenNewEditor = { viewModel.openNewPostEditor() },
                                onOpenEditEditor = { post -> viewModel.openEditPostEditor(post) },
                                onDeletePost = viewModel::deleteBlogPost,
                                onOpenCuratedArticle = { article ->
                                    viewModel.openArticleDetail(ArticleDetailTarget.Curated(article))
                                },
                                onOpenUserPost = { post ->
                                    viewModel.openArticleDetail(ArticleDetailTarget.UserPost(post))
                                },
                            )
                        }

                        composable(ROUTE_CONTACT) {
                            ContactScreen(
                                userDisplayName = currentUser.displayName.orEmpty(),
                                userEmail = currentUser.email.orEmpty(),
                                publishedPostsCount = userPosts.size,
                                bookmarkedFactsCount = savedFactsCount,
                                onSignOutClick = {
                                    signOut(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                    )
                                },
                            )
                        }
                    }

                    val detailTarget = activeArticleDetail
                    if (detailTarget != null) {
                        ArticleDetailOverlay(
                            target = detailTarget,
                            onClose = viewModel::closeArticleDetail,
                            onEditUserPost = { post -> viewModel.openEditPostEditor(post) },
                            onDeleteUserPost = { postId -> viewModel.deleteBlogPost(postId) },
                        )
                    }
                }
            }
        }

        BlogEditorBottomSheet(
            state = editorState,
            onDismiss = viewModel::closeEditor,
            onTitleChange = viewModel::updateEditorTitle,
            onContentChange = viewModel::updateEditorContent,
            onCategoryChange = viewModel::updateEditorCategory,
            onSubmit = viewModel::submitBlogPost,
        )
    }
}
