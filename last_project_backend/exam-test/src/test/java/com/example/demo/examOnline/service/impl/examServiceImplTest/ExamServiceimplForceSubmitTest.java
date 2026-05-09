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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.redis.core.RedisTemplate;

import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.domain.enums.QuestionType;
import com.example.demo.examOnline.domain.enums.StudentExamStatus;
import com.example.demo.examOnline.dto.request.ForceSubmitExamRequest;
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
 * Bộ Unit Test rà soát logic ép nộp bài (Force Submit) khi sinh viên vi phạm
 * quy chế.
 * Đảm bảo điểm số được đưa về 0 và tất cả đáp án được đánh dấu là sai.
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
@Import({ RedisConfig.class, ExamServiceTestHelper.class })
@Transactional
public class ExamServiceimplForceSubmitTest {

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
    private ExamServiceTestHelper helper;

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
     * Tên Test: Yêu cầu null
     * Mục tiêu: Ngăn chặn crash khi nhận request rỗng.
     */
    @Test
    void case1_requestNull_shouldThrowException() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.forceSubmitExam(null));
        assertEquals("request is null", ex.getMessage());
    }

    /**
     * Tên Test: Mã đề thi null
     * Mục tiêu: Validation ID đề thi.
     */
    @Test
    void case2_examIdNull_shouldThrowException() {
        ForceSubmitExamRequest request = new ForceSubmitExamRequest();
        request.setExamId(null);
        request.setStudentId(10);
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.forceSubmitExam(request));
        assertEquals("examId is null", ex.getMessage());
    }

    /**
     * Tên Test: Mã sinh viên null
     * Mục tiêu: Validation ID sinh viên.
     */
    @Test
    void case3_studentIdNull_shouldThrowException() {
        ForceSubmitExamRequest request = new ForceSubmitExamRequest();
        request.setExamId(1);
        request.setStudentId(null);
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.forceSubmitExam(request));
        assertEquals("studentId is null", ex.getMessage());
    }

    /**
     * Tên Test: Ép nộp thành công
     * Mục tiêu: Kiểm tra khi ép nộp, điểm được chốt 0 và tất cả câu trả lời mới
     * được tạo với sai.
     */
    @Test
    void case4_forceSubmitSuccess_shouldForceZeroScore() {
        int examId = 3001;
        int classId = 3001;
        int teacherId = 3002;
        int studentId = 3010;

        LocalDateTime now = LocalDateTime.now();
        helper.seedCoreData(teacherId, studentId, classId);
        helper.seedExam(new ExamServiceTestHelper.ExamSeed(
                examId, "Force Submit Exam", "Math", 60, 10.0,
                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                false, false, 1, "PUBLISHED",
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                classId, teacherId));

        // Seed 2 questions
        helper.seedQuestionWithAnswers(examId, 3101,
                "Q1", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                List.of("A", "B"), List.of(true, false));
        helper.seedQuestionWithAnswers(examId, 3102,
                "Q2", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                List.of("X", "Y"), List.of(true, false));

        // Seed student exam in SUBMITTED status
        jdbcTemplate.update(
                "INSERT INTO student_exams (attempt_number, end_time, score, start_time, status, submit_time, video_url, exam_id, student_id) "
                        +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                1, Timestamp.valueOf(now.plusHours(1)), 5.0, Timestamp.valueOf(now),
                StudentExamStatus.SUBMITTED.name(), Timestamp.valueOf(now.plusHours(1)), "video", examId, studentId);

        ForceSubmitExamRequest request = new ForceSubmitExamRequest();
        request.setExamId(examId);
        request.setStudentId(studentId);
        request.setViolationType("eye_gaze");

        GradeExamResponse response = examService.forceSubmitExam(request);

        assertNotNull(response);
        assertEquals(0.0, response.getScore());
        assertEquals(2, response.getTotalQuestions());
        assertEquals(0, response.getCorrectAnswers());
        assertEquals(2, response.getDetails().size());

        var savedStudentExam = studentExamRepository.findByStudentUserIdAndExamExamId(studentId, examId);
        assertTrue(savedStudentExam.isPresent());
        assertEquals(0.0, savedStudentExam.get().getScore());
        assertEquals(StudentExamStatus.SUBMITTED, savedStudentExam.get().getStatus());
        assertNotNull(savedStudentExam.get().getSubmitTime());

        var savedAnswers = studentAnswerRepository.findByStudentIdAndExamId(studentId, examId);
        assertNotNull(savedAnswers);
        assertEquals(2, savedAnswers.size());
        assertTrue(savedAnswers.stream().allMatch(sa -> Boolean.FALSE.equals(sa.getIsCorrect())));
        assertTrue(savedAnswers.stream().allMatch(sa -> sa.getStudentExam() != null));
    }

    /**
     * Tên Test: Chưa có session thi thì không force submit được
     * Mục tiêu: Ghi nhận lỗi hiện tại khi sinh viên chưa bắt đầu làm bài.
     */
    @Test
    void case5_noStudentExam_shouldThrowException() {
        int examId = 3005;
        int classId = 3005;
        int teacherId = 3006;
        int studentId = 3015;

        LocalDateTime now = LocalDateTime.now();
        helper.seedCoreData(teacherId, studentId, classId);
        helper.seedExam(new ExamServiceTestHelper.ExamSeed(
                examId, "Force Submit No Session", "Math", 60, 10.0,
                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                false, false, 1, "PUBLISHED",
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                classId, teacherId));

        helper.seedQuestionWithAnswers(examId, 3501,
                "Q1", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                List.of("A", "B"), List.of(true, false));

        ForceSubmitExamRequest request = new ForceSubmitExamRequest();
        request.setExamId(examId);
        request.setStudentId(studentId);
        request.setViolationType("eye_gaze");

        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.forceSubmitExam(request));
        assertEquals("Student exam not found", ex.getMessage());

        assertFalse(studentExamRepository.findByStudentUserIdAndExamExamId(studentId, examId).isPresent());
        assertTrue(studentAnswerRepository.findByStudentIdAndExamId(studentId, examId).isEmpty());
    }

    /**
     * Tên Test: Ép nộp với đủ 3 loại câu trả lời (đúng/sai/chưa trả lời)
     * Mục tiêu: Khi force submit, tất cả câu trả lời (kể cả đã chọn đúng) đều
     * bị đánh dấu sai và điểm về 0, bất kể tình trạng câu trả lời ban đầu.
     * Input: Student exam IN_PROGRESS với 3 câu hỏi có 3 loại đáp án:
     *        - Q1: Student chọn đáp án đúng (is_correct=true)
     *        - Q2: Student chọn đáp án sai (is_correct=false)
     *        - Q3: Student không trả lời (is_correct=null)
     * DB: Seed dữ liệu exam, 3 questions, student exam, 3 student answers
     * Output: Response có score=0, correctAnswers=0, tất cả answers sai trong DB
     */
    @Test
    void case6_forceSubmitWithMixedAnswers_shouldMarkAllAsIncorrect() {
        int examId = 3006;
        int classId = 3006;
        int teacherId = 3007;
        int studentId = 3020;

        LocalDateTime now = LocalDateTime.now();
        helper.seedCoreData(teacherId, studentId, classId);
        helper.seedExam(new ExamServiceTestHelper.ExamSeed(
                examId, "Mixed Answers Force Submit", "Math", 60, 10.0,
                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                false, false, 1, "PUBLISHED",
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                classId, teacherId));

        // Seed 3 questions with answers
        helper.seedQuestionWithAnswers(examId, 3601,
                "Q1: Correct Answer Type", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                List.of("A", "B"), List.of(true, false));
        helper.seedQuestionWithAnswers(examId, 3602,
                "Q2: Incorrect Answer Type", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                List.of("X", "Y"), List.of(true, false));
        helper.seedQuestionWithAnswers(examId, 3603,
                "Q3: Unanswered Type", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                List.of("P", "Q"), List.of(true, false));

        // Get answer IDs for proper mapping
        List<Integer> answers1 = jdbcTemplate.queryForList(
                "SELECT id FROM answers WHERE id IN (SELECT answer_id FROM exam_questions WHERE exam_id = ? AND question_id = 3601)",
                Integer.class, examId);
        List<Integer> answers2 = jdbcTemplate.queryForList(
                "SELECT id FROM answers WHERE id IN (SELECT answer_id FROM exam_questions WHERE exam_id = ? AND question_id = 3602)",
                Integer.class, examId);

        // Seed student exam IN_PROGRESS status with partial score
        jdbcTemplate.update(
                "INSERT INTO student_exams (attempt_number, end_time, score, start_time, status, submit_time, video_url, exam_id, student_id) "
                        +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                1, null, 6.67, Timestamp.valueOf(now.minusMinutes(10)),
                StudentExamStatus.IN_PROGRESS.name(), null, "video", examId, studentId);

        Integer studentExamId = jdbcTemplate.queryForObject(
                "SELECT id FROM student_exams WHERE student_id = ? AND exam_id = ?",
                Integer.class, studentId, examId);

        // Seed 3 student answers with mixed types:
        // Q1: Student answered CORRECTLY (is_correct = true)
        if (!answers1.isEmpty()) {
            jdbcTemplate.update(
                    "INSERT INTO student_answers (answer_content, is_correct, question_id, answer_id, student_exam_id) "
                            + "VALUES (?, ?, ?, ?, ?)",
                    "A", true, 3601, answers1.get(0), studentExamId);
        }

        // Q2: Student answered INCORRECTLY (is_correct = false)
        if (!answers2.isEmpty()) {
            jdbcTemplate.update(
                    "INSERT INTO student_answers (answer_content, is_correct, question_id, answer_id, student_exam_id) "
                            + "VALUES (?, ?, ?, ?, ?)",
                    "Y", false, 3602, answers2.get(1), studentExamId);
        }

        // Q3: Student DID NOT answer (is_correct = null, answer_id = null)
        jdbcTemplate.update(
                "INSERT INTO student_answers (answer_content, is_correct, question_id, answer_id, student_exam_id) "
                        + "VALUES (?, ?, ?, ?, ?)",
                null, null, 3603, null, studentExamId);

        ForceSubmitExamRequest request = new ForceSubmitExamRequest();
        request.setExamId(examId);
        request.setStudentId(studentId);
        request.setViolationType("eye_gaze");

        GradeExamResponse response = examService.forceSubmitExam(request);

        // Assert response
        assertNotNull(response);
        assertEquals(0.0, response.getScore());
        assertEquals(3, response.getTotalQuestions());
        assertEquals(0, response.getCorrectAnswers());
        assertEquals(3, response.getDetails().size());

        // Assert database: student exam updated
        var savedStudentExam = studentExamRepository.findByStudentUserIdAndExamExamId(studentId, examId);
        assertTrue(savedStudentExam.isPresent());
        assertEquals(0.0, savedStudentExam.get().getScore());
        assertEquals(StudentExamStatus.SUBMITTED, savedStudentExam.get().getStatus());
        assertNotNull(savedStudentExam.get().getSubmitTime());

        // Assert database: all answers marked as incorrect
        var savedAnswers = studentAnswerRepository.findByStudentIdAndExamId(studentId, examId);
        assertNotNull(savedAnswers);
        assertEquals(3, savedAnswers.size());

        // All answers must be marked as incorrect (is_correct = false)
        assertTrue(savedAnswers.stream().allMatch(sa -> Boolean.FALSE.equals(sa.getIsCorrect())),
                "All answers should be marked as incorrect after force submit");

        // All answers must have valid studentExam reference
        assertTrue(savedAnswers.stream().allMatch(sa -> sa.getStudentExam() != null),
                "All answers must have valid studentExam reference");

        // Verify specific question answers
        var q1Answer = savedAnswers.stream().filter(sa -> sa.getQuestion().getQuestionId() == 3601).findFirst();
        assertTrue(q1Answer.isPresent(), "Q1 answer should exist");
        assertEquals(false, q1Answer.get().getIsCorrect(), "Q1 (originally correct) should be marked incorrect");

        var q2Answer = savedAnswers.stream().filter(sa -> sa.getQuestion().getQuestionId() == 3602).findFirst();
        assertTrue(q2Answer.isPresent(), "Q2 answer should exist");
        assertEquals(false, q2Answer.get().getIsCorrect(), "Q2 (originally incorrect) should remain incorrect");

        var q3Answer = savedAnswers.stream().filter(sa -> sa.getQuestion().getQuestionId() == 3603).findFirst();
        assertTrue(q3Answer.isPresent(), "Q3 answer should exist");
        assertEquals(false, q3Answer.get().getIsCorrect(), "Q3 (originally unanswered) should be marked incorrect");
    }

    /**
     * Tên Test: Không tìm thấy bài thi theo examId
     * Mục tiêu: Force submit phải báo lỗi khi examId không tồn tại.
     */
    @Test
    void case7_examNotFound_shouldThrowException() {
        ForceSubmitExamRequest request = new ForceSubmitExamRequest();
        request.setExamId(999999);
        request.setStudentId(3010);
        request.setViolationType("eye_gaze");

        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.forceSubmitExam(request));
        assertEquals("Exam not found: 999999", ex.getMessage());
    }
}
