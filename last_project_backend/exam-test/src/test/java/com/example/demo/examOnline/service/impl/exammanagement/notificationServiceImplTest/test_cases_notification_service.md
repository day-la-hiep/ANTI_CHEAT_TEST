# Tổng hợp Test Case - `NotificationServiceImpl`

## 1) `checkAndNotifyAssignmentDeadlines(Integer studentId)`

| STT | Mã testcase | Lớp điều khiển | Phương thức | Trường hợp test | Mục tiêu test | Input | Expected Output | Kết quả test | Ghi chú |
| :--: | :-- | :-- | :-- | :-- | :-- | :-- | :-- | :--: | :-- |
| 1 | TC_NOTI_DEAD_01 | `NotificationServiceImpl` | `checkAndNotifyAssignmentDeadlines()` | Bài tập sắp đến hạn, chưa nộp | Tạo thông báo deadline đúng loại | Hạn trong cửa sổ cảnh báo, chưa có submission | Tạo notification loại `ASSIGNMENT_DEADLINE` cho sinh viên | Pending | Happy path |
| 2 | TC_NOTI_DEAD_02 | `NotificationServiceImpl` | `checkAndNotifyAssignmentDeadlines()` | Đã nộp bài | Không tạo thông báo dư | Có submission hợp lệ trước deadline | Số notification không tăng | Pending | Idempotent theo trạng thái |
| 3 | TC_NOTI_DEAD_03 | `NotificationServiceImpl` | `checkAndNotifyAssignmentDeadlines()` | Đã có thông báo trùng gần đây | Chặn duplicate trong thời gian ngắn | Đã có notification deadline mới tạo gần đây | Không tạo notification mới | Pending | Duplicate guard |
| 4 | TC_NOTI_DEAD_04 | `NotificationServiceImpl` | `checkAndNotifyAssignmentDeadlines()` | Đã có thông báo trùng nhưng quá cũ | Cho phép tạo mới theo chu kỳ | Notification cũ đã quá ngưỡng thời gian | Tạo thêm 1 notification mới | Pending | Duplicate window |
| 5 | TC_NOTI_DEAD_05 | `NotificationServiceImpl` | `checkAndNotifyAssignmentDeadlines()` | Hạn nằm ngoài cửa sổ nhắc | Không tạo thông báo | Deadline xa hơn cửa sổ cảnh báo | Số notification không tăng | Pending | Boundary thời gian |
| 6 | TC_NOTI_DEAD_06 | `NotificationServiceImpl` | `checkAndNotifyAssignmentDeadlines()` | Người dùng không tồn tại | Không làm vỡ luồng | `studentId` không tồn tại | Không throw exception | Pending | Resilience |

## 2) `createNotification(...)`

| STT | Mã testcase | Lớp điều khiển | Phương thức | Trường hợp test | Mục tiêu test | Input | Expected Output | Kết quả test | Ghi chú |
| :--: | :-- | :-- | :-- | :-- | :-- | :-- | :-- | :--: | :-- |
| 1 | TC_NOTI_CR_01 | `NotificationServiceImpl` | `createNotification()` | Dữ liệu đầy đủ | Persist đầy đủ các field quan trọng | Có `userId`, `senderId`, `classId`, title/message/type | Tạo notification thành công, field lưu đúng | Pending | Happy path |
| 2 | TC_NOTI_CR_02 | `NotificationServiceImpl` | `createNotification()` | User nhận không tồn tại | Chặn tạo notification mồ côi | `userId` không tồn tại | Trả về `null` | Pending | Validation |
| 3 | TC_NOTI_CR_03 | `NotificationServiceImpl` | `createNotification()` | Sender/class không tồn tại | Vẫn tạo notification với liên kết null | `senderId`, `classId` sai; user nhận hợp lệ | Tạo thành công, `sender=null`, `classEntity=null` | Pending | Theo implementation hiện tại |
| 4 | TC_NOTI_CR_04 | `NotificationServiceImpl` | `createNotification()` | Optional fields null | Kiểm tra xử lý null an toàn | `senderId=null`, `classId=null` | Tạo thành công, thời gian tạo hợp lệ | Pending | Null-safe |

## 3) `getNotificationById(Integer notificationId, Integer userId)`

| STT | Mã testcase | Lớp điều khiển | Phương thức | Trường hợp test | Mục tiêu test | Input | Expected Output | Kết quả test | Ghi chú |
| :--: | :-- | :-- | :-- | :-- | :-- | :-- | :-- | :--: | :-- |
| 1 | TC_NOTI_GID_01 | `NotificationServiceImpl` | `getNotificationById()` | Lấy notification của chính chủ | Trả chi tiết đúng bản ghi | `notificationId` tồn tại, thuộc `userId` gọi | Trả đúng title/message/user | Pending | Happy path |
| 2 | TC_NOTI_GID_02 | `NotificationServiceImpl` | `getNotificationById()` | Notification không tồn tại | Trả lỗi rõ ràng | `notificationId` sai | Throw `RuntimeException` chứa `Notification not found` | Pending | Negative case |
| 3 | TC_NOTI_GID_03 | `NotificationServiceImpl` | `getNotificationById()` | Truy cập notification của người khác | Chặn truy cập trái quyền | `userId` không phải owner | Throw `RuntimeException` message phân quyền | Pending | Authorization |

## 4) `markAsRead(Integer notificationId, Integer userId)`

| STT | Mã testcase | Lớp điều khiển | Phương thức | Trường hợp test | Mục tiêu test | Input | Expected Output | Kết quả test | Ghi chú |
| :--: | :-- | :-- | :-- | :-- | :-- | :-- | :-- | :--: | :-- |
| 1 | TC_NOTI_MAR_01 | `NotificationServiceImpl` | `markAsRead()` | Đánh dấu đã đọc notification của chính chủ | Cập nhật trạng thái đọc | Notification tồn tại, đúng owner | `isRead=true` sau khi gọi | Pending | Happy path |
| 2 | TC_NOTI_MAR_02 | `NotificationServiceImpl` | `markAsRead()` | Notification không tồn tại | Trả lỗi rõ ràng | `notificationId` sai | Throw `RuntimeException` chứa `Notification not found` | Pending | Negative case |
| 3 | TC_NOTI_MAR_03 | `NotificationServiceImpl` | `markAsRead()` | Đánh dấu notification của người khác | Chặn thay đổi trái quyền | `userId` không phải owner | Throw `RuntimeException`; `isRead` vẫn `false` | Pending | Authorization + data integrity |

## 5) `notifyStudentsInClass(Integer classId, String title, String message, NotificationType type, Integer senderId)`

| STT | Mã testcase | Lớp điều khiển | Phương thức | Trường hợp test | Mục tiêu test | Input | Expected Output | Kết quả test | Ghi chú |
| :--: | :-- | :-- | :-- | :-- | :-- | :-- | :-- | :--: | :-- |
| 1 | TC_NOTI_NS_01 | `NotificationServiceImpl` | `notifyStudentsInClass()` | Lớp có nhiều sinh viên | Tạo notification cho toàn bộ sinh viên lớp | class hợp lệ, 3 sinh viên, sender hợp lệ | Mỗi sinh viên nhận 1 notification đúng type/title | Pending | Happy path |
| 2 | TC_NOTI_NS_02 | `NotificationServiceImpl` | `notifyStudentsInClass()` | Lớp rỗng | Không tạo notification thừa | class hợp lệ nhưng không có sinh viên | Số notification không tăng | Pending | Edge case |
| 3 | TC_NOTI_NS_03 | `NotificationServiceImpl` | `notifyStudentsInClass()` | Class không tồn tại | Không làm vỡ luồng | `classId` không tồn tại | Không throw exception | Pending | Resilience |
| 4 | TC_NOTI_NS_04 | `NotificationServiceImpl` | `notifyStudentsInClass()` | Sender không tồn tại | Vẫn tạo cho sinh viên với sender null | class hợp lệ, sender sai | Tạo notification cho sinh viên, `sender=null` | Pending | Theo implementation hiện tại |

## 6) Mapping code <-> testcase (`NotificationServiceImplCheckAndNotifyAssignmentDeadlinesTest`)

- `TC_NOTI_DEAD_01_checkDeadline_dueWithinWindow_notSubmitted_shouldCreateNotification`
- `TC_NOTI_DEAD_02_checkDeadline_alreadySubmitted_shouldNotCreateNotification`
- `TC_NOTI_DEAD_03_checkDeadline_recentDuplicateExists_shouldNotCreateNewNotification`
- `TC_NOTI_DEAD_04_checkDeadline_oldDuplicateExists_shouldCreateNewNotification`
- `TC_NOTI_DEAD_05_checkDeadline_dueOutsideWindow_shouldNotCreateNotification`
- `TC_NOTI_DEAD_06_checkDeadline_userNotFound_shouldNotThrow`

## 7) Mapping code <-> testcase (`NotificationServiceImplCreateNotificationTest`)

- `TC_NOTI_CR_01_createNotification_fullData_shouldPersistAllFields`
- `TC_NOTI_CR_02_createNotification_userNotFound_shouldReturnNull`
- `TC_NOTI_CR_03_createNotification_senderAndClassNotFound_shouldStillCreateWithNullLinks`
- `TC_NOTI_CR_04_createNotification_nullOptionalFields_shouldCreateSuccessfully`

## 8) Mapping code <-> testcase (`NotificationServiceImplGetNotificationByIdTest`)

- `TC_NOTI_GID_01_getNotificationById_ownNotification_shouldReturnDetail`
- `TC_NOTI_GID_02_getNotificationById_notFound_shouldThrow`
- `TC_NOTI_GID_03_getNotificationById_otherUserAccess_shouldThrow`

## 9) Mapping code <-> testcase (`NotificationServiceImplMarkAsReadTest`)

- `TC_NOTI_MAR_01_markAsRead_ownNotification_shouldSetReadTrue`
- `TC_NOTI_MAR_02_markAsRead_notificationNotFound_shouldThrow`
- `TC_NOTI_MAR_03_markAsRead_otherUserNotification_shouldThrowAndRemainUnread`

## 10) Mapping code <-> testcase (`NotificationServiceImplNotifyStudentsInClassTest`)

- `TC_NOTI_NS_01_notifyStudentsInClass_shouldCreateNotificationsForAllStudents`
- `TC_NOTI_NS_02_notifyStudentsInClass_emptyClass_shouldCreateNoNotifications`
- `TC_NOTI_NS_03_notifyStudentsInClass_classNotFound_shouldNotThrow`
- `TC_NOTI_NS_04_notifyStudentsInClass_senderNotFound_shouldStillCreateForStudents`
