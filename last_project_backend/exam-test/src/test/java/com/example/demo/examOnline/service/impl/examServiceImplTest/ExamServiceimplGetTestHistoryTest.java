package com.example.demo.examOnline.service.impl.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.demo.examOnline.domain.Exam;
import com.example.demo.examOnline.domain.StudentExam;
import com.example.demo.examOnline.domain.enums.StudentExamStatus;
import com.example.demo.examOnline.dto.response.TestHistoryResponse;
import com.example.demo.examOnline.repository.StudentExamRepository;
import com.example.demo.examOnline.repository.StudentAnswerRepository;
import com.example.demo.examOnline.service.impl.ExamServiceimpl;

/**
 * Bộ Unit Test rà soát lịch sử thi (getTestHistory).
 * Quy ước:
 *  - SUBMITTED: correctAnswers = 0 (Không tính).
 *  - GRADED: correctAnswers tính dựa trên so khớp ID (đã xử lý tại service).
 * Tuân thủ Source of Truth: test_cases_hiep.md
 */
@ExtendWith(MockitoExtension.class)
public class ExamServiceimplGetTestHistoryTest {

    @Mock
    private StudentExamRepository studentExamRepository;

    @Mock
    private StudentAnswerRepository studentAnswerRepository;

    @Spy
    @InjectMocks
    private ExamServiceimpl examService;

    @Test
    void case1_EmptyHistory() {
        when(studentExamRepository.findTestHistoryByStudentId(any(), anyList())).thenReturn(List.of());
        List<TestHistoryResponse> history = examService.getTestHistory(10);
        assertTrue(history.isEmpty());
    }

    /**
     * Tên Test: Lịch sử 1 bài (SUBMITTED)
     * Mục tiêu: Nếu bài chưa chấm (SUBMITTED), số câu đúng phải bằng 0 dù có điểm số tạm tính.
     */
    @Test
    void case2_SubmittedExam_ShouldReturnZeroCorrect() {
        Exam exam = createMockExam(1, "Math", 10);
        StudentExam se = createMockStudentExam(exam, 8.5, StudentExamStatus.SUBMITTED);
        // se.setCorrectAnswers(9); 
        
        when(studentExamRepository.findTestHistoryByStudentId(anyInt(), anyList())).thenReturn(List.of(se));

        List<TestHistoryResponse> history = examService.getTestHistory(10);
        assertEquals(1, history.size());
        assertEquals(0, history.get(0).getCorrectAnswers(), "SUBMITTED exam must return 0 correct answers");
    }

    /**
     * Tên Test: Lịch sử nhiều bài
     * Mục tiêu: Xác nhận việc lấy danh sách nhiều bài thi với các trạng thái khác nhau.
     * Input: 1 bài GRADED (10/10) và 1 bài SUBMITTED.
     */
    @Test
    void case3_MultiHistory() {
        Exam exam1 = createMockExam(1, "Math", 10);
        StudentExam se1 = createMockStudentExam(exam1, 10.0, StudentExamStatus.GRADED);

        Exam exam2 = createMockExam(2, "English", 10);
        StudentExam se2 = createMockStudentExam(exam2, 5.0, StudentExamStatus.SUBMITTED);

        when(studentExamRepository.findTestHistoryByStudentId(anyInt(), anyList())).thenReturn(List.of(se1, se2));

        List<TestHistoryResponse> history = examService.getTestHistory(10);
        assertEquals(2, history.size());
        
        // Bài 1: GRADED
        assertEquals(10, history.get(0).getCorrectAnswers());
        assertEquals("GRADED", history.get(0).getStatus());

        // Bài 2: SUBMITTED
        assertEquals(0, history.get(1).getCorrectAnswers(), "SUBMITTED exam must return 0 correct answers");
        assertEquals("SUBMITTED", history.get(1).getStatus());
    }

    /**
     * Tên Test: Quy tắc ID Matching (Integrated)
     * Mục tiêu: Xác nhận số câu đúng tính trên ID (Đ/S/T) cho 1 bài thi GRADED.
     */
    @Test
    void case4_IdMatchingIntegrity() {
        Exam exam = createMockExam(1, "Logic", 3); // 3 câu hỏi
        StudentExam se = createMockStudentExam(exam, 3.33, StudentExamStatus.GRADED);
        
        // Giả lập kết quả 1 câu đúng ứng với 3.33 điểm (trên đề 3 câu)

        when(studentExamRepository.findTestHistoryByStudentId(anyInt(), anyList())).thenReturn(List.of(se));

        List<TestHistoryResponse> history = examService.getTestHistory(10);
        assertEquals(1, history.get(0).getCorrectAnswers(), "Phải trả về 1 câu đúng theo logic ID Matching");
    }

    @Test
    void case5_NullScore() {
        Exam exam = createMockExam(1, "Math", 10);
        StudentExam se = createMockStudentExam(exam, null, StudentExamStatus.SUBMITTED);
        when(studentExamRepository.findTestHistoryByStudentId(anyInt(), anyList())).thenReturn(List.of(se));

        List<TestHistoryResponse> history = examService.getTestHistory(10);
        assertNull(history.get(0).getScore());
        assertEquals(0, history.get(0).getCorrectAnswers());
    }

    @Test
    void case6_NullStudentId() {
        RuntimeException exception = assertThrows(RuntimeException.class, 
            () -> examService.getTestHistory(null));
        assertEquals("Student ID cannot be null", exception.getMessage());
    }

    @Test
    void case7_NullExamReference() {
        StudentExam se = new StudentExam();
        se.setExam(null);
        se.setScore(5.0);
        when(studentExamRepository.findTestHistoryByStudentId(anyInt(), anyList())).thenReturn(List.of(se));

        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.getTestHistory(10));
        assertEquals("Exam reference not found in history", ex.getMessage());
    }

    private Exam createMockExam(Integer id, String name, int qCount) {
        Exam exam = new Exam();
        exam.setExamId(id);
        exam.setExamName(name);
        exam.setSubjectName(name);
        List<com.example.demo.examOnline.domain.ExamQuestion> qs = new ArrayList<>();
        for(int i=0; i<qCount; i++) qs.add(new com.example.demo.examOnline.domain.ExamQuestion());
        exam.setExamQuestions(qs);
        return exam;
    }

    private StudentExam createMockStudentExam(Exam exam, Double score, StudentExamStatus status) {
        StudentExam se = new StudentExam();
        se.setExam(exam);
        se.setScore(score);
        se.setStatus(status);
        return se;
    }
}
