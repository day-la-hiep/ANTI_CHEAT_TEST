CREATE DEFINER=`root`@`%` PROCEDURE `online_exam_platform`.`gen_questions_bank`()
BEGIN
    -- =============================================================
    -- TẠO HOẶC CẬP NHẬT 50 CÂU HỎI MẪU (ID cố định từ 1-50)
    -- =============================================================
    
    INSERT INTO questions_bank (
        question_id, -- Chỉ định ID cố định
        audio_url,
        created_at,
        difficulty_level,
        image_url,
        question_text,
        question_type,
        subject_name,
        updated_at,
        video_url,
        teacher_id
    )
    WITH RECURSIVE nums AS (
        SELECT 1 AS n
        UNION ALL
        SELECT n + 1 FROM nums WHERE n < 50
    )
    SELECT 
        n, -- question_id chạy từ 1 đến 50
        NULL,
        NOW(),
        ELT((n % 3) + 1, 'EASY', 'MEDIUM', 'HARD'),
        NULL,
        CONCAT('Sample question ', n, ': What is the answer for question ', n, '?'),
        ELT((n % 2) + 1, 'MULTIPLE_CHOICE', 'ESSAY'),
        ELT((n % 3) + 1, 'Math', 'Physics', 'CS'),
        NOW(),
        NULL,
        3
    FROM nums
    ON DUPLICATE KEY UPDATE
        difficulty_level = VALUES(difficulty_level),
        question_text = VALUES(question_text),
        question_type = VALUES(question_type),
        subject_name = VALUES(subject_name),
        updated_at = NOW();

END;