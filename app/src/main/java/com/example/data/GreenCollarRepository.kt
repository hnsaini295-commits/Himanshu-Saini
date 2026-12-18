package com.example.data

import android.content.Context
import com.example.R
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
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GreenCollarRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        expectedUid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    fun observeOpenJobs(currentUserId: String): Flow<List<GreenJob>> = flow {
        if (currentUserId.isBlank() || auth.currentUser?.uid != currentUserId) return@flow
        val path = "jobs"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", JobStatus.OPEN.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GreenJob::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(currentUserId, OperationType.LIST, path)
        )
    }

    fun observeMyPostedJobs(currentUserId: String): Flow<List<GreenJob>> = flow {
        if (currentUserId.isBlank() || auth.currentUser?.uid != currentUserId) return@flow
        val path = "jobs"
        emitAll(
            db.collection(path)
                .whereEqualTo("posterId", currentUserId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GreenJob::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(currentUserId, OperationType.LIST, path)
        )
    }

    fun observeSavedJobs(currentUserId: String): Flow<List<SavedJob>> = flow {
        if (currentUserId.isBlank() || auth.currentUser?.uid != currentUserId) return@flow
        val path = "users/$currentUserId/saved_jobs"
        emitAll(
            db.collection("users").document(currentUserId).collection("saved_jobs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedJob::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(currentUserId, OperationType.LIST, path)
        )
    }

    fun observeMyApplications(currentUserId: String): Flow<List<JobApplication>> = flow {
        if (currentUserId.isBlank() || auth.currentUser?.uid != currentUserId) return@flow
        val path = "applications"
        emitAll(
            db.collection(path)
                .whereEqualTo("applicantId", currentUserId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        JobApplication::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(currentUserId, OperationType.LIST, path)
        )
    }

    fun observeEmployerApplications(currentUserId: String): Flow<List<JobApplication>> = flow {
        if (currentUserId.isBlank() || auth.currentUser?.uid != currentUserId) return@flow
        val path = "applications"
        emitAll(
            db.collection(path)
                .whereEqualTo("posterId", currentUserId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        JobApplication::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(currentUserId, OperationType.LIST, path)
        )
    }

    fun observeUserProfile(currentUserId: String): Flow<UserProfile?> = flow {
        if (currentUserId.isBlank() || auth.currentUser?.uid != currentUserId) return@flow
        val path = "users/$currentUserId"
        emitAll(
            db.collection("users").document(currentUserId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreErrors(currentUserId, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Green Talent" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.trim().take(120),
                    "headline" to "Sustainability & Clean Tech Professional",
                    "preferredSector" to "ALL",
                    "location" to "",
                    "experienceYears" to 0L,
                    "bio" to "",
                    "skills" to emptyList<String>(),
                    "rolePreference" to RolePreference.BOTH.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        headline: String,
        preferredSector: String,
        location: String,
        experienceYears: Int,
        bio: String,
        skills: List<String>,
        rolePreference: RolePreference
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim()
            require(cleanName.length in 1..80) { "Display name must be 1 to 80 characters." }
            val cleanYears = experienceYears.coerceIn(0, 60).toLong()
            val cleanSkills = skills.map { it.trim() }.filter { it.isNotEmpty() }.take(12)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = mapOf(
                "displayName" to cleanName,
                "headline" to headline.trim().take(120),
                "preferredSector" to preferredSector,
                "location" to location.trim().take(100),
                "experienceYears" to cleanYears,
                "bio" to bio.trim().take(500),
                "skills" to cleanSkills,
                "rolePreference" to rolePreference.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun postGreenJob(
        posterName: String,
        title: String,
        company: String,
        sector: GreenSector,
        workMode: WorkMode,
        location: String,
        salaryRange: String,
        experienceLevel: ExperienceLevel,
        impactTag: String,
        description: String,
        skills: List<String>
    ): Result<String> {
        var docPath = "jobs"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanCompany = company.trim()
            val cleanLocation = location.trim()
            val cleanSalary = salaryRange.trim()
            val cleanDescription = description.trim()
            require(cleanTitle.length in 2..120) { "Job title must be between 2 and 120 characters." }
            require(cleanCompany.length in 1..100) { "Company name must be between 1 and 100 characters." }
            require(cleanLocation.length in 1..100) { "Location is required." }
            require(cleanSalary.length in 1..60) { "Salary range is required." }
            require(cleanDescription.length in 10..2000) { "Description must be at least 10 characters." }

            val cleanImpact = impactTag.trim().ifBlank { sector.impactHint }.take(60)
            val cleanSkills = skills.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
            val docRef = db.collection("jobs").document()
            docPath = docRef.path

            val payload = mapOf(
                "posterId" to uid,
                "posterName" to posterName.trim().ifBlank { cleanCompany }.take(80),
                "title" to cleanTitle,
                "company" to cleanCompany,
                "sector" to sector.name,
                "workMode" to workMode.name,
                "location" to cleanLocation,
                "salaryRange" to cleanSalary,
                "experienceLevel" to experienceLevel.name,
                "impactTag" to cleanImpact,
                "description" to cleanDescription,
                "skills" to cleanSkills,
                "status" to JobStatus.OPEN.name,
                "applicantCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateJobStatus(jobId: String, status: JobStatus): Result<Unit> {
        var docPath = "jobs/$jobId"
        return try {
            requireUserId()
            require(jobId.isNotBlank()) { "Job ID cannot be blank." }
            val docRef = db.collection("jobs").document(jobId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteJob(jobId: String): Result<Unit> {
        var docPath = "jobs/$jobId"
        return try {
            requireUserId()
            require(jobId.isNotBlank()) { "Job ID cannot be blank." }
            val docRef = db.collection("jobs").document(jobId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleSaveJob(job: GreenJob, currentlySaved: Boolean): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        var docPath = "users/$uidPreview/saved_jobs/${job.id}"
        return try {
            val uid = requireUserId()
            require(job.id.isNotBlank()) { "Job ID cannot be blank." }
            val docRef = db.collection("users").document(uid)
                .collection("saved_jobs").document(job.id)
            docPath = docRef.path
            if (currentlySaved) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "jobId" to job.id,
                    "title" to job.title.take(120),
                    "company" to job.company.take(100),
                    "sector" to job.sector,
                    "workMode" to job.workMode,
                    "location" to job.location.take(100),
                    "salaryRange" to job.salaryRange.take(60),
                    "impactTag" to job.impactTag.ifBlank { job.sectorEnum().impactHint }.take(60),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (currentlySaved) OperationType.DELETE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun submitApplication(
        job: GreenJob,
        applicantName: String,
        applicantEmail: String,
        applicantPhone: String,
        experienceYears: Int,
        coverNote: String
    ): Result<Unit> {
        var docPath = "applications"
        return try {
            val uid = requireUserId()
            require(job.id.isNotBlank()) { "Invalid job." }
            require(job.statusEnum() == JobStatus.OPEN) { "This role is no longer accepting applications." }
            val cleanName = applicantName.trim()
            val cleanEmail = applicantEmail.trim()
            val cleanNote = coverNote.trim()
            require(cleanName.length in 1..80) { "Full name is required." }
            require(cleanEmail.length in 3..120) { "Valid email is required." }
            require(cleanNote.length in 5..1000) { "Cover note must be at least 5 characters." }

            val appId = "${job.id}_$uid"
            val appRef = db.collection("applications").document(appId)
            val jobRef = db.collection("jobs").document(job.id)
            docPath = appRef.path

            val payload = buildMap<String, Any> {
                put("jobId", job.id)
                put("jobTitle", job.title.take(120))
                put("company", job.company.take(100))
                put("sector", job.sector)
                put("posterId", job.posterId)
                put("applicantId", uid)
                put("applicantName", cleanName)
                put("applicantEmail", cleanEmail)
                val cleanPhone = applicantPhone.trim().take(30)
                if (cleanPhone.isNotEmpty()) {
                    put("applicantPhone", cleanPhone)
                }
                put("experienceYears", experienceYears.coerceIn(0, 60).toLong())
                put("coverNote", cleanNote)
                put("status", ApplicationStatus.SUBMITTED.name)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val batch = db.batch()
            batch.set(appRef, payload)
            batch.update(
                jobRef,
                mapOf(
                    "applicantCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateApplicationStatus(
        applicationId: String,
        newStatus: ApplicationStatus,
        employerNote: String
    ): Result<Unit> {
        var docPath = "applications/$applicationId"
        return try {
            requireUserId()
            require(applicationId.isNotBlank()) { "Application ID required." }
            require(newStatus in listOf(
                ApplicationStatus.REVIEWING,
                ApplicationStatus.INTERVIEW,
                ApplicationStatus.ACCEPTED,
                ApplicationStatus.DECLINED
            )) { "Unsupported employer status." }

            val docRef = db.collection("applications").document(applicationId)
            docPath = docRef.path
            val updates = buildMap<String, Any> {
                put("status", newStatus.name)
                val note = employerNote.trim().take(500)
                if (note.isNotEmpty()) {
                    put("employerNote", note)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun withdrawApplication(applicationId: String): Result<Unit> {
        var docPath = "applications/$applicationId"
        return try {
            requireUserId()
            require(applicationId.isNotBlank()) { "Application ID required." }
            val docRef = db.collection("applications").document(applicationId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to ApplicationStatus.WITHDRAWN.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedStarterJobs(posterName: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val safePoster = posterName.trim().ifBlank { "Green Collar Partner" }.take(80)
            val starterJobs = listOf(
                mapOf(
                    "title" to "Solar PV & Microgrid Technician",
                    "company" to "HelioGrid Renewables",
                    "sector" to GreenSector.SOLAR_WIND.name,
                    "workMode" to WorkMode.ON_SITE.name,
                    "location" to "Pune, Maharashtra",
                    "salaryRange" to "₹6.5L - ₹9.5L/yr",
                    "experienceLevel" to ExperienceLevel.MID.name,
                    "impactTag" to "1.4 MW Clean Power/yr",
                    "description" to "Lead rooftop and community microgrid installations, inverter commissioning, and preventive diagnostics across commercial solar sites. Safety harness & NABCEP/NSDC Solar certification preferred.",
                    "skills" to listOf("Solar PV", "Inverter Commissioning", "Battery Storage", "Grid Safety")
                ),
                mapOf(
                    "title" to "EV Fleet Charging Field Engineer",
                    "company" to "VoltRoute Mobility",
                    "sector" to GreenSector.CLEAN_TECH_EV.name,
                    "workMode" to WorkMode.HYBRID.name,
                    "location" to "Bengaluru, Karnataka",
                    "salaryRange" to "₹8L - ₹13L/yr",
                    "experienceLevel" to ExperienceLevel.MID.name,
                    "impactTag" to "Zero-Emission Transit",
                    "description" to "Deploy and maintain DC fast-charging hubs for electric buses and commercial last-mile fleets. Collaborate with utility grid partners on load balancing and OCPP telemetry.",
                    "skills" to listOf("DC Fast Chargers", "OCPP", "Power Electronics", "EV Diagnostics")
                ),
                mapOf(
                    "title" to "Net-Zero & LEED Building Specialist",
                    "company" to "Verdant Urban Studios",
                    "sector" to GreenSector.GREEN_BUILDING.name,
                    "workMode" to WorkMode.HYBRID.name,
                    "location" to "Mumbai, Maharashtra",
                    "salaryRange" to "₹10L - ₹16L/yr",
                    "experienceLevel" to ExperienceLevel.SENIOR.name,
                    "impactTag" to "45% Building Carbon Cut",
                    "description" to "Conduct building energy modeling, passive cooling audits, and IGBC/LEED Platinum certification consulting for commercial campuses and eco-housing developments.",
                    "skills" to listOf("LEED AP", "Energy Modeling", "HVAC Audits", "IGBC")
                ),
                mapOf(
                    "title" to "Watershed & Reforestation Coordinator",
                    "company" to "TerraRestore Foundation",
                    "sector" to GreenSector.CONSERVATION.name,
                    "workMode" to WorkMode.ON_SITE.name,
                    "location" to "Dehradun, Uttarakhand",
                    "salaryRange" to "₹5L - ₹7.5L/yr",
                    "experienceLevel" to ExperienceLevel.ENTRY.name,
                    "impactTag" to "50,000+ Native Trees",
                    "description" to "Coordinate community-led native species nurseries, soil moisture mapping with GIS drones, and watershed restoration across Himalayan foothills.",
                    "skills" to listOf("GIS Mapping", "Forestry", "Community Outreach", "Biodiversity")
                ),
                mapOf(
                    "title" to "Circular Packaging & Waste Audit Lead",
                    "company" to "LoopCycle Systems",
                    "sector" to GreenSector.CIRCULAR_ECONOMY.name,
                    "workMode" to WorkMode.REMOTE.name,
                    "location" to "Remote (India)",
                    "salaryRange" to "₹7.5L - ₹11L/yr",
                    "experienceLevel" to ExperienceLevel.MID.name,
                    "impactTag" to "Zero-Landfill Supply",
                    "description" to "Help consumer brands transition from single-use plastics to closed-loop compostable and returnable packaging systems through EPR compliance and lifecycle assessments.",
                    "skills" to listOf("LCA", "EPR Compliance", "Zero Waste", "Material Sourcing")
                ),
                mapOf(
                    "title" to "Precision Drip & Regenerative Agronomist",
                    "company" to "AgriPulse BioFarms",
                    "sector" to GreenSector.SUSTAINABLE_AGRI.name,
                    "workMode" to WorkMode.ON_SITE.name,
                    "location" to "Nashik, Maharashtra",
                    "salaryRange" to "₹5.5L - ₹8.5L/yr",
                    "experienceLevel" to ExperienceLevel.ENTRY.name,
                    "impactTag" to "60% Water Saved",
                    "description" to "Support smallholder farms in adopting solar-powered drip irrigation, organic soil carbon enrichment, and climate-resilient crop rotation.",
                    "skills" to listOf("Soil Carbon", "Drip Irrigation", "Agronomy", "Solar Pumps")
                )
            )

            val batch = db.batch()
            for (item in starterJobs) {
                val docRef = db.collection("jobs").document()
                val fullPayload = item + mapOf(
                    "posterId" to uid,
                    "posterName" to safePoster,
                    "status" to JobStatus.OPEN.name,
                    "applicantCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(docRef, fullPayload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "jobs")
            Result.failure(e)
        }
    }
}
