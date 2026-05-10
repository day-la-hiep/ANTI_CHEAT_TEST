package com.example.demo.examOnline.service.impl.exammanagement.notificationServiceImplTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
class NotificationServiceImplGetNotificationByIdTest {

    @Autowired
    private NotificationServiceImpl notificationService;
    @Autowired
    private NotificationServiceTestHelper helper;

    @Test
    @Order(1)
    void TC_NOTI_GID_01_getNotificationById_ownNotification_shouldReturnDetail() {
        int teacherId = 99901;
        int studentId = 99902;
        int classId = 99903;
        int notificationId = 99911;
        LocalDateTime now = LocalDateTime.now();

        helper.seedTeacherStudentClass(teacherId, studentId, classId);
        helper.seedNotification(new NotificationServiceTestHelper.NotificationSeed(
                notificationId,
                "TC_NOTI_GID_01_Title",
                "TC_NOTI_GID_01_Message",
                "PERSONAL",
                false,
                Timestamp.valueOf(now.minusMinutes(8)),
                studentId,
                classId,
                teacherId));

        Notification actual = notificationService.getNotificationById(notificationId, studentId);
        assertEquals(notificationId, actual.getNotificationId());
        assertEquals("TC_NOTI_GID_01_Title", actual.getTitle());
        assertEquals("TC_NOTI_GID_01_Message", actual.getMessage());
        assertEquals(studentId, actual.getUser().getUserId());
    }

    @Test
    @Order(2)
    void TC_NOTI_GID_02_getNotificationById_notFound_shouldThrow() {
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> notificationService.getNotificationById(99999999, 99902));
        assertTrue(ex.getMessage().contains("Notification not found"));
    }

    @Test
    @Order(3)
    void TC_NOTI_GID_03_getNotificationById_otherUserAccess_shouldThrow() {
        int teacherId = 99921;
        int ownerId = 99922;
        int otherUserId = 99923;
        int classId = 99924;
        int notificationId = 99925;
        LocalDateTime now = LocalDateTime.now();

        helper.seedTeacherStudentClass(teacherId, ownerId, classId);
        helper.seedUser(new NotificationServiceTestHelper.UserSeed(
                otherUserId, "student-" + otherUserId + "@test.com", "hash", "Student " + otherUserId,
                "091000" + otherUserId, null, "S-" + otherUserId, "STUDENT", true,
                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));

        helper.seedNotification(new NotificationServiceTestHelper.NotificationSeed(
                notificationId,
                "TC_NOTI_GID_03_Title",
                "TC_NOTI_GID_03_Message",
                "SYSTEM",
                false,
                Timestamp.valueOf(now.minusMinutes(7)),
                ownerId,
                classId,
                teacherId));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> notificationService.getNotificationById(notificationId, otherUserId));
        assertEquals("You can only access your own notifications", ex.getMessage());
    }
}
