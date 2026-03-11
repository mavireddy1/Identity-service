package com.identity.identityservice.service;

import com.identity.identityservice.client.IdentityProviderClient;
import com.identity.identityservice.client.NotificationClient;
import com.identity.identityservice.client.SmsClient;
import com.identity.identityservice.dto.ForgotPasswordRequest;
import com.identity.identityservice.dto.LoginRequest;
import com.identity.identityservice.dto.LoginResponse;
import com.identity.identityservice.dto.OtpRequest;
import com.identity.identityservice.dto.OtpVerifyRequest;
import com.identity.identityservice.dto.PasswordResetRequest;
import com.identity.identityservice.dto.RegisterRequest;
import com.identity.identityservice.exception.InvalidCredentialsException;
import com.identity.identityservice.exception.InvalidOtpException;
import com.identity.identityservice.exception.InvalidTokenException;
import com.identity.identityservice.exception.UserAlreadyExistsException;
import com.identity.identityservice.exception.UserNotFoundException;
import com.identity.identityservice.model.User;
import com.identity.identityservice.repository.OtpRepository;
import com.identity.identityservice.repository.UserRepository;
import com.identity.identityservice.util.JwtUtil;
import com.identity.identityservice.util.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdentityServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private OtpRepository otpRepository;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private PasswordUtil passwordUtil;

    @Mock
    private IdentityProviderClient identityProviderClient;

    @Mock
    private NotificationClient notificationClient;

    @Mock
    private SmsClient smsClient;

    @InjectMocks
    private IdentityServiceImpl identityService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(identityService, "appBaseUrl", "http://localhost:8080");

        sampleUser = new User(
                "user-123", "testuser", "test@example.com",
                "+12025550100", "salt:hash", "USER"
        );
    }

    // -------------------------------------------------------------------------
    // Login tests
    // -------------------------------------------------------------------------

    @Test
    void login_success() {
        when(userRepository.findByUsernameOrEmail("testuser")).thenReturn(Optional.of(sampleUser));
        when(passwordUtil.verifyPassword("secret", "salt:hash")).thenReturn(true);
        when(jwtUtil.generateToken(anyString(), anyString(), anyString(), anyString()))
                .thenReturn("jwt-token");
        when(jwtUtil.getExpirationMs()).thenReturn(3600000L);

        LoginResponse response = identityService.login(new LoginRequest("testuser", "secret"));

        assertNotNull(response);
        assertEquals("jwt-token", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals("testuser", response.getUsername());
    }

    @Test
    void login_userNotFound_throwsInvalidCredentials() {
        when(userRepository.findByUsernameOrEmail(anyString())).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> identityService.login(new LoginRequest("unknown", "pass")));
    }

    @Test
    void login_wrongPassword_throwsInvalidCredentials() {
        when(userRepository.findByUsernameOrEmail("testuser")).thenReturn(Optional.of(sampleUser));
        when(passwordUtil.verifyPassword("wrong", "salt:hash")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class,
                () -> identityService.login(new LoginRequest("testuser", "wrong")));
    }

    @Test
    void login_inactiveUser_throwsInvalidCredentials() {
        sampleUser.setActive(false);
        when(userRepository.findByUsernameOrEmail("testuser")).thenReturn(Optional.of(sampleUser));

        assertThrows(InvalidCredentialsException.class,
                () -> identityService.login(new LoginRequest("testuser", "secret")));
    }

    // -------------------------------------------------------------------------
    // Register tests
    // -------------------------------------------------------------------------

    @Test
    void register_success() {
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(userRepository.existsByPhone("+12025550199")).thenReturn(false);
        when(passwordUtil.hashPassword("password123")).thenReturn("salt:hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        doNothing().when(identityProviderClient).syncUserRegistration(anyString(), anyString(), anyString());

        RegisterRequest request = new RegisterRequest(
                "newuser", "new@example.com", "+12025550199", "password123", "USER");
        String userId = identityService.register(request);

        assertNotNull(userId);
        verify(userRepository, times(1)).save(any(User.class));
        verify(identityProviderClient, times(1)).syncUserRegistration(anyString(), anyString(), anyString());
    }

    @Test
    void register_duplicateUsername_throwsUserAlreadyExists() {
        when(userRepository.existsByUsername("testuser")).thenReturn(true);

        assertThrows(UserAlreadyExistsException.class,
                () -> identityService.register(
                        new RegisterRequest("testuser", "other@example.com",
                                "+12025550199", "password123", "USER")));
    }

    @Test
    void register_duplicateEmail_throwsUserAlreadyExists() {
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);

        assertThrows(UserAlreadyExistsException.class,
                () -> identityService.register(
                        new RegisterRequest("newuser", "test@example.com",
                                "+12025550199", "password123", "USER")));
    }

    // -------------------------------------------------------------------------
    // Forgot password tests
    // -------------------------------------------------------------------------

    @Test
    void forgotPassword_success() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordUtil.generateSecureToken()).thenReturn("reset-token-abc");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        doNothing().when(notificationClient).sendPasswordResetEmail(anyString(), anyString(), anyString());

        identityService.forgotPassword(new ForgotPasswordRequest("test@example.com"));

        verify(notificationClient, times(1)).sendPasswordResetEmail(anyString(), anyString(), anyString());
        assertNotNull(sampleUser.getPasswordResetToken());
    }

    @Test
    void forgotPassword_userNotFound_throwsUserNotFound() {
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> identityService.forgotPassword(
                        new ForgotPasswordRequest("nobody@example.com")));
    }

    // -------------------------------------------------------------------------
    // Reset password tests
    // -------------------------------------------------------------------------

    @Test
    void resetPassword_success() {
        sampleUser.setPasswordResetToken("valid-token");
        sampleUser.setPasswordResetTokenExpiry(LocalDateTime.now().plusMinutes(10));

        when(userRepository.findByPasswordResetToken("valid-token")).thenReturn(Optional.of(sampleUser));
        when(passwordUtil.hashPassword("NewPass1!")).thenReturn("salt:newhash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        doNothing().when(identityProviderClient).revokeUserSessions(anyString());

        identityService.resetPassword(
                new PasswordResetRequest("valid-token", "NewPass1!", "NewPass1!"));

        verify(identityProviderClient, times(1)).revokeUserSessions(sampleUser.getId());
    }

    @Test
    void resetPassword_passwordMismatch_throwsInvalidCredentials() {
        assertThrows(InvalidCredentialsException.class,
                () -> identityService.resetPassword(
                        new PasswordResetRequest("token", "Pass1!", "Different!")));
    }

    @Test
    void resetPassword_expiredToken_throwsInvalidToken() {
        sampleUser.setPasswordResetToken("expired-token");
        sampleUser.setPasswordResetTokenExpiry(LocalDateTime.now().minusMinutes(1));

        when(userRepository.findByPasswordResetToken("expired-token"))
                .thenReturn(Optional.of(sampleUser));

        assertThrows(InvalidTokenException.class,
                () -> identityService.resetPassword(
                        new PasswordResetRequest("expired-token", "NewPass1!", "NewPass1!")));
    }

    // -------------------------------------------------------------------------
    // OTP tests
    // -------------------------------------------------------------------------

    @Test
    void sendEmailOtp_success() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordUtil.generateOtp()).thenReturn("123456");
        doNothing().when(otpRepository).deleteAllByIdentifierAndType(anyString(), any());
        when(otpRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        doNothing().when(notificationClient).sendEmailOtp(anyString(), anyString(), anyString());

        identityService.sendEmailOtp(new OtpRequest("test@example.com"));

        verify(notificationClient, times(1)).sendEmailOtp(anyString(), anyString(), anyString());
    }

    @Test
    void sendEmailOtp_userNotFound_throwsUserNotFound() {
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> identityService.sendEmailOtp(new OtpRequest("nobody@example.com")));
    }

    @Test
    void sendSmsOtp_success() {
        when(userRepository.findByPhone("+12025550100")).thenReturn(Optional.of(sampleUser));
        when(passwordUtil.generateOtp()).thenReturn("654321");
        doNothing().when(otpRepository).deleteAllByIdentifierAndType(anyString(), any());
        when(otpRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        doNothing().when(smsClient).sendSmsOtp(anyString(), anyString());

        identityService.sendSmsOtp(new OtpRequest("+12025550100"));

        verify(smsClient, times(1)).sendSmsOtp(anyString(), anyString());
    }

    @Test
    void verifyOtp_invalidCode_throwsInvalidOtp() {
        com.identity.identityservice.model.OtpRecord otpRecord =
                new com.identity.identityservice.model.OtpRecord(
                        "otp-1", "test@example.com",
                        com.identity.identityservice.model.OtpRecord.OtpType.EMAIL,
                        "111111", 10);

        when(otpRepository.findLatestValidOtp("test@example.com",
                com.identity.identityservice.model.OtpRecord.OtpType.EMAIL))
                .thenReturn(Optional.of(otpRecord));

        assertThrows(InvalidOtpException.class,
                () -> identityService.verifyOtp(
                        new OtpVerifyRequest("test@example.com", "999999")));
    }

    @Test
    void verifyOtp_noOtpFound_throwsInvalidOtp() {
        when(otpRepository.findLatestValidOtp(anyString(), any())).thenReturn(Optional.empty());

        assertThrows(InvalidOtpException.class,
                () -> identityService.verifyOtp(
                        new OtpVerifyRequest("test@example.com", "123456")));
    }

    @Test
    void verifyOtp_validCode_returnsTrue() {
        com.identity.identityservice.model.OtpRecord otpRecord =
                new com.identity.identityservice.model.OtpRecord(
                        "otp-1", "test@example.com",
                        com.identity.identityservice.model.OtpRecord.OtpType.EMAIL,
                        "123456", 10);

        when(otpRepository.findLatestValidOtp("test@example.com",
                com.identity.identityservice.model.OtpRecord.OtpType.EMAIL))
                .thenReturn(Optional.of(otpRecord));
        when(otpRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        boolean result = identityService.verifyOtp(
                new OtpVerifyRequest("test@example.com", "123456"));

        assertTrue(result);
    }
}
