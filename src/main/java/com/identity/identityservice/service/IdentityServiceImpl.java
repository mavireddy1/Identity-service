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
import com.identity.identityservice.model.OtpRecord;
import com.identity.identityservice.model.OtpRecord.OtpType;
import com.identity.identityservice.model.User;
import com.identity.identityservice.repository.OtpRepository;
import com.identity.identityservice.repository.UserRepository;
import com.identity.identityservice.util.JwtUtil;
import com.identity.identityservice.util.PasswordUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Implementation of {@link IdentityService} handling all identity operations.
 */
@Service
public class IdentityServiceImpl implements IdentityService {

    private static final Logger logger = LoggerFactory.getLogger(IdentityServiceImpl.class);

    private static final int OTP_VALIDITY_MINUTES = 10;
    private static final int RESET_TOKEN_VALIDITY_MINUTES = 30;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OtpRepository otpRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private PasswordUtil passwordUtil;

    @Autowired
    private IdentityProviderClient identityProviderClient;

    @Autowired
    private NotificationClient notificationClient;

    @Autowired
    private SmsClient smsClient;

    @Value("${app.base-url:http://localhost:8080}")
    private String appBaseUrl;

    @Override
    public LoginResponse login(LoginRequest request) {
        logger.info("Login attempt for: {}", request.getUsernameOrEmail());

        User user = userRepository.findByUsernameOrEmail(request.getUsernameOrEmail())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid username/email or password"));

        if (!user.isActive()) {
            throw new InvalidCredentialsException("Account is deactivated. Please contact support.");
        }

        if (!passwordUtil.verifyPassword(request.getPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid username/email or password");
        }

        String token = jwtUtil.generateToken(
                user.getId(), user.getUsername(), user.getEmail(), user.getRole());

        logger.info("User {} logged in successfully", user.getUsername());

        return new LoginResponse(
                token,
                jwtUtil.getExpirationMs() / 1000,
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole()
        );
    }

    @Override
    public String register(RegisterRequest request) {
        logger.info("Registering new user: {}", request.getUsername());

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new UserAlreadyExistsException(
                    "Username '" + request.getUsername() + "' is already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException(
                    "Email '" + request.getEmail() + "' is already registered");
        }
        if (userRepository.existsByPhone(request.getPhone())) {
            throw new UserAlreadyExistsException(
                    "Phone number is already registered");
        }

        String userId = UUID.randomUUID().toString();
        String role = (request.getRole() != null && !request.getRole().isBlank())
                ? request.getRole() : "USER";
        String passwordHash = passwordUtil.hashPassword(request.getPassword());

        User user = new User(userId, request.getUsername(), request.getEmail(),
                request.getPhone(), passwordHash, role);
        userRepository.save(user);

        // Notify the downstream identity provider about the new user
        identityProviderClient.syncUserRegistration(userId, request.getUsername(), request.getEmail());

        logger.info("User {} registered with id {}", request.getUsername(), userId);
        return userId;
    }

    @Override
    public void forgotPassword(ForgotPasswordRequest request) {
        logger.info("Forgot password request for email: {}", request.getEmail());

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new UserNotFoundException(
                        "No account found with email: " + request.getEmail()));

        String resetToken = passwordUtil.generateSecureToken();
        user.setPasswordResetToken(resetToken);
        user.setPasswordResetTokenExpiry(LocalDateTime.now().plusMinutes(RESET_TOKEN_VALIDITY_MINUTES));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        String resetLink = appBaseUrl + "/reset-password?token=" + resetToken;

        // Delegate email sending to the notification microservice
        notificationClient.sendPasswordResetEmail(user.getEmail(), resetLink, user.getUsername());

        logger.info("Password reset email dispatched for user {}", user.getId());
    }

    @Override
    public void resetPassword(PasswordResetRequest request) {
        logger.info("Password reset attempt with token");

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new InvalidCredentialsException("New password and confirmation password do not match");
        }

        User user = userRepository.findByPasswordResetToken(request.getToken())
                .orElseThrow(() -> new InvalidTokenException("Invalid or expired password reset token"));

        if (user.getPasswordResetTokenExpiry() == null
                || LocalDateTime.now().isAfter(user.getPasswordResetTokenExpiry())) {
            throw new InvalidTokenException("Password reset token has expired");
        }

        user.setPasswordHash(passwordUtil.hashPassword(request.getNewPassword()));
        user.setPasswordResetToken(null);
        user.setPasswordResetTokenExpiry(null);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        // Revoke all active sessions in the identity provider
        identityProviderClient.revokeUserSessions(user.getId());

        logger.info("Password reset successfully for user {}", user.getId());
    }

    @Override
    public void sendEmailOtp(OtpRequest request) {
        logger.info("Sending email OTP to: {}", request.getIdentifier());

        User user = userRepository.findByEmail(request.getIdentifier())
                .orElseThrow(() -> new UserNotFoundException(
                        "No account found with email: " + request.getIdentifier()));

        // Invalidate any previous OTPs for this identifier
        otpRepository.deleteAllByIdentifierAndType(request.getIdentifier(), OtpType.EMAIL);

        String otpCode = passwordUtil.generateOtp();
        OtpRecord otpRecord = new OtpRecord(
                UUID.randomUUID().toString(),
                request.getIdentifier(),
                OtpType.EMAIL,
                otpCode,
                OTP_VALIDITY_MINUTES
        );
        otpRepository.save(otpRecord);

        // Delegate email sending to the notification microservice
        notificationClient.sendEmailOtp(user.getEmail(), otpCode, user.getUsername());

        logger.info("Email OTP sent to user {}", user.getId());
    }

    @Override
    public void sendSmsOtp(OtpRequest request) {
        logger.info("Sending SMS OTP to phone: {}", passwordUtil.maskPhone(request.getIdentifier()));

        User user = userRepository.findByPhone(request.getIdentifier())
                .orElseThrow(() -> new UserNotFoundException(
                        "No account found with phone: " + request.getIdentifier()));

        // Invalidate any previous OTPs for this identifier
        otpRepository.deleteAllByIdentifierAndType(request.getIdentifier(), OtpType.SMS);

        String otpCode = passwordUtil.generateOtp();
        OtpRecord otpRecord = new OtpRecord(
                UUID.randomUUID().toString(),
                request.getIdentifier(),
                OtpType.SMS,
                otpCode,
                OTP_VALIDITY_MINUTES
        );
        otpRepository.save(otpRecord);

        // Delegate SMS sending to the SMS microservice
        smsClient.sendSmsOtp(user.getPhone(), otpCode);

        logger.info("SMS OTP sent to user {}", user.getId());
    }

    @Override
    public boolean verifyOtp(OtpVerifyRequest request) {
        logger.info("Verifying OTP for identifier: {}", request.getIdentifier());

        // Determine type: identifiers containing '@' are email addresses, others are phone numbers
        OtpType type = request.getIdentifier().contains("@") ? OtpType.EMAIL : OtpType.SMS;

        OtpRecord otpRecord = otpRepository.findLatestValidOtp(request.getIdentifier(), type)
                .orElseThrow(() -> new InvalidOtpException("No valid OTP found for the provided identifier"));

        if (!otpRecord.getOtpCode().equals(request.getOtpCode())) {
            throw new InvalidOtpException("Invalid OTP code");
        }

        // Mark OTP as used and persist
        otpRecord.setUsed(true);
        otpRepository.save(otpRecord);

        logger.info("OTP verified successfully for identifier: {}", request.getIdentifier());
        return true;
    }
}
