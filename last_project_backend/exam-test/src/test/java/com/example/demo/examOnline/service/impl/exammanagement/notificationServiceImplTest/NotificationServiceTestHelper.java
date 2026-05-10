package com.example.demo.examOnline.service.impl.exammanagement.notificationServiceImplTest;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public final class NotificationServiceTestHelper {
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public NotificationServiceTestHelper(JdbcTemplate jdbcTemplate) {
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

    public record StudentClassSeed(
            int studentId,
            int classId,
            Timestamp joinedAt) {
    }

    public record NotificationSeed(
            int notificationId,
            String title,
            String message,
            String notificationType,
            boolean isRead,
            Timestamp createdAt,
            int userId,
            Integer classId,
            Integer senderId) {
    }

    public record PostSeed(
            int postId,
            int classId,
            int teacherId,
            String title,
            String content,
            String postType,
            Timestamp dueDate,
            Double totalPoints,
            String attachmentUrl,
            Timestamp createdAt,
            Timestamp updatedAt) {
    }

    public record AssignmentSubmissionSeed(
            int submissionId,
            int assignmentId,
            int studentId,
            String submissionType,
            String linkUrl,
            String fileUrl,
            String fileName,
            Timestamp submittedAt,
            Timestamp updatedAt,
            Double earnedPoints) {
    }

    public void seedUser(UserSeed seed) {
        Objects.requireNonNull(seed, "seed is required");
        jdbcTemplate.update(
                "INSERT INTO users (user_id, email, password_hash, full_name, phone_number, avatar_url, user_code, role_name, is_active, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE email = VALUES(email), password_hash = VALUES(password_hash), full_name = VALUES(full_name), phone_number = VALUES(phone_number), avatar_url = VALUES(avatar_url), user_code = VALUES(user_code), role_name = VALUES(role_name), is_active = VALUES(is_active), created_at = VALUES(created_at), updated_at = VALUES(updated_at)",
                seed.userId(), seed.email(), seed.passwordHash(), seed.fullName(), seed.phoneNumber(), seed.avatarUrl(),
                seed.userCode(), seed.roleName(), seed.isActive() ? 1 : 0, seed.createdAt(), seed.updatedAt());
    }

    public void seedClass(ClassSeed seed) {
        Objects.requireNonNull(seed, "seed is required");
        jdbcTemplate.update(
                "INSERT INTO classes (class_id, class_name, class_code, description, teacher_id, is_active, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE class_name = VALUES(class_name), class_code = VALUES(class_code), description = VALUES(description), teacher_id = VALUES(teacher_id), is_active = VALUES(is_active), created_at = VALUES(created_at), updated_at = VALUES(updated_at)",
                seed.classId(), seed.className(), seed.classCode(), seed.description(), seed.teacherId(),
                seed.isActive() ? 1 : 0, seed.createdAt(), seed.updatedAt());
    }

    public void seedStudentClass(StudentClassSeed seed) {
        Objects.requireNonNull(seed, "seed is required");
        jdbcTemplate.update(
                "INSERT INTO student_classes (student_id, class_id, joined_at) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE joined_at = VALUES(joined_at)",
                seed.studentId(), seed.classId(), seed.joinedAt());
    }

    public void seedNotification(NotificationSeed seed) {
        Objects.requireNonNull(seed, "seed is required");
        jdbcTemplate.update(
                "INSERT INTO notifications (notification_id, title, message, notification_type, is_read, created_at, user_id, class_id, sender_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE title = VALUES(title), message = VALUES(message), notification_type = VALUES(notification_type), is_read = VALUES(is_read), created_at = VALUES(created_at), user_id = VALUES(user_id), class_id = VALUES(class_id), sender_id = VALUES(sender_id)",
                seed.notificationId(), seed.title(), seed.message(), seed.notificationType(), seed.isRead() ? 1 : 0,
                seed.createdAt(), seed.userId(), seed.classId(), seed.senderId());
    }

    public void seedPost(PostSeed seed) {
        Objects.requireNonNull(seed, "seed is required");
        jdbcTemplate.update(
                "INSERT INTO posts (post_id, class_id, teacher_id, title, content, post_type, due_date, total_points, attachment_url, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE class_id = VALUES(class_id), teacher_id = VALUES(teacher_id), title = VALUES(title), content = VALUES(content), post_type = VALUES(post_type), due_date = VALUES(due_date), total_points = VALUES(total_points), attachment_url = VALUES(attachment_url), created_at = VALUES(created_at), updated_at = VALUES(updated_at)",
                seed.postId(), seed.classId(), seed.teacherId(), seed.title(), seed.content(), seed.postType(),
                seed.dueDate(), seed.totalPoints(), seed.attachmentUrl(), seed.createdAt(), seed.updatedAt());
    }

    public void seedAssignmentSubmission(AssignmentSubmissionSeed seed) {
        Objects.requireNonNull(seed, "seed is required");
        jdbcTemplate.update(
                "INSERT INTO assignment_submissions (submission_id, assignment_id, student_id, submission_type, link_url, file_url, file_name, submitted_at, updated_at, earned_points) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE assignment_id = VALUES(assignment_id), student_id = VALUES(student_id), submission_type = VALUES(submission_type), link_url = VALUES(link_url), file_url = VALUES(file_url), file_name = VALUES(file_name), submitted_at = VALUES(submitted_at), updated_at = VALUES(updated_at), earned_points = VALUES(earned_points)",
                seed.submissionId(), seed.assignmentId(), seed.studentId(), seed.submissionType(),
                seed.linkUrl(), seed.fileUrl(), seed.fileName(), seed.submittedAt(), seed.updatedAt(), seed.earnedPoints());
    }

    public void seedTeacherStudentClass(int teacherId, int studentId, int classId) {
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

        seedStudentClass(new StudentClassSeed(studentId, classId, Timestamp.valueOf(now.minusDays(1))));
    }

    public void seedStudentsToClass(int classId, List<Integer> studentIds) {
        LocalDateTime now = LocalDateTime.now();
        for (Integer studentId : studentIds) {
            seedStudentClass(new StudentClassSeed(studentId, classId, Timestamp.valueOf(now.minusDays(1))));
        }
    }
}
