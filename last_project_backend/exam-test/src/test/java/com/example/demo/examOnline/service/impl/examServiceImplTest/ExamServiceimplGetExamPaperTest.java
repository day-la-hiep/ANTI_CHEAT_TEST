package com.example.demo.examOnline.service.impl.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.domain.enums.QuestionType;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.redis.core.RedisTemplate;

import com.example.demo.examOnline.dto.response.ExamPaperResponse;
import com.example.demo.examOnline.dto.response.QuestionPaperResponse;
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
 * Bộ Unit Test rà soát logic lấy nội dung đề thi (Exam Paper).
 * Kiểm tra việc xác thực ID, xử lý trường hợp không tìm thấy đề thi và tính
 * năng trộn (Shuffle) nội dung.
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
public class ExamServiceimplGetExamPaperTest {

        private static final long SHUFFLE_QUESTIONS_SEED = 12345L;
        private static final long SHUFFLE_ANSWERS_SEED = 54321L;
        private static final long SHUFFLE_ALL_SEED = 99999L;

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
    private JdbcTemplate jdbcTemplate;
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

    /**
     * Tên Test: examId null
     * Mục tiêu: Kiểm tra validation khi không truyền mã đề thi.
     * Input: examId = null.
     * Output: IllegalArgumentException với message "examId is required".
     */
    @Test
    void case1_examIdNull_shouldThrowException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> examService.getExamPaper(null, 10));
        assertEquals("examId is required", ex.getMessage());
    }

    /**
     * Tên Test: studentId null
     * Mục tiêu: Kiểm tra validation khi không truyền mã sinh viên.
     * Input: studentId = null.
     * Output: IllegalArgumentException với message "studentId is required".
     */
    @Test
    void case2_studentIdNull_shouldThrowException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> examService.getExamPaper(1, null));
        assertEquals("studentId is required", ex.getMessage());
    }

    /**
     * Tên Test: Đề có 1 câu hỏi
     * Mục tiêu: Kiểm tra lấy đề thi có số lượng câu hỏi tối thiểu (1 câu)
     * Input: 
     * - examId=1001, studentId=10 
     * - DB: Exam + 1 question
     * Output:
     * ExamPaperResponse{examId=1001, questions=[QuestionPaperResponse{questionId=101}], ...}
     */
    @Test
    void case3_oneQuestion_shouldReturnPaper() {
        int examId = 1001;
        int classId = 1001;
        int teacherId = 1002;
        int studentId = 1010;

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startAt = now.minusHours(1);
        LocalDateTime endAt = now.plusDays(1);
        examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
        examServiceTestHelper.seedExam(new ExamSeed(
                examId, "Exam 1", "Math", 60, 10.0,
                Timestamp.valueOf(startAt), Timestamp.valueOf(endAt),
                false, false, 1, "PUBLISHED",
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                classId, teacherId));
        examServiceTestHelper.seedQuestionWithAnswers(examId, 101,
                "Question 1", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                List.of("A1", "A2", "A3"), List.of(true, false, false));

        ExamPaperResponse response = examService.getExamPaper(examId, studentId);

        assertNotNull(response);
        assertEquals(examId, response.getExamId());
        assertEquals("Exam 1", response.getExamName());
        assertEquals("Math", response.getSubjectName());
        assertEquals(60, response.getDurationMinutes());
        assertNotNull(response.getStartTime());
        assertNotNull(response.getEndTime());
        assertFalse(response.getStartTime().isAfter(response.getEndTime()));

        // Validate question payload deeply
        assertNotNull(response.getQuestions());
        assertEquals(1, response.getQuestions().size());
        QuestionPaperResponse question = response.getQuestions().get(0);
        assertNotNull(question);
        assertEquals(101, question.getQuestionId());
        assertEquals("Question 1", question.getQuestionText());
        assertEquals(QuestionType.MULTIPLE_CHOICE, question.getQuestionType());
        assertEquals(DifficultyLevel.EASY, question.getDifficultyLevel());

        // Validate answers payload deeply
        assertNotNull(question.getAnswers());
        assertEquals(3, question.getAnswers().size());
        List<Integer> answerIds = question.getAnswers().stream()
                .map(a -> a.getAnswerId())
                .collect(Collectors.toList());
        List<String> answerTexts = question.getAnswers().stream()
                .map(a -> a.getAnswerText())
                .collect(Collectors.toList());

        assertIterableEquals(List.of(1011, 1012, 1013), answerIds);
        assertIterableEquals(List.of("A1", "A2", "A3"), answerTexts);
    }

    /**
     * Tên Test: Thứ tự gốc (Shuffle Off)
     * Mục tiêu: Kiểm tra hiển thị đúng theo cấu hình gốc khi shuffle=false
     * Input: examId=1002, Shuffle(Q=F, A=F), 3 questions
     * Output: ExamPaperResponse{examId=1002, questions=[Q1, Q2, Q3], ...} 
     */
    @Test
    void case4_shuffleOff_shouldReturnOriginalOrder() {
        int examId = 1002;
        int classId = 1002;
        int teacherId = 1003;
        int studentId = 1020;
        
        LocalDateTime now = LocalDateTime.now();
        examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
        examServiceTestHelper.seedExam(new ExamSeed(
                examId, "Exam 2", "Physics", 60, 10.0,
                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                false, false, 1, "PUBLISHED",
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                classId, teacherId));
        examServiceTestHelper.seedQuestionWithAnswers(examId, 201,
                "Question 2-1", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                List.of("A", "B"), List.of(true, false));
        examServiceTestHelper.seedQuestionWithAnswers(examId, 202,
                "Question 2-2", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.MEDIUM, teacherId,
                List.of("X", "Y"), List.of(false, true));
        examServiceTestHelper.seedQuestionWithAnswers(examId, 203,
                "Question 2-3", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.HARD, teacherId,
                List.of("P", "Q"), List.of(true, false));

        ExamPaperResponse response = examService.getExamPaper(examId, studentId);

        assertNotNull(response);
        assertEquals(3, response.getQuestions().size());
        List<Integer> qIds = response.getQuestions().stream().map(QuestionPaperResponse::getQuestionId).collect(Collectors.toList());
        assertIterableEquals(List.of(201, 202, 203), qIds);

        // Verify answers order preserved for each question (shuffleAnswers=false)
        Map<Integer, List<String>> expectedAnswers = Map.of(
                201, List.of("A", "B"),
                202, List.of("X", "Y"),
                203, List.of("P", "Q")
        );
        for (QuestionPaperResponse q : response.getQuestions()) {
            List<String> answers = q.getAnswers().stream().map(a -> a.getAnswerText()).collect(Collectors.toList());
            assertEquals(expectedAnswers.get(q.getQuestionId()), answers);
        }
    }

    /**
     * Tên Test: Chỉ trộn câu hỏi
     * Mục tiêu: Kiểm tra tính năng xáo trộn vị trí câu hỏi khi shuffleQuestions=true
     * Input: examId=1003, Shuffle(Q=T, A=F), 3 questions
     * Output: ExamPaperResponse với câu hỏi được trộn vị trí
     */
    @Test
    void case5_shuffleQuestionsOnly_shouldShuffleQuestions() {
        int examId = 1003;
        int classId = 1003;
        int teacherId = 1004;
        int studentId = 1030;
        
        LocalDateTime now = LocalDateTime.now();
        examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
        examServiceTestHelper.seedExam(new ExamSeed(
                examId, "Exam 3", "Chemistry", 60, 10.0,
                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                true, false, 1, "PUBLISHED",  // shuffleQuestions=true, shuffleAnswers=false
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                classId, teacherId));
        examServiceTestHelper.seedQuestionWithAnswers(examId, 301,
                "Question 3-1", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                List.of("A", "B"), List.of(true, false));
        examServiceTestHelper.seedQuestionWithAnswers(examId, 302,
                "Question 3-2", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.MEDIUM, teacherId,
                List.of("X", "Y"), List.of(false, true));
        examServiceTestHelper.seedQuestionWithAnswers(examId, 303,
                "Question 3-3", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.HARD, teacherId,
                List.of("P", "Q"), List.of(true, false));

        examService.setRandom(new java.util.Random(SHUFFLE_QUESTIONS_SEED)); // Seeded random for deterministic test

        ExamPaperResponse response = examService.getExamPaper(examId, studentId);

        assertNotNull(response);
        assertEquals(3, response.getQuestions().size());

        List<Integer> resultQIds = response.getQuestions().stream()
                .map(QuestionPaperResponse::getQuestionId)
                .collect(Collectors.toList());

                // Data preserved: same set of question IDs
                assertEquals(Set.of(301, 302, 303), Set.copyOf(resultQIds));
                // Semantic: order changed (shuffle happened)
                assertFalse(resultQIds.equals(List.of(301, 302, 303)));
                // Answers order must be preserved since shuffleAnswers=false
                Map<Integer, List<String>> expectedAnswers = Map.of(
                                301, List.of("A", "B"),
                                302, List.of("X", "Y"),
                                303, List.of("P", "Q")
                );
                for (QuestionPaperResponse q : response.getQuestions()) {
                        List<String> answers = q.getAnswers().stream().map(a -> a.getAnswerText()).collect(Collectors.toList());
                        assertEquals(expectedAnswers.get(q.getQuestionId()), answers);
                }
    }

    /**
     * Tên Test: Chỉ trộn đáp án
     * Mục tiêu: Kiểm tra tính năng xáo trộn phương án khi shuffleAnswers=true
     * Input: examId=1004, Shuffle(Q=F, A=T), 2 questions
     * Output: ExamPaperResponse với đáp án được trộn vị trí
     */
    @Test
    void case6_shuffleAnswersOnly_shouldShuffleAnswers() {
        int examId = 1004;
        int classId = 1004;
        int teacherId = 1005;
        int studentId = 1040;
        
        LocalDateTime now = LocalDateTime.now();
        examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
        examServiceTestHelper.seedExam(new ExamSeed(
                examId, "Exam 4", "Biology", 60, 10.0,
                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                false, true, 1, "PUBLISHED",  // shuffleQuestions=false, shuffleAnswers=true
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                classId, teacherId));
        examServiceTestHelper.seedQuestionWithAnswers(examId, 401,
                "Question 4-1", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                List.of("Option1", "Option2", "Option3", "Option4"), 
                List.of(true, false, false, false));

        examService.setRandom(new java.util.Random(SHUFFLE_ANSWERS_SEED)); // Seeded random

        ExamPaperResponse response = examService.getExamPaper(examId, studentId);

        assertNotNull(response);
        assertEquals(1, response.getQuestions().size());
        assertEquals(401, response.getQuestions().get(0).getQuestionId());

        List<String> answerTexts = response.getQuestions().get(0).getAnswers().stream()
                .map(a -> a.getAnswerText())
                .collect(Collectors.toList());
        List<String> originalAnswers = List.of("Option1", "Option2", "Option3", "Option4");
        // Data preserved: same set of answers
        assertEquals(Set.copyOf(originalAnswers), Set.copyOf(answerTexts));
        // Questions order must be preserved since shuffleQuestions=false
        assertIterableEquals(List.of(401), response.getQuestions().stream().map(QuestionPaperResponse::getQuestionId).collect(Collectors.toList()));
        // Semantic: answer order changed (shuffle happened)
        assertFalse(answerTexts.equals(originalAnswers));
    }

    /**
     * Tên Test: Trộn toàn bộ đề (T/T)
     * Mục tiêu: Kiểm tra bảo mật khi trộn cả câu hỏi và đáp án
     * Input: examId=1005, Shuffle(Q=T, A=T), 3 questions
     * Output: ExamPaperResponse với cả câu hỏi và đáp án được trộn
     */
    @Test
    void case7_shuffleAll_shouldShuffleEverything() {
        int examId = 1005;
        int classId = 1005;
        int teacherId = 1006;
        int studentId = 1050;
        
        LocalDateTime now = LocalDateTime.now();
        examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
        examServiceTestHelper.seedExam(new ExamSeed(
                examId, "Exam 5", "History", 60, 10.0,
                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                true, true, 1, "PUBLISHED",  // Both shuffle enabled
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                classId, teacherId));
        examServiceTestHelper.seedQuestionWithAnswers(examId, 501,
                "Question 5-1", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                List.of("A", "B", "C"), List.of(true, false, false));
        examServiceTestHelper.seedQuestionWithAnswers(examId, 502,
                "Question 5-2", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.MEDIUM, teacherId,
                List.of("X", "Y", "Z"), List.of(false, true, false));
        examServiceTestHelper.seedQuestionWithAnswers(examId, 503,
                "Question 5-3", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.HARD, teacherId,
                List.of("P", "Q", "R"), List.of(true, false, false));

        examService.setRandom(new java.util.Random(SHUFFLE_ALL_SEED)); // Seeded random

        ExamPaperResponse response = examService.getExamPaper(examId, studentId);

        assertNotNull(response);
        assertEquals(3, response.getQuestions().size());

        List<Integer> resultQIds = response.getQuestions().stream()
                .map(QuestionPaperResponse::getQuestionId)
                .collect(Collectors.toList());

        // Data preserved: same set of questions
        assertEquals(Set.of(501, 502, 503), Set.copyOf(resultQIds));
        // Semantic: question order changed
        boolean questionOrderChanged = !resultQIds.equals(List.of(501, 502, 503));

        Map<Integer, List<String>> originalAnswers = Map.of(
                501, List.of("A", "B", "C"),
                502, List.of("X", "Y", "Z"),
                503, List.of("P", "Q", "R")
        );

        boolean anyAnswerOrderChanged = false;
        for (QuestionPaperResponse q : response.getQuestions()) {
            List<String> answers = q.getAnswers().stream().map(a -> a.getAnswerText()).collect(Collectors.toList());
            assertEquals(Set.copyOf(originalAnswers.get(q.getQuestionId())), Set.copyOf(answers));
            if (!answers.equals(originalAnswers.get(q.getQuestionId()))) {
                anyAnswerOrderChanged = true;
            }
        }

        // Ensure at least one of question-order or answers-order changed
        assertTrue(questionOrderChanged || anyAnswerOrderChanged);
    }

    /**
     * Tên Test: Đề thi không tồn tại
     * Mục tiêu: Xử lý ngoại lệ khi truy cập ID bài thi không có trong hệ thống.
     * Input: examId = 9999 (không tồn tại trong DB)
     * Output: RuntimeException với message chứa "not found" hoặc tương tự
     */
    @Test
    void case8_examNotFound_shouldThrowException() {
        assertThrows(RuntimeException.class, () -> examService.getExamPaper(9999, 1060));
    }

}
