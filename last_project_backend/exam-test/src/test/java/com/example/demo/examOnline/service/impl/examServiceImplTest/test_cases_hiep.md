# 📑 Tổng Hợp Kịch Bản Kiểm Thử (Full Technical Specification)

Tài liệu này định nghĩa cấu trúc dữ liệu Input/Output cho `ExamServiceimpl`. Mọi kiểm thử phải tuân thủ đúng các thuộc tính và giá trị được liệt kê dưới đây.

---

## 1. getListExam (Danh Sách Đề Cần Làm)
| Tên Test | Mục tiêu Test | Input (Data chi tiết) | Output (Object Response & DB Change) |
| :--- | :--- | :--- | :--- |
| **Tìm kiếm chuẩn** | Lọc theo ID SV và Lớp (1 kết quả). | `Filter(1, 10)`, `Page(0, 10)` | **Res**: `Page.totalElements=1`, `content=[ER(100)]` |
| **Tìm thấy nhiều bài** | Xử lý danh sách có nhiều đề thi. | `Filter(1, 10)`, `Page(0, 10)` -> 3 bài | **Res**: `Page.totalElements=3`, `content.size=3` |
| **Danh sách rỗng** | Xử lý khi không có bài nào. | `examRepo.getListExams(...)` -> `Page.empty()` | **Res**: `Page.totalElements=0`, `Page.content=[]` |
| **Thiếu ID SV** | Validate studentId bắt buộc. | `request.studentId=null` | `throw IllegalArgumentException("studentId is required")` |
| **Thiếu ID Lớp** | Validate classId bắt buộc. | `request.classId=null` | `throw IllegalArgumentException("classId is required")` |
| **Request null** | Validate đối tượng request. | `getListExam(null, pageable)` | `throw RuntimeException("request is null")` |
| **Pageable null** | Validate đối tượng phân trang. | `getListExam(request, null)` | `throw RuntimeException("pageable is null")` |

---

## 2. getOrBuildExamSnapshot (Tạo Snapshot Đề Thi)
| Tên Test | Mục tiêu Test | Input (Data chi tiết) | Output (Object Response & DB Change) |
| :--- | :--- | :--- | :--- |
| **Mã đề thi null** | Validate ID đề thi. | `examId=null` | `throw RuntimeException("examId is null")` |
| **Đề thi không tồn tại** | Kiểm tra ID không hợp lệ. | `examId=999` | `throw RuntimeException("Exam not found: 999")` |
| **Thời gian thi null** | Kiểm tra trường bắt buộc. | `Exam(id=1, durationMinutes=null)` | `throw RuntimeException("Duration minutes not found")` |
| **Lớp học null** | Kiểm tra liên kết lớp. | `Exam(id=1, classEntity=null)` | `throw RuntimeException("Class information not found")` |
| **Giáo viên null** | Kiểm tra tác giả đề thi. | `Exam(id=1, teacher=null)` | `throw RuntimeException("Exam teacher not found")` |
| **Khoảng thời gian sai** | Chặn lỗi Logic thời gian. | `Exam(startTime=10:00, endTime=09:00)` | `throw RuntimeException("Invalid exam time range")` |
| **Loại câu hỏi null** | Kiểm tra trường dữ liệu Q. | `QuestionsBank(id=11, questionType=null)` | `throw RuntimeException("Question type not found")` |
| **Mức độ khó null** | Kiểm tra trường dữ liệu Q. | `QuestionsBank(id=11, difficultyLevel=null)` | `throw RuntimeException("Difficulty level not found")` |
| **Đúng/Sai null** | Kiểm tra trường dữ liệu Ans. | `Answer(id=201, isCorrect=null)` | `throw RuntimeException("Answer correctness not found")` |
| **Đề không câu hỏi** | Chặn đề rỗng. | `examQuestionRepo.getExamQuestion(1)` -> `[]` | `throw RuntimeException("Exam must have at least one question")` |
| **Câu hỏi không đáp án** | Chặn câu hỏi lỗi. | `QuestionsBank(id=11, answers=[])` | `throw RuntimeException("Question must have at least one answer")` |
| **Thiếu đáp án đúng** | Đảm bảo tính khả thi. | `QuestionsBank(answers=[Answer(isCorrect=false)])` | `throw RuntimeException("Question must have at least one correct answer")` |
| **Snapshot thành công** | Build Snapshot hoàn chỉnh. | `Exam(id=1)` + `QuestionsBank(id=11, answers=[ID:201, correct:true])` | **Res**: `ExamSnapshot(examId=1, questions=[QuestionSnapshot(id=11)])`<br>**DB**: `Redis.set("exam_snapshot:1", snapshot)` |
| **Truy xuất Cache** | Tối ưu hóa hiệu năng. | `examCacheService.getExam(1)` -> `Snapshot != null` | **Res**: `ExamSnapshot(examId=1, ...)`<br>**Verify**: `examRepo.findById` NOT called. |

---

## 3. getExamPaper (Lấy Đề Thi)
| Tên Test | Mục tiêu Test | Input (Data chi tiết) | Output (Object Response & DB Change) |
| :--- | :--- | :--- | :--- |
| **Mã đề thi null** | Validate ID đề thi. | `examId=null` | `throw RuntimeException("examId is null")` |
| **Mã sinh viên null** | Validate ID sinh viên. | `studentId=null` | `throw RuntimeException("studentId is null")` |
| **Đề có 1 câu hỏi** | Xử lý kịch bản tối thiểu. | `Snapshot(questions=[Q101])` | **Res**: `ExamPaperResponse(questions.size=1)` |
| **Thứ tự nguyên bản** | Shuffle (F/F). | `Snapshot(shuffleQ=F, shuffleA=F, questions=[101, 102])` | **Res**: `ExamPaperResponse(questions[0].id=101, questions[1].id=102)` |
| **Trộn câu hỏi** | Shuffle (T/F). | `Snapshot(shuffleQ=T, shuffleA=F, questions=[101, 102, 103])` | **Res**: `ExamPaperResponse(questions.size=3, order != [101, 102, 103])` |
| **Trộn đáp án** | Shuffle (F/T). | `Snapshot(shuffleQ=F, shuffleA=T, answers=[201, 202, 203])` | **Res**: `QuestionResponse(answers.size=3, order != [201, 202, 203])` |
| **Đề không tồn tại** | Xử lý truy xuất lỗi. | `getOrBuildExamSnapshot(999)` -> `Exception` | `throw RuntimeException("Exam not found")` |

---

## 4. gradeExam (Chấm Điểm Bài Thi)
| Tên Test | Mục tiêu Test | Input (Data chi tiết) | Output (Object Response & DB Change) |
| :--- | :--- | :--- | :--- |
| **Request null** | Validate Request. | `gradeExam(null)` | `throw RuntimeException("request is null")` |
| **Mã đề thi null** | Validate ID trong request. | `SubmitExamRequest(examId=null)` | `throw RuntimeException("examId is null")` |
| **Mã sinh viên null** | Validate ID trong request. | `SubmitExamRequest(studentId=null)` | `throw RuntimeException("studentId is null")` |
| **Danh sách đáp án null** | Validate List answers. | `SubmitExamRequest(answers=null)` | `throw RuntimeException("answers list is null")` |
| **Mã câu hỏi null** | Validate ID trong SubmitItem. | `SubmitItem(questionId=null, answerId=201)` | `throw RuntimeException("questionId in answers is null")` |
| **Mã câu trả lời null** | Validate ID trong SubmitItem. | `SubmitItem(questionId=101, answerId=null)` | `throw RuntimeException("answerId in answers is null")` |
| **Đề thi không tồn tại** | Xử lý Snapshot không có. | `examCache.get(999)` -> `null` + `examRepo.find(999)` -> `empty` | `throw RuntimeException("Exam not found")` |
| **Chưa có phiên thi** | Kiểm tra trạng thái dự thi. | `studentExamRepo.findBy(10, 1)` -> `empty` | `throw RuntimeException("No active exam session found for student. Cannot grade.")` |
| **Integrated Happy Path** | Chấm tổng hợp (Đ/S/T). | `Snapshot`: Q101(Ans:201=T), Q102(Ans:204=T), Q103(Ans:206=T)<br>`Request.answers`: [Item(101, 201), Item(102, 205)] | **Res**: `GradeExamResponse(score=3.33, correctAnswers=1, totalQuestions=3)`<br>**DB**: `studentExamRepo.save(StudentExam(status=GRADED, score=3.33))` |

---

## 5. forceSubmitExam (Ép Nộp Bài Vi Phạm)
| Tên Test | Mục tiêu Test | Input (Data chi tiết) | Output (Object Response & DB Change) |
| :--- | :--- | :--- | :--- |
| **Đề thi không tồn tại** | Xử lý Snapshot lỗi. | `examId=999` | `throw RuntimeException("Exam not found")` |
| **Ép nộp thành công** | Xử lý vi phạm eye_gaze. | `Request(1, 10, "eye_gaze")` + `Snapshot(size=10)` | **Res**: `GradeExamResponse(score=0.0, correct=0, total=10)`<br>**DB**: `studentExamRepo.save(status=SUBMITTED, score=0.0)`, `studentAnswerRepo.save(10 items, chosen=null, correct=false)` |
| **Chưa có phiên thi** | Kiểm tra trạng thái SV. | `studentExamRepo.findBy(10, 1)` -> `empty` | `throw RuntimeException("No active exam session found for student. Cannot force submit.")` |
| **request null** | Validate request body. | `forceSubmitExam(null)` | `throw RuntimeException("request is null")` |
| **Mã đề thi null** | Validate ID đề thi. | `ForceSubmitExamRequest(examId=null)` | `throw RuntimeException("examId is null")` |
| **Mã sinh viên null** | Validate ID sinh viên. | `ForceSubmitExamRequest(studentId=null)` | `throw RuntimeException("studentId is null")` |

---

## 6. saveVideoUrl (Lưu Video Giám Sát)
| Tên Test | Mục tiêu Test | Input (Data chi tiết) | Output (Object Response & DB Change) |
| :--- | :--- | :--- | :--- |
| **Mã đề thi null** | Validate ID đề thi. | `examId=null` | `throw RuntimeException("examId is null")` |
| **Mã sinh viên null** | Validate ID sinh viên. | `studentId=null` | `throw RuntimeException("studentId is null")` |
| **Video URL null** | Validate URL video. | `videoUrl=null` | `throw RuntimeException("videoUrl is null")` |
| **Video URL rỗng** | Validate chuỗi rỗng. | `videoUrl=""` | `throw RuntimeException("videoUrl is empty")` |
| **Cập nhật bài đã nộp** | Chỉ update duy nhất videoUrl. | `StudentExam(status=SUBMITTED, score=8.5, videoUrl="old")` | **DB**: `studentExamRepo.save(...)` -> **Verify**: Chỉ `videoUrl="new"`, `status=SUBMITTED` & `score=8.5` giữ nguyên. |
| **Lỗi chưa bắt đầu thi** | Chặn up video trái phép. | `studentExamRepo.findBy(10, 1)` -> `empty` | `throw RuntimeException("Cannot save video: Exam session has not started.")` |

---

> [!IMPORTANT]
> **Quy tắc tính CorrectAnswers**: 
> - Nếu `SUBMITTED`: Không tính (mặc định 0).
> - Nếu `GRADED`: Tính dựa trên **so khớp ID** giữa đáp án đã chọn và đáp án đúng trong Snapshot (Không dùng cờ `isCorrect`).

## 7. getTestHistory (Lịch Sử Thi)
| Tên Test | Mục tiêu Test | Input (Data chi tiết) | Output (Object Response & DB Change) |
| :--- | :--- | :--- | :--- |
| **Mã sinh viên null** | Validate ID sinh viên. | `studentId = null` | `throw RuntimeException("Student ID cannot be null")` |
| **Lịch sử rỗng** | Trả về list rỗng. | `studentExamRepo.findHistory(10)` -> `[]` | **Res**: `List.size=0` |
| **Lịch sử 1 bài** | SUBMITTED: Không tính số câu đúng. | `StudentExam(status=SUBMITTED, score=8.5, total=10)` | **Res**: `TestHistoryResponse(correctAnswers=0)` |
| **Lịch sử nhiều bài** | Kiểm tra danh sách nhiều trạng thái. | 1. `GRADED(score=10, total=10)`<br>2. `SUBMITTED(score=5, total=10)` | **Res**: `List.size=2`<br>- Bài 1: `correctAnswers=10`<br>- Bài 2: `correctAnswers=0` |
| **Quy tắc ID Matching** | Chấm tổng hợp (Đ/S/T) dựa trên ID. | **Snapshot**: Q101(Correct:1), Q102(Correct:3), Q103(Correct:5)<br>**DBAnswers**: [SA(Q:101, chosen:1), SA(Q:102, chosen:4), SA(Q:103, chosen:null)] | **Res**: `TestHistoryResponse(correctAnswers=1)` (Chỉ Q101 đúng) |
| **Điểm số null** | Xử lý bài chưa có điểm. | `StudentExam(score=null)` | **Res**: `TestHistoryResponse(score=null, correctAnswers=0)` |
| **Lỗi data: Thiếu đề** | Xử lý mồ côi bản ghi. | `StudentExam(exam=null)` | `throw RuntimeException("Exam reference not found in history")` |

---

## 8. getExamResultDetail (Chi Tiết Kết Quả)
| Tên Test | Mục tiêu Test | Input (Data chi tiết) | Output (Object Response & DB Change) |
| :--- | :--- | :--- | :--- |
| **Mã đề thi null** | Validate ID đề thi. | `examId=null` | `throw RuntimeException("examId is null")` |
| **Mã sinh viên null** | Validate ID sinh viên. | `studentId=null` | `throw RuntimeException("studentId is null")` |
| **Bài thi không tồn tại** | Xử lý dữ liệu không có. | `studentExamRepo.findBy(1, 10)` -> `empty` | `throw RuntimeException("Student exam not found")` |
| **Chưa được chấm** | Chặn xem khi status != GRADED. | `StudentExam(status=SUBMITTED)` \|\| `IN_PROGRESS` | `throw RuntimeException("Cannot view result: Exam has not been graded yet.")` |
| **Integrated Integrity Path** | Kiểm tra so khớp ID (Matching). | **Snapshot**: <br>- Q101(AnsCorrect:1)<br>- Q102(AnsCorrect:3)<br>- Q103(AnsCorrect:5)<br>**DB Answers**: <br>- SA(Q:101, chosen:1, dbFlag:F)<br>- SA(Q:102, chosen:4, dbFlag:T)<br>- SA(Q:103, chosen:null) | **Res**: `ExamResultDetailResponse`:<br>- `total`: 3, `correct`: 1<br>- `Q[0](id:101).isCorrect`: **true** (1==1)<br>- `Q[1](id:102).isCorrect`: **false** (4!=3)<br>- `Q[2](id:103).isCorrect`: **false** (null) |