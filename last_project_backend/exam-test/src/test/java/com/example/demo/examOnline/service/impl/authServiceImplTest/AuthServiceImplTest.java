package com.example.demo.examOnline.service.impl.authServiceImplTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;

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
        "spring.datasource.password=123456",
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

    private final String VALID_EMAIL = "test@gmail.com";
    private final String VALID_PASSWORD = "123456";
    private final String HASHED_PASSWORD = "hashedPassword";
    private final String VALID_TOKEN = "jwt.token";

    private User testUser;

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
     */
    @Test
    void TC_AUTH_001_authenticate_success() {

        AuthRequest request = new AuthRequest();
        request.setEmail(VALID_EMAIL);
        request.setPassword(VALID_PASSWORD);

        AuthResponse response = authService.authenticate(request);

        assertNotNull(response);
        assertEquals(VALID_TOKEN, response.getAccessToken());

        verify(authenticationManager)
                .authenticate(any(UsernamePasswordAuthenticationToken.class));

        verify(notificationService)
                .checkAndNotifyAssignmentDeadlines(anyInt());
    }

    /**
     * TC_AUTH_002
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
     */
    @Test
    void TC_AUTH_003_authenticate_wrongPassword() {

        AuthRequest request = new AuthRequest();
        request.setEmail(VALID_EMAIL);
        request.setPassword("wrongpassword");

        when(passwordEncoder.matches("wrongpassword", HASHED_PASSWORD))
                .thenReturn(false);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> authService.authenticate(request));

        assertEquals("Password does not match!", exception.getMessage());
    }

    /**
     * TC_AUTH_004
     */
    @Test
    void TC_AUTH_004_authenticate_passwordNull() {

        AuthRequest request = new AuthRequest();
        request.setEmail(VALID_EMAIL);
        request.setPassword(null);

        when(passwordEncoder.matches(null, HASHED_PASSWORD))
                .thenThrow(new RuntimeException("Password null"));

        assertThrows(RuntimeException.class,
                () -> authService.authenticate(request));
    }

    /**
     * TC_AUTH_005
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
     */
    @Test
    void TC_AUTH_006_authenticate_userInactive() {

        testUser.setIsActive(false);
        userRepository.save(testUser);

        AuthRequest request = new AuthRequest();
        request.setEmail(VALID_EMAIL);
        request.setPassword(VALID_PASSWORD);

        when(authenticationManager.authenticate(any()))
                .thenThrow(new RuntimeException("User disabled"));

        assertThrows(RuntimeException.class,
                () -> authService.authenticate(request));
    }

    /**
     * TC_AUTH_007
     */
    @Test
    void TC_AUTH_007_register_success() {

        AuthRequest request = new AuthRequest();
        request.setEmail("newuser@gmail.com");
        request.setPassword("123456");
        request.setFullName("New User");
        request.setRole(RoleName.STUDENT);

        AuthResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals(VALID_TOKEN, response.getAccessToken());

        User savedUser = userRepository
                .findByEmail("newuser@gmail.com")
                .orElse(null);

        assertNotNull(savedUser);
        assertTrue(savedUser.getUserCode().startsWith("USER"));
        assertEquals(HASHED_PASSWORD, savedUser.getPasswordHash());
    }

    /**
     * TC_AUTH_008
     */
    @Test
    void TC_AUTH_008_register_duplicateEmail() {

        AuthRequest request = new AuthRequest();
        request.setEmail(VALID_EMAIL);
        request.setPassword("123456");
        request.setFullName("Duplicate");
        request.setRole(RoleName.STUDENT);

        assertThrows(Exception.class,
                () -> authService.register(request));
    }

    /**
     * TC_AUTH_009
     */
    @Test
    void TC_AUTH_009_register_passwordNull() {

        AuthRequest request = new AuthRequest();
        request.setEmail("nullpassword@gmail.com");
        request.setPassword(null);
        request.setFullName("User");
        request.setRole(RoleName.STUDENT);

        when(passwordEncoder.encode(null))
                .thenThrow(new RuntimeException("Password null"));

        assertThrows(RuntimeException.class,
                () -> authService.register(request));
    }

    /**
     * TC_AUTH_010
     */
    @Test
    void TC_AUTH_010_register_passwordFullSpace() {

        AuthRequest request = new AuthRequest();
        request.setEmail("spacepassword@gmail.com");
        request.setPassword(" ");
        request.setFullName("User");
        request.setRole(RoleName.STUDENT);

        when(passwordEncoder.encode(" "))
                .thenThrow(new RuntimeException("Invalid password"));

        assertThrows(RuntimeException.class,
                () -> authService.register(request));
    }

    /**
     * TC_AUTH_011
     */
    @Test
    void TC_AUTH_011_register_emailNull() {

        AuthRequest request = new AuthRequest();
        request.setEmail(null);
        request.setPassword("123456");
        request.setFullName("User");
        request.setRole(RoleName.STUDENT);

        assertThrows(Exception.class,
                () -> authService.register(request));
    }

    /**
     * TC_AUTH_012
     */
    @Test
    void TC_AUTH_012_register_emailFullSpace() {

        AuthRequest request = new AuthRequest();
        request.setEmail(" ");
        request.setPassword("123456");
        request.setFullName("User");
        request.setRole(RoleName.STUDENT);

        assertThrows(Exception.class,
                () -> authService.register(request));
    }

    /**
     * TC_AUTH_013
     */
    @Test
    void TC_AUTH_013_register_roleNull() {

        AuthRequest request = new AuthRequest();
        request.setEmail("role@gmail.com");
        request.setPassword("123456");
        request.setFullName("User");
        request.setRole(null);

        assertThrows(Exception.class,
                () -> authService.register(request));
    }

    /**
     * TC_AUTH_014
     */
    @Test
    void TC_AUTH_014_register_avatarUrlNull() {

        AuthRequest request = new AuthRequest();
        request.setEmail("avatarnull@gmail.com");
        request.setPassword("123456");
        request.setFullName("User");
        request.setAvatarUrl(null);
        request.setRole(RoleName.STUDENT);

        AuthResponse response = authService.register(request);

        assertNotNull(response);

        User savedUser = userRepository
                .findByEmail("avatarnull@gmail.com")
                .orElse(null);

        assertNotNull(savedUser);
        assertNull(savedUser.getAvatarUrl());
    }

    /**
     * TC_AUTH_015
     */
    @Test
    void TC_AUTH_015_register_avatarUrlFullSpace() {

        AuthRequest request = new AuthRequest();
        request.setEmail("avatarspace@gmail.com");
        request.setPassword("123456");
        request.setFullName("User");
        request.setAvatarUrl(" ");
        request.setRole(RoleName.STUDENT);

        assertThrows(Exception.class,
                () -> authService.register(request));
    }

    /**
     * TC_AUTH_016
     */
    @Test
    void TC_AUTH_016_register_phoneNumberFullSpace() {

        AuthRequest request = new AuthRequest();
        request.setEmail("phonespace@gmail.com");
        request.setPassword("123456");
        request.setFullName("User");
        request.setPhoneNumber(" ");
        request.setRole(RoleName.STUDENT);

        assertThrows(Exception.class,
                () -> authService.register(request));
    }

    /**
     * TC_AUTH_017
     */
    @Test
    void TC_AUTH_017_register_phoneNumberNull() {

        AuthRequest request = new AuthRequest();
        request.setEmail("phonenull@gmail.com");
        request.setPassword("123456");
        request.setFullName("User");
        request.setPhoneNumber(null);
        request.setRole(RoleName.STUDENT);

        AuthResponse response = authService.register(request);

        assertNotNull(response);

        User savedUser = userRepository
                .findByEmail("phonenull@gmail.com")
                .orElse(null);

        assertNotNull(savedUser);
        assertNull(savedUser.getPhoneNumber());
    }
}
