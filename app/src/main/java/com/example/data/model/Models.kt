package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class UserRole { STUDENT, TEACHER }
enum class EducationLevel(val label: String) {
    SCHOOL("School"),
    INTER("Inter"),
    BTECH("BTech"),
    DEGREE("Degree")
}

enum class AttendanceStatus(val label: String) {
    PRESENT("Present"),
    ABSENT("Absent"),
    UNOFFICIAL_HOLIDAY("Unofficial Holiday"),
    OFFICIAL_HOLIDAY("Official Holiday")
}

enum class PdfPermission { VIEW_DOWNLOAD, VIEW_ONLY }
enum class QrRequestStatus { PENDING, APPROVED, REJECTED, EXPIRED }
enum class SyncStatus { PENDING, SYNCED }

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val studentCode: String, // 7 digits e.g. "4827193" (or "T-998877" for teacher)
    val role: String, // STUDENT or TEACHER
    val fullName: String,
    val email: String,
    val phone: String,
    val password: String,
    val dob: String,
    val gender: String,
    val address: String,
    val fatherName: String,
    val motherName: String,
    val parentPhone: String,
    val photoUri: String = "",
    val appPin: String = "1234",
    val currentEducationLevel: String = "BTech",
    val eveningReminderTime: String = "16:30",
    val nightReminderTime: String = "21:00"
)

@Entity(tableName = "educations")
data class EducationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val level: String, // School, Inter, BTech, Degree
    val institutionName: String,
    val place: String,
    val startDate: String, // YYYY-MM-DD or YYYY
    val endDate: String, // YYYY-MM-DD or Ongoing
    val approxEndDate: String = "",
    val isOngoing: Boolean,
    val marksPercentage: String
)

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val educationId: String,
    val userId: String,
    val name: String,
    val code: String,
    val teacherName: String,
    val classCode: String = ""
)

@Entity(tableName = "attendance_records")
data class AttendanceRecordEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val educationId: String,
    val subjectId: String, // "" for overall/day summary or specific subjectId
    val dateIso: String, // YYYY-MM-DD
    val status: String, // AttendanceStatus name
    val updatedAtMillis: Long
)

@Entity(tableName = "certificates")
data class CertificateEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val educationId: String,
    val title: String,
    val type: String,
    val issueDate: String,
    val filePath: String,
    val mimeType: String, // "application/pdf" or "image/*"
    val isCached: Boolean = true
)

@Entity(tableName = "personal_documents")
data class PersonalDocumentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val category: String, // Aadhaar, PAN, Caste, Income, Other
    val title: String,
    val docNumberMasked: String,
    val issueDate: String,
    val filePath: String,
    val mimeType: String,
    val isSensitive: Boolean = true
)

@Entity(tableName = "classrooms")
data class ClassRoomEntity(
    @PrimaryKey val id: String,
    val classCode: String,
    val subjectName: String,
    val teacherId: String,
    val teacherName: String,
    val institutionName: String,
    val createdAt: Long,
    val themeColorHex: Long = 0xFF1967D2L
)

@Entity(tableName = "class_memberships")
data class ClassMembershipEntity(
    @PrimaryKey val id: String,
    val classCode: String,
    val studentId: String,
    val joinedAt: Long
)

@Entity(tableName = "pdf_files")
data class PdfFileEntity(
    @PrimaryKey val id: String,
    val classCode: String,
    val subjectId: String,
    val ownerId: String,
    val ownerName: String,
    val title: String,
    val isTeacherPdf: Boolean,
    val filePath: String,
    val cachedPath: String,
    val totalPages: Int,
    val fileSizeLabel: String,
    val uploadedDate: String,
    val permission: String, // PdfPermission name
    val isOpened: Boolean,
    val lastOpenedPage: Int = 0,
    val bookmarkedPagesCsv: String = "",
    val searchableText: String = "" // Page-delimited text separated by \u000C
)

@Entity(tableName = "highlights")
data class HighlightEntity(
    @PrimaryKey val id: String,
    val pdfId: String,
    val userId: String,
    val pageNumber: Int, // 0-indexed
    val snippet: String,
    val note: String,
    val colorHex: Long,
    val normY: Float, // 0f..1f vertical position on page
    val createdAt: Long
)

@Entity(tableName = "qr_access_requests")
data class QrAccessRequestEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val studentCode: String,
    val requesterName: String,
    val requesterDevice: String,
    val status: String, // QrRequestStatus name
    val approvedCertificateId: String = "",
    val allowDownload: Boolean = false,
    val requestedAt: Long,
    val approvedAt: Long = 0L,
    val expiresAt: Long = 0L
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val entityType: String,
    val summary: String,
    val createdAt: Long,
    val status: String // SyncStatus name
)

@Entity(tableName = "app_notifications")
data class AppNotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val message: String,
    val type: String,
    val createdAt: Long,
    val isRead: Boolean = false
)

@Entity(tableName = "classroom_messages")
data class ClassroomMessageEntity(
    @PrimaryKey val id: String,
    val classCode: String,
    val senderDisplayName: String,
    val isComplaint: Boolean,
    val title: String,
    val message: String,
    val createdAt: Long
)
