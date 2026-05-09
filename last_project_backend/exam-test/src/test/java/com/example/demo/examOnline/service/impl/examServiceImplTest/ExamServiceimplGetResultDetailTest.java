package com.example.demo.examOnline.service.impl.examServiceImplTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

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
import com.example.demo.examOnline.domain.enums.StudentExamStatus;
import com.example.demo.examOnline.dto.response.ExamResultDetailResponse;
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
import com.example.demo.examOnline.configuration.RedisConfig;

/**
 * Bộ Unit Test rà soát logic lấy chi tiết kết quả bài thi (Get Result Detail).
 * Dữ liệu thành công được seed trực tiếp vào MySQL thật qua JDBC/JPA, sau đó
 * rollback tự động sau mỗi test.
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
@Import({ RedisConfig.class, ExamServiceTestHelper.class })
@Transactional
public class ExamServiceimplGetResultDetailTest {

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

        private ExamCacheService examCacheService;
        private NotificationService notificationService;
        private ExamServiceimpl examService;
        @Autowired
        private ExamServiceTestHelper examServiceTestHelper;

        @BeforeEach
        void setUp() {
                notificationService = mock(NotificationService.class);
                examCacheService = mock(ExamCacheService.class);
                examService = new ExamServiceimpl(examRepository, classRepository, userRepository, questionRepository,
                                examQuestionRepository, examCacheService, studentExamRepository,
                                studentAnswerRepository,
                                answerRepository, notificationService, redisTemplate);
        }

        /*
         * Tên Test: examId null
         * Mục tiêu: Validate input khi examId không được truyền vào.
         * Input:
         * Gọi examService.getExamResultDetail(examId=null, studentId=10).
         * DB: Không cần seed dữ liệu vì fail ở bước validate input.
         * Output: Throw RuntimeException với message "examId is null".
         */
        @Test
        void case1_examIdNull_shouldThrowException() {
                RuntimeException ex = assertThrows(RuntimeException.class,
                                () -> examService.getExamResultDetail(null, 10));
                assertEquals("examId is null", ex.getMessage());
        }

        /*
         * Tên Test: studentId null
         * Mục tiêu: Validate input khi studentId không được truyền vào.
         * Input:
         * Gọi examService.getExamResultDetail(examId=1, studentId=null).
         * DB: Không cần seed dữ liệu vì fail ở bước validate input.
         * Output: Throw RuntimeException với message "studentId is null".
         */
        @Test
        void case2_studentIdNull_shouldThrowException() {
                RuntimeException ex = assertThrows(RuntimeException.class,
                                () -> examService.getExamResultDetail(1, null));
                assertEquals("studentId is null", ex.getMessage());
        }

        /*
         * Tên Test: Không tìm thấy student exam
         * Mục tiêu: Trả lỗi khi không tồn tại bản ghi làm bài của student với exam
         * tương ứng.
         * Input:
         * Gọi examService.getExamResultDetail(examId=9999, studentId=1099).
         * DB: Không có student_exams cho cặp examId=9999 và studentId=1099.
         * Output: Throw RuntimeException với message "Student exam not found".
         */
        @Test
        void case3_studentExamNotFound_shouldThrowException() {
                RuntimeException exception = assertThrows(RuntimeException.class,
                                () -> examService.getExamResultDetail(9999, 1099));
                assertEquals("Student exam not found", exception.getMessage());
        }

        /*
         * Tên Test: Chưa nộp/chưa chấm bài
         * Mục tiêu: Chặn xem chi tiết khi bài thi chưa đạt trạng thái GRADED.
         * Input:
         * Gọi examService.getExamResultDetail(examId=2001, studentId=2010).
         * Trong đó examId=2001 là bài thi đã được seed và studentId=2010 là học sinh đã
         * được seed.
         * DB: student_exams có status=IN_PROGRESS cho cặp examId=2001, studentId=2010.
         * Output: Throw RuntimeException với message
         * "Cannot view result: Exam has not been graded yet.".
         */
        @Test
        void case4_examNotSubmitted_shouldThrowException() {
                int examId = 2001;
                int classId = 2001;
                int teacherId = 2002;
                int studentId = 2010;

                LocalDateTime now = LocalDateTime.now();
                examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
                examServiceTestHelper.seedExam(new ExamSeed(
                                examId, "Exam Not Graded", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                                classId, teacherId));
                examServiceTestHelper.seedQuestionWithAnswers(examId, 2101,
                                "Question 1", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                                List.of("A", "B"), List.of(true, false));

                // Seed student_exams with IN_PROGRESS status (not submitted, not graded)
                examServiceTestHelper.seedStudentExamAttempt(new ExamServiceTestHelper.StudentExamAttemptSeed(
                                studentId,
                                examId,
                                1,
                                null,
                                null,
                                Timestamp.valueOf(now),
                                StudentExamStatus.IN_PROGRESS.name(),
                                null,
                                "video"));

                RuntimeException ex = assertThrows(RuntimeException.class,
                                () -> examService.getExamResultDetail(examId, studentId));
                assertEquals("Cannot view result: Exam has not been graded yet.", ex.getMessage());
        }

        /*
         * Tên Test: Xem chi tiết kết quả đã chấm
         * Mục tiêu: Kiểm tra logic so khớp ID đáp án (chosenAnswerId và correctAnswerId
         * snapshot)
         * để xác định isCorrect.
         * Input:
         * examId=2002, studentId=2020
         * DB: 
         * StudentExam(studentId=2020, examId=2002, status=SUBMITTED)
         * Exam(examId=2002) có 3 câu hỏi
         * StudentAnswer gồm 3 kiểu: 1 câu trả lời đúng, 1 câu trả lời sai, 1 câu không trả lời (chosenAnswerId=null).
         * Output: ExamResultDetailResponse(examId=2002, score=1.0, totalQuestions=3, correctAnswers=1, questions=[...])
         */
        @Test
        void case5_viewResultDetail_shouldReturnCorrectScoring() {
                int examId = 2002;
                int classId = 2002;
                int teacherId = 2003;
                int studentId = 2020;

                LocalDateTime now = LocalDateTime.now();
                examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
                examServiceTestHelper.seedExam(new ExamServiceTestHelper.ExamSeed(
                                examId, "Graded Exam", "Logic", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(2)), Timestamp.valueOf(now.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(3)),
                                classId, teacherId));

                // Seed 3 questions
                examServiceTestHelper.seedQuestionWithAnswers(examId, 2101,
                                "Q1", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                                List.of("A1", "A2"), List.of(true, false));
                examServiceTestHelper.seedQuestionWithAnswers(examId, 2102,
                                "Q2", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                                List.of("B1", "B2"), List.of(true, false));
                examServiceTestHelper.seedQuestionWithAnswers(examId, 2103,
                                "Q3", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                                List.of("C1", "C2"), List.of(true, false));

                // Seed GRADED student exam with score
                examServiceTestHelper.seedStudentExamAttempt(new ExamServiceTestHelper.StudentExamAttemptSeed(
                                studentId,
                                examId,
                                1,
                                Timestamp.valueOf(now.plusHours(1)),
                                1.0,
                                Timestamp.valueOf(now),
                                StudentExamStatus.GRADED.name(),
                                Timestamp.valueOf(now.plusHours(1)),
                                "video"));

                // Seed student answers
                Integer correctAnswer1 = examServiceTestHelper.findAnswerIdByQuestionAndCorrectness(2101, true);
                Integer incorrectAnswer2 = examServiceTestHelper.findAnswerIdByQuestionAndCorrectness(2102, false);

                // Student chose correctly for Q1, incorrectly for Q2, didn't answer Q3
                examServiceTestHelper.seedStudentAnswer(new ExamServiceTestHelper.StudentAnswerSeed(
                                true,
                                correctAnswer1,
                                2101,
                                studentId,
                                examId));
                examServiceTestHelper.seedStudentAnswer(new ExamServiceTestHelper.StudentAnswerSeed(
                                false,
                                incorrectAnswer2,
                                2102,
                                studentId,
                                examId));

                ExamResultDetailResponse response = examService.getExamResultDetail(examId, studentId);

                assertNotNull(response);
                assertEquals(examId, response.getExamId());
                assertEquals("Graded Exam", response.getExamName());
                assertEquals(1.0, response.getScore());
                assertEquals(3, response.getTotalQuestions());
                assertEquals(1, response.getCorrectAnswers());
                assertNotNull(response.getQuestions());
                assertEquals(3, response.getQuestions().size());
                assertThat(response.getQuestions())
                                .extracting(ExamResultDetailResponse.QuestionResultDetail::getQuestionId)
                                .containsExactlyInAnyOrder(2101, 2102, 2103);

                ExamResultDetailResponse.QuestionResultDetail q1 = response.getQuestions().stream()
                                .filter(q -> q.getQuestionId().equals(2101))
                                .findFirst()
                                .orElseThrow();
                ExamResultDetailResponse.QuestionResultDetail q2 = response.getQuestions().stream()
                                .filter(q -> q.getQuestionId().equals(2102))
                                .findFirst()
                                .orElseThrow();
                ExamResultDetailResponse.QuestionResultDetail q3 = response.getQuestions().stream()
                                .filter(q -> q.getQuestionId().equals(2103))
                                .findFirst()
                                .orElseThrow();

                assertEquals(correctAnswer1, q1.getChosenAnswerId());
                assertTrue(Boolean.TRUE.equals(q1.getIsCorrect()));
                assertEquals(incorrectAnswer2, q2.getChosenAnswerId());
                assertTrue(Boolean.FALSE.equals(q2.getIsCorrect()));
                assertNull(q3.getChosenAnswerId());
                assertTrue(Boolean.FALSE.equals(q3.getIsCorrect()));
        }

        /*
         * Tên Test: Xem chi tiết kết quả cho đề thi không có câu hỏi
         * Mục tiêu: Đảm bảo hệ thống vẫn trả về response hợp lệ khi đề thi rỗng.
         * Input:
         * studentId=3010, examId=3001
         * DB:
         * Exam(examId=3001) không có ExamQuestion tương ứng
         * StudentExam(studentId=3010, examId=3001, status=SUBMITTED) 
         * Output:
         * ExamResultDetailResponse(examId=3001, score=0, totalQuestions=0, correctAnswers=0, questions=[])
         */
        @Test
        void case6_viewResultDetail_examHasNoQuestions_shouldReturnEmptyQuestionList() {
                int examId = 3001;
                int classId = 3001;
                int teacherId = 3002;
                int studentId = 3010;

                LocalDateTime now = LocalDateTime.now();
                examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
                examServiceTestHelper.seedExam(new ExamServiceTestHelper.ExamSeed(
                                examId, "Empty Result Exam", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(2)), Timestamp.valueOf(now.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(3)),
                                classId, teacherId));

                examServiceTestHelper.seedStudentExamAttempt(new ExamServiceTestHelper.StudentExamAttemptSeed(
                                studentId,
                                examId,
                                1,
                                Timestamp.valueOf(now.plusHours(1)),
                                0.0,
                                Timestamp.valueOf(now),
                                StudentExamStatus.SUBMITTED.name(),
                                Timestamp.valueOf(now.plusHours(1)),
                                "video-empty.mp4"));

                ExamResultDetailResponse response = examService.getExamResultDetail(examId, studentId);

                assertNotNull(response);
                assertEquals(examId, response.getExamId());
                assertEquals("Empty Result Exam", response.getExamName());
                assertEquals(0.0, response.getScore());
                assertEquals(0, response.getTotalQuestions());
                assertEquals(0, response.getCorrectAnswers());
                assertNotNull(response.getQuestions());
                assertTrue(response.getQuestions().isEmpty());
        }

        /*
         * Tên Test: Xem chi tiết kết quả cho đề thi có 1 câu hỏi
         * Mục tiêu: Đảm bảo mapping đúng khi đề chỉ có duy nhất 1 câu.
         * Input:
         * Gọi examService.getExamResultDetail(examId=3002, studentId=3020).
         * DB:
         * Exam(examId=3002) có 1 câu hỏi ExamQuestion(questionId=3201, correctAnswerId=3301)
         * StudentExam(studentId=3020, examId=3002, status=SUBMITTED)
         * StudentAnswer(studentId=3020, examId=3002, questionId=3201, chosenAnswerId=3301, isCorrect=true)
         * Output:
         * ExamResultDetailResponse(examId=3002, score=10.0, totalQuestions=1, correctAnswers=1)
         */
        @Test
        void case7_viewResultDetail_examHasOneQuestion_shouldReturnSingleQuestionDetail() {
                int examId = 3002;
                int classId = 3002;
                int teacherId = 3003;
                int studentId = 3020;
                int questionId = 3201;

                LocalDateTime now = LocalDateTime.now();
                examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
                examServiceTestHelper.seedExam(new ExamServiceTestHelper.ExamSeed(
                                examId, "Single Question Result Exam", "Physics", 45, 10.0,
                                Timestamp.valueOf(now.minusHours(2)), Timestamp.valueOf(now.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(3)),
                                classId, teacherId));

                examServiceTestHelper.seedQuestionWithAnswers(examId, questionId,
                                "Only Question", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                                List.of("A", "B"), List.of(true, false));

                examServiceTestHelper.seedStudentExamAttempt(new ExamServiceTestHelper.StudentExamAttemptSeed(
                                studentId,
                                examId,
                                1,
                                Timestamp.valueOf(now.plusHours(1)),
                                10.0,
                                Timestamp.valueOf(now),
                                StudentExamStatus.SUBMITTED.name(),
                                Timestamp.valueOf(now.plusHours(1)),
                                "video-one-question.mp4"));

                Integer correctAnswer = examServiceTestHelper.findAnswerIdByQuestionAndCorrectness(questionId, true);
                examServiceTestHelper.seedStudentAnswer(new ExamServiceTestHelper.StudentAnswerSeed(
                                true,
                                correctAnswer,
                                questionId,
                                studentId,
                                examId));

                ExamResultDetailResponse response = examService.getExamResultDetail(examId, studentId);

                assertNotNull(response);
                assertEquals(examId, response.getExamId());
                assertEquals("Single Question Result Exam", response.getExamName());
                assertEquals(10.0, response.getScore());
                assertEquals(1, response.getTotalQuestions());
                assertEquals(1, response.getCorrectAnswers());
                assertNotNull(response.getQuestions());
                assertEquals(1, response.getQuestions().size());

                ExamResultDetailResponse.QuestionResultDetail detail = response.getQuestions().get(0);
                assertEquals(questionId, detail.getQuestionId());
                assertEquals(correctAnswer, detail.getChosenAnswerId());
                assertTrue(Boolean.TRUE.equals(detail.getIsCorrect()));
                assertNotNull(detail.getAnswers());
                assertEquals(2, detail.getAnswers().size());
        }
}