# ACCESS PAGES + RUN TEST GUIDE

Tài liệu này là runbook để chạy nhanh hệ thống, test luồng chính trên UI, và kiểm tra dữ liệu DB.

## 1) Chạy hệ thống để test

### Cách A (khuyến nghị): 1 lệnh Docker Compose toàn hệ

Từ thư mục gốc `AntiCheat`:

Chuẩn bị env chung (chỉ làm 1 lần):

```bash
cp .env.example .env
```

Sau đó chỉnh các giá trị trong `.env` nếu cần (đặc biệt là Cloudinary/API token).

```bash
docker compose -f docker-compose.test.yml up -d --build
```

Stack sẽ chạy:
- MySQL `3306`
- Redis `6379`
- Backend `8080`
- Frontend `4200`
- Anti-cheat `8081`
- Seed dữ liệu (`seed-db`)

Reset dữ liệu test về trạng thái chuẩn:

```bash
docker compose -f docker-compose.test.yml run --rm seed-db
```

Dừng toàn bộ:

```bash
docker compose -f docker-compose.test.yml down
```

### Cách B: Chạy local từng service

1) Backend dependencies:

```bash
cd last_project_backend/exam-test
docker compose up -d mysql redis
```

2) Backend app:

```bash
cd last_project_backend/exam-test
./mvnw spring-boot:run -Dspring-boot.run.arguments="--spring.config.additional-location=./application-local.yaml --server.port=8080"
```

3) Frontend:

```bash
cd last_project_frontend
npm install
npx ng serve front --configuration development
```

4) Anti-cheat (Docker):

```bash
cd project_anti_cheat
docker compose up -d --build
```

## 2) URL truy cập

- Frontend: http://localhost:4200
- Backend API: http://localhost:8080
- Anti-cheat API: http://localhost:8081

## 3) Tài khoản demo đăng nhập

Mật khẩu chung: **123456**

- ADMIN: `admin.demo@local.test`
- TEACHER: `teacher.demo@local.test`
- STUDENT: `student.demo@local.test`
- STUDENT bổ sung: `lehiep2004.lh@gmail.com`

## 4) ID dữ liệu demo để test route động

- `examId`: `1`
- `classId`: `1` (class demo chính)
- `teacherUserId`: `3`
- `studentUserId`: `4`
- `adminUserId`: `2`

## 5) Danh sách trang có thể truy cập

### Public

- `/login`
- `/register`

### Cần đăng nhập (mọi role)

- `/main/manage-account/:userId`
- `/main/class-detail/:classId`
- `/main/notifications`

Ví dụ nhanh:
- `http://localhost:4200/main/manage-account/2`
- `http://localhost:4200/main/manage-account/3`
- `http://localhost:4200/main/manage-account/4`
- `http://localhost:4200/main/class-detail/1`
- `http://localhost:4200/main/notifications`

### TEACHER

- `/main/create-class`
- `/main/create-test`
- `/main/my-class`
- `/main/exam-management`

### STUDENT

- `/main/my-class-student`
- `/main/my-test`
- `/main/test-history`
- `/main/pre-test/:examId`
- `/main/do-test/:examId`

Ví dụ:
- `http://localhost:4200/main/pre-test/1`
- `http://localhost:4200/main/do-test/1`

### ADMIN

- `/main/manage-user`
- `/main/manage-class`
- `/main/create-test`
- `/main/exam-management`

## 6) Cấu hình DB để kiểm tra dữ liệu

### DB backend local

Nguồn config chính:
- `last_project_backend/exam-test/application-local.yaml`
- `last_project_backend/exam-test/src/main/resources/application.yaml`

Thông số dùng để check nhanh:
- Host: `localhost`
- Port: `3306`
- Database: `online_exam_platform`
- User: `root`
- Password: `dnp220598`

### DB trong stack compose test

Nguồn config:
- `docker-compose.test.yml`
- `last_project_backend/exam-test/application-compose.yaml`

Từ máy host vẫn truy cập bằng:
- Host: `localhost`
- Port: `3306`
- Database: `online_exam_platform`
- User: `root`
- Password: `dnp220598`

## 7) Lệnh kiểm tra dữ liệu nhanh

### Xem trạng thái container

```bash
docker compose -f docker-compose.test.yml ps
```

### Liệt kê bảng

```bash
docker exec online_exam_mysql mysql -uroot -pdnp220598 -D online_exam_platform -e "SHOW TABLES;"
```

### Đếm dữ liệu chính

```bash
docker exec online_exam_mysql mysql -uroot -pdnp220598 -D online_exam_platform -e "
SELECT 'users' t, COUNT(*) c FROM users
UNION ALL SELECT 'classes', COUNT(*) FROM classes
UNION ALL SELECT 'student_classes', COUNT(*) FROM student_classes
UNION ALL SELECT 'posts', COUNT(*) FROM posts
UNION ALL SELECT 'questions_bank', COUNT(*) FROM questions_bank
UNION ALL SELECT 'answers', COUNT(*) FROM answers
UNION ALL SELECT 'exams', COUNT(*) FROM exams
UNION ALL SELECT 'exam_questions', COUNT(*) FROM exam_questions
UNION ALL SELECT 'notifications', COUNT(*) FROM notifications
UNION ALL SELECT 'student_exams', COUNT(*) FROM student_exams
UNION ALL SELECT 'student_answers', COUNT(*) FROM student_answers
UNION ALL SELECT 'violation_logs', COUNT(*) FROM violation_logs;
"
```

### Kiểm tra user + role

```bash
docker exec online_exam_mysql mysql -uroot -pdnp220598 -D online_exam_platform -e "
SELECT user_id, email, role_name FROM users ORDER BY user_id;
"
```

## 8) Checklist test nhanh (khuyến nghị)

1. Đăng nhập `teacher.demo@local.test` → vào `/main/my-class`, `/main/create-test`.
2. Đăng nhập `student.demo@local.test` → vào `/main/my-class-student`, `/main/pre-test/1`, `/main/do-test/1`.
3. Đăng nhập `admin.demo@local.test` → vào `/main/manage-user`, `/main/manage-class`.
4. Mở `/main/notifications` để xác nhận dữ liệu notification.
5. Chạy query DB để xác nhận bản ghi không bị rỗng sau test.

## 9) Troubleshooting ngắn

- Nếu vào route bị redirect về `/main`: sai role với route guard.
- Nếu không login được: reset seed `docker compose -f docker-compose.test.yml run --rm seed-db`.
- Nếu lỗi cổng: dừng service chiếm cổng rồi chạy lại stack.
