package com.example.demo.examOnline.service.impl.violationLogServiceImlTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Timestamp;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.examOnline.domain.enums.ViolationType;
import com.example.demo.examOnline.dto.request.LogViolationRequest;
import com.example.demo.examOnline.repository.ExamRepository;
import com.example.demo.examOnline.repository.StudentClassRepository;
import com.example.demo.examOnline.repository.StudentExamRepository;
import com.example.demo.examOnline.repository.UserRepository;
import com.example.demo.examOnline.repository.ViolationLogRepository;
import com.example.demo.examOnline.service.impl.ViolationLogServiceImpl;
import com.example.demo.examOnline.service.impl.violationLogServiceImlTest.ViolationLogTestHelper.StudentExamSeed;
import com.example.demo.examOnline.service.impl.violationLogServiceImlTest.ViolationLogTestHelper.ClassSeed;
import com.example.demo.examOnline.service.impl.violationLogServiceImlTest.ViolationLogTestHelper.ExamSeed;
import com.example.demo.examOnline.service.impl.violationLogServiceImlTest.ViolationLogTestHelper.UserSeed;

/**
 * Bộ Unit Test rà soát logic ghi nhận vi phạm trong quá trình thi (Log Violation).
 * Dữ liệu thành công được seed trực tiếp vào MySQL thật qua JDBC/JPA, sau đó
 * rollback tự động sau mỗi test.
 */

@DataJpaTest(properties = {
    "spring.datasource.url=jdbc:mysql://localhost:3306/online_exam_platform?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true",
    "spring.datasource.username=root",
    "spring.datasource.password=dnp220598",
    "spring.jpa.hibernate.ddl-auto=update"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional
@SuppressWarnings("null")
@Import(ViolationLogTestHelper.class)
class ViolationLogServiceImplLogViolationTest {

    @Autowired
    private ViolationLogRepository violationLogRepository;
    @Autowired
    private ExamRepository examRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private StudentExamRepository studentExamRepository;
    @Autowired
    private StudentClassRepository studentClassRepository;
    @Autowired
    private ViolationLogTestHelper helper;

    private ViolationLogServiceImpl violationLogService;

    @BeforeEach
    void setUp() {
        violationLogService = new ViolationLogServiceImpl(
                violationLogRepository,
                examRepository,
                userRepository,
                studentExamRepository,
                studentClassRepository);
    }

    /*
     * Tên Test: studentId null
     * Mục tiêu: Validate input khi studentId không được truyền vào.
     * Input:
     * Gọi violationLogService.logViolation với studentId=null.
     * DB: Không cần seed dữ liệu vì fail ở bước validate input.
     * Output: Throw RuntimeException với message "studentId is required".
     */
    @Test
    void case1_logViolation_missingStudentId_shouldThrowStudentNotFound() {
    LogViolationRequest req = LogViolationRequest.builder()
        .examId(1)
        .studentId(null)
        .violationType(ViolationType.EYE_GAZE)
        .message("Missing student id")
        .sessionId("S1")
        .build();

    RuntimeException ex = assertThrows(RuntimeException.class, () -> violationLogService.logViolation(req));
    assertEquals("studentId is required", ex.getMessage());
    }

    /*
     * Tên Test: examId null
     * Mục tiêu: Validate input khi examId không được truyền vào.
     * Input:
     * Gọi violationLogService.logViolation với examId=null.
     * DB: Không cần seed dữ liệu vì fail ở bước validate input.
     * Output: Throw RuntimeException với message "examId is required".
     */
    @Test
    void case2_logViolation_missingExamId_shouldThrowExamNotFound() {
    LogViolationRequest req = LogViolationRequest.builder()
        .examId(null)
        .studentId(10)
        .violationType(ViolationType.EYE_GAZE)
        .message("Missing exam id")
        .sessionId("S1")
        .build();

    RuntimeException ex = assertThrows(RuntimeException.class, () -> violationLogService.logViolation(req));
    assertEquals("examId is required", ex.getMessage());
    }

    /*
     * Tên Test: Có session trước đó mới log được
     * Mục tiêu: Kiểm tra khi student đã có student_exam thì log violation được lưu.
     * Input:
     * Gọi violationLogService.logViolation với examId=1603, studentId=1610, sessionId="S1".
     * DB:
     * Seed teacher, student, class, exam và student_exams trước khi log.
     * Output:
     * violation_logs được lưu đúng 1 bản ghi với type/message/sessionId khớp dữ liệu đầu vào.
     */
    @Test
    void case3_logViolation_success_shouldSaveLog() {
        int teacherId = 1601;
        int classId = 1602;
        int examId = 1603;
        int studentId = 1610;
        LocalDateTime now = LocalDateTime.now();

        helper.seedCoreData(teacherId, studentId, classId);
        helper.seedExam(new ExamSeed(
            examId, "Exam 1", "Math", 60, 10.0,
            Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
            false, false, 1, "PUBLISHED",
            Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusDays(1)), classId, teacherId));
        helper.seedStudentExam(new StudentExamSeed(
            studentId,
            examId,
            "https://cdn/video.mp4",
            Timestamp.valueOf(now.minusMinutes(10)),
            null));

        LogViolationRequest req = LogViolationRequest.builder()
            .examId(examId)
            .studentId(studentId)
            .violationType(ViolationType.EYE_GAZE)
            .message("Eye gaze violation")
            .sessionId("S1")
            .build();

        violationLogService.logViolation(req);

        var logs = violationLogRepository.findByExamExamIdAndStudentUserId(examId, studentId);
        assertEquals(1, logs.size());
        assertEquals(1L, violationLogRepository.countByExamId(examId));
        assertEquals(ViolationType.EYE_GAZE, logs.get(0).getViolationType());
        assertEquals("Eye gaze violation", logs.get(0).getMessage());
        assertEquals("S1", logs.get(0).getSessionId());
    }

    /*
     * Tên Test: Chưa bắt đầu bài thi
     * Mục tiêu: Chặn ghi log khi student chưa có student_exam cho exam tương ứng.
     * Input:
     * Gọi violationLogService.logViolation với examId=1703, studentId=1710, sessionId="S1".
     * DB:
     * Seed teacher, student, class, exam nhưng không seed student_exam.
     * Output:
     * Throw RuntimeException với message "Student exam not started: examId=1703, studentId=1710".
     * Đồng thời không có bản ghi violation_logs nào được lưu.
     */
    @Test
    void case4_logViolation_examNotStarted_shouldNotSaveLog() {
        int teacherId = 1701;
        int classId = 1702;
        int examId = 1703;
        int studentId = 1710;
        LocalDateTime now = LocalDateTime.now();

        helper.seedCoreData(teacherId, studentId, classId);
        helper.seedExam(new ExamSeed(
                examId, "Exam 1", "Math", 60, 10.0,
                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                false, false, 1, "PUBLISHED",
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusDays(1)), classId, teacherId));

        LogViolationRequest req = LogViolationRequest.builder()
                .examId(examId)
                .studentId(studentId)
                .violationType(ViolationType.EYE_GAZE)
                .message("Should not be logged")
                .sessionId("S1")
                .build();

        RuntimeException ex = assertThrows(RuntimeException.class, () -> violationLogService.logViolation(req));
        assertEquals("Student exam not started: examId=" + examId + ", studentId=" + studentId, ex.getMessage());
        assertEquals(0L, violationLogRepository.countByExamId(examId));
        assertEquals(0, violationLogRepository.findByExamExamIdAndStudentUserId(examId, studentId).size());
    }

    /*
     * Tên Test: violationType null
     * Mục tiêu: Validate input khi violationType không được truyền vào.
     * Input:
     * Gọi violationLogService.logViolation với violationType=null.
     * DB:
     * Seed teacher, student, class, exam và student_exam.
     * Output: Throw RuntimeException với message "violationType is required".
     */
    @Test
    void case5_logViolation_missingViolationType_shouldThrowException() {
        int teacherId = 1701;
        int classId = 1702;
        int examId = 1703;
        int studentId = 1710;
        LocalDateTime now = LocalDateTime.now();

        helper.seedCoreData(teacherId, studentId, classId);
        helper.seedExam(new ExamSeed(
                examId, "Exam 1", "Math", 60, 10.0,
                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                false, false, 1, "PUBLISHED",
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusDays(1)), classId, teacherId));

        LogViolationRequest req = LogViolationRequest.builder()
                .examId(examId)
                .studentId(studentId)
                .violationType(null)
                .message("Type missing")
                .sessionId("S1")
                .build();

        RuntimeException ex = assertThrows(RuntimeException.class, () -> violationLogService.logViolation(req));
        assertEquals("violationType is required", ex.getMessage());
        assertEquals(0L, violationLogRepository.countByExamId(examId));
    }

    /*
     * Tên Test: sessionId null
     * Mục tiêu: Validate input khi sessionId không được truyền vào.
     * Input:
     * Gọi violationLogService.logViolation với sessionId=null.
     * DB:
     * Seed teacher, student, class, exam và student_exam.
     * Output: Throw RuntimeException với message "sessionId is required".
     */
    @Test
    void case6_logViolation_missingSessionId_shouldThrowException() {
        int teacherId = 1801;
        int classId = 1802;
        int examId = 1803;
        int studentId = 1810;
        LocalDateTime now = LocalDateTime.now();

        helper.seedCoreData(teacherId, studentId, classId);
        helper.seedExam(new ExamSeed(
                examId, "Exam 1", "Math", 60, 10.0,
                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                false, false, 1, "PUBLISHED",
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusDays(1)), classId, teacherId));

        LogViolationRequest req = LogViolationRequest.builder()
                .examId(examId)
                .studentId(studentId)
                .violationType(ViolationType.EYE_GAZE)
                .message("Session missing")
                .sessionId(null)
                .build();

        RuntimeException ex = assertThrows(RuntimeException.class, () -> violationLogService.logViolation(req));
        assertEquals("sessionId is required", ex.getMessage());
        assertEquals(0L, violationLogRepository.countByExamId(examId));
    }

    /*
     * Tên Test: student không tồn tại
     * Mục tiêu: Validate khi studentId không tồn tại trong database.
     * Input:
     * Gọi violationLogService.logViolation với studentId=999.
     * DB:
     * Seed teacher, class, exam nhưng không seed student tương ứng.
     * Output: Throw RuntimeException với message "Student not found: 999".
     */
    @Test
    void case7_logViolation_studentNotFound_shouldThrowException() {
        int teacherId = 1901;
        int classId = 1902;
        int examId = 1903;
        LocalDateTime now = LocalDateTime.now();

        helper.seedUser(new UserSeed(
                teacherId, "teacher-1901@test.com", "hash", "Teacher", "0900001901", null,
                "T-1901", "TEACHER", true,
                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
        helper.seedClass(new ClassSeed(
                classId, "Class 1902", "CLASS-1902", "Class 1902", teacherId,
                true, Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
        helper.seedExam(new ExamSeed(
                examId, "Exam", "Math", 60, 10.0,
                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                false, false, 1, "PUBLISHED",
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusDays(1)), classId, teacherId));

        LogViolationRequest req = LogViolationRequest.builder()
                .examId(examId)
                .studentId(999)
                .violationType(ViolationType.EYE_GAZE)
                .message("Student missing")
                .sessionId("S1")
                .build();

        RuntimeException ex = assertThrows(RuntimeException.class, () -> violationLogService.logViolation(req));
        assertEquals("Student not found: 999", ex.getMessage());
        assertEquals(0L, violationLogRepository.countByExamId(examId));
    }

    /*
     * Tên Test: exam không tồn tại
     * Mục tiêu: Validate khi examId không tồn tại trong database.
     * Input:
     * Gọi violationLogService.logViolation với examId=999.
     * DB: Không cần seed dữ liệu vì fail ở bước tìm exam.
     * Output: Throw RuntimeException với message "Exam not found: 999".
     */
    @Test
    void case8_logViolation_examNotFound_shouldThrowException() {
        LogViolationRequest req = LogViolationRequest.builder()
                .examId(999)
                .studentId(10)
                .violationType(ViolationType.EYE_GAZE)
                .message("Exam missing")
                .sessionId("S1")
                .build();

        RuntimeException ex = assertThrows(RuntimeException.class, () -> violationLogService.logViolation(req));
        assertEquals("Exam not found: 999", ex.getMessage());
        assertEquals(0L, violationLogRepository.countByExamId(999));
    }
}
