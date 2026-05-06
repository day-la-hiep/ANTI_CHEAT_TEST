DROP PROCEDURE IF EXISTS online_exam_platform.gen_questions_bank;

DELIMITER $$

CREATE DEFINER=`root`@`%`
PROCEDURE `online_exam_platform`.`gen_questions_bank`()
BEGIN

    INSERT INTO questions_bank (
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

        SELECT n + 1
        FROM nums
        WHERE n < 50
    )

    SELECT
        NULL,
        NOW(),

        ELT(
            (n % 3) + 1,
            'EASY',
            'MEDIUM',
            'HARD'
        ),

        NULL,

        CONCAT(
            'Sample question ',
            n,
            ': What is the answer for question ',
            n,
            '?'
        ),

        ELT(
            (n % 2) + 1,
            'MULTIPLE_CHOICE',
            'ESSAY'
        ),

        ELT(
            (n % 3) + 1,
            'Math',
            'Physics',
            'CS'
        ),

        NOW(),

        NULL,

        3

    FROM nums;

END$$

DELIMITER ;