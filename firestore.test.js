const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const TEACHER_UID = "teacher_uid_01";
const STUDENT_UID = "student_uid_02";
const OUTSIDER_UID = "outsider_uid_03";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users: denied all reads and writes", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(STUDENT_UID).get());
  await assertFails(unauth.collection("public_profiles").doc("4827193").get());
  await assertFails(unauth.collection("classrooms").doc("DS301K").get());
  await assertFails(unauth.collection("classrooms").get());
  await assertFails(
    unauth.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      studentCode: "4827193",
      role: "STUDENT",
      fullName: "Hacker",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Users & private subcollections: owner CRUD + partial update + cross-user & escalation isolation", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const created = pastDate(20000);

  // Create owner profile (NO @DocumentId id field)
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      studentCode: "4827193",
      role: "STUDENT",
      fullName: "Aarav Kumar",
      email: "aarav@example.com",
      phone: "+919876543210",
      appPin: "1234",
      currentEducationLevel: "BTech",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).update({
      fullName: "Aarav K",
      updatedAt: pastDate(1000),
    })
  );

  // Self-escalation / immutable field mutation / ghost field blocked
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).update({
      role: "TEACHER",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Cross-user PII read & write blocked
  await assertFails(outsiderDb.collection("users").doc(STUDENT_UID).get());
  await assertFails(outsiderDb.collection("users").doc(STUDENT_UID).update({ fullName: "Pwned", updatedAt: pastDate() }));

  // Owner private personal_docs (Aadhaar/PAN)
  await assertSucceeds(
    studentDb
      .collection("users")
      .doc(STUDENT_UID)
      .collection("personal_docs")
      .doc("pdoc_01")
      .set({
        userId: STUDENT_UID,
        category: "Aadhaar",
        title: "Aadhaar Card",
        docNumberMasked: "XXXX-XXXX-9012",
        issueDate: "2024-01-10",
        mimeType: "application/pdf",
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).collection("personal_docs").get()
  );
  await assertFails(
    outsiderDb.collection("users").doc(STUDENT_UID).collection("personal_docs").get()
  );

  // Education subcollection uses `ongoing` (not is-prefixed)
  await assertSucceeds(
    studentDb
      .collection("users")
      .doc(STUDENT_UID)
      .collection("educations")
      .doc("edu_01")
      .set({
        userId: STUDENT_UID,
        level: "BTech",
        institutionName: "MIT Campus",
        place: "Hyderabad",
        startDate: "2024-06-01",
        endDate: "Ongoing",
        approxEndDate: "2028-05-01",
        ongoing: true,
        marksPercentage: "",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Future timestamp rejected
  await assertFails(
    studentDb
      .collection("users")
      .doc(STUDENT_UID)
      .collection("educations")
      .doc("edu_future")
      .set({
        userId: STUDENT_UID,
        level: "Inter",
        institutionName: "City College",
        place: "Chennai",
        startDate: "2022-06-01",
        endDate: "2024-04-30",
        ongoing: false,
        marksPercentage: "92%",
        createdAt: new Date(Date.now() + 120000),
        updatedAt: created,
      })
  );
});

test("Public QR profiles: exact code get allowed, unfiltered list denied, cross-user update denied", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    studentDb.collection("public_profiles").doc("4827193").set({
      userId: STUDENT_UID,
      studentCode: "4827193",
      fullName: "Aarav Kumar",
      role: "STUDENT",
      currentInstitution: "MIT Campus",
      publicCertificateSummaries: ["cert_1|Bonafide|Academic|2026-01-15|application/pdf"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Exact lookup by signed-in verifier succeeds
  await assertSucceeds(outsiderDb.collection("public_profiles").doc("4827193").get());
  // Unfiltered directory listing fails
  await assertFails(outsiderDb.collection("public_profiles").get());
  // Cross-user tamper fails
  await assertFails(
    outsiderDb.collection("public_profiles").doc("4827193").update({
      fullName: "Spoofed",
      updatedAt: pastDate(500),
    })
  );
});

test("Multi-user Classroom: Teacher creates, Student joins, live messages & anonymous complaints work securely", async () => {
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const t0 = pastDate(20000);

  // 1. Teacher creates classroom
  await assertSucceeds(
    teacherDb.collection("classrooms").doc("DS301K").set({
      classCode: "DS301K",
      subjectName: "Data Structures",
      teacherId: TEACHER_UID,
      teacherName: "Prof. Rao",
      institutionName: "Engineering Dept",
      themeColorHex: 0xff1967d2,
      memberUids: [],
      messageIds: [],
      pdfIds: [],
      createdAtMillis: Date.now() - 20000,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // 2. Student cannot hijack classroom creation with spoofed teacherId
  await assertFails(
    studentDb.collection("classrooms").doc("FAKE99").set({
      classCode: "FAKE99",
      subjectName: "Fake",
      teacherId: TEACHER_UID,
      teacherName: "Prof. Rao",
      institutionName: "Engineering Dept",
      themeColorHex: 0xff1967d2,
      memberUids: [],
      messageIds: [],
      pdfIds: [],
      createdAtMillis: Date.now(),
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // 3. Student looks up class by code and joins
  await assertSucceeds(studentDb.collection("classrooms").doc("DS301K").get());
  await assertSucceeds(
    studentDb.collection("classrooms").doc("DS301K").update({
      memberUids: [STUDENT_UID],
      updatedAt: pastDate(10000),
    })
  );

  // Student cannot add another random user or rename subject
  await assertFails(
    studentDb.collection("classrooms").doc("DS301K").update({
      memberUids: [STUDENT_UID, OUTSIDER_UID],
      updatedAt: pastDate(5000),
    })
  );
  await assertFails(
    studentDb.collection("classrooms").doc("DS301K").update({
      subjectName: "Hacked Subject",
      updatedAt: pastDate(5000),
    })
  );

  // 4. Scoped list queries succeed; unfiltered list fails
  await assertSucceeds(
    teacherDb.collection("classrooms").where("teacherId", "==", TEACHER_UID).get()
  );
  await assertSucceeds(
    studentDb.collection("classrooms").where("memberUids", "array-contains", STUDENT_UID).get()
  );
  await assertFails(studentDb.collection("classrooms").get());
  await assertFails(outsiderDb.collection("classrooms").get());

  // 5. Teacher sends announcement to classroom
  await assertSucceeds(
    teacherDb
      .collection("classrooms")
      .doc("DS301K")
      .collection("messages")
      .doc("cmsg_01")
      .set({
        classCode: "DS301K",
        teacherId: TEACHER_UID,
        memberUids: [STUDENT_UID],
        senderDisplayName: "Prof. Rao",
        complaint: false,
        title: "Exam Schedule",
        message: "Midterm syllabus covers Trees and Graphs.",
        createdAtMillis: Date.now() - 8000,
        createdAt: pastDate(8000),
      })
  );

  // Student reads teacher announcement via aligned query
  await assertSucceeds(
    studentDb
      .collection("classrooms")
      .doc("DS301K")
      .collection("messages")
      .where("memberUids", "array-contains", STUDENT_UID)
      .get()
  );
  // Non-member outsider blocked from reading messages
  await assertFails(
    outsiderDb
      .collection("classrooms")
      .doc("DS301K")
      .collection("messages")
      .doc("cmsg_01")
      .get()
  );

  // 6. Enrolled student sends anonymous complaint (strictly Anonymous Student)
  await assertSucceeds(
    studentDb
      .collection("classrooms")
      .doc("DS301K")
      .collection("messages")
      .doc("cmsg_02")
      .set({
        classCode: "DS301K",
        teacherId: TEACHER_UID,
        memberUids: [STUDENT_UID],
        senderDisplayName: "Anonymous Student",
        complaint: true,
        title: "Projector Issue",
        message: "Lab projector is blurry in back rows.",
        createdAtMillis: Date.now() - 3000,
        createdAt: pastDate(3000),
      })
  );

  // Student cannot pose as teacher to send non-complaint announcement
  await assertFails(
    studentDb
      .collection("classrooms")
      .doc("DS301K")
      .collection("messages")
      .doc("cmsg_spoof")
      .set({
        classCode: "DS301K",
        teacherId: TEACHER_UID,
        memberUids: [STUDENT_UID],
        senderDisplayName: "Prof. Rao",
        complaint: false,
        title: "Class Cancelled",
        message: "No class today",
        createdAtMillis: Date.now(),
        createdAt: pastDate(1000),
      })
  );

  // Teacher cannot send message unless they own the class; teacher CAN upload PDF
  await assertSucceeds(
    teacherDb
      .collection("classrooms")
      .doc("DS301K")
      .collection("pdfs")
      .doc("pdf_01")
      .set({
        classCode: "DS301K",
        subjectId: "sub_01",
        ownerId: TEACHER_UID,
        ownerName: "Prof. Rao",
        teacherId: TEACHER_UID,
        memberUids: [STUDENT_UID],
        title: "Unit 3 Trees Notes",
        teacherPdf: true,
        totalPages: 12,
        fileSizeLabel: "240 KB",
        uploadedDate: "2026-12-12",
        permission: "VIEW_ONLY",
        createdAt: pastDate(2000),
        updatedAt: pastDate(2000),
      })
  );
  await assertSucceeds(
    studentDb
      .collection("classrooms")
      .doc("DS301K")
      .collection("pdfs")
      .where("memberUids", "array-contains", STUDENT_UID)
      .get()
  );
  await assertFails(
    studentDb
      .collection("classrooms")
      .doc("DS301K")
      .collection("pdfs")
      .doc("pdf_bad")
      .set({
        classCode: "DS301K",
        ownerId: STUDENT_UID,
        ownerName: "Aarav",
        teacherId: TEACHER_UID,
        memberUids: [STUDENT_UID],
        title: "Unauthorized PDF",
        teacherPdf: true,
        totalPages: 1,
        permission: "VIEW_DOWNLOAD",
        createdAt: pastDate(1000),
        updatedAt: pastDate(1000),
      })
  );
});

test("QR access requests: verifier creates PENDING, owner approves once, terminal state locked", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const verifierDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const t0 = pastDate(10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("public_profiles").doc("4827193").set({
      userId: STUDENT_UID,
      studentCode: "4827193",
      fullName: "Aarav Kumar",
      role: "STUDENT",
      currentInstitution: "MIT Campus",
      publicCertificateSummaries: [],
      createdAt: t0,
      updatedAt: t0,
    });
  });

  // Verifier creates PENDING request
  await assertSucceeds(
    verifierDb.collection("qr_requests").doc("qr_01").set({
      studentId: STUDENT_UID,
      studentCode: "4827193",
      requesterUid: OUTSIDER_UID,
      requesterName: "HR Verifier",
      requesterDevice: "Verifier Phone",
      status: "PENDING",
      allowDownload: false,
      requestedAt: Date.now() - 8000,
      approvedAt: 0,
      expiresAt: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Verifier cannot self-approve
  await assertFails(
    verifierDb.collection("qr_requests").doc("qr_01").update({
      status: "APPROVED",
      approvedAt: Date.now(),
      expiresAt: Date.now() + 300000,
      updatedAt: pastDate(1000),
    })
  );

  // Owner approves PENDING request
  await assertSucceeds(
    studentDb.collection("qr_requests").doc("qr_01").update({
      status: "APPROVED",
      approvedCertificateId: "cert_01",
      approvedCertificateTitle: "Bonafide Certificate",
      approvedMimeType: "application/pdf",
      allowDownload: false,
      approvedAt: Date.now() - 1000,
      expiresAt: Date.now() + 299000,
      updatedAt: pastDate(500),
    })
  );

  // Terminal state lock: cannot modify after APPROVED
  await assertFails(
    studentDb.collection("qr_requests").doc("qr_01").update({
      status: "REJECTED",
      updatedAt: pastDate(100),
    })
  );
});
