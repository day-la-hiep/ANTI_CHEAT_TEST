package com.example.demo.examOnline.service.impl.exammanagement.notificationServiceImplTest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.examOnline.domain.Notification;
import com.example.demo.examOnline.domain.enums.NotificationType;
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
class NotificationServiceImplNotifyStudentsInClassTest {

    @Autowired
    private NotificationServiceImpl notificationService;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private NotificationServiceTestHelper helper;

    @Test
    @Order(1)
    void TC_NOTI_NS_01_notifyStudentsInClass_shouldCreateNotificationsForAllStudents() {
        int teacherId = 99501;
        int classId = 99503;
        int s1 = 99511;
        int s2 = 99512;
        int s3 = 99513;
        LocalDateTime now = LocalDateTime.now();

        helper.seedUser(new NotificationServiceTestHelper.UserSeed(
                teacherId, "teacher-99501@test.com", "hash", "Teacher 99501", "09000099501", null,
                "T-99501", "TEACHER", true, Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));

        helper.seedClass(new NotificationServiceTestHelper.ClassSeed(
                classId, "Class " + classId, "CLASS-99503", "Class notify", teacherId, true,
                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));

        seedStudent(s1, now);
        seedStudent(s2, now);
        seedStudent(s3, now);
        helper.seedStudentsToClass(classId, List.of(s1, s2, s3));

        assertDoesNotThrow(() -> notificationService.notifyStudentsInClass(
                classId,
                "TC_NOTI_NS_01_Title",
                "TC_NOTI_NS_01_Message",
                NotificationType.EXAM,
                teacherId));

        assertCreatedForUser(s1, "TC_NOTI_NS_01_Title", NotificationType.EXAM);
        assertCreatedForUser(s2, "TC_NOTI_NS_01_Title", NotificationType.EXAM);
        assertCreatedForUser(s3, "TC_NOTI_NS_01_Title", NotificationType.EXAM);
    }

    @Test
    @Order(2)
    void TC_NOTI_NS_02_notifyStudentsInClass_emptyClass_shouldCreateNoNotifications() {
        int teacherId = 99601;
        int classId = 99603;
        LocalDateTime now = LocalDateTime.now();

        helper.seedUser(new NotificationServiceTestHelper.UserSeed(
                teacherId, "teacher-99601@test.com", "hash", "Teacher 99601", "09000099601", null,
                "T-99601", "TEACHER", true, Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
        helper.seedClass(new NotificationServiceTestHelper.ClassSeed(
                classId, "Class " + classId, "CLASS-99603", "Empty class", teacherId, true,
                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));

        long before = notificationRepository.count();

        assertDoesNotThrow(() -> notificationService.notifyStudentsInClass(
                classId,
                "TC_NOTI_NS_02_Title",
                "TC_NOTI_NS_02_Message",
                NotificationType.CLASS,
                teacherId));

        long after = notificationRepository.count();
        assertEquals(before, after);
    }

    @Test
    @Order(3)
    void TC_NOTI_NS_03_notifyStudentsInClass_classNotFound_shouldNotThrow() {
        assertDoesNotThrow(() -> notificationService.notifyStudentsInClass(
                123456789,
                "TC_NOTI_NS_03_Title",
                "TC_NOTI_NS_03_Message",
                NotificationType.SYSTEM,
                0));
    }

    @Test
    @Order(4)
    void TC_NOTI_NS_04_notifyStudentsInClass_senderNotFound_shouldStillCreateForStudents() {
        int teacherId = 99701;
        int classId = 99703;
        int s1 = 99711;
        int s2 = 99712;
        LocalDateTime now = LocalDateTime.now();

        helper.seedUser(new NotificationServiceTestHelper.UserSeed(
                teacherId, "teacher-99701@test.com", "hash", "Teacher 99701", "09000099701", null,
                "T-99701", "TEACHER", true, Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
        helper.seedClass(new NotificationServiceTestHelper.ClassSeed(
                classId, "Class " + classId, "CLASS-99703", "Class sender missing", teacherId, true,
                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
        seedStudent(s1, now);
        seedStudent(s2, now);
        helper.seedStudentsToClass(classId, List.of(s1, s2));

        assertDoesNotThrow(() -> notificationService.notifyStudentsInClass(
                classId,
                "TC_NOTI_NS_04_Title",
                "TC_NOTI_NS_04_Message",
                NotificationType.CLASS,
                99999999));

        List<Notification> n1 = notificationRepository.findByUserIdOrderByCreatedAtDesc(s1, PageRequest.of(0, 10)).getContent();
        List<Notification> n2 = notificationRepository.findByUserIdOrderByCreatedAtDesc(s2, PageRequest.of(0, 10)).getContent();

        assertTrue(n1.stream().anyMatch(n -> "TC_NOTI_NS_04_Title".equals(n.getTitle()) && n.getSender() == null));
        assertTrue(n2.stream().anyMatch(n -> "TC_NOTI_NS_04_Title".equals(n.getTitle()) && n.getSender() == null));
    }

    private void seedStudent(int studentId, LocalDateTime now) {
        helper.seedUser(new NotificationServiceTestHelper.UserSeed(
                studentId, "student-" + studentId + "@test.com", "hash", "Student " + studentId,
                "091000" + studentId, null, "S-" + studentId, "STUDENT", true,
                Timestamp.valueOf(now.minusDays(2)), Timestamp.valueOf(now.minusDays(1))));
    }

    private void assertCreatedForUser(int userId, String title, NotificationType type) {
        List<Notification> notifications = notificationRepository
                .findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, 20))
                .getContent();
        assertTrue(notifications.stream()
                .anyMatch(n -> title.equals(n.getTitle()) && type == n.getNotificationType() && Boolean.FALSE.equals(n.getIsRead())));
    }
}
