package com.example.demo.examOnline.service.impl.examServiceImplTest;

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
import com.example.demo.examOnline.dto.response.TestHistoryResponse;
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
 * Bộ Unit Test rà soát logic lấy lịch sử làm bài của học sinh (Get Test History).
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
@Import({RedisConfig.class, ExamServiceTestHelper.class})
@Transactional
public class ExamServiceimplGetTestHistoryTest {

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
    private ExamServiceTestHelper helper;

    @BeforeEach
    void setUp() {
        notificationService = mock(NotificationService.class);
        examCacheService = mock(ExamCacheService.class);
        examService = new ExamServiceimpl(examRepository, classRepository, userRepository, questionRepository,
                examQuestionRepository, examCacheService, studentExamRepository, studentAnswerRepository,
                answerRepository, notificationService, redisTemplate);
    }

    /*
     * Tên Test: studentId null
     * Mục tiêu: Validate input khi studentId không được truyền vào.
     * Input:
     * Gọi examService.getTestHistory(studentId=null).
     * DB: Không cần seed dữ liệu vì fail ở bước validate input.
     * Output: Throw RuntimeException với message "Student ID cannot be null".
     */
    @Test
    void case1_studentIdNull_shouldThrowException() {
        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> examService.getTestHistory(null));
        assertEquals("Student ID cannot be null", exception.getMessage());
    }

    /*
     * Tên Test: Lịch sử rỗng
     * Mục tiêu: Trả về danh sách rỗng khi student không có bài thi trạng thái SUBMITTED/GRADED.
     * Input:
     * Gọi examService.getTestHistory(studentId=9999).
     * DB: Không có bản ghi student_exams phù hợp cho studentId=9999.
     * Output: Trả về danh sách rỗng [].
     */
    @Test
    void case2_emptyHistory_shouldReturnEmptyList() {
        List<TestHistoryResponse> history = examService.getTestHistory(9999);
        assertTrue(history.isEmpty());
    }

    /*
     * Tên Test: 1 bài thi SUBMITTED với 3 kiểu trả lời
     * Mục tiêu: Verify mapping đầy đủ các field response và công thức quy đổi correctAnswers
     * từ score trong lịch sử thi.
     * Input:
     * Gọi examService.getTestHistory(studentId=5310).
     * DB:
     * Có 1 exam (examId=5401) gồm 3 câu hỏi; student trả lời theo 3 kiểu:
     * Q1 đúng, Q2 sai, Q3 không chọn đáp án; student_exams có status=SUBMITTED,
     * score=3.33, submitTime và videoUrl đã được seed.
     * Output:
     * Trả về đúng 1 phần tử TestHistoryResponse với các field examId/examName/subjectName/
     * score/totalQuestions/correctAnswers/submitTime/videoUrl/status được map đúng,
     * trong đó correctAnswers = round(3.33 * 3 / 10) = 1.
     */
    @Test
    void case3_oneSubmittedExam_threeQuestionOutcomes_shouldMapResponseAndScoreCorrectly() {
        int classId = 5301;
        int teacherId = 5302;
        int studentId = 5310;
        int examId = 5401;

        LocalDateTime now = LocalDateTime.now();
        helper.seedCoreData(teacherId, studentId, classId);
        helper.seedExam(new ExamServiceTestHelper.ExamSeed(
            examId, "Submitted Exam", "Math", 45, 10.0,
            Timestamp.valueOf(now.minusHours(2)), Timestamp.valueOf(now.plusDays(1)),
            false, false, 1, "PUBLISHED",
            Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(3)),
            classId, teacherId));

        // Exactly 3 questions in this exam.
        helper.seedQuestionWithAnswers(examId, 54011,
            "Q1", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
            List.of("A1", "A2"), List.of(true, false));
        helper.seedQuestionWithAnswers(examId, 54012,
            "Q2", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
            List.of("B1", "B2"), List.of(true, false));
        helper.seedQuestionWithAnswers(examId, 54013,
            "Q3", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
            List.of("C1", "C2"), List.of(true, false));

        // Only SUBMITTED status (no GRADED). Score is chosen so correctAnswers rounds to 1.
        double submittedScore = 3.33;
        Timestamp submitTime = Timestamp.valueOf(now.minusMinutes(5));
        helper.seedStudentExamAttempt(new ExamServiceTestHelper.StudentExamAttemptSeed(
            studentId,
            examId,
            1,
            Timestamp.valueOf(now),
            submittedScore,
            Timestamp.valueOf(now.minusHours(1)),
            StudentExamStatus.SUBMITTED.name(),
            submitTime,
            "video-submitted.mp4"));

        Integer correctAnswerQ1 = helper.findAnswerIdByQuestionAndCorrectness(54011, true);
        Integer wrongAnswerQ2 = helper.findAnswerIdByQuestionAndCorrectness(54012, false);

        // 3 answer outcomes: correct / wrong / unanswered.
        helper.seedStudentAnswer(new ExamServiceTestHelper.StudentAnswerSeed(
            true,
            correctAnswerQ1,
            54011,
            studentId,
            examId));
        helper.seedStudentAnswer(new ExamServiceTestHelper.StudentAnswerSeed(
            false,
            wrongAnswerQ2,
            54012,
            studentId,
            examId));
        // Q3 intentionally has no student_answers row.

        List<TestHistoryResponse> history = examService.getTestHistory(studentId);

        assertNotNull(history);
        assertEquals(1, history.size());

        TestHistoryResponse response = history.get(0);
        assertEquals(examId, response.getExamId());
        assertEquals("Submitted Exam", response.getExamName());
        assertEquals("Math", response.getSubjectName());
        assertEquals(submittedScore, response.getScore());
        assertEquals(3, response.getTotalQuestions());
        assertEquals(1, response.getCorrectAnswers());
        assertEquals(submitTime.toLocalDateTime(), response.getSubmitTime());
        assertEquals("video-submitted.mp4", response.getVideoUrl());
        assertEquals(StudentExamStatus.SUBMITTED.name(), response.getStatus());
    }

    /*
         * Tên Test: Nhiều bài thi trong lịch sử
        * Mục tiêu: Kiểm tra quan hệ student-exam theo ID khi lấy danh sách lịch sử thi.
     * Input:
     * Gọi examService.getTestHistory(studentId=5010).
     * DB:
         * Seed 3 exam cho class của student: 2 exam có status thuộc lịch sử (SUBMITTED, GRADED),
         * 1 exam có status IN_PROGRESS để verify bị loại khỏi kết quả.
     * Output:
        * Danh sách lịch sử trả về đúng 2 phần tử và đúng tập examId mong đợi.
     */

    @Test
        void case4_multipleExams_shouldReturnHistoryListWithSubmittedAndGradedOnly() {
        int classId = 5001;
        int teacherId = 5002;
        int studentId = 5010;
        int examId1 = 5101;
        int examId2 = 5102;
        int examId3 = 5103;
        
        LocalDateTime now = LocalDateTime.now();
        helper.seedCoreData(teacherId, studentId, classId);

        helper.seedExam(new ExamServiceTestHelper.ExamSeed(
                examId1, "History Exam", "Math", 60, 10.0,
                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                false, false, 1, "PUBLISHED",
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                classId, teacherId));
        helper.seedExam(new ExamServiceTestHelper.ExamSeed(
            examId2, "History Exam 2", "Physics", 45, 10.0,
            Timestamp.valueOf(now.minusHours(2)), Timestamp.valueOf(now.plusDays(1)),
            false, false, 1, "PUBLISHED",
            Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(3)),
            classId, teacherId));
        helper.seedExam(new ExamServiceTestHelper.ExamSeed(
            examId3, "History Exam 3", "Chemistry", 30, 10.0,
            Timestamp.valueOf(now.minusHours(3)), Timestamp.valueOf(now.plusDays(1)),
            false, false, 1, "PUBLISHED",
            Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(4)),
            classId, teacherId));

        helper.seedQuestionWithAnswers(examId1, 5101,
                "Q1", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                List.of("A", "B"), List.of(true, false));
        helper.seedQuestionWithAnswers(examId2, 5102,
            "Q2", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
            List.of("A", "B"), List.of(true, false));
        helper.seedQuestionWithAnswers(examId3, 5103,
            "Q3", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
            List.of("A", "B"), List.of(true, false));

        helper.seedStudentExamAttempt(new ExamServiceTestHelper.StudentExamAttemptSeed(
            studentId,
            examId1,
            1,
            Timestamp.valueOf(now.minusMinutes(10)),
            7.0,
            Timestamp.valueOf(now.minusHours(1)),
            StudentExamStatus.SUBMITTED.name(),
            Timestamp.valueOf(now.minusMinutes(10)),
            "video-5101.mp4"));

        helper.seedStudentExamAttempt(new ExamServiceTestHelper.StudentExamAttemptSeed(
            studentId,
            examId2,
            1,
            Timestamp.valueOf(now.minusMinutes(20)),
            8.0,
            Timestamp.valueOf(now.minusHours(2)),
            StudentExamStatus.GRADED.name(),
            Timestamp.valueOf(now.minusMinutes(20)),
            "video-5102.mp4"));

        // IN_PROGRESS must not appear in test history list.
        helper.seedStudentExamAttempt(new ExamServiceTestHelper.StudentExamAttemptSeed(
            studentId,
            examId3,
            1,
            null,
            null,
            Timestamp.valueOf(now.minusHours(3)),
            StudentExamStatus.IN_PROGRESS.name(),
            null,
            "video-5103.mp4"));

        List<TestHistoryResponse> history = examService.getTestHistory(studentId);

        assertNotNull(history);
        assertEquals(2, history.size());

        List<Integer> actualExamIds = history.stream()
            .map(TestHistoryResponse::getExamId)
            .sorted()
            .toList();
        assertEquals(List.of(examId1, examId2), actualExamIds);
    }
}
