package com.example.demo.examOnline.service.impl.classServiceImplTest;

import java.sql.Timestamp;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class ClassServiceTestHelper {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public void clearData() {

        jdbcTemplate.execute("DELETE FROM student_classes");
        jdbcTemplate.execute("DELETE FROM class_requests");
        jdbcTemplate.execute("DELETE FROM classes");
        jdbcTemplate.execute("DELETE FROM users");
    }

    public void seedUser(UserSeed seed) {

        String sql = """
                INSERT INTO users
                (user_id, email, password_hash, full_name,
                 phone_number, avatar_url, user_code,
                 role_name, is_active, created_at, updated_at)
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
                seed.updatedAt());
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
                seed.updatedAt());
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
}
