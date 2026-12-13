package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.model.AttendanceRecordEntity
import com.example.data.model.CertificateEntity
import com.example.data.model.ClassRoomEntity
import com.example.data.model.ClassroomMessageEntity
import com.example.data.model.EducationEntity
import com.example.data.model.PdfFileEntity
import com.example.data.model.PdfPermission
import com.example.data.model.PersonalDocumentEntity
import com.example.data.model.QrAccessRequestEntity
import com.example.data.model.QrRequestStatus
import com.example.data.model.SubjectEntity
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentCode: String = "",
    val role: String = UserRole.STUDENT.name,
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val dob: String = "",
    val gender: String = "",
    val address: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val parentPhone: String = "",
    val photoUri: String = "",
    val appPin: String = "1234",
    val currentEducationLevel: String = "BTech",
    val eveningReminderTime: String = "16:30",
    val nightReminderTime: String = "21:00",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toEntity(localPassword: String = ""): UserEntity {
        val safeRole = enumValues<UserRole>().firstOrNull { it.name == role }?.name ?: UserRole.STUDENT.name
        return UserEntity(
            id = userId.ifBlank { id },
            studentCode = studentCode,
            role = safeRole,
            fullName = fullName,
            email = email,
            phone = phone,
            password = localPassword,
            dob = dob,
            gender = gender,
            address = address,
            fatherName = fatherName,
            motherName = motherName,
            parentPhone = parentPhone,
            photoUri = photoUri,
            appPin = appPin.ifBlank { "1234" }.take(4),
            currentEducationLevel = currentEducationLevel,
            eveningReminderTime = eveningReminderTime,
            nightReminderTime = nightReminderTime
        )
    }

    companion object {
        fun toCreateMap(user: UserEntity, uid: String): Map<String, Any> = mapOf(
            "userId" to uid,
            "studentCode" to user.studentCode,
            "role" to (enumValues<UserRole>().firstOrNull { it.name == user.role }?.name ?: UserRole.STUDENT.name),
            "fullName" to user.fullName.take(100).ifBlank { "User" },
            "email" to user.email.take(120),
            "phone" to user.phone.take(30),
            "dob" to user.dob.take(30),
            "gender" to user.gender.take(20),
            "address" to user.address.take(300),
            "fatherName" to user.fatherName.take(100),
            "motherName" to user.motherName.take(100),
            "parentPhone" to user.parentPhone.take(30),
            "photoUri" to user.photoUri.take(500),
            "appPin" to user.appPin.take(4).ifBlank { "1234" },
            "currentEducationLevel" to user.currentEducationLevel.take(60),
            "eveningReminderTime" to user.eveningReminderTime.take(10),
            "nightReminderTime" to user.nightReminderTime.take(10),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        fun toUpdateMap(user: UserEntity): Map<String, Any> = mapOf(
            "fullName" to user.fullName.take(100).ifBlank { "User" },
            "email" to user.email.take(120),
            "phone" to user.phone.take(30),
            "dob" to user.dob.take(30),
            "gender" to user.gender.take(20),
            "address" to user.address.take(300),
            "fatherName" to user.fatherName.take(100),
            "motherName" to user.motherName.take(100),
            "parentPhone" to user.parentPhone.take(30),
            "photoUri" to user.photoUri.take(500),
            "appPin" to user.appPin.take(4).ifBlank { "1234" },
            "currentEducationLevel" to user.currentEducationLevel.take(60),
            "eveningReminderTime" to user.eveningReminderTime.take(10),
            "nightReminderTime" to user.nightReminderTime.take(10),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreEducation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val level: String = "",
    val institutionName: String = "",
    val place: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val approxEndDate: String = "",
    val ongoing: Boolean = false,
    val marksPercentage: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toEntity() = EducationEntity(
        id = id,
        userId = userId,
        level = level,
        institutionName = institutionName,
        place = place,
        startDate = startDate,
        endDate = endDate,
        approxEndDate = approxEndDate,
        isOngoing = ongoing,
        marksPercentage = marksPercentage
    )

    companion object {
        fun toCreateMap(edu: EducationEntity, uid: String): Map<String, Any> = mapOf(
            "userId" to uid,
            "level" to edu.level.take(60),
            "institutionName" to edu.institutionName.take(120),
            "place" to edu.place.take(120),
            "startDate" to edu.startDate.take(30),
            "endDate" to edu.endDate.take(30),
            "approxEndDate" to edu.approxEndDate.take(30),
            "ongoing" to edu.isOngoing,
            "marksPercentage" to edu.marksPercentage.take(30),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        fun toUpdateDatesMap(startDate: String, approxEndDate: String): Map<String, Any> = mapOf(
            "startDate" to startDate.take(30),
            "approxEndDate" to approxEndDate.take(30),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        fun toUpdateMap(edu: EducationEntity): Map<String, Any> = mapOf(
            "level" to edu.level.take(60).ifBlank { "Education" },
            "institutionName" to edu.institutionName.take(120).ifBlank { "Campus" },
            "place" to edu.place.take(120).ifBlank { "City" },
            "startDate" to edu.startDate.take(30).ifBlank { "Upcoming" },
            "endDate" to edu.endDate.take(30).ifBlank { "Ongoing" },
            "approxEndDate" to edu.approxEndDate.take(30),
            "ongoing" to edu.isOngoing,
            "marksPercentage" to edu.marksPercentage.take(30),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreSubject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val educationId: String = "",
    val name: String = "",
    val code: String = "",
    val teacherName: String = "",
    val classCode: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toEntity() = SubjectEntity(
        id = id,
        educationId = educationId,
        userId = userId,
        name = name,
        code = code,
        teacherName = teacherName,
        classCode = classCode
    )

    companion object {
        fun toCreateMap(sub: SubjectEntity, uid: String): Map<String, Any> = mapOf(
            "userId" to uid,
            "educationId" to sub.educationId.take(128),
            "name" to sub.name.take(100),
            "code" to sub.code.take(30),
            "teacherName" to sub.teacherName.take(100),
            "classCode" to sub.classCode.take(32),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreAttendance(
    @DocumentId val id: String = "",
    val userId: String = "",
    val educationId: String = "",
    val subjectId: String = "",
    val dateIso: String = "",
    val status: String = "",
    val updatedAtMillis: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toEntity() = AttendanceRecordEntity(
        id = id,
        userId = userId,
        educationId = educationId,
        subjectId = subjectId,
        dateIso = dateIso,
        status = status,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun toCreateMap(rec: AttendanceRecordEntity, uid: String): Map<String, Any> = mapOf(
            "userId" to uid,
            "educationId" to rec.educationId.take(128),
            "subjectId" to rec.subjectId.take(128),
            "dateIso" to rec.dateIso.take(20),
            "status" to rec.status,
            "updatedAtMillis" to rec.updatedAtMillis,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        fun toUpdateMap(status: String, updatedAtMillis: Long): Map<String, Any> = mapOf(
            "status" to status,
            "updatedAtMillis" to updatedAtMillis,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreCertificate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val educationId: String = "",
    val title: String = "",
    val type: String = "",
    val issueDate: String = "",
    val mimeType: String = "",
    val inlineBase64: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toEntity(localFilePath: String) = CertificateEntity(
        id = id,
        userId = userId,
        educationId = educationId,
        title = title,
        type = type,
        issueDate = issueDate,
        filePath = localFilePath,
        mimeType = mimeType,
        isCached = localFilePath.isNotBlank()
    )

    companion object {
        fun toCreateMap(cert: CertificateEntity, uid: String, inlineBase64: String?): Map<String, Any> = buildMap {
            put("userId", uid)
            put("educationId", cert.educationId.take(128))
            put("title", cert.title.take(120))
            put("type", cert.type.take(60))
            put("issueDate", cert.issueDate.take(30))
            put("mimeType", cert.mimeType.take(80))
            if (inlineBase64 != null) put("inlineBase64", inlineBase64.take(700000))
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FirestorePersonalDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "",
    val title: String = "",
    val docNumberMasked: String = "",
    val issueDate: String = "",
    val mimeType: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toEntity(localFilePath: String) = PersonalDocumentEntity(
        id = id,
        userId = userId,
        category = category,
        title = title,
        docNumberMasked = docNumberMasked,
        issueDate = issueDate,
        filePath = localFilePath,
        mimeType = mimeType,
        isSensitive = true
    )

    companion object {
        fun toCreateMap(doc: PersonalDocumentEntity, uid: String): Map<String, Any> = mapOf(
            "userId" to uid,
            "category" to doc.category.take(40),
            "title" to doc.title.take(120),
            "docNumberMasked" to doc.docNumberMasked.take(40),
            "issueDate" to doc.issueDate.take(30),
            "mimeType" to doc.mimeType.take(80),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestorePublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentCode: String = "",
    val fullName: String = "",
    val role: String = UserRole.STUDENT.name,
    val currentInstitution: String = "",
    val publicCertificateSummaries: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun decodeCertificates(): List<CertificateEntity> = publicCertificateSummaries.mapNotNull { entry ->
        val parts = entry.split("|")
        if (parts.size < 5) null else CertificateEntity(
            id = parts[0],
            userId = userId,
            educationId = "",
            title = parts[1],
            type = parts[2],
            issueDate = parts[3],
            filePath = "",
            mimeType = parts[4],
            isCached = false
        )
    }

    companion object {
        fun encodeSummary(cert: CertificateEntity): String {
            val safeTitle = cert.title.replace("|", " ").take(80)
            val safeType = cert.type.replace("|", " ").take(40)
            val safeDate = cert.issueDate.replace("|", " ").take(20)
            return "${cert.id}|$safeTitle|$safeType|$safeDate|${cert.mimeType}"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreClassroom(
    @DocumentId val id: String = "",
    val classCode: String = "",
    val subjectName: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val institutionName: String = "",
    val themeColorHex: Long = 0xFF1967D2L,
    val memberUids: List<String> = emptyList(),
    val messageIds: List<String> = emptyList(),
    val pdfIds: List<String> = emptyList(),
    val createdAtMillis: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toEntity() = ClassRoomEntity(
        id = "cls_${classCode}",
        classCode = classCode,
        subjectName = subjectName,
        teacherId = teacherId,
        teacherName = teacherName,
        institutionName = institutionName,
        createdAt = createdAtMillis,
        themeColorHex = themeColorHex
    )

    companion object {
        fun toCreateMap(room: ClassRoomEntity, uid: String): Map<String, Any> = mapOf(
            "classCode" to room.classCode,
            "subjectName" to room.subjectName.take(100),
            "teacherId" to uid,
            "teacherName" to room.teacherName.take(100),
            "institutionName" to room.institutionName.take(120).ifBlank { "Campus Department" },
            "themeColorHex" to room.themeColorHex,
            "memberUids" to emptyList<String>(),
            "messageIds" to emptyList<String>(),
            "pdfIds" to emptyList<String>(),
            "createdAtMillis" to room.createdAt,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreClassroomMessage(
    @DocumentId val id: String = "",
    val classCode: String = "",
    val teacherId: String = "",
    val memberUids: List<String> = emptyList(),
    val senderDisplayName: String = "",
    val complaint: Boolean = false,
    val title: String = "",
    val message: String = "",
    val createdAtMillis: Long = 0L,
    val createdAt: Timestamp? = null
) {
    fun toEntity() = ClassroomMessageEntity(
        id = id,
        classCode = classCode,
        senderDisplayName = senderDisplayName,
        isComplaint = complaint,
        title = title,
        message = message,
        createdAt = createdAtMillis
    )

    companion object {
        fun toCreateMap(
            classCode: String,
            teacherId: String,
            memberUids: List<String>,
            senderDisplayName: String,
            isComplaint: Boolean,
            title: String,
            message: String,
            createdAtMillis: Long
        ): Map<String, Any> = mapOf(
            "classCode" to classCode,
            "teacherId" to teacherId,
            "memberUids" to memberUids.take(200),
            "senderDisplayName" to if (isComplaint) "Anonymous Student" else senderDisplayName.take(100),
            "complaint" to isComplaint,
            "title" to title.take(120),
            "message" to message.take(2000),
            "createdAtMillis" to createdAtMillis,
            "createdAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreClassroomPdf(
    @DocumentId val id: String = "",
    val classCode: String = "",
    val subjectId: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val teacherId: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val teacherPdf: Boolean = true,
    val totalPages: Long = 1L,
    val fileSizeLabel: String = "",
    val uploadedDate: String = "",
    val permission: String = PdfPermission.VIEW_ONLY.name,
    val inlineBase64: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toEntity(localPath: String, existingLocal: PdfFileEntity?): PdfFileEntity = PdfFileEntity(
        id = id,
        classCode = classCode,
        subjectId = subjectId,
        ownerId = ownerId,
        ownerName = ownerName,
        title = title,
        isTeacherPdf = teacherPdf,
        filePath = localPath,
        cachedPath = localPath,
        totalPages = totalPages.toInt().coerceAtLeast(1),
        fileSizeLabel = fileSizeLabel,
        uploadedDate = uploadedDate,
        permission = enumValues<PdfPermission>().firstOrNull { it.name == permission }?.name ?: PdfPermission.VIEW_ONLY.name,
        isOpened = existingLocal?.isOpened ?: !teacherPdf,
        lastOpenedPage = existingLocal?.lastOpenedPage ?: 0,
        bookmarkedPagesCsv = existingLocal?.bookmarkedPagesCsv ?: "",
        searchableText = "$title $classCode Uploaded by $ownerName"
    )

    companion object {
        fun toCreateMap(
            pdf: PdfFileEntity,
            teacherId: String,
            memberUids: List<String>,
            inlineBase64: String?
        ): Map<String, Any> = buildMap {
            put("classCode", pdf.classCode)
            put("subjectId", pdf.subjectId.take(128))
            put("ownerId", pdf.ownerId)
            put("ownerName", pdf.ownerName.take(100))
            put("teacherId", teacherId)
            put("memberUids", memberUids.take(200))
            put("title", pdf.title.take(120))
            put("teacherPdf", pdf.isTeacherPdf)
            put("totalPages", pdf.totalPages.toLong())
            put("fileSizeLabel", pdf.fileSizeLabel.take(30))
            put("uploadedDate", pdf.uploadedDate.take(30))
            put("permission", pdf.permission)
            if (inlineBase64 != null) put("inlineBase64", inlineBase64.take(700000))
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreQrRequest(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentCode: String = "",
    val requesterUid: String = "",
    val requesterName: String = "",
    val requesterDevice: String = "",
    val status: String = QrRequestStatus.PENDING.name,
    val approvedCertificateId: String = "",
    val approvedCertificateTitle: String = "",
    val approvedMimeType: String = "",
    val approvedInlineBase64: String? = null,
    val allowDownload: Boolean = false,
    val requestedAt: Long = 0L,
    val approvedAt: Long = 0L,
    val expiresAt: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toEntity() = QrAccessRequestEntity(
        id = id,
        studentId = studentId,
        studentCode = studentCode,
        requesterName = requesterName,
        requesterDevice = requesterDevice,
        status = enumValues<QrRequestStatus>().firstOrNull { it.name == status }?.name ?: QrRequestStatus.PENDING.name,
        approvedCertificateId = approvedCertificateId,
        allowDownload = allowDownload,
        requestedAt = requestedAt,
        approvedAt = approvedAt,
        expiresAt = expiresAt
    )

    companion object {
        fun toCreateMap(req: QrAccessRequestEntity, requesterUid: String): Map<String, Any> = mapOf(
            "studentId" to req.studentId,
            "studentCode" to req.studentCode,
            "requesterUid" to requesterUid,
            "requesterName" to req.requesterName.take(100),
            "requesterDevice" to req.requesterDevice.take(60),
            "status" to QrRequestStatus.PENDING.name,
            "allowDownload" to false,
            "requestedAt" to req.requestedAt,
            "approvedAt" to 0L,
            "expiresAt" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        fun toApproveMap(
            certificateId: String,
            certificateTitle: String,
            mimeType: String,
            inlineBase64: String?,
            allowDownload: Boolean,
            approvedAt: Long,
            expiresAt: Long
        ): Map<String, Any> = buildMap {
            put("status", QrRequestStatus.APPROVED.name)
            put("approvedCertificateId", certificateId.take(128))
            put("approvedCertificateTitle", certificateTitle.take(120))
            put("approvedMimeType", mimeType.take(80))
            if (inlineBase64 != null) put("approvedInlineBase64", inlineBase64.take(700000))
            put("allowDownload", allowDownload)
            put("approvedAt", approvedAt)
            put("expiresAt", expiresAt)
            put("updatedAt", FieldValue.serverTimestamp())
        }

        fun toRejectMap(): Map<String, Any> = mapOf(
            "status" to QrRequestStatus.REJECTED.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}
