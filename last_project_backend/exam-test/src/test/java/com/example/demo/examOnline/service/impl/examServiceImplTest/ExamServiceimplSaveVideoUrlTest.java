package com.example.demo.examOnline.service.impl.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.sql.Timestamp;
import java.time.LocalDateTime;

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
import java.util.List;

/**
 * Bộ Unit Test rà soát tính toàn vẹn dữ liệu khi lưu URL Video giám sát.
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
public class ExamServiceimplSaveVideoUrlTest {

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
                                examQuestionRepository, examCacheService, studentExamRepository,
                                studentAnswerRepository,
                                answerRepository, notificationService, redisTemplate);
        }

        private final Integer EXAM_ID = 1;
        private final Integer STUDENT_ID = 10;
        private final String VIDEO_URL = "http://cloudinary.com/video123";

        /**
         * Tên Test: examId null
         * Mục tiêu: Kiểm tra validation khi thiếu mã đề thi.
         * Input: examId = null, studentId = 10, videoUrl = "http://cloudinary.com/video123".
         * Output: throw RuntimeException("examId is null").
         */
        @Test
        void case1_examIdNull_shouldThrowException() {
                RuntimeException ex = assertThrows(RuntimeException.class,
                                () -> examService.saveVideoUrl(null, STUDENT_ID, VIDEO_URL));
                assertEquals("examId is null", ex.getMessage());
        }

        /**
         * Tên Test: studentId null
         * Mục tiêu: Kiểm tra validation khi thiếu mã sinh viên.
         * Input: examId hợp lệ, studentId = null, videoUrl hợp lệ.
         * Output: throw RuntimeException("studentId is null").
         */
        @Test
        void case2_studentIdNull_shouldThrowException() {
                RuntimeException ex = assertThrows(RuntimeException.class,
                                () -> examService.saveVideoUrl(EXAM_ID, null, VIDEO_URL));
                assertEquals("studentId is null", ex.getMessage());
        }

        /**
         * Tên Test: videoUrl null
         * Mục tiêu: Kiểm tra validation khi thiếu URL video giám sát.
         * Input:
         * - examId=6001, studentId=6010.
         * DB: exam tồn tại và student thuộc lớp của exam.
         * Output: throw RuntimeException("videoUrl is null").
         */
        @Test
        void case3_videoUrlNull_shouldThrowException() {
                int examId = 6001;
                int classId = 6001;
                int teacherId = 6002;
                int studentId = 6010;
                LocalDateTime now = LocalDateTime.now();

                examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
                examServiceTestHelper.seedExam(new ExamServiceTestHelper.ExamSeed(
                                examId, "Video Exam", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                                classId, teacherId));
                RuntimeException ex = assertThrows(RuntimeException.class,
                                () -> examService.saveVideoUrl(examId, studentId, null));
                assertEquals("videoUrl is null", ex.getMessage());
        }

        /**
         * Tên Test: videoUrl rỗng
         * Mục tiêu: Kiểm tra validation khi URL video là chuỗi rỗng.
         * Input:
         * - examId=6002, studentId=6020, videoUrl="".
         * DB: exam tồn tại và student thuộc lớp của exam, đã có studentExam tương ứng
         * Output: throw IllegalArgumentException("videoUrl is empty").
         */
        @Test
        void case4_videoUrlEmpty_shouldThrowException() {
                int examId = 6002;
                int classId = 6002;
                int teacherId = 6003;
                int studentId = 6020;
                LocalDateTime now = LocalDateTime.now();

                examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
                examServiceTestHelper.seedExam(new ExamServiceTestHelper.ExamSeed(
                                examId, "Video Exam Empty Url", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                                classId, teacherId));

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> examService.saveVideoUrl(examId, studentId, ""));
                assertEquals("videoUrl is empty", ex.getMessage());
        }

        /**
         * Tên Test: videoUrl không hợp lệ
         * Mục tiêu: Kiểm tra validation khi URL video sai định dạng.
         * Input:
         * - examId=6003, studentId=6030, videoUrl="invalid-url".
         * DB: exam tồn tại và student thuộc lớp của exam.
         * Output: throw IllegalArgumentException("videoUrl is invalid").
         */
        @Test
        void case5_videoUrlInvalid_shouldThrowException() {
                int examId = 6003;
                int classId = 6003;
                int teacherId = 6004;
                int studentId = 6030;
                LocalDateTime now = LocalDateTime.now();

                examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
                examServiceTestHelper.seedExam(new ExamServiceTestHelper.ExamSeed(
                                examId, "Video Exam Invalid Url", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                                classId, teacherId));

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> examService.saveVideoUrl(examId, studentId, "invalid-url"));
                assertEquals("videoUrl is invalid", ex.getMessage());
        }

        /**
         * Tên Test: Lưu video URL thành công
         * Mục tiêu: Đảm bảo URL video được cập nhật đúng vào session thi hiện có.
         * Input: examId=6001, studentId=6010, videoUrl hợp lệ.
         * DB:
         * - Exam tồn tại, có câu hỏi, student đã có student_exam session.
         * Output:
         * - student_exam được cập nhật videoUrl.
         * - submitTime/startTime khác null.
         * - không phát sinh thêm session mới.
         */
        @Test
        void case6_saveVideoUrlSuccess() {
                int examId = 6001;
                int classId = 6001;
                int teacherId = 6002;
                int studentId = 6010;

                LocalDateTime now = LocalDateTime.now();
                examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
                examServiceTestHelper.seedExam(new ExamServiceTestHelper.ExamSeed(
                                examId, "Video Exam", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                                classId, teacherId));
                examServiceTestHelper.seedQuestionWithAnswers(examId, 6101,
                                "Q1", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                                List.of("A", "B"), List.of(true, false));
                examServiceTestHelper.seedStudentExam(studentId, examId, null);

                examService.saveVideoUrl(examId, studentId, VIDEO_URL);

                var savedStudentExam = studentExamRepository.findByStudentUserIdAndExamExamId(studentId, examId);
                assertTrue(savedStudentExam.isPresent());
                assertEquals(VIDEO_URL, savedStudentExam.get().getVideoUrl());
                assertNotNull(savedStudentExam.get().getSubmitTime());
                assertNotNull(savedStudentExam.get().getStartTime());
                assertEquals(1, studentExamRepository.findByExamExamId(examId).size());
        }

        /**
         * Tên Test: Chưa có session thi thì không lưu video URL được
         * Mục tiêu: Chặn cập nhật video khi sinh viên chưa có student_exam.
         * Input:
         * - examId=6005, studentId=6015, videoUrl hợp lệ.
         * DB: có exam và câu hỏi nhưng không có student_exam của sinh viên.
         * Output:
         * - throw RuntimeException("Student exam not found").
         * - DB không phát sinh student_exam/student_answers.
         */
        @Test
        void case7_noStudentExam_shouldThrowException() {
                int examId = 6005;
                int classId = 6005;
                int teacherId = 6006;
                int studentId = 6015;

                LocalDateTime now = LocalDateTime.now();
                examServiceTestHelper.seedCoreData(teacherId, studentId, classId);
                examServiceTestHelper.seedExam(new ExamServiceTestHelper.ExamSeed(
                                examId, "Video Exam No Session", "Math", 60, 10.0,
                                Timestamp.valueOf(now.minusHours(1)), Timestamp.valueOf(now.plusDays(1)),
                                false, false, 1, "PUBLISHED",
                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now.minusHours(2)),
                                classId, teacherId));
                examServiceTestHelper.seedQuestionWithAnswers(examId, 6501,
                                "Q1", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, teacherId,
                                List.of("A", "B"), List.of(true, false));

                RuntimeException ex = assertThrows(RuntimeException.class,
                                () -> examService.saveVideoUrl(examId, studentId, VIDEO_URL));
                assertEquals("Student exam not found", ex.getMessage());

                assertFalse(studentExamRepository.findByStudentUserIdAndExamExamId(studentId, examId).isPresent());
                assertTrue(studentAnswerRepository.findByStudentIdAndExamId(studentId, examId).isEmpty());
        }
}
