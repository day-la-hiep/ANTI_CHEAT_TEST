package com.example.demo.examOnline.service.impl.violationLogServiceImlTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.examOnline.domain.enums.ViolationType;
import com.example.demo.examOnline.dto.response.TeacherExamResponse;
import com.example.demo.examOnline.repository.ExamRepository;
import com.example.demo.examOnline.repository.StudentClassRepository;
import com.example.demo.examOnline.repository.StudentExamRepository;
import com.example.demo.examOnline.repository.UserRepository;
import com.example.demo.examOnline.repository.ViolationLogRepository;
import com.example.demo.examOnline.service.impl.ViolationLogServiceImpl;
import com.example.demo.examOnline.service.impl.violationLogServiceImlTest.ViolationLogTestHelper.ClassSeed;
import com.example.demo.examOnline.service.impl.violationLogServiceImlTest.ViolationLogTestHelper.ExamSeed;
import com.example.demo.examOnline.service.impl.violationLogServiceImlTest.ViolationLogTestHelper.StudentExamSeed;
import com.example.demo.examOnline.service.impl.violationLogServiceImlTest.ViolationLogTestHelper.UserSeed;
import com.example.demo.examOnline.service.impl.violationLogServiceImlTest.ViolationLogTestHelper.ViolationLogSeed;
import com.example.demo.examOnline.testsupport.IntegrationDataJpaTest;

/**
 * Bộ test cho hàm getExamsByTeacher trong ViolationLogServiceImpl.
 *
 * Mục tiêu:
 * - Xác nhận hành vi trả danh sách bài thi theo giáo viên.
 * - Xác nhận số lượng student tham gia là distinct theo studentId.
 * - Xác nhận số lượng vi phạm được tổng hợp theo examId.
 *
 * Dữ liệu test dùng MySQL thật qua DataJpaTest và rollback sau mỗi test.
 */
@IntegrationDataJpaTest
@Transactional
@SuppressWarnings("null")
@Import(ViolationLogTestHelper.class)
class ViolationLogServiceImplGetExamsByTeacherTest {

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
        private LocalDateTime fixedTime;

        @Autowired
        private ViolationLogTestHelper helper;

        @BeforeEach
        void setUp() {
                violationLogService = new ViolationLogServiceImpl(
                                violationLogRepository,
                                examRepository,
                                userRepository,
                                studentExamRepository,
                                studentClassRepository);
                fixedTime = LocalDateTime.of(2025, 1, 1, 8, 0);
        }

        /*
         * ID: TC_LBT_79
         * Tên test: Case 1 - teacherId null
         * Mục tiêu: Kiểm tra xử lý input teacherId null.
         * Input: getExamsByTeacher(null).
         * DB seed: Không cần.
         * Output kỳ vọng: Throw IllegalArgumentException("teacherId is required").
         */
        @Test
        void case1_getExamsByTeacher_teacherIdNull_shouldThrowException() {
                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> violationLogService.getExamsByTeacher(null));
                assertEquals("teacherId is required", ex.getMessage());
        }

        /*
         * ID: TC_LBT_80
         * Tên test: Case 2 - Giáo viên tồn tại nhưng chưa có bài thi
         * Mục tiêu: Trả về danh sách rỗng khi teacher chưa tạo exam nào.
         * Input: teacherId=1001
         * DB:
         * Giáo viên với userId=1001 tồn tại, không có exam nào liên quan
         * 
         * Output kỳ vọng: Danh sách kết quả rỗng.
         */
        @Test
        void case2_getExamsByTeacher_noExams_shouldReturnEmptyList() {
                int teacherId = 1001;
                helper.seedUser(new UserSeed(
                                teacherId,
                                "teacher-a@test.com",
                                "hash",
                                "Teacher A",
                                "0900000001",
                                null,
                                "T-1001",
                                "TEACHER",
                                true,
                                Timestamp.valueOf(fixedTime.minusDays(1)),
                                Timestamp.valueOf(fixedTime)));

                List<TeacherExamResponse> result = violationLogService.getExamsByTeacher(teacherId);

                assertTrue(result.isEmpty());
        }

        /*
         * ID: TC_LBT_81
         * Tên test: Case 3 - Giáo viên không tồn tại
         * Mục tiêu: Kiểm tra teacherId không tồn tại thì trả về rỗng.
         * Input: teacherId=1999
         * DB: Không có user nào với userId=1999 trong bảng users.
         * DB seed: Không seed user có id=1999.
         * Output kỳ vọng: Danh sách kết quả rỗng.
         */
        @Test
        void case3_getExamsByTeacher_teacherNotFound_shouldReturnEmptyList() {
                int teacherIdNotExists = 1999;

                List<TeacherExamResponse> result = violationLogService.getExamsByTeacher(teacherIdNotExists);

                assertTrue(result.isEmpty());
        }

        /*
         * ID: TC_LBT_82
         * Tên test: Case 4 - Một bài thi, nhiều học sinh, nhiều vi phạm
         * Mục tiêu:
         * - studentCount phải là số lượng học sinh distinct trong student_exams.
         * - violationCount phải là tổng số bản ghi violation_logs theo exam.
         * Input: getExamsByTeacher(teacherId=1101).
         * DB seed:
         * - users: teacherId=1101, studentAId=1120, studentBId=1121.
         * - classes: classId=1110 thuộc teacherId=1101.
         * - exams: examId=1100 thuộc classId=1110.
         * - student_exams: 2 bản ghi cho studentAId và studentBId.
         * - violation_logs: 3 bản ghi cho examId=1100.
         * Output kỳ vọng:
         * TeacherExamResponse(examId=1100, studentCount=2, violationCount=3, ...)
         */
        @Test
        void case4_getExamsByTeacher_oneExam_studentsWithDifferentAttempts_shouldCountDistinctStudents() {
                int teacherId = 1101;
                int classId = 1110;
                int examId = 1100;
                int studentAId = 1120;
                int studentBId = 1121;

                helper.seedUser(new UserSeed(
                                teacherId, "teacher-1101@test.com", "hash", "Teacher A", "0900001101", null,
                                "T-1101", "TEACHER", true,
                                Timestamp.valueOf(fixedTime.minusDays(2)), Timestamp.valueOf(fixedTime.minusDays(1))));
                helper.seedUser(new UserSeed(
                                studentAId, "student-a@test.com", "hash", "Student A", "0910001120", null,
                                "S-1120", "STUDENT", true,
                                Timestamp.valueOf(fixedTime.minusDays(2)), Timestamp.valueOf(fixedTime.minusDays(1))));
                helper.seedUser(new UserSeed(
                                studentBId, "student-b@test.com", "hash", "Student B", "0910001121", null,
                                "S-1121", "STUDENT", true,
                                Timestamp.valueOf(fixedTime.minusDays(2)), Timestamp.valueOf(fixedTime.minusDays(1))));

                helper.seedClass(new ClassSeed(
                                classId, "Class A", "CLASS-A", "Class A", teacherId,
                                true, Timestamp.valueOf(fixedTime.minusDays(2)),
                                Timestamp.valueOf(fixedTime.minusDays(1))));

                helper.seedExam(new ExamSeed(
                                examId, "Midterm", "Math", 60, 10.0,
                                Timestamp.valueOf(fixedTime.minusHours(1)), Timestamp.valueOf(fixedTime.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(fixedTime), Timestamp.valueOf(fixedTime), classId, teacherId));

                helper.seedStudentExam(new StudentExamSeed(
                                studentAId, examId, null,
                                Timestamp.valueOf(fixedTime.minusMinutes(30)),
                                Timestamp.valueOf(fixedTime.plusMinutes(30))));
                helper.seedStudentExam(new StudentExamSeed(
                                studentBId, examId, null,
                                Timestamp.valueOf(fixedTime.minusMinutes(20)),
                                Timestamp.valueOf(fixedTime.plusMinutes(40))));

                helper.seedViolationLog(new ViolationLogSeed(
                                5101, examId, studentAId, ViolationType.EYE_GAZE, "Violation 1", "S-1",
                                Timestamp.valueOf(fixedTime.plusMinutes(1))));
                helper.seedViolationLog(new ViolationLogSeed(
                                5102, examId, studentBId, ViolationType.EYE_GAZE, "Violation 2", "S-1",
                                Timestamp.valueOf(fixedTime.plusMinutes(2))));
                helper.seedViolationLog(new ViolationLogSeed(
                                5103, examId, studentBId, ViolationType.EYE_GAZE, "Violation 3", "S-1",
                                Timestamp.valueOf(fixedTime.plusMinutes(3))));

                List<TeacherExamResponse> result = violationLogService.getExamsByTeacher(teacherId);

                assertThat(result).hasSize(1);
                TeacherExamResponse response = result.get(0);

                TeacherExamResponse expected = TeacherExamResponse.builder()
                                .examId(examId)
                                .examName("Midterm")
                                .subjectName("Math")
                                .className("Class A")
                                .createdAt(fixedTime)
                                .studentCount(2L)
                                .violationCount(3L)
                                .build();

                assertThat(response).usingRecursiveComparison().isEqualTo(expected);
        }

        /*
         * ID: TC_LBT_83
         * Tên test: Case 5 - Nhiều bài thi của cùng giáo viên
         * Mục tiêu: Trả về đầy đủ danh sách exam theo teacherId.
         * Input: getExamsByTeacher(teacherId=1201).
         * DB seed:
         * - users: teacherId=1201.
         * - classes: classAId=1210, classBId=1211 thuộc teacherId=1201.
         * - exams: 1200, 1201, 1202 thuộc hai lớp trên.
         * Output kỳ vọng:
         * [TeacherExamResponse(examId=1200,...), TeacherExamResponse(examId=1201,...),
         * TeacherExamResponse(examId=1202,...)]
         */
        @Test
        void case5_getExamsByTeacher_multipleExams_shouldReturnAllExams() {
                int teacherId = 1201;
                int classAId = 1210;
                int classBId = 1211;

                helper.seedUser(new UserSeed(
                                teacherId, "teacher-1201@test.com", "hash", "Teacher B", "0900001201", null,
                                "T-1201", "TEACHER", true,
                                Timestamp.valueOf(fixedTime.minusDays(2)), Timestamp.valueOf(fixedTime.minusDays(1))));

                helper.seedClass(new ClassSeed(
                                classAId, "Class A", "CLASS-120A", "Class A", teacherId,
                                true, Timestamp.valueOf(fixedTime.minusDays(2)),
                                Timestamp.valueOf(fixedTime.minusDays(1))));
                helper.seedClass(new ClassSeed(
                                classBId, "Class B", "CLASS-120B", "Class B", teacherId,
                                true, Timestamp.valueOf(fixedTime.minusDays(2)),
                                Timestamp.valueOf(fixedTime.minusDays(1))));

                helper.seedExam(new ExamSeed(
                                1200, "Midterm", "Math", 60, 10.0,
                                Timestamp.valueOf(fixedTime.minusHours(1)), Timestamp.valueOf(fixedTime.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(fixedTime), Timestamp.valueOf(fixedTime), classAId, teacherId));
                helper.seedExam(new ExamSeed(
                                1201, "Final", "Physics", 60, 10.0,
                                Timestamp.valueOf(fixedTime.minusHours(1)), Timestamp.valueOf(fixedTime.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(fixedTime.plusMinutes(1)),
                                Timestamp.valueOf(fixedTime.plusMinutes(1)), classBId,
                                teacherId));
                helper.seedExam(new ExamSeed(
                                1202, "Quiz", "Math", 60, 10.0,
                                Timestamp.valueOf(fixedTime.minusHours(1)), Timestamp.valueOf(fixedTime.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(fixedTime.plusMinutes(2)),
                                Timestamp.valueOf(fixedTime.plusMinutes(2)), classBId,
                                teacherId));

                List<TeacherExamResponse> result = violationLogService.getExamsByTeacher(teacherId);
                List<TeacherExamResponse> sorted = result.stream()
                                .sorted(Comparator.comparing(TeacherExamResponse::getExamId))
                                .toList();

                assertThat(sorted).hasSize(3);
                assertThat(sorted).extracting(TeacherExamResponse::getExamId)
                                .containsExactly(1200, 1201, 1202);
                assertThat(sorted).extracting(TeacherExamResponse::getClassName)
                                .containsExactly("Class A", "Class B", "Class B");
        }
}
