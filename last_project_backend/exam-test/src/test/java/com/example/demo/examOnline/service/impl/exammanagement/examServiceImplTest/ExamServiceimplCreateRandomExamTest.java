package com.example.demo.examOnline.service.impl.exammanagement.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.domain.enums.ExamStatus;
import com.example.demo.examOnline.domain.enums.QuestionType;
import com.example.demo.examOnline.dto.request.CreateRandomExamRequest;
import com.example.demo.examOnline.dto.response.RandomExamResponse;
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
class ExamServiceimplCreateRandomExamTest {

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
    void TC_CRE_01_createRandomExam_success_shouldPersistAndMatchDifficultyDistribution() {
        int teacherId = 93101;
        int studentId = 93102;
        int classId = 93103;
        LocalDateTime now = LocalDateTime.now();

        helper.seedCoreData(teacherId, studentId, classId);
        seedQuestionWithAnswers(93111, teacherId, DifficultyLevel.EASY, now.minusDays(2), now.minusDays(1));
        seedQuestionWithAnswers(93112, teacherId, DifficultyLevel.EASY, now.minusDays(2), now.minusDays(1));
        seedQuestionWithAnswers(93113, teacherId, DifficultyLevel.MEDIUM, now.minusDays(2), now.minusDays(1));
        seedQuestionWithAnswers(93114, teacherId, DifficultyLevel.MEDIUM, now.minusDays(2), now.minusDays(1));
        seedQuestionWithAnswers(93115, teacherId, DifficultyLevel.HARD, now.minusDays(2), now.minusDays(1));

        CreateRandomExamRequest request = baseRequest("TC_CRE_01 Exam", teacherId, classId, now);
        request.setEasyQuestionCount(2);
        request.setMediumQuestionCount(2);
        request.setHardQuestionCount(1);
        request.setTotalQuestions(5);

        RandomExamResponse response = examService.createRandomExam(request);

        assertNotNull(response);
        assertNotNull(response.getExamId());
        assertEquals("TC_CRE_01 Exam", response.getExamName());
        assertEquals(5, response.getQuestions().size());
        assertEquals(2, response.getQuestions().stream().filter(q -> q.getDifficultyLevel() == DifficultyLevel.EASY).count());
        assertEquals(2, response.getQuestions().stream().filter(q -> q.getDifficultyLevel() == DifficultyLevel.MEDIUM).count());
        assertEquals(1, response.getQuestions().stream().filter(q -> q.getDifficultyLevel() == DifficultyLevel.HARD).count());
        assertEquals(5,
                response.getQuestions().stream().map(RandomExamResponse.QuestionSummary::getQuestionId).distinct().count());

        boolean examExists = examRepository.findAll().stream().anyMatch(e -> "TC_CRE_01 Exam".equals(e.getExamName()));
        assertTrue(examExists);
    }

    @Test
    @Order(2)
    void TC_CRE_02_createRandomExam_negativeCount_shouldThrow() {
        CreateRandomExamRequest request = new CreateRandomExamRequest();
        request.setEasyQuestionCount(-1);
        request.setMediumQuestionCount(0);
        request.setHardQuestionCount(0);
        request.setTotalQuestions(-1);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> examService.createRandomExam(request));
        assertEquals("Question counts cannot be negative", ex.getMessage());
    }

    @Test
    @Order(3)
    void TC_CRE_03_createRandomExam_totalMismatch_shouldThrow() {
        CreateRandomExamRequest request = new CreateRandomExamRequest();
        request.setEasyQuestionCount(1);
        request.setMediumQuestionCount(1);
        request.setHardQuestionCount(0);
        request.setTotalQuestions(3);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> examService.createRandomExam(request));
        assertEquals("Total questions does not match the sum of difficulty counts", ex.getMessage());
    }

    @Test
    @Order(4)
    void TC_CRE_04_createRandomExam_insufficientQuestionBank_shouldThrow() {
        int teacherId = 93401;
        int studentId = 93402;
        int classId = 93403;
        LocalDateTime now = LocalDateTime.now();

        helper.seedCoreData(teacherId, studentId, classId);

        CreateRandomExamRequest request = baseRequest("TC_CRE_04 Exam", teacherId, classId, now);
        request.setEasyQuestionCount(0);
        request.setMediumQuestionCount(0);
        request.setHardQuestionCount(100000);
        request.setTotalQuestions(100000);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> examService.createRandomExam(request));
        assertNotNull(ex.getMessage());
    }

    @Test
    @Order(5)
    void TC_CRE_05_createRandomExam_classNotFound_shouldThrow() {
        int teacherId = 93501;
        int studentId = 93502;
        int classId = 93503;
        int easyQuestionId = 93511;
        LocalDateTime now = LocalDateTime.now();

        helper.seedCoreData(teacherId, studentId, classId);
        seedQuestionWithAnswers(easyQuestionId, teacherId, DifficultyLevel.EASY, now.minusDays(1), now);

        CreateRandomExamRequest request = baseRequest("TC_CRE_05 Exam", teacherId, classId, now);
        request.setClassName("CLASS_NOT_FOUND_CRE_05");
        request.setEasyQuestionCount(1);
        request.setMediumQuestionCount(0);
        request.setHardQuestionCount(0);
        request.setTotalQuestions(1);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.createRandomExam(request));
        assertTrue(ex.getMessage().contains("Class not found"));
    }

    @Test
    @Order(6)
    void TC_CRE_06_createRandomExam_teacherNotFound_shouldThrow() {
        int teacherId = 93601;
        int studentId = 93602;
        int classId = 93603;
        int easyQuestionId = 93611;
        LocalDateTime now = LocalDateTime.now();

        helper.seedCoreData(teacherId, studentId, classId);
        seedQuestionWithAnswers(easyQuestionId, teacherId, DifficultyLevel.EASY, now.minusDays(1), now);

        CreateRandomExamRequest request = baseRequest("TC_CRE_06 Exam", teacherId, classId, now);
        request.setTeacherId(999999);
        request.setEasyQuestionCount(1);
        request.setMediumQuestionCount(0);
        request.setHardQuestionCount(0);
        request.setTotalQuestions(1);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.createRandomExam(request));
        assertTrue(ex.getMessage().contains("Teacher not found"));
    }

    @Test
    @Order(7)
    void TC_CRE_07_createRandomExam_cacheFailure_shouldStillCreateExam() {
        int teacherId = 93701;
        int studentId = 93702;
        int classId = 93703;
        int easyQuestionId = 93711;
        LocalDateTime now = LocalDateTime.now();

        helper.seedCoreData(teacherId, studentId, classId);
        seedQuestionWithAnswers(easyQuestionId, teacherId, DifficultyLevel.EASY, now.minusDays(1), now);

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

        CreateRandomExamRequest request = baseRequest("TC_CRE_07 Exam", teacherId, classId, now);
        request.setEasyQuestionCount(1);
        request.setMediumQuestionCount(0);
        request.setHardQuestionCount(0);
        request.setTotalQuestions(1);

        RandomExamResponse response = assertDoesNotThrow(() -> serviceWithFailingCache.createRandomExam(request));
        assertNotNull(response);
        assertEquals("TC_CRE_07 Exam", response.getExamName());
        assertEquals(1, response.getQuestions().size());

        boolean examExists = examRepository.findAll().stream().anyMatch(e -> "TC_CRE_07 Exam".equals(e.getExamName()));
        assertTrue(examExists);
    }

    @Test
    @Order(8)
    void TC_CRE_08_createRandomExam_notificationFailure_shouldStillCreateExam() {
        int teacherId = 93801;
        int studentId = 93802;
        int classId = 93803;
        int easyQuestionId = 93811;
        LocalDateTime now = LocalDateTime.now();

        helper.seedCoreData(teacherId, studentId, classId);
        seedQuestionWithAnswers(easyQuestionId, teacherId, DifficultyLevel.EASY, now.minusDays(1), now);

        doThrow(new RuntimeException("Notify down")).when(notificationService)
                .notifyStudentsInClass(eq(classId), anyString(), anyString(),
                        eq(com.example.demo.examOnline.domain.enums.NotificationType.EXAM), eq(teacherId));

        CreateRandomExamRequest request = baseRequest("TC_CRE_08 Exam", teacherId, classId, now);
        request.setEasyQuestionCount(1);
        request.setMediumQuestionCount(0);
        request.setHardQuestionCount(0);
        request.setTotalQuestions(1);

        RandomExamResponse response = assertDoesNotThrow(() -> examService.createRandomExam(request));
        assertNotNull(response);
        assertEquals("TC_CRE_08 Exam", response.getExamName());
        assertEquals(1, response.getQuestions().size());

        boolean examExists = examRepository.findAll().stream().anyMatch(e -> "TC_CRE_08 Exam".equals(e.getExamName()));
        assertTrue(examExists);
    }

    private CreateRandomExamRequest baseRequest(String examName, int teacherId, int classId, LocalDateTime now) {
        CreateRandomExamRequest request = new CreateRandomExamRequest();
        request.setExamName(examName);
        request.setSubjectName("Math");
        request.setDurationMinutes(60);
        request.setMaxAttempts(1);
        request.setClassName("Class " + classId);
        request.setTeacherId(teacherId);
        request.setStartTime(now.minusHours(1));
        request.setEndTime(now.plusHours(2));
        request.setExamStatus(ExamStatus.PUBLISHED);
        request.setShuffleQuestions(false);
        request.setShuffleAnswers(false);
        return request;
    }

    private void seedQuestionWithAnswers(
            int questionId,
            int teacherId,
            DifficultyLevel difficulty,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        helper.seedQuestion(new ExamServiceTestHelper.QuestionSeed(
                questionId,
                "Question " + questionId,
                QuestionType.MULTIPLE_CHOICE,
                difficulty,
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

}
