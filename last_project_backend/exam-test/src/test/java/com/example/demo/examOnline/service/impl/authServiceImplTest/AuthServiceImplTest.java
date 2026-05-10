package com.example.demo.examOnline.service.impl.authServiceImplTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.examOnline.domain.User;
import com.example.demo.examOnline.domain.enums.RoleName;
import com.example.demo.examOnline.dto.request.AuthRequest;
import com.example.demo.examOnline.dto.response.AuthResponse;
import com.example.demo.examOnline.repository.UserRepository;
import com.example.demo.examOnline.service.NotificationService;
import com.example.demo.examOnline.service.impl.AuthServiceImpl;
import com.example.demo.examOnline.service.impl.JwtService;

/**
 * Bộ Unit Test rà soát logic của AuthServiceImpl.
 * Chạy DataJpaTest để xác minh DB với Rollback, các dịch vụ khác được Mock.
 */
@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/online_exam_platform?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true",
        "spring.datasource.username=root",
        "spring.datasource.password=dnp220598",
        "spring.jpa.hibernate.ddl-auto=update"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional
class AuthServiceImplTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthenticationManager authenticationManager;
    private NotificationService notificationService;

    private AuthServiceImpl authService;

    private User testUser;
    private final String VALID_EMAIL = "test@example.com";
    private final String VALID_PASSWORD = "password123";
    private final String HASHED_PASSWORD = "hashedPassword";
    private final String VALID_TOKEN = "jwt.token.here";

    @BeforeEach
    void setUp() {
        passwordEncoder = mock(PasswordEncoder.class);
        jwtService = mock(JwtService.class);
        authenticationManager = mock(AuthenticationManager.class);
        notificationService = mock(NotificationService.class);

        authService = new AuthServiceImpl(
                userRepository,
                passwordEncoder,
                jwtService,
                authenticationManager,
                notificationService
        );

        // Seed data cho DB thực
        testUser = User.builder()
                .email(VALID_EMAIL)
                .passwordHash(HASHED_PASSWORD)
                .fullName("Test User")
                .roleName(RoleName.STUDENT)
                .isActive(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        userRepository.save(testUser);

        // Mặc định mock
        when(passwordEncoder.matches(VALID_PASSWORD, HASHED_PASSWORD)).thenReturn(true);
        when(passwordEncoder.encode(VALID_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(jwtService.generateToken(any(User.class))).thenReturn(VALID_TOKEN);
    }

    /**
     * Tên Test: Đăng nhập thành công
     * Mục tiêu: Kiểm tra flow authenticate hợp lệ (TC_CLASS_033, TC_CLASS_038, TC_CLASS_039)
     */
    @Test
    void TC_CLASS_033_authenticate_Success_shouldReturnJwtToken() {
        AuthRequest request = new AuthRequest();
        request.setEmail(VALID_EMAIL);
        request.setPassword(VALID_PASSWORD);

        AuthResponse response = authService.authenticate(request);

        assertNotNull(response);
        assertEquals(VALID_TOKEN, response.getAccessToken());
        assertEquals(RoleName.STUDENT, response.getRoleName());
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(notificationService).checkAndNotifyAssignmentDeadlines(testUser.getUserId());
    }

    /**
     * Tên Test: Đăng nhập khi User không tồn tại
     * Mục tiêu: Kiểm tra validate email không có trong DB (TC_CLASS_034)
     */
    @Test
    void TC_CLASS_034_authenticate_Fail_userNotFound_shouldThrowException() {
        AuthRequest request = new AuthRequest();
        request.setEmail("notfound@example.com");
        request.setPassword(VALID_PASSWORD);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> authService.authenticate(request));
        assertEquals("User not found", exception.getMessage());
    }

    /**
     * Tên Test: Đăng nhập sai password
     * Mục tiêu: Kiểm tra validate password, PasswordEncoder trả về false (TC_CLASS_035, TC_CLASS_040)
     */
    @Test
    void TC_CLASS_035_authenticate_Fail_wrongPassword_shouldThrowException() {
        AuthRequest request = new AuthRequest();
        request.setEmail(VALID_EMAIL);
        request.setPassword("wrongPassword");

        when(passwordEncoder.matches("wrongPassword", HASHED_PASSWORD)).thenReturn(false);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> authService.authenticate(request));
        assertEquals("Password does not match!", exception.getMessage());
    }

    /**
     * Tên Test: Lỗi từ AuthenticationManager
     * Mục tiêu: Kiểm tra ném ngoại lệ khi authenticate throw (TC_CLASS_036)
     */
    @Test
    void TC_CLASS_036_authenticate_Fail_authManagerThrowsException() {
        AuthRequest request = new AuthRequest();
        request.setEmail(VALID_EMAIL);
        request.setPassword(VALID_PASSWORD);

        when(authenticationManager.authenticate(any())).thenThrow(new RuntimeException("Auth Failed"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> authService.authenticate(request));
        assertEquals("Auth Failed", exception.getMessage());
    }

    /**
     * Tên Test: Đăng nhập thành công dù gửi thông báo lỗi
     * Mục tiêu: Exception trong luồng notify deadline không chặn login (TC_CLASS_037)
     */
    @Test
    void TC_CLASS_037_authenticate_Success_notificationThrowsException_shouldNotFail() {
        AuthRequest request = new AuthRequest();
        request.setEmail(VALID_EMAIL);
        request.setPassword(VALID_PASSWORD);

        doThrow(new RuntimeException("Notify Failed"))
                .when(notificationService).checkAndNotifyAssignmentDeadlines(anyInt());

        AuthResponse response = authService.authenticate(request);

        assertNotNull(response);
        assertEquals(VALID_TOKEN, response.getAccessToken()); // Vẫn trả về token thành công
    }

    /**
     * Tên Test: Đăng ký User thành công
     * Mục tiêu: Kiểm tra flow đăng ký, mã hóa mật khẩu, tạo userCode, JWT, lưu DB, Check DB (TC_CLASS_041 đến TC_CLASS_047)
     */
    @Test
    void TC_CLASS_041_register_Success_shouldSaveUserAndReturnToken() {
        AuthRequest request = new AuthRequest();
        request.setEmail("newuser@example.com");
        request.setPassword(VALID_PASSWORD);
        request.setFullName("New User");
        request.setRole(RoleName.STUDENT);

        AuthResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals(VALID_TOKEN, response.getAccessToken());

        // CheckDB (TC_CLASS_046, TC_CLASS_044, TC_CLASS_043, TC_CLASS_047)
        User savedUser = userRepository.findByEmail("newuser@example.com").orElse(null);
        assertNotNull(savedUser, "User phải được lưu vào Database");
        assertTrue(savedUser.getIsActive(), "User mới tạo phải có isActive = true"); // TC_CLASS_044
        assertTrue(savedUser.getUserCode().startsWith("USER"), "User code phải bắt đầu bằng USER"); // TC_CLASS_043
        assertEquals(HASHED_PASSWORD, savedUser.getPasswordHash(), "Password phải được mã hóa"); // TC_CLASS_042
        assertNotNull(savedUser.getCreatedAt(), "createdAt không được null"); // TC_CLASS_047
        assertNotNull(savedUser.getUpdatedAt(), "updatedAt không được null"); // TC_CLASS_047
    }
}
