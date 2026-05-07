package com.example.demo.examOnline.service.impl.examServiceImplTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.demo.examOnline.domain.Answer;
import com.example.demo.examOnline.domain.QuestionsBank;
import com.example.demo.examOnline.domain.StudentAnswer;
import com.example.demo.examOnline.domain.StudentExam;
import com.example.demo.examOnline.dto.cache.AnswerSnapshot;
import com.example.demo.examOnline.dto.cache.ExamSnapshot;
import com.example.demo.examOnline.dto.cache.QuestionSnapshot;
import com.example.demo.examOnline.dto.response.ExamResultDetailResponse;
import com.example.demo.examOnline.repository.StudentAnswerRepository;
import com.example.demo.examOnline.repository.StudentExamRepository;
import com.example.demo.examOnline.service.impl.ExamServiceimpl;

/**
 * Bộ Unit Test rà soát logic lấy chi tiết kết quả (Result Detail).
 * Tập trung vào ID Matching Logic: isCorrect được tính bằng chosenAnswerId == correctAnswerId (Snapshot).
 * Tuân thủ Source of Truth: test_cases_hiep.md
 */
@ExtendWith(MockitoExtension.class)
public class ExamServiceimplGetResultDetailTest {

    @Mock
    private StudentExamRepository studentExamRepository;

    @Mock
    private StudentAnswerRepository studentAnswerRepository;

    @Spy
    @InjectMocks
    private ExamServiceimpl examService;

    @Test
    void shouldThrowException_WhenExamIdIsNull() {
        assertThrows(RuntimeException.class, () -> examService.getExamResultDetail(null, 10));
    }

    @Test
    void shouldThrowException_WhenStudentIdIsNull() {
        assertThrows(RuntimeException.class, () -> examService.getExamResultDetail(1, null));
    }

    @Test
    void shouldThrowException_WhenStudentExamNotFound() {
        doReturn(ExamSnapshot.builder().build()).when(examService).getOrBuildExamSnapshot(anyInt());
        when(studentExamRepository.findByStudentUserIdAndExamExamId(anyInt(), anyInt())).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, 
            () -> examService.getExamResultDetail(1, 10));
        assertEquals("Student exam not found", exception.getMessage());
    }

    /**
     * Tên Test: Chưa được chấm
     * Mục tiêu: Chặn xem chi tiết khi trạng thái không phải GRADED (ví dụ: SUBMITTED hoặc IN_PROGRESS).
     */
    @Test
    void shouldThrowException_WhenExamIsNotGraded() {
        doReturn(ExamSnapshot.builder().build()).when(examService).getOrBuildExamSnapshot(1);
        
        // Case: SUBMITTED
        StudentExam seSubmitted = new StudentExam();
        seSubmitted.setStatus(com.example.demo.examOnline.domain.enums.StudentExamStatus.SUBMITTED);
        when(studentExamRepository.findByStudentUserIdAndExamExamId(10, 1)).thenReturn(Optional.of(seSubmitted));

        RuntimeException ex1 = assertThrows(RuntimeException.class, () -> examService.getExamResultDetail(1, 10));
        assertEquals("Cannot view result: Exam has not been graded yet.", ex1.getMessage());

        // Case: IN_PROGRESS
        StudentExam seInProgress = new StudentExam();
        seInProgress.setStatus(com.example.demo.examOnline.domain.enums.StudentExamStatus.IN_PROGRESS);
        when(studentExamRepository.findByStudentUserIdAndExamExamId(10, 1)).thenReturn(Optional.of(seInProgress));

        RuntimeException ex2 = assertThrows(RuntimeException.class, () -> examService.getExamResultDetail(1, 10));
        assertEquals("Cannot view result: Exam has not been graded yet.", ex2.getMessage());
    }

    /**
     * Tên Test: Integrated Integrity Path
     * Mục tiêu: Kiểm tra logic so khớp ID giữa DB và Snapshot (Bỏ qua cờ isCorrect của DB).
     * Scenario: 
     *  - Q1: Chọn đúng ID (1 == 1) -> Kỳ vọng TRUE (Dù DB Flag là False)
     *  - Q2: Chọn sai ID (4 != 3) -> Kỳ vọng FALSE (Dù DB Flag là True)
     *  - Q3: Không chọn (null) -> Kỳ vọng FALSE
     */
    @Test
    void shouldReturnIntegratedIntegrityPath_MatchingIdsAgainstSnapshot() {
        // 1. Setup Snapshot (Correct Answers: Q1->ID:1, Q2->ID:3, Q3->ID:5)
        ExamSnapshot snapshot = ExamSnapshot.builder()
            .examId(1)
            .questions(List.of(
                QuestionSnapshot.builder().questionId(101)
                    .answers(List.of(AnswerSnapshot.builder().answerId(1).correct(true).build())).build(),
                QuestionSnapshot.builder().questionId(102)
                    .answers(List.of(AnswerSnapshot.builder().answerId(3).correct(true).build())).build(),
                QuestionSnapshot.builder().questionId(103)
                    .answers(List.of(AnswerSnapshot.builder().answerId(5).correct(true).build())).build()
            )).build();
        
        doReturn(snapshot).when(examService).getOrBuildExamSnapshot(1);

        // 2. Setup DB State (Ignoring isCorrect flags)
        StudentExam se = new StudentExam();
        se.setScore(3.33);
        when(studentExamRepository.findByStudentUserIdAndExamExamId(10, 1)).thenReturn(Optional.of(se));

        List<StudentAnswer> answers = List.of(
            createMockStudentAnswer(101, 1, false), // Q1: Chosen 1 (Correct in Snapshot), DB Flag False
            createMockStudentAnswer(102, 4, true)   // Q2: Chosen 4 (Incorrect in Snapshot), DB Flag True
            // Q3: Missing in DB
        );
        when(studentAnswerRepository.findByStudentIdAndExamId(10, 1)).thenReturn(answers);

        // 3. Execution
        ExamResultDetailResponse response = examService.getExamResultDetail(1, 10);

        // 4. Verification (Based on ID matching, not DB flags)
        assertNotNull(response);
        assertEquals(3, response.getTotalQuestions());
        assertEquals(1, response.getCorrectAnswers()); // Chỉ Q1 đúng

        // Q1 Verification
        assertTrue(response.getQuestions().get(0).getIsCorrect(), "Q1 phải là TRUE vì ID chọn (1) khớp Snapshot");
        assertEquals(1, response.getQuestions().get(0).getChosenAnswerId());

        // Q2 Verification
        assertFalse(response.getQuestions().get(1).getIsCorrect(), "Q2 phải là FALSE vì ID chọn (4) không khớp Snapshot (3)");
        assertEquals(4, response.getQuestions().get(1).getChosenAnswerId());

        // Q3 Verification
        assertFalse(response.getQuestions().get(2).getIsCorrect(), "Q3 phải là FALSE vì SV không chọn đáp án");
        assertNull(response.getQuestions().get(2).getChosenAnswerId());
    }

    private StudentAnswer createMockStudentAnswer(Integer qId, Integer aId, boolean dbIsCorrect) {
        StudentAnswer sa = new StudentAnswer();
        sa.setQuestion(QuestionsBank.builder().questionId(qId).build());
        sa.setChosenAnswer(Answer.builder().answerId(aId).build());
        sa.setIsCorrect(dbIsCorrect);
        return sa;
    }
}
