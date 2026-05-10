package com.example.demo.examOnline.service.impl.postServiceImplTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.io.IOException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.demo.examOnline.dto.request.CreatePostRequest;
import com.example.demo.examOnline.dto.response.PostResponseDTO;
import com.example.demo.examOnline.repository.AssignmentSubmissionRepository;
import com.example.demo.examOnline.repository.ClassRepository;
import com.example.demo.examOnline.repository.PostRepository;
import com.example.demo.examOnline.repository.UserRepository;
import com.example.demo.examOnline.service.CloudinaryService;
import com.example.demo.examOnline.service.NotificationService;
import com.example.demo.examOnline.service.impl.PostServiceImpl;
import com.example.demo.examOnline.service.impl.postServiceImplTest.PostServiceTestHelper.*;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/online_exam_platform?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true",
        "spring.datasource.username=root",
        "spring.datasource.password=dnp220598",
        "spring.jpa.hibernate.ddl-auto=update"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional
@Import(PostServiceTestHelper.class)
class PostServiceImplTest {

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private ClassRepository classRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AssignmentSubmissionRepository assignmentSubmissionRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PostServiceTestHelper helper;

    private CloudinaryService cloudinaryService;
    private NotificationService notificationService;
    private PostServiceImpl postService;

    private final int TEACHER_ID = 3001;
    private final int STUDENT_ID = 3002;
    private final int CLASS_ID = 3010;

    private final int ANNOUNCEMENT_POST_ID = 3020;
    private final int ASSIGNMENT_POST_ID = 3021;

    private LocalDateTime now;

    @BeforeEach
    void setUp() {

        cloudinaryService = mock(CloudinaryService.class);
        notificationService = mock(NotificationService.class);

        postService = new PostServiceImpl(
                postRepository,
                classRepository,
                userRepository,
                assignmentSubmissionRepository,
                cloudinaryService,
                notificationService
        );

        now = LocalDateTime.now();

        helper.seedUser(new UserSeed(
                TEACHER_ID,
                "teacher@test.com",
                "hash",
                "Teacher Test",
                "0900000001",
                null,
                "T001",
                "TEACHER",
                true,
                Timestamp.valueOf(now),
                Timestamp.valueOf(now)
        ));

        helper.seedUser(new UserSeed(
                STUDENT_ID,
                "student@test.com",
                "hash",
                "Student Test",
                "0900000002",
                null,
                "S001",
                "STUDENT",
                true,
                Timestamp.valueOf(now),
                Timestamp.valueOf(now)
        ));

        helper.seedClass(new ClassSeed(
                CLASS_ID,
                "Java Advanced",
                "JAVA01",
                "Description",
                TEACHER_ID,
                true,
                Timestamp.valueOf(now),
                Timestamp.valueOf(now)
        ));

        helper.seedPost(new PostSeed(
                ANNOUNCEMENT_POST_ID,
                CLASS_ID,
                TEACHER_ID,
                "Announcement",
                "Content",
                "ANNOUNCEMENT",
                null,
                null,
                null,
                Timestamp.valueOf(now),
                Timestamp.valueOf(now)
        ));

        helper.seedPost(new PostSeed(
                ASSIGNMENT_POST_ID,
                CLASS_ID,
                TEACHER_ID,
                "Assignment",
                "Assignment Content",
                "ASSIGNMENT",
                Timestamp.valueOf(now.plusDays(7)),
                100.0,
                null,
                Timestamp.valueOf(now),
                Timestamp.valueOf(now)
        ));
    }

    // ======================================================
    // CREATE POST
    // ======================================================

    @Test
    void TC_CLASS_028_createPost_Success_announcement() {

        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("Thông báo");
        request.setContent("Nội dung");
        request.setPostType("ANNOUNCEMENT");

        PostResponseDTO response = postService.createPost(request, null);

        assertNotNull(response);
        assertEquals("ANNOUNCEMENT", response.getPostType());
    }

    @Test
    void TC_CLASS_029_createPost_Success_assignment() {

        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("Bài tập");
        request.setContent("Làm bài");
        request.setPostType("ASSIGNMENT");
        request.setDueDate(now.plusDays(5));

        PostResponseDTO response = postService.createPost(request, null);

        assertNotNull(response);
        assertNotNull(response.getDueDate());
    }

    @Test
    void TC_CLASS_030_createPost_Fail_classNotFound() {

        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(999);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> postService.createPost(request, null));

        assertTrue(ex.getMessage().contains("Class not found"));
    }

    @Test
    void TC_CLASS_031_createPost_Fail_teacherNotFound() {

        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(999);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> postService.createPost(request, null));

        assertTrue(ex.getMessage().contains("Teacher not found"));
    }

    @Test
    void TC_CLASS_032_createPost_Fail_assignmentMissingDueDate() {

        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setPostType("ASSIGNMENT");

        assertThrows(RuntimeException.class,
                () -> postService.createPost(request, null));
    }

    @Test
    void TC_CLASS_033_createPost_Success_uploadAttachment() throws Exception {

        MultipartFile file = mock(MultipartFile.class);

        when(file.isEmpty()).thenReturn(false);

        when(cloudinaryService.uploadAssignmentFile(any(), anyString()))
                .thenReturn("http://file-url");

        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("Title");
        request.setContent("Content");
        request.setPostType("ANNOUNCEMENT");

        PostResponseDTO response = postService.createPost(request, file);

        assertEquals("http://file-url", response.getAttachmentUrl());
    }

    @Test
    void TC_CLASS_034_createPost_Success_attachmentNull() {

        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("Title");
        request.setContent("Content");
        request.setPostType("ANNOUNCEMENT");

        PostResponseDTO response = postService.createPost(request, null);

        assertNull(response.getAttachmentUrl());
    }

    @Test
    void TC_CLASS_035_createPost_Success_attachmentEmpty() {

        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(true);

        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("Title");
        request.setContent("Content");
        request.setPostType("ANNOUNCEMENT");

        PostResponseDTO response = postService.createPost(request, file);

        assertNull(response.getAttachmentUrl());
    }

    @Test
    void TC_CLASS_036_createPost_Fail_uploadIOException() throws Exception {

        MultipartFile file = mock(MultipartFile.class);

        when(file.isEmpty()).thenReturn(false);

        when(cloudinaryService.uploadAssignmentFile(any(), anyString()))
                .thenThrow(new IOException("Upload error"));

        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("Title");
        request.setContent("Content");
        request.setPostType("ANNOUNCEMENT");

        assertThrows(RuntimeException.class,
                () -> postService.createPost(request, file));
    }

    @Test
    void TC_CLASS_037_createPost_Fail_uploadOtherException() throws Exception {

        MultipartFile file = mock(MultipartFile.class);

        when(file.isEmpty()).thenReturn(false);

        when(cloudinaryService.uploadAssignmentFile(any(), anyString()))
                .thenThrow(new RuntimeException("Cloudinary error"));

        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("Title");
        request.setContent("Content");
        request.setPostType("ANNOUNCEMENT");

        assertThrows(RuntimeException.class,
                () -> postService.createPost(request, file));
    }

    @Test
    void TC_CLASS_038_createPost_Fail_titleFullSpace() {

        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("   ");
        request.setContent("Nội dung");
        request.setPostType("ANNOUNCEMENT");

        assertThrows(Exception.class,
                () -> postService.createPost(request, null));
    }

    @Test
    void TC_CLASS_039_createPost_Fail_contentFullSpace() {

        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("abc");
        request.setContent("   ");
        request.setPostType("ANNOUNCEMENT");

        assertThrows(Exception.class,
                () -> postService.createPost(request, null));
    }

    @Test
    void TC_CLASS_040_createPost_Success_notificationThrowException() {

        doThrow(new RuntimeException("Notify error"))
                .when(notificationService)
                .notifyStudentsInClass(anyInt(), anyString(), anyString(), any(), anyInt());

        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("Title");
        request.setContent("Content");
        request.setPostType("ANNOUNCEMENT");

        PostResponseDTO response = postService.createPost(request, null);

        assertNotNull(response);
    }

    @Test
    void TC_CLASS_041_createPost_Success_createdAtUpdatedAtSet() {

        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("Title");
        request.setContent("Content");
        request.setPostType("ANNOUNCEMENT");

        PostResponseDTO response = postService.createPost(request, null);

        assertNotNull(response.getCreatedAt());
        assertNotNull(response.getUpdatedAt());
    }

    @Test
    void TC_CLASS_042_createPost_Success_attachmentUrlSaved() throws Exception {

        MultipartFile file = mock(MultipartFile.class);

        when(file.isEmpty()).thenReturn(false);

        when(cloudinaryService.uploadAssignmentFile(any(), anyString()))
                .thenReturn("http://attachment-url");

        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("Title");
        request.setContent("Content");
        request.setPostType("ANNOUNCEMENT");

        PostResponseDTO response = postService.createPost(request, file);

        assertNotNull(response.getAttachmentUrl());
    }

    // ======================================================
    // GET CLASS FEED
    // ======================================================

    @Test
    void TC_CLASS_043_getClassFeed_Success() {

        List<PostResponseDTO> responses =
                postService.getClassFeed(CLASS_ID, STUDENT_ID);

        assertFalse(responses.isEmpty());
    }

    @Test
    void TC_CLASS_044_getClassFeed_AssignmentSubmitted() {

        helper.seedAssignmentSubmission(new AssignmentSubmissionSeed(
                5001,
                ASSIGNMENT_POST_ID,
                STUDENT_ID,
                "LINK",
                "http://abc.com",
                null,
                null,
                Timestamp.valueOf(now),
                Timestamp.valueOf(now),
                10.0
        ));

        List<PostResponseDTO> responses =
                postService.getClassFeed(CLASS_ID, STUDENT_ID);

        PostResponseDTO assignment =
                responses.stream()
                        .filter(p -> p.getPostType().equals("ASSIGNMENT"))
                        .findFirst()
                        .orElseThrow();

        assertTrue(assignment.getIsSubmitted());
    }

    @Test
    void TC_CLASS_045_getClassFeed_AssignmentNotSubmitted() {

        List<PostResponseDTO> responses =
                postService.getClassFeed(CLASS_ID, STUDENT_ID);

        PostResponseDTO assignment =
                responses.stream()
                        .filter(p -> p.getPostType().equals("ASSIGNMENT"))
                        .findFirst()
                        .orElseThrow();

        assertFalse(assignment.getIsSubmitted());
    }

    @Test
    void TC_CLASS_046_getClassFeed_currentUserIdNull() {

        List<PostResponseDTO> responses =
                postService.getClassFeed(CLASS_ID, null);

        PostResponseDTO assignment =
                responses.stream()
                        .filter(p -> p.getPostType().equals("ASSIGNMENT"))
                        .findFirst()
                        .orElseThrow();

        assertNull(assignment.getIsSubmitted());
    }

    @Test
    void TC_CLASS_047_getClassFeed_Announcement() {

        List<PostResponseDTO> responses =
                postService.getClassFeed(CLASS_ID, STUDENT_ID);

        PostResponseDTO announcement =
                responses.stream()
                        .filter(p -> p.getPostType().equals("ANNOUNCEMENT"))
                        .findFirst()
                        .orElseThrow();

        assertNull(announcement.getIsSubmitted());
    }

    // ======================================================
    // UPDATE POST
    // ======================================================

    @Test
    void TC_CLASS_048_updatePost_Success() {

        CreatePostRequest request = new CreatePostRequest();
        request.setTitle("Updated");
        request.setContent("Updated content");

        PostResponseDTO response =
                postService.updatePost(
                        ANNOUNCEMENT_POST_ID,
                        TEACHER_ID,
                        request
                );

        assertEquals("Updated", response.getTitle());
    }

    @Test
    void TC_CLASS_049_updatePost_Fail_postNotFound() {

        CreatePostRequest request = new CreatePostRequest();

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> postService.updatePost(999, TEACHER_ID, request));

        assertTrue(ex.getMessage().contains("Post not found"));
    }

    @Test
    void TC_CLASS_050_updatePost_Fail_userNotAuthor() {

        CreatePostRequest request = new CreatePostRequest();

        assertThrows(RuntimeException.class,
                () -> postService.updatePost(
                        ANNOUNCEMENT_POST_ID,
                        STUDENT_ID,
                        request
                ));
    }

    @Test
    void TC_CLASS_051_updatePost_Success_assignment() {

        CreatePostRequest request = new CreatePostRequest();
        request.setDueDate(now.plusDays(20));
        request.setTotalPoints(50.0);

        PostResponseDTO response =
                postService.updatePost(
                        ASSIGNMENT_POST_ID,
                        TEACHER_ID,
                        request
                );

        assertEquals(50.0, response.getTotalPoints());
    }

    @Test
    void TC_CLASS_052_updatePost_Success_announcement() {

        CreatePostRequest request = new CreatePostRequest();
        request.setTitle("Updated announcement");

        PostResponseDTO response =
                postService.updatePost(
                        ANNOUNCEMENT_POST_ID,
                        TEACHER_ID,
                        request
                );

        assertNull(response.getDueDate());
    }

    @Test
    void TC_CLASS_053_updatePost_Success_updatedAtChanged() {

        CreatePostRequest request = new CreatePostRequest();
        request.setTitle("Updated");

        PostResponseDTO response =
                postService.updatePost(
                        ANNOUNCEMENT_POST_ID,
                        TEACHER_ID,
                        request
                );

        assertNotNull(response.getUpdatedAt());
    }

    // ======================================================
    // DELETE POST
    // ======================================================

    @Test
    void TC_CLASS_054_deletePost_Success() {

        postService.deletePost(ANNOUNCEMENT_POST_ID, TEACHER_ID);

        assertTrue(
                postRepository.findById(ANNOUNCEMENT_POST_ID).isEmpty()
        );
    }

    @Test
    void TC_CLASS_055_deletePost_Fail_postNotFound() {

        assertThrows(RuntimeException.class,
                () -> postService.deletePost(999, TEACHER_ID));
    }

    @Test
    void TC_CLASS_056_deletePost_Fail_userNotAuthor() {

        assertThrows(RuntimeException.class,
                () -> postService.deletePost(
                        ANNOUNCEMENT_POST_ID,
                        STUDENT_ID
                ));
    }
}
