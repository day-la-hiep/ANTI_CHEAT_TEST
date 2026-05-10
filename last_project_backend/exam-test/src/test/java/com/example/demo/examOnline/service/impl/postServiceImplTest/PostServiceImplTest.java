package com.example.demo.examOnline.service.impl.postServiceImplTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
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

import com.example.demo.examOnline.domain.Post;
import com.example.demo.examOnline.domain.enums.PostType;
import com.example.demo.examOnline.dto.request.CreatePostRequest;
import com.example.demo.examOnline.dto.response.PostResponseDTO;
import com.example.demo.examOnline.repository.AssignmentSubmissionRepository;
import com.example.demo.examOnline.repository.ClassRepository;
import com.example.demo.examOnline.repository.PostRepository;
import com.example.demo.examOnline.repository.UserRepository;
import com.example.demo.examOnline.service.CloudinaryService;
import com.example.demo.examOnline.service.NotificationService;
import com.example.demo.examOnline.service.impl.PostServiceImpl;
import com.example.demo.examOnline.service.impl.postServiceImplTest.PostServiceTestHelper.AssignmentSubmissionSeed;
import com.example.demo.examOnline.service.impl.postServiceImplTest.PostServiceTestHelper.ClassSeed;
import com.example.demo.examOnline.service.impl.postServiceImplTest.PostServiceTestHelper.PostSeed;
import com.example.demo.examOnline.service.impl.postServiceImplTest.PostServiceTestHelper.UserSeed;

/**
 * Bộ Unit Test rà soát logic của PostServiceImpl.
 * Chạy DataJpaTest để xác minh DB với Rollback, Cloudinary & NotificationService được Mock.
 */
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
    private final int POST_ANNOUNCEMENT_ID = 3020;
    private final int POST_ASSIGNMENT_ID = 3021;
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

        // Seed data
        helper.seedUser(new UserSeed(
                TEACHER_ID, "teacher3001@test.com", "hash", "Teacher Test", "0900003001", null,
                "T-3001", "TEACHER", true, Timestamp.valueOf(now), Timestamp.valueOf(now)
        ));

        helper.seedUser(new UserSeed(
                STUDENT_ID, "student3002@test.com", "hash", "Student Test", "0910003002", null,
                "S-3002", "STUDENT", true, Timestamp.valueOf(now), Timestamp.valueOf(now)
        ));

        helper.seedClass(new ClassSeed(
                CLASS_ID, "Class Post", "CLS_POST", "Mô tả",
                TEACHER_ID, true, Timestamp.valueOf(now), Timestamp.valueOf(now)
        ));

        helper.seedPost(new PostSeed(
                POST_ANNOUNCEMENT_ID, CLASS_ID, TEACHER_ID, "Thông báo nghỉ học", "Content...",
                "ANNOUNCEMENT", null, null, null, Timestamp.valueOf(now), Timestamp.valueOf(now)
        ));

        helper.seedPost(new PostSeed(
                POST_ASSIGNMENT_ID, CLASS_ID, TEACHER_ID, "Bài tập số 1", "Content assignment...",
                "ASSIGNMENT", Timestamp.valueOf(now.plusDays(7)), 100.0, null, Timestamp.valueOf(now), Timestamp.valueOf(now)
        ));
    }

    // ==========================================
    // 1. createPost (TC 48 - 62)
    // ==========================================
    @Test
    void TC_CLASS_048_createPost_Success_Announcement_shouldReturnResponse() {
        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("Thông báo thi");
        request.setContent("Thi giữa kì");
        request.setPostType("ANNOUNCEMENT");

        PostResponseDTO response = postService.createPost(request, null);

        assertNotNull(response);
        assertEquals("Thông báo thi", response.getTitle());
        assertEquals("ANNOUNCEMENT", response.getPostType());
        verify(notificationService).notifyStudentsInClass(eq(CLASS_ID), anyString(), anyString(), any(), eq(TEACHER_ID));
    }

    @Test
    void TC_CLASS_049_createPost_Success_Assignment_shouldSaveWithDueDate() {
        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("Bài tập lớn");
        request.setContent("Làm BTL");
        request.setPostType("ASSIGNMENT");
        request.setDueDate(now.plusDays(10));
        request.setTotalPoints(10.0);

        PostResponseDTO response = postService.createPost(request, null);

        assertNotNull(response);
        assertEquals("ASSIGNMENT", response.getPostType());
        assertNotNull(response.getDueDate());
    }

    @Test
    void TC_CLASS_050_createPost_Fail_classNotFound_shouldThrowException() {
        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(999);
        
        RuntimeException ex = assertThrows(RuntimeException.class, () -> postService.createPost(request, null));
        assertTrue(ex.getMessage().contains("Class not found"));
    }

    @Test
    void TC_CLASS_051_createPost_Fail_teacherNotFound_shouldThrowException() {
        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(999);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> postService.createPost(request, null));
        assertTrue(ex.getMessage().contains("Teacher not found"));
    }

    @Test
    void TC_CLASS_052_createPost_Fail_assignmentMissingDueDate_shouldThrowException() {
        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setPostType("ASSIGNMENT");
        request.setDueDate(null);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> postService.createPost(request, null));
        assertEquals("Due date is required for assignment", ex.getMessage());
    }

    @Test
    void TC_CLASS_053_createPost_Success_withAttachment_shouldUploadFile() throws Exception {
        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("Test File");
        request.setContent("Test");
        request.setPostType("ANNOUNCEMENT");

        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getOriginalFilename()).thenReturn("test.pdf");
        when(file.getSize()).thenReturn(1024L);
        when(cloudinaryService.uploadAssignmentFile(eq(file), anyString())).thenReturn("http://url.com/test.pdf");

        PostResponseDTO response = postService.createPost(request, file);

        assertEquals("http://url.com/test.pdf", response.getAttachmentUrl());
    }

    @Test
    void TC_CLASS_054_createPost_Success_nullAttachment_shouldNotUpload() {
        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("Thong bao khong file");
        request.setContent("No attachment");
        request.setPostType("ANNOUNCEMENT");

        PostResponseDTO response = postService.createPost(request, null);

        assertNull(response.getAttachmentUrl());
        verifyNoInteractions(cloudinaryService);
    }

    @Test
    void TC_CLASS_056_createPost_Fail_uploadThrowsIOException_shouldThrowException() throws Exception {
        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setPostType("ANNOUNCEMENT");

        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(cloudinaryService.uploadAssignmentFile(eq(file), anyString())).thenThrow(new IOException("Upload failed"));

        RuntimeException ex = assertThrows(RuntimeException.class, () -> postService.createPost(request, file));
        assertTrue(ex.getMessage().contains("Failed to upload attachment file"));
    }

    @Test
    void TC_CLASS_060_createPost_Success_notifyThrowsException_shouldNotFail() {
        CreatePostRequest request = new CreatePostRequest();
        request.setClassId(CLASS_ID);
        request.setTeacherId(TEACHER_ID);
        request.setTitle("Test");
        request.setPostType("ANNOUNCEMENT");

        doThrow(new RuntimeException("Notify failed"))
            .when(notificationService).notifyStudentsInClass(anyInt(), anyString(), anyString(), any(), anyInt());

        PostResponseDTO response = postService.createPost(request, null);
        assertNotNull(response); // Post is still created even if notify fails
    }

    // ==========================================
    // 2. getClassFeed & mapToDTO (TC 63 - 67, TC 77 - 80)
    // ==========================================
    @Test
    void TC_CLASS_063_getClassFeed_Success_shouldReturnList() {
        List<PostResponseDTO> feed = postService.getClassFeed(CLASS_ID, null);
        assertFalse(feed.isEmpty());
        assertEquals(2, feed.size()); // Có 2 post đã seed
    }

    @Test
    void TC_CLASS_064_getClassFeed_Success_AssignmentSubmitted_shouldReturnIsSubmittedTrue() {
        // Seed submission
        helper.seedAssignmentSubmission(new AssignmentSubmissionSeed(
                5001, POST_ASSIGNMENT_ID, STUDENT_ID, "LINK", "http://link.com", null, null,
                Timestamp.valueOf(now), Timestamp.valueOf(now), null
        ));

        List<PostResponseDTO> feed = postService.getClassFeed(CLASS_ID, STUDENT_ID);
        
        PostResponseDTO assignment = feed.stream().filter(p -> p.getPostType().equals("ASSIGNMENT")).findFirst().get();
        assertTrue(assignment.getIsSubmitted()); // Đã nộp
    }

    @Test
    void TC_CLASS_065_getClassFeed_Success_AssignmentNotSubmitted_shouldReturnIsSubmittedFalse() {
        List<PostResponseDTO> feed = postService.getClassFeed(CLASS_ID, STUDENT_ID); // STUDENT chưa submit
        PostResponseDTO assignment = feed.stream().filter(p -> p.getPostType().equals("ASSIGNMENT")).findFirst().get();
        assertFalse(assignment.getIsSubmitted());
    }

    @Test
    void TC_CLASS_067_getClassFeed_Success_Announcement_shouldNotCheckSubmission() {
        List<PostResponseDTO> feed = postService.getClassFeed(CLASS_ID, STUDENT_ID); 
        PostResponseDTO announcement = feed.stream().filter(p -> p.getPostType().equals("ANNOUNCEMENT")).findFirst().get();
        assertNull(announcement.getIsSubmitted()); // Announcement không quan tâm submission
    }

    // ==========================================
    // 3. updatePost (TC 68 - 73)
    // ==========================================
    @Test
    void TC_CLASS_068_updatePost_Success_shouldUpdateAndSave() {
        CreatePostRequest request = new CreatePostRequest();
        request.setTitle("Thông báo đổi mới");
        request.setContent("Content changed");

        PostResponseDTO response = postService.updatePost(POST_ANNOUNCEMENT_ID, TEACHER_ID, request);

        assertEquals("Thông báo đổi mới", response.getTitle());
        assertEquals("Content changed", response.getContent());
    }

    @Test
    void TC_CLASS_069_updatePost_Fail_postNotFound_shouldThrowException() {
        CreatePostRequest request = new CreatePostRequest();
        
        RuntimeException ex = assertThrows(RuntimeException.class, () -> postService.updatePost(999, TEACHER_ID, request));
        assertTrue(ex.getMessage().contains("Post not found"));
    }

    @Test
    void TC_CLASS_070_updatePost_Fail_userNotAuthor_shouldThrowException() {
        CreatePostRequest request = new CreatePostRequest();
        
        RuntimeException ex = assertThrows(RuntimeException.class, () -> postService.updatePost(POST_ANNOUNCEMENT_ID, STUDENT_ID, request));
        assertEquals("Only the author can update this post", ex.getMessage());
    }

    @Test
    void TC_CLASS_071_updatePost_Success_Assignment_shouldUpdateDueDate() {
        CreatePostRequest request = new CreatePostRequest();
        request.setTitle("Title");
        request.setDueDate(now.plusDays(20));
        request.setTotalPoints(50.0);

        PostResponseDTO response = postService.updatePost(POST_ASSIGNMENT_ID, TEACHER_ID, request);

        assertEquals(now.plusDays(20).toLocalDate(), response.getDueDate().toLocalDate());
        assertEquals(50.0, response.getTotalPoints());
    }

    // ==========================================
    // 4. deletePost (TC 74 - 76)
    // ==========================================
    @Test
    void TC_CLASS_074_deletePost_Success_shouldDeleteFromDB() {
        postService.deletePost(POST_ANNOUNCEMENT_ID, TEACHER_ID);
        assertTrue(postRepository.findById(POST_ANNOUNCEMENT_ID).isEmpty());
    }

    @Test
    void TC_CLASS_075_deletePost_Fail_postNotFound_shouldThrowException() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> postService.deletePost(999, TEACHER_ID));
        assertTrue(ex.getMessage().contains("Post not found"));
    }

    @Test
    void TC_CLASS_076_deletePost_Fail_userNotAuthor_shouldThrowException() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> postService.deletePost(POST_ANNOUNCEMENT_ID, STUDENT_ID));
        assertEquals("Only the author can delete this post", ex.getMessage());
    }
}
