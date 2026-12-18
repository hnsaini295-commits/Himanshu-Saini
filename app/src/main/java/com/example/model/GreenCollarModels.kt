package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class GreenSector(val label: String, val impactHint: String) {
    SOLAR_WIND("Solar & Wind", "Clean Energy Grid"),
    CLEAN_TECH_EV("Clean Tech & EV", "Zero-Emission Mobility"),
    GREEN_BUILDING("Green Building", "Net-Zero Architecture"),
    CONSERVATION("Conservation", "Ecosystem Restoration"),
    CIRCULAR_ECONOMY("Circular Economy", "Zero-Waste Systems"),
    SUSTAINABLE_AGRI("Sustainable Agri", "Regenerative Farming");

    companion object {
        fun fromRaw(raw: String?): GreenSector =
            entries.firstOrNull { it.name == raw } ?: SOLAR_WIND
    }
}

enum class WorkMode(val label: String) {
    ON_SITE("On-Site"),
    HYBRID("Hybrid"),
    REMOTE("Remote");

    companion object {
        fun fromRaw(raw: String?): WorkMode =
            entries.firstOrNull { it.name == raw } ?: ON_SITE
    }
}

enum class ExperienceLevel(val label: String) {
    ENTRY("Entry / Apprentice"),
    MID("Mid-Level"),
    SENIOR("Senior / Lead");

    companion object {
        fun fromRaw(raw: String?): ExperienceLevel =
            entries.firstOrNull { it.name == raw } ?: MID
    }
}

enum class JobStatus(val label: String) {
    OPEN("Open"),
    CLOSED("Closed");

    companion object {
        fun fromRaw(raw: String?): JobStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class ApplicationStatus(val label: String) {
    SUBMITTED("Submitted"),
    REVIEWING("Reviewing"),
    INTERVIEW("Interview"),
    ACCEPTED("Accepted"),
    DECLINED("Declined"),
    WITHDRAWN("Withdrawn");

    val isTerminal: Boolean
        get() = this == ACCEPTED || this == DECLINED || this == WITHDRAWN

    companion object {
        fun fromRaw(raw: String?): ApplicationStatus =
            entries.firstOrNull { it.name == raw } ?: SUBMITTED
    }
}

enum class RolePreference(val label: String) {
    SEEKER("Job Seeker"),
    EMPLOYER("Green Employer"),
    BOTH("Seeker & Employer");

    companion object {
        fun fromRaw(raw: String?): RolePreference =
            entries.firstOrNull { it.name == raw } ?: BOTH
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val headline: String = "",
    val preferredSector: String = "ALL",
    val location: String = "",
    val experienceYears: Long = 0L,
    val bio: String = "",
    val skills: List<String> = emptyList(),
    val rolePreference: String = RolePreference.BOTH.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GreenJob(
    @DocumentId val id: String = "",
    val posterId: String = "",
    val posterName: String = "",
    val title: String = "",
    val company: String = "",
    val sector: String = GreenSector.SOLAR_WIND.name,
    val workMode: String = WorkMode.ON_SITE.name,
    val location: String = "",
    val salaryRange: String = "",
    val experienceLevel: String = ExperienceLevel.MID.name,
    val impactTag: String = "",
    val description: String = "",
    val skills: List<String> = emptyList(),
    val status: String = JobStatus.OPEN.name,
    val applicantCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun sectorEnum(): GreenSector = GreenSector.fromRaw(sector)
    fun workModeEnum(): WorkMode = WorkMode.fromRaw(workMode)
    fun experienceLevelEnum(): ExperienceLevel = ExperienceLevel.fromRaw(experienceLevel)
    fun statusEnum(): JobStatus = JobStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class SavedJob(
    @DocumentId val id: String = "",
    val userId: String = "",
    val jobId: String = "",
    val title: String = "",
    val company: String = "",
    val sector: String = GreenSector.SOLAR_WIND.name,
    val workMode: String = WorkMode.ON_SITE.name,
    val location: String = "",
    val salaryRange: String = "",
    val impactTag: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun sectorEnum(): GreenSector = GreenSector.fromRaw(sector)
    fun workModeEnum(): WorkMode = WorkMode.fromRaw(workMode)
}

@Keep
@IgnoreExtraProperties
data class JobApplication(
    @DocumentId val id: String = "",
    val jobId: String = "",
    val jobTitle: String = "",
    val company: String = "",
    val sector: String = GreenSector.SOLAR_WIND.name,
    val posterId: String = "",
    val applicantId: String = "",
    val applicantName: String = "",
    val applicantEmail: String = "",
    val applicantPhone: String = "",
    val experienceYears: Long = 0L,
    val coverNote: String = "",
    val status: String = ApplicationStatus.SUBMITTED.name,
    val employerNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun sectorEnum(): GreenSector = GreenSector.fromRaw(sector)
    fun statusEnum(): ApplicationStatus = ApplicationStatus.fromRaw(status)
}
