package com.example.demo.examOnline.service.impl.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;

import com.example.demo.examOnline.dto.cache.AnswerSnapshot;
import com.example.demo.examOnline.dto.cache.ExamSnapshot;
import com.example.demo.examOnline.dto.cache.QuestionSnapshot;
import com.example.demo.examOnline.dto.response.ExamPaperResponse;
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
 * Bộ Unit Test rà soát logic lấy nội dung đề thi (Exam Paper).
 * Kiểm tra việc xác thực ID, xử lý trường hợp không tìm thấy đề thi và tính năng trộn (Shuffle) nội dung.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class ExamServiceimplGetExamPaperTest {

    @Mock
    private ExamRepository examRepository;
    @Mock
    private ClassRepository classRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private ExamQuestionRepository examQuestionRepository;
    @Mock
    private ExamCacheService examCacheService;
    @Mock
    private StudentExamRepository studentExamRepository;
    @Mock
    private StudentAnswerRepository studentAnswerRepository;
    @Mock
    private AnswerRepository answerRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private RedisTemplate<String, Object> redisTemplateForgotPassword;

    @Spy
    @InjectMocks
    private ExamServiceimpl examService;

    private ExamSnapshot validSnapshot;

    @BeforeEach
    void setUp() {
        validSnapshot = ExamSnapshot.builder()
                .examId(1)
                .examName("Business Exam")
                .questions(new ArrayList<>(List.of(
                        QuestionSnapshot.builder()
                                .questionId(101)
                                .answers(new ArrayList<>(List.of(
                                        AnswerSnapshot.builder().answerId(201).build(),
                                        AnswerSnapshot.builder().answerId(202).build()
                                )))
                                .build(),
                        QuestionSnapshot.builder()
                                .questionId(102)
                                .answers(new ArrayList<>(List.of(
                                        AnswerSnapshot.builder().answerId(301).build(),
                                        AnswerSnapshot.builder().answerId(302).build()
                                )))
                                .build(),
                        QuestionSnapshot.builder()
                                .questionId(103)
                                .answers(new ArrayList<>(List.of(
                                        AnswerSnapshot.builder().answerId(401).build(),
                                        AnswerSnapshot.builder().answerId(402).build()
                                )))
                                .build()
                )))
                .build();
    }

    /**
     * Tên Test: Thiếu mã bài thi
     * Mục tiêu: Chặn yêu cầu lấy đề nếu không truyền examId.
     * Input: examId = null.
     */
    @Test
    void shouldThrowException_WhenExamIdIsNull() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.getExamPaper(null, 10));
        assertEquals("examId is null", ex.getMessage());
    }

    /**
     * Tên Test: Thiếu mã sinh viên
     * Mục tiêu: Chặn yêu cầu lấy đề nếu không truyền studentId.
     * Input: studentId = null.
     */
    @Test
    void shouldThrowException_WhenStudentIdIsNull() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.getExamPaper(1, null));
        assertEquals("studentId is null", ex.getMessage());
    }

    /**
     * Tên Test: Đề có 1 câu hỏi
     * Mục tiêu: Đảm bảo hệ thống xử lý chính xác trường hợp đề thi có số lượng câu hỏi tối thiểu.
     * Input: examId=1, studentId=10 + Snapshot có 1 Question.
     */
    @Test
    void shouldReturnPaper_WhenExamHasOneQuestion() {
        validSnapshot.setQuestions(new ArrayList<>(List.of(
                QuestionSnapshot.builder().questionId(101).answers(new ArrayList<>()).build()
        )));
        doReturn(validSnapshot).when(examService).getOrBuildExamSnapshot(1);

        ExamPaperResponse response = examService.getExamPaper(1, 10);

        assertEquals(1, response.getQuestions().size());
        assertEquals(101, response.getQuestions().get(0).getQuestionId());
    }

    /**
     * Tên Test: Thứ tự nguyên bản
     * Mục tiêu: Kiểm tra hiển thị đúng theo cấu hình không trộn (Shuffle Off) khi đề có 3 câu hỏi.
     * Input: Shuffle(Q=F, A=F) + Đề có 3 câu hỏi.
     */
    @Test
    void shouldReturn_FalseFalse() {
        validSnapshot.setShuffleQuestions(false);
        validSnapshot.setShuffleAnswers(false);
        doReturn(validSnapshot).when(examService).getOrBuildExamSnapshot(1);

        ExamPaperResponse response = examService.getExamPaper(1, 10);

        assertEquals(3, response.getQuestions().size());
        assertEquals(101, response.getQuestions().get(0).getQuestionId());
        assertEquals(102, response.getQuestions().get(1).getQuestionId());
        assertEquals(103, response.getQuestions().get(2).getQuestionId());
    }

    /**
     * Tên Test: Chỉ trộn câu hỏi
     * Mục tiêu: Kiểm tra tính năng xáo trộn vị trí câu hỏi giữa các thí sinh khi đề có 3 câu hỏi.
     * Input: Shuffle(Q=T, A=F) + Đề có 3 câu hỏi.
     */
    @Test
    void shouldReturn_TrueFalse() {
        validSnapshot.setShuffleQuestions(true);
        validSnapshot.setShuffleAnswers(false);
        doReturn(validSnapshot).when(examService).getOrBuildExamSnapshot(1);

        ExamPaperResponse response = examService.getExamPaper(1, 10);

        assertNotNull(response);
        assertEquals(3, response.getQuestions().size());
    }

    /**
     * Tên Test: Chỉ trộn đáp án
     * Mục tiêu: Kiểm tra tính năng xáo trộn phương án trả lời trong mỗi câu khi đề có 3 câu hỏi.
     * Input: Shuffle(Q=F, A=T) + Đề có 3 câu hỏi.
     */
    @Test
    void shouldReturn_FalseTrue() {
        validSnapshot.setShuffleQuestions(false);
        validSnapshot.setShuffleAnswers(true);
        doReturn(validSnapshot).when(examService).getOrBuildExamSnapshot(1);

        ExamPaperResponse response = examService.getExamPaper(1, 10);

        assertEquals(3, response.getQuestions().size());
        assertEquals(101, response.getQuestions().get(0).getQuestionId());
        assertEquals(2, response.getQuestions().get(0).getAnswers().size());
    }

    /**
     * Tên Test: Trộn toàn bộ đề (T/T)
     * Mục tiêu: Kiểm tra bảo mật khi trộn cả 3 câu hỏi và các phương án.
     * Input: Shuffle(Q=T, A=T) + Đề có 3 câu hỏi.
     */
    @Test
    void shouldReturn_TrueTrue() {
        validSnapshot.setShuffleQuestions(true);
        validSnapshot.setShuffleAnswers(true);
        doReturn(validSnapshot).when(examService).getOrBuildExamSnapshot(1);

        ExamPaperResponse response = examService.getExamPaper(1, 10);

        assertNotNull(response);
        assertEquals(3, response.getQuestions().size());
    }

    /**
     * Tên Test: Đề thi không tồn tại
     * Mục tiêu: Xử lý ngoại lệ khi truy cập ID bài thi không có trong hệ thống.
     * Input: examId = 999.
     */
    @Test
    void shouldThrowException_WhenExamNotFound() {
        when(examCacheService.getExam(999)).thenReturn(null);
        when(examRepository.findById(999)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> examService.getExamPaper(999, 10));
    }
}
