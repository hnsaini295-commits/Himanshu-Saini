package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ExperienceLevel
import com.example.model.GreenSector
import com.example.model.WorkMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostJobBottomSheet(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onPostJob: (
        title: String,
        company: String,
        sector: GreenSector,
        workMode: WorkMode,
        location: String,
        salaryRange: String,
        experienceLevel: ExperienceLevel,
        impactTag: String,
        description: String,
        skillsRaw: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var company by remember { mutableStateOf("") }
    var sector by remember { mutableStateOf(GreenSector.SOLAR_WIND) }
    var workMode by remember { mutableStateOf(WorkMode.ON_SITE) }
    var location by remember { mutableStateOf("") }
    var salaryRange by remember { mutableStateOf("") }
    var experienceLevel by remember { mutableStateOf(ExperienceLevel.MID) }
    var impactTag by remember { mutableStateOf("") }
    var skillsRaw by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Post a Green Collar Role",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Reach climate-focused technicians, engineers, and sustainability leaders.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Job Title (e.g., Solar PV Installer)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("post_title_input")
            )
            OutlinedTextField(
                value = company,
                onValueChange = { company = it },
                label = { Text("Company / Organization") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("post_company_input")
            )

            Text("Green Sector", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GreenSector.entries.forEach { item ->
                    FilterChip(
                        selected = sector == item,
                        onClick = { sector = item },
                        label = { Text(item.label) }
                    )
                }
            }

            Text("Work Mode", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkMode.entries.forEach { mode ->
                    FilterChip(
                        selected = workMode == mode,
                        onClick = { workMode = mode },
                        label = { Text(mode.label) }
                    )
                }
            }

            Text("Experience Level", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExperienceLevel.entries.forEach { lvl ->
                    FilterChip(
                        selected = experienceLevel == lvl,
                        onClick = { experienceLevel = lvl },
                        label = { Text(lvl.label) }
                    )
                }
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("City / Region") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("post_location_input")
            )
            OutlinedTextField(
                value = salaryRange,
                onValueChange = { salaryRange = it },
                label = { Text("Compensation (e.g., ₹6L - ₹10L/yr or $65k - $85k)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("post_salary_input")
            )
            OutlinedTextField(
                value = impactTag,
                onValueChange = { impactTag = it },
                label = { Text("Eco-Impact Badge (optional, e.g., 2 MW Clean Energy)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = skillsRaw,
                onValueChange = { skillsRaw = it },
                label = { Text("Skills (comma separated)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Role Description & Responsibilities") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth().testTag("post_description_input")
            )

            if (errorText != null) {
                Text(
                    text = errorText ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    when {
                        title.trim().length < 2 -> errorText = "Title must be at least 2 characters."
                        company.trim().isEmpty() -> errorText = "Company name is required."
                        location.trim().isEmpty() -> errorText = "Location is required."
                        salaryRange.trim().isEmpty() -> errorText = "Compensation range is required."
                        description.trim().length < 10 -> errorText = "Description must be at least 10 characters."
                        else -> {
                            errorText = null
                            onPostJob(
                                title,
                                company,
                                sector,
                                workMode,
                                location,
                                salaryRange,
                                experienceLevel,
                                impactTag,
                                description,
                                skillsRaw
                            )
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("publish_job_button")
            ) {
                Text(if (isBusy) "Publishing..." else "Publish Green Job")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
