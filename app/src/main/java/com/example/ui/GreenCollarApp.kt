package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.WorkHistory
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOut
import com.example.data.GreenCollarRepository
import com.example.data.UiState
import com.example.model.GreenJob
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExploreJobsScreen
import com.example.ui.screens.JobDetailScreen
import com.example.ui.screens.MyHubScreen
import com.example.ui.screens.PostJobBottomSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SavedJobsScreen
import com.example.viewmodel.GreenCollarViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class TopTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    EXPLORE(R.string.nav_explore, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
    SAVED(R.string.nav_saved, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder, "nav_saved"),
    HUB(R.string.nav_hub, Icons.Filled.WorkHistory, Icons.Outlined.WorkHistory, "nav_hub"),
    PROFILE(R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: "Green Talent"
        val email = user.email ?: ""
        key(uid) {
            GreenCollarMainShell(
                currentUserId = uid,
                initialDisplayName = displayName,
                initialEmail = email,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GreenCollarMainShell(
    currentUserId: String,
    initialDisplayName: String,
    initialEmail: String,
    onSignedOut: () -> Unit
) {
    val viewModel: GreenCollarViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GreenCollarViewModel(
                    repository = GreenCollarRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName,
                    initialEmail = initialEmail
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val openJobsState by viewModel.openJobsState.collectAsStateWithLifecycle()
    val filteredJobsState by viewModel.filteredJobsState.collectAsStateWithLifecycle()
    val myPostedJobsState by viewModel.myPostedJobsState.collectAsStateWithLifecycle()
    val savedJobsState by viewModel.savedJobsState.collectAsStateWithLifecycle()
    val myAppsState by viewModel.myApplicationsState.collectAsStateWithLifecycle()
    val employerAppsState by viewModel.employerApplicationsState.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedSector by viewModel.selectedSector.collectAsStateWithLifecycle()
    val selectedWorkMode by viewModel.selectedWorkMode.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentTab by remember { mutableStateOf(TopTab.EXPLORE) }
    var selectedJob by remember { mutableStateOf<GreenJob?>(null) }
    var showPostJobSheet by remember { mutableStateOf(false) }

    val openJobs = (openJobsState as? UiState.Success)?.data.orEmpty()
    val savedJobs = (savedJobsState as? UiState.Success)?.data.orEmpty()
    val myApps = (myAppsState as? UiState.Success)?.data.orEmpty()
    val myPostedJobs = (myPostedJobsState as? UiState.Success)?.data.orEmpty()

    val savedJobIds = remember(savedJobs) { savedJobs.map { it.jobId }.toSet() }
    val appliedJobIds = remember(myApps) { myApps.map { it.jobId }.toSet() }

    // Keep selectedJob synchronized with live Firestore updates (e.g. applicantCount)
    val activeJobDetail = selectedJob?.let { sel ->
        openJobs.firstOrNull { it.id == sel.id } ?: sel
    }

    if (activeJobDetail != null) {
        val existingApp = myApps.firstOrNull { it.jobId == activeJobDetail.id }
        val profile = (profileState as? UiState.Success)?.data
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            JobDetailScreen(
                job = activeJobDetail,
                isSaved = activeJobDetail.id in savedJobIds,
                existingApplication = existingApp,
                userProfile = profile,
                fallbackName = initialDisplayName,
                fallbackEmail = initialEmail,
                isBusy = isBusy,
                onBack = { selectedJob = null },
                onToggleSave = {
                    viewModel.toggleSaveJob(activeJobDetail, activeJobDetail.id in savedJobIds)
                },
                onSubmitApplication = { name, email, phone, yrs, note, onDone ->
                    viewModel.applyToJob(activeJobDetail, name, email, phone, yrs, note, onDone)
                },
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    modifier = Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Spacer(modifier = Modifier.padding(top = 12.dp))
                    TopTab.entries.forEach { tab ->
                        val isSelected = currentTab == tab
                        NavigationRailItem(
                            selected = isSelected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.titleRes)
                                )
                            },
                            label = { Text(stringResource(tab.titleRes)) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Eco,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "  " + stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                floatingActionButton = {
                    if (currentTab == TopTab.EXPLORE || currentTab == TopTab.HUB) {
                        ExtendedFloatingActionButton(
                            onClick = { showPostJobSheet = true },
                            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                            text = { Text(stringResource(R.string.post_job)) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("post_job_fab")
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            TopTab.entries.forEach { tab ->
                                val isSelected = currentTab == tab
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.titleRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.titleRes)) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentTab) {
                        TopTab.EXPLORE -> ExploreJobsScreen(
                            jobsState = filteredJobsState,
                            totalOpenCount = openJobs.size,
                            appliedCount = myApps.size,
                            savedJobIds = savedJobIds,
                            appliedJobIds = appliedJobIds,
                            searchQuery = searchQuery,
                            selectedSector = selectedSector,
                            selectedWorkMode = selectedWorkMode,
                            isBusy = isBusy,
                            onSearchChange = viewModel::updateSearchQuery,
                            onSelectSector = viewModel::selectSector,
                            onSelectWorkMode = viewModel::selectWorkMode,
                            onClearFilters = viewModel::clearFilters,
                            onToggleSave = viewModel::toggleSaveJob,
                            onJobClick = { selectedJob = it },
                            onPostJobClick = { showPostJobSheet = true },
                            onLoadStarterJobs = viewModel::loadStarterJobs
                        )

                        TopTab.SAVED -> SavedJobsScreen(
                            savedJobsState = savedJobsState,
                            openJobs = openJobs,
                            onUnsave = { saved ->
                                val jobStub = GreenJob(
                                    id = saved.jobId,
                                    title = saved.title,
                                    company = saved.company,
                                    sector = saved.sector,
                                    workMode = saved.workMode,
                                    location = saved.location,
                                    salaryRange = saved.salaryRange,
                                    impactTag = saved.impactTag
                                )
                                viewModel.toggleSaveJob(jobStub, currentlySaved = true)
                            },
                            onOpenJob = { selectedJob = it },
                            onBrowseClick = { currentTab = TopTab.EXPLORE }
                        )

                        TopTab.HUB -> MyHubScreen(
                            myApplicationsState = myAppsState,
                            myPostedJobsState = myPostedJobsState,
                            employerApplicationsState = employerAppsState,
                            isBusy = isBusy,
                            onWithdrawApplication = viewModel::withdrawApplication,
                            onToggleJobStatus = viewModel::toggleJobOpenStatus,
                            onDeleteJob = viewModel::deleteJob,
                            onUpdateApplicationStatus = viewModel::updateApplicationStatus,
                            onOpenPostJob = { showPostJobSheet = true }
                        )

                        TopTab.PROFILE -> ProfileScreen(
                            profileState = profileState,
                            fallbackName = initialDisplayName,
                            fallbackEmail = initialEmail,
                            savedCount = savedJobs.size,
                            appliedCount = myApps.size,
                            postedCount = myPostedJobs.size,
                            isBusy = isBusy,
                            onSaveProfile = viewModel::updateProfile,
                            onSignOut = {
                                signOut(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = onSignedOut
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (showPostJobSheet) {
        PostJobBottomSheet(
            isBusy = isBusy,
            onDismiss = { showPostJobSheet = false },
            onPostJob = { title, company, sector, mode, loc, sal, exp, impact, desc, skills ->
                viewModel.postJob(
                    title = title,
                    company = company,
                    sector = sector,
                    workMode = mode,
                    location = loc,
                    salaryRange = sal,
                    experienceLevel = exp,
                    impactTag = impact,
                    description = desc,
                    skillsRaw = skills,
                    onSuccess = { showPostJobSheet = false }
                )
            }
        )
    }
}
