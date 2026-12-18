package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UiState
import com.example.model.GreenJob
import com.example.model.GreenSector
import com.example.model.WorkMode
import com.example.ui.components.JobCard
import com.example.ui.components.MetricPillCard
import com.example.ui.components.icon

@Composable
fun ExploreJobsScreen(
    jobsState: UiState<List<GreenJob>>,
    totalOpenCount: Int,
    appliedCount: Int,
    savedJobIds: Set<String>,
    appliedJobIds: Set<String>,
    searchQuery: String,
    selectedSector: GreenSector?,
    selectedWorkMode: WorkMode?,
    isBusy: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectSector: (GreenSector?) -> Unit,
    onSelectWorkMode: (WorkMode?) -> Unit,
    onClearFilters: () -> Unit,
    onToggleSave: (GreenJob, Boolean) -> Unit,
    onJobClick: (GreenJob) -> Unit,
    onPostJobClick: () -> Unit,
    onLoadStarterJobs: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useTwoColumns = maxWidth >= 680.dp

        when (jobsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Unable to load live green jobs",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = jobsState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            is UiState.Success -> {
                val jobs = jobsState.data
                if (useTwoColumns) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(span = { GridItemSpan(2) }) {
                            ExploreHeaderBlock(
                                totalOpenCount = totalOpenCount,
                                appliedCount = appliedCount,
                                savedCount = savedJobIds.size,
                                searchQuery = searchQuery,
                                selectedSector = selectedSector,
                                selectedWorkMode = selectedWorkMode,
                                onSearchChange = onSearchChange,
                                onSelectSector = onSelectSector,
                                onSelectWorkMode = onSelectWorkMode
                            )
                        }
                        if (jobs.isEmpty()) {
                            item(span = { GridItemSpan(2) }) {
                                EmptyJobsState(
                                    hasActiveFilters = searchQuery.isNotBlank() || selectedSector != null || selectedWorkMode != null,
                                    isBusy = isBusy,
                                    onClearFilters = onClearFilters,
                                    onPostJobClick = onPostJobClick,
                                    onLoadStarterJobs = onLoadStarterJobs
                                )
                            }
                        } else {
                            items(jobs, key = { it.id }) { job ->
                                JobCard(
                                    job = job,
                                    isSaved = job.id in savedJobIds,
                                    isApplied = job.id in appliedJobIds,
                                    onToggleSave = { onToggleSave(job, job.id in savedJobIds) },
                                    onClick = { onJobClick(job) }
                                )
                            }
                        }
                        item(span = { GridItemSpan(2) }) {
                            Spacer(modifier = Modifier.height(72.dp))
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            ExploreHeaderBlock(
                                totalOpenCount = totalOpenCount,
                                appliedCount = appliedCount,
                                savedCount = savedJobIds.size,
                                searchQuery = searchQuery,
                                selectedSector = selectedSector,
                                selectedWorkMode = selectedWorkMode,
                                onSearchChange = onSearchChange,
                                onSelectSector = onSelectSector,
                                onSelectWorkMode = onSelectWorkMode
                            )
                        }
                        if (jobs.isEmpty()) {
                            item {
                                EmptyJobsState(
                                    hasActiveFilters = searchQuery.isNotBlank() || selectedSector != null || selectedWorkMode != null,
                                    isBusy = isBusy,
                                    onClearFilters = onClearFilters,
                                    onPostJobClick = onPostJobClick,
                                    onLoadStarterJobs = onLoadStarterJobs
                                )
                            }
                        } else {
                            items(jobs, key = { it.id }) { job ->
                                JobCard(
                                    job = job,
                                    isSaved = job.id in savedJobIds,
                                    isApplied = job.id in appliedJobIds,
                                    onToggleSave = { onToggleSave(job, job.id in savedJobIds) },
                                    onClick = { onJobClick(job) }
                                )
                            }
                        }
                        item {
                            Spacer(modifier = Modifier.height(72.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreHeaderBlock(
    totalOpenCount: Int,
    appliedCount: Int,
    savedCount: Int,
    searchQuery: String,
    selectedSector: GreenSector?,
    selectedWorkMode: WorkMode?,
    onSearchChange: (String) -> Unit,
    onSelectSector: (GreenSector?) -> Unit,
    onSelectWorkMode: (WorkMode?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(MaterialTheme.shapes.large)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_green_jobs_1797572796049),
                contentDescription = "Green Collar Jobs Hero Banner",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(18.dp)
            ) {
                Text(
                    text = "Green Collar Careers",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Discover clean energy, EV, conservation & climate-impact roles",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.92f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricPillCard(
                label = "Open Roles",
                value = totalOpenCount.toString(),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f)
            )
            MetricPillCard(
                label = "Applied",
                value = appliedCount.toString(),
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            )
            MetricPillCard(
                label = "Saved",
                value = savedCount.toString(),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = {
                Icon(imageVector = Icons.Filled.Search, contentDescription = null)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(imageVector = Icons.Filled.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("job_search_input")
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedSector == null,
                    onClick = { onSelectSector(null) },
                    label = { Text("All Sectors") }
                )
            }
            items(GreenSector.entries) { sector ->
                FilterChip(
                    selected = selectedSector == sector,
                    onClick = { onSelectSector(sector) },
                    leadingIcon = {
                        Icon(
                            imageVector = sector.icon(),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(sector.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedWorkMode == null,
                    onClick = { onSelectWorkMode(null) },
                    label = { Text("Any Mode") }
                )
            }
            items(WorkMode.entries) { mode ->
                FilterChip(
                    selected = selectedWorkMode == mode,
                    onClick = { onSelectWorkMode(mode) },
                    label = { Text(mode.label) }
                )
            }
        }
    }
}

@Composable
private fun EmptyJobsState(
    hasActiveFilters: Boolean,
    isBusy: Boolean,
    onClearFilters: () -> Unit,
    onPostJobClick: () -> Unit,
    onLoadStarterJobs: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_jobs_1797572794724),
            contentDescription = "No matching jobs illustration",
            modifier = Modifier
                .size(160.dp)
                .clip(MaterialTheme.shapes.large),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.empty_jobs_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (hasActiveFilters) {
                "Try clearing your search or sector filters to see all available green-collar openings."
            } else {
                stringResource(R.string.empty_jobs_subtitle)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))

        if (hasActiveFilters) {
            Button(onClick = onClearFilters) {
                Text("Clear Filters")
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onLoadStarterJobs,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("load_starter_jobs_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.load_starter_jobs))
                }
                OutlinedButton(
                    onClick = onPostJobClick,
                    enabled = !isBusy
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.post_job))
                }
            }
        }
    }
}
