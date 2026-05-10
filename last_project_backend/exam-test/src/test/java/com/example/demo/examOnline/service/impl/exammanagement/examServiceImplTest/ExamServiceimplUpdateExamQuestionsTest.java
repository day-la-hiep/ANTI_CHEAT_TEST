package com.example.demo.examOnline.service.impl.exammanagement.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.examOnline.domain.Exam;
import com.example.demo.examOnline.domain.ExamQuestion;
import com.example.demo.examOnline.domain.QuestionsBank;
import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.domain.enums.QuestionType;
import com.example.demo.examOnline.dto.cache.ExamSnapshot;
import com.example.demo.examOnline.dto.request.UpdateExamQuestionsRequest;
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
class ExamServiceimplUpdateExamQuestionsTest {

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
    private ValueOperations<String, Object> valueOperations;
    private ExamServiceimpl examService;

    @BeforeEach
    void setUp() {
        examCacheService = mock(ExamCacheService.class);
        notificationService = mock(NotificationService.class);
        redisTemplate = mock(RedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        examService = new ExamServiceimpl(
                examRepository, classRepository, userRepository, questionRepository,
                examQuestionRepository, examCacheService, studentExamRepository,
                studentAnswerRepository, answerRepository, notificationService, redisTemplate);
    }

    @Test
    @Order(1)
    void TC_UEQ_01_updateExamQuestions_success_shouldReplaceQuestionLinksAndRefreshCache() {
        int teacherId = 91101;
        int studentId = 91102;
        int classId = 91103;
        int examId = 91104;
        int oldQ1 = 91111;
        int oldQ2 = 91112;
        int newQ1 = 91113;
        int newQ2 = 91114;
        int newQ3 = 91115;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.plusHours(3));
        seedQuestionWithAnswers(oldQ1, teacherId, DifficultyLevel.EASY, now.minusHours(5), now.minusHours(4));
        seedQuestionWithAnswers(oldQ2, teacherId, DifficultyLevel.MEDIUM, now.minusHours(5), now.minusHours(4));
        seedQuestionWithAnswers(newQ1, teacherId, DifficultyLevel.EASY, now.minusHours(3), now.minusHours(2));
        seedQuestionWithAnswers(newQ2, teacherId, DifficultyLevel.MEDIUM, now.minusHours(3), now.minusHours(2));
        seedQuestionWithAnswers(newQ3, teacherId, DifficultyLevel.HARD, now.minusHours(3), now.minusHours(2));
        seedExamQuestionLinks(examId, List.of(oldQ1, oldQ2));

        UpdateExamQuestionsRequest request = requestOf(List.of(newQ1, newQ2, newQ3));

        assertDoesNotThrow(() -> examService.updateExamQuestions(examId, request));

        List<Integer> linkedQuestions = examQuestionRepository.getExamQuestion(examId);
        assertEquals(3, linkedQuestions.size());
        assertEquals(List.of(newQ1, newQ2, newQ3), linkedQuestions);
        assertTrue(!linkedQuestions.contains(oldQ1));
        assertTrue(!linkedQuestions.contains(oldQ2));

        verify(examCacheService, times(1)).evictExam(examId);

        ArgumentCaptor<ExamSnapshot> snapshotCaptor = ArgumentCaptor.forClass(ExamSnapshot.class);
        verify(valueOperations, times(1)).set(eq(String.valueOf(examId)), snapshotCaptor.capture(), anyLong(),
                eq(TimeUnit.MINUTES));

        ExamSnapshot snapshot = snapshotCaptor.getValue();
        assertNotNull(snapshot);
        assertEquals(Integer.valueOf(examId), snapshot.getExamId());
        assertEquals(3, snapshot.getQuestions().size());
    }

    @Test
    @Order(2)
    void TC_UEQ_02_updateExamQuestions_examNotFound_shouldThrow() {
        int examId = 91204;
        UpdateExamQuestionsRequest request = requestOf(List.of(91213, 91214));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.updateExamQuestions(examId, request));
        assertTrue(ex.getMessage().contains("Exam not found: " + examId));
    }

    @Test
    @Order(3)
    void TC_UEQ_03_updateExamQuestions_nullQuestionList_shouldThrow() {
        UpdateExamQuestionsRequest request = new UpdateExamQuestionsRequest();
        request.setQuestionIds(null);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> examService.updateExamQuestions(91304, request));
        assertEquals("Question list cannot be empty", ex.getMessage());
    }

    @Test
    @Order(4)
    void TC_UEQ_04_updateExamQuestions_emptyQuestionList_shouldThrow() {
        UpdateExamQuestionsRequest request = requestOf(List.of());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> examService.updateExamQuestions(91404, request));
        assertEquals("Question list cannot be empty", ex.getMessage());
    }

    @Test
    @Order(5)
    void TC_UEQ_05_updateExamQuestions_someQuestionNotExist_shouldThrowAndKeepOldLinks() {
        int teacherId = 91501;
        int studentId = 91502;
        int classId = 91503;
        int examId = 91504;
        int oldQ1 = 91511;
        int oldQ2 = 91512;
        int existsQ = 91513;
        int missingQ = 9999999;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.plusHours(2));
        seedQuestionWithAnswers(oldQ1, teacherId, DifficultyLevel.EASY, now.minusHours(4), now.minusHours(3));
        seedQuestionWithAnswers(oldQ2, teacherId, DifficultyLevel.MEDIUM, now.minusHours(4), now.minusHours(3));
        seedQuestionWithAnswers(existsQ, teacherId, DifficultyLevel.HARD, now.minusHours(2), now.minusHours(1));
        seedExamQuestionLinks(examId, List.of(oldQ1, oldQ2));

        UpdateExamQuestionsRequest request = requestOf(List.of(existsQ, missingQ));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.updateExamQuestions(examId, request));
        assertEquals("Some questions do not exist", ex.getMessage());

        List<Integer> linkedQuestions = examQuestionRepository.getExamQuestion(examId);
        assertEquals(List.of(oldQ1, oldQ2), linkedQuestions);
    }

    @Test
    @Order(6)
    void TC_UEQ_06_updateExamQuestions_duplicateQuestionIds_shouldThrowByCurrentLogic() {
        int teacherId = 91601;
        int studentId = 91602;
        int classId = 91603;
        int examId = 91604;
        int oldQ = 91611;
        int duplicateQ = 91612;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.plusHours(2));
        seedQuestionWithAnswers(oldQ, teacherId, DifficultyLevel.EASY, now.minusHours(4), now.minusHours(3));
        seedQuestionWithAnswers(duplicateQ, teacherId, DifficultyLevel.HARD, now.minusHours(2), now.minusHours(1));
        seedExamQuestionLinks(examId, List.of(oldQ));

        UpdateExamQuestionsRequest request = requestOf(List.of(duplicateQ, duplicateQ));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.updateExamQuestions(examId, request));
        assertEquals("Some questions do not exist", ex.getMessage());

        List<Integer> linkedQuestions = examQuestionRepository.getExamQuestion(examId);
        assertEquals(List.of(oldQ), linkedQuestions);
    }

    @Test
    @Order(7)
    void TC_UEQ_07_updateExamQuestions_noOldLinks_shouldInsertNewLinks() {
        int teacherId = 91701;
        int studentId = 91702;
        int classId = 91703;
        int examId = 91704;
        int q1 = 91711;
        int q2 = 91712;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.plusHours(2));
        seedQuestionWithAnswers(q1, teacherId, DifficultyLevel.EASY, now.minusHours(4), now.minusHours(3));
        seedQuestionWithAnswers(q2, teacherId, DifficultyLevel.MEDIUM, now.minusHours(4), now.minusHours(3));

        UpdateExamQuestionsRequest request = requestOf(List.of(q1, q2));
        assertDoesNotThrow(() -> examService.updateExamQuestions(examId, request));

        List<Integer> linkedQuestions = examQuestionRepository.getExamQuestion(examId);
        assertEquals(List.of(q1, q2), linkedQuestions);
    }

    @Test
    @Order(8)
    void TC_UEQ_08_updateExamQuestions_singleQuestion_shouldPersistExactlyOneLink() {
        int teacherId = 91801;
        int studentId = 91802;
        int classId = 91803;
        int examId = 91804;
        int oldQ1 = 91811;
        int oldQ2 = 91812;
        int newQ = 91813;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.plusHours(2));
        seedQuestionWithAnswers(oldQ1, teacherId, DifficultyLevel.EASY, now.minusHours(4), now.minusHours(3));
        seedQuestionWithAnswers(oldQ2, teacherId, DifficultyLevel.MEDIUM, now.minusHours(4), now.minusHours(3));
        seedQuestionWithAnswers(newQ, teacherId, DifficultyLevel.HARD, now.minusHours(2), now.minusHours(1));
        seedExamQuestionLinks(examId, List.of(oldQ1, oldQ2));

        UpdateExamQuestionsRequest request = requestOf(List.of(newQ));
        assertDoesNotThrow(() -> examService.updateExamQuestions(examId, request));

        List<Integer> linkedQuestions = examQuestionRepository.getExamQuestion(examId);
        assertEquals(1, linkedQuestions.size());
        assertEquals(List.of(newQ), linkedQuestions);
    }

    @Test
    @Order(9)
    void TC_UEQ_09_updateExamQuestions_evictCacheFail_shouldThrowAndNotWriteRedis() {
        int teacherId = 91901;
        int studentId = 91902;
        int classId = 91903;
        int examId = 91904;
        int oldQ = 91911;
        int newQ1 = 91912;
        int newQ2 = 91913;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.plusHours(2));
        seedQuestionWithAnswers(oldQ, teacherId, DifficultyLevel.EASY, now.minusHours(4), now.minusHours(3));
        seedQuestionWithAnswers(newQ1, teacherId, DifficultyLevel.MEDIUM, now.minusHours(2), now.minusHours(1));
        seedQuestionWithAnswers(newQ2, teacherId, DifficultyLevel.HARD, now.minusHours(2), now.minusHours(1));
        seedExamQuestionLinks(examId, List.of(oldQ));

        doThrow(new RuntimeException("Evict cache failed")).when(examCacheService).evictExam(examId);
        UpdateExamQuestionsRequest request = requestOf(List.of(newQ1, newQ2));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.updateExamQuestions(examId, request));
        assertEquals("Evict cache failed", ex.getMessage());

        List<Integer> linkedQuestions = examQuestionRepository.getExamQuestion(examId);
        assertEquals(List.of(newQ1, newQ2), linkedQuestions);
        verify(valueOperations, never()).set(any(), any(), anyLong(), any());
    }

    @Test
    @Order(10)
    void TC_UEQ_10_updateExamQuestions_redisWriteFail_shouldThrowAfterDbUpdate() {
        int teacherId = 92001;
        int studentId = 92002;
        int classId = 92003;
        int examId = 92004;
        int oldQ = 92011;
        int newQ1 = 92012;
        int newQ2 = 92013;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.plusHours(2));
        seedQuestionWithAnswers(oldQ, teacherId, DifficultyLevel.EASY, now.minusHours(4), now.minusHours(3));
        seedQuestionWithAnswers(newQ1, teacherId, DifficultyLevel.MEDIUM, now.minusHours(2), now.minusHours(1));
        seedQuestionWithAnswers(newQ2, teacherId, DifficultyLevel.HARD, now.minusHours(2), now.minusHours(1));
        seedExamQuestionLinks(examId, List.of(oldQ));

        doThrow(new RuntimeException("Redis write failed")).when(valueOperations)
                .set(eq(String.valueOf(examId)), any(ExamSnapshot.class), anyLong(), eq(TimeUnit.MINUTES));

        UpdateExamQuestionsRequest request = requestOf(List.of(newQ1, newQ2));
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.updateExamQuestions(examId, request));
        assertEquals("Redis write failed", ex.getMessage());

        List<Integer> linkedQuestions = examQuestionRepository.getExamQuestion(examId);
        assertEquals(List.of(newQ1, newQ2), linkedQuestions);
        verify(examCacheService, times(1)).evictExam(examId);
    }

    @Test
    @Order(11)
    void TC_UEQ_11_updateExamQuestions_unsortedIds_shouldPersistAndReadBackSorted() {
        int teacherId = 92101;
        int studentId = 92102;
        int classId = 92103;
        int examId = 92104;
        int q1 = 92111;
        int q2 = 92112;
        int q3 = 92113;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.plusHours(2));
        seedQuestionWithAnswers(q1, teacherId, DifficultyLevel.EASY, now.minusHours(4), now.minusHours(3));
        seedQuestionWithAnswers(q2, teacherId, DifficultyLevel.MEDIUM, now.minusHours(4), now.minusHours(3));
        seedQuestionWithAnswers(q3, teacherId, DifficultyLevel.HARD, now.minusHours(4), now.minusHours(3));

        UpdateExamQuestionsRequest request = requestOf(List.of(q3, q1, q2));
        assertDoesNotThrow(() -> examService.updateExamQuestions(examId, request));

        List<Integer> linkedQuestions = examQuestionRepository.getExamQuestion(examId);
        assertEquals(List.of(q1, q2, q3), linkedQuestions);
    }

    @Test
    @Order(12)
    void TC_UEQ_12_updateExamQuestions_endTimePast_shouldCallRedisWithNegativeOrZeroTtl() {
        int teacherId = 92201;
        int studentId = 92202;
        int classId = 92203;
        int examId = 92204;
        int q1 = 92211;
        int q2 = 92212;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.minusMinutes(20));
        seedQuestionWithAnswers(q1, teacherId, DifficultyLevel.EASY, now.minusHours(4), now.minusHours(3));
        seedQuestionWithAnswers(q2, teacherId, DifficultyLevel.MEDIUM, now.minusHours(4), now.minusHours(3));

        UpdateExamQuestionsRequest request = requestOf(List.of(q1, q2));
        assertDoesNotThrow(() -> examService.updateExamQuestions(examId, request));

        ArgumentCaptor<Long> ttlCaptor = ArgumentCaptor.forClass(Long.class);
        verify(valueOperations, times(1)).set(eq(String.valueOf(examId)), any(ExamSnapshot.class), ttlCaptor.capture(),
                eq(TimeUnit.MINUTES));

        Long ttl = ttlCaptor.getValue();
        assertNotNull(ttl);
        assertTrue(ttl <= 0);
    }

    private UpdateExamQuestionsRequest requestOf(List<Integer> questionIds) {
        UpdateExamQuestionsRequest request = new UpdateExamQuestionsRequest();
        request.setQuestionIds(questionIds);
        return request;
    }

    private void seedCoreExamData(int teacherId, int studentId, int classId, int examId, LocalDateTime endTime) {
        LocalDateTime now = LocalDateTime.now();
        helper.seedCoreData(teacherId, studentId, classId);
        helper.seedExam(new ExamServiceTestHelper.ExamSeed(
                examId,
                "UEQ Exam " + examId,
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
