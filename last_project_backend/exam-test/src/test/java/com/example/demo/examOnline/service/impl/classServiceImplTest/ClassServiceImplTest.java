package com.example.demo.examOnline.service.impl.classServiceImplTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.examOnline.domain.Classes;
import com.example.demo.examOnline.dto.request.CreateClassRequest;
import com.example.demo.examOnline.dto.request.DeleteClassRequest;
import com.example.demo.examOnline.dto.request.DeleteUserRequest;
import com.example.demo.examOnline.dto.request.HandleJoinRequestRequest;
import com.example.demo.examOnline.dto.request.UpdateClassActiveStatusRequest;
import com.example.demo.examOnline.dto.request.UpdateClassInformationRequest;
import com.example.demo.examOnline.dto.response.ClassOptionResponse;
import com.example.demo.examOnline.dto.response.ClassResponseDTO;
import com.example.demo.examOnline.dto.response.CreateClassResponse;
import com.example.demo.examOnline.dto.response.RequestJoinClassResponse;
import com.example.demo.examOnline.dto.response.UserResponseDTO;
import com.example.demo.examOnline.repository.ClassRepository;
import com.example.demo.examOnline.repository.ClassRequestRepository;
import com.example.demo.examOnline.repository.StudentClassRepository;
import com.example.demo.examOnline.repository.UserRepository;
import com.example.demo.examOnline.service.NotificationService;
import com.example.demo.examOnline.service.impl.ClassServiceImpl;
import com.example.demo.examOnline.service.impl.classServiceImplTest.ClassServiceTestHelper.ClassSeed;
import com.example.demo.examOnline.service.impl.classServiceImplTest.ClassServiceTestHelper.UserSeed;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/online_exam_platform?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true",
        "spring.datasource.username=root",
        "spring.datasource.password=dnp220598",
        "spring.jpa.hibernate.ddl-auto=update"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional
@Import(ClassServiceTestHelper.class)
class ClassServiceImplTest {

    @Autowired
    private ClassRepository classRepository;
    @Autowired
    private ClassRequestRepository classRequestRepository;
    @Autowired
    private StudentClassRepository studentClassRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ClassServiceTestHelper helper;

    private NotificationService notificationService;
    private ClassServiceImpl classService;

    private final int TEACHER_ID = 2001;
    private final int STUDENT_ID = 2002;
    private final int EXISTING_CLASS_ID = 2010;
    private final int INACTIVE_CLASS_ID = 2012;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        notificationService = mock(NotificationService.class);
        classService = new ClassServiceImpl(
                classRepository,
                classRequestRepository,
                studentClassRepository,
                userRepository,
                notificationService
        );

        now = LocalDateTime.now();

        helper.seedUser(new UserSeed(
                TEACHER_ID, "teacher2001@test.com", "hash", "Teacher Test", "0900002001", null,
                "T-2001", "TEACHER", true, Timestamp.valueOf(now), Timestamp.valueOf(now)
        ));

        helper.seedUser(new UserSeed(
                STUDENT_ID, "student2002@test.com", "hash", "Student Test", "0910002002", null,
                "S-2002", "STUDENT", true, Timestamp.valueOf(now), Timestamp.valueOf(now)
        ));

        helper.seedClass(new ClassSeed(
                EXISTING_CLASS_ID, "Toán Cao Cấp 1", "MATH101", "Mô tả Toán Cao Cấp",
                TEACHER_ID, true, Timestamp.valueOf(now), Timestamp.valueOf(now)
        ));

        helper.seedClass(new ClassSeed(
                INACTIVE_CLASS_ID, "Cấu Trúc Dữ Liệu", "DSA101", "Cấu trúc dữ liệu",
                TEACHER_ID, false, Timestamp.valueOf(now), Timestamp.valueOf(now)
        ));
    }

    @Test
    void TC_CLASS_001_getClassInformationDetail_Success_shouldReturnClassResponseDTO() {
        ClassResponseDTO response = classService.getClassInformationDetail(EXISTING_CLASS_ID);
        assertNotNull(response);
        assertEquals("Toán Cao Cấp 1", response.getClassName());
    }

    @Test
    void TC_CLASS_002_getClassInformationDetail_Fail_classNotFound_shouldThrowException() {
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            classService.getClassInformationDetail(999);
        });
        assertEquals("Không có thông tin về lớp học này", exception.getMessage());
    }

    @Test
    void TC_CLASS_003_updateClassInfomationDetail_Fail_duplicateCode_shouldThrowException() {
        helper.seedClass(new ClassSeed(
                2011, "Vật Lý", "PHY101", "Mô tả Vật Lý",
                TEACHER_ID, true, Timestamp.valueOf(now), Timestamp.valueOf(now)
        ));

        UpdateClassInformationRequest request = new UpdateClassInformationRequest();
        request.setClassCode("PHY101");

        assertThrows(DataIntegrityViolationException.class, () -> {
            classService.updateClassInfomationDetail(EXISTING_CLASS_ID, request);
        });
    }

    @Test
    void TC_CLASS_004_updateClassInfomationDetail_Fail_classNotFound_shouldThrowException() {
        UpdateClassInformationRequest request = new UpdateClassInformationRequest();
        request.setClassName("Toán Cao Cấp 1 (Đã đổi tên)");

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            classService.updateClassInfomationDetail(999, request);
        });
        assertEquals("Không tìm thấy class với id : 999", exception.getMessage());
    }

    @Test
    void TC_CLASS_005_updateClassInfomationDetail_Success_fullUpdate_shouldSaveToDB() {
        UpdateClassInformationRequest request = new UpdateClassInformationRequest();
        request.setClassName("Toán Mới");
        request.setDescription("Mô tả Toán Mới");
        request.setClassCode("MATH202");

        classService.updateClassInfomationDetail(EXISTING_CLASS_ID, request);

        Classes updatedClass = classRepository.findById(EXISTING_CLASS_ID).orElse(null);
        assertNotNull(updatedClass);
        assertEquals("Toán Mới", updatedClass.getClassName());
        assertEquals("Mô tả Toán Mới", updatedClass.getDescription());
        assertEquals("MATH202", updatedClass.getClassCode());
    }

    @Test
    void TC_CLASS_006_updateClassInfomationDetail_Success_classCodeNull_shouldNotUpdateClassCode() {
        UpdateClassInformationRequest request = new UpdateClassInformationRequest();
        request.setClassName("Toán Mới");
        request.setClassCode(null);

        classService.updateClassInfomationDetail(EXISTING_CLASS_ID, request);

        Classes updatedClass = classRepository.findById(EXISTING_CLASS_ID).orElse(null);
        assertNotNull(updatedClass);
        assertEquals("MATH101", updatedClass.getClassCode());
        assertEquals("Toán Mới", updatedClass.getClassName());
    }

    @Test
    void TC_CLASS_007_updateClassInfomationDetail_Success_classNameNull_shouldNotUpdateClassName() {
        UpdateClassInformationRequest request = new UpdateClassInformationRequest();
        request.setClassName(null);
        request.setClassCode("MATH202");

        classService.updateClassInfomationDetail(EXISTING_CLASS_ID, request);

        Classes updatedClass = classRepository.findById(EXISTING_CLASS_ID).orElse(null);
        assertNotNull(updatedClass);
        assertEquals("Toán Cao Cấp 1", updatedClass.getClassName());
        assertEquals("MATH202", updatedClass.getClassCode());
    }

    @Test
    void TC_CLASS_008_updateClassInfomationDetail_Success_descriptionNull_shouldNotUpdateDescription() {
        UpdateClassInformationRequest request = new UpdateClassInformationRequest();
        request.setDescription(null);
        request.setClassCode("MATH202");

        classService.updateClassInfomationDetail(EXISTING_CLASS_ID, request);

        Classes updatedClass = classRepository.findById(EXISTING_CLASS_ID).orElse(null);
        assertNotNull(updatedClass);
        assertEquals("Mô tả Toán Cao Cấp", updatedClass.getDescription());
        assertEquals("MATH202", updatedClass.getClassCode());
    }

    @Test
    void TC_CLASS_009_getClassOfTeacher_Success_includeArchivedTrue_shouldReturnAllClasses() {
        Page<ClassResponseDTO> page = classService.getClassOfTeacher(TEACHER_ID, true, PageRequest.of(0, 10));
        assertNotNull(page);
        assertEquals(1, page.getTotalElements());
    }

    @Test
    void TC_CLASS_010_getClassOfTeacher_Success_includeArchivedFalse_shouldReturnActiveClasses() {
        Page<ClassResponseDTO> page = classService.getClassOfTeacher(TEACHER_ID, false, PageRequest.of(0, 10));
        assertNotNull(page);
        assertEquals(1, page.getTotalElements());
        assertEquals(EXISTING_CLASS_ID, page.getContent().get(0).getClassId());
    }

    @Test
    void TC_CLASS_011_getClassOfTeacher_Success_includeArchivedNull_shouldReturnActiveClasses() {
        Page<ClassResponseDTO> page = classService.getClassOfTeacher(TEACHER_ID, null, PageRequest.of(0, 10));
        assertNotNull(page);
        assertEquals(1, page.getTotalElements());
    }

    @Test
    void TC_CLASS_012_getClassOptions_Success_teacherValid_shouldReturnListOptions() {
        List<ClassOptionResponse> options = classService.getClassOptions(TEACHER_ID);
        assertNotNull(options);
        assertEquals(1, options.size());
    }

    @Test
    void TC_CLASS_013_getRequestOfClass_Success_shouldReturnPageRequests() {
        String insertReq = "INSERT INTO class_requests (class_id, student_id, requested_at) VALUES (?, ?, ?)";
        jdbcTemplate.update(insertReq, EXISTING_CLASS_ID, STUDENT_ID, Timestamp.valueOf(now));

        Page<RequestJoinClassResponse> responses = classService.getRequestOfClass(EXISTING_CLASS_ID, PageRequest.of(0, 10));
        assertNotNull(responses);
        assertEquals(1, responses.getTotalElements());
    }

    @Test
    void TC_CLASS_014_getStudentOfClass_Success_shouldReturnPageStudents() {
        String insertReq = "INSERT INTO student_classes (student_id, class_id, joined_at) VALUES (?, ?, ?)";
        jdbcTemplate.update(insertReq, STUDENT_ID, EXISTING_CLASS_ID, Timestamp.valueOf(now));

        Page<UserResponseDTO> responses = classService.getStudentOfClass(EXISTING_CLASS_ID, PageRequest.of(0, 10));
        assertNotNull(responses);
        assertEquals(1, responses.getTotalElements());
    }

    @Test
    void TC_CLASS_015_deleteStudentFromClass_Fail_listUserIdNull_shouldThrowException() {
        DeleteUserRequest request = new DeleteUserRequest();
        request.setListUserId(null);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            classService.deleteStudentFromClass(EXISTING_CLASS_ID, request);
        });
        assertEquals("Danh sách studentId không được null hoặc rỗng", ex.getMessage());
    }

    @Test
    void TC_CLASS_016_deleteStudentFromClass_Fail_listUserIdEmpty_shouldThrowException() {
        DeleteUserRequest request = new DeleteUserRequest();
        request.setListUserId(List.of());
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            classService.deleteStudentFromClass(EXISTING_CLASS_ID, request);
        });
        assertEquals("Danh sách studentId không được null hoặc rỗng", ex.getMessage());
    }

    @Test
    void TC_CLASS_017_deleteStudentFromClass_Success_shouldDeleteStudents() {
        String insertReq = "INSERT INTO student_classes (student_id, class_id, joined_at) VALUES (?, ?, ?)";
        jdbcTemplate.update(insertReq, STUDENT_ID, EXISTING_CLASS_ID, Timestamp.valueOf(now));

        DeleteUserRequest request = new DeleteUserRequest();
        request.setListUserId(List.of(STUDENT_ID));
        classService.deleteStudentFromClass(EXISTING_CLASS_ID, request);

        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM student_classes WHERE student_id = ? AND class_id = ?",
                Integer.class, STUDENT_ID, EXISTING_CLASS_ID);
        assertEquals(0, count);
    }

    @Test
    void TC_CLASS_018_handleRequestJoinClass_Fail_invalidRequestId_shouldThrowException() {
        HandleJoinRequestRequest request = new HandleJoinRequestRequest();
        request.setClassRequestId(List.of(999));
        request.setStatus("APPROVED");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            classService.handleRequestJoinClass(request);
        });
        assertEquals("Không có request nào hợp lệ", ex.getMessage());
    }

    @Test
    void TC_CLASS_019_handleRequestJoinClass_Success_reject_shouldDeleteRequest() {
        String insertReq = "INSERT INTO class_requests (request_id, class_id, student_id, requested_at) VALUES (?, ?, ?, ?)";
        jdbcTemplate.update(insertReq, 100, EXISTING_CLASS_ID, STUDENT_ID, Timestamp.valueOf(now));

        HandleJoinRequestRequest request = new HandleJoinRequestRequest();
        request.setClassRequestId(List.of(100));
        request.setStatus("REJECTED");

        classService.handleRequestJoinClass(request);

        Integer reqCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM class_requests WHERE request_id = ?", Integer.class, 100);
        assertEquals(0, reqCount);
    }

    @Test
    void TC_CLASS_020_handleRequestJoinClass_Success_approve_shouldSaveStudentAndNotify() {
        String insertReq = "INSERT INTO class_requests (request_id, class_id, student_id, requested_at) VALUES (?, ?, ?, ?)";
        jdbcTemplate.update(insertReq, 101, EXISTING_CLASS_ID, STUDENT_ID, Timestamp.valueOf(now));

        HandleJoinRequestRequest request = new HandleJoinRequestRequest();
        request.setClassRequestId(List.of(101));
        request.setStatus("APPROVED");

        classService.handleRequestJoinClass(request);

        assertTrue(studentClassRepository.findByStudentIdAndClassId(STUDENT_ID, EXISTING_CLASS_ID).isPresent());
        verify(notificationService).notifyUser(eq(STUDENT_ID), anyString(), anyString(), any(), anyInt(), anyInt());
    }

    @Test
    void TC_CLASS_021_handleRequestJoinClass_Success_notificationError_shouldNotRollback() {
        String insertReq = "INSERT INTO class_requests (request_id, class_id, student_id, requested_at) VALUES (?, ?, ?, ?)";
        jdbcTemplate.update(insertReq, 102, EXISTING_CLASS_ID, STUDENT_ID, Timestamp.valueOf(now));

        HandleJoinRequestRequest request = new HandleJoinRequestRequest();
        request.setClassRequestId(List.of(102));
        request.setStatus("APPROVED");

        doThrow(new RuntimeException("Notify Failed")).when(notificationService).notifyUser(anyInt(), anyString(), anyString(), any(), anyInt(), anyInt());

        classService.handleRequestJoinClass(request);

        assertTrue(studentClassRepository.findByStudentIdAndClassId(STUDENT_ID, EXISTING_CLASS_ID).isPresent());
    }

    @Test
    @SuppressWarnings("null")
    void TC_CLASS_022_handleRequestJoinClass_Fail_repositoryThrowsException_shouldBubbleUp() {
        HandleJoinRequestRequest request = new HandleJoinRequestRequest();
        request.setClassRequestId(List.of(103));
        request.setStatus("APPROVED");

        ClassRequestRepository mockRepo = mock(ClassRequestRepository.class);
        when(mockRepo.findAllById(List.of(103))).thenThrow(new RuntimeException("DB Error"));

        ClassServiceImpl testService = new ClassServiceImpl(
                classRepository, mockRepo, studentClassRepository, userRepository, notificationService
        );

        RuntimeException ex = assertThrows(RuntimeException.class, () -> {
            testService.handleRequestJoinClass(request);
        });
        assertEquals("DB Error", ex.getMessage());
    }

    @Test
    void TC_CLASS_023_createClass_Success_teacherValid_shouldReturnClass() {
        CreateClassRequest request = new CreateClassRequest();
        request.setTeacherId(TEACHER_ID);
        request.setClassName("Toán Cao Cấp 2");

        CreateClassResponse response = classService.createClass(request);

        assertNotNull(response);
        assertNotNull(response.getClassId());
    }

    @Test
    void TC_CLASS_024_createClass_Fail_teacherNotFound_shouldThrowException() {
        CreateClassRequest request = new CreateClassRequest();
        request.setTeacherId(999);
        request.setClassName("Toán Cao Cấp 2");

        RuntimeException ex = assertThrows(RuntimeException.class, () -> classService.createClass(request));
        assertEquals("Không tìm thấy giáo viên id: 999", ex.getMessage());
    }

    @Test
    void TC_CLASS_025_createClass_Fail_userNotTeacher_shouldThrowException() {
        CreateClassRequest request = new CreateClassRequest();
        request.setTeacherId(STUDENT_ID);
        request.setClassName("Toán Cao Cấp 2");

        RuntimeException ex = assertThrows(RuntimeException.class, () -> classService.createClass(request));
        assertEquals("Người dùng này không phải giáo viên", ex.getMessage());
    }

    @Test
    void TC_CLASS_026_deleteClass_Fail_classIdNull_shouldThrowException() {
        DeleteClassRequest request = new DeleteClassRequest();
        request.setClassId(null);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> classService.deleteClass(request));
        assertEquals("Danh sách classId không được null hoặc rỗng", ex.getMessage());
    }

    @Test
    void TC_CLASS_027_deleteClass_Fail_classIdEmpty_shouldThrowException() {
        DeleteClassRequest request = new DeleteClassRequest();
        request.setClassId(List.of());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> classService.deleteClass(request));
        assertEquals("Danh sách classId không được null hoặc rỗng", ex.getMessage());
    }

    @Test
    void TC_CLASS_028_deleteClass_Success_validList_shouldDeleteClasses() {
        DeleteClassRequest request = new DeleteClassRequest();
        request.setClassId(List.of(EXISTING_CLASS_ID, INACTIVE_CLASS_ID));

        classService.deleteClass(request);

        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM classes WHERE class_id IN (?, ?)", Integer.class, EXISTING_CLASS_ID, INACTIVE_CLASS_ID);
        assertEquals(0, count);
    }

    @Test
    void TC_CLASS_029_updateClassActiveStatus_Fail_classNotFound_shouldThrowException() {
        UpdateClassActiveStatusRequest request = new UpdateClassActiveStatusRequest();
        request.setIsActive(false);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> classService.updateClassActiveStatus(999, request));
        assertEquals("Không tìm thấy class với id : 999", ex.getMessage());
    }

    @Test
    void TC_CLASS_030_updateClassActiveStatus_Success_activeTrue_shouldUpdate() {
        UpdateClassActiveStatusRequest request = new UpdateClassActiveStatusRequest();
        request.setIsActive(true);

        classService.updateClassActiveStatus(INACTIVE_CLASS_ID, request);

        Boolean isActive = classRepository.findById(INACTIVE_CLASS_ID).orElseThrow().getIsActive();
        assertEquals(Boolean.TRUE, isActive);
    }

    @Test
    void TC_CLASS_031_updateClassActiveStatus_Success_activeFalse_shouldUpdate() {
        UpdateClassActiveStatusRequest request = new UpdateClassActiveStatusRequest();
        request.setIsActive(false);

        classService.updateClassActiveStatus(EXISTING_CLASS_ID, request);

        Boolean isActive = classRepository.findById(EXISTING_CLASS_ID).orElseThrow().getIsActive();
        assertEquals(Boolean.FALSE, isActive);
    }

    @Test
    void TC_CLASS_032_updateClassActiveStatus_Success_isActiveNull_shouldNotSave() {
        UpdateClassActiveStatusRequest request = new UpdateClassActiveStatusRequest();
        request.setIsActive(null);

        classService.updateClassActiveStatus(EXISTING_CLASS_ID, request);

        Boolean isActive = classRepository.findById(EXISTING_CLASS_ID).orElseThrow().getIsActive();
        assertEquals(Boolean.TRUE, isActive);
    }
}
