CREATE DEFINER=`root`@`%` PROCEDURE `online_exam_platform`.`gen_exams_and_questions`()
BEGIN
    -- =========================
    -- 1. TẠO HOẶC CẬP NHẬT 200 EXAMS (ID từ 1-200)
    -- =========================
    
    INSERT INTO exams (
        exam_id, 
        created_at,
        duration_minutes,
        end_time,
        exam_name,
        max_attempts,
        shuffle_answers,
        shuffle_questions,
        start_time,
        status,
        subject_name,
        total_score,
        updated_at,
        class_id,
        teacher_id
    )
    WITH RECURSIVE nums AS (
        SELECT 1 AS n
        UNION ALL
        SELECT n + 1 FROM nums WHERE n < 200
    )
    SELECT 
        n, -- exam_id cố định từ 1-200
        NOW(), 
        60, 
        DATE_ADD(NOW(), INTERVAL 2 HOUR), -- end_time mới
        CONCAT('Exam ', n), 
        1, 
        b'1', 
        b'1',
        DATE_SUB(NOW(), INTERVAL 5 MINUTE), -- start_time mới
        'PUBLISHED',
        ELT((n % 3) + 1, 'Math', 'Physics', 'CS'),
        100, 
        NOW(), 
        1, 
        3
    FROM nums
    ON DUPLICATE KEY UPDATE
        exam_name = VALUES(exam_name),
        subject_name = VALUES(subject_name),
        start_time = VALUES(start_time), -- Cập nhật lại start_time
        end_time = VALUES(end_time),     -- Cập nhật lại end_time
        updated_at = NOW(),
        status = VALUES(status);

    -- =========================
    -- 2. LÀM MỚI 10 CÂU HỎI CHO MỖI EXAM
    -- =========================
    
    -- Xóa các liên kết cũ để tránh trùng lặp dữ liệu khi chạy lại
    DELETE FROM exam_questions WHERE exam_id BETWEEN 1 AND 200;

    INSERT INTO exam_questions (exam_id, question_id)
    SELECT exam_id, question_id
    FROM (
        SELECT 
            e.exam_id,
            q.question_id,
            ROW_NUMBER() OVER (
                PARTITION BY e.exam_id 
                ORDER BY RAND()
            ) AS rn
        FROM exams e
        CROSS JOIN questions_bank q
        WHERE e.exam_id BETWEEN 1 AND 200
    ) t
    WHERE rn <= 10;

END;