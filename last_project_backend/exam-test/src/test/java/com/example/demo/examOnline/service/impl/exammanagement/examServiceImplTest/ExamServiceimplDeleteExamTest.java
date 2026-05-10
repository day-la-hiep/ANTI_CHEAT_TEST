package com.example.demo.examOnline.service.impl.exammanagement.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.examOnline.domain.Exam;
import com.example.demo.examOnline.domain.ExamQuestion;
import com.example.demo.examOnline.domain.QuestionsBank;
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

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/online_exam_platform?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true",
        "spring.datasource.username=root",
        "spring.datasource.password=dnp220598",
        "spring.jpa.hibernate.ddl-auto=update",
        "spring.jpa.properties.hibernate.enable_lazy_load_no_trans=true"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ ExamServiceTestHelper.class })
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ExamServiceimplDeleteExamTest {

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
    private ExamServiceTestHelper helper;

    private ExamCacheService examCacheService;
    private NotificationService notificationService;
    private RedisTemplate<String, Object> redisTemplate;
    private ExamServiceimpl examService;

    @BeforeEach
    void setUp() {
        examCacheService = mock(ExamCacheService.class);
        notificationService = mock(NotificationService.class);
        redisTemplate = mock(RedisTemplate.class);

        examService = new ExamServiceimpl(
                examRepository, classRepository, userRepository, questionRepository,
                examQuestionRepository, examCacheService, studentExamRepository,
                studentAnswerRepository, answerRepository, notificationService, redisTemplate);
    }

    @Test
    @Order(1)
    void TC_DE_01_deleteExam_success_shouldDeleteExamAndQuestionLinks() {
        int teacherId = 97101;
        int studentId = 97102;
        int classId = 97103;
        int examId = 97104;
        int q1 = 97111;
        int q2 = 97112;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.plusHours(3));
        seedQuestionWithAnswers(q1, teacherId, DifficultyLevel.EASY, now.minusHours(4), now.minusHours(3));
        seedQuestionWithAnswers(q2, teacherId, DifficultyLevel.MEDIUM, now.minusHours(4), now.minusHours(3));
        seedExamQuestionLinks(examId, List.of(q1, q2));

        assertEquals(2, examQuestionRepository.getExamQuestion(examId).size());
        assertTrue(examRepository.findById(examId).isPresent());

        assertDoesNotThrow(() -> examService.deleteExam(examId));

        assertTrue(examRepository.findById(examId).isEmpty());
        assertEquals(0, examQuestionRepository.getExamQuestion(examId).size());
        verify(examCacheService, times(1)).evictExam(examId);
    }

    @Test
    @Order(2)
    void TC_DE_02_deleteExam_examNotFound_shouldThrowAndNotEvictCache() {
        int missingExamId = 97204;

        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.deleteExam(missingExamId));
        assertTrue(ex.getMessage().contains("Kh"));
        verify(examCacheService, never()).evictExam(missingExamId);
    }

    @Test
    @Order(3)
    void TC_DE_03_deleteExam_cacheEvictFails_shouldThrowButExamAlreadyDeleted() {
        int teacherId = 97301;
        int studentId = 97302;
        int classId = 97303;
        int examId = 97304;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.plusHours(3));
        doThrow(new RuntimeException("Evict failed")).when(examCacheService).evictExam(examId);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.deleteExam(examId));
        assertEquals("Evict failed", ex.getMessage());
        assertTrue(examRepository.findById(examId).isEmpty());
    }

    @Test
    @Order(4)
    void TC_DE_04_deleteExam_examWithoutQuestions_shouldStillDeleteSuccessfully() {
        int teacherId = 97401;
        int studentId = 97402;
        int classId = 97403;
        int examId = 97404;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.plusHours(3));
        assertEquals(0, examQuestionRepository.getExamQuestion(examId).size());

        assertDoesNotThrow(() -> examService.deleteExam(examId));
        assertTrue(examRepository.findById(examId).isEmpty());
        verify(examCacheService, times(1)).evictExam(examId);
    }

    @Test
    @Order(5)
    void TC_DE_05_deleteExam_deleteTwice_secondTimeShouldThrow() {
        int teacherId = 97501;
        int studentId = 97502;
        int classId = 97503;
        int examId = 97504;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.plusHours(3));

        assertDoesNotThrow(() -> examService.deleteExam(examId));
        assertTrue(examRepository.findById(examId).isEmpty());

        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.deleteExam(examId));
        assertFalse(ex.getMessage().isBlank());
    }

    @Test
    @Order(6)
    void TC_DE_06_deleteExam_shouldNotAffectOtherExams() {
        int teacherId = 97601;
        int studentId = 97602;
        int classId = 97603;
        int examIdA = 97604;
        int examIdB = 97605;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examIdA, now.plusHours(2));
        helper.seedExam(new ExamServiceTestHelper.ExamSeed(
                examIdB,
                "DE Exam " + examIdB,
                "Math",
                60,
                10.0,
                Timestamp.valueOf(now.minusHours(1)),
                Timestamp.valueOf(now.plusHours(2)),
                false,
                false,
                1,
                "PUBLISHED",
                Timestamp.valueOf(now.minusDays(1)),
                Timestamp.valueOf(now.minusHours(1)),
                classId,
                teacherId));

        assertDoesNotThrow(() -> examService.deleteExam(examIdA));

        assertTrue(examRepository.findById(examIdA).isEmpty());
        assertTrue(examRepository.findById(examIdB).isPresent());
    }

    private void seedCoreExamData(int teacherId, int studentId, int classId, int examId, LocalDateTime endTime) {
        LocalDateTime now = LocalDateTime.now();
        helper.seedCoreData(teacherId, studentId, classId);
        helper.seedExam(new ExamServiceTestHelper.ExamSeed(
                examId,
                "DE Exam " + examId,
                "Math",
                60,
                10.0,
                Timestamp.valueOf(now.minusHours(1)),
                Timestamp.valueOf(endTime),
                false,
                false,
                1,
                "PUBLISHED",
                Timestamp.valueOf(now.minusDays(1)),
                Timestamp.valueOf(now.minusHours(1)),
                classId,
                teacherId));
    }

    private void seedQuestionWithAnswers(
            int questionId,
            int teacherId,
            DifficultyLevel difficultyLevel,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        helper.seedQuestion(new ExamServiceTestHelper.QuestionSeed(
                questionId,
                "Question " + questionId,
                QuestionType.MULTIPLE_CHOICE,
                difficultyLevel,
                "Math",
                teacherId,
                Timestamp.valueOf(createdAt),
                Timestamp.valueOf(updatedAt),
                null,
                null,
                null));

        helper.seedAnswers(questionId, List.of(
                new ExamServiceTestHelper.AnswerSeed(questionId * 10 + 1, "Option A", true),
                new ExamServiceTestHelper.AnswerSeed(questionId * 10 + 2, "Option B", false)));
    }

    private void seedExamQuestionLinks(int examId, List<Integer> questionIds) {
        Exam exam = examRepository.findById(examId).orElseThrow();
        List<QuestionsBank> questions = questionRepository.findAllById(questionIds);
        List<ExamQuestion> examQuestions = questions.stream()
                .map(question -> new ExamQuestion(exam, question))
                .toList();
        examQuestionRepository.saveAll(examQuestions);
    }
}
