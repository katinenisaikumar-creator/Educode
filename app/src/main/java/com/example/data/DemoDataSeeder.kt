package com.example.data

import android.content.Context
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
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.util.LocalFileAndPdfManager
import com.example.util.SimpleDate
import kotlinx.coroutines.flow.first

object DemoDataSeeder {

    const val DEMO_STUDENT_ID = "user_student_demo"
    const val DEMO_TEACHER_ID = "user_teacher_demo"

    suspend fun seedIfNeeded(
        context: Context,
        dao: StudentDao,
        prefs: SessionPreferences
    ) {
        if (prefs.demoSeeded.first() && dao.getAllStudentCodes().isNotEmpty()) {
            // Ensure existing classrooms have distinct colors even after migration
            val existingRooms = dao.observeClassRooms().first()
            val updatedRooms = existingRooms.mapIndexed { idx, room ->
                val expectedColor = when (room.classCode) {
                    "CS301A" -> 0xFF1967D2L
                    "CS302B" -> 0xFF007B83L
                    "CS303C" -> 0xFF7B1FA2L
                    else -> room.themeColorHex
                }
                if (room.themeColorHex != expectedColor) room.copy(themeColorHex = expectedColor) else room
            }
            if (updatedRooms != existingRooms) {
                dao.insertClassRooms(updatedRooms)
            }
            return
        }
        if (dao.getAllStudentCodes().isNotEmpty()) {
            prefs.setDemoSeeded(true)
            return
        }

        val today = SimpleDate.today()
        val startDate = today.plusDays(-16)

        // 1. Demo Student & Teacher
        val student = UserEntity(
            id = DEMO_STUDENT_ID,
            studentCode = "4827193",
            role = UserRole.STUDENT.name,
            fullName = "Aarav Sharma",
            email = "aarav.sharma@care.edu.in",
            phone = "9876543210",
            password = "student123",
            dob = "2005-08-14",
            gender = "Male",
            address = "42 Lakeview Colony, Madhapur, Hyderabad - 500081",
            fatherName = "Rajesh Sharma",
            motherName = "Kavita Sharma",
            parentPhone = "9849012345",
            appPin = "1234",
            currentEducationLevel = "BTech • Sem 5",
            eveningReminderTime = "16:30",
            nightReminderTime = "21:00"
        )

        val teacher = UserEntity(
            id = DEMO_TEACHER_ID,
            studentCode = "9104825",
            role = UserRole.TEACHER.name,
            fullName = "Prof. Meera Nair",
            email = "meera.nair@care.edu.in",
            phone = "9988776655",
            password = "teacher123",
            dob = "1985-03-22",
            gender = "Female",
            address = "Faculty Quarters B-12, CARE Campus",
            fatherName = "Suresh Nair",
            motherName = "Lakshmi Nair",
            parentPhone = "9900112233",
            appPin = "1234",
            currentEducationLevel = "Faculty"
        )
        dao.insertUser(student)
        dao.insertUser(teacher)

        // 2. Educations for Demo Student (School + 2-Year Inter + 8-Semester BTech)
        val eduSchool = EducationEntity(
            id = "edu_school",
            userId = DEMO_STUDENT_ID,
            level = "School",
            institutionName = "St. Xavier's High School",
            place = "Hyderabad",
            startDate = "2018-06-10",
            endDate = "2020-04-20",
            isOngoing = false,
            marksPercentage = "94.2%"
        )
        val eduInter1 = EducationEntity(
            id = "edu_inter_1",
            userId = DEMO_STUDENT_ID,
            level = "Inter • Year 1",
            institutionName = "Narayana Junior College",
            place = "Hyderabad",
            startDate = "2020-06-15",
            endDate = "2021-04-30",
            isOngoing = false,
            marksPercentage = "95.8%"
        )
        val eduInter2 = EducationEntity(
            id = "edu_inter_2",
            userId = DEMO_STUDENT_ID,
            level = "Inter • Year 2",
            institutionName = "Narayana Junior College",
            place = "Hyderabad",
            startDate = "2021-06-15",
            endDate = "2022-05-12",
            isOngoing = false,
            marksPercentage = "96.4%"
        )
        val demoBtechSemesters = (1..8).map { sem ->
            val isOngoing = sem == 5
            val isUpcoming = sem > 5
            EducationEntity(
                id = if (sem == 5) "edu_btech" else "edu_btech_sem_$sem",
                userId = DEMO_STUDENT_ID,
                level = "BTech • Sem $sem",
                institutionName = "CARE Institute of Technology",
                place = "Chennai",
                startDate = when {
                    isOngoing -> startDate.toIso()
                    isUpcoming -> "Upcoming"
                    else -> "${2022 + (sem - 1) / 2}-${if (sem % 2 == 1) "08" else "01"}-05"
                },
                endDate = when {
                    isOngoing -> "Ongoing"
                    isUpcoming -> "Upcoming"
                    else -> "${2022 + (sem - 1) / 2}-${if (sem % 2 == 1) "12" else "05"}-20"
                },
                approxEndDate = if (isOngoing) today.plusDays(120).toIso() else "",
                isOngoing = isOngoing,
                marksPercentage = if (!isOngoing && !isUpcoming) "${"%.1f".format(8.3f + sem * 0.15f)} SGPA" else ""
            )
        }
        dao.insertEducations(listOf(eduSchool, eduInter1, eduInter2) + demoBtechSemesters)

        // 3. Subjects
        val subjects = listOf(
            SubjectEntity("sub_math_10", "edu_school", DEMO_STUDENT_ID, "Mathematics", "M10", "Mr. Verma"),
            SubjectEntity("sub_sci_10", "edu_school", DEMO_STUDENT_ID, "Science", "S10", "Mrs. Rao"),
            SubjectEntity("sub_mpc_11", "edu_inter_1", DEMO_STUDENT_ID, "Mathematics & Physics I", "MPC11", "Mr. Reddy"),
            SubjectEntity("sub_mpc_12", "edu_inter_2", DEMO_STUDENT_ID, "Physics & Calculus II", "MPC12", "Mr. Reddy"),
            SubjectEntity("sub_cs301", "edu_btech", DEMO_STUDENT_ID, "Data Structures", "CS301", "Prof. Meera Nair", "CS301A"),
            SubjectEntity("sub_cs302", "edu_btech", DEMO_STUDENT_ID, "Operating Systems", "CS302", "Prof. Meera Nair", "CS302B"),
            SubjectEntity("sub_cs303", "edu_btech", DEMO_STUDENT_ID, "Database Systems", "CS303", "Dr. Karthik", "CS303C"),
            SubjectEntity("sub_cs304", "edu_btech", DEMO_STUDENT_ID, "Computer Networks", "CS304", "Prof. Anita")
        )
        dao.insertSubjects(subjects)

        // 4. Attendance records from startDate until yesterday (leaving today unmarked for live testing!)
        val btechSubjects = listOf("sub_cs301", "sub_cs302", "sub_cs303", "sub_cs304")
        val attendanceRecords = mutableListOf<AttendanceRecordEntity>()
        var cursor = startDate
        var dayIndex = 0
        while (cursor < today) {
            val iso = cursor.toIso()
            if (cursor.isAutoLockedHoliday()) {
                btechSubjects.forEach { subId ->
                    attendanceRecords.add(
                        AttendanceRecordEntity(
                            id = "att_${iso}_$subId",
                            userId = DEMO_STUDENT_ID,
                            educationId = "edu_btech",
                            subjectId = subId,
                            dateIso = iso,
                            status = AttendanceStatus.OFFICIAL_HOLIDAY.name,
                            updatedAtMillis = System.currentTimeMillis() - (16 - dayIndex) * 86400000L
                        )
                    )
                }
            } else {
                // Make ~80% overall with OS slightly below 75% so user sees both safe & warning calculations!
                btechSubjects.forEachIndexed { subIdx, subId ->
                    val status = when {
                        dayIndex == 6 -> AttendanceStatus.UNOFFICIAL_HOLIDAY
                        subIdx == 1 && (dayIndex % 3 == 0) -> AttendanceStatus.ABSENT // OS ~68%
                        subIdx == 0 && dayIndex == 4 -> AttendanceStatus.ABSENT
                        subIdx == 2 && dayIndex == 9 -> AttendanceStatus.ABSENT
                        subIdx == 3 && dayIndex == 11 -> AttendanceStatus.ABSENT
                        else -> AttendanceStatus.PRESENT
                    }
                    attendanceRecords.add(
                        AttendanceRecordEntity(
                            id = "att_${iso}_$subId",
                            userId = DEMO_STUDENT_ID,
                            educationId = "edu_btech",
                            subjectId = subId,
                            dateIso = iso,
                            status = status.name,
                            updatedAtMillis = System.currentTimeMillis() - (16 - dayIndex) * 86400000L
                        )
                    )
                }
            }
            cursor = cursor.plusDays(1)
            dayIndex++
        }
        dao.insertAttendanceList(attendanceRecords)

        // 5. Real Sample PDFs for Certificates, Personal Docs, and Classroom
        val cert10Pages = listOf(
            "Secondary School Merit Certificate" to listOf(
                "Awarded to: Aarav Sharma (Student Code: 482 7193)",
                "Institution: St. Xavier's High School, Hyderabad",
                "Academic Result: 94.2% Distinction in Mathematics & Science",
                "Issued on: 20 May 2020 • Verified Academic Record"
            )
        )
        val (c10Path, _, _) = LocalFileAndPdfManager.createSamplePdf(
            context, "cert_10th.pdf", "10th Board Merit Certificate", "St. Xavier's High School", cert10Pages
        )
        val (c12Path, _, _) = LocalFileAndPdfManager.createSamplePdf(
            context, "cert_12th.pdf", "12th Intermediate Marksheet", "Narayana Junior College",
            listOf("Intermediate Board Marks Memo" to listOf("Student: Aarav Sharma", "Score: 96.4% (MPC Stream)", "Rank: Top 2% State Merit"))
        )
        val (cHackPath, _, _) = LocalFileAndPdfManager.createSamplePdf(
            context, "cert_sih.pdf", "Smart India Hackathon Finalist", "CARE Institute of Technology",
            listOf("National Innovation Finalist" to listOf("Presented Offline-First Student Identity & Academic Vault", "Team Lead: Aarav Sharma (482 7193)", "Date: October 2026"))
        )
        val (cNptelPath, _, _) = LocalFileAndPdfManager.createSamplePdf(
            context, "cert_nptel.pdf", "NPTEL Data Structures Silver", "IIT Madras Online Certification",
            listOf("Elite + Silver Medal" to listOf("Course: Programming, Data Structures & Algorithms", "Consolidated Score: 84%", "Candidate: Aarav Sharma"))
        )

        dao.insertCertificates(
            listOf(
                CertificateEntity("cert_1", DEMO_STUDENT_ID, "edu_school", "10th Board Merit Certificate", "Marksheet", "2020-05-20", c10Path, "application/pdf"),
                CertificateEntity("cert_2", DEMO_STUDENT_ID, "edu_inter", "12th Intermediate Marksheet", "Marksheet", "2022-05-18", c12Path, "application/pdf"),
                CertificateEntity("cert_3", DEMO_STUDENT_ID, "edu_btech", "Smart India Hackathon Finalist", "Achievement", "2026-10-14", cHackPath, "application/pdf"),
                CertificateEntity("cert_4", DEMO_STUDENT_ID, "edu_btech", "NPTEL Data Structures Silver", "Course", "2026-09-02", cNptelPath, "application/pdf")
            )
        )

        // Personal Sensitive Documents
        val (aadhaarPath, _, _) = LocalFileAndPdfManager.createSamplePdf(
            context, "doc_aadhaar.pdf", "Aadhaar Identity Card", "UIDAI Verified Vault Copy",
            listOf("Government of India - Aadhaar" to listOf("Holder: Aarav Sharma", "DOB: 14-08-2005", "Number: XXXX XXXX 7419", "Note: Sensitive Personal Record - Never exposed in QR view")),
            accentHex = 0xFF0F766E.toInt()
        )
        val (panPath, _, _) = LocalFileAndPdfManager.createSamplePdf(
            context, "doc_pan.pdf", "Permanent Account Number (PAN)", "Income Tax Department",
            listOf("PAN Card Digital Copy" to listOf("Name: Aarav Sharma", "PAN: XXXXX4921K", "Status: Verified Sensitive Document")),
            accentHex = 0xFF1D4ED8.toInt()
        )
        val (incomePath, _, _) = LocalFileAndPdfManager.createSamplePdf(
            context, "doc_income.pdf", "Annual Income Certificate", "Tahsildar Office, Hyderabad",
            listOf("Official Income Certificate" to listOf("Applicant: Aarav Sharma", "Guardian: Rajesh Sharma", "Certificate No: INC-2026-99104")),
            accentHex = 0xFF4338CA.toInt()
        )

        dao.insertPersonalDocs(
            listOf(
                PersonalDocumentEntity("pdoc_1", DEMO_STUDENT_ID, "Aadhaar", "Aadhaar Card", "XXXX XXXX 7419", "2021-02-10", aadhaarPath, "application/pdf"),
                PersonalDocumentEntity("pdoc_2", DEMO_STUDENT_ID, "PAN", "PAN Card", "XXXXX4921K", "2024-07-19", panPath, "application/pdf"),
                PersonalDocumentEntity("pdoc_3", DEMO_STUDENT_ID, "Income", "Family Income Certificate", "INC-2026-99104", "2026-06-05", incomePath, "application/pdf")
            )
        )

        // 6. Classrooms & Memberships (separate Google Classroom colors per class)
        val classrooms = listOf(
            ClassRoomEntity("cls_1", "CS301A", "Data Structures", DEMO_TEACHER_ID, "Prof. Meera Nair", "CARE Institute of Technology", System.currentTimeMillis() - 9000000L, 0xFF1967D2L),
            ClassRoomEntity("cls_2", "CS302B", "Operating Systems", DEMO_TEACHER_ID, "Prof. Meera Nair", "CARE Institute of Technology", System.currentTimeMillis() - 8000000L, 0xFF007B83L),
            ClassRoomEntity("cls_3", "CS303C", "Database Systems", DEMO_TEACHER_ID, "Dr. Karthik", "CARE Institute of Technology", System.currentTimeMillis() - 7000000L, 0xFF7B1FA2L)
        )
        dao.insertClassRooms(classrooms)
        dao.insertMembership(ClassMembershipEntity("mem_1", "CS301A", DEMO_STUDENT_ID, System.currentTimeMillis()))
        dao.insertMembership(ClassMembershipEntity("mem_2", "CS302B", DEMO_STUDENT_ID, System.currentTimeMillis()))
        dao.insertMembership(ClassMembershipEntity("mem_3", "CS303C", DEMO_STUDENT_ID, System.currentTimeMillis()))

        // 6b. Sample Classroom Messages & Anonymous Student Complaint
        dao.insertClassroomMessages(
            listOf(
                ClassroomMessageEntity(
                    id = "cmsg_1",
                    classCode = "CS301A",
                    senderDisplayName = "Prof. Meera Nair",
                    isComplaint = false,
                    title = "Midterm Lab Schedule",
                    message = "Please review Unit 3 AVL rotations before Friday's lab session.",
                    createdAt = System.currentTimeMillis() - 5400000L
                ),
                ClassroomMessageEntity(
                    id = "cmsg_2",
                    classCode = "CS301A",
                    senderDisplayName = "Anonymous Student",
                    isComplaint = true,
                    title = "Lab Projector Clarity",
                    message = "The projector in Lab 3 is slightly dim for the back rows during afternoon lectures.",
                    createdAt = System.currentTimeMillis() - 2700000L
                )
            )
        )

        // 7. Classroom PDFs (Teacher + My PDFs) with real multi-page generated PDFs & searchable text
        val dsaPages = listOf(
            "Unit 1: Asymptotic Complexity & Arrays" to listOf(
                "Time complexity measures how execution grows with input size n.",
                "Big-O notation gives an upper bound: O(1), O(log n), O(n), O(n log n).",
                "Arrays provide O(1) random access via contiguous memory offsets."
            ),
            "Unit 2: Linked Lists & Stacks" to listOf(
                "Singly and doubly linked lists allow O(1) insertion at known head/tail.",
                "Stacks follow LIFO (Last In First Out) order for function call frames and undo stacks.",
                "Queues follow FIFO order and power BFS graph traversal."
            ),
            "Unit 3: Binary Search Trees & AVL" to listOf(
                "A Binary Search Tree keeps left subtree values smaller and right subtree values larger.",
                "AVL trees maintain balance factor in {-1, 0, +1} using LL, RR, LR, RL rotations.",
                "Search, insert, and delete stay O(log n) even in worst-case sequences."
            ),
            "Unit 4: Graphs, BFS, DFS & Dijkstra" to listOf(
                "Adjacency lists save space for sparse graphs: O(V + E).",
                "Dijkstra's shortest path algorithm uses a min-priority queue for non-negative weights.",
                "Topological sorting orders DAG dependencies for build pipelines and scheduling."
            ),
            "Unit 5: Dynamic Programming Patterns" to listOf(
                "Dynamic programming combines optimal substructure and overlapping subproblems.",
                "Memoization (top-down) and tabulation (bottom-up) eliminate redundant recursion.",
                "Classic problems: 0/1 Knapsack, Longest Common Subsequence, Edit Distance."
            )
        )
        val (dsaPath, dsaPageCount, dsaSize) = LocalFileAndPdfManager.createSamplePdf(
            context, "pdf_dsa_notes.pdf", "Data Structures Complete Notes", "Prof. Meera Nair • CS301A", dsaPages
        )
        val dsaSearchText = dsaPages.joinToString("\u000C") { (h, lines) -> "$h\n${lines.joinToString(" ")}" }

        val osPages = listOf(
            "Chapter 1: Process States & PCB" to listOf(
                "Processes transition between New, Ready, Running, Waiting, and Terminated states.",
                "The Process Control Block (PCB) stores PID, program counter, registers, and scheduling info."
            ),
            "Chapter 2: CPU Scheduling Algorithms" to listOf(
                "FCFS, Shortest Job First (SJF), Priority Scheduling, and Round Robin with time quantum.",
                "Turnaround time = Completion - Arrival; Waiting time = Turnaround - Burst."
            ),
            "Chapter 3: Deadlocks & Banker's Algorithm" to listOf(
                "Four Coffman conditions: Mutual Exclusion, Hold and Wait, No Preemption, Circular Wait.",
                "Banker's algorithm checks safe sequence before granting resource allocation."
            ),
            "Chapter 4: Virtual Memory & Paging" to listOf(
                "Paging divides physical memory into frames and logical address space into pages.",
                "Page replacement algorithms: FIFO, Optimal, and LRU (Least Recently Used)."
            )
        )
        val (osPath, osPageCount, osSize) = LocalFileAndPdfManager.createSamplePdf(
            context, "pdf_os_unit3.pdf", "OS Deadlocks & Paging (View Only)", "Prof. Meera Nair • CS302B", osPages, 0xFF4F46E5.toInt()
        )
        val osSearchText = osPages.joinToString("\u000C") { (h, lines) -> "$h\n${lines.joinToString(" ")}" }

        val myPdfPages = listOf(
            "Midterm Quick Revision Sheet" to listOf(
                "Key formula: Master Theorem T(n) = aT(n/b) + f(n).",
                "Remember: Dijkstra fails on negative edge weights — use Bellman-Ford.",
                "Revise AVL double rotations before Friday quiz."
            ),
            "Important Exam Questions" to listOf(
                "1. Compare B-Tree vs B+ Tree indexing in DBMS.",
                "2. Trace Banker's safety check for 5 processes and 3 resource types.",
                "3. Implement LRU cache in O(1) using HashMap + Doubly Linked List."
            )
        )
        val (myPath, myPageCount, mySize) = LocalFileAndPdfManager.createSamplePdf(
            context, "pdf_my_revision.pdf", "My DSA Revision Cheatsheet", "Aarav Sharma • Personal Notes", myPdfPages, 0xFF0F766E.toInt()
        )
        val mySearchText = myPdfPages.joinToString("\u000C") { (h, lines) -> "$h\n${lines.joinToString(" ")}" }

        dao.insertPdfs(
            listOf(
                PdfFileEntity(
                    id = "pdf_1",
                    classCode = "CS301A",
                    subjectId = "sub_cs301",
                    ownerId = DEMO_TEACHER_ID,
                    ownerName = "Prof. Meera Nair",
                    title = "DSA Complete Lecture Notes",
                    isTeacherPdf = true,
                    filePath = dsaPath,
                    cachedPath = dsaPath,
                    totalPages = dsaPageCount,
                    fileSizeLabel = dsaSize,
                    uploadedDate = today.plusDays(-2).toIso(),
                    permission = PdfPermission.VIEW_DOWNLOAD.name,
                    isOpened = false,
                    lastOpenedPage = 0,
                    bookmarkedPagesCsv = "2",
                    searchableText = dsaSearchText
                ),
                PdfFileEntity(
                    id = "pdf_2",
                    classCode = "CS302B",
                    subjectId = "sub_cs302",
                    ownerId = DEMO_TEACHER_ID,
                    ownerName = "Prof. Meera Nair",
                    title = "OS Deadlocks & Paging Slides",
                    isTeacherPdf = true,
                    filePath = osPath,
                    cachedPath = osPath,
                    totalPages = osPageCount,
                    fileSizeLabel = osSize,
                    uploadedDate = today.plusDays(-1).toIso(),
                    permission = PdfPermission.VIEW_ONLY.name,
                    isOpened = false,
                    lastOpenedPage = 0,
                    bookmarkedPagesCsv = "",
                    searchableText = osSearchText
                ),
                PdfFileEntity(
                    id = "pdf_3",
                    classCode = "CS301A",
                    subjectId = "sub_cs301",
                    ownerId = DEMO_STUDENT_ID,
                    ownerName = "Aarav Sharma",
                    title = "My DSA Revision Cheatsheet",
                    isTeacherPdf = false,
                    filePath = myPath,
                    cachedPath = myPath,
                    totalPages = myPageCount,
                    fileSizeLabel = mySize,
                    uploadedDate = today.plusDays(-3).toIso(),
                    permission = PdfPermission.VIEW_DOWNLOAD.name,
                    isOpened = true,
                    lastOpenedPage = 0,
                    bookmarkedPagesCsv = "0",
                    searchableText = mySearchText
                )
            )
        )

        // 8. Sample Highlight for revision
        dao.insertHighlight(
            HighlightEntity(
                id = "hl_1",
                pdfId = "pdf_1",
                userId = DEMO_STUDENT_ID,
                pageNumber = 2,
                snippet = "AVL balance factor {-1, 0, +1}",
                note = "Important for 10-mark rotation proof in midterm!",
                colorHex = 0xFFFDE047,
                normY = 0.38f,
                createdAt = System.currentTimeMillis() - 3600000L
            )
        )

        // 9. Sample Pending QR Access Request + Notification
        dao.insertQrRequest(
            QrAccessRequestEntity(
                id = "qr_req_demo_1",
                studentId = DEMO_STUDENT_ID,
                studentCode = "4827193",
                requesterName = "Campus Placement Cell",
                requesterDevice = "Verifier Desk • Android",
                status = QrRequestStatus.PENDING.name,
                requestedAt = System.currentTimeMillis() - 1800000L
            )
        )

        dao.insertNotification(
            AppNotificationEntity(
                id = "notif_1",
                userId = DEMO_STUDENT_ID,
                title = "QR Verification Request",
                message = "Campus Placement Cell requested access to view a certificate via your QR.",
                type = "QR_REQUEST",
                createdAt = System.currentTimeMillis() - 1800000L
            )
        )
        dao.insertNotification(
            AppNotificationEntity(
                id = "notif_2",
                userId = DEMO_STUDENT_ID,
                title = "Mark Today's Attendance",
                message = "Today's BTech subject attendance is still pending.",
                type = "ATTENDANCE",
                createdAt = System.currentTimeMillis() - 600000L
            )
        )
        dao.insertNotification(
            AppNotificationEntity(
                id = "notif_3",
                userId = DEMO_STUDENT_ID,
                title = "Data Structures • Prof. Meera Nair",
                message = "Midterm Lab Schedule: Please review Unit 3 AVL rotations before Friday's lab session.",
                type = "CLASS_MESSAGE",
                createdAt = System.currentTimeMillis() - 5400000L
            )
        )
        dao.insertNotification(
            AppNotificationEntity(
                id = "notif_t1",
                userId = DEMO_TEACHER_ID,
                title = "Anonymous Complaint • Data Structures",
                message = "Lab Projector Clarity: The projector in Lab 3 is slightly dim for the back rows during afternoon lectures.",
                type = "COMPLAINT",
                createdAt = System.currentTimeMillis() - 2700000L
            )
        )

        prefs.setDemoSeeded(true)
    }
}
