package com.example.demo.examOnline.service.impl.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.redis.core.RedisTemplate;

import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.domain.enums.QuestionType;
import com.example.demo.examOnline.dto.request.SubmitExamRequest;
import com.example.demo.examOnline.dto.response.GradeExamResponse;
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
import com.example.demo.examOnline.configuration.RedisConfig;

/**
 * Bộ Unit Test rà soát logic chấm điểm bài thi (Grading Logic).
 * Sử dụng database thật qua JDBC và helper để seed dữ liệu.
 */
@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/online_exam_platform?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true",
        "spring.datasource.username=root",
        "spring.datasource.password=dnp220598",
        "spring.jpa.hibernate.ddl-auto=update",
        "spring.data.redis.host=localhost",
        "spring.data.redis.port=6379"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({RedisConfig.class, ExamServiceTestHelper.class})
@Transactional
public class ExamServiceimplGradeTest {

        @Autowired
        private ExamRepository examRepository;
        @Autowired
        private ClassRepository classRepository;
        @Autowired
        private UserRepository userRepository;
        @Autowired
        private QuestionRepository questionRepository;
        @Autowired
        private ExamQuestionRepository examQuestionRepository;
        @Autowired
        private StudentExamRepository studentExamRepository;
        @Autowired
        private StudentAnswerRepository studentAnswerRepository;
        @Autowired
        private AnswerRepository answerRepository;
        @Autowired
        private RedisTemplate<String, Object> redisTemplate;
        @Autowired
        private ExamServiceTestHelper examServiceTestHelper;

        private ExamCacheService examCacheService;
        private NotificationService notificationService;
        private ExamServiceimpl examService;

        @BeforeEach
        void setUp() {
                notificationService = mock(NotificationService.class);
                examCacheService = mock(ExamCacheService.class);
                examService = new ExamServiceimpl(examRepository, classRepository, userRepository, questionRepository,
                        examQuestionRepository, examCacheService, studentExamRepository, studentAnswerRepository,
                        answerRepository, notificationService, redisTemplate);
        }

        @Test
        void case1_requestIsNull_should_throwException() {
                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> examService.gradeExam(null));
                assertEquals("request is required", ex.getMessage());
        }

        @Test
        void case2_examIdIsNull_should_throwException() {
                SubmitExamRequest request = new SubmitExamRequest();
                request.setExamId(null);
                request.setStudentId(10);
                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> examService.gradeExam(request));
                assertEquals("examId is required", ex.getMessage());
        }

        @Test
        void case3_studentIdIsNull_should_throwException() {
                SubmitExamRequest request = new SubmitExamRequest();
                request.setExamId(1);
                request.setStudentId(null);
                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> examService.gradeExam(request));
                assertEquals("studentId is required", ex.getMessage());
        }

        @Test
        void case4_answersListIsNull_should_throwException() {
                SubmitExamRequest request = new SubmitExamRequest();
                request.setExamId(1);
                request.setStudentId(10);
                request.setAnswers(null);
                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> examService.gradeExam(request));
                assertEquals("answers list is required", ex.getMessage());
        }

        @Test
        void case5_questionIdInItemIsNull_should_throwException() {
                SubmitExamRequest request = new SubmitExamRequest();
                request.setExamId(1);
                request.setStudentId(10);
                request.setAnswers(List.of(new SubmitExamRequest.SubmitItem(null, 201)));
                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> examService.gradeExam(request));
                assertEquals("questionId in answers is required", ex.getMessage());
        }

        @Test
        void case6_examNotFound_should_throwException() {
                SubmitExamRequest request = new SubmitExamRequest();
                request.setExamId(9999);
                request.setStudentId(10);
                request.setAnswers(new ArrayList<>());

                RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.gradeExam(request));
                assertEquals("Exam not found: 9999", ex.getMessage());
        }

        @Test
        void case7_gradeExamSuccess() {
                int examId = 4001;
                int classId = 4001;
                int teacherId = 4002;
                int studentId = 4010;
                int q1 = 4101;
                int q2 = 4102;
                int q3 = 4103;

                LocalDateTime now = LocalDateTime.now();
                examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
                examServiceTestHelper.seedExam(new ExamServiceTestHelper.ExamSeed(
                        examId, "Grade Exam", "Math", 60, 10.0,
                        Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                        false, false, 1, "PUBLISHED",
                        Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                        classId, teacherId));

                // 3 questions to cover 3 answer types: correct / wrong / unanswered.
                examServiceTestHelper.seedQuestionWithAnswers(examId, q1,
                        "Q1", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                        List.of("A", "B"), List.of(true, false));
                examServiceTestHelper.seedQuestionWithAnswers(examId, q2,
                        "Q2", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.MEDIUM, teacherId,
                        List.of("X", "Y"), List.of(true, false));
                examServiceTestHelper.seedQuestionWithAnswers(examId, q3,
                        "Q3", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.HARD, teacherId,
                        List.of("P", "Q"), List.of(true, false));

                // Student must have started the exam (studentExam exists)
                examServiceTestHelper.seedStudentExam(studentId, examId, null);

                int correctForQ1 = q1 * 10 + 1;
                int wrongForQ2 = q2 * 10 + 2;

                SubmitExamRequest request = new SubmitExamRequest();
                request.setExamId(examId);
                request.setStudentId(studentId);
                request.setAnswers(List.of(
                        new SubmitExamRequest.SubmitItem(q1, correctForQ1),
                        new SubmitExamRequest.SubmitItem(q2, wrongForQ2)));
                // Q3 is intentionally unanswered.

                GradeExamResponse response = examService.gradeExam(request);

                assertNotNull(response);
                assertEquals(examId, response.getExamId());
                assertEquals(3, response.getTotalQuestions());
                assertEquals(1, response.getCorrectAnswers());
                assertEquals(3.33, response.getScore());

                // DB persistence assertions
                var maybeStudentExam = studentExamRepository.findByStudentUserIdAndExamExamId(studentId, examId);
                assertTrue(maybeStudentExam.isPresent());
                var saved = maybeStudentExam.get();
                assertEquals(response.getScore(), saved.getScore());
                assertEquals("SUBMITTED", saved.getStatus().name());
                assertNotNull(saved.getSubmitTime());

                var savedAnswers = studentAnswerRepository.findByStudentIdAndExamId(studentId, examId);
                assertNotNull(savedAnswers);
                assertEquals(3, savedAnswers.size());

                Map<Integer, com.example.demo.examOnline.domain.StudentAnswer> byQuestionId = savedAnswers.stream()
                        .collect(Collectors.toMap(a -> a.getQuestion().getQuestionId(), a -> a));

                // Q1 answered correctly
                assertTrue(byQuestionId.containsKey(q1));
                assertEquals(correctForQ1, byQuestionId.get(q1).getChosenAnswer().getAnswerId());
                assertTrue(Boolean.TRUE.equals(byQuestionId.get(q1).getIsCorrect()));

                // Q2 answered wrongly
                assertTrue(byQuestionId.containsKey(q2));
                assertEquals(wrongForQ2, byQuestionId.get(q2).getChosenAnswer().getAnswerId());
                assertTrue(Boolean.FALSE.equals(byQuestionId.get(q2).getIsCorrect()));

                // Q3 unanswered
                assertTrue(byQuestionId.containsKey(q3));
                assertNull(byQuestionId.get(q3).getChosenAnswer());
                assertTrue(Boolean.FALSE.equals(byQuestionId.get(q3).getIsCorrect()));
        }

        @Test
        void case8_noStudentExam_shouldThrow() {
                int examId = 4201;
                int classId = 4201;
                int teacherId = 4202;
                int studentId = 4210;

                LocalDateTime now = LocalDateTime.now();
                examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
                examServiceTestHelper.seedExam(new ExamServiceTestHelper.ExamSeed(
                                examId, "No Session Exam", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                                classId, teacherId));
                examServiceTestHelper.seedQuestionWithAnswers(examId, 42011,
                                "Q1", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                                List.of("A", "B"), List.of(true, false));

                SubmitExamRequest request = new SubmitExamRequest();
                request.setExamId(examId);
                request.setStudentId(studentId);
                request.setAnswers(new ArrayList<>());

                RuntimeException ex = assertThrows(RuntimeException.class,
                                () -> examService.gradeExam(request));
                assertEquals("Student exam not found", ex.getMessage());

                // DB should still not have a started session for this student/exam
                assertFalse(studentExamRepository.findByStudentUserIdAndExamExamId(studentId, examId).isPresent());
                assertTrue(studentAnswerRepository.findByStudentIdAndExamId(studentId, examId).isEmpty());
        }

        @Test
        void case9_noQuestions_scoreZero() {
                int examId = 4401;
                int classId = 4401;
                int teacherId = 4402;
                int studentId = 4410;

                LocalDateTime now = LocalDateTime.now();
                examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
                // seed exam but do not add questions
                examServiceTestHelper.seedExam(new ExamServiceTestHelper.ExamSeed(
                                examId, "Empty Exam", "Biology", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                                classId, teacherId));

                // student started the exam
                examServiceTestHelper.seedStudentExam(studentId, examId, null);

                SubmitExamRequest request = new SubmitExamRequest();
                request.setExamId(examId);
                request.setStudentId(studentId);
                request.setAnswers(new ArrayList<>());

                GradeExamResponse response = examService.gradeExam(request);

                assertNotNull(response);
                assertEquals(0, response.getTotalQuestions());
                assertEquals(0, response.getCorrectAnswers());
                assertEquals(0.0, response.getScore());

                // DB persistence assertions
                var maybeStudentExam = studentExamRepository.findByStudentUserIdAndExamExamId(studentId, examId);
                assertTrue(maybeStudentExam.isPresent());
                var saved = maybeStudentExam.get();
                assertEquals(0.0, saved.getScore());
                assertEquals("SUBMITTED", saved.getStatus().name());
                assertNotNull(saved.getSubmitTime());

                var savedAnswers = studentAnswerRepository.findByStudentIdAndExamId(studentId, examId);
                assertNotNull(savedAnswers);
                assertEquals(0, savedAnswers.size());
        }
}
