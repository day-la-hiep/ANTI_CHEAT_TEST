package com.example.demo.examOnline.service.impl.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.domain.enums.QuestionType;
import com.example.demo.examOnline.dto.request.ExamFilterRequest;
import com.example.demo.examOnline.dto.response.ExamResponse;
import com.example.demo.examOnline.repository.AnswerRepository;
import com.example.demo.examOnline.repository.ClassRepository;
import com.example.demo.examOnline.repository.ExamQuestionRepository;
import com.example.demo.examOnline.repository.ExamRepository;
import com.example.demo.examOnline.repository.QuestionRepository;
import com.example.demo.examOnline.repository.StudentAnswerRepository;
import com.example.demo.examOnline.repository.StudentExamRepository;
import com.example.demo.examOnline.repository.UserRepository;
import com.example.demo.examOnline.service.ExamCacheService;
import com.example.demo.examOnline.service.NotificationService;
import com.example.demo.examOnline.service.impl.ExamServiceimpl;
import com.example.demo.examOnline.service.impl.examServiceImplTest.ExamServiceTestHelper.ExamSeed;

/**
 * Bộ Unit Test rà soát logic lấy danh sách các đề thi cần thực hiện (Get List
 * Exam Requirement).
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
@SuppressWarnings("unchecked")
@Import(ExamServiceTestHelper.class)
class ExamServiceimplGetListExamTest {

        @Autowired
        private ExamRepository examRepository;

        @Autowired
        private ExamServiceTestHelper helper;

        private final ClassRepository classRepository = mock(ClassRepository.class);
        private final UserRepository userRepository = mock(UserRepository.class);
        private final QuestionRepository questionRepository = mock(QuestionRepository.class);
        private final ExamQuestionRepository examQuestionRepository = mock(ExamQuestionRepository.class);
        private final ExamCacheService examCacheService = mock(ExamCacheService.class);
        private final StudentExamRepository studentExamRepository = mock(StudentExamRepository.class);
        private final StudentAnswerRepository studentAnswerRepository = mock(StudentAnswerRepository.class);
        private final AnswerRepository answerRepository = mock(AnswerRepository.class);
        private final NotificationService notificationService = mock(NotificationService.class);
        private final org.springframework.data.redis.core.RedisTemplate<String, Object> redisTemplateForgotPassword = mock(
                        org.springframework.data.redis.core.RedisTemplate.class);

        private ExamServiceimpl examService;

        @BeforeEach
        void setUp() {
                examService = new ExamServiceimpl(examRepository, classRepository, userRepository, questionRepository,
                                examQuestionRepository, examCacheService, studentExamRepository,
                                studentAnswerRepository,
                                answerRepository, notificationService, redisTemplateForgotPassword);
        }

        /*
         * Tên Test: Tìm kiếm chuẩn
         * Mục tiêu: Kiểm tra việc lấy đề thi trả về dữ liệu đúng với các trường được
         * map đầy đủ.
         * Input:
         * ExamFilterRequest(studentId=810101, classId=710101), Pageable(0, 10).
         * DB:
         * Question(id=910101, teacherId=810101, ...)
         * Answer(id=910201, questionId=910101, isCorrect=true, ...)
         * Answer(id=910202, questionId=910101, isCorrect=false, ...)
         * Exam(id=910101, examQuestions=[])
         * ExamQuestion(examId=910101, questionId=910101, ...)
         * 
         * Output: 
         * ExamResponse(examId=910101, questionId=[910101], ...)
         */
        @Test
        void case1_successSearch_shouldReturnPage() {
                int studentId = 610101;
                int classId = 710101;
                int teacherId = 810101;
                int examId = 910101;
                ExamFilterRequest request = new ExamFilterRequest(studentId, classId);
                Pageable pageable = PageRequest.of(0, 10);
                helper.seedCoreData(teacherId, studentId, classId);
                helper.seedExam(new ExamServiceTestHelper.ExamSeed(examId, "Final", "Math", 60, 10.0,
                                java.sql.Timestamp.valueOf(LocalDateTime.now().minusHours(1)),
                                java.sql.Timestamp.valueOf(LocalDateTime.now().plusDays(1)), false, false, 1,
                                "PUBLISHED",
                                java.sql.Timestamp.valueOf(LocalDateTime.now().minusDays(1)),
                                java.sql.Timestamp.valueOf(LocalDateTime.now().minusHours(2)), classId, teacherId));
                helper.seedQuestionWithAnswers(examId, examId * 10 + 1, "1 + 1 = ?", QuestionType.MULTIPLE_CHOICE,
                                DifficultyLevel.EASY, teacherId, List.of("1", "2"), List.of(false, true));

                Page<ExamResponse> actual = examService.getListExam(request, pageable);

                assertEquals(1, actual.getTotalElements());
                assertEquals(1, actual.getContent().size());

                ExamResponse response = actual.getContent().get(0);
                
                assertNotNull(response);
                assertEquals(examId, response.getExamId());
                assertEquals("Final", response.getExamName());
                assertEquals("Math", response.getSubjectName());
                assertEquals(60, response.getDurationMinutes());
                assertEquals("Class " + classId, response.getClassName());
                assertEquals("Teacher " + teacherId, response.getTeacherName());
                assertNotNull(response.getStartTime());
                assertEquals(pageable, actual.getPageable());
                // questionId is not fetched by getListExams query, so it should be null
                assertNull(response.getQuestionId());


        }

        /**
         * Tên Test: Tìm exam theo studentId + classId với exam ngoài class
         * Mục tiêu: Kiểm tra việc tìm kiếm exam khi có đủ thông tin studentId và classId,
         * đồng thời verify rằng exam ngoài class của student sẽ KHÔNG được trả về.
         * Input: ExamFilterRequest(studentId=610102, classId=710102), Pageable(0, 10).
         * DB: 
         * Student 610102 thuộc Class 710102
         * Exam(id=910201, classId=710102, ...) - inside student's class
         * Exam(id=910202, classId=710199, ...) - outside student's class
         * Output: 
         * ExamResponse(examId=910201, classId=710102, ...) - only exam inside student's class is returned
         */
        @Test
        void case2_findExamByStudentIdWithFullCombo_shouldReturnExam() {
                int studentId = 610102;
                int classId = 710102;
                int teacherId = 810102;
                int examId = 910201;
                int otherClassId = 710199;
                int otherTeacherId = 810199;
                LocalDateTime now = LocalDateTime.now();
                
                ExamFilterRequest request = new ExamFilterRequest(studentId, classId);
                Pageable pageable = PageRequest.of(0, 10);
                
                helper.seedCoreData(teacherId, studentId, classId);
                
                // Exam inside student's class
                helper.seedExam(new ExamSeed(examId, "Math Final", "Math", 60, 10.0,
                                java.sql.Timestamp.valueOf(now.minusHours(1)),
                                java.sql.Timestamp.valueOf(now.plusDays(1)), false, false, 1,
                                "PUBLISHED",
                                java.sql.Timestamp.valueOf(now.minusDays(1)),
                                java.sql.Timestamp.valueOf(now.minusHours(2)), classId, teacherId));
                
                // Exam outside student's class (should NOT be returned)
                helper.seedUser(new ExamServiceTestHelper.UserSeed(
                                otherTeacherId, "teacher-810199@example.com", "hash", "Teacher 810199",
                                "090000810199", null, "T-810199", "TEACHER", true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
                helper.seedClass(new ExamServiceTestHelper.ClassSeed(
                                otherClassId, "Class " + otherClassId, "CLASS-" + otherClassId,
                                "Other class", otherTeacherId, true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
                helper.seedExam(new ExamSeed(910202, "Physics Final", "Physics", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), otherClassId, otherTeacherId));

                Page<ExamResponse> actual = examService.getListExam(request, pageable);

                // Should return only 1 exam (the one in student's class)
                assertEquals(1, actual.getTotalElements());
                assertEquals(1, actual.getContent().size());
                ExamResponse response = actual.getContent().get(0);
                assertEquals(examId, response.getExamId());
                assertEquals("Math Final", response.getExamName());
                assertEquals("Math", response.getSubjectName());
        }

        /**
         * Tên Test: Danh sách rỗng
         * Mục tiêu: Xử lý khi không có bài thi nào được tìm thấy.
         * Input: ExamFilterRequest(studentId=900301, classId=700301), Pageable(0, 10)
         * DB: không có bài thi với studentId=900301 và classId=700301.
         * Output: [] (danh sách rỗng)
         */
        @Test
        void case3_emptyList_shouldReturnEmptyPage() {
                ExamFilterRequest request = new ExamFilterRequest(900301, 700301);
                Pageable pageable = PageRequest.of(0, 10);

                Page<ExamResponse> actual = examService.getListExam(request, pageable);

                assertEquals(0, actual.getTotalElements());
                assertEquals(0, actual.getContent().size());
        }

        /*
         * Tên Test: studentId null, classId có giá trị
         * Mục tiêu: Khi studentId null thì lấy toàn bộ exam theo classId.
         * Input:
         * ExamFilterRequest(studentId=null, classId=720401), Pageable(0, 10).
         * DB:
         * Exam(id=920401, classId=720401, ...)
         * Exam(id=920402, classId=720401, ...)
         * Exam(id=920499, classId=720499, ...)
         * Output:
         * [ExamResponse(examId=920401, classId=720401, ...), ExamResponse(examId=920402, classId=720401, ...)]
         */
        @Test
        void case4_studentIdNull_classIdNotNull_shouldReturnAllByClassId() {
                int classId = 720401;
                int teacherId = 820401;
                int studentId = 620401;
                int otherClassId = 720499;
                int otherTeacherId = 820499;
                LocalDateTime now = LocalDateTime.now();

                helper.seedCoreData(teacherId, studentId, classId);
                helper.seedUser(new ExamServiceTestHelper.UserSeed(
                                otherTeacherId, "teacher-other-820499@example.com", "hash", "Teacher 820499",
                                "090000820499", null, "T-820499", "TEACHER", true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
                helper.seedClass(new ExamServiceTestHelper.ClassSeed(
                                otherClassId, "Class " + otherClassId, "CLASS-" + otherClassId,
                                "Other class", otherTeacherId, true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));

                helper.seedExam(new ExamSeed(920401, "Exam A", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(2)), Timestamp.valueOf(now.plusHours(5)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), classId, teacherId));
                helper.seedExam(new ExamSeed(920402, "Exam B", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(3)), Timestamp.valueOf(now.plusHours(6)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), classId, teacherId));
                helper.seedExam(new ExamSeed(920499, "Exam Other", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusHours(5)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), otherClassId, otherTeacherId));

                Page<ExamResponse> actual = examService.getListExam(new ExamFilterRequest(null, classId),
                                PageRequest.of(0, 10));

                assertEquals(2, actual.getTotalElements());
                assertEquals(List.of(920401, 920402), actual.getContent().stream()
                                .map(ExamResponse::getExamId)
                                .sorted()
                                .toList());
        }

        /*
         * Tên Test: classId null, studentId có giá trị
         * Mục tiêu: Khi classId null thì lấy exam theo toàn bộ class mà student thuộc về.
         * Input:
         * studentId=620501, classId=null, page=0, size=10.
         * DB:
         * Student[id=620501], Class(id=720501) và Class(id=720502).
         * StudentClass(studentId=620501, classId=720501) -> student thuộc class 720501
         * StudentClass(studentId=620501, classId=720502) -> student thuộc class 720502
         * Exam[id=920501, classId=720501, teacherId=820501, ...]
         * Exam[id=920502, classId=720502, teacherId=820502, ...]
         * Output:
         * [ExamResponse(examId=920501, classId=720501, ...), ExamResponse(examId=920502, classId=720502, ...)]
         */
        @Test
        void case5_studentIdNotNull_classIdNull_shouldReturnByStudentClassesOnly() {
                int studentId = 620501;
                int teacherA = 820501;
                int teacherB = 820502;
                int teacherOther = 820599;
                int classA = 720501;
                int classB = 720502;
                int classOther = 720599;
                LocalDateTime now = LocalDateTime.now();

                helper.seedUser(new ExamServiceTestHelper.UserSeed(
                                studentId, "student-620501@example.com", "hash", "Student 620501",
                                "091000620501", null, "S-620501", "STUDENT", true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
                helper.seedUser(new ExamServiceTestHelper.UserSeed(
                                teacherA, "teacher-820501@example.com", "hash", "Teacher 820501",
                                "090000820501", null, "T-820501", "TEACHER", true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
                helper.seedUser(new ExamServiceTestHelper.UserSeed(
                                teacherB, "teacher-820502@example.com", "hash", "Teacher 820502",
                                "090000820502", null, "T-820502", "TEACHER", true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
                helper.seedUser(new ExamServiceTestHelper.UserSeed(
                                teacherOther, "teacher-820599@example.com", "hash", "Teacher 820599",
                                "090000820599", null, "T-820599", "TEACHER", true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));

                helper.seedClass(new ExamServiceTestHelper.ClassSeed(
                                classA, "Class " + classA, "CLASS-" + classA, "Class A", teacherA, true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
                helper.seedClass(new ExamServiceTestHelper.ClassSeed(
                                classB, "Class " + classB, "CLASS-" + classB, "Class B", teacherB, true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
                helper.seedClass(new ExamServiceTestHelper.ClassSeed(
                                classOther, "Class " + classOther, "CLASS-" + classOther, "Class Other",
                                teacherOther, true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));

                helper.seedStudentClass(studentId, classA,
                                Timestamp.valueOf(now.minusDays(1)));
                helper.seedStudentClass(studentId, classB,
                                Timestamp.valueOf(now.minusDays(1)));

                helper.seedExam(new ExamSeed(920501, "Exam A", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(2)), Timestamp.valueOf(now.plusHours(3)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), classA, teacherA));
                helper.seedExam(new ExamSeed(920502, "Exam B", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(2)), Timestamp.valueOf(now.plusHours(4)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), classB, teacherB));
                helper.seedExam(new ExamSeed(920599, "Exam Other", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(2)), Timestamp.valueOf(now.plusHours(5)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), classOther, teacherOther));

                Page<ExamResponse> actual = examService.getListExam(new ExamFilterRequest(studentId, null),
                                PageRequest.of(0, 10));

                assertEquals(2, actual.getTotalElements());
                assertEquals(List.of(920501, 920502), actual.getContent().stream()
                                .map(ExamResponse::getExamId)
                                .sorted()
                                .toList());
        }


        /*
         * Tên Test: Lấy toàn bộ exam với các trạng thái làm bài
         * Mục tiêu: Lấy toàn bộ exam bất kể studentExam status (SUBMITTED, GRADED, IN_PROGRESS, hoặc không có attempt).
         * Input:
         * studentId=620701, classId=720701, page=0, size=10.
         * DB:
         * Exam(id=920711, classId=720701, teacherId=820701, ...)
         * Exam(id=920712, classId=720701, teacherId=820701, ...)
         * Exam(id=920713, classId=720701, teacherId=820701, ...)
         * Exam(id=920714, classId=720701, teacherId=820701, ...)
         * StudentExam(studentId=620701, examId=920711, status=SUBMITTED, ...)
         * StudentExam(studentId=620701, examId=920713, status=IN_PROGRESS, ...)
         * 
         * Output:
         * [ExamResponse(examId=920711, ...), ExamResponse(examId=920712, ...), ExamResponse(examId=920713, ...), ExamResponse(examId=920714, ...)]
         */
        @Test
        void case6_getAllExamsWithVariousStatuses_shouldReturnAll() {
                int studentId = 620701;
                int classId = 720701;
                int teacherId = 820701;
                LocalDateTime now = LocalDateTime.now();

                helper.seedCoreData(teacherId, studentId, classId);

                helper.seedExam(new ExamSeed(920711, "EX-SUBMITTED", "Math", 60,
                                10.0,
                                Timestamp.valueOf(now.minusHours(2)), Timestamp.valueOf(now.plusHours(3)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), classId, teacherId));
                helper.seedExam(new ExamSeed(920712, "EX-GRADED", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(2)), Timestamp.valueOf(now.plusHours(4)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), classId, teacherId));
                helper.seedExam(new ExamSeed(920713, "EX-INPROGRESS", "Math", 60,
                                10.0,
                                Timestamp.valueOf(now.minusHours(2)), Timestamp.valueOf(now.plusHours(5)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), classId, teacherId));
                helper.seedExam(new ExamSeed(920714, "EX-NO-ATTEMPT", "Math", 60,
                                10.0,
                                Timestamp.valueOf(now.minusHours(2)), Timestamp.valueOf(now.plusHours(6)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), classId, teacherId));

                helper.seedStudentExamAttempt(new ExamServiceTestHelper.StudentExamAttemptSeed(
                                studentId, 920711, 1,
                                Timestamp.valueOf(now.plusHours(1)), 7.5,
                                Timestamp.valueOf(now.minusHours(1)), "SUBMITTED",
                                Timestamp.valueOf(now), null));
                helper.seedStudentExamAttempt(new ExamServiceTestHelper.StudentExamAttemptSeed(
                                studentId, 920712, 1,
                                Timestamp.valueOf(now.plusHours(1)), 8.0,
                                Timestamp.valueOf(now.minusHours(1)), "GRADED",
                                Timestamp.valueOf(now), null));
                helper.seedStudentExamAttempt(new ExamServiceTestHelper.StudentExamAttemptSeed(
                                studentId, 920713, 1,
                                Timestamp.valueOf(now.plusHours(1)), null,
                                Timestamp.valueOf(now.minusHours(1)), "IN_PROGRESS",
                                null, null));

                Page<ExamResponse> actual = examService.getListExam(new ExamFilterRequest(studentId, classId),
                                PageRequest.of(0, 10));

                // Expect all 4 exams regardless of status
                assertEquals(4, actual.getTotalElements());
                assertEquals(List.of(920711, 920712, 920713, 920714), actual.getContent().stream()
                                .map(ExamResponse::getExamId)
                                .sorted()
                                .toList());
        }

        /*
         * Tên Test: studentId và classId đều null
         * Mục tiêu: Trả về toàn bộ exam đang active, không phụ thuộc student/class filter.
         * Input:
         * ExamFilterRequest(studentId=null, classId=null), Pageable(0, 10).
         * DB:
         * Exam(id=920801, classId=720801, teacherId=820801, ... active)
         * Exam(id=920802, classId=720802, teacherId=820802, ... active)
         * 
         * Output:
         * [ExamResponse(examId=920801, classId=720801, teacherId=820801, ...), ExamResponse(examId=920802, classId=720802, teacherId=820802, ...)]
         * 
         */
        @Test
        void case7_studentIdNull_classIdNull_shouldReturnAllActiveExams() {
                int teacherA = 820801;
                int teacherB = 820802;
                int classA = 720801;
                int classB = 720802;
                int anyStudent = 620801;
                LocalDateTime now = LocalDateTime.now();

                helper.seedCoreData(teacherA, anyStudent, classA);
                helper.seedUser(new ExamServiceTestHelper.UserSeed(
                                teacherB, "teacher-820802@example.com", "hash", "Teacher 820802",
                                "090000820802", null, "T-820802", "TEACHER", true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
                helper.seedClass(new ExamServiceTestHelper.ClassSeed(
                                classB, "Class " + classB, "CLASS-" + classB, "Class B", teacherB, true,
                                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));

                helper.seedExam(new ExamSeed(920801, "All A", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(2)), Timestamp.valueOf(now.plusHours(2)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), classA, teacherA));
                helper.seedExam(new ExamSeed(920802, "All B", "Physics", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(2)), Timestamp.valueOf(now.plusHours(3)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), classB, teacherB));

                Page<ExamResponse> actual = examService.getListExam(new ExamFilterRequest(null, null),
                                PageRequest.of(0, 10));

                assertEquals(List.of(920801, 920802), actual.getContent().stream()
                                .map(ExamResponse::getExamId)
                                .sorted()
                                .toList());
        }

        /**
         * Tên Test: Request null
         * Mục tiêu: Validation đối tượng request không được null.
         * Input: request=null, Pageable(0, 10).
         * DB: không cần seed exam nào vào MySQL trước test.
         * Output: IllegalArgumentException("request is required") 
         */
        @Test
        void case8_nullRequest_shouldThrowException() {
                Pageable pageable = PageRequest.of(0, 10);

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> examService.getListExam(null, pageable));

                assertTrue(ex.getMessage().contains("request is required"));
        }

        /**
         * Tên Test: Pageable null
         * Mục tiêu: Validation đối tượng phân trang không được null.
         * Input: ExamFilterRequest(studentId=1, classId=10), pageable=null.
         * DB: không cần seed exam nào vào MySQL trước test.
         * Output: IllegalArgumentException("pageable is required")
         */
        @Test
        void case9_nullPageable_shouldThrowException() {
                ExamFilterRequest request = new ExamFilterRequest(1, 10);

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> examService.getListExam(request, null));

                assertTrue(ex.getMessage().contains("pageable is required"));
        }

        /*
         * Tên Test: Sắp xếp theo startTime gần nhất đến xa nhất
         * Mục tiêu: Kiểm tra sort theo startTime DESC (gần nhất = mới nhất, xa nhất = lâu nhất).
         * Input:
         * studentId=620901, classId=720901, page=0, size=10.
         * DB:
         * Exam(id=920901, classId=720901, teacherId=820901, startTime=now-10h)
         * Exam(id=920902, classId=720901, teacherId=820901, startTime=now-5h)
         * Exam(id=920903, classId=720901, teacherId=820901, startTime=now-1h)
         * 
         * Output:
         * Output: [ExamResponse(examId=920903, startTime=now-1h), ExamResponse(examId=920902, startTime=now-5h), ExamResponse(examId=920901, startTime=now-10h)]
         */
        @Test
        void case10_sortByStartTimeDescFromNearestToFarthest_shouldReturnOrderedByStartTimeDesc() {
                int studentId = 620901;
                int classId = 720901;
                int teacherId = 820901;
                LocalDateTime now = LocalDateTime.now();

                helper.seedCoreData(teacherId, studentId, classId);

                // Exam 1: startTime = now - 10 hours (lâu nhất)
                helper.seedExam(new ExamSeed(920901, "E1-Old", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(10)), Timestamp.valueOf(now.plusHours(2)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), classId, teacherId));
                // Exam 2: startTime = now - 5 hours (giữa)
                helper.seedExam(new ExamSeed(920902, "E2-Mid", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(5)), Timestamp.valueOf(now.plusHours(2)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), classId, teacherId));
                // Exam 3: startTime = now - 1 hour (gần nhất)
                helper.seedExam(new ExamSeed(920903, "E3-Near", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusHours(2)), false,
                                false, 1, "PUBLISHED", Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)), classId, teacherId));

                Page<ExamResponse> actual = examService.getListExam(new ExamFilterRequest(studentId, classId),
                                PageRequest.of(0, 10));

                // When endTime is same, sort by startTime DESC (nearest first = most recent startTime)
                // Expected order: E3 (startTime now-1) → E2 (now-5) → E1 (now-10)
                assertEquals(3, actual.getTotalElements());
                assertEquals(List.of(920903, 920902, 920901), actual.getContent().stream()
                                .map(ExamResponse::getExamId)
                                .toList());
        }

}
