SET FOREIGN_KEY_CHECKS = 0;

TRUNCATE TABLE student_answers;
TRUNCATE TABLE student_exams;
TRUNCATE TABLE violation_logs;
TRUNCATE TABLE exam_questions;
TRUNCATE TABLE answers;
TRUNCATE TABLE questions_bank;
TRUNCATE TABLE assignment_submissions;
TRUNCATE TABLE comments;
TRUNCATE TABLE posts;
TRUNCATE TABLE notifications;
TRUNCATE TABLE class_requests;
TRUNCATE TABLE student_classes;
TRUNCATE TABLE exams;
TRUNCATE TABLE classes;
TRUNCATE TABLE users;

SET FOREIGN_KEY_CHECKS = 1;

INSERT INTO users (user_id, avatar_url, created_at, email, full_name, is_active, password_hash, phone_number, role_name, updated_at, user_code)
VALUES
  (1, NULL, NOW(), 'lehiep2004.lh@gmail.com', 'Hiep', b'1', '$2a$10$k06SrWNCBtleD4fqd/Hei.mbOFtymfqDDuWkCxquF2CHp5FBnNgmO', '0123456789', 'STUDENT', NOW(), 'USER_DEMO_001'),
  (2, NULL, NOW(), 'admin.demo@local.test', 'Demo Admin', b'1', '$2a$10$k06SrWNCBtleD4fqd/Hei.mbOFtymfqDDuWkCxquF2CHp5FBnNgmO', '0900000001', 'ADMIN', NOW(), 'USER_DEMO_002'),
  (3, NULL, NOW(), 'teacher.demo@local.test', 'Demo Teacher', b'1', '$2a$10$k06SrWNCBtleD4fqd/Hei.mbOFtymfqDDuWkCxquF2CHp5FBnNgmO', '0900000002', 'TEACHER', NOW(), 'USER_DEMO_003'),
  (4, NULL, NOW(), 'student.demo@local.test', 'Demo Student', b'1', '$2a$10$k06SrWNCBtleD4fqd/Hei.mbOFtymfqDDuWkCxquF2CHp5FBnNgmO', '0900000003', 'STUDENT', NOW(), 'USER_DEMO_004');

INSERT INTO classes (class_id, class_code, class_name, created_at, description, is_active, updated_at, teacher_id)
VALUES
  (1, 'DEMOCLS01', 'Demo Class 01', NOW(), 'Lop demo de test chuc nang', b'1', NOW(), 3),
  (2, 'DEMOCLS02', 'Demo Class 02', NOW(), 'Lop demo thu 2', b'1', NOW(), 3);

INSERT INTO student_classes (class_id, student_id, joined_at)
VALUES
  (1, 4, NOW());

INSERT INTO posts (post_id, attachment_url, content, created_at, due_date, post_type, title, total_points, updated_at, class_id, teacher_id)
VALUES
  (1, NULL, 'Thong bao demo cho lop', NOW(), NULL, 'ANNOUNCEMENT', 'Chao mung lop Demo', NULL, NOW(), 1, 3),
  (2, NULL, 'Nop bai tap demo truoc han', NOW(), DATE_ADD(NOW(), INTERVAL 3 DAY), 'ASSIGNMENT', 'Bai tap demo so 1', 10, NOW(), 1, 3);

INSERT INTO comments (comment_id, content, created_at, updated_at, parent_comment_id, post_id, user_id)
VALUES
  (1, 'Em da doc thong bao', NOW(), NOW(), NULL, 1, 4);

INSERT INTO questions_bank (question_id, audio_url, created_at, difficulty_level, image_url, question_text, question_type, subject_name, updated_at, video_url, teacher_id)
VALUES
  (1, NULL, NOW(), 'EASY', NULL, '2 + 2 bang bao nhieu?', 'MULTIPLE_CHOICE', 'Toan', NOW(), NULL, 3);

INSERT INTO answers (answer_id, answer_text, is_correct, question_id)
VALUES
  (1, '3', b'0', 1),
  (2, '4', b'1', 1),
  (3, '5', b'0', 1);

INSERT INTO exams (exam_id, created_at, duration_minutes, end_time, exam_name, max_attempts, shuffle_answers, shuffle_questions, start_time, status, subject_name, total_score, updated_at, class_id, teacher_id)
VALUES
  (1, NOW(), 20, DATE_ADD(NOW(), INTERVAL 7 DAY), 'De thi demo 01', 1, b'1', b'1', NOW(), 'PUBLISHED', 'Toan', 10, NOW(), 1, 3);

INSERT INTO exam_questions (exam_id, question_id)
VALUES
  (1, 1);

INSERT INTO notifications (notification_id, created_at, is_read, message, notification_type, title, class_id, sender_id, user_id)
VALUES
  (1, NOW(), b'0', 'Ban da duoc them vao lop Demo', 'CLASS', 'Thong bao lop hoc', 1, 3, 4);

INSERT INTO student_exams (attempt_number, end_time, score, start_time, status, submit_time, video_url, exam_id, student_id)
VALUES
  (1, NOW(), 10, DATE_SUB(NOW(), INTERVAL 15 MINUTE), 'SUBMITTED', NOW(), NULL, 1, 4);

INSERT INTO student_answers (student_answer_id, created_at, answer_text, is_correct, updated_at, chosen_answer_id, question_id, exam_id, student_id)
VALUES
  (1, NOW(), '4', b'1', NOW(), 2, 1, 1, 4);

INSERT INTO violation_logs (violation_id, message, session_id, timestamp, violation_type, exam_id, student_id)
VALUES
  (1, 'Demo eye gaze event', 'demo-session-001', NOW(), 'EYE_GAZE', 1, 4);

INSERT INTO assignment_submissions (submission_id, earned_points, file_name, file_url, link_url, submission_type, submitted_at, updated_at, assignment_id, student_id)
VALUES
  (1, 9, 'demo-homework.pdf', 'https://example.com/demo-homework.pdf', NULL, 'FILE', NOW(), NOW(), 2, 4);

INSERT INTO class_requests (request_id, requested_at, class_id, student_id)
VALUES
  (1, NOW(), 2, 1);

ALTER TABLE users AUTO_INCREMENT = 5;
ALTER TABLE classes AUTO_INCREMENT = 3;
ALTER TABLE posts AUTO_INCREMENT = 3;
ALTER TABLE comments AUTO_INCREMENT = 2;
ALTER TABLE questions_bank AUTO_INCREMENT = 2;
ALTER TABLE answers AUTO_INCREMENT = 4;
ALTER TABLE exams AUTO_INCREMENT = 2;
ALTER TABLE notifications AUTO_INCREMENT = 2;
ALTER TABLE violation_logs AUTO_INCREMENT = 2;
ALTER TABLE assignment_submissions AUTO_INCREMENT = 2;
ALTER TABLE class_requests AUTO_INCREMENT = 2;
ALTER TABLE student_answers AUTO_INCREMENT = 2;
