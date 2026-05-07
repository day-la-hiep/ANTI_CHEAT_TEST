package com.example.demo.examOnline.service.impl.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;

import com.example.demo.examOnline.domain.Answer;
import com.example.demo.examOnline.domain.Classes;
import com.example.demo.examOnline.domain.Exam;
import com.example.demo.examOnline.domain.QuestionsBank;
import com.example.demo.examOnline.domain.User;
import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.domain.enums.QuestionType;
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

/**
 * Bộ Unit Test rà soát tính toàn vẹn dữ liệu khi tạo Snapshot cho đề thi.
 * Tuân thủ Source of Truth: test_cases_hiep.md
 */
@ExtendWith(MockitoExtension.class)
class ExamServiceimplGetOrBuildExamSnapshot {

    @Mock
    private ExamRepository examRepository;
    @Mock
    private ExamCacheService examCacheService;
    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private ExamQuestionRepository examQuestionRepository;
    @Mock
    private StudentExamRepository studentExamRepository;
    @Mock
    private StudentAnswerRepository studentAnswerRepository;
    @Mock
    private AnswerRepository answerRepository;
    @Mock
    private ClassRepository classRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private RedisTemplate<String, Object> redisTemplateForgotPassword;

    @InjectMocks
    private ExamServiceimpl examService;

    /**
     * Tên Test: Mã đề thi null
     * Input: examId = null.
     */
    @Test

    void case0_examIdNull() {
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.getOrBuildExamSnapshot(null));

        assertEquals("examId is null", ex.getMessage());
    }

    /**
     * Tên Test: Kiểm tra đề thi không tồn tại
     * Input: examId = 999.
     */
    @Test

    void case1_examNotFound() {
        when(examCacheService.getExam(999)).thenReturn(null);
        when(examRepository.findById(999)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.getOrBuildExamSnapshot(999));

        assertEquals("Exam not found: 999", ex.getMessage());
    }

    /**
     * Tên Test: Kiểm tra thời gian thi null
     */
    @Test

    @SuppressWarnings("null")
    void case2_durationMinutesNull() {
        Exam exam = buildValidExam();
        exam.setDurationMinutes(null);
        QuestionsBank question = buildValidQuestion();
        stubCacheMissFlow(1, exam, List.of(question));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.getOrBuildExamSnapshot(1));

        assertEquals("Duration minutes not found", ex.getMessage());
    }

    /**
     * Tên Test: Kiểm tra thông tin lớp null
     */
    @Test

    @SuppressWarnings("null")
    void case3_classEntityNull() {
        Exam exam = buildValidExam();
        exam.setClassEntity(null);
        QuestionsBank question = buildValidQuestion();
        stubCacheMissFlow(1, exam, List.of(question));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.getOrBuildExamSnapshot(1));

        assertEquals("Class information not found", ex.getMessage());
    }

    /**
     * Tên Test: Kiểm tra thông tin GV null
     */
    @Test

    @SuppressWarnings("null")
    void case4_examTeacherNull() {
        Exam exam = buildValidExam();
        exam.setTeacher(null);
        QuestionsBank question = buildValidQuestion();
        stubCacheMissFlow(1, exam, List.of(question));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.getOrBuildExamSnapshot(1));

        assertEquals("Exam teacher not found", ex.getMessage());
    }

    /**
     * Tên Test: Kiểm tra khoảng thời gian sai
     */
    @Test

    @SuppressWarnings("null")
    void case5_invalidTimeRange() {
        Exam exam = buildValidExam();
        LocalDateTime now = LocalDateTime.now();
        exam.setStartTime(now.plusHours(2));
        exam.setEndTime(now.plusHours(1));

        QuestionsBank question = buildValidQuestion();
        stubCacheMissFlow(1, exam, List.of(question));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.getOrBuildExamSnapshot(1));

        assertEquals("Invalid exam time range", ex.getMessage());
    }

    /**
     * Tên Test: Kiểm tra loại câu hỏi null
     */
    @Test

    @SuppressWarnings("null")
    void case6_questionTypeNull() {
        Exam exam = buildValidExam();
        QuestionsBank question = buildValidQuestion();
        question.setQuestionType(null);
        stubCacheMissFlow(1, exam, List.of(question));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.getOrBuildExamSnapshot(1));

        assertEquals("Question type not found", ex.getMessage());
    }

    /**
     * Tên Test: Kiểm tra mức độ khó null
     */
    @Test

    @SuppressWarnings("null")
    void case7_difficultyLevelNull() {
        Exam exam = buildValidExam();
        QuestionsBank question = buildValidQuestion();
        question.setDifficultyLevel(null);
        stubCacheMissFlow(1, exam, List.of(question));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.getOrBuildExamSnapshot(1));

        assertEquals("Difficulty level not found", ex.getMessage());
    }

    /**
     * Tên Test: Kiểm tra tính đúng sai null
     */
    @Test

    @SuppressWarnings("null")
    void case8_answerCorrectnessNull() {
        Exam exam = buildValidExam();
        QuestionsBank question = buildValidQuestion();
        question.setAnswers(List.of(buildAnswer(101, "Option A", null)));
        stubCacheMissFlow(1, exam, List.of(question));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.getOrBuildExamSnapshot(1));

        assertEquals("Answer correctness not found", ex.getMessage());
    }

    /**
     * Tên Test: Kiểm tra đề không câu hỏi
     */
    @Test

    void case9_noQuestions() {
        Exam exam = buildValidExam();
        stubCacheMissFlow(1, exam, List.of());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.getOrBuildExamSnapshot(1));

        assertEquals("Exam must have at least one question", ex.getMessage());
    }

    /**
     * Tên Test: Kiểm tra câu hỏi không đáp án
     */
    @Test

    void case10_noAnswers() {
        Exam exam = buildValidExam();
        QuestionsBank question = buildValidQuestion();
        question.setAnswers(new java.util.ArrayList<>());
        stubCacheMissFlow(1, exam, List.of(question));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.getOrBuildExamSnapshot(1));

        assertEquals("Question must have at least one answer", ex.getMessage());
    }

    /**
     * Tên Test: Thiếu đáp án đúng
     * Business Rule: Mỗi câu phải có ÍT NHẤT 01 đáp án đúng.
     */
    @Test

    void case11_noCorrectAnswer() {
        Exam exam = buildValidExam();
        QuestionsBank question = buildValidQuestion();
        // Tất cả đáp án đều SAI
        question.setAnswers(List.of(buildAnswer(201, "Wrong Option", false)));
        stubCacheMissFlow(1, exam, List.of(question));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.getOrBuildExamSnapshot(1));

        assertEquals("Question must have at least one correct answer", ex.getMessage());
    }

    /**
     * Tên Test: Snapshot thành công
     */
    @Test
    void case12_successBuildSnapshot() {
        Exam exam = buildValidExam();
        QuestionsBank question = buildValidQuestion();
        stubCacheMissFlow(1, exam, List.of(question));

        com.example.demo.examOnline.dto.cache.ExamSnapshot snapshot = examService.getOrBuildExamSnapshot(1);

        assertNotNull(snapshot);
        assertEquals(1, snapshot.getExamId());
        assertEquals("Final Exam", snapshot.getExamName());
        assertEquals("Math", snapshot.getSubjectName());
        assertEquals(60, snapshot.getDurationMinutes());
        assertEquals(1, snapshot.getMaxAttempts());
        assertEquals("Class 10A", snapshot.getClassName());
        assertEquals("Teacher Name", snapshot.getTeacherName());
        assertNotNull(snapshot.getStartTime());
        assertNotNull(snapshot.getEndTime());
        assertTrue(snapshot.getShuffleQuestions());
        assertTrue(snapshot.getShuffleAnswers());

        // Kiểm tra câu hỏi
        assertEquals(1, snapshot.getQuestions().size());
        var qSnapshot = snapshot.getQuestions().get(0);
        assertEquals(11, qSnapshot.getQuestionId());
        assertEquals("What is 2 + 2?", qSnapshot.getQuestionText());
        assertEquals("MULTIPLE_CHOICE", qSnapshot.getQuestionType().name());
        assertEquals("HARD", qSnapshot.getDifficultyLevel().name());
        assertEquals("Math", qSnapshot.getSubjectName());
        assertEquals("Question Teacher", qSnapshot.getTeacherName());

        // Kiểm tra đáp án
        assertEquals(1, qSnapshot.getAnswers().size());
        var aSnapshot = qSnapshot.getAnswers().get(0);
        assertEquals(101, aSnapshot.getAnswerId());
        assertEquals("4", aSnapshot.getAnswerText());
        assertTrue(aSnapshot.isCorrect());
    }

    /**
     * Tên Test: Truy xuất từ Cache
     */
    @Test
    void case13_cacheHit() {
        com.example.demo.examOnline.dto.cache.ExamSnapshot cached = com.example.demo.examOnline.dto.cache.ExamSnapshot.builder()
                .examId(1)
                .examName("Cached Exam")
                .subjectName("Math")
                .durationMinutes(60)
                .maxAttempts(1)
                .className("Class 10A")
                .teacherName("Cached Teacher")
                .startTime(LocalDateTime.now())
                .endTime(LocalDateTime.now().plusHours(2))
                .shuffleQuestions(true)
                .shuffleAnswers(true)
                .questions(new java.util.ArrayList<>())
                .build();
        when(examCacheService.getExam(1)).thenReturn(cached);

        com.example.demo.examOnline.dto.cache.ExamSnapshot result = examService.getOrBuildExamSnapshot(1);

        assertNotNull(result);
        assertEquals("Cached Exam", result.getExamName());
        assertEquals("Cached Teacher", result.getTeacherName());
        assertEquals("Class 10A", result.getClassName());
        assertEquals("Math", result.getSubjectName());
        assertTrue(result.getShuffleQuestions());
        verifyNoInteractions(examRepository);
    }


    private void stubCacheMissFlow(Integer examId, Exam exam, List<QuestionsBank> questions) {
        lenient().when(examCacheService.getExam(examId)).thenReturn(null);
        lenient().when(examRepository.findById(examId)).thenReturn(Optional.of(exam));
        
        List<Integer> questionIds = questions.stream().map(QuestionsBank::getQuestionId).toList();
        lenient().when(examQuestionRepository.getExamQuestion(examId)).thenReturn(questionIds);
        lenient().when(questionRepository.findAllById(questionIds)).thenReturn(questions);
    }

    private Exam buildValidExam() {
        return Exam.builder()
                .examId(1)
                .examName("Final Exam")
                .subjectName("Math")
                .durationMinutes(60)
                .maxAttempts(1)
                .shuffleQuestions(true)
                .shuffleAnswers(true)
                .classEntity(Classes.builder().classId(10).className("Class 10A").build())
                .teacher(User.builder().userId(20).fullName("Teacher Name").build())
                .startTime(LocalDateTime.now().plusHours(1))
                .endTime(LocalDateTime.now().plusHours(2))
                .build();
    }


    private QuestionsBank buildValidQuestion() {
        return QuestionsBank.builder()
                .questionId(11)
                .questionText("What is 2 + 2?")
                .questionType(QuestionType.MULTIPLE_CHOICE)
                .difficultyLevel(DifficultyLevel.HARD)
                .subjectName("Math")
                .teacher(User.builder().userId(30).fullName("Question Teacher").build())
                .answers(List.of(buildAnswer(101, "4", true)))
                .build();
    }

    private Answer buildAnswer(Integer answerId, String answerText, Boolean isCorrect) {
        return Answer.builder()
                .answerId(answerId)
                .answerText(answerText)
                .isCorrect(isCorrect)
                .build();
    }
}
