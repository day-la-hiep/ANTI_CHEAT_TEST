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

        helper.clearData();

        helper.seedUser(new ClassServiceTestHelper.UserSeed(
                TEACHER_ID,
                "teacher@test.com",
                "hash",
                "Teacher Test",
                "0900000001",
                null,
                "TEACHER001",
                "TEACHER",
                true,
                Timestamp.valueOf(now),
                Timestamp.valueOf(now)
        ));

        helper.seedUser(new ClassServiceTestHelper.UserSeed(
                STUDENT_ID,
                "student@test.com",
                "hash",
                "Student Test",
                "0900000002",
                null,
                "STUDENT001",
                "STUDENT",
                true,
                Timestamp.valueOf(now),
                Timestamp.valueOf(now)
        ));

        helper.seedClass(new ClassServiceTestHelper.ClassSeed(
                EXISTING_CLASS_ID,
                "Toán Cao Cấp",
                "MATH101",
                "Mô tả lớp",
                TEACHER_ID,
                true,
                Timestamp.valueOf(now),
                Timestamp.valueOf(now)
        ));
    }

    @Test
    void TC_CLASS_001_getClassInformationDetail_success() {
        ClassResponseDTO response = classService.getClassInformationDetail(EXISTING_CLASS_ID);

        assertNotNull(response);
        assertEquals("Toán Cao Cấp", response.getClassName());
    }

    @Test
    void TC_CLASS_002_getClassInformationDetail_classNotFound() {
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> classService.getClassInformationDetail(999));

        assertEquals("Không có thông tin về lớp học này", ex.getMessage());
    }

    @Test
    void TC_CLASS_003_updateClassInformation_duplicateCode() {

        helper.seedClass(new ClassServiceTestHelper.ClassSeed(
                3000,
                "Java",
                "JAVA01",
                "Desc",
                TEACHER_ID,
                true,
                Timestamp.valueOf(now),
                Timestamp.valueOf(now)
        ));

        UpdateClassInformationRequest request = new UpdateClassInformationRequest();
        request.setClassCode("JAVA01");

        assertThrows(DataIntegrityViolationException.class,
                () -> classService.updateClassInfomationDetail(EXISTING_CLASS_ID, request));
    }

    @Test
    void TC_CLASS_004_updateClassInformation_classNotFound() {

        UpdateClassInformationRequest request = new UpdateClassInformationRequest();
        request.setClassName("Tên mới");

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> classService.updateClassInfomationDetail(999, request));

        assertEquals("Không tìm thấy class với id : 999", ex.getMessage());
    }

    @Test
    void TC_CLASS_005_updateClassInformation_success() {

        UpdateClassInformationRequest request = new UpdateClassInformationRequest();
        request.setClassCode("NEW101");
        request.setClassName("Tên mới");
        request.setDescription("Mô tả mới");

        classService.updateClassInfomationDetail(EXISTING_CLASS_ID, request);

        Classes updated = classRepository.findById(EXISTING_CLASS_ID).orElse(null);

        assertNotNull(updated);
        assertEquals("NEW101", updated.getClassCode());
        assertEquals("Tên mới", updated.getClassName());
        assertEquals("Mô tả mới", updated.getDescription());
    }

    @Test
    void TC_CLASS_006_updateClassInformation_classCodeNull() {

        UpdateClassInformationRequest request = new UpdateClassInformationRequest();
        request.setClassCode(null);
        request.setClassName("Tên mới");

        classService.updateClassInfomationDetail(EXISTING_CLASS_ID, request);

        Classes updated = classRepository.findById(EXISTING_CLASS_ID).orElse(null);

        assertEquals("MATH101", updated.getClassCode());
    }

    @Test
    void TC_CLASS_007_updateClassInformation_classNameNull() {

        UpdateClassInformationRequest request = new UpdateClassInformationRequest();
        request.setClassName(null);
        request.setClassCode("NEW101");

        classService.updateClassInfomationDetail(EXISTING_CLASS_ID, request);

        Classes updated = classRepository.findById(EXISTING_CLASS_ID).orElse(null);

        assertEquals("Toán Cao Cấp", updated.getClassName());
    }

    @Test
    void TC_CLASS_008_updateClassInformation_descriptionNull() {

        UpdateClassInformationRequest request = new UpdateClassInformationRequest();
        request.setDescription(null);
        request.setClassCode("NEW101");

        classService.updateClassInfomationDetail(EXISTING_CLASS_ID, request);

        Classes updated = classRepository.findById(EXISTING_CLASS_ID).orElse(null);

        assertEquals("Mô tả lớp", updated.getDescription());
    }

    @Test
    void TC_CLASS_009_getClassOfTeacher_includeArchivedTrue() {

        Page<ClassResponseDTO> result =
                classService.getClassOfTeacher(TEACHER_ID, true, PageRequest.of(0, 10));

        assertNotNull(result);
    }

    @Test
    void TC_CLASS_010_getClassOfTeacher_includeArchivedFalse() {

        Page<ClassResponseDTO> result =
                classService.getClassOfTeacher(TEACHER_ID, false, PageRequest.of(0, 10));

        assertNotNull(result);
    }

    @Test
    void TC_CLASS_011_getClassOfTeacher_includeArchivedNull() {

        Page<ClassResponseDTO> result =
                classService.getClassOfTeacher(TEACHER_ID, null, PageRequest.of(0, 10));

        assertNotNull(result);
    }

    @Test
    void TC_CLASS_012_getClassOptions_success() {

        List<ClassOptionResponse> result =
                classService.getClassOptions(TEACHER_ID);

        assertNotNull(result);
    }

    @Test
    void TC_CLASS_013_getRequestOfClass_success() {

        jdbcTemplate.update(
                "INSERT INTO class_requests(request_id,class_id,student_id,requested_at) VALUES (?,?,?,?)",
                100,
                EXISTING_CLASS_ID,
                STUDENT_ID,
                Timestamp.valueOf(now)
        );

        Page<RequestJoinClassResponse> result =
                classService.getRequestOfClass(EXISTING_CLASS_ID, PageRequest.of(0, 10));

        assertEquals(1, result.getTotalElements());
    }

    @Test
    void TC_CLASS_014_getStudentOfClass_success() {

        jdbcTemplate.update(
                "INSERT INTO student_classes(student_id,class_id,joined_at) VALUES (?,?,?)",
                STUDENT_ID,
                EXISTING_CLASS_ID,
                Timestamp.valueOf(now)
        );

        Page<UserResponseDTO> result =
                classService.getStudentOfClass(EXISTING_CLASS_ID, PageRequest.of(0, 10));

        assertEquals(1, result.getTotalElements());
    }

    @Test
    void TC_CLASS_015_deleteStudentFromClass_listNull() {

        DeleteUserRequest request = new DeleteUserRequest();
        request.setListUserId(null);

        assertThrows(IllegalArgumentException.class,
                () -> classService.deleteStudentFromClass(EXISTING_CLASS_ID, request));
    }

    @Test
    void TC_CLASS_016_deleteStudentFromClass_listEmpty() {

        DeleteUserRequest request = new DeleteUserRequest();
        request.setListUserId(List.of());

        assertThrows(IllegalArgumentException.class,
                () -> classService.deleteStudentFromClass(EXISTING_CLASS_ID, request));
    }

    @Test
    void TC_CLASS_017_deleteStudentFromClass_success() {

        jdbcTemplate.update(
                "INSERT INTO student_classes(student_id,class_id,joined_at) VALUES (?,?,?)",
                STUDENT_ID,
                EXISTING_CLASS_ID,
                Timestamp.valueOf(now)
        );

        DeleteUserRequest request = new DeleteUserRequest();
        request.setListUserId(List.of(STUDENT_ID));

        classService.deleteStudentFromClass(EXISTING_CLASS_ID, request);

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM student_classes WHERE student_id=?",
                Integer.class,
                STUDENT_ID
        );

        assertEquals(0, count);
    }

    @Test
    void TC_CLASS_018_handleRequestJoinClass_invalidRequest() {

        HandleJoinRequestRequest request = new HandleJoinRequestRequest();
        request.setClassRequestId(List.of(999));
        request.setStatus("APPROVED");

        assertThrows(IllegalArgumentException.class,
                () -> classService.handleRequestJoinClass(request));
    }

    @Test
    void TC_CLASS_019_handleRequestJoinClass_rejectRequest() {

        jdbcTemplate.update(
                "INSERT INTO class_requests(request_id,class_id,student_id,requested_at) VALUES (?,?,?,?)",
                101,
                EXISTING_CLASS_ID,
                STUDENT_ID,
                Timestamp.valueOf(now)
        );

        HandleJoinRequestRequest request = new HandleJoinRequestRequest();
        request.setClassRequestId(List.of(101));
        request.setStatus("REJECTED");

        classService.handleRequestJoinClass(request);

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM class_requests WHERE request_id=?",
                Integer.class,
                101
        );

        assertEquals(0, count);
    }

    @Test
    void TC_CLASS_020_handleRequestJoinClass_approveRequest() {

        jdbcTemplate.update(
                "INSERT INTO class_requests(request_id,class_id,student_id,requested_at) VALUES (?,?,?,?)",
                102,
                EXISTING_CLASS_ID,
                STUDENT_ID,
                Timestamp.valueOf(now)
        );

        HandleJoinRequestRequest request = new HandleJoinRequestRequest();
        request.setClassRequestId(List.of(102));
        request.setStatus("APPROVED");

        classService.handleRequestJoinClass(request);

        verify(notificationService).notifyUser(
                eq(STUDENT_ID),
                anyString(),
                anyString(),
                any(),
                anyInt(),
                anyInt()
        );
    }

    @Test
    void TC_CLASS_021_createClass_success() {

        CreateClassRequest request = new CreateClassRequest();
        request.setTeacherId(TEACHER_ID);
        request.setClassName("Lập trình Java");

        CreateClassResponse response = classService.createClass(request);

        assertNotNull(response);
    }

    @Test
    void TC_CLASS_022_createClass_teacherNotFound() {

        CreateClassRequest request = new CreateClassRequest();
        request.setTeacherId(999);
        request.setClassName("Lập trình Java");

        assertThrows(RuntimeException.class,
                () -> classService.createClass(request));
    }

    @Test
    void TC_CLASS_023_createClass_fullSpaceClassName() {

        CreateClassRequest request = new CreateClassRequest();
        request.setTeacherId(TEACHER_ID);
        request.setClassName("     ");

        assertThrows(RuntimeException.class,
                () -> classService.createClass(request));
    }

    @Test
    void TC_CLASS_024_createClass_userNotTeacher() {

        CreateClassRequest request = new CreateClassRequest();
        request.setTeacherId(STUDENT_ID);
        request.setClassName("Java");

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> classService.createClass(request));

        assertEquals("Người dùng này không phải giáo viên", ex.getMessage());
    }

    @Test
    void TC_CLASS_025_deleteClass_classIdNull() {

        DeleteClassRequest request = new DeleteClassRequest();
        request.setClassId(null);

        assertThrows(IllegalArgumentException.class,
                () -> classService.deleteClass(request));
    }

    @Test
    void TC_CLASS_026_deleteClass_classIdEmpty() {

        DeleteClassRequest request = new DeleteClassRequest();
        request.setClassId(List.of());

        assertThrows(IllegalArgumentException.class,
                () -> classService.deleteClass(request));
    }

    @Test
    void TC_CLASS_027_deleteClass_success() {

        DeleteClassRequest request = new DeleteClassRequest();
        request.setClassId(List.of(EXISTING_CLASS_ID));

        classService.deleteClass(request);

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM classes WHERE class_id=?",
                Integer.class,
                EXISTING_CLASS_ID
        );

        assertEquals(0, count);
    }
}
