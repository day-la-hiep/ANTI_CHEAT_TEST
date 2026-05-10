package com.example.demo.examOnline.service.impl.exammanagement.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.domain.enums.ExamStatus;
import com.example.demo.examOnline.domain.enums.QuestionType;
import com.example.demo.examOnline.dto.request.CreateExamRequest;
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
import java.util.concurrent.TimeUnit;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/online_exam_platform?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true",
        "spring.datasource.username=root",
        "spring.datasource.password=dnp220598",
        "spring.jpa.hibernate.ddl-auto=update"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ ExamServiceTestHelper.class })
@Transactional
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ExamServiceimplCreateExamTest {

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
    void TC_CE_01_createExam_success_shouldPersistExamAndQuestions() {
        int teacherId = 80101;
        int studentId = 80102;
        int classId = 80103;
        int q1 = 80111;
        int q2 = 80112;
        LocalDateTime now = LocalDateTime.now();

        helper.seedCoreData(teacherId, studentId, classId);
        helper.seedQuestion(new ExamServiceTestHelper.QuestionSeed(
                q1, "Q1 text", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY,
                "Math", teacherId,
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now), null, null, null));
        helper.seedAnswers(q1, List.of(
                new ExamServiceTestHelper.AnswerSeed(q1 * 10 + 1, "A", true),
                new ExamServiceTestHelper.AnswerSeed(q1 * 10 + 2, "B", false)));
        helper.seedQuestion(new ExamServiceTestHelper.QuestionSeed(
                q2, "Q2 text", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.MEDIUM,
                "Math", teacherId,
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now), null, null, null));
        helper.seedAnswers(q2, List.of(
                new ExamServiceTestHelper.AnswerSeed(q2 * 10 + 1, "X", true),
                new ExamServiceTestHelper.AnswerSeed(q2 * 10 + 2, "Y", false)));

        CreateExamRequest request = new CreateExamRequest();
        request.setExamName("TC_CE_01 Exam");
        request.setSubjectName("Math");
        request.setDurationMinutes(60);
        request.setMaxAttempts(1);
        request.setClassName("Class " + classId);
        request.setTeacherId(teacherId);
        request.setStartTime(now.minusHours(1));
        request.setEndTime(now.plusDays(1));
        request.setExamStatus(ExamStatus.PUBLISHED);
        request.setQuestionId(List.of(q1, q2));
        request.setShuffleQuestions(false);
        request.setShuffleAnswers(false);

        assertDoesNotThrow(() -> examService.createExam(request));

        var exams = examRepository.findAll();
        boolean examExists = exams.stream().anyMatch(e -> "TC_CE_01 Exam".equals(e.getExamName()));
        assertTrue(examExists);

        var savedExam = exams.stream().filter(e -> "TC_CE_01 Exam".equals(e.getExamName())).findFirst().orElseThrow();
        var linkedQuestions = examQuestionRepository.getExamQuestion(savedExam.getExamId());
        assertEquals(2, linkedQuestions.size());
        assertTrue(linkedQuestions.containsAll(List.of(q1, q2)));
    }

    @Test
    @Order(2)
    void TC_CE_02_createExam_classNotFound_shouldThrow() {
        int teacherId = 80201;
        int studentId = 80202;
        int classId = 80203;
        helper.seedCoreData(teacherId, studentId, classId);

        CreateExamRequest request = new CreateExamRequest();
        request.setExamName("TC_CE_02 Exam");
        request.setSubjectName("Math");
        request.setDurationMinutes(60);
        request.setMaxAttempts(1);
        request.setClassName("KHONG_TON_TAI");
        request.setTeacherId(teacherId);
        request.setStartTime(LocalDateTime.now().minusHours(1));
        request.setEndTime(LocalDateTime.now().plusDays(1));
        request.setExamStatus(ExamStatus.PUBLISHED);
        request.setQuestionId(List.of());

        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.createExam(request));
        assertTrue(ex.getMessage().contains("Class not found"));

        boolean examExists = examRepository.findAll().stream().anyMatch(e -> "TC_CE_02 Exam".equals(e.getExamName()));
        assertFalse(examExists);
    }

    @Test
    @Order(3)
    void TC_CE_03_createExam_teacherNotFound_shouldThrow() {
        int teacherId = 80301;
        int studentId = 80302;
        int classId = 80303;
        helper.seedCoreData(teacherId, studentId, classId);

        CreateExamRequest request = new CreateExamRequest();
        request.setExamName("TC_CE_03 Exam");
        request.setSubjectName("Math");
        request.setDurationMinutes(60);
        request.setMaxAttempts(1);
        request.setClassName("Class " + classId);
        request.setTeacherId(99999);
        request.setStartTime(LocalDateTime.now().minusHours(1));
        request.setEndTime(LocalDateTime.now().plusDays(1));
        request.setExamStatus(ExamStatus.PUBLISHED);
        request.setQuestionId(List.of());

        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.createExam(request));
        assertTrue(ex.getMessage().contains("Teacher not found"));

        boolean examExists = examRepository.findAll().stream().anyMatch(e -> "TC_CE_03 Exam".equals(e.getExamName()));
        assertFalse(examExists);
    }

    @Test
    @Order(4)
    void TC_CE_04_createExam_emptyQuestionList_shouldCreateExamWithNoQuestions() {
        int teacherId = 80401;
        int studentId = 80402;
        int classId = 80403;
        LocalDateTime now = LocalDateTime.now();
        helper.seedCoreData(teacherId, studentId, classId);

        CreateExamRequest request = new CreateExamRequest();
        request.setExamName("TC_CE_04 Exam");
        request.setSubjectName("Math");
        request.setDurationMinutes(45);
        request.setMaxAttempts(2);
        request.setClassName("Class " + classId);
        request.setTeacherId(teacherId);
        request.setStartTime(now.minusHours(1));
        request.setEndTime(now.plusDays(1));
        request.setExamStatus(ExamStatus.PUBLISHED);
        request.setQuestionId(List.of());
        request.setShuffleQuestions(false);
        request.setShuffleAnswers(false);

        assertDoesNotThrow(() -> examService.createExam(request));

        var savedExam = examRepository.findAll().stream()
                .filter(e -> "TC_CE_04 Exam".equals(e.getExamName()))
                .findFirst();
        assertTrue(savedExam.isPresent());

        var linkedQuestions = examQuestionRepository.getExamQuestion(savedExam.get().getExamId());
        assertEquals(0, linkedQuestions.size());
    }

    @Test
    @Order(5)
    void TC_CE_05_createExam_shuffleConfig_shouldPersistCorrectly() {
        int teacherId = 80501;
        int studentId = 80502;
        int classId = 80503;
        LocalDateTime now = LocalDateTime.now();
        helper.seedCoreData(teacherId, studentId, classId);

        CreateExamRequest request = new CreateExamRequest();
        request.setExamName("TC_CE_05 Exam");
        request.setSubjectName("Physics");
        request.setDurationMinutes(90);
        request.setMaxAttempts(1);
        request.setClassName("Class " + classId);
        request.setTeacherId(teacherId);
        request.setStartTime(now.minusHours(1));
        request.setEndTime(now.plusDays(1));
        request.setQuestionId(List.of());
        request.setShuffleQuestions(true);
        request.setShuffleAnswers(true);

        assertDoesNotThrow(() -> examService.createExam(request));

        var savedExam = examRepository.findAll().stream()
                .filter(e -> "TC_CE_05 Exam".equals(e.getExamName()))
                .findFirst().orElseThrow();
        assertTrue(savedExam.getShuffleQuestions());
        assertTrue(savedExam.getShuffleAnswers());
        assertEquals(90, savedExam.getDurationMinutes());
        assertEquals(1, savedExam.getMaxAttempts());
    }

    @Test
    @Order(6)
    void TC_CE_06_createExam_shouldNotifyStudentsInClass_onceCalled() {
        int teacherId = 80601;
        int studentId = 80602;
        int classId = 80603;
        LocalDateTime now = LocalDateTime.now();
        helper.seedCoreData(teacherId, studentId, classId);

        CreateExamRequest request = new CreateExamRequest();
        request.setExamName("TC_CE_06 Exam");
        request.setSubjectName("Biology");
        request.setDurationMinutes(60);
        request.setMaxAttempts(1);
        request.setClassName("Class " + classId);
        request.setTeacherId(teacherId);
        request.setStartTime(now.minusHours(1));
        request.setEndTime(now.plusDays(1));
        request.setExamStatus(ExamStatus.PUBLISHED);
        request.setQuestionId(List.of());
        request.setShuffleQuestions(false);
        request.setShuffleAnswers(false);

        examService.createExam(request);

        verify(notificationService, times(1))
                .notifyStudentsInClass(
                        eq(classId),
                        anyString(),
                        anyString(),
                        eq(com.example.demo.examOnline.domain.enums.NotificationType.EXAM),
                        eq(teacherId));
    }

    @Test
    @Order(7)
    void TC_CE_07_createExam_shouldAssignCorrectClass() {
        int teacherId = 80701;
        int studentId = 80702;
        int classId = 80703;
        LocalDateTime now = LocalDateTime.now();
        helper.seedCoreData(teacherId, studentId, classId);

        CreateExamRequest request = new CreateExamRequest();
        request.setExamName("TC_CE_07 Exam");
        request.setSubjectName("Chemistry");
        request.setDurationMinutes(60);
        request.setMaxAttempts(1);
        request.setClassName("Class " + classId);
        request.setTeacherId(teacherId);
        request.setStartTime(now.minusHours(1));
        request.setEndTime(now.plusDays(1));
        request.setExamStatus(ExamStatus.PUBLISHED);
        request.setQuestionId(List.of());
        request.setShuffleQuestions(false);
        request.setShuffleAnswers(false);

        assertDoesNotThrow(() -> examService.createExam(request));

        var savedExam = examRepository.findAll().stream()
                .filter(e -> "TC_CE_07 Exam".equals(e.getExamName()))
                .findFirst().orElseThrow();
        assertNotNull(savedExam.getClassEntity());
        assertEquals(classId, savedExam.getClassEntity().getClassId());
        assertEquals(teacherId, savedExam.getTeacher().getUserId());
    }

    @Test
    @Order(8)
    void TC_CE_08_createExam_mixedQuestionIds_shouldPersistOnlyExistingQuestions() {
        int teacherId = 80801;
        int studentId = 80802;
        int classId = 80803;
        int q1 = 80811;
        int missingQuestionId = 899999;
        LocalDateTime now = LocalDateTime.now();

        helper.seedCoreData(teacherId, studentId, classId);
        helper.seedQuestion(new ExamServiceTestHelper.QuestionSeed(
                q1, "Q1 mixed", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY,
                "Math", teacherId,
                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now), null, null, null));
        helper.seedAnswers(q1, List.of(
                new ExamServiceTestHelper.AnswerSeed(q1 * 10 + 1, "A", true),
                new ExamServiceTestHelper.AnswerSeed(q1 * 10 + 2, "B", false)));

        CreateExamRequest request = new CreateExamRequest();
        request.setExamName("TC_CE_08 Exam");
        request.setSubjectName("Math");
        request.setDurationMinutes(60);
        request.setMaxAttempts(1);
        request.setClassName("Class " + classId);
        request.setTeacherId(teacherId);
        request.setStartTime(now.minusHours(1));
        request.setEndTime(now.plusDays(1));
        request.setExamStatus(ExamStatus.PUBLISHED);
        request.setQuestionId(List.of(q1, missingQuestionId));
        request.setShuffleQuestions(false);
        request.setShuffleAnswers(false);

        assertDoesNotThrow(() -> examService.createExam(request));

        var savedExam = examRepository.findAll().stream()
                .filter(e -> "TC_CE_08 Exam".equals(e.getExamName()))
                .findFirst().orElseThrow();
        var linkedQuestions = examQuestionRepository.getExamQuestion(savedExam.getExamId());
        assertEquals(1, linkedQuestions.size());
        assertEquals(q1, linkedQuestions.get(0));
    }

    @Test
    @Order(9)
    void TC_CE_09_createExam_cacheFailure_shouldStillCreateExam() {
        int teacherId = 80901;
        int studentId = 80902;
        int classId = 80903;
        LocalDateTime now = LocalDateTime.now();
        helper.seedCoreData(teacherId, studentId, classId);

        @SuppressWarnings("unchecked")
        RedisTemplate<String, Object> failingRedisTemplate = mock(RedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, Object> valueOps = mock(ValueOperations.class);
        when(failingRedisTemplate.opsForValue()).thenReturn(valueOps);
        doThrow(new RuntimeException("Redis down"))
                .when(valueOps).set(anyString(), any(), anyLong(), any(TimeUnit.class));

        ExamServiceimpl serviceWithFailingCache = new ExamServiceimpl(
                examRepository, classRepository, userRepository, questionRepository,
                examQuestionRepository, examCacheService, studentExamRepository,
                studentAnswerRepository, answerRepository, notificationService, failingRedisTemplate);

        CreateExamRequest request = new CreateExamRequest();
        request.setExamName("TC_CE_09 Exam");
        request.setSubjectName("Math");
        request.setDurationMinutes(60);
        request.setMaxAttempts(1);
        request.setClassName("Class " + classId);
        request.setTeacherId(teacherId);
        request.setStartTime(now.minusHours(1));
        request.setEndTime(now.plusDays(1));
        request.setExamStatus(ExamStatus.PUBLISHED);
        request.setQuestionId(List.of());
        request.setShuffleQuestions(false);
        request.setShuffleAnswers(false);

        assertDoesNotThrow(() -> serviceWithFailingCache.createExam(request));
        boolean examExists = examRepository.findAll().stream().anyMatch(e -> "TC_CE_09 Exam".equals(e.getExamName()));
        assertTrue(examExists);
    }

    @Test
    @Order(10)
    void TC_CE_10_createExam_notificationFailure_shouldStillCreateExam() {
        int teacherId = 81001;
        int studentId = 81002;
        int classId = 81003;
        LocalDateTime now = LocalDateTime.now();
        helper.seedCoreData(teacherId, studentId, classId);

        doThrow(new RuntimeException("Notify down")).when(notificationService)
                .notifyStudentsInClass(eq(classId), anyString(), anyString(),
                        eq(com.example.demo.examOnline.domain.enums.NotificationType.EXAM), eq(teacherId));

        CreateExamRequest request = new CreateExamRequest();
        request.setExamName("TC_CE_10 Exam");
        request.setSubjectName("Math");
        request.setDurationMinutes(60);
        request.setMaxAttempts(1);
        request.setClassName("Class " + classId);
        request.setTeacherId(teacherId);
        request.setStartTime(now.minusHours(1));
        request.setEndTime(now.plusDays(1));
        request.setExamStatus(ExamStatus.PUBLISHED);
        request.setQuestionId(List.of());
        request.setShuffleQuestions(false);
        request.setShuffleAnswers(false);

        assertDoesNotThrow(() -> examService.createExam(request));
        boolean examExists = examRepository.findAll().stream().anyMatch(e -> "TC_CE_10 Exam".equals(e.getExamName()));
        assertTrue(examExists);
    }

    @Test
    @Order(11)
    void TC_CE_11_createExam_nullShuffleFlags_shouldDefaultFalse() {
        int teacherId = 81101;
        int studentId = 81102;
        int classId = 81103;
        LocalDateTime now = LocalDateTime.now();
        helper.seedCoreData(teacherId, studentId, classId);

        CreateExamRequest request = new CreateExamRequest();
        request.setExamName("TC_CE_11 Exam");
        request.setSubjectName("Math");
        request.setDurationMinutes(60);
        request.setMaxAttempts(1);
        request.setClassName("Class " + classId);
        request.setTeacherId(teacherId);
        request.setStartTime(now.minusHours(1));
        request.setEndTime(now.plusDays(1));
        request.setExamStatus(ExamStatus.PUBLISHED);
        request.setQuestionId(List.of());
        request.setShuffleQuestions(null);
        request.setShuffleAnswers(null);

        assertDoesNotThrow(() -> examService.createExam(request));

        var savedExam = examRepository.findAll().stream()
                .filter(e -> "TC_CE_11 Exam".equals(e.getExamName()))
                .findFirst().orElseThrow();
        assertFalse(savedExam.getShuffleQuestions());
        assertFalse(savedExam.getShuffleAnswers());
    }
}
