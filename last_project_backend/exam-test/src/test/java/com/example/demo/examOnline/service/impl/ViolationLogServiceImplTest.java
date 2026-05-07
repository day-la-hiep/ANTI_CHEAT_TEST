package com.example.demo.examOnline.service.impl;

import com.example.demo.examOnline.domain.Classes;
import com.example.demo.examOnline.domain.Exam;
import com.example.demo.examOnline.domain.StudentClass;
import com.example.demo.examOnline.domain.StudentExam;
import com.example.demo.examOnline.domain.User;
import com.example.demo.examOnline.domain.ViolationLog;
import com.example.demo.examOnline.domain.enums.ViolationType;
import com.example.demo.examOnline.dto.request.LogViolationRequest;
import com.example.demo.examOnline.dto.response.ExamStudentResponse;
import com.example.demo.examOnline.dto.response.TeacherExamResponse;
import com.example.demo.examOnline.dto.response.ViolationLogResponse;
import com.example.demo.examOnline.repository.ExamRepository;
import com.example.demo.examOnline.repository.StudentClassRepository;
import com.example.demo.examOnline.repository.StudentExamRepository;
import com.example.demo.examOnline.repository.UserRepository;
import com.example.demo.examOnline.repository.ViolationLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ViolationLogServiceImplTest {

    @Mock
    private ViolationLogRepository violationLogRepository;
    @Mock
    private ExamRepository examRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private StudentExamRepository studentExamRepository;
    @Mock
    private StudentClassRepository studentClassRepository;

    @InjectMocks
    private ViolationLogServiceImpl violationLogService;

    private LogViolationRequest validLogRequest;
    private Exam mockExam;
    private User mockStudent;
    private Classes mockClass;

    @BeforeEach
    void setUp() {
        mockClass = Classes.builder().classId(1).className("Class A").build();
        
        mockExam = Exam.builder()
                .examId(1)
                .examName("Exam 1")
                .subjectName("Math")
                .classEntity(mockClass)
                .createdAt(LocalDateTime.now())
                .build();
        
        mockStudent = User.builder().userId(10).fullName("Student A").email("a@test.com").build();

        validLogRequest = LogViolationRequest.builder()
                .examId(1)
                .studentId(10)
                .violationType(ViolationType.EYE_GAZE)
                .message("Eye gaze violation")
                .sessionId("S1")
                .build();
    }

    // --- 1. logViolation ---
    @Test
    void logViolation_RequestNull_ShouldThrowRTE() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> violationLogService.logViolation(null));
        assertEquals("Request cannot be null", ex.getMessage());
    }

    // --- 3. getStudentsByExam ---
    @Test
    @DisplayName("getStudentsByExam - Case: Validation ID null")
    void getStudentsByExam_IdNull_ShouldThrowRTE() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> violationLogService.getStudentsByExam(null));
        assertEquals("Exam not found: null", ex.getMessage());
    }

    @Test
    @DisplayName("getStudentsByExam - Case: Missing Data (ID not found)")
    void getStudentsByExam_NotFound_ShouldThrowRTE() {
        when(examRepository.findById(999)).thenReturn(Optional.empty());
        RuntimeException ex = assertThrows(RuntimeException.class, () -> violationLogService.getStudentsByExam(999));
        assertEquals("Exam not found: 999", ex.getMessage());
    }

    @Test
    @DisplayName("getStudentsByExam - Case: Mixed Scenario (Happy Path)")
    void getStudentsByExam_MixedScenario_ShouldAggregateCorrectly() {
        // Data cụ thể: SV A (thi, 2 lỗi, video), SV B (thi, 0 lỗi, video=""), SV C (chưa thi)
        User studentB = User.builder().userId(11).fullName("Student B").email("b@test.com").build();
        User studentC = User.builder().userId(12).fullName("Student C").email("c@test.com").build();
        
        StudentClass scA = StudentClass.builder().student(mockStudent).build();
        StudentClass scB = StudentClass.builder().student(studentB).build();
        StudentClass scC = StudentClass.builder().student(studentC).build();
        
        StudentExam seA = StudentExam.builder().student(mockStudent).videoUrl("url-a").build();
        StudentExam seB = StudentExam.builder().student(studentB).videoUrl("").build();

        when(examRepository.findById(1)).thenReturn(Optional.of(mockExam));
        when(studentClassRepository.findByClassId(1)).thenReturn(Arrays.asList(scA, scB, scC));
        when(studentExamRepository.findByExamExamId(1)).thenReturn(Arrays.asList(seA, seB));
        
        when(violationLogRepository.countByExamIdAndStudentId(1, 10)).thenReturn(2L);
        when(violationLogRepository.countByExamIdAndStudentId(1, 11)).thenReturn(0L);
        when(violationLogRepository.countByExamIdAndStudentId(1, 12)).thenReturn(0L);

        List<ExamStudentResponse> res = violationLogService.getStudentsByExam(1);
        
        assertEquals(3, res.size());
        
        ExamStudentResponse resA = res.stream().filter(r -> r.getStudentId() == 10).findFirst().get();
        assertTrue(resA.getHasTakenExam());
        assertEquals(2L, resA.getViolationCount());
        assertEquals("url-a", resA.getVideoUrl());

        ExamStudentResponse resB = res.stream().filter(r -> r.getStudentId() == 11).findFirst().get();
        assertTrue(resB.getHasTakenExam());
        assertEquals(0L, resB.getViolationCount());
        assertNull(resB.getVideoUrl()); // videoUrl="" bị filtered

        ExamStudentResponse resC = res.stream().filter(r -> r.getStudentId() == 12).findFirst().get();
        assertFalse(resC.getHasTakenExam());
        assertEquals("Student C", resC.getStudentName());
        assertEquals("c@test.com", resC.getStudentEmail());
    }

    // --- 4. getExamsByTeacher ---
    @Test
    @DisplayName("getExamsByTeacher - Case: Mixed Scenario (Happy Path)")
    void getExamsByTeacher_MixedScenario_ShouldCalculateCorrectly() {
        // Exam A: 3 StudentExam (2 unique students), violationCount = 5
        // Exam B: 0 StudentExam, violationCount = 0
        Exam examA = mockExam;
        Exam examB = Exam.builder().examId(2).examName("Exam B").subjectName("Math").classEntity(mockClass).createdAt(LocalDateTime.now()).build();
        
        User student1 = mockStudent;
        User student2 = User.builder().userId(11).build();
        
        StudentExam se1 = StudentExam.builder().student(student1).build();
        StudentExam se2 = StudentExam.builder().student(student2).build();
        StudentExam se3 = StudentExam.builder().student(student1).build(); // Trùng student1

        when(examRepository.findByTeacherUserId(5)).thenReturn(Arrays.asList(examA, examB));
        
        // Mock cho Exam A
        when(studentExamRepository.findByExamExamId(1)).thenReturn(Arrays.asList(se1, se2, se3));
        when(violationLogRepository.countByExamId(1)).thenReturn(5L);
        
        // Mock cho Exam B
        when(studentExamRepository.findByExamExamId(2)).thenReturn(Collections.emptyList());
        when(violationLogRepository.countByExamId(2)).thenReturn(0L);

        List<TeacherExamResponse> res = violationLogService.getExamsByTeacher(5);
        
        assertEquals(2, res.size());
        
        TeacherExamResponse resA = res.stream().filter(r -> r.getExamId() == 1).findFirst().get();
        assertEquals(2L, resA.getStudentCount()); // Distinct count
        assertEquals(5L, resA.getViolationCount());
        assertEquals("Exam 1", resA.getExamName());
        assertEquals("Class A", resA.getClassName());

        TeacherExamResponse resB = res.stream().filter(r -> r.getExamId() == 2).findFirst().get();
        assertEquals(0L, resB.getStudentCount());
        assertEquals(0L, resB.getViolationCount());
    }

    @Test
    @DisplayName("getExamsByTeacher - Case: teacherId null")
    void getExamsByTeacher_IdNull_ShouldThrowRTE() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> violationLogService.getExamsByTeacher(null));
        assertEquals("Teacher ID is required", ex.getMessage());
    }

    @Test
    @DisplayName("getExamsByTeacher - Case: Đề thi thiếu lớp")
    void getExamsByTeacher_NoClass_ShouldThrowNPE() {
        mockExam.setClassEntity(null);
        when(examRepository.findByTeacherUserId(5)).thenReturn(Collections.singletonList(mockExam));
        assertThrows(NullPointerException.class, () -> violationLogService.getExamsByTeacher(5));
    }
}
