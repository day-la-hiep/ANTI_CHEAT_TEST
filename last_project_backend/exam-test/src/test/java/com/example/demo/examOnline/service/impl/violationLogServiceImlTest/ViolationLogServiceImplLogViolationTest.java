package com.example.demo.examOnline.service.impl.violationLogServiceImlTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Timestamp;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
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
import com.example.demo.examOnline.testsupport.IntegrationDataJpaTest;

/**
 * Bộ test cho hàm logViolation của ViolationLogServiceImpl.
 * Mục tiêu: xác nhận validate input và luồng ghi dữ liệu vi phạm theo đúng quan
 * hệ:
 * - users.user_id (student/teacher)
 * - exams.exam_id
 * - student_exams (student_id, exam_id)
 * - violation_logs (student_id, exam_id, violation_type, session_id)
 *
 * Mỗi test mô tả rõ Input, dữ liệu DB seed, và Output kỳ vọng.
 * Dữ liệu test chạy trên MySQL thật và rollback tự động sau mỗi test.
 */

@IntegrationDataJpaTest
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
         * ID: TC_LBT_63
         * Tên test: Case 1 - Thiếu studentId
         * Mục tiêu: chặn request khi không có định danh học sinh.
         * Input:examId = 1, request.studentId = null, request.violationType = EYE_GAZE,
         * request.sessionId = "S1"
         * Output:
         * throw IllegalArgumentException("studentId is required")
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

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> violationLogService.logViolation(req));
                assertEquals("studentId is required", ex.getMessage());
        }

        /*
         * ID: TC_LBT_64
         * Tên test: Case 2 - Thiếu examId
         * Mục tiêu: chặn request khi không có định danh bài thi.
         * Input: examId = null, request.studentId = 10, request.violationType =
         * EYE_GAZE, request.sessionId = "S1"
         * Output:
         * throw IllegalArgumentException("examId is required")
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

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> violationLogService.logViolation(req));
                assertEquals("examId is required", ex.getMessage());
        }

        /*
         * ID: TC_LBT_65
         * Tên test: Case 3 - Ghi vi phạm thành công
         * Mục tiêu: xác nhận lưu violation_logs khi quan hệ dữ liệu đầy đủ.
         * Input: request.examId = 1603, request.studentId = 1610, request.violationType
         * = EYE_GAZE, request.message = "Eye gaze violation", request.sessionId = "S1"
         * DB:
         * - users: teacher_id=1601, student_id=1610
         * - classes: class_id=1602 do teacher_id=1601 quản lý
         * - exams: exam_id=1603 thuộc class_id=1602
         * - student_exams: (student_id=1610, exam_id=1603)
         * Output:
         * ViolationLog(examId=1603, studentId=1610, violationType=EYE_GAZE,
         * message="Eye gaze violation", sessionId="S1")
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
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusDays(1)), classId,
                                teacherId));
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
         * ID: TC_LBT_66
         * Tên test: Case 5 - Thiếu violationType
         * Mục tiêu: validate loại vi phạm bắt buộc phải có.
         * Input:
         * - request.examId = 1703
         * - request.studentId = 1710
         * - request.violationType = null
         * - request.sessionId = "S1"
         * DB seed:
         * - users/class/exam được seed với ID 1701/1710/1702/1703
         * - không cần seed student_exams vì fail ngay ở validate input
         * Output:
         * - Ném RuntimeException: "violationType is required"
         * - Không phát sinh violation_logs
         */
        @Test
        void case4_logViolation_missingViolationType_shouldThrowException() {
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
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusDays(1)), classId,
                                teacherId));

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
         * ID: TC_LBT_67
         * Tên test: Case 6 - Thiếu sessionId
         * Mục tiêu: validate sessionId bắt buộc phải có.
         * Input:
         * - request.examId = 1803
         * - request.studentId = 1810
         * - request.violationType = EYE_GAZE
         * - request.sessionId = null
         * DB seed:
         * - users/class/exam được seed với ID 1801/1810/1802/1803
         * - không cần seed student_exams vì fail ngay ở validate input
         * Output:
         * - Ném RuntimeException: "sessionId is required"
         * - Không phát sinh violation_logs cho exam_id=1803
         */
        @Test
        void case5_logViolation_missingSessionId_shouldThrowException() {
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
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusDays(1)), classId,
                                teacherId));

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
         * ID: TC_LBT_68
         * Tên test: Case 7 - Student không tồn tại
         * Mục tiêu: báo lỗi khi studentId không tồn tại trong bảng users.
         * Input:
         * - request.examId = 1903
         * - request.studentId = 999
         * - request.violationType = EYE_GAZE
         * - request.sessionId = "S1"
         * DB seed:
         * - users chỉ có teacher_id=1901 (không có user_id=999)
         * - classes: class_id=1902
         * - exams: exam_id=1903 thuộc class_id=1902
         * Output:
         * - Ném RuntimeException: "Student not found: 999"
         * - Không phát sinh violation_logs cho exam_id=1903
         */
        @Test
        void case6_logViolation_studentNotFound_shouldThrowException() {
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
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusDays(1)), classId,
                                teacherId));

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
         * ID: TC_LBT_69
         * Tên test: Case 8 - Exam không tồn tại
         * Mục tiêu: báo lỗi khi examId không tồn tại trong bảng exams.
         * Input:
         * - request.examId = 999
         * - request.studentId = 10
         * - request.violationType = EYE_GAZE
         * - request.sessionId = "S1"
         * DB seed: không cần, vì fail ngay tại bước tìm exam theo ID.
         * Output:
         * - Ném RuntimeException: "Exam not found: 999"
         * - violationLogRepository.countByExamId(999) = 0
         */
        @Test
        void case7_logViolation_examNotFound_shouldThrowException() {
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

        /*
         * ID: TC_LBT_70
         * Tên test: Case 4 - Student chưa bắt đầu bài thi
         * Mục tiêu: từ chối ghi log nếu không tồn tại bản ghi student_exams tương ứng.
         * Input: examId=1703, studentId=1710, violationType=EYE_GAZE,
         * message="Should not be logged", sessionId="S1"
         * DB seed:
         * - users: teacher_id=1701, student_id=1710
         * - classes: class_id=1702
         * - exams: exam_id=1703
         * Không có student exams cho cặp (examId=1703, studentId=1710)
         * Output:
         * - Throw
         * RuntimeException("Student exam not started: examId=1703, studentId=1710")
         */
        @Test
        void case8_logViolation_examNotStarted_shouldNotSaveLog() {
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
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusDays(1)), classId,
                                teacherId));

                LogViolationRequest req = LogViolationRequest.builder()
                                .examId(examId)
                                .studentId(studentId)
                                .violationType(ViolationType.EYE_GAZE)
                                .message("Should not be logged")
                                .sessionId("S1")
                                .build();

                RuntimeException ex = assertThrows(RuntimeException.class, () -> violationLogService.logViolation(req));
                assertEquals("Student exam not started: examId=" + examId + ", studentId=" + studentId,
                                ex.getMessage());
                assertEquals(0L, violationLogRepository.countByExamId(examId));
                assertEquals(0, violationLogRepository.findByExamExamIdAndStudentUserId(examId, studentId).size());
        }
}
