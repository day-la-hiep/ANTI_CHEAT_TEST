package com.example.demo.examOnline.service.impl.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;

import com.example.demo.examOnline.domain.QuestionsBank;
import com.example.demo.examOnline.domain.StudentAnswer;
import com.example.demo.examOnline.domain.StudentExam;
import com.example.demo.examOnline.dto.cache.ExamSnapshot;
import com.example.demo.examOnline.dto.cache.QuestionSnapshot;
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

/**
 * Bộ Unit Test rà soát logic ép nộp bài (Force Submit) khi sinh viên vi phạm quy chế.
 * Đảm bảo điểm số được đưa về 0 và tất cả đáp án được đánh dấu là sai.
 * Để đảm bảo nộp bài thành công thì bài làm phải được nộp trước đó
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class ExamServiceimplForceSubmitTest {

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

    @Captor
    private ArgumentCaptor<StudentExam> studentExamCaptor;
    @Captor
    private ArgumentCaptor<StudentAnswer> studentAnswerCaptor;

    private ForceSubmitExamRequest validRequest;
    private ExamSnapshot validSnapshot;

    @BeforeEach
    void setUp() {
        validRequest = ForceSubmitExamRequest.builder()
                .examId(1)
                .studentId(10)
                .violationType("eye_gaze")
                .build();

        validSnapshot = ExamSnapshot.builder()
                .examId(1)
                .questions(new ArrayList<>(List.of(
                        QuestionSnapshot.builder().questionId(101).build(),
                        QuestionSnapshot.builder().questionId(102).build()
                )))
                .build();
        
        lenient().when(studentExamRepository.save(any(StudentExam.class))).thenAnswer(i -> {
            StudentExam se = i.getArgument(0);
            if (se.getId() == null) {
                se.setId(new com.example.demo.examOnline.domain.StudentExamId(1, 10));
            }
            return se;
        });
    }

    /**
     * Tên Test: Yêu cầu null
     * Mục tiêu: Ngăn chặn crash hệ thống khi nhận request rỗng.
     * Input: request = null.
     */
    @Test
    void shouldThrow_WhenRequestIsNull() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.forceSubmitExam(null));
        assertEquals("request is null", ex.getMessage());
    }

    /**
     * Tên Test: Mã đề thi null
     * Mục tiêu: Validation ID đề thi trong request.
     * Input: request.examId = null.
     */
    @Test
    void shouldThrow_WhenExamIdIsNull() {
        validRequest.setExamId(null);
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.forceSubmitExam(validRequest));
        assertEquals("examId is null", ex.getMessage());
    }

    /**
     * Tên Test: Mã sinh viên null
     * Mục tiêu: Validation ID sinh viên trong request.
     * Input: request.studentId = null.
     */
    @Test
    void shouldThrow_WhenStudentIdIsNull() {
        validRequest.setStudentId(null);
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.forceSubmitExam(validRequest));
        assertEquals("studentId is null", ex.getMessage());
    }

    /**
     * Tên Test: Ép nộp thành công
     * Mục tiêu: Chốt 0 khi vi phạm. Xác nhận khi sinh viên vi phạm, bài thi đang làm được chốt 0 điểm và các câu hỏi được đánh dấu sai.
     * Input: violation="eye_gaze".
     */
    @Test
    void shouldForceZeroScore_AndSaveAllAnswersAsIncorrect() {
        doReturn(validSnapshot).when(examService).getOrBuildExamSnapshot(1);
        when(studentExamRepository.findByStudentUserIdAndExamExamId(10, 1)).thenReturn(Optional.of(new StudentExam()));
        when(questionRepository.findById(anyInt())).thenReturn(Optional.of(new QuestionsBank()));

        GradeExamResponse response = examService.forceSubmitExam(validRequest);

        // Response Assertions
        assertNotNull(response);
        assertEquals(0.0, response.getScore());
        assertEquals(2, response.getTotalQuestions());
        assertEquals(0, response.getCorrectAnswers());

        // StudentExam DB Assertions
        verify(studentExamRepository).save(studentExamCaptor.capture());
        StudentExam capturedExam = studentExamCaptor.getValue();
        assertEquals(0.0, capturedExam.getScore());
        assertEquals(com.example.demo.examOnline.domain.enums.StudentExamStatus.SUBMITTED, capturedExam.getStatus());
        assertNotNull(capturedExam.getSubmitTime());

        // StudentAnswer DB Assertions
        verify(studentAnswerRepository, times(2)).save(studentAnswerCaptor.capture());
        List<StudentAnswer> savedAnswers = studentAnswerCaptor.getAllValues();
        for (StudentAnswer sa : savedAnswers) {
            assertFalse(sa.getIsCorrect());
            assertNull(sa.getChosenAnswer());
        }
    }

    /**
     * Tên Test: Ép nộp bài nhiều câu
     * Mục tiêu: Xử lý đề dài. Đảm bảo tính nhất quán dữ liệu cho đề thi dài khi bị ép nộp.
     * Input: Đề có 10 câu hỏi.
     */
    @Test
    void shouldForceSubmit_MultiQuestionExam() {
        // Setup snapshot with 10 questions
        validSnapshot.setQuestions(new ArrayList<>());
        for (int i = 0; i < 10; i++) {
            validSnapshot.getQuestions().add(QuestionSnapshot.builder().questionId(100 + i).build());
        }

        doReturn(validSnapshot).when(examService).getOrBuildExamSnapshot(1);
        when(studentExamRepository.findByStudentUserIdAndExamExamId(10, 1)).thenReturn(Optional.of(new StudentExam()));
        when(questionRepository.findById(anyInt())).thenReturn(Optional.of(new QuestionsBank()));

        GradeExamResponse response = examService.forceSubmitExam(validRequest);

        assertEquals(10, response.getTotalQuestions());
        assertEquals(0.0, response.getScore());
        verify(studentAnswerRepository, times(10)).save(any());
    }

    /**
     * Tên Test: Lỗi chưa có phiên thi
     * Mục tiêu: Chặn nộp bài chưa bắt đầu. Không thể ép nộp nếu chưa thực sự bắt đầu làm bài.
     * Input: Repo trả về Optional.empty().
     */
    @Test
    void shouldFail_BUG_ForceSubmitRequiresExistingSession() {
        doReturn(validSnapshot).when(examService).getOrBuildExamSnapshot(1);
        when(studentExamRepository.findByStudentUserIdAndExamExamId(10, 1)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.forceSubmitExam(validRequest));
        assertEquals("No active exam session found for student. Cannot force submit.", ex.getMessage());
    }

    /**
     * Tên Test: Đề thi không tồn tại
     * Mục tiêu: Đảm bảo không thể ép nộp bài cho đề thi không tồn tại.
     * Input: examId = 999.
     */
    @Test
    void shouldThrowException_WhenExamNotFound() {
        when(examCacheService.getExam(999)).thenReturn(null);
        when(examRepository.findById(999)).thenReturn(Optional.empty());
        ForceSubmitExamRequest req = new ForceSubmitExamRequest(999, 10, "violation");
        
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.forceSubmitExam(req));
        assertEquals("Exam not found", ex.getMessage());
    }
}
