package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.local.SessionPreferences
import com.example.data.local.StudentDao
import com.example.data.model.AppNotificationEntity
import com.example.data.model.AttendanceRecordEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.CertificateEntity
import com.example.data.model.ClassMembershipEntity
import com.example.data.model.ClassRoomEntity
import com.example.data.model.ClassroomMessageEntity
import com.example.data.model.EducationEntity
import com.example.data.model.HighlightEntity
import com.example.data.model.PdfFileEntity
import com.example.data.model.PdfPermission
import com.example.data.model.PersonalDocumentEntity
import com.example.data.model.QrAccessRequestEntity
import com.example.data.model.QrRequestStatus
import com.example.data.model.SubjectEntity
import com.example.data.model.SyncQueueEntity
import com.example.data.model.SyncStatus
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.data.remote.FirestoreClassroom
import com.example.data.remote.FirestoreClassroomMessage
import com.example.data.remote.FirestoreClassroomPdf
import com.example.data.remote.FirestoreQrRequest
import com.example.data.remote.RemoteUserBundle
import com.example.ui.theme.ClassroomPalette
import com.example.util.EducationCatalog
import com.example.util.LocalFileAndPdfManager
import com.example.util.NetworkAndNotificationHelper
import com.example.util.SimpleDate
import com.example.util.StudentCodeGenerator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.UUID

sealed class AuthResult {
    data class Success(val user: UserEntity) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

data class PublicQrProfile(
    val user: UserEntity,
    val currentInstitution: String,
    val certificates: List<CertificateEntity>
)

data class SentMessageResult(
    val room: ClassRoomEntity?,
    val messageEntity: ClassroomMessageEntity,
    val recipientCount: Int
)

data class EducationTransitionResult(
    val updatedEducations: List<EducationEntity>,
    val updatedUser: UserEntity?,
    val seededSubjects: List<SubjectEntity>
)

class StudentRepository(
    private val context: Context,
    private val dao: StudentDao,
    val prefs: SessionPreferences
) {
    val activeUserId: Flow<String?> = prefs.activeUserId
    val simulatedOffline: Flow<Boolean> = prefs.simulatedOffline

    fun observeUser(userId: String) = dao.observeUser(userId)
    fun observeEducations(userId: String) = dao.observeEducations(userId)
    fun observeSubjects(userId: String) = dao.observeSubjects(userId)
    fun observeAttendance(userId: String) = dao.observeAttendance(userId)
    fun observeCertificates(userId: String) = dao.observeCertificates(userId)
    fun observePersonalDocs(userId: String) = dao.observePersonalDocs(userId)
    fun observeClassRooms() = dao.observeClassRooms()
    fun observeMemberships(userId: String) = dao.observeMemberships(userId)
    fun observeAllMemberships() = dao.observeAllMemberships()
    fun observeAllClassroomMessages() = dao.observeAllClassroomMessages()
    fun observeAllPdfs() = dao.observeAllPdfs()
    fun observeAllHighlights(userId: String) = dao.observeAllHighlights(userId)
    fun observeHighlightsForPdf(pdfId: String) = dao.observeHighlightsForPdf(pdfId)
    fun observeQrRequests(userId: String) = dao.observeQrRequests(userId)
    fun observeAllQrRequests() = dao.observeAllQrRequests()
    fun observeSyncQueue(userId: String) = dao.observeSyncQueue(userId)
    fun observeNotifications(userId: String) = dao.observeNotifications(userId)
    suspend fun getUnreadNotifications(userId: String) = dao.getUnreadNotifications(userId)

    suspend fun getUserById(userId: String) = dao.getUserById(userId)
    suspend fun getEducationsForUser(userId: String) = dao.getEducationsForUser(userId)
    suspend fun getSubjectsForUser(userId: String) = dao.getSubjectsForUser(userId)
    suspend fun getAttendanceForUser(userId: String) = dao.getAttendanceForUser(userId)
    suspend fun getCertificatesForUser(userId: String) = dao.getCertificatesForUser(userId)
    suspend fun getPersonalDocsForUser(userId: String) = dao.getPersonalDocsForUser(userId)
    suspend fun getClassRoomByCode(code: String) = dao.getClassRoomByCode(code)

    suspend fun login(identifierInput: String, passwordInput: String): AuthResult {
        val cleanId = identifierInput.trim().replace(" ", "")
        if (cleanId.isEmpty() || passwordInput.isEmpty()) {
            return AuthResult.Error("Please enter your Student ID / Phone Number and password.")
        }
        val user = dao.findUserForLogin(cleanId, cleanId)
            ?: return AuthResult.Error(
                "Account not found on this device. Use \"Sign in with Google\" or \"Log in with Phone OTP\" to sync your cloud account."
            )
        if (user.password.isNotBlank() && user.password != passwordInput) {
            return AuthResult.Error("Incorrect password! Please check your password or tap Forgot password.")
        }
        prefs.setActiveUserId(user.id)
        return AuthResult.Success(user)
    }

    suspend fun setActiveSessionUserId(userId: String?) {
        prefs.setActiveUserId(userId)
    }

    suspend fun logout() {
        prefs.setActiveUserId(null)
    }

    suspend fun findUserForReset(identifier: String): UserEntity? {
        val clean = identifier.trim().replace(" ", "")
        return dao.findUserForLogin(clean, clean) ?: dao.getUserByPhoneOrEmail(clean, identifier.trim())
    }

    suspend fun updatePassword(userId: String, newPassword: String) {
        val user = dao.getUserById(userId) ?: return
        dao.insertUser(user.copy(password = newPassword))
    }

    suspend fun generateUniqueStudentCode(): String {
        val existing = dao.getAllStudentCodes().toSet()
        return StudentCodeGenerator.generateUniqueCode(existing)
    }

    suspend fun registerCompleteAccount(
        role: UserRole,
        studentCode: String,
        phone: String,
        email: String,
        fullName: String,
        dob: String,
        gender: String,
        address: String,
        fatherName: String,
        motherName: String,
        parentPhone: String,
        currentLevel: String,
        password: String,
        appPin: String,
        educations: List<EducationEntity>,
        isOnline: Boolean,
        overrideUserId: String? = null
    ): AuthResult {
        val userId = overrideUserId?.takeIf { it.isNotBlank() } ?: "user_${UUID.randomUUID().toString().take(8)}"
        val existingByContact = dao.getUserByPhoneOrEmail(phone.trim(), email.trim())
        if (existingByContact != null && existingByContact.id != userId) {
            return AuthResult.Error("An account with this phone number or email already exists.")
        }
        val newUser = UserEntity(
            id = userId,
            studentCode = studentCode,
            role = role.name,
            fullName = fullName.trim(),
            email = email.trim(),
            phone = phone.trim(),
            password = password,
            dob = dob.trim(),
            gender = gender.trim(),
            address = address.trim(),
            fatherName = fatherName.trim(),
            motherName = motherName.trim(),
            parentPhone = parentPhone.trim(),
            appPin = appPin.ifBlank { "1234" },
            currentEducationLevel = currentLevel
        )
        dao.insertUser(newUser)

        val savedEdus = educations.map { it.copy(userId = userId) }
        if (savedEdus.isNotEmpty()) {
            dao.insertEducations(savedEdus)
            val ongoing = savedEdus.firstOrNull { it.isOngoing } ?: savedEdus.last()
            val defaultSubjects = listOf(
                SubjectEntity("sub_${UUID.randomUUID().toString().take(6)}", ongoing.id, userId, "Core Subject 1", "SUB101", "Faculty"),
                SubjectEntity("sub_${UUID.randomUUID().toString().take(6)}", ongoing.id, userId, "Core Subject 2", "SUB102", "Faculty")
            )
            dao.insertSubjects(defaultSubjects)
        }

        if (!isOnline) {
            enqueueSync(userId, "USER_PROFILE", "Registered account $studentCode")
        }
        prefs.setActiveUserId(userId)
        return AuthResult.Success(newUser)
    }

    suspend fun hydrateFromRemoteBundle(bundle: RemoteUserBundle): UserEntity {
        val remoteUid = bundle.profile.userId.ifBlank { bundle.profile.id }
        val existingLocal = dao.getUserById(remoteUid)
        val userEntity = bundle.profile.toEntity(localPassword = existingLocal?.password ?: "")
            .copy(photoUri = existingLocal?.photoUri?.takeIf { it.isNotBlank() } ?: bundle.profile.photoUri)
        dao.insertUser(userEntity)

        if (bundle.educations.isNotEmpty()) {
            dao.insertEducations(bundle.educations.map { it.toEntity() })
        }
        if (bundle.subjects.isNotEmpty()) {
            dao.insertSubjects(bundle.subjects.map { it.toEntity() })
        }
        if (bundle.attendance.isNotEmpty()) {
            dao.insertAttendanceList(bundle.attendance.map { it.toEntity() })
        }
        if (bundle.certificates.isNotEmpty()) {
            val existingCerts = dao.getCertificatesForUser(remoteUid).associateBy { it.id }
            val mergedCerts = bundle.certificates.map { remoteCert ->
                val localCert = existingCerts[remoteCert.id]
                val existingPath = localCert?.filePath?.takeIf { it.isNotBlank() && File(it).exists() }
                val path = existingPath ?: if (!remoteCert.inlineBase64.isNullOrBlank()) {
                    val ext = if (remoteCert.mimeType.contains("pdf")) "pdf" else "jpg"
                    LocalFileAndPdfManager.writeBase64ToVault(context, remoteCert.inlineBase64, "cert_${remoteCert.id}.$ext")
                } else ""
                remoteCert.toEntity(path)
            }
            dao.insertCertificates(mergedCerts)
        }
        if (bundle.personalDocs.isNotEmpty()) {
            val existingDocs = dao.getPersonalDocsForUser(remoteUid).associateBy { it.id }
            val mergedDocs = bundle.personalDocs.map { remoteDoc ->
                val existingPath = existingDocs[remoteDoc.id]?.filePath?.takeIf { it.isNotBlank() && File(it).exists() } ?: ""
                remoteDoc.toEntity(existingPath)
            }
            dao.insertPersonalDocs(mergedDocs)
        }

        prefs.setActiveUserId(remoteUid)
        return userEntity
    }

    suspend fun mergeRemoteClassrooms(uid: String, rooms: List<FirestoreClassroom>, isTeacher: Boolean) {
        if (rooms.isEmpty()) return
        dao.insertClassRooms(rooms.map { it.toEntity() })
        val memberships = mutableListOf<ClassMembershipEntity>()
        rooms.forEach { room ->
            if (!isTeacher && uid in room.memberUids) {
                memberships.add(
                    ClassMembershipEntity(
                        id = "mem_${uid}_${room.classCode}",
                        classCode = room.classCode,
                        studentId = uid,
                        joinedAt = room.createdAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                )
            }
            if (isTeacher && room.teacherId == uid) {
                room.memberUids.forEach { memberUid ->
                    memberships.add(
                        ClassMembershipEntity(
                            id = "mem_${memberUid}_${room.classCode}",
                            classCode = room.classCode,
                            studentId = memberUid,
                            joinedAt = room.createdAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                        )
                    )
                }
            }
        }
        if (memberships.isNotEmpty()) {
            dao.insertMemberships(memberships)
        }
    }

    suspend fun mergeRemoteClassroomMessages(
        uid: String,
        userRole: String,
        messages: List<FirestoreClassroomMessage>,
        roomsByCode: Map<String, ClassRoomEntity>,
        sessionStartMillis: Long
    ) {
        messages.forEach { remoteMsg ->
            val existing = dao.getClassroomMessageById(remoteMsg.id)
            val entity = remoteMsg.toEntity()
            dao.insertClassroomMessage(entity)

            if (existing == null) {
                val isTeacher = userRole == UserRole.TEACHER.name
                val shouldNotifyThisUser = (remoteMsg.complaint && isTeacher) || (!remoteMsg.complaint && !isTeacher)
                if (shouldNotifyThisUser) {
                    val room = roomsByCode[remoteMsg.classCode]
                    val subjectName = room?.subjectName ?: remoteMsg.classCode
                    val notifTitle = if (remoteMsg.complaint) {
                        "Anonymous Complaint • $subjectName"
                    } else {
                        "$subjectName • ${remoteMsg.senderDisplayName}"
                    }
                    val notifBody = "${remoteMsg.title}: ${remoteMsg.message}"
                    dao.insertNotification(
                        AppNotificationEntity(
                            id = "notif_msg_${remoteMsg.id}",
                            userId = uid,
                            title = notifTitle,
                            message = notifBody,
                            type = if (remoteMsg.complaint) "COMPLAINT" else "CLASS_MESSAGE",
                            createdAt = remoteMsg.createdAtMillis
                        )
                    )
                    val isLiveOrRecent = remoteMsg.createdAtMillis >= sessionStartMillis - 5 * 60_000L
                    if (isLiveOrRecent) {
                        NetworkAndNotificationHelper.sendClassroomNotification(
                            context,
                            remoteMsg.id.hashCode(),
                            notifTitle,
                            notifBody
                        )
                    }
                }
            }
        }
    }

    suspend fun mergeRemoteClassroomPdfs(pdfs: List<FirestoreClassroomPdf>) {
        if (pdfs.isEmpty()) return
        val entities = pdfs.map { remotePdf ->
            val existingLocal = dao.getPdfById(remotePdf.id)
            val existingPath = existingLocal?.filePath?.takeIf { it.isNotBlank() && File(it).exists() }
            val resolvedPath = existingPath ?: if (!remotePdf.inlineBase64.isNullOrBlank()) {
                LocalFileAndPdfManager.writeBase64ToVault(context, remotePdf.inlineBase64, "pdf_${remotePdf.id}.pdf")
            } else {
                ""
            }
            remotePdf.toEntity(resolvedPath, existingLocal)
        }
        dao.insertPdfs(entities)
    }

    suspend fun mergeRemoteQrRequests(
        uid: String,
        requests: List<FirestoreQrRequest>,
        sessionStartMillis: Long
    ) {
        requests.forEach { remoteReq ->
            val existing = dao.getQrRequestById(remoteReq.id)
            dao.insertQrRequest(remoteReq.toEntity())
            if (!remoteReq.approvedInlineBase64.isNullOrBlank() && remoteReq.status == QrRequestStatus.APPROVED.name) {
                val ext = if (remoteReq.approvedMimeType.contains("pdf")) "pdf" else "jpg"
                LocalFileAndPdfManager.writeBase64ToVault(
                    context,
                    remoteReq.approvedInlineBase64,
                    "qr_cert_${remoteReq.id}.$ext"
                )
            }
            if (existing == null && remoteReq.studentId == uid && remoteReq.status == QrRequestStatus.PENDING.name) {
                val title = "New QR Access Request"
                val msg = "${remoteReq.requesterName} wants to view a certificate."
                dao.insertNotification(
                    AppNotificationEntity(
                        id = "notif_qr_${remoteReq.id}",
                        userId = uid,
                        title = title,
                        message = msg,
                        type = "QR_REQUEST",
                        createdAt = remoteReq.requestedAt
                    )
                )
                if (remoteReq.requestedAt >= sessionStartMillis - 5 * 60_000L) {
                    NetworkAndNotificationHelper.sendClassroomNotification(
                        context,
                        remoteReq.id.hashCode(),
                        title,
                        msg
                    )
                }
            }
        }
    }

    suspend fun enqueueSync(userId: String, entityType: String, summary: String) {
        dao.insertSyncItem(
            SyncQueueEntity(
                id = "sync_${UUID.randomUUID().toString().take(8)}",
                userId = userId,
                entityType = entityType,
                summary = summary,
                createdAt = System.currentTimeMillis(),
                status = SyncStatus.PENDING.name
            )
        )
    }

    suspend fun syncPendingNow(userId: String): Int {
        val pending = dao.getPendingSyncItems(userId)
        if (pending.isEmpty()) return 0
        dao.markAllSynced(userId)
        dao.insertNotification(
            AppNotificationEntity(
                id = "notif_${UUID.randomUUID().toString().take(8)}",
                userId = userId,
                title = "Offline Data Synced",
                message = "${pending.size} pending offline update(s) synced cleanly.",
                type = "SYNC",
                createdAt = System.currentTimeMillis()
            )
        )
        return pending.size
    }

    suspend fun markAttendance(
        userId: String,
        educationId: String,
        subjectId: String,
        dateIso: String,
        status: AttendanceStatus,
        isOnline: Boolean
    ): AttendanceRecordEntity {
        val record = AttendanceRecordEntity(
            id = "att_${userId}_${dateIso}_$subjectId",
            userId = userId,
            educationId = educationId,
            subjectId = subjectId,
            dateIso = dateIso,
            status = status.name,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.insertAttendance(record)
        if (!isOnline) {
            enqueueSync(userId, "ATTENDANCE", "$dateIso marked ${status.label}")
        }
        return record
    }

    suspend fun markAllSubjectsForDate(
        userId: String,
        educationId: String,
        subjectIds: List<String>,
        dateIso: String,
        status: AttendanceStatus,
        isOnline: Boolean
    ): List<AttendanceRecordEntity> {
        val targets = if (subjectIds.isEmpty()) listOf("") else subjectIds
        val records = targets.map { subId ->
            AttendanceRecordEntity(
                id = "att_${userId}_${dateIso}_$subId",
                userId = userId,
                educationId = educationId,
                subjectId = subId,
                dateIso = dateIso,
                status = status.name,
                updatedAtMillis = System.currentTimeMillis()
            )
        }
        dao.insertAttendanceList(records)
        if (!isOnline) {
            enqueueSync(userId, "ATTENDANCE", "$dateIso (${targets.size} subjects) -> ${status.label}")
        }
        return records
    }

    suspend fun updateEducationDates(
        education: EducationEntity,
        startDate: String,
        approxEndDate: String,
        isOnline: Boolean
    ) {
        dao.insertEducation(education.copy(startDate = startDate, approxEndDate = approxEndDate))
        if (!isOnline) {
            enqueueSync(education.userId, "EDUCATION", "Updated dates for ${education.level}")
        }
    }

    suspend fun updateEducationMarks(
        education: EducationEntity,
        marks: String,
        isOnline: Boolean
    ): EducationEntity {
        val updated = education.copy(marksPercentage = marks.trim())
        dao.insertEducation(updated)
        if (!isOnline) {
            enqueueSync(education.userId, "EDUCATION", "Updated marks for ${education.level}")
        }
        return updated
    }

    suspend fun completeAndAdvanceEducation(
        currentEdu: EducationEntity,
        finalMarks: String,
        endDateIso: String,
        nextEdu: EducationEntity?,
        isOnline: Boolean
    ): EducationTransitionResult {
        val cleanEndDate = endDateIso.trim().ifBlank { SimpleDate.today().toIso() }
        val completedCurrent = currentEdu.copy(
            isOngoing = false,
            endDate = cleanEndDate,
            marksPercentage = finalMarks.trim()
        )
        val updatedEdus = mutableListOf(completedCurrent)
        val seededSubjects = mutableListOf<SubjectEntity>()
        var updatedUser: UserEntity? = null

        if (nextEdu != null) {
            val nextStart = if (nextEdu.startDate.equals(EducationCatalog.START_DATE_UPCOMING, ignoreCase = true) || nextEdu.startDate.isBlank()) {
                cleanEndDate
            } else {
                nextEdu.startDate
            }
            val activatedNext = nextEdu.copy(
                isOngoing = true,
                startDate = nextStart,
                endDate = EducationCatalog.END_DATE_ONGOING
            )
            updatedEdus += activatedNext
            val existingSubs = dao.getSubjectsForUser(currentEdu.userId).filter { it.educationId == activatedNext.id }
            if (existingSubs.isEmpty()) {
                seededSubjects += listOf(
                    SubjectEntity("sub_${UUID.randomUUID().toString().take(6)}", activatedNext.id, currentEdu.userId, "Core Subject 1", "SUB101", "Faculty"),
                    SubjectEntity("sub_${UUID.randomUUID().toString().take(6)}", activatedNext.id, currentEdu.userId, "Core Subject 2", "SUB102", "Faculty")
                )
                dao.insertSubjects(seededSubjects)
            }
            dao.getUserById(currentEdu.userId)?.let { u ->
                val nu = u.copy(currentEducationLevel = activatedNext.level)
                dao.insertUser(nu)
                updatedUser = nu
            }
        }

        dao.insertEducations(updatedEdus)
        if (!isOnline) {
            val summary = if (nextEdu != null) {
                "Completed ${currentEdu.level} & moved to ${nextEdu.level}"
            } else {
                "Completed ${currentEdu.level}"
            }
            enqueueSync(currentEdu.userId, "EDUCATION", summary)
        }
        return EducationTransitionResult(updatedEdus, updatedUser, seededSubjects)
    }

    suspend fun startUpcomingEducation(
        targetEdu: EducationEntity,
        currentOngoingInGroup: EducationEntity?,
        startDateIso: String,
        isOnline: Boolean
    ): EducationTransitionResult {
        val cleanStart = startDateIso.trim().ifBlank { SimpleDate.today().toIso() }
        val updatedEdus = mutableListOf<EducationEntity>()
        val seededSubjects = mutableListOf<SubjectEntity>()

        if (currentOngoingInGroup != null && currentOngoingInGroup.id != targetEdu.id) {
            updatedEdus += currentOngoingInGroup.copy(
                isOngoing = false,
                endDate = cleanStart
            )
        }

        val activated = targetEdu.copy(
            isOngoing = true,
            startDate = cleanStart,
            endDate = EducationCatalog.END_DATE_ONGOING
        )
        updatedEdus += activated

        val existingSubs = dao.getSubjectsForUser(targetEdu.userId).filter { it.educationId == activated.id }
        if (existingSubs.isEmpty()) {
            seededSubjects += listOf(
                SubjectEntity("sub_${UUID.randomUUID().toString().take(6)}", activated.id, targetEdu.userId, "Core Subject 1", "SUB101", "Faculty"),
                SubjectEntity("sub_${UUID.randomUUID().toString().take(6)}", activated.id, targetEdu.userId, "Core Subject 2", "SUB102", "Faculty")
            )
            dao.insertSubjects(seededSubjects)
        }

        val updatedUser = dao.getUserById(targetEdu.userId)?.let { u ->
            val nu = u.copy(currentEducationLevel = activated.level)
            dao.insertUser(nu)
            nu
        }

        dao.insertEducations(updatedEdus)
        if (!isOnline) {
            enqueueSync(targetEdu.userId, "EDUCATION", "Started ${activated.level}")
        }
        return EducationTransitionResult(updatedEdus, updatedUser, seededSubjects)
    }

    suspend fun addSubject(
        userId: String,
        educationId: String,
        name: String,
        code: String,
        teacherName: String,
        isOnline: Boolean
    ): SubjectEntity {
        val subject = SubjectEntity(
            id = "sub_${UUID.randomUUID().toString().take(8)}",
            educationId = educationId,
            userId = userId,
            name = name.trim(),
            code = code.trim().uppercase(),
            teacherName = teacherName.trim().ifEmpty { "Course Faculty" }
        )
        dao.insertSubject(subject)
        if (!isOnline) {
            enqueueSync(userId, "SUBJECT", "Added subject ${subject.name}")
        }
        return subject
    }

    suspend fun uploadCertificate(
        userId: String,
        educationId: String,
        title: String,
        type: String,
        issueDate: String,
        uri: Uri,
        isPdf: Boolean,
        isOnline: Boolean
    ): CertificateEntity {
        val ext = if (isPdf) "pdf" else "jpg"
        val (path, _) = LocalFileAndPdfManager.copyUriToInternalVault(context, uri, "cert", ext)
        val cert = CertificateEntity(
            id = "cert_${UUID.randomUUID().toString().take(8)}",
            userId = userId,
            educationId = educationId,
            title = title.trim(),
            type = type.trim(),
            issueDate = issueDate.trim(),
            filePath = path,
            mimeType = if (isPdf) "application/pdf" else "image/jpeg",
            isCached = true
        )
        dao.insertCertificate(cert)
        if (!isOnline) {
            enqueueSync(userId, "CERTIFICATE", "Uploaded ${cert.title}")
        }
        return cert
    }

    suspend fun uploadPersonalDocument(
        userId: String,
        category: String,
        title: String,
        docNumberMasked: String,
        issueDate: String,
        uri: Uri,
        isPdf: Boolean,
        isOnline: Boolean
    ): PersonalDocumentEntity {
        val ext = if (isPdf) "pdf" else "jpg"
        val (path, _) = LocalFileAndPdfManager.copyUriToInternalVault(context, uri, "pdoc", ext)
        val doc = PersonalDocumentEntity(
            id = "pdoc_${UUID.randomUUID().toString().take(8)}",
            userId = userId,
            category = category,
            title = title.trim(),
            docNumberMasked = docNumberMasked.trim(),
            issueDate = issueDate.trim(),
            filePath = path,
            mimeType = if (isPdf) "application/pdf" else "image/jpeg",
            isSensitive = true
        )
        dao.insertPersonalDoc(doc)
        if (!isOnline) {
            enqueueSync(userId, "PERSONAL_DOC", "Added sensitive doc ${doc.title}")
        }
        return doc
    }

    suspend fun createClassRoom(
        teacher: UserEntity,
        subjectName: String,
        institutionName: String,
        themeColorHex: Long? = null,
        isOnline: Boolean
    ): ClassRoomEntity {
        val letters = ('A'..'Z').filter { it != 'O' && it != 'I' }
        val code = "${subjectName.take(2).uppercase().padEnd(2, 'C')}${(100..999).random()}${letters.random()}"
        val existingHexes = dao.observeClassRooms().first().map { it.themeColorHex }
        val chosenColor = themeColorHex ?: ClassroomPalette.pickNextUnused(existingHexes)
        val room = ClassRoomEntity(
            id = "cls_${code}",
            classCode = code,
            subjectName = subjectName.trim(),
            teacherId = teacher.id,
            teacherName = teacher.fullName,
            institutionName = institutionName.trim().ifEmpty { "Campus Department" },
            createdAt = System.currentTimeMillis(),
            themeColorHex = chosenColor
        )
        dao.insertClassRoom(room)
        if (!isOnline) {
            enqueueSync(teacher.id, "CLASSROOM", "Created class $code")
        }
        return room
    }

    suspend fun saveJoinedCloudClassroom(student: UserEntity, room: ClassRoomEntity) {
        dao.insertClassRoom(room)
        dao.insertMembership(
            ClassMembershipEntity(
                id = "mem_${student.id}_${room.classCode}",
                classCode = room.classCode,
                studentId = student.id,
                joinedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun joinClassRoom(student: UserEntity, classCodeInput: String): String? {
        val code = classCodeInput.trim().uppercase()
        val room = dao.getClassRoomByCode(code) ?: return "Class code '$code' not found. Ask your teacher for a valid Class Code."
        saveJoinedCloudClassroom(student, room)
        return null
    }

    suspend fun sendClassroomAnnouncement(
        teacher: UserEntity,
        classCode: String,
        title: String,
        message: String,
        isOnline: Boolean
    ): SentMessageResult {
        val room = dao.getClassRoomByCode(classCode)
        val cleanTitle = title.trim().ifEmpty { "Class Update" }
        val cleanMessage = message.trim()
        val now = System.currentTimeMillis()
        val msgEntity = ClassroomMessageEntity(
            id = "cmsg_${UUID.randomUUID().toString().take(8)}",
            classCode = classCode,
            senderDisplayName = teacher.fullName,
            isComplaint = false,
            title = cleanTitle,
            message = cleanMessage,
            createdAt = now
        )
        dao.insertClassroomMessage(msgEntity)

        val classroomStudents = dao.getMembershipsForClass(classCode)
            .map { it.studentId }
            .distinct()
            .filter { it != teacher.id }

        if (room != null) {
            classroomStudents.forEach { studentId ->
                dao.insertNotification(
                    AppNotificationEntity(
                        id = "notif_msg_${msgEntity.id}_$studentId",
                        userId = studentId,
                        title = "${room.subjectName} • ${teacher.fullName}",
                        message = "$cleanTitle: $cleanMessage",
                        type = "CLASS_MESSAGE",
                        createdAt = now
                    )
                )
            }
        }

        if (!isOnline) {
            enqueueSync(teacher.id, "CLASS_MESSAGE", "Sent message to ${room?.subjectName ?: classCode} (${classroomStudents.size} students)")
        }
        return SentMessageResult(room, msgEntity, classroomStudents.size)
    }

    suspend fun sendAnonymousComplaint(
        senderUserId: String,
        classCode: String,
        title: String,
        message: String,
        isOnline: Boolean
    ): SentMessageResult {
        val room = dao.getClassRoomByCode(classCode)
        val cleanTitle = title.trim().ifEmpty { "Student Feedback" }
        val cleanMessage = message.trim()
        val now = System.currentTimeMillis()

        // Store zero student identity so teacher never sees student name or ID
        val msgEntity = ClassroomMessageEntity(
            id = "cmsg_${UUID.randomUUID().toString().take(8)}",
            classCode = classCode,
            senderDisplayName = "Anonymous Student",
            isComplaint = true,
            title = cleanTitle,
            message = cleanMessage,
            createdAt = now
        )
        dao.insertClassroomMessage(msgEntity)

        if (room != null) {
            dao.insertNotification(
                AppNotificationEntity(
                    id = "notif_msg_${msgEntity.id}",
                    userId = room.teacherId,
                    title = "Anonymous Complaint • ${room.subjectName}",
                    message = "$cleanTitle: $cleanMessage",
                    type = "COMPLAINT",
                    createdAt = now
                )
            )
        }

        if (!isOnline) {
            enqueueSync(senderUserId, "COMPLAINT", "Sent anonymous feedback for ${room?.subjectName ?: classCode}")
        }
        return SentMessageResult(room, msgEntity, 1)
    }

    suspend fun uploadPdf(
        owner: UserEntity,
        classCode: String,
        subjectId: String,
        title: String,
        isTeacherPdf: Boolean,
        permission: PdfPermission,
        uri: Uri,
        isOnline: Boolean
    ): PdfFileEntity {
        val (path, bytes) = LocalFileAndPdfManager.copyUriToInternalVault(context, uri, "pdf", "pdf")
        val pageCount = LocalFileAndPdfManager.getPdfPageCount(path)
        val sizeLabel = LocalFileAndPdfManager.formatFileSize(bytes)
        val pdf = PdfFileEntity(
            id = "pdf_${UUID.randomUUID().toString().take(8)}",
            classCode = classCode,
            subjectId = subjectId,
            ownerId = owner.id,
            ownerName = owner.fullName,
            title = title.trim(),
            isTeacherPdf = isTeacherPdf,
            filePath = path,
            cachedPath = path,
            totalPages = pageCount,
            fileSizeLabel = sizeLabel,
            uploadedDate = SimpleDate.today().toIso(),
            permission = permission.name,
            isOpened = !isTeacherPdf,
            lastOpenedPage = 0,
            searchableText = "$title $classCode Uploaded by ${owner.fullName}"
        )
        dao.insertPdf(pdf)
        if (!isOnline) {
            enqueueSync(owner.id, "PDF", "Uploaded PDF ${pdf.title}")
        }
        return pdf
    }

    suspend fun markPdfOpened(pdf: PdfFileEntity) {
        if (!pdf.isOpened) {
            dao.insertPdf(pdf.copy(isOpened = true, cachedPath = pdf.filePath))
        }
    }

    suspend fun updatePdfPageState(pdfId: String, lastPage: Int, bookmarkedCsv: String) {
        val pdf = dao.getPdfById(pdfId) ?: return
        dao.insertPdf(pdf.copy(lastOpenedPage = lastPage, bookmarkedPagesCsv = bookmarkedCsv, isOpened = true))
    }

    suspend fun addHighlight(
        pdfId: String,
        userId: String,
        pageNumber: Int,
        snippet: String,
        note: String,
        colorHex: Long,
        normY: Float,
        isOnline: Boolean
    ) {
        dao.insertHighlight(
            HighlightEntity(
                id = "hl_${UUID.randomUUID().toString().take(8)}",
                pdfId = pdfId,
                userId = userId,
                pageNumber = pageNumber,
                snippet = snippet.trim(),
                note = note.trim(),
                colorHex = colorHex,
                normY = normY,
                createdAt = System.currentTimeMillis()
            )
        )
        if (!isOnline) {
            enqueueSync(userId, "HIGHLIGHT", "Added highlight note on page ${pageNumber + 1}")
        }
    }

    suspend fun deleteHighlight(id: String) {
        dao.deleteHighlight(id)
    }

    suspend fun lookupPublicQrProfile(studentCodeInput: String): PublicQrProfile? {
        val clean = studentCodeInput.trim().replace(" ", "")
        val user = dao.getUserByStudentCode(clean) ?: return null
        val edus = dao.getEducationsForUser(user.id)
        val ongoing = edus.firstOrNull { it.isOngoing } ?: edus.lastOrNull()
        val inst = ongoing?.institutionName ?: "Registered Student"
        val certs = dao.getCertificatesForUser(user.id)
        return PublicQrProfile(user, inst, certs)
    }

    suspend fun createQrAccessRequest(
        studentId: String,
        studentCode: String,
        requesterName: String
    ): QrAccessRequestEntity {
        val req = QrAccessRequestEntity(
            id = "qr_${UUID.randomUUID().toString().take(8)}",
            studentId = studentId,
            studentCode = studentCode,
            requesterName = requesterName.trim().ifEmpty { "External Verifier" },
            requesterDevice = "Scanned Phone",
            status = QrRequestStatus.PENDING.name,
            requestedAt = System.currentTimeMillis()
        )
        dao.insertQrRequest(req)
        dao.insertNotification(
            AppNotificationEntity(
                id = "notif_qr_${req.id}",
                userId = studentId,
                title = "New QR Access Request",
                message = "${req.requesterName} wants to view a certificate.",
                type = "QR_REQUEST",
                createdAt = System.currentTimeMillis()
            )
        )
        return req
    }

    suspend fun approveQrRequest(
        request: QrAccessRequestEntity,
        certificateId: String,
        allowDownload: Boolean
    ): QrAccessRequestEntity {
        val now = System.currentTimeMillis()
        val updated = request.copy(
            status = QrRequestStatus.APPROVED.name,
            approvedCertificateId = certificateId,
            allowDownload = allowDownload,
            approvedAt = now,
            expiresAt = now + 5 * 60 * 1000L
        )
        dao.insertQrRequest(updated)
        return updated
    }

    suspend fun rejectQrRequest(request: QrAccessRequestEntity): QrAccessRequestEntity {
        val updated = request.copy(status = QrRequestStatus.REJECTED.name)
        dao.insertQrRequest(updated)
        return updated
    }

    suspend fun updateUserProfile(user: UserEntity, isOnline: Boolean) {
        dao.insertUser(user)
        if (!isOnline) {
            enqueueSync(user.id, "PROFILE", "Updated profile details")
        }
    }

    suspend fun markNotificationsRead(userId: String) {
        dao.markAllNotificationsRead(userId)
    }
}
