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
class NotificationServiceImplCheckAndNotifyAssignmentDeadlinesTest {

    @Autowired
    private NotificationServiceImpl notificationService;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private NotificationServiceTestHelper helper;

    @Test
    @Order(1)
    void TC_NOTI_DEAD_01_checkDeadline_dueWithinWindow_notSubmitted_shouldCreateNotification() {
        int teacherId = 991001;
        int studentId = 991002;
        int classId = 991003;
        int assignmentId = 991011;
        LocalDateTime now = LocalDateTime.now();

        helper.seedTeacherStudentClass(teacherId, studentId, classId);
        helper.seedPost(new NotificationServiceTestHelper.PostSeed(
                assignmentId,
                classId,
                teacherId,
                "TC_NOTI_DEAD_01_Assignment",
                "Content",
                "ASSIGNMENT",
                Timestamp.valueOf(now.plusHours(6)),
                10.0,
                null,
                Timestamp.valueOf(now.minusHours(1)),
                Timestamp.valueOf(now.minusHours(1))));

        notificationService.checkAndNotifyAssignmentDeadlines(studentId);

        List<Notification> notifications = notificationRepository
                .findByUserIdOrderByCreatedAtDesc(studentId, PageRequest.of(0, 20))
                .getContent();

        assertTrue(notifications.stream().anyMatch(n ->
                n.getNotificationType() == NotificationType.ASSIGNMENT_DEADLINE
                        && n.getTitle().contains("B")
                        && n.getMessage().contains("TC_NOTI_DEAD_01_Assignment")));
    }

    @Test
    @Order(2)
    void TC_NOTI_DEAD_02_checkDeadline_alreadySubmitted_shouldNotCreateNotification() {
        int teacherId = 992001;
        int studentId = 992002;
        int classId = 992003;
        int assignmentId = 992011;
        int submissionId = 992021;
        LocalDateTime now = LocalDateTime.now();

        helper.seedTeacherStudentClass(teacherId, studentId, classId);
        helper.seedPost(new NotificationServiceTestHelper.PostSeed(
                assignmentId,
                classId,
                teacherId,
                "TC_NOTI_DEAD_02_Assignment",
                "Content",
                "ASSIGNMENT",
                Timestamp.valueOf(now.plusHours(8)),
                10.0,
                null,
                Timestamp.valueOf(now.minusHours(1)),
                Timestamp.valueOf(now.minusHours(1))));

        helper.seedAssignmentSubmission(new NotificationServiceTestHelper.AssignmentSubmissionSeed(
                submissionId,
                assignmentId,
                studentId,
                "LINK",
                "https://submitted",
                null,
                null,
                Timestamp.valueOf(now.minusMinutes(10)),
                Timestamp.valueOf(now.minusMinutes(10)),
                null));

        long before = notificationRepository.count();
        notificationService.checkAndNotifyAssignmentDeadlines(studentId);
        long after = notificationRepository.count();

        assertEquals(before, after);
    }

    @Test
    @Order(3)
    void TC_NOTI_DEAD_03_checkDeadline_recentDuplicateExists_shouldNotCreateNewNotification() {
        int teacherId = 993001;
        int studentId = 993002;
        int classId = 993003;
        int assignmentId = 993011;
        int notificationId = 993031;
        LocalDateTime now = LocalDateTime.now();
        String assignmentTitle = "TC_NOTI_DEAD_03_Assignment";

        helper.seedTeacherStudentClass(teacherId, studentId, classId);
        helper.seedPost(new NotificationServiceTestHelper.PostSeed(
                assignmentId,
                classId,
                teacherId,
                assignmentTitle,
                "Content",
                "ASSIGNMENT",
                Timestamp.valueOf(now.plusHours(5)),
                10.0,
                null,
                Timestamp.valueOf(now.minusHours(1)),
                Timestamp.valueOf(now.minusHours(1))));

        helper.seedNotification(new NotificationServiceTestHelper.NotificationSeed(
                notificationId,
                "Bai tap sap het han",
                "Bai tap '" + assignmentTitle + "' con 1 ngay nua la het han.",
                "ASSIGNMENT_DEADLINE",
                false,
                Timestamp.valueOf(now.minusMinutes(30)),
                studentId,
                classId,
                teacherId));

        long before = notificationRepository.findByUserIdOrderByCreatedAtDesc(studentId, PageRequest.of(0, 100))
                .getContent().stream()
                .filter(n -> n.getNotificationType() == NotificationType.ASSIGNMENT_DEADLINE
                        && n.getMessage().contains(assignmentTitle))
                .count();

        notificationService.checkAndNotifyAssignmentDeadlines(studentId);

        long after = notificationRepository.findByUserIdOrderByCreatedAtDesc(studentId, PageRequest.of(0, 100))
                .getContent().stream()
                .filter(n -> n.getNotificationType() == NotificationType.ASSIGNMENT_DEADLINE
                        && n.getMessage().contains(assignmentTitle))
                .count();

        assertEquals(before, after);
    }

    @Test
    @Order(4)
    void TC_NOTI_DEAD_04_checkDeadline_oldDuplicateExists_shouldCreateNewNotification() {
        int teacherId = 994001;
        int studentId = 994002;
        int classId = 994003;
        int assignmentId = 994011;
        int notificationId = 994031;
        LocalDateTime now = LocalDateTime.now();
        String assignmentTitle = "TC_NOTI_DEAD_04_Assignment";

        helper.seedTeacherStudentClass(teacherId, studentId, classId);
        helper.seedPost(new NotificationServiceTestHelper.PostSeed(
                assignmentId,
                classId,
                teacherId,
                assignmentTitle,
                "Content",
                "ASSIGNMENT",
                Timestamp.valueOf(now.plusHours(7)),
                10.0,
                null,
                Timestamp.valueOf(now.minusHours(1)),
                Timestamp.valueOf(now.minusHours(1))));

        helper.seedNotification(new NotificationServiceTestHelper.NotificationSeed(
                notificationId,
                "Bai tap sap het han",
                "Bai tap '" + assignmentTitle + "' con 1 ngay nua la het han.",
                "ASSIGNMENT_DEADLINE",
                false,
                Timestamp.valueOf(now.minusHours(3)),
                studentId,
                classId,
                teacherId));

        long before = notificationRepository.findByUserIdOrderByCreatedAtDesc(studentId, PageRequest.of(0, 100))
                .getContent().stream()
                .filter(n -> n.getNotificationType() == NotificationType.ASSIGNMENT_DEADLINE
                        && n.getMessage().contains(assignmentTitle))
                .count();

        notificationService.checkAndNotifyAssignmentDeadlines(studentId);

        long after = notificationRepository.findByUserIdOrderByCreatedAtDesc(studentId, PageRequest.of(0, 100))
                .getContent().stream()
                .filter(n -> n.getNotificationType() == NotificationType.ASSIGNMENT_DEADLINE
                        && n.getMessage().contains(assignmentTitle))
                .count();

        assertEquals(before + 1, after);
    }

    @Test
    @Order(5)
    void TC_NOTI_DEAD_05_checkDeadline_dueOutsideWindow_shouldNotCreateNotification() {
        int teacherId = 995001;
        int studentId = 995002;
        int classId = 995003;
        int assignmentId = 995011;
        LocalDateTime now = LocalDateTime.now();

        helper.seedTeacherStudentClass(teacherId, studentId, classId);
        helper.seedPost(new NotificationServiceTestHelper.PostSeed(
                assignmentId,
                classId,
                teacherId,
                "TC_NOTI_DEAD_05_Assignment",
                "Content",
                "ASSIGNMENT",
                Timestamp.valueOf(now.plusHours(30)),
                10.0,
                null,
                Timestamp.valueOf(now.minusHours(1)),
                Timestamp.valueOf(now.minusHours(1))));

        long before = notificationRepository.count();
        notificationService.checkAndNotifyAssignmentDeadlines(studentId);
        long after = notificationRepository.count();

        assertEquals(before, after);
    }

    @Test
    @Order(6)
    void TC_NOTI_DEAD_06_checkDeadline_userNotFound_shouldNotThrow() {
        assertDoesNotThrow(() -> notificationService.checkAndNotifyAssignmentDeadlines(987654321));
    }
}
