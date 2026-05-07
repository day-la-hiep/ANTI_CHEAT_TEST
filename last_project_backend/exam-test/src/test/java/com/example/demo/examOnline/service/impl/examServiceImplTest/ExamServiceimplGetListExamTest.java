package com.example.demo.examOnline.service.impl.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.RedisTemplate;

import com.example.demo.examOnline.advice.customException.UnauthorizedActionException;
import com.example.demo.examOnline.dto.request.ExamFilterRequest;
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

/**
 * Bộ Unit Test rà soát logic lấy danh sách các đề thi cần thực hiện (Get List Exam Requirement).
 * Kiểm tra việc phân trang, lọc theo ID lớp, ID sinh viên và xử lý các ngoại lệ truy cập.
 */
@ExtendWith(MockitoExtension.class)
class ExamServiceimplGetListExamTest {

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

    @InjectMocks
    private ExamServiceimpl examService;



    /**
     * Tên Test: Tìm kiếm chuẩn
     * Mục tiêu: Xác nhận việc tìm kiếm danh sách đề thi hoạt động đúng khi đầy đủ thông tin phân trang.
     * Input: ExamFilterRequest(studentId=1, classId=10), Pageable(0, 10).
     */
    @Test
    void case1_successSearch() {
        ExamFilterRequest request = new ExamFilterRequest(1, 10);
        Pageable pageable = PageRequest.of(0, 10);
        Page<ExamResponse> expected = new PageImpl<>(
                List.of(new ExamResponse(100, "Final", "Math", 60, "A1", "Teacher A", LocalDateTime.now())),
                pageable,
                1);

        when(examRepository.getListExams(eq(10), eq(1), any(LocalDateTime.class), eq(pageable))).thenReturn(expected);

        Page<ExamResponse> actual = examService.getListExam(request, pageable);

        assertSame(expected, actual);
        verify(examRepository).getListExams(eq(10), eq(1), any(LocalDateTime.class), eq(pageable));
    }

    /**
     * Tên Test: Tìm thấy nhiều bài
     * Mục tiêu: Xử lý khi có nhiều bài thi được gán cho sinh viên.
     * Input: Repo trả về danh sách 3 bài thi.
     */
    @Test
    void case2_multipleExams() {
        ExamFilterRequest request = new ExamFilterRequest(1, 10);
        Pageable pageable = PageRequest.of(0, 10);
        List<ExamResponse> exams = List.of(
            new ExamResponse(100, "Exam 1", "M", 60, "A", "T", LocalDateTime.now()),
            new ExamResponse(101, "Exam 2", "M", 60, "A", "T", LocalDateTime.now()),
            new ExamResponse(102, "Exam 3", "M", 60, "A", "T", LocalDateTime.now())
        );
        Page<ExamResponse> expected = new PageImpl<>(exams, pageable, 3);

        when(examRepository.getListExams(eq(10), eq(1), any(LocalDateTime.class), eq(pageable))).thenReturn(expected);

        Page<ExamResponse> actual = examService.getListExam(request, pageable);

        assertEquals(3, actual.getTotalElements());
        assertEquals(3, actual.getContent().size());
    }

    /**
     * Tên Test: Danh sách rỗng
     * Mục tiêu: Xử lý khi không có bài thi nào được tìm thấy.
     * Input: Repo trả về Page.empty().
     */
    @Test
    void case3_emptyList() {
        ExamFilterRequest request = new ExamFilterRequest(1, 10);
        Pageable pageable = PageRequest.of(0, 10);
        Page<ExamResponse> expected = Page.empty();

        when(examRepository.getListExams(eq(10), eq(1), any(LocalDateTime.class), eq(pageable))).thenReturn(expected);

        Page<ExamResponse> actual = examService.getListExam(request, pageable);

        assertEquals(0, actual.getTotalElements());
        assertEquals(0, actual.getContent().size());
    }

    /**
     * Tên Test: Thiếu ID SV
     * Mục tiêu: Validation mã sinh viên bắt buộc trong request.
     */
    @Test
    void case4_missingStudentId() {
        ExamFilterRequest request = new ExamFilterRequest(null, 10);
        Pageable pageable = PageRequest.of(0, 10);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> examService.getListExam(request, pageable));

        assertEquals("studentId is required", ex.getMessage());
    }

    /**
     * Tên Test: Thiếu ID Lớp
     * Mục tiêu: Validation mã lớp học bắt buộc trong request.
     */
    @Test
    void case5_missingClassId() {
        ExamFilterRequest request = new ExamFilterRequest(1, null);
        Pageable pageable = PageRequest.of(0, 10);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> examService.getListExam(request, pageable));

        assertEquals("classId is required", ex.getMessage());
    }

    /**
     * Tên Test: Request null
     * Mục tiêu: Validation đối tượng request không được null.
     */
    @Test
    void case6_nullRequest() {
        Pageable pageable = PageRequest.of(0, 10);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.getListExam(null, pageable));

        assertEquals("request is null", ex.getMessage());
    }

    /**
     * Tên Test: Pageable null
     * Mục tiêu: Validation đối tượng phân trang không được null.
     */
    @Test
    void case7_nullPageable() {
        ExamFilterRequest request = new ExamFilterRequest(1, 10);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> examService.getListExam(request, null));

        assertEquals("pageable is null", ex.getMessage());
    }
}
