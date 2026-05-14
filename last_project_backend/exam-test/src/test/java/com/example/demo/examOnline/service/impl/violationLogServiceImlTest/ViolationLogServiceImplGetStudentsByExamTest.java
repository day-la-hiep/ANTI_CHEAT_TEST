package com.example.demo.examOnline.service.impl.violationLogServiceImlTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.examOnline.domain.enums.ViolationType;
import com.example.demo.examOnline.dto.response.ExamStudentResponse;
import com.example.demo.examOnline.repository.ExamRepository;
import com.example.demo.examOnline.repository.StudentClassRepository;
import com.example.demo.examOnline.repository.StudentExamRepository;
import com.example.demo.examOnline.repository.UserRepository;
import com.example.demo.examOnline.repository.ViolationLogRepository;
import com.example.demo.examOnline.service.impl.ViolationLogServiceImpl;
import com.example.demo.examOnline.service.impl.violationLogServiceImlTest.ViolationLogTestHelper.ClassSeed;
import com.example.demo.examOnline.service.impl.violationLogServiceImlTest.ViolationLogTestHelper.ExamSeed;
import com.example.demo.examOnline.service.impl.violationLogServiceImlTest.ViolationLogTestHelper.UserSeed;
import com.example.demo.examOnline.testsupport.IntegrationDataJpaTest;

/**
 * Bộ Unit Test rà soát logic lấy danh sách sinh viên theo bài thi (Get Students
 * By Exam).
 * Dữ liệu thành công được seed trực tiếp vào MySQL thật qua JDBC/JPA, sau đó
 * rollback tự động sau mỗi test.
 */

@IntegrationDataJpaTest
@Transactional
@Import(ViolationLogTestHelper.class)
@SuppressWarnings("null")
class ViolationLogServiceImplGetStudentsByExamTest {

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

        private ViolationLogServiceImpl violationLogService;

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
        }

        /**
         * ID: TC_LBT_75
         */
        @Test
        void case1_getStudentsByExam_examIdNull_shouldThrowException() {
                RuntimeException ex = assertThrows(RuntimeException.class,
                                () -> violationLogService.getStudentsByExam(null));
                assertEquals("examId is required", ex.getMessage());
        }

        /**
         * ID: TC_LBT_76
         */
        @Test
        void case2_getStudentsByExam_examNotFound_shouldThrowException() {
                RuntimeException ex = assertThrows(RuntimeException.class,
                                () -> violationLogService.getStudentsByExam(999));
                assertEquals("Exam not found: 999", ex.getMessage());
        }

        /*
         * ID: TC_LBT_77
         * Tên Test: Lớp không có học sinh
         * Mục tiêu: Kiểm tra exam thuộc lớp chưa có bản ghi student_classes thì trả về
         * danh
         * sách rỗng.
         * Input: examId=1203
         * DB:
         * - users: teacherId=1201
         * - classes: classId=1202 (không có student nào trong lớp)
         * - exams: examId=1203 thuộc classId=1202
         * Output:
         * - getStudentsByExam(1203) trả về []
         */
        @Test
        void case3_getStudentsByExam_classHasNoStudents_shouldReturnEmptyList() {
                int teacherId = 1201;
                int classId = 1202;
                int examId = 1203;
                LocalDateTime now = LocalDateTime.of(2026, 5, 8, 9, 0);

                helper.seedUser(new UserSeed(
                                teacherId, "teacher-1201@test.com", "hash", "Teacher 1201", "0900001201", null,
                                "T-1201", "TEACHER", true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));

                helper.seedClass(new ClassSeed(
                                classId, "Class 1202", "CLASS-1202", "Class without students", teacherId,
                                true, Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));

                helper.seedExam(new ExamSeed(
                                examId, "Exam no students", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusDays(1)), classId,
                                teacherId));

                List<ExamStudentResponse> result = violationLogService.getStudentsByExam(examId);

                assertThat(result).isEmpty();
        }

        /*
         * ID: TC_LBT_78
         * Tên Test: Student trong lớp chưa tham gia bài thi
         * Mục tiêu: Kiểm tra map danh sách sinh viên theo examId và nhận diện đúng
         * student
         * chưa có session bài thi.
         * Input: examId=1303
         * DB:
         * - examId=1303 có 4 student exams:
         * -- studentId=1310, sessionId="S-1", hasTakenExam
         * -- studentId=1311, sessionId="S-2", hasTakenExam
         * -- studentId=1312, sessionId="S-3", hasTakenExam
         * -- studentId=1313, sessionId=null, hasTakenExam=false (chưa tham gia thi)
         * - Violation logs:
         * -- studentId=1311 có 1 violation log liên quan đến examId=1303
         * -- studentId=1312 có 2 violation logs liên quan đến examId=1303
         * Output:
         * [ExamStudentResponse(studentId=1310, hasViolations=false, violationCount=0,
         * hasTakenExam=true, videoUrl=null),
         * ExamStudentResponse(studentId=1311, hasViolations=true, violationCount=1,
         * hasTakenExam=true, videoUrl=null),
         * ExamStudentResponse(studentId=1312, hasViolations=true, violationCount=2,
         * hasTakenExam=true, videoUrl="https://cdn/video.mp4"),
         * ExamStudentResponse(studentId=1313, hasViolations=false, violationCount=0,
         * hasTakenExam=false, videoUrl=null)]
         */
        @Test
        void case4_getStudentsByExam_videoUrlScenarios_shouldMapVideoUrlCorrectly_withDeepAssert() {
                int teacherId = 1301;
                int classId = 1302;
                int examId = 1303;
                int studentAId = 1310;
                int studentBId = 1311;
                int studentCId = 1312;
                int studentDId = 1313;
                LocalDateTime now = LocalDateTime.of(2026, 5, 8, 10, 0);

                helper.seedUser(new UserSeed(
                                teacherId, "teacher-1301@test.com", "hash", "Teacher A", "0900001301", null,
                                "T-1301", "TEACHER", true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));

                helper.seedUser(new UserSeed(
                                studentAId, "a@test.com", "hash", "Student A", "0910001310", null,
                                "S-1310", "STUDENT", true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
                helper.seedUser(new UserSeed(
                                studentBId, "b@test.com", "hash", "Student B", "0910001311", null,
                                "S-1311", "STUDENT", true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
                helper.seedUser(new UserSeed(
                                studentCId, "c@test.com", "hash", "Student C", "0910001312", null,
                                "S-1312", "STUDENT", true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
                helper.seedUser(new UserSeed(
                                studentDId, "d@test.com", "hash", "Student D", "0910001313", null,
                                "S-1313", "STUDENT", true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));

                helper.seedClass(new ClassSeed(
                                classId, "Class A", "CLASS-1302", "Class A", teacherId,
                                true, Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));

                helper.seedStudentClass(studentAId, classId, Timestamp.valueOf(now.minusDays(1)));
                helper.seedStudentClass(studentBId, classId, Timestamp.valueOf(now.minusDays(1)));
                helper.seedStudentClass(studentCId, classId, Timestamp.valueOf(now.minusDays(1)));
                helper.seedStudentClass(studentDId, classId, Timestamp.valueOf(now.minusDays(1)));

                helper.seedExam(new ExamSeed(
                                examId, "Exam 1", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusDays(1)), classId,
                                teacherId));

                helper.seedStudentExam(new ViolationLogTestHelper.StudentExamSeed(
                                studentAId, examId, null,
                                Timestamp.valueOf(now.minusMinutes(20)), Timestamp.valueOf(now.plusMinutes(20))));
                helper.seedStudentExam(new ViolationLogTestHelper.StudentExamSeed(
                                studentBId, examId, "",
                                Timestamp.valueOf(now.minusMinutes(18)), Timestamp.valueOf(now.plusMinutes(22))));
                helper.seedStudentExam(new ViolationLogTestHelper.StudentExamSeed(
                                studentCId, examId, "https://cdn/video.mp4",
                                Timestamp.valueOf(now.minusMinutes(15)), Timestamp.valueOf(now.plusMinutes(25))));
                // Student D is in the class but has not taken the exam yet.

                helper.seedViolationLog(new ViolationLogTestHelper.ViolationLogSeed(
                                5301, examId, studentBId, ViolationType.EYE_GAZE, "Violation B", "S-1",
                                Timestamp.valueOf(now.plusMinutes(1))));
                helper.seedViolationLog(new ViolationLogTestHelper.ViolationLogSeed(
                                5302, examId, studentCId, ViolationType.EYE_GAZE, "Violation C1", "S-1",
                                Timestamp.valueOf(now.plusMinutes(2))));
                helper.seedViolationLog(new ViolationLogTestHelper.ViolationLogSeed(
                                5303, examId, studentCId, ViolationType.EYE_GAZE, "Violation C2", "S-1",
                                Timestamp.valueOf(now.plusMinutes(3))));

                List<ExamStudentResponse> result = violationLogService.getStudentsByExam(examId)
                                .stream()
                                .sorted(Comparator.comparing(ExamStudentResponse::getStudentId))
                                .toList();

                List<ExamStudentResponse> expected = List.of(
                                ExamStudentResponse.builder()
                                                .studentId(studentAId)
                                                .studentName("Student A")
                                                .studentEmail("a@test.com")
                                                .hasViolations(false)
                                                .violationCount(0L)
                                                .hasTakenExam(true)
                                                .videoUrl(null)
                                                .build(),
                                ExamStudentResponse.builder()
                                                .studentId(studentBId)
                                                .studentName("Student B")
                                                .studentEmail("b@test.com")
                                                .hasViolations(true)
                                                .violationCount(1L)
                                                .hasTakenExam(true)
                                                .videoUrl(null)
                                                .build(),
                                ExamStudentResponse.builder()
                                                .studentId(studentCId)
                                                .studentName("Student C")
                                                .studentEmail("c@test.com")
                                                .hasViolations(true)
                                                .violationCount(2L)
                                                .hasTakenExam(true)
                                                .videoUrl("https://cdn/video.mp4")
                                                .build(),
                                ExamStudentResponse.builder()
                                                .studentId(studentDId)
                                                .studentName("Student D")
                                                .studentEmail("d@test.com")
                                                .hasViolations(false)
                                                .violationCount(0L)
                                                .hasTakenExam(false)
                                                .videoUrl(null)
                                                .build());

                assertThat(result).usingRecursiveComparison().isEqualTo(expected);
        }
}
