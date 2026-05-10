package com.example.demo.examOnline.service.impl.authServiceImplTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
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
                notificationService);

        userRepository.deleteAll();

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

        when(passwordEncoder.matches(VALID_PASSWORD, HASHED_PASSWORD))
                .thenReturn(true);

        when(passwordEncoder.encode(any()))
                .thenReturn(HASHED_PASSWORD);

        when(jwtService.generateToken(any(User.class)))
                .thenReturn(VALID_TOKEN);
    }

    /**
     * TC_AUTH_001
     * Đăng nhập thành công
     */
    @Test
    void TC_AUTH_001_authenticate_success() {

        AuthRequest request = new AuthRequest();
        request.setEmail(VALID_EMAIL);
        request.setPassword(VALID_PASSWORD);

        AuthResponse response = authService.authenticate(request);

        assertNotNull(response);
        assertEquals(VALID_TOKEN, response.getAccessToken());
        assertEquals(RoleName.STUDENT, response.getRoleName());

        verify(authenticationManager)
                .authenticate(any(UsernamePasswordAuthenticationToken.class));

        verify(notificationService)
                .checkAndNotifyAssignmentDeadlines(anyInt());
    }

    /**
     * TC_AUTH_002
     * User không tồn tại
     */
    @Test
    void TC_AUTH_002_authenticate_userNotFound() {

        AuthRequest request = new AuthRequest();
        request.setEmail("notfound@gmail.com");
        request.setPassword(VALID_PASSWORD);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> authService.authenticate(request));

        assertEquals("User not found", exception.getMessage());
    }

    /**
     * TC_AUTH_003
     * Password sai
     */
    @Test
    void TC_AUTH_003_authenticate_wrongPassword() {

        AuthRequest request = new AuthRequest();
        request.setEmail(VALID_EMAIL);
        request.setPassword("wrong-password");

        when(passwordEncoder.matches("wrong-password", HASHED_PASSWORD))
                .thenReturn(false);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> authService.authenticate(request));

        assertEquals("Password does not match!", exception.getMessage());
    }

    /**
     * TC_AUTH_004
     * Password null
     */
    @Test
    void TC_AUTH_004_authenticate_passwordNull() {

        AuthRequest request = new AuthRequest();
        request.setEmail(VALID_EMAIL);
        request.setPassword(null);

        when(passwordEncoder.matches(null, HASHED_PASSWORD))
                .thenReturn(false);

        assertThrows(Exception.class,
                () -> authService.authenticate(request));
    }

    /**
     * TC_AUTH_005
     * Email null
     */
    @Test
    void TC_AUTH_005_authenticate_emailNull() {

        AuthRequest request = new AuthRequest();
        request.setEmail(null);
        request.setPassword(VALID_PASSWORD);

        assertThrows(Exception.class,
                () -> authService.authenticate(request));
    }

    /**
     * TC_AUTH_006
     * User inactive
     */
    @Test
    void TC_AUTH_006_authenticate_userInactive() {

        testUser.setIsActive(false);
        userRepository.save(testUser);

        AuthRequest request = new AuthRequest();
        request.setEmail(VALID_EMAIL);
        request.setPassword(VALID_PASSWORD);

        AuthResponse response = authService.authenticate(request);

        assertNotNull(response);
    }

    /**
     * TC_AUTH_007
     * Register thành công
     */
    @Test
    void TC_AUTH_007_register_success() {

        AuthRequest request = new AuthRequest();
        request.setEmail("newuser@gmail.com");
        request.setPassword(VALID_PASSWORD);
        request.setFullName("New User");
        request.setRole(RoleName.STUDENT);

        AuthResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals(VALID_TOKEN, response.getAccessToken());

        User savedUser = userRepository.findByEmail("newuser@gmail.com")
                .orElse(null);

        assertNotNull(savedUser);
        assertTrue(savedUser.getUserCode().startsWith("USER"));
        assertTrue(savedUser.getIsActive());
        assertNotNull(savedUser.getCreatedAt());
        assertNotNull(savedUser.getUpdatedAt());
    }

    /**
     * TC_AUTH_008
     * Email bị trùng
     */
    @Test
    void TC_AUTH_008_register_duplicateEmail() {

        AuthRequest request = new AuthRequest();
        request.setEmail(VALID_EMAIL);
        request.setPassword(VALID_PASSWORD);
        request.setFullName("Duplicate User");
        request.setRole(RoleName.STUDENT);

        assertThrows(Exception.class,
                () -> authService.register(request));
    }

    /**
     * TC_AUTH_009
     * Password null
     */
    @Test
    void TC_AUTH_009_register_passwordNull() {

        AuthRequest request = new AuthRequest();
        request.setEmail("nullpass@gmail.com");
        request.setPassword(null);
        request.setRole(RoleName.STUDENT);

        when(passwordEncoder.encode(null))
                .thenThrow(new RuntimeException("Password null"));

        assertThrows(Exception.class,
                () -> authService.register(request));
    }

    /**
     * TC_AUTH_010
     * Email null
     */
    @Test
    void TC_AUTH_010_register_emailNull() {

        AuthRequest request = new AuthRequest();
        request.setEmail(null);
        request.setPassword(VALID_PASSWORD);
        request.setRole(RoleName.STUDENT);

        assertThrows(Exception.class,
                () -> authService.register(request));
    }

    /**
     * TC_AUTH_011
     * Role null
     */
    @Test
    void TC_AUTH_011_register_roleNull() {

        AuthRequest request = new AuthRequest();
        request.setEmail("role@gmail.com");
        request.setPassword(VALID_PASSWORD);
        request.setRole(null);

        assertThrows(Exception.class,
                () -> authService.register(request));
    }

    /**
     * TC_AUTH_012
     * AvatarUrl null
     */
    @Test
    void TC_AUTH_012_register_avatarNull() {

        AuthRequest request = new AuthRequest();
        request.setEmail("avatar@gmail.com");
        request.setPassword(VALID_PASSWORD);
        request.setFullName("Avatar Null User");
        request.setAvatarUrl(null);
        request.setRole(RoleName.STUDENT);

        AuthResponse response = authService.register(request);

        assertNotNull(response);

        User savedUser = userRepository.findByEmail("avatar@gmail.com")
                .orElse(null);

        assertNotNull(savedUser);
        assertNull(savedUser.getAvatarUrl());
    }

    /**
     * TC_AUTH_013
     * PhoneNumber null
     */
    @Test
    void TC_AUTH_013_register_phoneNumberNull() {

        AuthRequest request = new AuthRequest();
        request.setEmail("phone@gmail.com");
        request.setPassword(VALID_PASSWORD);
        request.setFullName("Phone Null User");
        request.setPhoneNumber(null);
        request.setRole(RoleName.STUDENT);

        AuthResponse response = authService.register(request);

        assertNotNull(response);

        User savedUser = userRepository.findByEmail("phone@gmail.com")
                .orElse(null);

        assertNotNull(savedUser);
        assertNull(savedUser.getPhoneNumber());
    }
}
