package com.example.demo.examOnline.service.impl.examServiceImplTest;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.domain.enums.QuestionType;

@Component("examOnlineExamServiceTestHelper")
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

        public record StudentExamSeed(
                        int studentId,
                        int examId,
                        String videoUrl,
                        Timestamp startedTime,
                        Timestamp submittedTime) {
        }

        public record StudentExamAttemptSeed(
                        int studentId,
                        int examId,
                        int attemptNumber,
                        Timestamp endTime,
                        Double score,
                        Timestamp startTime,
                        String status,
                        Timestamp submitTime,
                        String videoUrl) {
        }

        public record StudentAnswerSeed(
                        boolean isCorrect,
                        Integer chosenAnswerId,
                        int questionId,
                        int studentId,
                        int examId) {
        }

        public void seedUser(UserSeed seed) {
                Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
                Objects.requireNonNull(seed, "seed is required");

                jdbcTemplate.update(
                                "INSERT INTO users (user_id, email, password_hash, full_name, phone_number, avatar_url, user_code, role_name, is_active, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE email = VALUES(email), password_hash = VALUES(password_hash), full_name = VALUES(full_name), phone_number = VALUES(phone_number), avatar_url = VALUES(avatar_url), user_code = VALUES(user_code), role_name = VALUES(role_name), is_active = VALUES(is_active), created_at = VALUES(created_at), updated_at = VALUES(updated_at)",
                                seed.userId(), seed.email(), seed.passwordHash(), seed.fullName(), seed.phoneNumber(),
                                seed.avatarUrl(),
                                seed.userCode(), seed.roleName(), seed.isActive() ? 1 : 0, seed.createdAt(),
                                seed.updatedAt());
        }

        public void seedClass(ClassSeed seed) {
                Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
                Objects.requireNonNull(seed, "seed is required");

                jdbcTemplate.update(
                                "INSERT INTO classes (class_id, class_name, class_code, description, teacher_id, is_active, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE class_name = VALUES(class_name), class_code = VALUES(class_code), description = VALUES(description), teacher_id = VALUES(teacher_id), is_active = VALUES(is_active), created_at = VALUES(created_at), updated_at = VALUES(updated_at)",
                                seed.classId(), seed.className(), seed.classCode(), seed.description(),
                                seed.teacherId(),
                                seed.isActive() ? 1 : 0, seed.createdAt(), seed.updatedAt());
        }

        public void seedExam(ExamSeed seed) {
                Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
                Objects.requireNonNull(seed, "seed is required");

                jdbcTemplate.update(
                                "INSERT INTO exams (exam_id, exam_name, subject_name, duration_minutes, total_score, start_time, end_time, shuffle_questions, shuffle_answers, max_attempts, status, created_at, updated_at, class_id, teacher_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE exam_name = VALUES(exam_name), subject_name = VALUES(subject_name), duration_minutes = VALUES(duration_minutes), total_score = VALUES(total_score), start_time = VALUES(start_time), end_time = VALUES(end_time), shuffle_questions = VALUES(shuffle_questions), shuffle_answers = VALUES(shuffle_answers), max_attempts = VALUES(max_attempts), status = VALUES(status), created_at = VALUES(created_at), updated_at = VALUES(updated_at), class_id = VALUES(class_id), teacher_id = VALUES(teacher_id)",
                                seed.examId(), seed.examName(), seed.subjectName(), seed.durationMinutes(),
                                seed.totalScore(),
                                seed.startTime(), seed.endTime(), seed.shuffleQuestions() ? 1 : 0,
                                seed.shuffleAnswers() ? 1 : 0,
                                seed.maxAttempts(), seed.status(), seed.createdAt(), seed.updatedAt(), seed.classId(),
                                seed.teacherId());
        }

        public void seedQuestion(QuestionSeed seed) {
                Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
                Objects.requireNonNull(seed, "seed is required");

                jdbcTemplate.update(
                                "INSERT INTO questions_bank (question_id, question_text, question_type, difficulty_level, subject_name, teacher_id, audio_url, image_url, video_url, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE question_text = VALUES(question_text), question_type = VALUES(question_type), difficulty_level = VALUES(difficulty_level), subject_name = VALUES(subject_name), teacher_id = VALUES(teacher_id), audio_url = VALUES(audio_url), image_url = VALUES(image_url), video_url = VALUES(video_url), created_at = VALUES(created_at), updated_at = VALUES(updated_at)",
                                seed.questionId(), seed.questionText(), seed.questionType().name(),
                                seed.difficultyLevel().name(),
                                seed.subjectName(), seed.teacherId(), seed.audioUrl(), seed.imageUrl(), seed.videoUrl(),
                                seed.createdAt(),
                                seed.updatedAt());
        }

        public void seedAnswers(int questionId, List<AnswerSeed> answers) {
                Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
                Objects.requireNonNull(answers, "answers is required");

                for (AnswerSeed answer : answers) {
                        Objects.requireNonNull(answer, "answer is required");
                        jdbcTemplate.update(
                                        "INSERT INTO answers (answer_id, answer_text, is_correct, question_id) VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE answer_text = VALUES(answer_text), is_correct = VALUES(is_correct), question_id = VALUES(question_id)",
                                        answer.answerId(), answer.answerText(), answer.isCorrect() ? 1 : 0, questionId);
                }
        }

        public void linkExamQuestion(int examId, int questionId) {
                Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");

                jdbcTemplate.update(
                                "INSERT INTO exam_questions (exam_id, question_id) VALUES (?, ?) ON DUPLICATE KEY UPDATE exam_id = VALUES(exam_id), question_id = VALUES(question_id)",
                                examId, questionId);
        }

        public void seedStudentClass(int studentId, int classId, Timestamp joinedAt) {
                Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
                Objects.requireNonNull(joinedAt, "joinedAt is required");

                jdbcTemplate.update(
                                "INSERT INTO student_classes (student_id, class_id, joined_at) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE joined_at = VALUES(joined_at)",
                                studentId, classId, joinedAt);
        }

        public void seedStudentExam(StudentExamSeed seed) {
                Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
                Objects.requireNonNull(seed, "seed is required");

                jdbcTemplate.update(
                                "INSERT INTO student_exams (student_id, exam_id, video_url, start_time, submit_time) VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE video_url = VALUES(video_url), start_time = VALUES(start_time), submit_time = VALUES(submit_time)",
                                seed.studentId(), seed.examId(), seed.videoUrl(), seed.startedTime(),
                                seed.submittedTime());
        }

        public void seedStudentExamAttempt(StudentExamAttemptSeed seed) {
                Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
                Objects.requireNonNull(seed, "seed is required");
                Objects.requireNonNull(seed.startTime(), "startTime is required");
                Objects.requireNonNull(seed.status(), "status is required");

                jdbcTemplate.update(
                                "INSERT INTO student_exams (attempt_number, end_time, score, start_time, status, submit_time, video_url, exam_id, student_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                                seed.attemptNumber(), seed.endTime(), seed.score(), seed.startTime(),
                                seed.status(), seed.submitTime(), seed.videoUrl(), seed.examId(), seed.studentId());
        }

        public void seedStudentAnswer(StudentAnswerSeed seed) {
                Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
                Objects.requireNonNull(seed, "seed is required");

                jdbcTemplate.update(
                                "INSERT INTO student_answers (is_correct, chosen_answer_id, question_id, student_id, exam_id) VALUES (?, ?, ?, ?, ?)",
                                seed.isCorrect() ? 1 : 0,
                                seed.chosenAnswerId(),
                                seed.questionId(),
                                seed.studentId(),
                                seed.examId());
        }

        public Integer findAnswerIdByQuestionAndCorrectness(int questionId, boolean isCorrect) {
                Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");

                return jdbcTemplate.queryForObject(
                                "SELECT answer_id FROM answers WHERE question_id = ? AND is_correct = ? LIMIT 1",
                                Integer.class,
                                questionId,
                                isCorrect ? 1 : 0);
        }

        public List<Integer> findAnswerIdsByExamAndQuestion(int examId, int questionId) {
                Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");

                return jdbcTemplate.queryForList(
                                "SELECT answer_id FROM answers WHERE answer_id IN (SELECT answer_id FROM exam_questions WHERE exam_id = ? AND question_id = ?)",
                                Integer.class,
                                examId,
                                questionId);
        }

        public void seedStudentAnswerWithText(Boolean isCorrect, Integer chosenAnswerId, int questionId, int studentId,
                        int examId, String answerText) {
                Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");

                jdbcTemplate.update(
                                "INSERT INTO student_answers (answer_text, is_correct, question_id, chosen_answer_id, student_id, exam_id) VALUES (?, ?, ?, ?, ?, ?)",
                                answerText,
                                isCorrect,
                                questionId,
                                chosenAnswerId,
                                studentId,
                                examId);
        }

        public void seedQuestionWithAnswers(int examId, int questionId,
                        String questionText, QuestionType type, DifficultyLevel level, int teacherId,
                        List<String> answersText,
                        List<Boolean> answersCorrect) {
                LocalDateTime now = LocalDateTime.now();
                seedQuestionWithAnswers(examId,
                                new QuestionSeed(questionId, questionText, type, level, "Math", teacherId,
                                                Timestamp.valueOf(now.minusDays(1)), Timestamp.valueOf(now), null, null,
                                                null),
                                buildAnswerSeeds(questionId, answersText, answersCorrect));
        }

        public void seedQuestionWithAnswers(int examId, QuestionSeed questionSeed,
                        List<AnswerSeed> answers) {
                seedQuestion(questionSeed);
                seedAnswers(questionSeed.questionId(), answers);
                linkExamQuestion(examId, questionSeed.questionId());
        }

        private static List<AnswerSeed> buildAnswerSeeds(int questionId, List<String> answersText,
                        List<Boolean> answersCorrect) {
                Objects.requireNonNull(answersText, "answersText is required");
                Objects.requireNonNull(answersCorrect, "answersCorrect is required");

                if (answersText.size() != answersCorrect.size()) {
                        throw new IllegalArgumentException("answersText and answersCorrect must have the same size");
                }

                List<AnswerSeed> answers = new java.util.ArrayList<>();
                for (int i = 0; i < answersText.size(); i++) {
                        answers.add(new AnswerSeed(questionId * 10 + i + 1, answersText.get(i), answersCorrect.get(i)));
                }
                return answers;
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

        public void seedCoreData(UserSeed teacher, UserSeed student,
                        ClassSeed classSeed,
                        Timestamp joinedAt) {
                seedUser( teacher);
                seedUser( student);
                seedClass( classSeed);
                seedStudentClass( student.userId(), classSeed.classId(), joinedAt);
        }

        public void seedExam(int examId, String examName, String subjectName,
                        int classId, int studentId, int teacherId) {
                LocalDateTime now = LocalDateTime.now();
                seedExam(new ExamSeed(
                                examId,
                                examName,
                                subjectName,
                                60,
                                10.0,
                                Timestamp.valueOf(now.minusHours(1)),
                                Timestamp.valueOf(now.plusDays(1)),
                                false,
                                false,
                                1,
                                "PUBLISHED",
                                Timestamp.valueOf(now.minusDays(1)),
                                Timestamp.valueOf(now.minusHours(2)),
                                classId,
                                teacherId));

                seedStudentExam(
                                new StudentExamSeed(studentId, examId, null, Timestamp.valueOf(now.minusMinutes(30)),
                                                Timestamp.valueOf(now)));
        }

        public void seedStudentExam(int studentId, int examId, String videoUrl) {
                LocalDateTime now = LocalDateTime.now();
                seedStudentExam(new StudentExamSeed(studentId, examId, videoUrl,
                                Timestamp.valueOf(now.minusMinutes(30)), Timestamp.valueOf(now)));
        }
}
