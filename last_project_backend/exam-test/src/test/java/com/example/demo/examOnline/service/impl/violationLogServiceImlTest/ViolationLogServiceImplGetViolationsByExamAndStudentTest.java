package com.example.demo.examOnline.service.impl.violationLogServiceImlTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.examOnline.domain.enums.ViolationType;
import com.example.demo.examOnline.dto.response.ViolationLogResponse;
import com.example.demo.examOnline.repository.ExamRepository;
import com.example.demo.examOnline.repository.StudentClassRepository;
import com.example.demo.examOnline.repository.StudentExamRepository;
import com.example.demo.examOnline.repository.UserRepository;
import com.example.demo.examOnline.repository.ViolationLogRepository;
import com.example.demo.examOnline.service.impl.ViolationLogServiceImpl;
import com.example.demo.examOnline.service.impl.violationLogServiceImlTest.ViolationLogTestHelper.ExamSeed;

/**
 * Bộ Unit Test rà soát logic lấy danh sách vi phạm theo bài thi và sinh viên
 * (Get Violations By Exam And Student).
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
@Import(ViolationLogTestHelper.class)
class ViolationLogServiceImplGetViolationsByExamAndStudentTest {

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
        private JdbcTemplate jdbcTemplate;

        private ViolationLogServiceImpl violationLogService;
        private ViolationLogTestHelper helper;

        @BeforeEach
        void setUp() {
                violationLogService = new ViolationLogServiceImpl(
                                violationLogRepository,
                                examRepository,
                                userRepository,
                                studentExamRepository,
                                studentClassRepository);
                helper = new ViolationLogTestHelper(jdbcTemplate);
        }

                /*
                 * Tên Test: Có dữ liệu vi phạm
                 * Mục tiêu: Kiểm tra map đầy đủ danh sách vi phạm theo examId và studentId.
                 * Input:
                 * Gọi violationLogService.getViolationsByExamAndStudent(examId=1403, studentId=1410).
                 * DB:
                 * Seed 2 violation_logs cho cùng examId và studentId.
                 * Output:
                 * Danh sách trả về đúng 2 phần tử và các field violationId/violationType/message/
                 * timestamp/sessionId map đúng.
                 */
        @Test
        void case1_getViolations_foundData_shouldReturnMappedList() {
                int teacherId = 1401;
                int classId = 1402;
                int examId = 1403;
                int studentId = 1410;
                LocalDateTime t1 = LocalDateTime.of(2026, 5, 8, 10, 0);
                LocalDateTime t2 = LocalDateTime.of(2026, 5, 8, 10, 5);

                helper.seedCoreData(teacherId, studentId, classId);
                helper.seedExam(new ExamSeed(
                                examId, "Exam", "Math", 60, 10.0,
                                Timestamp.valueOf(t1.minusHours(1)), Timestamp.valueOf(t1.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(t1.minusDays(1)), Timestamp.valueOf(t1.minusDays(1)), classId,
                                teacherId));

                helper.seedViolationLog(new ViolationLogTestHelper.ViolationLogSeed(
                                1, examId, studentId, ViolationType.EYE_GAZE, "Eye gaze detected", "S-1",
                                Timestamp.valueOf(t1)));
                helper.seedViolationLog(new ViolationLogTestHelper.ViolationLogSeed(
                                2, examId, studentId, ViolationType.EYE_GAZE, "Face lost", "S-1",
                                Timestamp.valueOf(t2)));

                List<ViolationLogResponse> result = violationLogService.getViolationsByExamAndStudent(examId,
                                studentId);

                assertEquals(2, result.size());
                assertEquals(1, result.get(0).getViolationId());
                assertEquals(ViolationType.EYE_GAZE, result.get(0).getViolationType());
                assertEquals("Eye gaze detected", result.get(0).getMessage());
                assertEquals(t1, result.get(0).getTimestamp());
                assertEquals("S-1", result.get(0).getSessionId());

                assertEquals(2, result.get(1).getViolationId());
                assertEquals(ViolationType.EYE_GAZE, result.get(1).getViolationType());
                assertEquals("Face lost", result.get(1).getMessage());
                assertEquals(t2, result.get(1).getTimestamp());
                assertEquals("S-1", result.get(1).getSessionId());
        }

        /*
         * Tên Test: Không có dữ liệu vi phạm
         * Mục tiêu: Kiểm tra khi student và exam không có violation log nào.
         * Input:
         * Gọi violationLogService.getViolationsByExamAndStudent(examId=1503, studentId=1510).
         * DB: Không seed violation_logs cho cặp examId và studentId này.
         * Output: Trả về danh sách rỗng [].
         */
        @Test
        void case2_getViolations_noData_shouldReturnEmptyList() {
                int teacherId = 1501;
                int classId = 1502;
                int examId = 1503;
                int studentId = 1510;
                LocalDateTime now = LocalDateTime.now();

                helper.seedCoreData(teacherId, studentId, classId);
                helper.seedExam(new ExamSeed(
                                examId, "Exam", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusDays(1)), classId,
                                teacherId));

                List<ViolationLogResponse> result = violationLogService.getViolationsByExamAndStudent(examId,
                                studentId);

                assertNotNull(result);
                assertTrue(result.isEmpty());
        }

        /*
         * Tên Test: examId null
         * Mục tiêu: Validate input khi examId không được truyền vào.
         * Input:
         * Gọi violationLogService.getViolationsByExamAndStudent(examId=null, studentId=10).
         * DB: Không cần seed dữ liệu vì fail ở bước validate input.
         * Output: Throw RuntimeException với message "examId is required".
         */
        @Test
        void case3_getViolations_examIdNull_shouldThrowException() {
                RuntimeException ex = assertThrows(RuntimeException.class,
                                () -> violationLogService.getViolationsByExamAndStudent(null, 10));
                assertEquals("examId is required", ex.getMessage());
        }

        /*
         * Tên Test: studentId null
         * Mục tiêu: Validate input khi studentId không được truyền vào.
         * Input:
         * Gọi violationLogService.getViolationsByExamAndStudent(examId=1, studentId=null).
         * DB: Không cần seed dữ liệu vì fail ở bước validate input.
         * Output: Throw RuntimeException với message "studentId is required".
         */
        @Test
        void case4_getViolations_studentIdNull_shouldThrowException() {
                RuntimeException ex = assertThrows(RuntimeException.class,
                                () -> violationLogService.getViolationsByExamAndStudent(1, null));
                assertEquals("studentId is required", ex.getMessage());
        }
}
