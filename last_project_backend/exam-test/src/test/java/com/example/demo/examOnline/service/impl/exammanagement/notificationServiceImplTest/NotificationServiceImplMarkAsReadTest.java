package com.example.demo.examOnline.service.impl.exammanagement.notificationServiceImplTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Timestamp;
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
import com.example.demo.examOnline.repository.NotificationRepository;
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
class NotificationServiceImplMarkAsReadTest {

    @Autowired
    private NotificationServiceImpl notificationService;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private NotificationServiceTestHelper helper;

    @Test
    @Order(1)
    void TC_NOTI_MAR_01_markAsRead_ownNotification_shouldSetReadTrue() {
        int teacherId = 99801;
        int studentId = 99802;
        int classId = 99803;
        int notificationId = 99811;
        LocalDateTime now = LocalDateTime.now();

        helper.seedTeacherStudentClass(teacherId, studentId, classId);
        helper.seedNotification(new NotificationServiceTestHelper.NotificationSeed(
                notificationId,
                "TC_NOTI_MAR_01_Title",
                "TC_NOTI_MAR_01_Message",
                "SYSTEM",
                false,
                Timestamp.valueOf(now.minusMinutes(10)),
                studentId,
                classId,
                teacherId));

        notificationService.markAsRead(notificationId, studentId);

        Notification saved = notificationRepository.findById(notificationId).orElseThrow();
        assertTrue(Boolean.TRUE.equals(saved.getIsRead()));
    }

    @Test
    @Order(2)
    void TC_NOTI_MAR_02_markAsRead_notificationNotFound_shouldThrow() {
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> notificationService.markAsRead(123456789, 99802));
        assertTrue(ex.getMessage().contains("Notification not found"));
    }

    @Test
    @Order(3)
    void TC_NOTI_MAR_03_markAsRead_otherUserNotification_shouldThrowAndRemainUnread() {
        int teacherId = 99821;
        int ownerId = 99822;
        int attackerId = 99823;
        int classId = 99824;
        int notificationId = 99825;
        LocalDateTime now = LocalDateTime.now();

        helper.seedTeacherStudentClass(teacherId, ownerId, classId);
        helper.seedUser(new NotificationServiceTestHelper.UserSeed(
                attackerId, "student-" + attackerId + "@test.com", "hash", "Student " + attackerId,
                "091000" + attackerId, null, "S-" + attackerId, "STUDENT", true,
                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));

        helper.seedNotification(new NotificationServiceTestHelper.NotificationSeed(
                notificationId,
                "TC_NOTI_MAR_03_Title",
                "TC_NOTI_MAR_03_Message",
                "SYSTEM",
                false,
                Timestamp.valueOf(now.minusMinutes(6)),
                ownerId,
                classId,
                teacherId));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> notificationService.markAsRead(notificationId, attackerId));
        assertEquals("You can only mark your own notifications as read", ex.getMessage());

        Notification saved = notificationRepository.findById(notificationId).orElseThrow();
        assertFalse(Boolean.TRUE.equals(saved.getIsRead()));
    }
}
