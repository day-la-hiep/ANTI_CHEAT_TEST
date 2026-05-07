package com.example.demo.examOnline.service.impl.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.demo.examOnline.domain.Exam;
import com.example.demo.examOnline.domain.StudentExam;
import com.example.demo.examOnline.domain.User;
import com.example.demo.examOnline.domain.enums.StudentExamStatus;
import com.example.demo.examOnline.repository.ExamRepository;
import com.example.demo.examOnline.repository.StudentExamRepository;
import com.example.demo.examOnline.repository.UserRepository;
import com.example.demo.examOnline.service.impl.ExamServiceimpl;

/**
 * Bộ Unit Test rà soát tính toàn vẹn dữ liệu khi lưu URL Video giám sát.
 * Đặc biệt tập trung vào việc bảo vệ trường submitTime không bị thay đổi ngoài ý muốn.
 */
@ExtendWith(MockitoExtension.class)
public class ExamServiceimplSaveVideoUrlTest {

    @Mock
    private StudentExamRepository studentExamRepository;
    @Mock
    private ExamRepository examRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ExamServiceimpl examService;

    @Captor
    private ArgumentCaptor<StudentExam> studentExamCaptor;

    private final Integer EXAM_ID = 1;
    private final Integer STUDENT_ID = 10;
    private final String VIDEO_URL = "http://cloudinary.com/video123";

    /**
     * Tên Test: Cập nhật bài đã nộp
     * Mục tiêu: Cho phép lưu video bổ sung mà không làm sai lệch điểm số cũ.
     * Input: Status SUBMITTED, URL mới.
     */
    @Test
    void shouldUpdateVideoUrl_WhenStudentExamAlreadyExists() {
        StudentExam existing = new StudentExam();
        existing.setStatus(StudentExamStatus.SUBMITTED);
        existing.setScore(8.5);
        existing.setSubmitTime(LocalDateTime.of(2024, 1, 1, 10, 0));
        existing.setVideoUrl("old-url");

        StudentExam expected = new StudentExam();
        expected.setStatus(StudentExamStatus.SUBMITTED);
        expected.setScore(8.5);
        expected.setSubmitTime(LocalDateTime.of(2024, 1, 1, 10, 0));

        when(studentExamRepository.findByStudentUserIdAndExamExamId(STUDENT_ID, EXAM_ID))
            .thenReturn(Optional.of(existing));

        examService.saveVideoUrl(EXAM_ID, STUDENT_ID, VIDEO_URL);

        verify(studentExamRepository).save(studentExamCaptor.capture());
        assertThat(studentExamCaptor.getValue())
            .usingRecursiveComparison()
            .ignoringFields("videoUrl")
            .isEqualTo(expected);
        assertEquals(VIDEO_URL, studentExamCaptor.getValue().getVideoUrl());
    }

    /**
     * Tên Test: Lưu video khi đang thi
     * Mục tiêu: Đảm bảo việc up video giữa giờ không vô tình "nộp bài" (chốt giờ).
     * Input: Status IN_PROGRESS, URL.
     */
    @Test
    void shouldMaintainNullSubmitTime_WhenInProgress() {
        StudentExam existing = new StudentExam();
        existing.setStatus(StudentExamStatus.IN_PROGRESS);
        existing.setSubmitTime(null);

        StudentExam expected = new StudentExam();
        expected.setStatus(StudentExamStatus.IN_PROGRESS);
        expected.setSubmitTime(null);

        when(studentExamRepository.findByStudentUserIdAndExamExamId(STUDENT_ID, EXAM_ID))
            .thenReturn(Optional.of(existing));

        examService.saveVideoUrl(EXAM_ID, STUDENT_ID, VIDEO_URL);

        verify(studentExamRepository).save(studentExamCaptor.capture());
        assertThat(studentExamCaptor.getValue())
            .usingRecursiveComparison()
            .ignoringFields("videoUrl")
            .isEqualTo(expected);
    }

    /**
     * Tên Test: Lỗi chưa bắt đầu thi
     * Mục tiêu: Chặn việc upload video trái phép khi chưa thực sự vào phòng thi.
     * Input: Repo trả về Optional.empty() (Sinh viên chưa click Bắt đầu làm bài).
     */
    @Test
    void shouldFail_BUG_WhenSessionNotFound() {
        when(studentExamRepository.findByStudentUserIdAndExamExamId(STUDENT_ID, EXAM_ID)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class, 
            () -> examService.saveVideoUrl(EXAM_ID, STUDENT_ID, VIDEO_URL));
        
        assertEquals("Cannot save video: Exam session has not started.", ex.getMessage());
    }

    /**
     * Tên Test: Mã đề thi null
     * Mục tiêu: Validation tham số.
     */
    @Test
    void shouldThrow_WhenExamIdIsNull() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.saveVideoUrl(null, STUDENT_ID, VIDEO_URL));
        assertEquals("examId is null", ex.getMessage());
    }

    /**
     * Tên Test: Mã sinh viên null
     * Mục tiêu: Validation tham số.
     */
    @Test
    void shouldThrow_WhenStudentIdIsNull() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.saveVideoUrl(EXAM_ID, null, VIDEO_URL));
        assertEquals("studentId is null", ex.getMessage());
    }

    /**
     * Tên Test: Video URL null
     * Mục tiêu: Validation tham số.
     */
    @Test
    void shouldThrow_WhenVideoUrlIsNull() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.saveVideoUrl(EXAM_ID, STUDENT_ID, null));
        assertEquals("videoUrl is null", ex.getMessage());
    }

    /**
     * Tên Test: Video URL rỗng
     * Mục tiêu: Validation tham số.
     */
    @Test
    void shouldThrow_WhenVideoUrlIsEmpty() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.saveVideoUrl(EXAM_ID, STUDENT_ID, ""));
        assertEquals("videoUrl is empty", ex.getMessage());
    }
}
