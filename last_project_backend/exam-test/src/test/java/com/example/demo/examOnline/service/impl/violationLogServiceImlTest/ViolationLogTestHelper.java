package com.example.demo.examOnline.service.impl.violationLogServiceImlTest;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.example.demo.examOnline.domain.enums.ViolationType;

@Component
public final class ViolationLogTestHelper {
    private final JdbcTemplate jdbcTemplate;
    
    
    @Autowired
    public ViolationLogTestHelper(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
    }

    public record UserSeed(
            int userId,
            String email,
            String passwordHash,
            String fullName,
            String phoneNumber,
            String avatarUrl,
            String userCode,
            String roleName,
            boolean isActive,
            Timestamp createdAt,
            Timestamp updatedAt) {
    }

    public record ClassSeed(
            int classId,
            String className,
            String classCode,
            String description,
            int teacherId,
            boolean isActive,
            Timestamp createdAt,
            Timestamp updatedAt) {
    }

    public record ExamSeed(
            int examId,
            String examName,
            String subjectName,
            int durationMinutes,
            double totalScore,
            Timestamp startTime,
            Timestamp endTime,
            boolean shuffleQuestions,
            boolean shuffleAnswers,
            int maxAttempts,
            String status,
            Timestamp createdAt,
            Timestamp updatedAt,
            int classId,
            int teacherId) {
    }

    public record StudentExamSeed(
            int studentId,
            int examId,
            String videoUrl,
            Timestamp startedTime,
            Timestamp submittedTime) {
    }

    public record ViolationLogSeed(
            int violationId,
            int examId,
            int studentId,
            ViolationType violationType,
            String message,
            String sessionId,
            Timestamp timestamp) {
    }

    public void seedUser(UserSeed seed) {
        Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
        Objects.requireNonNull(seed, "seed is required");

        jdbcTemplate.update(
                "MERGE INTO users (user_id, email, password_hash, full_name, phone_number, avatar_url, user_code, role_name, is_active, created_at, updated_at) KEY (user_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                seed.userId(), seed.email(), seed.passwordHash(), seed.fullName(), seed.phoneNumber(), seed.avatarUrl(),
                seed.userCode(), seed.roleName(), seed.isActive() ? 1 : 0, seed.createdAt(), seed.updatedAt());
    }

    public void seedClass(ClassSeed seed) {
        Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
        Objects.requireNonNull(seed, "seed is required");

        jdbcTemplate.update(
                "MERGE INTO classes (class_id, class_name, class_code, description, teacher_id, is_active, created_at, updated_at) KEY (class_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                seed.classId(), seed.className(), seed.classCode(), seed.description(), seed.teacherId(),
                seed.isActive() ? 1 : 0, seed.createdAt(), seed.updatedAt());
    }

    public void seedStudentClass(int studentId, int classId, Timestamp joinedAt) {
        Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
        Objects.requireNonNull(joinedAt, "joinedAt is required");

        jdbcTemplate.update(
                "MERGE INTO student_classes (student_id, class_id, joined_at) KEY (student_id, class_id) VALUES (?, ?, ?)",
                studentId, classId, joinedAt);
    }

    public void seedExam(ExamSeed seed) {
        Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
        Objects.requireNonNull(seed, "seed is required");

        jdbcTemplate.update(
                "MERGE INTO exams (exam_id, exam_name, subject_name, duration_minutes, total_score, start_time, end_time, shuffle_questions, shuffle_answers, max_attempts, status, created_at, updated_at, class_id, teacher_id) KEY (exam_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                seed.examId(), seed.examName(), seed.subjectName(), seed.durationMinutes(), seed.totalScore(),
                seed.startTime(), seed.endTime(), seed.shuffleQuestions() ? 1 : 0, seed.shuffleAnswers() ? 1 : 0,
                seed.maxAttempts(), seed.status(), seed.createdAt(), seed.updatedAt(), seed.classId(), seed.teacherId());
    }

    public void seedStudentExam(StudentExamSeed seed) {
        Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
        Objects.requireNonNull(seed, "seed is required");

        jdbcTemplate.update(
                "MERGE INTO student_exams (student_id, exam_id, video_url, start_time, submit_time) KEY (student_id, exam_id) VALUES (?, ?, ?, ?, ?)",
                seed.studentId(), seed.examId(), seed.videoUrl(), seed.startedTime(), seed.submittedTime());
    }

    public void seedViolationLog(ViolationLogSeed seed) {
        Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
        Objects.requireNonNull(seed, "seed is required");

        jdbcTemplate.update(
                "MERGE INTO violation_logs (violation_id, exam_id, student_id, violation_type, message, session_id, timestamp) KEY (violation_id) VALUES (?, ?, ?, ?, ?, ?, ?)",
                seed.violationId(), seed.examId(), seed.studentId(), seed.violationType().name(),
                seed.message(), seed.sessionId(), seed.timestamp());
    }

    public void seedCoreData(int teacherId, int studentId, int classId) {
        LocalDateTime now = LocalDateTime.now();

        seedUser(new UserSeed(
                teacherId,
                "teacher-" + teacherId + "-" + java.util.UUID.randomUUID() + "@example.com",
                "teacher-hash-" + teacherId,
                "Teacher " + teacherId,
                "090000000" + teacherId,
                null,
                "T-" + teacherId + "-" + java.util.UUID.randomUUID(),
                "TEACHER",
                true,
                Timestamp.valueOf(now.minusDays(2)),
                Timestamp.valueOf(now.minusDays(1))));

        seedUser(new UserSeed(
                studentId,
                "student-" + studentId + "-" + java.util.UUID.randomUUID() + "@example.com",
                "student-hash-" + studentId,
                "Student " + studentId,
                "091000000" + studentId,
                null,
                "S-" + studentId + "-" + java.util.UUID.randomUUID(),
                "STUDENT",
                true,
                Timestamp.valueOf(now.minusDays(2)),
                Timestamp.valueOf(now.minusDays(1))));

        seedClass(new ClassSeed(
                classId,
                "Class " + classId,
                "CLASS-" + classId + "-" + java.util.UUID.randomUUID(),
                "Test class " + classId,
                teacherId,
                true,
                Timestamp.valueOf(now.minusDays(2)),
                Timestamp.valueOf(now.minusDays(1))));

        seedStudentClass(studentId, classId, Timestamp.valueOf(now.minusDays(1)));
    }
}
