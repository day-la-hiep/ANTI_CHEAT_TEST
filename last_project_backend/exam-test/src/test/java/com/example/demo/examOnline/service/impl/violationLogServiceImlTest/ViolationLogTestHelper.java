package com.example.demo.examOnline.service.impl.violationLogServiceImlTest;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Objects;

import org.junit.jupiter.api.AutoClose;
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
                "INSERT INTO users (user_id, email, password_hash, full_name, phone_number, avatar_url, user_code, role_name, is_active, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE email = VALUES(email), password_hash = VALUES(password_hash), full_name = VALUES(full_name), phone_number = VALUES(phone_number), avatar_url = VALUES(avatar_url), user_code = VALUES(user_code), role_name = VALUES(role_name), is_active = VALUES(is_active), created_at = VALUES(created_at), updated_at = VALUES(updated_at)",
                seed.userId(), seed.email(), seed.passwordHash(), seed.fullName(), seed.phoneNumber(), seed.avatarUrl(),
                seed.userCode(), seed.roleName(), seed.isActive() ? 1 : 0, seed.createdAt(), seed.updatedAt());
    }

    public void seedClass(ClassSeed seed) {
        Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
        Objects.requireNonNull(seed, "seed is required");

        jdbcTemplate.update(
                "INSERT INTO classes (class_id, class_name, class_code, description, teacher_id, is_active, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE class_name = VALUES(class_name), class_code = VALUES(class_code), description = VALUES(description), teacher_id = VALUES(teacher_id), is_active = VALUES(is_active), created_at = VALUES(created_at), updated_at = VALUES(updated_at)",
                seed.classId(), seed.className(), seed.classCode(), seed.description(), seed.teacherId(),
                seed.isActive() ? 1 : 0, seed.createdAt(), seed.updatedAt());
    }

    public void seedStudentClass(int studentId, int classId, Timestamp joinedAt) {
        Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
        Objects.requireNonNull(joinedAt, "joinedAt is required");

        jdbcTemplate.update(
                "INSERT INTO student_classes (student_id, class_id, joined_at) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE joined_at = VALUES(joined_at)",
                studentId, classId, joinedAt);
    }

    public void seedExam(ExamSeed seed) {
        Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
        Objects.requireNonNull(seed, "seed is required");

        jdbcTemplate.update(
                "INSERT INTO exams (exam_id, exam_name, subject_name, duration_minutes, total_score, start_time, end_time, shuffle_questions, shuffle_answers, max_attempts, status, created_at, updated_at, class_id, teacher_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE exam_name = VALUES(exam_name), subject_name = VALUES(subject_name), duration_minutes = VALUES(duration_minutes), total_score = VALUES(total_score), start_time = VALUES(start_time), end_time = VALUES(end_time), shuffle_questions = VALUES(shuffle_questions), shuffle_answers = VALUES(shuffle_answers), max_attempts = VALUES(max_attempts), status = VALUES(status), created_at = VALUES(created_at), updated_at = VALUES(updated_at), class_id = VALUES(class_id), teacher_id = VALUES(teacher_id)",
                seed.examId(), seed.examName(), seed.subjectName(), seed.durationMinutes(), seed.totalScore(),
                seed.startTime(), seed.endTime(), seed.shuffleQuestions() ? 1 : 0, seed.shuffleAnswers() ? 1 : 0,
                seed.maxAttempts(), seed.status(), seed.createdAt(), seed.updatedAt(), seed.classId(), seed.teacherId());
    }

    public void seedStudentExam(StudentExamSeed seed) {
        Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
        Objects.requireNonNull(seed, "seed is required");

        jdbcTemplate.update(
                "INSERT INTO student_exams (student_id, exam_id, video_url, start_time, submit_time) VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE video_url = VALUES(video_url), start_time = VALUES(start_time), submit_time = VALUES(submit_time)",
                seed.studentId(), seed.examId(), seed.videoUrl(), seed.startedTime(), seed.submittedTime());
    }

    public void seedViolationLog(ViolationLogSeed seed) {
        Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
        Objects.requireNonNull(seed, "seed is required");

        jdbcTemplate.update(
                "INSERT INTO violation_logs (violation_id, exam_id, student_id, violation_type, message, session_id, timestamp) VALUES (?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE exam_id = VALUES(exam_id), student_id = VALUES(student_id), violation_type = VALUES(violation_type), message = VALUES(message), session_id = VALUES(session_id), timestamp = VALUES(timestamp)",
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
