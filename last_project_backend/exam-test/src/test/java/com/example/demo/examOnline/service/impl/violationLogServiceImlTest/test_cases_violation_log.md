# Test Cases - ViolationLogService

Nguồn đồng bộ: `ViolationLogServiceImplTest`.

## logViolation
| Case | Input | Kỳ vọng |
| :--- | :--- | :--- |
| **Thiếu studentId** | `examId=1, studentId=null, violationType=EYE_GAZE, sessionId="S1"` | `RuntimeException("studentId is required")`; `save(...)` **không** được gọi |
| **Thiếu examId** | `examId=null, studentId=10, violationType=EYE_GAZE, sessionId="S1"` | `RuntimeException("examId is required")`; `save(...)` **không** được gọi |
| **Lưu thành công** | `examId=1, studentId=10, violationType=EYE_GAZE, message="Eye gaze violation", sessionId="S1"` + tìm thấy exam/student | `save(...)` được gọi 1 lần với `ViolationLog(exam=1, student=10, violationType=EYE_GAZE, message="Eye gaze violation", sessionId="S1")` |
| **Thiếu violationType** | `examId=1, studentId=10, violationType=null, sessionId="S1"` | `RuntimeException("violationType is required")`; `save(...)` **không** được gọi |
| **Thiếu sessionId** | `examId=1, studentId=10, violationType=EYE_GAZE, sessionId=null` | `RuntimeException("sessionId is required")`; `save(...)` **không** được gọi |
| **Không tìm thấy student** | `examId=1, studentId=999, violationType=EYE_GAZE, sessionId="S1"` + `userRepo.findById(999)=empty` | `RuntimeException("Student not found: 999")`; `save(...)` **không** được gọi |
| **Không tìm thấy exam** | `examId=999, studentId=10, violationType=EYE_GAZE, sessionId="S1"` + `examRepo.findById(999)=empty` | `RuntimeException("Exam not found: 999")`; `save(...)` **không** được gọi |

## getViolationsByExamAndStudent
| Case | Input | Kỳ vọng |
| :--- | :--- | :--- |
| **Tìm thấy dữ liệu** | `examId=1, studentId=10` + repository trả về danh sách violation | Trả về `List<ViolationLogResponse>` đã map đúng các field: `violationId`, `violationType`, `message`, `timestamp`, `sessionId` |
| **Không có dữ liệu** | `examId=1, studentId=10` + repository trả về `[]` | Trả về danh sách rỗng (`size=0`) |
| **Mã đề thi null** | `examId=null, studentId=10` | `RuntimeException("examId is required")` |
| **Mã sinh viên null** | `examId=1, studentId=null` | `RuntimeException("studentId is required")` |

## getStudentsByExam
| Case | Input | Kỳ vọng |
| :--- | :--- | :--- |
| **Thiếu examId** | `examId=null` | `RuntimeException("examId is required")` |
| **Không tìm thấy exam** | `examId=999` + `examRepository.findById(999)=empty` | `RuntimeException("Exam not found: 999")` |
| **videoUrl (gộp 3 kịch bản, assert deep)** | Cùng 1 lần gọi có 3 `StudentExam`: `videoUrl=null`, `videoUrl=""`, `videoUrl="https://cdn/video.mp4"` | Assert deep toàn bộ `List<ExamStudentResponse>`: 2 sinh viên đầu `videoUrl=null`, sinh viên cuối giữ nguyên URL; đồng thời map đúng `studentId/studentName/studentEmail/hasViolations/violationCount/hasTakenExam` |

