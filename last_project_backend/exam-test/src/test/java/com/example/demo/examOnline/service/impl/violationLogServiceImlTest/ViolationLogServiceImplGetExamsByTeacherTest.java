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
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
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

    @Test
    void case1_getExamsByTeacher_teacherIdNull_shouldThrowException() {
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> violationLogService.getExamsByTeacher(null));
        assertEquals("teacherId is required", ex.getMessage());
    }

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

    @Test
    void case3_getExamsByTeacher_oneExam_studentsWithDifferentAttempts_shouldCountDistinctStudents() {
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
                true, Timestamp.valueOf(fixedTime.minusDays(2)), Timestamp.valueOf(fixedTime.minusDays(1))));

        helper.seedExam(new ExamSeed(
                examId, "Midterm", "Math", 60, 10.0,
                Timestamp.valueOf(fixedTime.minusHours(1)), Timestamp.valueOf(fixedTime.plusDays(1)),
                false, false, 1, "PUBLISHED",
                Timestamp.valueOf(fixedTime), Timestamp.valueOf(fixedTime), classId, teacherId));

        helper.seedStudentExam(new StudentExamSeed(
                studentAId, examId, null,
                Timestamp.valueOf(fixedTime.minusMinutes(30)), Timestamp.valueOf(fixedTime.plusMinutes(30))));
        helper.seedStudentExam(new StudentExamSeed(
                studentBId, examId, null,
                Timestamp.valueOf(fixedTime.minusMinutes(20)), Timestamp.valueOf(fixedTime.plusMinutes(40))));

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

    @Test
    void case4_getExamsByTeacher_multipleExams_shouldReturnAllExams() {
        int teacherId = 1201;
        int classAId = 1210;
        int classBId = 1211;

        helper.seedUser(new UserSeed(
                teacherId, "teacher-1201@test.com", "hash", "Teacher B", "0900001201", null,
                "T-1201", "TEACHER", true,
                Timestamp.valueOf(fixedTime.minusDays(2)), Timestamp.valueOf(fixedTime.minusDays(1))));

        helper.seedClass(new ClassSeed(
                classAId, "Class A", "CLASS-120A", "Class A", teacherId,
                true, Timestamp.valueOf(fixedTime.minusDays(2)), Timestamp.valueOf(fixedTime.minusDays(1))));
        helper.seedClass(new ClassSeed(
                classBId, "Class B", "CLASS-120B", "Class B", teacherId,
                true, Timestamp.valueOf(fixedTime.minusDays(2)), Timestamp.valueOf(fixedTime.minusDays(1))));

        helper.seedExam(new ExamSeed(
                1200, "Midterm", "Math", 60, 10.0,
                Timestamp.valueOf(fixedTime.minusHours(1)), Timestamp.valueOf(fixedTime.plusDays(1)),
                false, false, 1, "PUBLISHED",
                Timestamp.valueOf(fixedTime), Timestamp.valueOf(fixedTime), classAId, teacherId));
        helper.seedExam(new ExamSeed(
                1201, "Final", "Physics", 60, 10.0,
                Timestamp.valueOf(fixedTime.minusHours(1)), Timestamp.valueOf(fixedTime.plusDays(1)),
                false, false, 1, "PUBLISHED",
                Timestamp.valueOf(fixedTime.plusMinutes(1)), Timestamp.valueOf(fixedTime.plusMinutes(1)), classBId,
                teacherId));
        helper.seedExam(new ExamSeed(
                1202, "Quiz", "Math", 60, 10.0,
                Timestamp.valueOf(fixedTime.minusHours(1)), Timestamp.valueOf(fixedTime.plusDays(1)),
                false, false, 1, "PUBLISHED",
                Timestamp.valueOf(fixedTime.plusMinutes(2)), Timestamp.valueOf(fixedTime.plusMinutes(2)), classBId,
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
