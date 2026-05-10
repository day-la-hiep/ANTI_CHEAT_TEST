# Tổng hợp Test Case - `ExamServiceimpl`

## 1) `createExam(CreateExamRequest)`

| STT | Mã testcase | Lớp điều khiển | Phương thức | Trường hợp test | Mục tiêu test | Input | Expected Output | Kết quả test | Ghi chú |
| :--: | :-- | :-- | :-- | :-- | :-- | :-- | :-- | :--: | :-- |
| 1 | TC_CE_01 | `ExamServiceimpl` | `createExam()` | Tạo đề thành công với 2 câu hỏi | Xác minh luồng chuẩn lưu đề + liên kết câu hỏi | Class/teacher hợp lệ, `questionId=[q1,q2]` | Không throw; lưu đúng `exam`, `exam_questions` | Pending | Trọng tâm happy path |
| 2 | TC_CE_02 | `ExamServiceimpl` | `createExam()` | Class không tồn tại | Chặn nghiệp vụ khi class sai | `className=KHONG_TON_TAI` | Throw `RuntimeException` chứa `Class not found` | Pending | Negative case |
| 3 | TC_CE_03 | `ExamServiceimpl` | `createExam()` | Teacher không tồn tại | Chặn nghiệp vụ khi teacher sai | `teacherId=99999` | Throw `RuntimeException` chứa `Teacher not found` | Pending | Negative case |
| 4 | TC_CE_04 | `ExamServiceimpl` | `createExam()` | Danh sách câu hỏi rỗng | Xác minh xử lý đề không có câu hỏi | `questionId=[]` | Không throw; `exam_questions=0` | Pending | Edge case |
| 5 | TC_CE_05 | `ExamServiceimpl` | `createExam()` | Lưu cấu hình shuffle | Kiểm tra persist flag shuffle | `shuffleQuestions=true`, `shuffleAnswers=true` | Lưu đúng cờ shuffle | Pending | Cấu hình |
| 6 | TC_CE_06 | `ExamServiceimpl` | `createExam()` | Gửi thông báo lớp học | Verify tích hợp notification | Request hợp lệ | `notifyStudentsInClass(...)` được gọi 1 lần | Pending | Mockito verify |
| 7 | TC_CE_07 | `ExamServiceimpl` | `createExam()` | Gán đúng class/teacher | Kiểm tra FK mapping | `className`, `teacherId` hợp lệ | Lưu đúng `class_id`, `teacher_id` | Pending | Check DB |
| 8 | TC_CE_08 | `ExamServiceimpl` | `createExam()` | Có ID câu hỏi thiếu | Bắt gap validate đầu vào câu hỏi | `questionId=[q_hợp_lệ, q_không_tồn_tại]` | Không throw; chỉ link câu hỏi tồn tại | Pending | Theo logic hiện tại |
| 9 | TC_CE_09 | `ExamServiceimpl` | `createExam()` | Cache/Redis lỗi | Kiểm tra tính chịu lỗi cache | Redis ném exception khi ghi | Không throw; exam vẫn tạo | Pending | Tolerance |
| 10 | TC_CE_10 | `ExamServiceimpl` | `createExam()` | Notification lỗi | Kiểm tra tính chịu lỗi notification | Notification ném exception | Không throw; exam vẫn tạo | Pending | Tolerance |
| 11 | TC_CE_11 | `ExamServiceimpl` | `createExam()` | Shuffle null | Kiểm tra default value | `shuffleQuestions=null`, `shuffleAnswers=null` | Mặc định `false/false` | Pending | Defaulting |

## 2) `createRandomExam(CreateRandomExamRequest)`

| STT | Mã testcase | Lớp điều khiển | Phương thức | Trường hợp test | Mục tiêu test | Input | Expected Output | Kết quả test | Ghi chú |
| :--: | :-- | :-- | :-- | :-- | :-- | :-- | :-- | :--: | :-- |
| 1 | TC_CRE_01 | `ExamServiceimpl` | `createRandomExam()` | Tạo random exam thành công, đúng phân bố độ khó | Xác minh luồng chuẩn: tạo đề, lưu DB, trả response đúng | Easy=2, Medium=2, Hard=1, Total=5; class/teacher hợp lệ | Không throw; response có 5 câu, đúng phân bố 2/2/1, không trùng câu hỏi; exam được lưu | Pending | Happy path chính |
| 2 | TC_CRE_02 | `ExamServiceimpl` | `createRandomExam()` | Có count âm | Validate đầu vào âm | `easy=-1` (các count còn lại 0) | Throw `IllegalArgumentException` với message `Question counts cannot be negative` | Pending | Validation |
| 3 | TC_CRE_03 | `ExamServiceimpl` | `createRandomExam()` | Total không khớp tổng count | Validate ràng buộc tổng | Easy=1, Medium=1, Hard=0, Total=3 | Throw `IllegalArgumentException` với message `Total questions does not match the sum of difficulty counts` | Pending | Validation |
| 4 | TC_CRE_04 | `ExamServiceimpl` | `createRandomExam()` | Không đủ câu hỏi trong ngân hàng | Kiểm tra xử lý thiếu tài nguyên câu hỏi | Yêu cầu Hard rất lớn (`100000`) nhưng ngân hàng không đủ | Throw `IllegalArgumentException` (message không null) | Pending | Resource check |
| 5 | TC_CRE_05 | `ExamServiceimpl` | `createRandomExam()` | Class không tồn tại | Chặn nghiệp vụ theo class | `className=CLASS_NOT_FOUND_CRE_05`, count hợp lệ | Throw `RuntimeException` chứa `Class not found` | Pending | Negative case |
| 6 | TC_CRE_06 | `ExamServiceimpl` | `createRandomExam()` | Teacher không tồn tại | Chặn nghiệp vụ theo teacher | `teacherId=999999`, count hợp lệ | Throw `RuntimeException` chứa `Teacher not found` | Pending | Negative case |
| 7 | TC_CRE_07 | `ExamServiceimpl` | `createRandomExam()` | Cache/Redis lỗi | Kiểm tra tính chịu lỗi khi ghi cache thất bại | Mock Redis `set(...)` ném exception | Không throw; vẫn tạo exam và trả response hợp lệ | Pending | Tolerance |
| 8 | TC_CRE_08 | `ExamServiceimpl` | `createRandomExam()` | Notification lỗi | Kiểm tra tính chịu lỗi khi gửi thông báo thất bại | Mock `notifyStudentsInClass(...)` ném exception | Không throw; vẫn tạo exam và trả response hợp lệ | Pending | Tolerance |

## 3) `updateExamQuestions(Integer examId, UpdateExamQuestionsRequest request)`

| STT | Mã testcase | Lớp điều khiển | Phương thức | Trường hợp test | Mục tiêu test | Input | Expected Output | Kết quả test | Ghi chú |
| :--: | :-- | :-- | :-- | :-- | :-- | :-- | :-- | :--: | :-- |
| 1 | TC_UEQ_01 | `ExamServiceimpl` | `updateExamQuestions()` | Cập nhật thành công, thay toàn bộ câu cũ | Xác minh replace link + refresh cache | exam tồn tại, danh sách câu mới hợp lệ | Link mới được lưu; evict cache; ghi snapshot Redis | Pending | Happy path |
| 2 | TC_UEQ_02 | `ExamServiceimpl` | `updateExamQuestions()` | Exam không tồn tại | Chặn nghiệp vụ khi exam sai | `examId` không tồn tại | Throw `RuntimeException` chứa `Exam not found` | Pending | Negative case |
| 3 | TC_UEQ_03 | `ExamServiceimpl` | `updateExamQuestions()` | `questionIds = null` | Validate input null | `questionIds=null` | Throw `IllegalArgumentException` (`Question list cannot be empty`) | Pending | Validation |
| 4 | TC_UEQ_04 | `ExamServiceimpl` | `updateExamQuestions()` | `questionIds = []` | Validate input rỗng | `questionIds=[]` | Throw `IllegalArgumentException` (`Question list cannot be empty`) | Pending | Validation |
| 5 | TC_UEQ_05 | `ExamServiceimpl` | `updateExamQuestions()` | Có câu hỏi không tồn tại | Bảo toàn dữ liệu khi input sai | `questionIds=[exists, missing]` | Throw `RuntimeException` (`Some questions do not exist`), giữ link cũ | Pending | Data safety |
| 6 | TC_UEQ_06 | `ExamServiceimpl` | `updateExamQuestions()` | ID câu hỏi trùng lặp | Kiểm tra hành vi logic hiện tại | `questionIds=[q, q]` | Throw `RuntimeException` (`Some questions do not exist`), giữ link cũ | Pending | Theo logic hiện tại |
| 7 | TC_UEQ_07 | `ExamServiceimpl` | `updateExamQuestions()` | Exam chưa có link cũ | Kiểm tra insert mới | exam tồn tại, chưa có exam_questions | Không throw; tạo link mới đúng | Pending | Edge case |
| 8 | TC_UEQ_08 | `ExamServiceimpl` | `updateExamQuestions()` | Cập nhật về 1 câu hỏi | Kiểm tra kích thước danh sách sau update | `questionIds=[newQ]` | Không throw; chỉ còn 1 link | Pending | Edge case |
| 9 | TC_UEQ_09 | `ExamServiceimpl` | `updateExamQuestions()` | Evict cache lỗi | Kiểm tra lỗi sau update DB | mock `evictExam` throw | Throw `RuntimeException`; DB đã update; không ghi Redis | Pending | Failure handling |
| 10 | TC_UEQ_10 | `ExamServiceimpl` | `updateExamQuestions()` | Ghi Redis lỗi | Kiểm tra lỗi cache layer sau DB update | mock Redis `set(...)` throw | Throw `RuntimeException`; DB đã update; `evictExam` đã gọi | Pending | Failure handling |
| 11 | TC_UEQ_11 | `ExamServiceimpl` | `updateExamQuestions()` | Input ID không sắp xếp | Kiểm tra thứ tự dữ liệu đọc lại | `questionIds=[q3,q1,q2]` | Không throw; kết quả đọc lại theo thứ tự tăng | Pending | Quan sát thực tế repo |
| 12 | TC_UEQ_12 | `ExamServiceimpl` | `updateExamQuestions()` | `endTime` đã qua | Kiểm tra TTL âm/0 khi cache | exam có `endTime` quá khứ | Không throw; Redis vẫn được gọi với TTL `<=0` | Pending | TTL boundary |

## 4) `deleteExam(Integer examId)`

| STT | Mã testcase | Lớp điều khiển | Phương thức | Trường hợp test | Mục tiêu test | Input | Expected Output | Kết quả test | Ghi chú |
| :--: | :-- | :-- | :-- | :-- | :-- | :-- | :-- | :--: | :-- |
| 1 | TC_DE_01 | `ExamServiceimpl` | `deleteExam()` | Xóa đề thành công (có câu hỏi) | Xác minh xóa exam + link câu hỏi + evict cache | `examId` tồn tại, có `exam_questions` | Không throw; exam bị xóa; link câu hỏi về 0; `evictExam` gọi 1 lần | Pending | Happy path |
| 2 | TC_DE_02 | `ExamServiceimpl` | `deleteExam()` | Xóa đề không tồn tại | Chặn nghiệp vụ khi exam sai | `examId` không tồn tại | Throw `RuntimeException`; không gọi `evictExam` | Pending | Negative case |
| 3 | TC_DE_03 | `ExamServiceimpl` | `deleteExam()` | Evict cache thất bại | Kiểm tra hành vi khi cache lỗi sau xóa DB | Mock `evictExam` throw | Throw `RuntimeException` (`Evict failed`); exam đã bị xóa | Pending | Failure handling |
| 4 | TC_DE_04 | `ExamServiceimpl` | `deleteExam()` | Xóa đề không có câu hỏi | Đảm bảo vẫn xóa được đề trống | `examId` tồn tại, không có link câu hỏi | Không throw; exam bị xóa; `evictExam` gọi 1 lần | Pending | Edge case |
| 5 | TC_DE_05 | `ExamServiceimpl` | `deleteExam()` | Xóa 2 lần liên tiếp | Kiểm tra idempotency theo logic hiện tại | Xóa cùng `examId` 2 lần | Lần 1 thành công; lần 2 throw `RuntimeException` | Pending | Theo logic hiện tại |
| 6 | TC_DE_06 | `ExamServiceimpl` | `deleteExam()` | Không ảnh hưởng đề khác | Bảo toàn dữ liệu ngoài phạm vi xóa | Có `examA`, `examB`; xóa `examA` | `examA` bị xóa; `examB` vẫn còn | Pending | Data isolation |

## 5) `getExamDetail(Integer examId)`

| STT | Mã testcase | Lớp điều khiển | Phương thức | Trường hợp test | Mục tiêu test | Input | Expected Output | Kết quả test | Ghi chú |
| :--: | :-- | :-- | :-- | :-- | :-- | :-- | :-- | :--: | :-- |
| 1 | TC_GED_01 | `ExamServiceimpl` | `getExamDetail()` | Lấy chi tiết đề thành công | Xác minh đầy đủ field chính + danh sách câu hỏi | `examId` tồn tại, có 2 câu hỏi | Trả `ExamResponse` đầy đủ thông tin; `questionId=[q1,q2]` | Pending | Happy path |
| 2 | TC_GED_02 | `ExamServiceimpl` | `getExamDetail()` | Thứ tự câu hỏi | Kiểm tra thứ tự ID câu hỏi trả về | Link lưu theo thứ tự lộn xộn `[q3,q1,q2]` | `response.questionId` trả về tăng dần `[q1,q2,q3]` | Pending | Ordering |
| 3 | TC_GED_03 | `ExamServiceimpl` | `getExamDetail()` | Đề không có câu hỏi | Đảm bảo trả danh sách rỗng hợp lệ | `examId` tồn tại, chưa có link câu hỏi | Không throw; `questionId` không null và rỗng | Pending | Edge case |
| 4 | TC_GED_04 | `ExamServiceimpl` | `getExamDetail()` | Exam không tồn tại | Xác nhận hành vi hiện tại khi exam thiếu | `examId` không tồn tại | Throw `NullPointerException` | Pending | Theo implementation hiện tại |
| 5 | TC_GED_05 | `ExamServiceimpl` | `getExamDetail()` | Không lẫn câu hỏi từ đề khác | Kiểm tra tách biệt dữ liệu theo exam | Có examA/examB với câu hỏi riêng | `responseA.questionId` chỉ chứa câu của examA | Pending | Data isolation |

## 6) Mapping code <-> testcase (`createRandomExam`)

- `TC_CRE_01_createRandomExam_success_shouldPersistAndMatchDifficultyDistribution`
- `TC_CRE_02_createRandomExam_negativeCount_shouldThrow`
- `TC_CRE_03_createRandomExam_totalMismatch_shouldThrow`
- `TC_CRE_04_createRandomExam_insufficientQuestionBank_shouldThrow`
- `TC_CRE_05_createRandomExam_classNotFound_shouldThrow`
- `TC_CRE_06_createRandomExam_teacherNotFound_shouldThrow`
- `TC_CRE_07_createRandomExam_cacheFailure_shouldStillCreateExam`
- `TC_CRE_08_createRandomExam_notificationFailure_shouldStillCreateExam`

## 7) Mapping code <-> testcase (`updateExamQuestions`)

- `TC_UEQ_01_updateExamQuestions_success_shouldReplaceQuestionLinksAndRefreshCache`
- `TC_UEQ_02_updateExamQuestions_examNotFound_shouldThrow`
- `TC_UEQ_03_updateExamQuestions_nullQuestionList_shouldThrow`
- `TC_UEQ_04_updateExamQuestions_emptyQuestionList_shouldThrow`
- `TC_UEQ_05_updateExamQuestions_someQuestionNotExist_shouldThrowAndKeepOldLinks`
- `TC_UEQ_06_updateExamQuestions_duplicateQuestionIds_shouldThrowByCurrentLogic`
- `TC_UEQ_07_updateExamQuestions_noOldLinks_shouldInsertNewLinks`
- `TC_UEQ_08_updateExamQuestions_singleQuestion_shouldPersistExactlyOneLink`
- `TC_UEQ_09_updateExamQuestions_evictCacheFail_shouldThrowAndNotWriteRedis`
- `TC_UEQ_10_updateExamQuestions_redisWriteFail_shouldThrowAfterDbUpdate`
- `TC_UEQ_11_updateExamQuestions_unsortedIds_shouldPersistAndReadBackSorted`
- `TC_UEQ_12_updateExamQuestions_endTimePast_shouldCallRedisWithNegativeOrZeroTtl`

## 8) Mapping code <-> testcase (`deleteExam`)

- `TC_DE_01_deleteExam_success_shouldDeleteExamAndQuestionLinks`
- `TC_DE_02_deleteExam_examNotFound_shouldThrowAndNotEvictCache`
- `TC_DE_03_deleteExam_cacheEvictFails_shouldThrowButExamAlreadyDeleted`
- `TC_DE_04_deleteExam_examWithoutQuestions_shouldStillDeleteSuccessfully`
- `TC_DE_05_deleteExam_deleteTwice_secondTimeShouldThrow`
- `TC_DE_06_deleteExam_shouldNotAffectOtherExams`

## 9) Mapping code <-> testcase (`getExamDetail`)

- `TC_GED_01_getExamDetail_success_shouldReturnAllMainFieldsAndQuestions`
- `TC_GED_02_getExamDetail_questionOrderShouldBeAscending`
- `TC_GED_03_getExamDetail_examWithoutQuestions_shouldReturnEmptyQuestionList`
- `TC_GED_04_getExamDetail_examNotFound_shouldThrowNullPointerByCurrentImplementation`
- `TC_GED_05_getExamDetail_shouldNotMixQuestionsFromOtherExam`
