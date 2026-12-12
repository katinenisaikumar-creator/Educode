package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.AppNotificationEntity
import com.example.data.model.AttendanceRecordEntity
import com.example.data.model.CertificateEntity
import com.example.data.model.ClassMembershipEntity
import com.example.data.model.ClassRoomEntity
import com.example.data.model.ClassroomMessageEntity
import com.example.data.model.EducationEntity
import com.example.data.model.HighlightEntity
import com.example.data.model.PdfFileEntity
import com.example.data.model.PersonalDocumentEntity
import com.example.data.model.QrAccessRequestEntity
import com.example.data.model.SubjectEntity
import com.example.data.model.SyncQueueEntity
import com.example.data.model.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {

    // Users
    @Query("SELECT * FROM users")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUser(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE studentCode = :code OR phone = :phone LIMIT 1")
    suspend fun findUserForLogin(code: String, phone: String): UserEntity?

    @Query("SELECT * FROM users WHERE studentCode = :code LIMIT 1")
    suspend fun getUserByStudentCode(code: String): UserEntity?

    @Query("SELECT * FROM users WHERE phone = :phone OR email = :email LIMIT 1")
    suspend fun getUserByPhoneOrEmail(phone: String, email: String): UserEntity?

    @Query("SELECT studentCode FROM users")
    suspend fun getAllStudentCodes(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    // Educations
    @Query("SELECT * FROM educations WHERE userId = :userId")
    fun observeEducations(userId: String): Flow<List<EducationEntity>>

    @Query("SELECT * FROM educations WHERE userId = :userId")
    suspend fun getEducationsForUser(userId: String): List<EducationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEducations(educations: List<EducationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEducation(education: EducationEntity)

    // Subjects
    @Query("SELECT * FROM subjects WHERE userId = :userId")
    fun observeSubjects(userId: String): Flow<List<SubjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<SubjectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity)

    // Attendance
    @Query("SELECT * FROM attendance_records WHERE userId = :userId")
    fun observeAttendance(userId: String): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records WHERE userId = :userId AND dateIso = :dateIso")
    suspend fun getAttendanceForDate(userId: String, dateIso: String): List<AttendanceRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(record: AttendanceRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceList(records: List<AttendanceRecordEntity>)

    // Certificates
    @Query("SELECT * FROM certificates WHERE userId = :userId")
    fun observeCertificates(userId: String): Flow<List<CertificateEntity>>

    @Query("SELECT * FROM certificates WHERE userId = :userId")
    suspend fun getCertificatesForUser(userId: String): List<CertificateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCertificate(certificate: CertificateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCertificates(certificates: List<CertificateEntity>)

    // Personal Documents
    @Query("SELECT * FROM personal_documents WHERE userId = :userId")
    fun observePersonalDocs(userId: String): Flow<List<PersonalDocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersonalDoc(doc: PersonalDocumentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersonalDocs(docs: List<PersonalDocumentEntity>)

    // Classrooms & Memberships
    @Query("SELECT * FROM classrooms")
    fun observeClassRooms(): Flow<List<ClassRoomEntity>>

    @Query("SELECT * FROM classrooms WHERE classCode = :code LIMIT 1")
    suspend fun getClassRoomByCode(code: String): ClassRoomEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClassRoom(classRoom: ClassRoomEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClassRooms(classRooms: List<ClassRoomEntity>)

    @Query("SELECT * FROM class_memberships WHERE studentId = :studentId")
    fun observeMemberships(studentId: String): Flow<List<ClassMembershipEntity>>

    @Query("SELECT * FROM class_memberships")
    fun observeAllMemberships(): Flow<List<ClassMembershipEntity>>

    @Query("SELECT * FROM class_memberships WHERE classCode = :classCode")
    suspend fun getMembershipsForClass(classCode: String): List<ClassMembershipEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembership(membership: ClassMembershipEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemberships(memberships: List<ClassMembershipEntity>)

    // PDF Files
    @Query("SELECT * FROM pdf_files")
    fun observeAllPdfs(): Flow<List<PdfFileEntity>>

    @Query("SELECT * FROM pdf_files WHERE id = :id LIMIT 1")
    suspend fun getPdfById(id: String): PdfFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPdf(pdf: PdfFileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPdfs(pdfs: List<PdfFileEntity>)

    // Highlights
    @Query("SELECT * FROM highlights WHERE pdfId = :pdfId ORDER BY pageNumber ASC, createdAt DESC")
    fun observeHighlightsForPdf(pdfId: String): Flow<List<HighlightEntity>>

    @Query("SELECT * FROM highlights WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeAllHighlights(userId: String): Flow<List<HighlightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHighlight(highlight: HighlightEntity)

    @Query("DELETE FROM highlights WHERE id = :id")
    suspend fun deleteHighlight(id: String)

    // QR Access Requests
    @Query("SELECT * FROM qr_access_requests WHERE studentId = :studentId ORDER BY requestedAt DESC")
    fun observeQrRequests(studentId: String): Flow<List<QrAccessRequestEntity>>

    @Query("SELECT * FROM qr_access_requests ORDER BY requestedAt DESC")
    fun observeAllQrRequests(): Flow<List<QrAccessRequestEntity>>

    @Query("SELECT * FROM qr_access_requests WHERE id = :id LIMIT 1")
    suspend fun getQrRequestById(id: String): QrAccessRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQrRequest(request: QrAccessRequestEntity)

    // Sync Queue
    @Query("SELECT * FROM sync_queue WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeSyncQueue(userId: String): Flow<List<SyncQueueEntity>>

    @Query("SELECT * FROM sync_queue WHERE userId = :userId AND status = 'PENDING'")
    suspend fun getPendingSyncItems(userId: String): List<SyncQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncItem(item: SyncQueueEntity)

    @Query("UPDATE sync_queue SET status = 'SYNCED' WHERE userId = :userId AND status = 'PENDING'")
    suspend fun markAllSynced(userId: String)

    // Notifications
    @Query("SELECT * FROM app_notifications WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeNotifications(userId: String): Flow<List<AppNotificationEntity>>

    @Query("SELECT * FROM app_notifications WHERE userId = :userId AND isRead = 0 ORDER BY createdAt DESC")
    suspend fun getUnreadNotifications(userId: String): List<AppNotificationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: AppNotificationEntity)

    @Query("UPDATE app_notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllNotificationsRead(userId: String)

    // Classroom Messages & Anonymous Complaints
    @Query("SELECT * FROM classroom_messages ORDER BY createdAt DESC")
    fun observeAllClassroomMessages(): Flow<List<ClassroomMessageEntity>>

    @Query("SELECT * FROM classroom_messages WHERE id = :id LIMIT 1")
    suspend fun getClassroomMessageById(id: String): ClassroomMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClassroomMessage(message: ClassroomMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClassroomMessages(messages: List<ClassroomMessageEntity>)

    // Helper snapshots for cloud sync
    @Query("SELECT * FROM subjects WHERE userId = :userId")
    suspend fun getSubjectsForUser(userId: String): List<SubjectEntity>

    @Query("SELECT * FROM attendance_records WHERE userId = :userId")
    suspend fun getAttendanceForUser(userId: String): List<AttendanceRecordEntity>

    @Query("SELECT * FROM personal_documents WHERE userId = :userId")
    suspend fun getPersonalDocsForUser(userId: String): List<PersonalDocumentEntity>
}
