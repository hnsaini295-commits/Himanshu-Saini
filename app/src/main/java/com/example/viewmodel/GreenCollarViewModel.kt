package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GreenCollarRepository
import com.example.data.UiState
import com.example.data.asUiState
import com.example.model.ApplicationStatus
import com.example.model.ExperienceLevel
import com.example.model.GreenJob
import com.example.model.GreenSector
import com.example.model.JobApplication
import com.example.model.JobStatus
import com.example.model.RolePreference
import com.example.model.SavedJob
import com.example.model.UserProfile
import com.example.model.WorkMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GreenCollarViewModel(
    private val repository: GreenCollarRepository,
    val currentUserId: String,
    val initialDisplayName: String,
    val initialEmail: String
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedSector = MutableStateFlow<GreenSector?>(null)
    val selectedSector: StateFlow<GreenSector?> = _selectedSector.asStateFlow()

    private val _selectedWorkMode = MutableStateFlow<WorkMode?>(null)
    val selectedWorkMode: StateFlow<WorkMode?> = _selectedWorkMode.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val openJobsState: StateFlow<UiState<List<GreenJob>>> =
        repository.observeOpenJobs(currentUserId)
            .asUiState(TAG, "Failed to load open green jobs")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val myPostedJobsState: StateFlow<UiState<List<GreenJob>>> =
        repository.observeMyPostedJobs(currentUserId)
            .asUiState(TAG, "Failed to load your posted jobs")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val savedJobsState: StateFlow<UiState<List<SavedJob>>> =
        repository.observeSavedJobs(currentUserId)
            .asUiState(TAG, "Failed to load saved jobs")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val myApplicationsState: StateFlow<UiState<List<JobApplication>>> =
        repository.observeMyApplications(currentUserId)
            .asUiState(TAG, "Failed to load your applications")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val employerApplicationsState: StateFlow<UiState<List<JobApplication>>> =
        repository.observeEmployerApplications(currentUserId)
            .asUiState(TAG, "Failed to load candidate applications")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .asUiState(TAG, "Failed to load user profile")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val filteredJobsState: StateFlow<UiState<List<GreenJob>>> = combine(
        openJobsState,
        searchQuery,
        selectedSector,
        selectedWorkMode
    ) { state, query, sector, workMode ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val q = query.trim().lowercase()
                val filtered = state.data.filter { job ->
                    val matchesQuery = q.isEmpty() ||
                        job.title.lowercase().contains(q) ||
                        job.company.lowercase().contains(q) ||
                        job.location.lowercase().contains(q) ||
                        job.impactTag.lowercase().contains(q) ||
                        job.skills.any { it.lowercase().contains(q) }
                    val matchesSector = sector == null || job.sectorEnum() == sector
                    val matchesMode = workMode == null || job.workModeEnum() == workMode
                    matchesQuery && matchesSector && matchesMode
                }
                UiState.Success(filtered)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(initialDisplayName, initialEmail)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectSector(sector: GreenSector?) {
        _selectedSector.value = if (_selectedSector.value == sector) null else sector
    }

    fun selectWorkMode(workMode: WorkMode?) {
        _selectedWorkMode.value = if (_selectedWorkMode.value == workMode) null else workMode
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _selectedSector.value = null
        _selectedWorkMode.value = null
    }

    fun toggleSaveJob(job: GreenJob, currentlySaved: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleSaveJob(job, currentlySaved)
            result.onSuccess {
                _events.tryEmit(if (currentlySaved) "Removed from saved jobs" else "Saved to your green shortlist")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not update saved job")
            }
        }
    }

    fun postJob(
        title: String,
        company: String,
        sector: GreenSector,
        workMode: WorkMode,
        location: String,
        salaryRange: String,
        experienceLevel: ExperienceLevel,
        impactTag: String,
        description: String,
        skillsRaw: String,
        onSuccess: () -> Unit
    ) {
        val skills = skillsRaw.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(10)
        val posterName = (userProfileState.value as? UiState.Success)?.data?.displayName
            ?.ifBlank { initialDisplayName } ?: initialDisplayName

        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.postGreenJob(
                posterName = posterName,
                title = title,
                company = company,
                sector = sector,
                workMode = workMode,
                location = location,
                salaryRange = salaryRange,
                experienceLevel = experienceLevel,
                impactTag = impactTag,
                description = description,
                skills = skills
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Green job published live!")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Failed to post job")
            }
        }
    }

    fun toggleJobOpenStatus(job: GreenJob) {
        val next = if (job.statusEnum() == JobStatus.OPEN) JobStatus.CLOSED else JobStatus.OPEN
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateJobStatus(job.id, next)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(if (next == JobStatus.OPEN) "Job reopened" else "Job marked as closed")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not update job status")
            }
        }
    }

    fun deleteJob(jobId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteJob(jobId)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Job posting removed")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Failed to delete job")
            }
        }
    }

    fun applyToJob(
        job: GreenJob,
        applicantName: String,
        applicantEmail: String,
        applicantPhone: String,
        experienceYears: Int,
        coverNote: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitApplication(
                job = job,
                applicantName = applicantName,
                applicantEmail = applicantEmail,
                applicantPhone = applicantPhone,
                experienceYears = experienceYears,
                coverNote = coverNote
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Application submitted to ${job.company}!")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Failed to submit application")
            }
        }
    }

    fun updateApplicationStatus(
        applicationId: String,
        newStatus: ApplicationStatus,
        employerNote: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateApplicationStatus(applicationId, newStatus, employerNote)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Applicant updated to ${newStatus.label}")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Failed to update application")
            }
        }
    }

    fun withdrawApplication(applicationId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.withdrawApplication(applicationId)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Application withdrawn")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Failed to withdraw application")
            }
        }
    }

    fun updateProfile(
        displayName: String,
        headline: String,
        preferredSector: String,
        location: String,
        experienceYears: Int,
        bio: String,
        skillsRaw: String,
        rolePreference: RolePreference,
        onSuccess: () -> Unit
    ) {
        val skills = skillsRaw.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(12)
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateUserProfile(
                displayName = displayName,
                headline = headline,
                preferredSector = preferredSector,
                location = location,
                experienceYears = experienceYears,
                bio = bio,
                skills = skills,
                rolePreference = rolePreference
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Profile saved to cloud")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Failed to save profile")
            }
        }
    }

    fun loadStarterJobs() {
        val posterName = (userProfileState.value as? UiState.Success)?.data?.displayName
            ?.ifBlank { initialDisplayName } ?: initialDisplayName
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.seedStarterJobs(posterName)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Loaded 6 curated green-collar roles")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Failed to load starter jobs")
            }
        }
    }

    private companion object {
        const val TAG = "GreenCollarVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
