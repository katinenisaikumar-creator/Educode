package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthResult
import com.example.data.PublicQrProfile
import com.example.data.StudentRepository
import com.example.data.local.SessionPreferences
import com.example.data.local.StudentDatabase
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
import com.example.data.model.SubjectEntity
import com.example.data.model.SyncQueueEntity
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.util.NetworkAndNotificationHelper
import com.example.util.SimpleDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainTab(val label: String) {
    HOME("Home"),
    CLASSROOM("Classroom"),
    ATTENDANCE("Attendance"),
    PERSONAL("Personal"),
    PROFILE("Profile")
}

data class RegistrationDraft(
    val role: UserRole = UserRole.STUDENT,
    val phone: String = "",
    val email: String = "",
    val otpVerified: Boolean = false,
    val currentLevel: String = "BTech",
    val schoolClass: String = "",
    val educations: List<EducationEntity> = emptyList(),
    val fatherName: String = "",
    val motherName: String = "",
    val parentPhone: String = "",
    val fullName: String = "",
    val dob: String = "",
    val gender: String = "Male",
    val address: String = "",
    val appPin: String = "1234",
    val generatedCode: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudentViewModel(application: Application) : AndroidViewModel(application) {

    private val db = StudentDatabase.getInstance(application)
    private val prefs = SessionPreferences(application)
    val repo = StudentRepository(application, db.studentDao(), prefs)

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    val activeUserId: StateFlow<String?> = repo.activeUserId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val deviceOnline = NetworkAndNotificationHelper.observeDeviceOnline(application)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val simulatedOffline: StateFlow<Boolean> = repo.simulatedOffline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isOnline: StateFlow<Boolean> = combine(deviceOnline, simulatedOffline) { dev, simOff ->
        dev && !simOff
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val currentUser: StateFlow<UserEntity?> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(null) else repo.observeUser(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val educations: StateFlow<List<EducationEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeEducations(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subjects: StateFlow<List<SubjectEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeSubjects(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val attendanceRecords: StateFlow<List<AttendanceRecordEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeAttendance(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val certificates: StateFlow<List<CertificateEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeCertificates(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personalDocs: StateFlow<List<PersonalDocumentEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observePersonalDocs(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val classRooms: StateFlow<List<ClassRoomEntity>> = repo.observeClassRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memberships: StateFlow<List<ClassMembershipEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeMemberships(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMemberships: StateFlow<List<ClassMembershipEntity>> = repo.observeAllMemberships()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val classroomMessages: StateFlow<List<ClassroomMessageEntity>> = repo.observeAllClassroomMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPdfs: StateFlow<List<PdfFileEntity>> = repo.observeAllPdfs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHighlights: StateFlow<List<HighlightEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeAllHighlights(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val qrRequests: StateFlow<List<QrAccessRequestEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeQrRequests(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncQueue: StateFlow<List<SyncQueueEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeSyncQueue(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<AppNotificationEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeNotifications(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _showNightCallReminder = MutableStateFlow(false)
    val showNightCallReminder: StateFlow<Boolean> = _showNightCallReminder.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private var wasOffline = false
    private val pushedPhoneNotifIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            _isReady.value = true
        }
        viewModelScope.launch {
            activeUserId.collect { uid ->
                if (uid != null) {
                    val unread = repo.getUnreadNotifications(uid)
                        .filter { it.type == "CLASS_MESSAGE" || it.type == "COMPLAINT" }
                    unread.take(3).forEach { notif ->
                        if (pushedPhoneNotifIds.add(notif.id)) {
                            NetworkAndNotificationHelper.sendClassroomNotification(
                                getApplication(),
                                notif.id.hashCode(),
                                notif.title,
                                notif.message
                            )
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            isOnline.collect { online ->
                val uid = activeUserId.value
                if (!online) {
                    wasOffline = true
                } else if (wasOffline && uid != null) {
                    wasOffline = false
                    val count = repo.syncPendingNow(uid)
                    if (count > 0) {
                        _statusBanner.value = "Back online! Synced $count pending offline item(s)."
                    }
                }
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearLoginError() {
        _loginError.value = null
    }

    fun toggleSimulatedOffline() {
        viewModelScope.launch {
            val next = !simulatedOffline.value
            prefs.setSimulatedOffline(next)
            if (next) {
                _statusBanner.value = "Offline mode enabled. Changes will queue for sync."
            } else {
                val uid = activeUserId.value
                if (uid != null) {
                    val count = repo.syncPendingNow(uid)
                    _statusBanner.value = if (count > 0) {
                        "Online! Auto-synced $count queued item(s)."
                    } else {
                        "Online! All data up to date."
                    }
                }
            }
        }
    }

    fun login(identifier: String, password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _loginError.value = null
            when (val res = repo.login(identifier, password)) {
                is AuthResult.Success -> {
                    _loginError.value = null
                    onSuccess()
                }
                is AuthResult.Error -> {
                    _loginError.value = res.message
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repo.logout()
            _loginError.value = null
        }
    }

    suspend fun generateStudentCode(): String = repo.generateUniqueStudentCode()

    fun completeRegistration(draft: RegistrationDraft, password: String, onError: (String) -> Unit, onSuccess: () -> Unit) {
        val effectiveLevel = if (draft.currentLevel == "School" && draft.schoolClass.isNotBlank()) {
            "School (${draft.schoolClass})"
        } else {
            draft.currentLevel
        }
        viewModelScope.launch {
            when (
                val res = repo.registerCompleteAccount(
                    role = draft.role,
                    studentCode = draft.generatedCode,
                    phone = draft.phone,
                    email = draft.email,
                    fullName = draft.fullName,
                    dob = draft.dob,
                    gender = draft.gender,
                    address = draft.address,
                    fatherName = draft.fatherName,
                    motherName = draft.motherName,
                    parentPhone = draft.parentPhone,
                    currentLevel = effectiveLevel,
                    password = password,
                    appPin = draft.appPin,
                    educations = draft.educations,
                    isOnline = isOnline.value
                )
            ) {
                is AuthResult.Success -> onSuccess()
                is AuthResult.Error -> onError(res.message)
            }
        }
    }

    fun markAttendance(educationId: String, subjectId: String, dateIso: String, status: AttendanceStatus) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repo.markAttendance(uid, educationId, subjectId, dateIso, status, isOnline.value)
            if (!isOnline.value) {
                _statusBanner.value = "Saved offline, will sync when internet comes"
            }
        }
    }

    fun markAllToday(educationId: String, subjectIds: List<String>, dateIso: String, status: AttendanceStatus) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repo.markAllSubjectsForDate(uid, educationId, subjectIds, dateIso, status, isOnline.value)
            _showNightCallReminder.value = false
            _statusBanner.value = if (!isOnline.value) {
                "Saved offline, will sync when internet comes"
            } else {
                "Marked $dateIso as ${status.label}"
            }
        }
    }

    fun autoMarkMissedAsUnofficialHoliday(educationId: String, subjectIds: List<String>, dateIso: String) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repo.markAllSubjectsForDate(
                uid, educationId, subjectIds, dateIso, AttendanceStatus.UNOFFICIAL_HOLIDAY, isOnline.value
            )
            _showNightCallReminder.value = false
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
            getApplication(),
            1001,
            "Mark Today's Attendance",
            "Don't forget to mark your classes for ${SimpleDate.today().toDisplay()}."
        )
        _statusBanner.value = "Attendance reminder notification sent!"
    }

    fun updateEducationDates(education: EducationEntity, startDate: String, approxEndDate: String) {
        viewModelScope.launch {
            repo.updateEducationDates(education, startDate, approxEndDate, isOnline.value)
            _statusBanner.value = if (!isOnline.value) "Saved offline, will sync when internet comes" else "Academic dates updated"
        }
    }

    fun addSubject(educationId: String, name: String, code: String, teacherName: String) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repo.addSubject(uid, educationId, name, code, teacherName, isOnline.value)
            if (!isOnline.value) _statusBanner.value = "Saved offline, will sync when internet comes"
        }
    }

    fun uploadCertificate(educationId: String, title: String, type: String, date: String, uri: Uri, isPdf: Boolean) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repo.uploadCertificate(uid, educationId, title, type, date, uri, isPdf, isOnline.value)
            _statusBanner.value = if (!isOnline.value) "Saved offline, will sync when internet comes" else "Certificate cached inside app"
        }
    }

    fun uploadPersonalDoc(category: String, title: String, maskedNum: String, date: String, uri: Uri, isPdf: Boolean) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repo.uploadPersonalDocument(uid, category, title, maskedNum, date, uri, isPdf, isOnline.value)
            _statusBanner.value = if (!isOnline.value) "Saved offline, will sync when internet comes" else "Saved securely in Personal Vault"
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
            _statusBanner.value = "Class created! Code: ${room.classCode}"
            onCreated(room)
        }
    }

    fun joinClassRoom(code: String, onResult: (String?) -> Unit) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val err = repo.joinClassRoom(user, code)
            if (err == null) {
                _statusBanner.value = "Joined classroom ${code.uppercase()}"
            }
            onResult(err)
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
            val count = repo.sendClassroomAnnouncement(teacher, classCode, title, message, isOnline.value)
            val cleanTitle = title.trim().ifEmpty { "Class Update" }
            NetworkAndNotificationHelper.sendClassroomNotification(
                getApplication(),
                (classCode + System.currentTimeMillis()).hashCode(),
                "$subjectName • ${teacher.fullName}",
                "$cleanTitle: ${message.trim()}"
            )
            _statusBanner.value = if (!isOnline.value) {
                "Saved offline, will sync when internet comes ($count student(s) in class)"
            } else {
                "Message & phone alert sent to $count student(s) in $subjectName"
            }
        }
    }

    fun sendAnonymousComplaint(
        classCode: String,
        subjectName: String,
        title: String,
        message: String
    ) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            val room = repo.sendAnonymousComplaint(uid, classCode, title, message, isOnline.value)
            if (room != null) {
                val cleanTitle = title.trim().ifEmpty { "Student Feedback" }
                NetworkAndNotificationHelper.sendClassroomNotification(
                    getApplication(),
                    ("complaint_$classCode" + System.currentTimeMillis()).hashCode(),
                    "Anonymous Complaint • $subjectName",
                    "$cleanTitle: ${message.trim()}"
                )
            }
            _statusBanner.value = if (!isOnline.value) {
                "Saved offline, will sync when internet comes"
            } else {
                "Anonymous complaint sent to teacher (your name stays hidden)"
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
            repo.uploadPdf(user, classCode, subjectId, title, isTeacherPdf, permission, uri, isOnline.value)
            _statusBanner.value = if (!isOnline.value) {
                "Saved offline, will sync when internet comes"
            } else {
                "PDF uploaded and cached for offline reading"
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
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repo.addHighlight(pdfId, uid, page, snippet, note, colorHex, normY, isOnline.value)
            if (!isOnline.value) _statusBanner.value = "Saved offline, will sync when internet comes"
        }
    }

    fun deleteHighlight(id: String) {
        viewModelScope.launch { repo.deleteHighlight(id) }
    }

    suspend fun lookupPublicQr(studentCode: String): PublicQrProfile? = repo.lookupPublicQrProfile(studentCode)

    fun sendQrAccessRequest(studentId: String, studentCode: String, requesterName: String, onSent: (QrAccessRequestEntity) -> Unit) {
        viewModelScope.launch {
            val req = repo.createQrAccessRequest(studentId, studentCode, requesterName)
            _statusBanner.value = "Access request sent to owner!"
            onSent(req)
        }
    }

    fun approveQrRequest(request: QrAccessRequestEntity, certificateId: String, allowDownload: Boolean) {
        viewModelScope.launch {
            repo.approveQrRequest(request, certificateId, allowDownload)
            _statusBanner.value = "Approved for 5 minutes (${if (allowDownload) "View + Download" else "View Only"})"
        }
    }

    fun rejectQrRequest(request: QrAccessRequestEntity) {
        viewModelScope.launch {
            repo.rejectQrRequest(request)
            _statusBanner.value = "Access request declined"
        }
    }

    fun updateUserProfile(updated: UserEntity) {
        viewModelScope.launch {
            repo.updateUserProfile(updated, isOnline.value)
            _statusBanner.value = if (!isOnline.value) "Saved offline, will sync when internet comes" else "Profile updated"
        }
    }

    fun updateReminderTimes(evening: String, night: String) {
        val user = currentUser.value ?: return
        updateUserProfile(user.copy(eveningReminderTime = evening, nightReminderTime = night))
    }

    fun markNotificationsRead() {
        val uid = activeUserId.value ?: return
        viewModelScope.launch { repo.markNotificationsRead(uid) }
    }
}
