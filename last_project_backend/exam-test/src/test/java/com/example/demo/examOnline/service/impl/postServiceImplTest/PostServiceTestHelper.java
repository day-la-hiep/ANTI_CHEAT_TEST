package com.example.demo.examOnline.service.impl.postServiceImplTest;

import java.sql.Timestamp;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class PostServiceTestHelper {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public void seedUser(UserSeed seed) {
        String sql = """
                INSERT INTO users
                (user_id, email, password_hash, full_name, phone_number,
                 avatar_url, user_code, role_name, is_active, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(sql,
                seed.userId(),
                seed.email(),
                seed.passwordHash(),
                seed.fullName(),
                seed.phoneNumber(),
                seed.avatarUrl(),
                seed.userCode(),
                seed.roleName(),
                seed.isActive(),
                seed.createdAt(),
                seed.updatedAt()
        );
    }

    public void seedClass(ClassSeed seed) {
        String sql = """
                INSERT INTO classes
                (class_id, class_name, class_code, description,
                 teacher_id, is_active, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(sql,
                seed.classId(),
                seed.className(),
                seed.classCode(),
                seed.description(),
                seed.teacherId(),
                seed.isActive(),
                seed.createdAt(),
                seed.updatedAt()
        );
    }

    public void seedPost(PostSeed seed) {
        String sql = """
                INSERT INTO posts
                (post_id, class_id, teacher_id, title, content,
                 post_type, due_date, total_points, attachment_url,
                 created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(sql,
                seed.postId(),
                seed.classId(),
                seed.teacherId(),
                seed.title(),
                seed.content(),
                seed.postType(),
                seed.dueDate(),
                seed.totalPoints(),
                seed.attachmentUrl(),
                seed.createdAt(),
                seed.updatedAt()
        );
    }

    public void seedAssignmentSubmission(AssignmentSubmissionSeed seed) {
        String sql = """
                INSERT INTO assignment_submissions
                (submission_id, assignment_id, student_id,
                 submission_type, link_url, file_url,
                 file_name, submitted_at, updated_at, earned_points)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(sql,
                seed.submissionId(),
                seed.assignmentId(),
                seed.studentId(),
                seed.submissionType(),
                seed.linkUrl(),
                seed.fileUrl(),
                seed.fileName(),
                seed.submittedAt(),
                seed.updatedAt(),
                seed.earnedPoints()
        );
    }

    // =========================
    // RECORDS
    // =========================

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
            Timestamp updatedAt
    ) {
    }

    public record ClassSeed(
            int classId,
            String className,
            String classCode,
            String description,
            int teacherId,
            boolean isActive,
            Timestamp createdAt,
            Timestamp updatedAt
    ) {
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
            Timestamp updatedAt
    ) {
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
            Double earnedPoints
    ) {
    }
}
