package com.example.demo.examOnline.service.impl.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.JdkSerializationRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.domain.enums.QuestionType;
import com.example.demo.examOnline.configuration.RedisConfig;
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
import com.example.demo.examOnline.service.impl.ExamCacheServiceImpl;
import com.example.demo.examOnline.service.impl.ExamServiceimpl;

/**
 * Integration-style tests for building ExamSnapshot using real DB rows seeded
 * via JdbcTemplate.
 * Pattern follows the `getListExam` tests: seed via JDBC, run against
 * repositories/service, rollback after each test.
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
class ExamServiceimplGetOrBuildExamSnapshotTest {

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private AnswerRepository answerRepository;

    @Autowired
    private ExamQuestionRepository examQuestionRepository;

    @Autowired
    private ClassRepository classRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    @Qualifier("redisTemplateForgotPassword")
    private RedisTemplate<String, Object> redisTemplate;

    private ExamCacheService examCacheService;
    private StudentExamRepository studentExamRepository;
    private StudentAnswerRepository studentAnswerRepository;
    private NotificationService notificationService;

    private ExamServiceimpl examService;
    private static final String EXAM_SNAPSHOT_KEY_PREFIX = "exam:snapshot:";

    @Autowired
    private ExamServiceTestHelper examServiceTestHelper;

    @BeforeEach
    void init() {
        // For integration tests, prefer JDK serializer so cache round-trip keeps
        // concrete Java types.
        redisTemplate.setKeySerializer(new StringRedisSerializer());
        redisTemplate.setValueSerializer(new JdkSerializationRedisSerializer());
        redisTemplate.setHashKeySerializer(new StringRedisSerializer());
        redisTemplate.setHashValueSerializer(new JdkSerializationRedisSerializer());
        redisTemplate.afterPropertiesSet();

        CacheManager cacheManager = mock(CacheManager.class);
        examCacheService = new ExamCacheServiceImpl(redisTemplate, cacheManager);
        studentExamRepository = mock(StudentExamRepository.class);
        studentAnswerRepository = mock(StudentAnswerRepository.class);
        notificationService = mock(NotificationService.class);

        examService = new ExamServiceimpl(examRepository, classRepository, userRepository, questionRepository,
                examQuestionRepository, examCacheService, studentExamRepository, studentAnswerRepository,
                answerRepository, notificationService, redisTemplate);
    }

    /**
     * Tên Test: ID đề thi bắt buộc
     * Mục tiêu: Validation mã đề thi là bắt buộc và không được null.
     * Input: examId=null.
     * Output: IllegalArgumentException với message "examId is required".
     */
    @Test
    void case0_examIdRequired_shouldThrowException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> examService.getOrBuildExamSnapshot(null));
        assertEquals("examId is Required", ex.getMessage());
    }

    /**
     * Tên Test: Đề thi không tồn tại
     * Mục tiêu: Đảm bảo xử lý đúng khi mã đề thi không tồn tại trong hệ thống, cả
     * cache và database. *
     * Input: examId = 999.
     * Output: RuntimeException với message "Exam not found: 999".
     */
    @Test
    void case1_examIdNotFound_shouldThrowException() {
        redisTemplate.delete(EXAM_SNAPSHOT_KEY_PREFIX + 999);
        // ensure DB has no such exam id
        jdbcTemplate.update("DELETE FROM exams WHERE exam_id = ?", 999);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.getOrBuildExamSnapshot(999));

        assertEquals("Exam not found: 999", ex.getMessage());
    }

    /**
     * Tên Test: Tạo Snapshot mới (Cache Miss)
     * Mục tiêu:
     * - Kiểm tra khi cache miss, hệ thống sẽ truy xuất database, tạo snapshot, và
     * lưu vào cache.
     * - Kiểm tra toàn bộ field của ExamSnapshot được lấy chính xác từ Exam và
     * QuestionsBank
     * Input:
     * - examId=1 (đề thi tồn tại với dữ liệu đầy đủ).
     * - DB:
     * Exam {examId=1, examName="Final Exam", classEntity(Classes{classId=10, ...},
     * teacher(User{userId=20, ...}), ...}
     * QuestionsBank {questionId=11,..., answers=[Answer{answerId=101, ...,
     * isCorrect=true}, Answer{answerId=102, ..., isCorrect=false}]}
     * ExamQuestion {examId=1, questionId=11}
     * Output: ExamSnapshot{examId=1, questions=[QuestionSnapshot{questionId=11,
     * answers=[AnswerSnapshot{answerId=101, isCorrect=true, ...},
     * AnswerSnapshot{answerId=102, isCorrect=false, ...}]}], ...}
     */
    @Test
    void case2_cacheMiss_shouldBuildSnapshotSuccessfully() {
        int examId = 920101;
        int classId = 720101;
        int studentId = 820101;
        int teacherId = classId + 1;
        // seed core data + one question with two answers and link to exam
        examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
        examServiceTestHelper.seedExam(new ExamServiceTestHelper.ExamSeed(examId, "Final Exam", "Math", 60, 10.0,
                        java.sql.Timestamp.valueOf(LocalDateTime.now().minusHours(1)),
                        java.sql.Timestamp.valueOf(LocalDateTime.now().plusDays(1)), false, false, 1, "PUBLISHED",
                        java.sql.Timestamp.valueOf(LocalDateTime.now().minusDays(1)),
                        java.sql.Timestamp.valueOf(LocalDateTime.now().minusHours(2)), classId, teacherId));
        examServiceTestHelper.seedQuestionWithAnswers(examId, 11011,
                "What is 2 + 2?", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.HARD, teacherId,
                List.of("4", "3"), List.of(true, false));
        redisTemplate.delete(EXAM_SNAPSHOT_KEY_PREFIX + examId);

        com.example.demo.examOnline.dto.cache.ExamSnapshot snapshot = examService.getOrBuildExamSnapshot(examId);

        assertNotNull(snapshot);
        assertEquals(examId, snapshot.getExamId());
        assertEquals("Final Exam", snapshot.getExamName());
        assertEquals("Math", snapshot.getSubjectName());
        assertEquals(60, snapshot.getDurationMinutes());
        assertEquals(1, snapshot.getMaxAttempts());
        assertEquals("Class " + classId, snapshot.getClassName());
        assertEquals("Teacher " + teacherId, snapshot.getTeacherName());
        assertNotNull(snapshot.getStartTime());
        assertNotNull(snapshot.getEndTime());

        assertEquals(1, snapshot.getQuestions().size());
        var qSnapshot = snapshot.getQuestions().get(0);
        assertEquals(11011, qSnapshot.getQuestionId());
        assertEquals("What is 2 + 2?", qSnapshot.getQuestionText());
        assertEquals("MULTIPLE_CHOICE", qSnapshot.getQuestionType().name());
        assertEquals("HARD", qSnapshot.getDifficultyLevel().name());

        assertEquals(2, qSnapshot.getAnswers().size());
        var aSnapshot = qSnapshot.getAnswers().stream().filter(a -> a.getAnswerText().equals("4")).findFirst()
                .orElse(null);
        assertNotNull(aSnapshot);
        assertTrue(aSnapshot.isCorrect());
    }

    /**
     * Tên Test: Snapshot 0 câu hỏi
     * Mục tiêu: Đảm bảo hệ thống có thể tạo snapshot cho đề thi mà không có câu hỏi
     * nào, và trả về danh sách câu hỏi rỗng thay vì null hoặc lỗi.
     * Input:
     * - examId=1 (đề thi tồn tại nhưng không có câu hỏi nào liên kết).
     * - DB:Exam {examId=1}
     * Output:
     * - ExamSnapshot{examId=1, questions=[], ...} (danh sách câu hỏi rỗng, không
     * phải null)
     */
    @Test
    void case3_cacheMiss_noQuestions_shouldBuildSnapshotWithEmptyQuestions() {
        int examId = 920201;
        int classId = 720201;
        int studentId = 820201;
        int teacherId = classId + 1;
        examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
        examServiceTestHelper.seedExam(new ExamServiceTestHelper.ExamSeed(examId, "Final Exam", "Math", 60, 10.0,
                        java.sql.Timestamp.valueOf(LocalDateTime.now().minusHours(1)),
                        java.sql.Timestamp.valueOf(LocalDateTime.now().plusDays(1)), false, false, 1, "PUBLISHED",
                        java.sql.Timestamp.valueOf(LocalDateTime.now().minusDays(1)),
                        java.sql.Timestamp.valueOf(LocalDateTime.now().minusHours(2)), classId, teacherId));
        redisTemplate.delete(EXAM_SNAPSHOT_KEY_PREFIX + examId);

        com.example.demo.examOnline.dto.cache.ExamSnapshot snapshot = examService.getOrBuildExamSnapshot(examId);

        assertNotNull(snapshot);
        assertEquals(examId, snapshot.getExamId());
        assertNotNull(snapshot.getQuestions());
        assertEquals(0, snapshot.getQuestions().size());
    }

    /**
     * Tên Test: Snapshot nhiều câu hỏi
     * Mục tiêu: Kiểm tra tạo snapshot đề nhiều câu hỏi
     * Input:
     * - examId=1 (đề thi tồn tại với 3 câu hỏi liên kết).
     * - DB:
     * Exam {examId=1}
     * QuestionsBank {questionId=11, ..., answers=[Answer{answerId=101, ...},
     * Answer{answerId=102, ...}]}
     * QuestionsBank {questionId=12, ...}
     * QuestionsBank {questionId=13, ...}
     * ExamQuestion {examId=1, questionId=11, ...}
     * ExamQuestion {examId=1, questionId=12, ...}
     * ExamQuestion {examId=1, questionId=13, ...}
     * Output:
     * - ExamSnapshot{examId=1, questions=[QuestionSnapshot{questionId=11, ...},
     * QuestionSnapshot{questionId=12, ...}, QuestionSnapshot{questionId=13, ...}],
     * ...}
     */
    @Test
    void case4_cacheMiss_manyQuestions_shouldBuildSnapshotWithAllQuestions() {
        int examId = 920301;
        int classId = 720301;
        int studentId = 820301;
        int teacherId = classId + 1;
        examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
        examServiceTestHelper.seedExam(new ExamServiceTestHelper.ExamSeed(examId, "Final Exam", "Math", 60, 10.0,
                        java.sql.Timestamp.valueOf(LocalDateTime.now().minusHours(1)),
                        java.sql.Timestamp.valueOf(LocalDateTime.now().plusDays(1)), false, false, 1, "PUBLISHED",
                        java.sql.Timestamp.valueOf(LocalDateTime.now().minusDays(1)),
                        java.sql.Timestamp.valueOf(LocalDateTime.now().minusHours(2)), classId, teacherId));
        examServiceTestHelper.seedQuestionWithAnswers(examId, 12011,
                "What is 2 + 2?", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.HARD, teacherId,
                List.of("4", "3"), List.of(true, false));
        examServiceTestHelper.seedQuestionWithAnswers(examId, 12012,
                "What is 5 * 3?", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.HARD, teacherId,
                List.of("15", "10"), List.of(true, false));
        examServiceTestHelper.seedQuestionWithAnswers(examId, 12013,
                "What is 10 / 2?", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.HARD, teacherId,
                List.of("5"), List.of(true));
        redisTemplate.delete(EXAM_SNAPSHOT_KEY_PREFIX + examId);

        com.example.demo.examOnline.dto.cache.ExamSnapshot snapshot = examService.getOrBuildExamSnapshot(examId);

        assertNotNull(snapshot);
        assertEquals(examId, snapshot.getExamId());
        assertEquals(3, snapshot.getQuestions().size());
        List<Integer> questionIds = snapshot.getQuestions().stream()
            .map(q -> q.getQuestionId())
            .toList();
        assertTrue(questionIds.containsAll(List.of(12011, 12012, 12013)));
    }

/*
Tên Test: Cache Hit
Mục tiêu: Đảm bảo khi có dữ liệu trong cache, hệ thống trả về dữ liệu từ
cache
Input: examId=1,
cache có snapshot ExamSnapshot{examId=1,...}
Output: ExamSnapshot{examId=1,...}
*/

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void case5_cacheHit_shouldReturnCachedSnapshot() {
        int examId = 930101;
        com.example.demo.examOnline.dto.cache.ExamSnapshot cached = com.example.demo.examOnline.dto.cache.ExamSnapshot
                .builder()
                .examId(examId)
                .examName("Cached Exam")
                .subjectName("Math")
                .durationMinutes(60)
                .maxAttempts(1)
                .className("Class X")
                .teacherName("Cached Teacher")
                .startTime(LocalDateTime.now())
                .endTime(LocalDateTime.now().plusHours(2))
                .shuffleQuestions(true)
                .shuffleAnswers(true)
                .questions(new java.util.ArrayList<>())
                .build();
        redisTemplate.opsForValue().set(EXAM_SNAPSHOT_KEY_PREFIX + examId, Objects.requireNonNull(cached));

        com.example.demo.examOnline.dto.cache.ExamSnapshot result = examService.getOrBuildExamSnapshot(examId);

        assertNotNull(result);
        assertEquals("Cached Exam", result.getExamName());
        assertEquals("Cached Teacher", result.getTeacherName());
        assertEquals("Class X", result.getClassName());
        assertEquals("Math", result.getSubjectName());
        assertTrue(result.getShuffleQuestions());
    }

}
