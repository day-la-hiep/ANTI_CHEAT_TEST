select * from users u ;

select * from exams e ;

select * from classes c ;

select * from exam_questions eq ;

select * from student_exams se ;

select * from assignment_submissions t 

select * from student_answers sa ;

select * from 
student_answers sa 
join exams e on sa.exam_id  = e.exam_id 
join users u on u.user_id  = sa.student_id 
where e.exam_id  = 194;

select VERSION();

SELECT @@global.time_zone, @@session.time_zone;
SELECT NOW();



