package com.example.demo.examOnline.service.impl.exammanagement.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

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
import com.example.demo.examOnline.dto.response.ExamResponse;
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
class ExamServiceimplGetExamDetailTest {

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

    private ExamServiceimpl examService;

    @BeforeEach
    void setUp() {
        ExamCacheService examCacheService = mock(ExamCacheService.class);
        NotificationService notificationService = mock(NotificationService.class);
        @SuppressWarnings("unchecked")
        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);

        examService = new ExamServiceimpl(
                examRepository, classRepository, userRepository, questionRepository,
                examQuestionRepository, examCacheService, studentExamRepository,
                studentAnswerRepository, answerRepository, notificationService, redisTemplate);
    }

    @Test
    @Order(1)
    void TC_GED_01_getExamDetail_success_shouldReturnAllMainFieldsAndQuestions() {
        int teacherId = 98101;
        int studentId = 98102;
        int classId = 98103;
        int examId = 98104;
        int q1 = 98111;
        int q2 = 98112;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.minusHours(8));
        seedQuestionWithAnswers(q1, teacherId, DifficultyLevel.EASY, now.minusDays(1), now.minusHours(2));
        seedQuestionWithAnswers(q2, teacherId, DifficultyLevel.HARD, now.minusDays(1), now.minusHours(2));
        seedExamQuestionLinks(examId, List.of(q1, q2));

        ExamResponse response = examService.getExamDetail(examId);

        assertNotNull(response);
        assertEquals(examId, response.getExamId());
        assertEquals("GED Exam " + examId, response.getExamName());
        assertEquals("Math", response.getSubjectName());
        assertEquals(60, response.getDurationMinutes());
        assertEquals(1, response.getMaxAttempts());
        assertEquals("Class " + classId, response.getClassName());
        assertEquals("Teacher " + teacherId, response.getTeacherName());
        assertNotNull(response.getStartTime());
        assertEquals(List.of(q1, q2), response.getQuestionId());
    }

    @Test
    @Order(2)
    void TC_GED_02_getExamDetail_questionOrderShouldBeAscending() {
        int teacherId = 98201;
        int studentId = 98202;
        int classId = 98203;
        int examId = 98204;
        int q1 = 98211;
        int q2 = 98212;
        int q3 = 98213;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.minusHours(8));
        seedQuestionWithAnswers(q1, teacherId, DifficultyLevel.EASY, now.minusDays(1), now.minusHours(2));
        seedQuestionWithAnswers(q2, teacherId, DifficultyLevel.MEDIUM, now.minusDays(1), now.minusHours(2));
        seedQuestionWithAnswers(q3, teacherId, DifficultyLevel.HARD, now.minusDays(1), now.minusHours(2));

        seedExamQuestionLinks(examId, List.of(q3, q1, q2));

        ExamResponse response = examService.getExamDetail(examId);
        assertEquals(List.of(q1, q2, q3), response.getQuestionId());
    }

    @Test
    @Order(3)
    void TC_GED_03_getExamDetail_examWithoutQuestions_shouldReturnEmptyQuestionList() {
        int teacherId = 98301;
        int studentId = 98302;
        int classId = 98303;
        int examId = 98304;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examId, now.minusHours(8));
        ExamResponse response = examService.getExamDetail(examId);

        assertNotNull(response);
        assertNotNull(response.getQuestionId());
        assertTrue(response.getQuestionId().isEmpty());
    }

    @Test
    @Order(4)
    void TC_GED_04_getExamDetail_examNotFound_shouldThrowNullPointerByCurrentImplementation() {
        NullPointerException ex = assertThrows(NullPointerException.class,
                () -> examService.getExamDetail(98404));
        assertNotNull(ex);
    }

    @Test
    @Order(5)
    void TC_GED_05_getExamDetail_shouldNotMixQuestionsFromOtherExam() {
        int teacherId = 98501;
        int studentId = 98502;
        int classId = 98503;
        int examA = 98504;
        int examB = 98505;
        int qA1 = 98511;
        int qA2 = 98512;
        int qB1 = 98513;
        LocalDateTime now = LocalDateTime.now();

        seedCoreExamData(teacherId, studentId, classId, examA, now.minusHours(6));
        helper.seedExam(new ExamServiceTestHelper.ExamSeed(
                examB,
                "GED Exam " + examB,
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

        seedQuestionWithAnswers(qA1, teacherId, DifficultyLevel.EASY, now.minusDays(1), now.minusHours(2));
        seedQuestionWithAnswers(qA2, teacherId, DifficultyLevel.MEDIUM, now.minusDays(1), now.minusHours(2));
        seedQuestionWithAnswers(qB1, teacherId, DifficultyLevel.HARD, now.minusDays(1), now.minusHours(2));

        seedExamQuestionLinks(examA, List.of(qA1, qA2));
        seedExamQuestionLinks(examB, List.of(qB1));

        ExamResponse responseA = examService.getExamDetail(examA);
        assertEquals(List.of(qA1, qA2), responseA.getQuestionId());
        assertTrue(!responseA.getQuestionId().contains(qB1));
    }

    private void seedCoreExamData(int teacherId, int studentId, int classId, int examId, LocalDateTime createdAt) {
        LocalDateTime now = LocalDateTime.now();
        helper.seedCoreData(teacherId, studentId, classId);
        helper.seedExam(new ExamServiceTestHelper.ExamSeed(
                examId,
                "GED Exam " + examId,
                "Math",
                60,
                10.0,
                Timestamp.valueOf(now.minusHours(1)),
                Timestamp.valueOf(now.plusHours(4)),
                false,
                false,
                1,
                "PUBLISHED",
                Timestamp.valueOf(createdAt),
                Timestamp.valueOf(createdAt.plusMinutes(1)),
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
