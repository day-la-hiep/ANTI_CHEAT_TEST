package com.example.demo.examOnline.service.impl.exammanagement.examServiceImplTest;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.domain.enums.QuestionType;

@Component("examManagementExamServiceTestHelper")
public final class ExamServiceTestHelper {
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public ExamServiceTestHelper(JdbcTemplate jdbcTemplate) {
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

    public record QuestionSeed(
            int questionId,
            String questionText,
            QuestionType questionType,
            DifficultyLevel difficultyLevel,
            String subjectName,
            Integer teacherId,
            Timestamp createdAt,
            Timestamp updatedAt,
            String audioUrl,
            String imageUrl,
            String videoUrl) {
    }

    public record AnswerSeed(int answerId, String answerText, boolean isCorrect) {
    }

    public record StudentExamAttemptSeed(
            int studentId,
            int examId,
            Integer attemptNumber,
            Timestamp endTime,
            Double score,
            Timestamp startTime,
            String status,
            Timestamp submitTime,
            String videoUrl) {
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

    public void seedExam(ExamSeed seed) {
        Objects.requireNonNull(seed, "seed is required");
        jdbcTemplate.update(
                "INSERT INTO exams (exam_id, exam_name, subject_name, duration_minutes, total_score, start_time, end_time, shuffle_questions, shuffle_answers, max_attempts, status, created_at, updated_at, class_id, teacher_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE exam_name = VALUES(exam_name), subject_name = VALUES(subject_name), duration_minutes = VALUES(duration_minutes), total_score = VALUES(total_score), start_time = VALUES(start_time), end_time = VALUES(end_time), shuffle_questions = VALUES(shuffle_questions), shuffle_answers = VALUES(shuffle_answers), max_attempts = VALUES(max_attempts), status = VALUES(status), created_at = VALUES(created_at), updated_at = VALUES(updated_at), class_id = VALUES(class_id), teacher_id = VALUES(teacher_id)",
                seed.examId(), seed.examName(), seed.subjectName(), seed.durationMinutes(), seed.totalScore(),
                seed.startTime(), seed.endTime(), seed.shuffleQuestions() ? 1 : 0, seed.shuffleAnswers() ? 1 : 0,
                seed.maxAttempts(), seed.status(), seed.createdAt(), seed.updatedAt(), seed.classId(), seed.teacherId());
    }

    public void seedQuestion(QuestionSeed seed) {
        Objects.requireNonNull(seed, "seed is required");
        jdbcTemplate.update(
                "INSERT INTO questions_bank (question_id, question_text, question_type, difficulty_level, subject_name, teacher_id, audio_url, image_url, video_url, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE question_text = VALUES(question_text), question_type = VALUES(question_type), difficulty_level = VALUES(difficulty_level), subject_name = VALUES(subject_name), teacher_id = VALUES(teacher_id), audio_url = VALUES(audio_url), image_url = VALUES(image_url), video_url = VALUES(video_url), created_at = VALUES(created_at), updated_at = VALUES(updated_at)",
                seed.questionId(), seed.questionText(), seed.questionType().name(), seed.difficultyLevel().name(),
                seed.subjectName(), seed.teacherId(), seed.audioUrl(), seed.imageUrl(), seed.videoUrl(), seed.createdAt(),
                seed.updatedAt());
    }

    public void seedAnswers(int questionId, List<AnswerSeed> answers) {
        Objects.requireNonNull(answers, "answers is required");
        for (AnswerSeed answer : answers) {
            jdbcTemplate.update(
                    "INSERT INTO answers (answer_id, answer_text, is_correct, question_id) VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE answer_text = VALUES(answer_text), is_correct = VALUES(is_correct), question_id = VALUES(question_id)",
                    answer.answerId(), answer.answerText(), answer.isCorrect() ? 1 : 0, questionId);
        }
    }

    public void seedStudentClass(int studentId, int classId, Timestamp joinedAt) {
        jdbcTemplate.update(
                "INSERT INTO student_classes (student_id, class_id, joined_at) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE joined_at = VALUES(joined_at)",
                studentId, classId, joinedAt);
    }

    public void seedStudentExamAttempt(StudentExamAttemptSeed seed) {
        Objects.requireNonNull(seed, "seed is required");
        Objects.requireNonNull(seed.startTime(), "startTime is required");
        Objects.requireNonNull(seed.status(), "status is required");

        jdbcTemplate.update(
                "INSERT INTO student_exams (student_id, exam_id, attempt_number, end_time, score, start_time, status, submit_time, video_url) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE attempt_number = VALUES(attempt_number), end_time = VALUES(end_time), score = VALUES(score), start_time = VALUES(start_time), status = VALUES(status), submit_time = VALUES(submit_time), video_url = VALUES(video_url)",
                seed.studentId(), seed.examId(), seed.attemptNumber(), seed.endTime(), seed.score(),
                seed.startTime(), seed.status(), seed.submitTime(), seed.videoUrl());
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
