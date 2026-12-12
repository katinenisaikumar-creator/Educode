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
import com.example.ui.theme.ClassroomPalette
import com.example.util.LocalFileAndPdfManager
import com.example.util.SimpleDate
import com.example.util.StudentCodeGenerator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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

class StudentRepository(
    private val context: Context,
    private val dao: StudentDao,
    val prefs: SessionPreferences
) {
    val activeUserId: Flow<String?> = prefs.activeUserId
    val simulatedOffline: Flow<Boolean> = prefs.simulatedOffline

    suspend fun initializeDemoData() {
        DemoDataSeeder.seedIfNeeded(context, dao, prefs)
    }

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
    fun observeSyncQueue(userId: String) = dao.observeSyncQueue(userId)
    fun observeNotifications(userId: String) = dao.observeNotifications(userId)
    suspend fun getUnreadNotifications(userId: String) = dao.getUnreadNotifications(userId)

    suspend fun login(identifierInput: String, passwordInput: String): AuthResult {
        val cleanId = identifierInput.trim().replace(" ", "")
        if (cleanId.isEmpty() || passwordInput.isEmpty()) {
            return AuthResult.Error("Please enter your Student ID / Phone Number and password.")
        }
        val user = dao.findUserForLogin(cleanId, cleanId)
            ?: return AuthResult.Error("Account not found! Check your Student ID / Phone Number or create a new account.")
        if (user.password != passwordInput) {
            return AuthResult.Error("Incorrect password! Please check your password or tap Forgot password.")
        }
        prefs.setActiveUserId(user.id)
        return AuthResult.Success(user)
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
        isOnline: Boolean
    ): AuthResult {
        val existing = dao.getUserByPhoneOrEmail(phone.trim(), email.trim())
        if (existing != null) {
            return AuthResult.Error("An account with this phone number or email already exists.")
        }
        val userId = "user_${UUID.randomUUID().toString().take(8)}"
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
    ) {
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
    }

    suspend fun markAllSubjectsForDate(
        userId: String,
        educationId: String,
        subjectIds: List<String>,
        dateIso: String,
        status: AttendanceStatus,
        isOnline: Boolean
    ) {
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

    suspend fun addSubject(
        userId: String,
        educationId: String,
        name: String,
        code: String,
        teacherName: String,
        isOnline: Boolean
    ) {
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
    ) {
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
    ) {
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
            id = "cls_${UUID.randomUUID().toString().take(8)}",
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

    suspend fun joinClassRoom(student: UserEntity, classCodeInput: String): String? {
        val code = classCodeInput.trim().uppercase()
        val room = dao.getClassRoomByCode(code) ?: return "Class code '$code' not found. Ask your teacher for a valid Class Code."
        dao.insertMembership(
            ClassMembershipEntity(
                id = "mem_${student.id}_$code",
                classCode = code,
                studentId = student.id,
                joinedAt = System.currentTimeMillis()
            )
        )
        return null
    }

    suspend fun sendClassroomAnnouncement(
        teacher: UserEntity,
        classCode: String,
        title: String,
        message: String,
        isOnline: Boolean
    ): Int {
        val room = dao.getClassRoomByCode(classCode) ?: return 0
        val cleanTitle = title.trim().ifEmpty { "Class Update" }
        val cleanMessage = message.trim()
        val now = System.currentTimeMillis()

        dao.insertClassroomMessage(
            ClassroomMessageEntity(
                id = "cmsg_${UUID.randomUUID().toString().take(8)}",
                classCode = classCode,
                senderDisplayName = teacher.fullName,
                isComplaint = false,
                title = cleanTitle,
                message = cleanMessage,
                createdAt = now
            )
        )

        // Notify ONLY students joined in this specific classroom
        val classroomStudents = dao.getMembershipsForClass(classCode)
            .map { it.studentId }
            .distinct()
            .filter { it != teacher.id }

        classroomStudents.forEach { studentId ->
            dao.insertNotification(
                AppNotificationEntity(
                    id = "notif_${UUID.randomUUID().toString().take(8)}",
                    userId = studentId,
                    title = "${room.subjectName} • ${teacher.fullName}",
                    message = "$cleanTitle: $cleanMessage",
                    type = "CLASS_MESSAGE",
                    createdAt = now
                )
            )
        }

        if (!isOnline) {
            enqueueSync(teacher.id, "CLASS_MESSAGE", "Sent message to ${room.subjectName} (${classroomStudents.size} students)")
        }
        return classroomStudents.size
    }

    suspend fun sendAnonymousComplaint(
        senderUserId: String,
        classCode: String,
        title: String,
        message: String,
        isOnline: Boolean
    ): ClassRoomEntity? {
        val room = dao.getClassRoomByCode(classCode) ?: return null
        val cleanTitle = title.trim().ifEmpty { "Student Feedback" }
        val cleanMessage = message.trim()
        val now = System.currentTimeMillis()

        // Store zero student identity so teacher never sees student name or ID
        dao.insertClassroomMessage(
            ClassroomMessageEntity(
                id = "cmsg_${UUID.randomUUID().toString().take(8)}",
                classCode = classCode,
                senderDisplayName = "Anonymous Student",
                isComplaint = true,
                title = cleanTitle,
                message = cleanMessage,
                createdAt = now
            )
        )

        dao.insertNotification(
            AppNotificationEntity(
                id = "notif_${UUID.randomUUID().toString().take(8)}",
                userId = room.teacherId,
                title = "Anonymous Complaint • ${room.subjectName}",
                message = "$cleanTitle: $cleanMessage",
                type = "COMPLAINT",
                createdAt = now
            )
        )

        if (!isOnline) {
            enqueueSync(senderUserId, "COMPLAINT", "Sent anonymous feedback for ${room.subjectName}")
        }
        return room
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
    ) {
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
        val certs = dao.getCertificatesForUser(user.id) // Sensitive PersonalDocs NEVER queried or returned!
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
                id = "notif_${UUID.randomUUID().toString().take(8)}",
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
    ) {
        val now = System.currentTimeMillis()
        dao.insertQrRequest(
            request.copy(
                status = QrRequestStatus.APPROVED.name,
                approvedCertificateId = certificateId,
                allowDownload = allowDownload,
                approvedAt = now,
                expiresAt = now + 5 * 60 * 1000L
            )
        )
    }

    suspend fun rejectQrRequest(request: QrAccessRequestEntity) {
        dao.insertQrRequest(request.copy(status = QrRequestStatus.REJECTED.name))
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
