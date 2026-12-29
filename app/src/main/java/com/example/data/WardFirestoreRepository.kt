package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.ClinicalDoc
import com.example.model.PatientRecord
import com.example.model.StaffProfile
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class WardFirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing ward records.")

    fun nowLabel(): String = SimpleDateFormat("HH:mm", Locale.US).format(Date())

    fun nowDateLabel(): String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

    private fun newId(prefix: String): String =
        "${prefix}-${UUID.randomUUID().toString().replace("-", "").take(10)}"

    // --- Real-time Observers (Two-Tier Cancellation-Safe Flow Unwrapping) ---

    fun observeStaffProfile(): Flow<StaffProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(StaffProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePatients(): Flow<List<PatientRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/patients"
        emitAll(
            db.collection("users").document(uid).collection("patients")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PatientRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.bedNumber }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSubCollection(subCol: String): Flow<List<ClinicalDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$subCol"
        emitAll(
            db.collection("users").document(uid).collection(subCol)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClinicalDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Staff Profile ---

    suspend fun saveStaffProfile(
        displayName: String,
        role: UserRole,
        department: String,
        staffId: String,
        isExisting: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            require(displayName.isNotBlank()) { "Display name is required." }
            val ref = db.collection("users").document(uid)
            path = ref.path
            if (isExisting) {
                ref.update(
                    mapOf(
                        "displayName" to displayName.trim().take(120),
                        "role" to role.name,
                        "department" to department.trim().take(120),
                        "staffId" to staffId.trim().take(64),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName.trim().take(120),
                        "role" to role.name,
                        "department" to department.trim().take(120),
                        "staffId" to staffId.trim().take(64),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Patients ---

    suspend fun createPatient(record: PatientRecord): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/patients"
        return try {
            val uid = requireUserId()
            require(record.fullName.isNotBlank()) { "Patient full name is required." }
            val bed = record.bedNumber.coerceIn(1L, 20L)
            val id = newId("pt")
            val ref = db.collection("users").document(uid).collection("patients").document(id)
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "fullName" to record.fullName.trim().take(160),
                "bedNumber" to bed,
                "mrn" to record.mrn.trim().take(64),
                "age" to record.age.trim().take(24),
                "sex" to record.sex.trim().take(32),
                "weightKg" to record.weightKg.trim().take(24),
                "heightCm" to record.heightCm.trim().take(24),
                "egfr" to record.egfr.trim().take(24),
                "bloodGroup" to record.bloodGroup.trim().take(16),
                "admissionDate" to record.admissionDate.trim().take(64),
                "primaryDiagnosis" to record.primaryDiagnosis.trim().take(300),
                "secondaryProblems" to record.secondaryProblems.trim().take(1000),
                "hpi" to record.hpi.trim().take(4000),
                "pmh" to record.pmh.trim().take(2000),
                "surgicalHistory" to record.surgicalHistory.trim().take(1500),
                "familyHistory" to record.familyHistory.trim().take(1500),
                "socialHistory" to record.socialHistory.trim().take(1500),
                "homeMedications" to record.homeMedications.trim().take(2000),
                "codeStatus" to record.codeStatus.trim().take(40),
                "allergies" to record.allergies.trim().take(1000),
                "attendingName" to record.attendingName.trim().take(120),
                "residentName" to record.residentName.trim().take(120),
                "nurseName" to record.nurseName.trim().take(120),
                "isolationPrecaution" to record.isolationPrecaution.trim().take(80),
                "dietStatus" to record.dietStatus.trim().take(120),
                "mobilityStatus" to record.mobilityStatus.trim().take(120),
                "aiSummary" to record.aiSummary.take(8000),
                "aiManagement" to record.aiManagement.take(8000),
                "dischargeReady" to record.dischargeReady,
                "roundedToday" to record.roundedToday,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePatientFields(patientId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/patients/$patientId"
        return try {
            val uid = requireUserId()
            require(patientId.isNotBlank()) { "Patient ID missing." }
            val ref = db.collection("users").document(uid).collection("patients").document(patientId)
            path = ref.path
            val safeUpdates = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePatient(patientId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/patients/$patientId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("patients").document(patientId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Generic Clinical Subcollection CRUD ---

    suspend fun addDoc(subCol: String, doc: ClinicalDoc): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/$subCol"
        return try {
            val uid = requireUserId()
            val id = newId(subCol.take(3))
            val ref = db.collection("users").document(uid).collection(subCol).document(id)
            path = ref.path
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "patientId" to doc.patientId.take(128),
                "category" to doc.category.take(80),
                "title" to doc.title.take(240),
                "status" to doc.status.take(64),
                "priority" to doc.priority.take(32),
                "channel" to doc.channel.take(80),
                "senderName" to doc.senderName.take(120),
                "senderRole" to doc.senderRole.take(32),
                "targetRole" to doc.targetRole.take(32),
                "body" to doc.body.take(8000),
                "details" to doc.details.take(4000),
                "signedBy" to doc.signedBy.take(160),
                "timestampLabel" to doc.timestampLabel.ifBlank { nowLabel() }.take(64),
                "extraA" to doc.extraA.take(2000),
                "extraB" to doc.extraB.take(2000),
                "extraC" to doc.extraC.take(2000),
                "extraD" to doc.extraD.take(2000),
                "flagged" to doc.flagged,
                "acknowledged" to doc.acknowledged,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDoc(subCol: String, docId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/$subCol/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "Document ID missing." }
            val ref = db.collection("users").document(uid).collection(subCol).document(docId)
            path = ref.path
            val safeUpdates = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDoc(subCol: String, docId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/$subCol/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection(subCol).document(docId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
