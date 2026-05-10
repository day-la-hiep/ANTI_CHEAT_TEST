# Module Test Quản Lý Bài Thi

Đây là module test tách riêng cho phần **Quản lý bài thi**, đặt theo cùng quy ước tên với các test hiện có trong dự án:
- `examServiceImplTest`
- `violationLogServiceImlTest`

## Cấu trúc thư mục

- `examServiceImplTest/ExamServiceimplCreateExamTest.java`
- `examServiceImplTest/ExamServiceimplCreateRandomExamTest.java`
- `examServiceImplTest/ExamServiceimplUpdateExamQuestionsTest.java`
- `examServiceImplTest/ExamServiceimplAssignExamToClassTest.java`
- `examServiceImplTest/ExamServiceTestHelper.java`
- `violationLogServiceImlTest/ViolationLogServiceImplGetStudentsByExamTest.java`
- `violationLogServiceImlTest/ViolationLogServiceImplGetExamsByTeacherTest.java`
- `violationLogServiceImlTest/ViolationLogTestHelper.java`

## Mapping file test -> hàm service

### ExamServiceimpl.java

- `ExamServiceimplCreateExamTest.java`
  - Hàm chính: `createExam(CreateExamRequest request)`
- `ExamServiceimplCreateRandomExamTest.java`
  - Hàm chính: `createRandomExam(CreateRandomExamRequest request)`
- `ExamServiceimplUpdateExamQuestionsTest.java`
  - Hàm chính: `updateExamQuestions(Integer examId, UpdateExamQuestionsRequest request)`
- `ExamServiceimplAssignExamToClassTest.java`
  - Hàm chính: kiểm tra logic gán lớp trong `createExam(...)`
  - Kiểm tra phụ (nếu cần): lọc theo lớp trong `getListExam(ExamFilterRequest request, Pageable pageable)`
- `ExamServiceTestHelper.java`
  - File hỗ trợ seed dữ liệu test, không phải file test trực tiếp cho một hàm service

### ViolationLogServiceImpl.java

- `ViolationLogServiceImplGetStudentsByExamTest.java`
  - Hàm chính: `getStudentsByExam(Integer examId)`
- `ViolationLogServiceImplGetExamsByTeacherTest.java`
  - Hàm chính: `getExamsByTeacher(Integer teacherId)`
- `ViolationLogTestHelper.java`
  - File hỗ trợ seed dữ liệu test, không phải file test trực tiếp cho một hàm service

## Mapping theo nghiệp vụ

- Tạo đề thi
- Sinh đề ngẫu nhiên theo mức độ khó
- Cấu hình bài thi (danh sách câu hỏi)
- Gán bài thi cho lớp học
- Theo dõi số lượng sinh viên đã làm bài
