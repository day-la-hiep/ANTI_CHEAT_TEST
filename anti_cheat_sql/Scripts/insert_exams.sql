DELIMITER $$

DROP PROCEDURE IF EXISTS gen_exams_and_questions $$

CREATE PROCEDURE gen_exams_and_questions()
BEGIN

    -- =========================
    -- 1. TẠO 200 EXAMS
    -- =========================

    INSERT INTO exams (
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

        SELECT n + 1
        FROM nums
        WHERE n < 200
    )
    SELECT
        NOW(),
        60,
        DATE_ADD(NOW(), INTERVAL 2 HOUR),
        CONCAT('Exam ', n),
        1,
        b'1',
        b'1',
        DATE_SUB(NOW(), INTERVAL 5 MINUTE),
        'PUBLISHED',
        ELT((n % 3) + 1, 'Math', 'Physics', 'CS'),
        100,
        NOW(),
        1,
        1
    FROM nums;

    -- =========================
    -- 2. GÁN RANDOM 10 QUESTIONS / EXAM
    -- =========================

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
	
	    -- chỉ lấy 200 exam mới tạo
	    WHERE e.exam_id >= (
	        SELECT MAX(exam_id) - 199
	        FROM exams
	    )
	
	    -- tránh duplicate key
	    AND NOT EXISTS (
	        SELECT 1
	        FROM exam_questions eq
	        WHERE eq.exam_id = e.exam_id
	          AND eq.question_id = q.question_id
	    )
	
	) t
	WHERE rn <= 10;
END $$

DELIMITER ;