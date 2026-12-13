package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.PublicQrProfile
import com.example.data.model.AttendanceRecordEntity
import com.example.data.model.CertificateEntity
import com.example.data.model.ClassRoomEntity
import com.example.data.model.EducationEntity
import com.example.data.model.PdfFileEntity
import com.example.data.model.PersonalDocumentEntity
import com.example.data.model.QrAccessRequestEntity
import com.example.data.model.SubjectEntity
import com.example.data.model.UserEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

data class RemoteUserBundle(
    val profile: FirestoreUserProfile,
    val educations: List<FirestoreEducation>,
    val subjects: List<FirestoreSubject>,
    val attendance: List<FirestoreAttendance>,
    val certificates: List<FirestoreCertificate>,
    val personalDocs: List<FirestorePersonalDoc>
)

class FirestoreSyncRepository(
    dbProvider: () -> FirebaseFirestore,
    authProvider: () -> FirebaseAuth = { Firebase.auth }
) {
    private val db: FirebaseFirestore by lazy(dbProvider)
    private val auth: FirebaseAuth by lazy(authProvider)

    constructor(db: FirebaseFirestore, auth: FirebaseAuth = Firebase.auth) : this(
        dbProvider = { db },
        authProvider = { auth }
    )

    constructor(context: Context) : this(
        dbProvider = {
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
        }
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in before accessing cloud sync.")
        }
        return uid
    }

    private fun isSafeDocId(id: String): Boolean =
        id.length in 1..128 && id.all { it.isLetterOrDigit() || it == '_' || it == '-' }

    // -------------------------------------------------------------------------
    // User Profile & Private Subcollections
    // -------------------------------------------------------------------------
    suspend fun fetchUserProfile(uid: String): Result<FirestoreUserProfile?> {
        if (uid.isBlank() || !isSafeDocId(uid)) return Result.success(null)
        val path = "users/$uid"
        return try {
            val snap = db.collection("users").document(uid).get().await()
            Result.success(
                if (snap.exists()) snap.toObject(FirestoreUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchFullUserBundle(uid: String): Result<RemoteUserBundle?> {
        if (uid.isBlank() || !isSafeDocId(uid)) return Result.success(null)
        val userDocRef = db.collection("users").document(uid)
        return try {
            val profileSnap = userDocRef.get().await()
            val profile = profileSnap.toObject(
                FirestoreUserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.success(null)

            val edus = userDocRef.collection("educations").get().await()
                .toObjects(FirestoreEducation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val subs = userDocRef.collection("subjects").get().await()
                .toObjects(FirestoreSubject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val att = userDocRef.collection("attendance").get().await()
                .toObjects(FirestoreAttendance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val certs = userDocRef.collection("certificates").get().await()
                .toObjects(FirestoreCertificate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val pdocs = userDocRef.collection("personal_docs").get().await()
                .toObjects(FirestorePersonalDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            Result.success(RemoteUserBundle(profile, edus, subs, att, certs, pdocs))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun isStudentCodeTakenInCloud(code: String): Boolean {
        if (!isSafeDocId(code)) return true
        if (auth.currentUser?.uid.isNullOrBlank()) return false
        return try {
            db.collection("public_profiles").document(code).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "public_profiles/$code")
            false
        }
    }

    suspend fun createOrUpdateUserProfile(
        user: UserEntity,
        educations: List<EducationEntity>,
        subjects: List<SubjectEntity>,
        certificates: List<CertificateEntity>
    ): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            val exists = userRef.get().await().exists()
            if (exists) {
                userRef.update(FirestoreUserProfile.toUpdateMap(user)).await()
            } else {
                userRef.set(FirestoreUserProfile.toCreateMap(user, uid)).await()
            }

            educations.filter { isSafeDocId(it.id) }.forEach { edu ->
                val eduRef = userRef.collection("educations").document(edu.id)
                currentPath = eduRef.path
                eduRef.set(FirestoreEducation.toCreateMap(edu, uid)).await()
            }
            subjects.filter { isSafeDocId(it.id) }.forEach { sub ->
                val subRef = userRef.collection("subjects").document(sub.id)
                currentPath = subRef.path
                subRef.set(FirestoreSubject.toCreateMap(sub, uid)).await()
            }

            syncPublicProfile(user, educations, certificates).getOrThrow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun syncPublicProfile(
        user: UserEntity,
        educations: List<EducationEntity>,
        certificates: List<CertificateEntity>
    ): Result<Unit> {
        val code = user.studentCode.trim()
        if (!isSafeDocId(code)) return Result.success(Unit)
        val path = "public_profiles/$code"
        return try {
            val uid = requireUserId()
            val inst = educations.firstOrNull { it.isOngoing }?.institutionName
                ?: educations.lastOrNull()?.institutionName
                ?: if (user.role == "TEACHER") "Faculty" else "Registered Student"
            val summaries = certificates.take(30).map { FirestorePublicProfile.encodeSummary(it) }
            val ref = db.collection("public_profiles").document(code)
            if (ref.get().await().exists()) {
                ref.update(
                    mapOf(
                        "fullName" to user.fullName.take(100).ifBlank { "User" },
                        "currentInstitution" to inst.take(120),
                        "publicCertificateSummaries" to summaries,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "studentCode" to code,
                        "fullName" to user.fullName.take(100).ifBlank { "User" },
                        "role" to user.role,
                        "currentInstitution" to inst.take(120),
                        "publicCertificateSummaries" to summaries,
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

    suspend fun upsertAttendanceRecords(records: List<AttendanceRecordEntity>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/attendance"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("attendance")
            records.filter { isSafeDocId(it.id) }.forEach { rec ->
                val docRef = col.document(rec.id)
                path = docRef.path
                if (docRef.get().await().exists()) {
                    docRef.update(FirestoreAttendance.toUpdateMap(rec.status, rec.updatedAtMillis)).await()
                } else {
                    docRef.set(FirestoreAttendance.toCreateMap(rec, uid)).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertEducationDates(edu: EducationEntity, startDate: String, approxEndDate: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/educations/${edu.id}"
        return try {
            val uid = requireUserId()
            if (!isSafeDocId(edu.id)) return Result.success(Unit)
            val ref = db.collection("users").document(uid).collection("educations").document(edu.id)
            path = ref.path
            if (ref.get().await().exists()) {
                ref.update(FirestoreEducation.toUpdateDatesMap(startDate, approxEndDate)).await()
            } else {
                ref.set(FirestoreEducation.toCreateMap(edu.copy(startDate = startDate, approxEndDate = approxEndDate), uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertEducation(edu: EducationEntity): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/educations/${edu.id}"
        return try {
            val uid = requireUserId()
            if (!isSafeDocId(edu.id)) return Result.success(Unit)
            val ref = db.collection("users").document(uid).collection("educations").document(edu.id)
            path = ref.path
            if (ref.get().await().exists()) {
                ref.update(FirestoreEducation.toUpdateMap(edu)).await()
            } else {
                ref.set(FirestoreEducation.toCreateMap(edu, uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfileOnly(user: UserEntity): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            if (ref.get().await().exists()) {
                ref.update(FirestoreUserProfile.toUpdateMap(user)).await()
            } else {
                ref.set(FirestoreUserProfile.toCreateMap(user, uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertSubject(sub: SubjectEntity): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/subjects/${sub.id}"
        return try {
            val uid = requireUserId()
            if (!isSafeDocId(sub.id)) return Result.success(Unit)
            val ref = db.collection("users").document(uid).collection("subjects").document(sub.id)
            path = ref.path
            ref.set(FirestoreSubject.toCreateMap(sub, uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertCertificate(cert: CertificateEntity, inlineBase64: String?): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/certificates/${cert.id}"
        return try {
            val uid = requireUserId()
            if (!isSafeDocId(cert.id)) return Result.success(Unit)
            val ref = db.collection("users").document(uid).collection("certificates").document(cert.id)
            path = ref.path
            ref.set(FirestoreCertificate.toCreateMap(cert, uid, inlineBase64)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertPersonalDoc(doc: PersonalDocumentEntity): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/personal_docs/${doc.id}"
        return try {
            val uid = requireUserId()
            if (!isSafeDocId(doc.id)) return Result.success(Unit)
            val ref = db.collection("users").document(uid).collection("personal_docs").document(doc.id)
            path = ref.path
            ref.set(FirestorePersonalDoc.toCreateMap(doc, uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Real-Time Multi-User Classrooms, Updates, Anonymous Complaints & PDFs
    // -------------------------------------------------------------------------
    fun observeTeacherClassrooms(uid: String): Flow<List<FirestoreClassroom>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "classrooms"
        emitAll(
            db.collection(path)
                .whereEqualTo("teacherId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(FirestoreClassroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeStudentClassrooms(uid: String): Flow<List<FirestoreClassroom>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "classrooms"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(FirestoreClassroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeClassroomMessages(classCode: String, uid: String, isTeacher: Boolean): Flow<List<FirestoreClassroomMessage>> = flow {
        if (uid.isBlank() || !isSafeDocId(classCode)) {
            emit(emptyList())
            return@flow
        }
        val path = "classrooms/$classCode/messages"
        val query = if (isTeacher) {
            db.collection("classrooms").document(classCode).collection("messages")
                .whereEqualTo("teacherId", uid)
        } else {
            db.collection("classrooms").document(classCode).collection("messages")
                .whereArrayContains("memberUids", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(FirestoreClassroomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeClassroomPdfs(classCode: String, uid: String, isTeacher: Boolean): Flow<List<FirestoreClassroomPdf>> = flow {
        if (uid.isBlank() || !isSafeDocId(classCode)) {
            emit(emptyList())
            return@flow
        }
        val path = "classrooms/$classCode/pdfs"
        val query = if (isTeacher) {
            db.collection("classrooms").document(classCode).collection("pdfs")
                .whereEqualTo("teacherId", uid)
        } else {
            db.collection("classrooms").document(classCode).collection("pdfs")
                .whereArrayContains("memberUids", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(FirestoreClassroomPdf::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createClassroom(room: ClassRoomEntity): Result<Unit> {
        val code = room.classCode.trim().uppercase()
        val path = "classrooms/$code"
        return try {
            val uid = requireUserId()
            require(isSafeDocId(code)) { "Invalid Class Code format" }
            db.collection("classrooms").document(code)
                .set(FirestoreClassroom.toCreateMap(room.copy(classCode = code), uid))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinClassroomByCode(classCodeInput: String): Result<FirestoreClassroom?> {
        val code = classCodeInput.trim().uppercase()
        if (!isSafeDocId(code)) return Result.success(null)
        var path = "classrooms/$code"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("classrooms").document(code)
            val snap = roomRef.get().await()
            if (!snap.exists()) return Result.success(null)
            val room = snap.toObject(FirestoreClassroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.success(null)

            if (room.teacherId != uid && uid !in room.memberUids) {
                roomRef.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                // Backfill this student's UID onto existing messages and PDFs so prior updates load immediately
                room.messageIds.takeLast(50).filter(::isSafeDocId).forEach { msgId ->
                    path = "classrooms/$code/messages/$msgId"
                    runCatching {
                        roomRef.collection("messages").document(msgId)
                            .update("memberUids", FieldValue.arrayUnion(uid))
                            .await()
                    }
                }
                room.pdfIds.takeLast(30).filter(::isSafeDocId).forEach { pdfId ->
                    path = "classrooms/$code/pdfs/$pdfId"
                    runCatching {
                        roomRef.collection("pdfs").document(pdfId)
                            .update(
                                mapOf(
                                    "memberUids" to FieldValue.arrayUnion(uid),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            .await()
                    }
                }
            }
            val updatedSnap = roomRef.get().await()
            Result.success(
                updatedSnap.toObject(FirestoreClassroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: room
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendClassroomMessage(
        classCode: String,
        messageId: String,
        senderDisplayName: String,
        isComplaint: Boolean,
        title: String,
        message: String,
        createdAtMillis: Long
    ): Result<Int> {
        val code = classCode.trim().uppercase()
        var path = "classrooms/$code/messages/$messageId"
        return try {
            requireUserId()
            require(isSafeDocId(code) && isSafeDocId(messageId)) { "Invalid classroom or message ID" }
            val roomRef = db.collection("classrooms").document(code)
            val roomSnap = roomRef.get().await()
            val room = roomSnap.toObject(FirestoreClassroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: throw IllegalStateException("Classroom '$code' not found in cloud.")

            val payload = FirestoreClassroomMessage.toCreateMap(
                classCode = code,
                teacherId = room.teacherId,
                memberUids = room.memberUids,
                senderDisplayName = senderDisplayName,
                isComplaint = isComplaint,
                title = title,
                message = message,
                createdAtMillis = createdAtMillis
            )
            roomRef.collection("messages").document(messageId).set(payload).await()

            path = "classrooms/$code"
            roomRef.update(
                mapOf(
                    "messageIds" to FieldValue.arrayUnion(messageId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(room.memberUids.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadClassroomPdf(
        pdf: PdfFileEntity,
        inlineBase64: String?
    ): Result<Unit> {
        val code = pdf.classCode.trim().uppercase()
        var path = "classrooms/$code/pdfs/${pdf.id}"
        return try {
            val uid = requireUserId()
            require(isSafeDocId(code) && isSafeDocId(pdf.id)) { "Invalid classroom or PDF ID" }
            val roomRef = db.collection("classrooms").document(code)
            val room = roomRef.get().await()
                .toObject(FirestoreClassroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: throw IllegalStateException("Classroom '$code' not found in cloud.")

            val payload = FirestoreClassroomPdf.toCreateMap(
                pdf = pdf.copy(classCode = code, ownerId = uid),
                teacherId = room.teacherId,
                memberUids = room.memberUids,
                inlineBase64 = inlineBase64
            )
            roomRef.collection("pdfs").document(pdf.id).set(payload).await()

            path = "classrooms/$code"
            roomRef.update(
                mapOf(
                    "pdfIds" to FieldValue.arrayUnion(pdf.id),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Cross-Device QR Profile & Approval Requests
    // -------------------------------------------------------------------------
    suspend fun lookupPublicQrProfile(studentCodeInput: String): Result<PublicQrProfile?> {
        val clean = studentCodeInput.trim().replace(" ", "")
        if (!isSafeDocId(clean)) return Result.success(null)
        val path = "public_profiles/$clean"
        return try {
            requireUserId()
            val snap = db.collection("public_profiles").document(clean).get().await()
            if (!snap.exists()) return Result.success(null)
            val doc = snap.toObject(FirestorePublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.success(null)
            val user = UserEntity(
                id = doc.userId,
                studentCode = doc.studentCode,
                role = doc.role,
                fullName = doc.fullName,
                email = "",
                phone = "",
                password = "",
                dob = "",
                gender = "",
                address = "",
                fatherName = "",
                motherName = "",
                parentPhone = "",
                currentEducationLevel = doc.currentInstitution
            )
            Result.success(
                PublicQrProfile(
                    user = user,
                    currentInstitution = doc.currentInstitution.ifBlank { "Registered Student" },
                    certificates = doc.decodeCertificates()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observeIncomingQrRequests(uid: String): Flow<List<FirestoreQrRequest>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "qr_requests"
        emitAll(
            db.collection(path)
                .whereEqualTo("studentId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(FirestoreQrRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOutgoingQrRequests(uid: String): Flow<List<FirestoreQrRequest>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "qr_requests"
        emitAll(
            db.collection(path)
                .whereEqualTo("requesterUid", uid)
                .snapshots()
                .map { snap -> snap.toObjects(FirestoreQrRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createQrAccessRequest(req: QrAccessRequestEntity): Result<Unit> {
        val path = "qr_requests/${req.id}"
        return try {
            val uid = requireUserId()
            require(isSafeDocId(req.id)) { "Invalid QR request ID" }
            db.collection("qr_requests").document(req.id)
                .set(FirestoreQrRequest.toCreateMap(req, uid))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveQrRequest(
        reqId: String,
        certificateId: String,
        certificateTitle: String,
        mimeType: String,
        inlineBase64: String?,
        allowDownload: Boolean,
        approvedAt: Long,
        expiresAt: Long
    ): Result<Unit> {
        val path = "qr_requests/$reqId"
        return try {
            requireUserId()
            require(isSafeDocId(reqId)) { "Invalid QR request ID" }
            db.collection("qr_requests").document(reqId)
                .update(
                    FirestoreQrRequest.toApproveMap(
                        certificateId = certificateId,
                        certificateTitle = certificateTitle,
                        mimeType = mimeType,
                        inlineBase64 = inlineBase64,
                        allowDownload = allowDownload,
                        approvedAt = approvedAt,
                        expiresAt = expiresAt
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectQrRequest(reqId: String): Result<Unit> {
        val path = "qr_requests/$reqId"
        return try {
            requireUserId()
            require(isSafeDocId(reqId)) { "Invalid QR request ID" }
            db.collection("qr_requests").document(reqId)
                .update(FirestoreQrRequest.toRejectMap())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
