package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UiState
import com.example.model.GreenSector
import com.example.model.RolePreference
import com.example.model.UserProfile
import com.example.ui.components.MetricPillCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    fallbackName: String,
    fallbackEmail: String,
    savedCount: Int,
    appliedCount: Int,
    postedCount: Int,
    isBusy: Boolean,
    onSaveProfile: (
        displayName: String,
        headline: String,
        preferredSector: String,
        location: String,
        experienceYears: Int,
        bio: String,
        skillsRaw: String,
        rolePreference: RolePreference,
        onSuccess: () -> Unit
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditSheet by remember { mutableStateOf(false) }

    when (profileState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(profileState.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is UiState.Success -> {
            val profile = profileState.data
            val displayName = profile?.displayName?.ifBlank { fallbackName } ?: fallbackName
            val email = profile?.email?.ifBlank { fallbackEmail } ?: fallbackEmail
            val headline = profile?.headline?.ifBlank { "Sustainability & Clean Tech Professional" }
                ?: "Sustainability & Clean Tech Professional"

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 600.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Person,
                                            contentDescription = null,
                                            modifier = Modifier.size(34.dp),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(displayName, style = MaterialTheme.typography.headlineSmall)
                                    Text(
                                        headline,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (email.isNotBlank()) {
                                        Text(
                                            email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricPillCard(
                                    label = "Applied",
                                    value = appliedCount.toString(),
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricPillCard(
                                    label = "Saved",
                                    value = savedCount.toString(),
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricPillCard(
                                    label = "Posted",
                                    value = postedCount.toString(),
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = { showEditSheet = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("edit_profile_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.edit_profile))
                            }
                        }
                    }

                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Career Preferences", style = MaterialTheme.typography.titleMedium)
                            ProfileDetailLine(
                                "Mode",
                                RolePreference.fromRaw(profile?.rolePreference).label
                            )
                            ProfileDetailLine(
                                "Preferred Sector",
                                if (profile?.preferredSector == null || profile.preferredSector == "ALL") {
                                    "All Green Sectors"
                                } else {
                                    GreenSector.fromRaw(profile.preferredSector).label
                                }
                            )
                            ProfileDetailLine(
                                "Location",
                                profile?.location?.ifBlank { "Not set" } ?: "Not set"
                            )
                            ProfileDetailLine(
                                "Experience",
                                "${profile?.experienceYears ?: 0} years"
                            )
                            if (!profile?.bio.isNullOrBlank()) {
                                Text(
                                    text = profile?.bio ?: "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Green Skills & Certifications", style = MaterialTheme.typography.titleMedium)
                            val skills = profile?.skills.orEmpty()
                            if (skills.isEmpty()) {
                                Text(
                                    "Tap Edit Profile to add certifications like Solar PV, LEED AP, EV Diagnostics, or GIS.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    skills.forEach { skill ->
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = skill,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.sign_out))
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            if (showEditSheet) {
                EditProfileBottomSheet(
                    initialProfile = profile,
                    fallbackName = fallbackName,
                    isBusy = isBusy,
                    onDismiss = { showEditSheet = false },
                    onSave = { name, hl, sec, loc, yrs, bio, sk, role ->
                        onSaveProfile(name, hl, sec, loc, yrs, bio, sk, role) {
                            showEditSheet = false
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ProfileDetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditProfileBottomSheet(
    initialProfile: UserProfile?,
    fallbackName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Int, String, String, RolePreference) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initialProfile?.displayName?.ifBlank { fallbackName } ?: fallbackName) }
    var headline by remember { mutableStateOf(initialProfile?.headline ?: "") }
    var preferredSector by remember { mutableStateOf(initialProfile?.preferredSector ?: "ALL") }
    var location by remember { mutableStateOf(initialProfile?.location ?: "") }
    var yearsText by remember { mutableStateOf((initialProfile?.experienceYears ?: 0L).toString()) }
    var bio by remember { mutableStateOf(initialProfile?.bio ?: "") }
    var skillsRaw by remember { mutableStateOf(initialProfile?.skills?.joinToString(", ") ?: "") }
    var rolePref by remember { mutableStateOf(RolePreference.fromRaw(initialProfile?.rolePreference)) }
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
            Text("Edit Green Profile", style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = headline,
                onValueChange = { headline = it },
                label = { Text("Professional Headline") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = yearsText,
                    onValueChange = { yearsText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Exp (yrs)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.7f)
                )
            }

            Text("Role Mode", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RolePreference.entries.forEach { rp ->
                    FilterChip(
                        selected = rolePref == rp,
                        onClick = { rolePref = rp },
                        label = { Text(rp.label) }
                    )
                }
            }

            Text("Preferred Sector", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = preferredSector == "ALL",
                    onClick = { preferredSector = "ALL" },
                    label = { Text("All Sectors") }
                )
                GreenSector.entries.forEach { sec ->
                    FilterChip(
                        selected = preferredSector == sec.name,
                        onClick = { preferredSector = sec.name },
                        label = { Text(sec.label) }
                    )
                }
            }

            OutlinedTextField(
                value = skillsRaw,
                onValueChange = { skillsRaw = it },
                label = { Text("Green Skills (comma separated)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Short Bio") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorText != null) {
                Text(errorText ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        errorText = "Display name cannot be empty."
                    } else {
                        errorText = null
                        val yrs = yearsText.toIntOrNull()?.coerceIn(0, 60) ?: 0
                        onSave(name, headline, preferredSector, location, yrs, bio, skillsRaw, rolePref)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(if (isBusy) "Saving..." else "Save Profile")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
