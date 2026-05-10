package com.example.demo.examOnline.service.impl.exammanagement.notificationServiceImplTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.examOnline.domain.Notification;
import com.example.demo.examOnline.domain.enums.NotificationType;
import com.example.demo.examOnline.repository.AssignmentSubmissionRepository;
import com.example.demo.examOnline.repository.ClassRepository;
import com.example.demo.examOnline.repository.NotificationRepository;
import com.example.demo.examOnline.repository.PostRepository;
import com.example.demo.examOnline.repository.StudentClassRepository;
import com.example.demo.examOnline.repository.UserRepository;
import com.example.demo.examOnline.service.impl.NotificationServiceImpl;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/online_exam_platform?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true",
        "spring.datasource.username=root",
        "spring.datasource.password=dnp220598",
        "spring.jpa.hibernate.ddl-auto=update",
        "spring.jpa.properties.hibernate.enable_lazy_load_no_trans=true"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ NotificationServiceImpl.class, NotificationServiceTestHelper.class })
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class NotificationServiceImplCreateNotificationTest {

    @Autowired
    private NotificationServiceImpl notificationService;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private NotificationServiceTestHelper helper;

    @Autowired
    private StudentClassRepository studentClassRepository;
    @Autowired
    private PostRepository postRepository;
    @Autowired
    private AssignmentSubmissionRepository assignmentSubmissionRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ClassRepository classRepository;

    @Test
    @Order(1)
    void TC_NOTI_CR_01_createNotification_fullData_shouldPersistAllFields() {
        int teacherId = 99101;
        int studentId = 99102;
        int classId = 99103;

        helper.seedTeacherStudentClass(teacherId, studentId, classId);

        Notification created = notificationService.createNotification(
                studentId,
                "TC_NOTI_CR_01_Title",
                "TC_NOTI_CR_01_Message",
                NotificationType.CLASS,
                teacherId,
                classId);

        assertNotNull(created);
        assertNotNull(created.getNotificationId());
        Notification saved = notificationRepository.findById(created.getNotificationId()).orElseThrow();

        assertEquals(studentId, saved.getUser().getUserId());
        assertEquals("TC_NOTI_CR_01_Title", saved.getTitle());
        assertEquals("TC_NOTI_CR_01_Message", saved.getMessage());
        assertEquals(NotificationType.CLASS, saved.getNotificationType());
        assertEquals(false, saved.getIsRead());
        assertEquals(teacherId, saved.getSender().getUserId());
        assertEquals(classId, saved.getClassEntity().getClassId());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    @Order(2)
    void TC_NOTI_CR_02_createNotification_userNotFound_shouldReturnNull() {
        Notification created = notificationService.createNotification(
                999999,
                "TC_NOTI_CR_02_Title",
                "TC_NOTI_CR_02_Message",
                NotificationType.SYSTEM,
                null,
                null);

        assertNull(created);
    }

    @Test
    @Order(3)
    void TC_NOTI_CR_03_createNotification_senderAndClassNotFound_shouldStillCreateWithNullLinks() {
        int teacherId = 99301;
        int studentId = 99302;
        int classId = 99303;
        helper.seedTeacherStudentClass(teacherId, studentId, classId);

        Notification created = notificationService.createNotification(
                studentId,
                "TC_NOTI_CR_03_Title",
                "TC_NOTI_CR_03_Message",
                NotificationType.PERSONAL,
                888888,
                777777);

        assertNotNull(created);
        Notification saved = notificationRepository.findById(created.getNotificationId()).orElseThrow();
        assertEquals(studentId, saved.getUser().getUserId());
        assertNull(saved.getSender());
        assertNull(saved.getClassEntity());
    }

    @Test
    @Order(4)
    void TC_NOTI_CR_04_createNotification_nullOptionalFields_shouldCreateSuccessfully() {
        int teacherId = 99401;
        int studentId = 99402;
        int classId = 99403;
        helper.seedTeacherStudentClass(teacherId, studentId, classId);

        Notification created = notificationService.createNotification(
                studentId,
                "TC_NOTI_CR_04_Title",
                "TC_NOTI_CR_04_Message",
                NotificationType.SYSTEM,
                null,
                null);

        assertNotNull(created);
        Notification saved = notificationRepository.findById(created.getNotificationId()).orElseThrow();
        assertEquals(studentId, saved.getUser().getUserId());
        assertNull(saved.getSender());
        assertNull(saved.getClassEntity());
        assertTrue(saved.getCreatedAt().isBefore(LocalDateTime.now().plusSeconds(5)));
    }
}
