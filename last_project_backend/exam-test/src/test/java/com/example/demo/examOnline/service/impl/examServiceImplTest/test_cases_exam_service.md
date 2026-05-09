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
| **ID đề thi bắt buộc** | Validate ID đề thi. | `examId=null` | `throw RuntimeException("examId is required")` |
| **Đề thi không tồn tại** | Kiểm tra ID không hợp lệ. | `examId=999` | `throw RuntimeException("Exam not found: 999")` |
| **Tạo Snapshot mới (Cache Miss)** | Build Snapshot hoàn chỉnh. | `Exam(id=1)` + `QuestionsBank(id=11, answers=[ID:201, correct:true])` | **Res**: `ExamSnapshot(examId=1, questions=[QuestionSnapshot(id=11)])`<br>**DB**: `Redis.set("exam_snapshot:1", snapshot)` |
| **Lấy Snapshot từ Cache (Cache Hit)** | Tối ưu hóa hiệu năng. | `examCacheService.getExam(1)` -> `Snapshot != null` | **Res**: `ExamSnapshot(examId=1, ...)`<br>**Verify**: `examRepo.findById` NOT called. |
| **Dữ liệu tùy chọn bị thiếu (Lớp/GV)** | Kiểm tra an toàn dữ liệu. | `Exam(class=null, teacher=null)` + `Question(teacher=null)` | **Res**: `ExamSnapshot(className=null, teacherName=null, q.teacherName=null)` |


---

## 3. getExamPaper (Lấy Đề Thi)
| Tên Test | Mục tiêu Test | Input (Data chi tiết) | Output (Object Response & DB Change) |
| :--- | :--- | :--- | :--- |
| **Mã đề thi null** | Validate ID đề thi. | `examId=null` | `throw RuntimeException("examId is required")` |
| **Mã sinh viên null** | Validate ID sinh viên. | `studentId=null` | `throw RuntimeException("studentId is required")` |
| **Đề có 1 câu hỏi** | Xử lý kịch bản tối thiểu. | `Snapshot(questions=[Q101])` | **Res**: `ExamPaperResponse` (Kiểm tra sâu: thông tin chung, 1 câu hỏi, đủ 4 đáp án) |
| **Thứ tự nguyên bản** | Shuffle (F/F). | `Snapshot(shuffleQ=F, shuffleA=F, questions=[101, 102])` | **Res**: `ExamPaperResponse` (Kiểm tra sâu: khớp chính xác thứ tự với Snapshot) |
| **Trộn câu hỏi** | Shuffle (T/F). | `Snapshot(shuffleQ=T, shuffleA=F, questions=[101, 102, 103])` | **Res**: `ExamPaperResponse` (Kiểm tra sâu: đầy đủ các trường, thứ tự câu hỏi bị xáo trộn) |
| **Trộn đáp án** | Shuffle (F/T). | `Snapshot(shuffleQ=F, shuffleA=T, answers=[201, 202, 203, 204])` | **Res**: `ExamPaperResponse` (Kiểm tra sâu: đủ 4 đáp án, nội dung khớp, thứ tự đáp án bị xáo trộn) |
| **Trộn toàn bộ đề** | Shuffle (T/T). | `Snapshot(shuffleQ=T, shuffleA=T)` | **Res**: `ExamPaperResponse` (Kiểm tra sâu: toàn bộ câu hỏi và đáp án đều bị xáo trộn vị trí) |
| **Đề không tồn tại** | Xử lý truy xuất lỗi. | `getOrBuildExamSnapshot(999)` -> `Exception` | `throw RuntimeException("Exam not found: 999")` |

---

## 4. gradeExam (Chấm Điểm Bài Thi)
| Tên Test | Mục tiêu Test | Input (Data chi tiết) | Output (Object Response & DB Change) |
| :--- | :--- | :--- | :--- |
| **Request null** | Validate request bắt buộc. | `gradeExam(null)` | `throw RuntimeException("request is null")` |
| **Mã đề thi null** | Validate examId bắt buộc. | `SubmitExamRequest(examId=null)` | `throw RuntimeException("examId is null")` |
| **Mã sinh viên null** | Validate studentId bắt buộc. | `SubmitExamRequest(studentId=null)` | `throw RuntimeException("studentId is null")` |
| **Danh sách đáp án null** | Validate danh sách answers bắt buộc. | `SubmitExamRequest(answers=null)` | `throw RuntimeException("answers list is null")` |
| **Mã câu hỏi null** | Validate questionId trong answers item. | `SubmitItem(questionId=null, answerId=201)` | `throw RuntimeException("questionId in answers is null")` |
| **Đề thi không tồn tại** | Kiểm tra throw đúng khi không tìm thấy đề. | `examCache.get(999)` -> `null` + `examRepo.find(999)` -> `empty` | `throw RuntimeException("Exam not found: 999")` |
| **Chưa có phiên thi** | Chặn chấm điểm khi chưa có session active. | `studentExamRepo.findBy(10, 1)` -> `empty` | `throw RuntimeException("No active exam session found for student. Cannot grade.")` |
| **Integrated Happy Path** | Kiểm tra deep assert response và persist đúng từng answer, bao gồm nhánh chọn đáp án tồn tại nhưng sai (`anyMatch(...) == false`). | `Snapshot`: Q101(Ans:201=T), Q102(Ans:204=T, 205=F), Q103(Ans:206=T)<br>`Request.answers`: [Item(101, 201), Item(102, 205)] | **Res**: `GradeExamResponse(score=3.33, correctAnswers=1, totalQuestions=3, details=[(101,201,true),(102,205,false),(103,null,false)])`<br>**DB**: `studentExamRepo.save(StudentExam(status=SUBMITTED, score=3.33))` |
| **Không có câu hỏi trong đề** | Kiểm tra nhánh `total == 0`. | `Snapshot(questions=[])`, `Request.answers=[]` | **Res**: `GradeExamResponse(score=0.0, correctAnswers=0, totalQuestions=0, details=[])`<br>**DB**: `studentExamRepo.save(StudentExam(status=SUBMITTED, score=0.0))` |

---

## 5. forceSubmitExam (Ép Nộp Bài Vi Phạm)
| Tên Test | Mục tiêu Test | Input (Data chi tiết) | Output (Object Response & DB Change) |
| :--- | :--- | :--- | :--- |
| **Đề thi không tồn tại** | Xử lý Snapshot lỗi. | `examId=999` | `throw RuntimeException("Exam not found: 999")` |
| **Ép nộp thành công** | Xử lý vi phạm eye_gaze. | `Request(1, 10, "eye_gaze")` + `Snapshot(size=2)` | **Res**: `GradeExamResponse(score=0.0, correct=0, total=2)`<br>**DB**: `studentExamRepo.save(status=SUBMITTED, score=0.0)`, `studentAnswerRepo.save(2 items, chosen=null, correct=false)` |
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
> [!NOTE]
> **Trạng thái hiện tại**: Các case ID matching được viết theo logic mong muốn (spec-first). Nếu service production vẫn suy ra `correctAnswers` từ `score` hoặc cờ DB, test sẽ fail có chủ đích để lộ gap logic.

> [!TIP]
> **Đồng bộ theo unit test**: `ExamServiceimplGetTestHistoryTest` (input mock dùng `studentExamRepository.findTestHistoryByStudentId(...)`).

| Tên Test | Mục tiêu Test | Input (Data chi tiết) | Output (Object Response & DB Change) |
| :--- | :--- | :--- | :--- |
| **Mã sinh viên null** | Kiểm tra hàm throw khi thiếu studentId. | `studentId = null` | `throw RuntimeException("Student ID cannot be null")` |
| **Lịch sử rỗng** | Trả về list rỗng. | `studentExamRepository.findTestHistoryByStudentId(10, statuses)` -> `[]` | **Res**: `List.size=0` |
| **Lịch sử 1 bài** | Kiểm tra SUBMITTED luôn trả `correctAnswers=0` dù có StudentAnswer đúng/sai. | `StudentExam(status=SUBMITTED, score=8.5, total=2)` + `StudentAnswers=[đúng, sai]` | **Res**: `TestHistoryResponse(correctAnswers=0)` |
| **Lịch sử nhiều bài** | Kiểm tra deep assert danh sách nhiều trạng thái và số câu đúng tính theo ID matching cho bài GRADED. | 1. `GRADED(score=10.0)` + `StudentAnswers(Đ/S/T)`<br>2. `SUBMITTED(score=5.0)` + `StudentAnswers(Đ)` | **Res**: `List.size=2`<br>- Bài 1: `correctAnswers=1`<br>- Bài 2: `correctAnswers=0` |
| **Quy tắc ID Matching** | Kiểm tra số câu đúng dựa trên `StudentAnswer.chosenAnswerId == correctAnswerId`, bỏ qua DB flag và không suy ngược từ score. | `StudentExam(status=GRADED, score=9.99)` + `StudentAnswers=[đúng, sai, null]` | **Res**: `TestHistoryResponse(correctAnswers=1)` |
| **Điểm số null** | Kiểm tra giữ nguyên score null và `correctAnswers=0`. | `StudentExam(score=null)` | **Res**: `TestHistoryResponse(score=null, correctAnswers=0)` |
| **Lỗi data: Thiếu đề** | Kiểm tra throw khi `StudentExam.exam` null. | `StudentExam(exam=null)` | `throw RuntimeException("Exam reference not found in history")` |

---

## 8. getExamResultDetail (Chi Tiết Kết Quả)
| Tên Test | Mục tiêu Test | Input (Data chi tiết) | Output (Object Response & DB Change) |
| :--- | :--- | :--- | :--- |
| **Mã đề thi null** | Kiểm tra throw khi thiếu examId. | `examId=null` | `throw RuntimeException("examId is null")` |
| **Mã sinh viên null** | Kiểm tra throw khi thiếu studentId. | `studentId=null` | `throw RuntimeException("studentId is null")` |
| **Bài thi không tồn tại** | Xử lý dữ liệu không có. | `studentExamRepo.findBy(1, 10)` -> `empty` | `throw RuntimeException("Student exam not found")` |
| **Chưa được chấm** | Kiểm tra throw khi status != GRADED. | `StudentExam(status=SUBMITTED)` \|\| `IN_PROGRESS` | `throw RuntimeException("Cannot view result: Exam has not been graded yet.")` |
| **Integrated Integrity Path** | Kiểm tra deep assert toàn bộ response và `isCorrect` theo ID matching (không dùng `StudentAnswer.isCorrect`). | **Snapshot**: <br>- Q101(AnsCorrect:1)<br>- Q102(AnsCorrect:3)<br>- Q103(AnsCorrect:5)<br>**DB Answers**: <br>- SA(Q:101, chosen:1, dbFlag:F)<br>- SA(Q:102, chosen:4, dbFlag:T)<br>- SA(Q:103, chosen:null) | **Res**: `ExamResultDetailResponse`:<br>- `total`: 3, `correct`: 1<br>- `Q[0](id:101).isCorrect`: **true** (1==1)<br>- `Q[1](id:102).isCorrect`: **false** (4!=3)<br>- `Q[2](id:103).isCorrect`: **false** (null) |