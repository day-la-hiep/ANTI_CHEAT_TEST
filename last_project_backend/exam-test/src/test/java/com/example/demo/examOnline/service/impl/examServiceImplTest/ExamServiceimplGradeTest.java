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

import com.example.demo.examOnline.domain.Answer;
import com.example.demo.examOnline.domain.QuestionsBank;
import com.example.demo.examOnline.domain.StudentExam;
import com.example.demo.examOnline.dto.cache.AnswerSnapshot;
import com.example.demo.examOnline.dto.cache.ExamSnapshot;
import com.example.demo.examOnline.dto.cache.QuestionSnapshot;
import com.example.demo.examOnline.dto.request.SubmitExamRequest;
import com.example.demo.examOnline.dto.response.GradeExamResponse;
import com.example.demo.examOnline.repository.AnswerRepository;
import com.example.demo.examOnline.repository.ExamRepository;
import com.example.demo.examOnline.repository.QuestionRepository;
import com.example.demo.examOnline.repository.StudentAnswerRepository;
import com.example.demo.examOnline.repository.StudentExamRepository;
import com.example.demo.examOnline.service.ExamCacheService;
import com.example.demo.examOnline.service.impl.ExamServiceimpl;

/**
 * Bộ Unit Test rà soát logic chấm điểm bài thi (Grading Logic).
 * Tuân thủ Source of Truth: test_cases_hiep.md
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class ExamServiceimplGradeTest {

    @Mock
    private ExamRepository examRepository;
    @Mock
    private ExamCacheService examCacheService;
    @Mock
    private StudentExamRepository studentExamRepository;
    @Mock
    private StudentAnswerRepository studentAnswerRepository;
    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private AnswerRepository answerRepository;

    @Spy
    @InjectMocks
    private ExamServiceimpl examService;

    @Captor
    private ArgumentCaptor<StudentExam> studentExamCaptor;

    private SubmitExamRequest validRequest;
    private ExamSnapshot validSnapshot;

    @BeforeEach
    void setUp() {
        validSnapshot = ExamSnapshot.builder()
                .examId(1)
                .questions(new ArrayList<>(List.of(
                        QuestionSnapshot.builder().questionId(101)
                                .answers(List.of(AnswerSnapshot.builder().answerId(201).correct(true).build())).build(),
                        QuestionSnapshot.builder().questionId(102)
                                .answers(List.of(AnswerSnapshot.builder().answerId(204).correct(true).build())).build(),
                        QuestionSnapshot.builder().questionId(103)
                                .answers(List.of(AnswerSnapshot.builder().answerId(206).correct(true).build())).build()
                )))
                .build();

        validRequest = SubmitExamRequest.builder()
                .examId(1)
                .studentId(10)
                .answers(new ArrayList<>())
                .build();
    }

    @Test
    void shouldThrow_WhenRequestIsNull() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.gradeExam(null));
        assertEquals("request is null", ex.getMessage());
    }

    @Test
    void shouldThrow_WhenExamIdIsNull() {
        validRequest.setExamId(null);
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.gradeExam(validRequest));
        assertEquals("examId is null", ex.getMessage());
    }

    @Test
    void shouldThrow_WhenStudentIdIsNull() {
        validRequest.setStudentId(null);
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.gradeExam(validRequest));
        assertEquals("studentId is null", ex.getMessage());
    }

    @Test
    void shouldThrow_WhenAnswersListIsNull() {
        validRequest.setAnswers(null);
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.gradeExam(validRequest));
        assertEquals("answers list is null", ex.getMessage());
    }

    @Test
    void shouldThrow_WhenQuestionIdInItemIsNull() {
        validRequest.setAnswers(List.of(new SubmitExamRequest.SubmitItem(null, 201)));
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.gradeExam(validRequest));
        assertEquals("questionId in answers is null", ex.getMessage());
    }

    @Test
    void shouldThrow_WhenAnswerIdInItemIsNull() {
        validRequest.setAnswers(List.of(new SubmitExamRequest.SubmitItem(101, null)));
        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.gradeExam(validRequest));
        assertEquals("answerId in answers is null", ex.getMessage());
    }

    @Test
    void shouldThrow_WhenNoActiveSession() {
        doReturn(validSnapshot).when(examService).getOrBuildExamSnapshot(1);
        when(studentExamRepository.findByStudentUserIdAndExamExamId(10, 1)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class, () -> examService.gradeExam(validRequest));
        assertEquals("No active exam session found for student. Cannot grade.", ex.getMessage());
    }

    /**
     * Tên Test: Integrated Happy Path
     * Mục tiêu: Kiểm tra tổng hợp logic Chấm đúng, Chấm sai và Bỏ trống trong cùng 1 bài làm.
     * Input: Q1(Đúng), Q2(Sai), Q3(Bỏ trống).
     */
    @Test
    void shouldGradeIntegratedHappyPath_CorrectIncorrectAndUnanswered() {
        // Setup data
        validRequest.setAnswers(List.of(
            new SubmitExamRequest.SubmitItem(101, 201), // Đúng (ID: 201)
            new SubmitExamRequest.SubmitItem(102, 205)  // Sai (ID đúng là 204)
            // Q103: Không có trong request -> Bỏ trống
        ));

        doReturn(validSnapshot).when(examService).getOrBuildExamSnapshot(1);
        when(studentExamRepository.findByStudentUserIdAndExamExamId(10, 1)).thenReturn(Optional.of(new StudentExam()));
        when(questionRepository.findById(anyInt())).thenReturn(Optional.of(new QuestionsBank()));
        when(answerRepository.findById(anyInt())).thenReturn(Optional.of(new Answer()));

        // Execution
        GradeExamResponse response = examService.gradeExam(validRequest);

        // Verification
        assertNotNull(response);
        assertEquals(3, response.getTotalQuestions(), "Tổng số câu hỏi phải là 3");
        assertEquals(1, response.getCorrectAnswers(), "Chỉ có 1 câu trả lời đúng (Q1)");
        assertEquals(3.33, response.getScore(), "Điểm số phải là 3.33 (1/3)");

        // DB Verification
        verify(studentExamRepository).save(studentExamCaptor.capture());
        assertEquals(3.33, studentExamCaptor.getValue().getScore());
        assertEquals(com.example.demo.examOnline.domain.enums.StudentExamStatus.GRADED, studentExamCaptor.getValue().getStatus());
    }
}
