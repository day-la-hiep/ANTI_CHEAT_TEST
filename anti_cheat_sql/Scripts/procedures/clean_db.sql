CREATE PROCEDURE online_exam_platform.clean_db_data()

BEGIN
    DECLARE done INT DEFAULT FALSE;
    DECLARE cmd VARCHAR(512);
    -- Lấy danh sách lệnh truncate vào cursor
    DECLARE cur CURSOR FOR 
        SELECT CONCAT('TRUNCATE TABLE ', table_schema, '.', table_name)
        FROM information_schema.tables 
        WHERE table_schema = 'online_exam_platform' 
          AND table_name NOT IN ('users', 'roles', 'classes', 'student_classes');

    DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = TRUE;

    SET FOREIGN_KEY_CHECKS = 0;
    OPEN cur;

    read_loop: LOOP
        FETCH cur INTO cmd;
        IF done THEN LEAVE read_loop; END IF;
        
        -- Chuẩn bị và thực thi SQL động
        SET @sql_text = cmd;
        PREPARE stmt FROM @sql_text;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END LOOP;

    CLOSE cur;
    SET FOREIGN_KEY_CHECKS = 1;
END;