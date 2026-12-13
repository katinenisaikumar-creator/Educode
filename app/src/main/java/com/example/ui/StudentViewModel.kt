package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PublicQrProfile
import com.example.data.StudentRepository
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
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.data.remote.FirestoreClassroom
import com.example.data.remote.FirestoreQrRequest
import com.example.data.remote.FirestoreSyncRepository
import com.example.util.LocalFileAndPdfManager
import com.example.util.NetworkAndNotificationHelper
import com.example.util.SimpleDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class MainTab(val label: String) {
    HOME("Home"),
    CLASSROOM("Classroom"),
    ATTENDANCE("Attendance"),
    PERSONAL("Personal"),
    PROFILE("Profile")
}

@OptIn(ExperimentalCoroutinesApi::class)
class StudentViewModel(
    private val appContext: Context,
    private val currentUserId: String,
    val repo: StudentRepository,
    private val cloudRepo: FirestoreSyncRepository
) : ViewModel() {

    private val sessionStartMillis = System.currentTimeMillis()
    private val cloudJobs = mutableListOf<Job>()

    val activeUserId: StateFlow<String?> = MutableStateFlow(currentUserId).asStateFlow()

    private val deviceOnline = NetworkAndNotificationHelper.observeDeviceOnline(appContext)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val simulatedOffline: StateFlow<Boolean> = repo.simulatedOffline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isOnline: StateFlow<Boolean> = combine(deviceOnline, simulatedOffline) { dev, simOff ->
        dev && !simOff
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val currentUser: StateFlow<UserEntity?> = repo.observeUser(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val educations: StateFlow<List<EducationEntity>> = repo.observeEducations(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subjects: StateFlow<List<SubjectEntity>> = repo.observeSubjects(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val attendanceRecords: StateFlow<List<AttendanceRecordEntity>> = repo.observeAttendance(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val certificates: StateFlow<List<CertificateEntity>> = repo.observeCertificates(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personalDocs: StateFlow<List<PersonalDocumentEntity>> = repo.observePersonalDocs(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val classRooms: StateFlow<List<ClassRoomEntity>> = repo.observeClassRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memberships: StateFlow<List<ClassMembershipEntity>> = repo.observeMemberships(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMemberships: StateFlow<List<ClassMembershipEntity>> = repo.observeAllMemberships()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val classroomMessages: StateFlow<List<ClassroomMessageEntity>> = repo.observeAllClassroomMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPdfs: StateFlow<List<PdfFileEntity>> = repo.observeAllPdfs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHighlights: StateFlow<List<HighlightEntity>> = repo.observeAllHighlights(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Shows both incoming requests for student & outgoing requests made as verifier
    val qrRequests: StateFlow<List<QrAccessRequestEntity>> = repo.observeAllQrRequests()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _remoteQrRequestsById = MutableStateFlow<Map<String, FirestoreQrRequest>>(emptyMap())
    val remoteQrRequestsById: StateFlow<Map<String, FirestoreQrRequest>> = _remoteQrRequestsById.asStateFlow()

    val syncQueue: StateFlow<List<SyncQueueEntity>> = repo.observeSyncQueue(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<AppNotificationEntity>> = repo.observeNotifications(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _showNightCallReminder = MutableStateFlow(false)
    val showNightCallReminder: StateFlow<Boolean> = _showNightCallReminder.asStateFlow()

    private val visibleRemoteClassCodes = MutableStateFlow<List<String>>(emptyList())
    private var wasOffline = false
    private val pushedPhoneNotifIds = mutableSetOf<String>()

    init {
        startCloudSync()
        viewModelScope.launch {
            val unread = repo.getUnreadNotifications(currentUserId)
                .filter { it.type == "CLASS_MESSAGE" || it.type == "COMPLAINT" || it.type == "QR_REQUEST" }
            unread.take(3).forEach { notif ->
                if (pushedPhoneNotifIds.add(notif.id)) {
                    NetworkAndNotificationHelper.sendClassroomNotification(
                        appContext,
                        notif.id.hashCode(),
                        notif.title,
                        notif.message
                    )
                }
            }
        }
        viewModelScope.launch {
            isOnline.collect { online ->
                if (!online) {
                    wasOffline = true
                } else if (wasOffline) {
                    wasOffline = false
                    pushPendingDataAndMarkSynced(showBannerWhenEmpty = false)
                }
            }
        }
    }

    private fun startCloudSync() {
        stopCloudSync()

        // 1. Observe role-scoped classrooms from Cloud Firestore
        cloudJobs += viewModelScope.launch {
            currentUser.filterNotNull()
                .distinctUntilChanged { a, b -> a.id == b.id && a.role == b.role }
                .flatMapLatest { user ->
                    val isTeacher = user.role == UserRole.TEACHER.name
                    val flow = if (isTeacher) {
                        cloudRepo.observeTeacherClassrooms(currentUserId)
                    } else {
                        cloudRepo.observeStudentClassrooms(currentUserId)
                    }
                    flow.catch { err ->
                        if (err is CancellationException) throw err
                        _statusBanner.value = "Classroom cloud sync paused: ${err.localizedMessage ?: "Offline"}"
                    }
                }
                .collect { remoteRooms: List<FirestoreClassroom> ->
                    val isTeacher = currentUser.value?.role == UserRole.TEACHER.name
                    repo.mergeRemoteClassrooms(currentUserId, remoteRooms, isTeacher)
                    visibleRemoteClassCodes.value = remoteRooms.map { it.classCode }.distinct().sorted()
                }
        }

        // 2. Observe live messages & anonymous complaints across all joined/owned classrooms
        cloudJobs += viewModelScope.launch {
            combine(
                visibleRemoteClassCodes,
                currentUser.filterNotNull().distinctUntilChanged { a, b -> a.role == b.role }
            ) { codes, user -> codes to user }
                .flatMapLatest { (codes, user) ->
                    val isTeacher = user.role == UserRole.TEACHER.name
                    if (codes.isEmpty()) {
                        flowOf(emptyList())
                    } else {
                        val perRoomFlows = codes.map { code ->
                            cloudRepo.observeClassroomMessages(code, currentUserId, isTeacher)
                                .catch { err ->
                                    if (err is CancellationException) throw err
                                    emit(emptyList())
                                }
                        }
                        combine(perRoomFlows) { lists -> lists.toList().flatten() }
                    }
                }
                .collect { allMessages ->
                    val role = currentUser.value?.role ?: UserRole.STUDENT.name
                    val roomsMap = classRooms.value.associateBy { it.classCode }
                    repo.mergeRemoteClassroomMessages(
                        uid = currentUserId,
                        userRole = role,
                        messages = allMessages,
                        roomsByCode = roomsMap,
                        sessionStartMillis = sessionStartMillis
                    )
                }
        }

        // 3. Observe live classroom PDFs across all joined/owned classrooms
        cloudJobs += viewModelScope.launch {
            combine(
                visibleRemoteClassCodes,
                currentUser.filterNotNull().distinctUntilChanged { a, b -> a.role == b.role }
            ) { codes, user -> codes to user }
                .flatMapLatest { (codes, user) ->
                    val isTeacher = user.role == UserRole.TEACHER.name
                    if (codes.isEmpty()) {
                        flowOf(emptyList())
                    } else {
                        val perRoomFlows = codes.map { code ->
                            cloudRepo.observeClassroomPdfs(code, currentUserId, isTeacher)
                                .catch { err ->
                                    if (err is CancellationException) throw err
                                    emit(emptyList())
                                }
                        }
                        combine(perRoomFlows) { lists -> lists.toList().flatten() }
                    }
                }
                .collect { allRemotePdfs ->
                    repo.mergeRemoteClassroomPdfs(allRemotePdfs)
                }
        }

        // 4. Observe incoming & outgoing QR access requests across phones
        cloudJobs += viewModelScope.launch {
            combine(
                cloudRepo.observeIncomingQrRequests(currentUserId).catch { err ->
                    if (err is CancellationException) throw err
                    emit(emptyList())
                },
                cloudRepo.observeOutgoingQrRequests(currentUserId).catch { err ->
                    if (err is CancellationException) throw err
                    emit(emptyList())
                }
            ) { incoming, outgoing ->
                (incoming + outgoing).distinctBy { it.id }
            }.collect { merged ->
                _remoteQrRequestsById.value = merged.associateBy { it.id }
                repo.mergeRemoteQrRequests(currentUserId, merged, sessionStartMillis)
            }
        }
    }

    fun stopCloudSync() {
        cloudJobs.forEach { it.cancel() }
        cloudJobs.clear()
    }

    override fun onCleared() {
        stopCloudSync()
        super.onCleared()
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun toggleSimulatedOffline() {
        viewModelScope.launch {
            val next = !repo.simulatedOffline.stateIn(viewModelScope).value
            repo.prefs.setSimulatedOffline(next)
            if (next) {
                _statusBanner.value = "Offline mode enabled. Changes will queue for sync."
            } else {
                pushPendingDataAndMarkSynced(showBannerWhenEmpty = true)
            }
        }
    }

    private suspend fun pushPendingDataAndMarkSynced(showBannerWhenEmpty: Boolean) {
        val user = currentUser.value
        if (user != null) {
            val edus = repo.getEducationsForUser(user.id)
            val subs = repo.getSubjectsForUser(user.id)
            val certs = repo.getCertificatesForUser(user.id)
            val att = repo.getAttendanceForUser(user.id)
            val pdocs = repo.getPersonalDocsForUser(user.id)
            cloudRepo.createOrUpdateUserProfile(user, edus, subs, certs)
            if (att.isNotEmpty()) cloudRepo.upsertAttendanceRecords(att)
            certs.forEach { c ->
                val b64 = LocalFileAndPdfManager.readBase64IfSmall(c.filePath)
                cloudRepo.upsertCertificate(c, b64)
            }
            pdocs.forEach { d -> cloudRepo.upsertPersonalDoc(d) }
        }
        val count = repo.syncPendingNow(currentUserId)
        if (count > 0) {
            _statusBanner.value = "Online! Auto-synced $count queued item(s) to cloud."
        } else if (showBannerWhenEmpty) {
            _statusBanner.value = "Online! All data up to date."
        }
    }

    fun markAttendance(educationId: String, subjectId: String, dateIso: String, status: AttendanceStatus) {
        viewModelScope.launch {
            val rec = repo.markAttendance(currentUserId, educationId, subjectId, dateIso, status, isOnline.value)
            if (!isOnline.value) {
                _statusBanner.value = "Saved offline, will sync when internet comes"
            } else {
                cloudRepo.upsertAttendanceRecords(listOf(rec)).onFailure {
                    repo.enqueueSync(currentUserId, "ATTENDANCE", "$dateIso marked ${status.label}")
                }
            }
        }
    }

    fun markAllToday(educationId: String, subjectIds: List<String>, dateIso: String, status: AttendanceStatus) {
        viewModelScope.launch {
            val recs = repo.markAllSubjectsForDate(currentUserId, educationId, subjectIds, dateIso, status, isOnline.value)
            _showNightCallReminder.value = false
            if (!isOnline.value) {
                _statusBanner.value = "Saved offline, will sync when internet comes"
            } else {
                cloudRepo.upsertAttendanceRecords(recs).onFailure {
                    repo.enqueueSync(currentUserId, "ATTENDANCE", "$dateIso (${recs.size} subjects) -> ${status.label}")
                }
                _statusBanner.value = "Marked $dateIso as ${status.label}"
            }
        }
    }

    fun autoMarkMissedAsUnofficialHoliday(educationId: String, subjectIds: List<String>, dateIso: String) {
        viewModelScope.launch {
            val recs = repo.markAllSubjectsForDate(
                currentUserId, educationId, subjectIds, dateIso, AttendanceStatus.UNOFFICIAL_HOLIDAY, isOnline.value
            )
            _showNightCallReminder.value = false
            if (isOnline.value) {
                cloudRepo.upsertAttendanceRecords(recs)
            }
            _statusBanner.value = "No response after night reminder — marked $dateIso as Unofficial Holiday."
        }
    }

    fun triggerNightCallReminder() {
        _showNightCallReminder.value = true
    }

    fun dismissNightCallReminder() {
        _showNightCallReminder.value = false
    }

    fun sendReminderNotification() {
        NetworkAndNotificationHelper.sendLocalNotification(
            appContext,
            1001,
            "Mark Today's Attendance",
            "Don't forget to mark your classes for ${SimpleDate.today().toDisplay()}."
        )
        _statusBanner.value = "Attendance reminder notification sent!"
    }

    fun updateEducationDates(education: EducationEntity, startDate: String, approxEndDate: String) {
        viewModelScope.launch {
            repo.updateEducationDates(education, startDate, approxEndDate, isOnline.value)
            if (isOnline.value) {
                cloudRepo.upsertEducationDates(education, startDate, approxEndDate)
                _statusBanner.value = "Academic dates updated"
            } else {
                _statusBanner.value = "Saved offline, will sync when internet comes"
            }
        }
    }

    fun updateEducationMarks(education: EducationEntity, marks: String) {
        viewModelScope.launch {
            val updated = repo.updateEducationMarks(education, marks, isOnline.value)
            if (isOnline.value) {
                cloudRepo.upsertEducation(updated).onFailure {
                    repo.enqueueSync(currentUserId, "EDUCATION", "Updated marks for ${updated.level}")
                }
                _statusBanner.value = "Score updated for ${updated.level}"
            } else {
                _statusBanner.value = "Saved offline, will sync when internet comes"
            }
        }
    }

    fun completeAndAdvanceEducation(
        currentEdu: EducationEntity,
        finalMarks: String,
        endDateIso: String,
        nextEdu: EducationEntity?
    ) {
        viewModelScope.launch {
            val res = repo.completeAndAdvanceEducation(
                currentEdu = currentEdu,
                finalMarks = finalMarks,
                endDateIso = endDateIso,
                nextEdu = nextEdu,
                isOnline = isOnline.value
            )
            if (isOnline.value) {
                res.updatedEducations.forEach { edu -> cloudRepo.upsertEducation(edu) }
                res.seededSubjects.forEach { sub -> cloudRepo.upsertSubject(sub) }
                res.updatedUser?.let { user -> cloudRepo.updateUserProfileOnly(user) }
                _statusBanner.value = if (nextEdu != null) {
                    "${currentEdu.level} completed! Now tracking ${nextEdu.level}"
                } else {
                    "${currentEdu.level} marked completed!"
                }
            } else {
                _statusBanner.value = "Saved offline, will sync when internet comes"
            }
        }
    }

    fun startUpcomingEducation(
        targetEdu: EducationEntity,
        currentOngoingInGroup: EducationEntity?,
        startDateIso: String
    ) {
        viewModelScope.launch {
            val res = repo.startUpcomingEducation(
                targetEdu = targetEdu,
                currentOngoingInGroup = currentOngoingInGroup,
                startDateIso = startDateIso,
                isOnline = isOnline.value
            )
            if (isOnline.value) {
                res.updatedEducations.forEach { edu -> cloudRepo.upsertEducation(edu) }
                res.seededSubjects.forEach { sub -> cloudRepo.upsertSubject(sub) }
                res.updatedUser?.let { user -> cloudRepo.updateUserProfileOnly(user) }
                _statusBanner.value = "Now active: ${targetEdu.level}"
            } else {
                _statusBanner.value = "Saved offline, will sync when internet comes"
            }
        }
    }

    fun addSubject(educationId: String, name: String, code: String, teacherName: String) {
        viewModelScope.launch {
            val sub = repo.addSubject(currentUserId, educationId, name, code, teacherName, isOnline.value)
            if (!isOnline.value) {
                _statusBanner.value = "Saved offline, will sync when internet comes"
            } else {
                cloudRepo.upsertSubject(sub).onFailure {
                    repo.enqueueSync(currentUserId, "SUBJECT", "Added subject ${sub.name}")
                }
            }
        }
    }

    fun uploadCertificate(educationId: String, title: String, type: String, date: String, uri: Uri, isPdf: Boolean) {
        viewModelScope.launch {
            val cert = repo.uploadCertificate(currentUserId, educationId, title, type, date, uri, isPdf, isOnline.value)
            if (!isOnline.value) {
                _statusBanner.value = "Saved offline, will sync when internet comes"
            } else {
                val b64 = LocalFileAndPdfManager.readBase64IfSmall(cert.filePath)
                cloudRepo.upsertCertificate(cert, b64)
                currentUser.value?.let { user ->
                    cloudRepo.syncPublicProfile(user, educations.value, certificates.value + cert)
                }
                _statusBanner.value = "Certificate cached & synced to cloud"
            }
        }
    }

    fun uploadPersonalDoc(category: String, title: String, maskedNum: String, date: String, uri: Uri, isPdf: Boolean) {
        viewModelScope.launch {
            val doc = repo.uploadPersonalDocument(currentUserId, category, title, maskedNum, date, uri, isPdf, isOnline.value)
            if (!isOnline.value) {
                _statusBanner.value = "Saved offline, will sync when internet comes"
            } else {
                cloudRepo.upsertPersonalDoc(doc)
                _statusBanner.value = "Saved securely in Personal Vault"
            }
        }
    }

    fun createClassRoom(
        subjectName: String,
        institutionName: String,
        themeColorHex: Long? = null,
        onCreated: (ClassRoomEntity) -> Unit
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val room = repo.createClassRoom(user, subjectName, institutionName, themeColorHex, isOnline.value)
            if (isOnline.value) {
                cloudRepo.createClassroom(room).onFailure {
                    repo.enqueueSync(currentUserId, "CLASSROOM", "Created class ${room.classCode}")
                    _statusBanner.value = "Class created locally (cloud sync queued): ${room.classCode}"
                }.onSuccess {
                    _statusBanner.value = "Class created & live! Share Code: ${room.classCode}"
                }
            } else {
                _statusBanner.value = "Saved offline, will sync when internet comes (${room.classCode})"
            }
            onCreated(room)
        }
    }

    fun joinClassRoom(code: String, onResult: (String?) -> Unit) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val normalized = code.trim().uppercase()
            if (isOnline.value) {
                val cloudRes = cloudRepo.joinClassroomByCode(normalized)
                val cloudRoom = cloudRes.getOrNull()
                if (cloudRoom != null) {
                    repo.saveJoinedCloudClassroom(user, cloudRoom.toEntity())
                    _statusBanner.value = "Joined live classroom ${cloudRoom.classCode} (${cloudRoom.subjectName})"
                    onResult(null)
                    return@launch
                } else if (cloudRes.isFailure) {
                    val err = cloudRes.exceptionOrNull()?.localizedMessage ?: "Failed to connect to classroom"
                    onResult(err)
                    return@launch
                }
            }
            val localErr = repo.joinClassRoom(user, normalized)
            if (localErr == null) {
                _statusBanner.value = "Joined classroom $normalized"
            }
            onResult(localErr)
        }
    }

    fun sendClassroomMessage(
        classCode: String,
        subjectName: String,
        title: String,
        message: String
    ) {
        val teacher = currentUser.value ?: return
        viewModelScope.launch {
            val res = repo.sendClassroomAnnouncement(teacher, classCode, title, message, isOnline.value)
            if (!isOnline.value) {
                _statusBanner.value = "Saved offline, will sync when internet comes (${res.recipientCount} student(s))"
            } else {
                val cloudSend = cloudRepo.sendClassroomMessage(
                    classCode = classCode,
                    messageId = res.messageEntity.id,
                    senderDisplayName = teacher.fullName,
                    isComplaint = false,
                    title = res.messageEntity.title,
                    message = res.messageEntity.message,
                    createdAtMillis = res.messageEntity.createdAt
                )
                if (cloudSend.isSuccess) {
                    val count = cloudSend.getOrDefault(res.recipientCount)
                    _statusBanner.value = "Live update sent to $count student(s) in $subjectName"
                } else {
                    repo.enqueueSync(currentUserId, "CLASS_MESSAGE", "Send update to $classCode")
                    _statusBanner.value = "Saved locally; cloud delivery failed (${cloudSend.exceptionOrNull()?.localizedMessage ?: "retry"})"
                }
            }
        }
    }

    fun sendAnonymousComplaint(
        classCode: String,
        subjectName: String,
        title: String,
        message: String
    ) {
        viewModelScope.launch {
            val res = repo.sendAnonymousComplaint(currentUserId, classCode, title, message, isOnline.value)
            if (!isOnline.value) {
                _statusBanner.value = "Saved offline, will sync when internet comes"
            } else {
                val cloudSend = cloudRepo.sendClassroomMessage(
                    classCode = classCode,
                    messageId = res.messageEntity.id,
                    senderDisplayName = "Anonymous Student",
                    isComplaint = true,
                    title = res.messageEntity.title,
                    message = res.messageEntity.message,
                    createdAtMillis = res.messageEntity.createdAt
                )
                if (cloudSend.isSuccess) {
                    _statusBanner.value = "Anonymous complaint sent to teacher's phone (your name stays hidden)"
                } else {
                    repo.enqueueSync(currentUserId, "COMPLAINT", "Anonymous complaint for $classCode")
                    _statusBanner.value = "Saved locally; cloud delivery failed"
                }
            }
        }
    }

    fun uploadPdf(
        classCode: String,
        subjectId: String,
        title: String,
        isTeacherPdf: Boolean,
        permission: PdfPermission,
        uri: Uri
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val pdf = repo.uploadPdf(user, classCode, subjectId, title, isTeacherPdf, permission, uri, isOnline.value)
            if (!isOnline.value) {
                _statusBanner.value = "Saved offline, will sync when internet comes"
            } else {
                val b64 = LocalFileAndPdfManager.readBase64IfSmall(pdf.filePath)
                cloudRepo.uploadClassroomPdf(pdf, b64).onSuccess {
                    _statusBanner.value = if (b64 != null) {
                        "PDF uploaded & shared live with class!"
                    } else {
                        "PDF cached locally (metadata shared; file >480 KB)"
                    }
                }.onFailure {
                    _statusBanner.value = "PDF cached locally (cloud sync failed)"
                }
            }
        }
    }

    fun openPdf(pdf: PdfFileEntity) {
        viewModelScope.launch { repo.markPdfOpened(pdf) }
    }

    fun updatePdfPageState(pdfId: String, page: Int, bookmarks: Set<Int>) {
        viewModelScope.launch {
            repo.updatePdfPageState(pdfId, page, bookmarks.sorted().joinToString(","))
        }
    }

    fun addHighlight(pdfId: String, page: Int, snippet: String, note: String, colorHex: Long, normY: Float) {
        viewModelScope.launch {
            repo.addHighlight(pdfId, currentUserId, page, snippet, note, colorHex, normY, isOnline.value)
            if (!isOnline.value) _statusBanner.value = "Saved offline, will sync when internet comes"
        }
    }

    fun deleteHighlight(id: String) {
        viewModelScope.launch { repo.deleteHighlight(id) }
    }

    suspend fun lookupPublicQr(studentCode: String): PublicQrProfile? {
        if (isOnline.value) {
            val remote = cloudRepo.lookupPublicQrProfile(studentCode).getOrNull()
            if (remote != null) return remote
        }
        return repo.lookupPublicQrProfile(studentCode)
    }

    fun sendQrAccessRequest(
        studentId: String,
        studentCode: String,
        requesterName: String,
        onSent: (QrAccessRequestEntity) -> Unit
    ) {
        viewModelScope.launch {
            val req = repo.createQrAccessRequest(studentId, studentCode, requesterName)
            if (isOnline.value) {
                cloudRepo.createQrAccessRequest(req).onSuccess {
                    _statusBanner.value = "Live access request sent to student's phone!"
                }.onFailure {
                    _statusBanner.value = "Access request saved locally (could not reach cloud)"
                }
            } else {
                _statusBanner.value = "Saved offline, will sync when internet comes"
            }
            onSent(req)
        }
    }

    fun approveQrRequest(request: QrAccessRequestEntity, certificateId: String, allowDownload: Boolean) {
        viewModelScope.launch {
            val updated = repo.approveQrRequest(request, certificateId, allowDownload)
            val cert = certificates.value.firstOrNull { it.id == certificateId }
            if (isOnline.value && cert != null) {
                val b64 = LocalFileAndPdfManager.readBase64IfSmall(cert.filePath)
                cloudRepo.approveQrRequest(
                    reqId = request.id,
                    certificateId = certificateId,
                    certificateTitle = cert.title,
                    mimeType = cert.mimeType,
                    inlineBase64 = b64,
                    allowDownload = allowDownload,
                    approvedAt = updated.approvedAt,
                    expiresAt = updated.expiresAt
                )
            }
            _statusBanner.value = "Approved for 5 minutes (${if (allowDownload) "View + Download" else "View Only"})"
        }
    }

    fun rejectQrRequest(request: QrAccessRequestEntity) {
        viewModelScope.launch {
            repo.rejectQrRequest(request)
            if (isOnline.value) {
                cloudRepo.rejectQrRequest(request.id)
            }
            _statusBanner.value = "Access request declined"
        }
    }

    suspend fun resolveApprovedQrCertificatePath(
        request: QrAccessRequestEntity,
        fallbackCert: CertificateEntity
    ): CertificateEntity {
        if (fallbackCert.filePath.isNotBlank() && File(fallbackCert.filePath).exists()) {
            return fallbackCert
        }
        val remote = _remoteQrRequestsById.value[request.id]
        val b64 = remote?.approvedInlineBase64
        if (!b64.isNullOrBlank()) {
            val mime = remote.approvedMimeType.ifBlank { fallbackCert.mimeType }
            val ext = if (mime.contains("pdf")) "pdf" else "jpg"
            val path = LocalFileAndPdfManager.writeBase64ToVault(
                appContext,
                b64,
                "qr_cert_${request.id}.$ext"
            )
            return fallbackCert.copy(filePath = path, mimeType = mime, isCached = true)
        }
        return fallbackCert
    }

    fun updateUserProfile(updated: UserEntity) {
        viewModelScope.launch {
            repo.updateUserProfile(updated, isOnline.value)
            if (isOnline.value) {
                val edus = repo.getEducationsForUser(updated.id)
                val subs = repo.getSubjectsForUser(updated.id)
                val certs = repo.getCertificatesForUser(updated.id)
                cloudRepo.createOrUpdateUserProfile(updated, edus, subs, certs)
                _statusBanner.value = "Profile updated & synced"
            } else {
                _statusBanner.value = "Saved offline, will sync when internet comes"
            }
        }
    }

    fun updateReminderTimes(evening: String, night: String) {
        val user = currentUser.value ?: return
        updateUserProfile(user.copy(eveningReminderTime = evening, nightReminderTime = night))
    }

    fun markNotificationsRead() {
        viewModelScope.launch { repo.markNotificationsRead(currentUserId) }
    }
}
