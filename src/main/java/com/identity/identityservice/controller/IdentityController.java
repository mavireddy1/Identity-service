package com.identity.identityservice.controller;

import com.identity.identityservice.dto.ApiResponse;
import com.identity.identityservice.dto.ForgotPasswordRequest;
import com.identity.identityservice.dto.LoginRequest;
import com.identity.identityservice.dto.LoginResponse;
import com.identity.identityservice.dto.OtpRequest;
import com.identity.identityservice.dto.OtpVerifyRequest;
import com.identity.identityservice.dto.PasswordResetRequest;
import com.identity.identityservice.dto.RegisterRequest;
import com.identity.identityservice.service.IdentityService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * REST controller exposing all Identity Service endpoints.
 * Base path: /jay/api/v1/identity
 */
@RestController
@RequestMapping("/api/v1/identity")
public class IdentityController {

    private static final Logger logger = LoggerFactory.getLogger(IdentityController.class);

    @Autowired
    private IdentityService identityService;

    /**
     * Authenticates a user with username/email and password.
     *
     * <pre>POST /jay/api/v1/identity/login</pre>
     *
     * @param request the login credentials
     * @return 200 with JWT token on success, or 401 on failure
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request) {
        logger.info("POST /login called for: {}", request.getUsernameOrEmail());
        LoginResponse loginResponse = identityService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful", loginResponse));
    }

    /**
     * Registers a new user account.
     *
     * <pre>POST /jay/api/v1/identity/register</pre>
     *
     * @param request the registration details
     * @return 201 with the new user ID on success
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Map<String, String>>> register(
            @Valid @RequestBody RegisterRequest request) {
        logger.info("POST /register called for username: {}", request.getUsername());
        String userId = identityService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("User registered successfully",
                        Map.of("userId", userId)));
    }

    /**
     * Initiates the forgot-password flow by sending a reset link to the user's email.
     *
     * <pre>POST /jay/api/v1/identity/forgot-password</pre>
     *
     * @param request the forgot-password request (email)
     * @return 200 indicating the email has been dispatched
     */
    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {
        logger.info("POST /forgot-password called for email: {}", request.getEmail());
        identityService.forgotPassword(request);
        return ResponseEntity.ok(
                ApiResponse.success("Password reset instructions sent to your email"));
    }

    /**
     * Resets the user's password using the token received by email.
     *
     * <pre>POST /jay/api/v1/identity/reset-password</pre>
     *
     * @param request the reset details (token + new password)
     * @return 200 on successful password change
     */
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody PasswordResetRequest request) {
        logger.info("POST /reset-password called");
        identityService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password reset successfully"));
    }

    /**
     * Sends a one-time password (OTP) to the user's registered email address.
     *
     * <pre>POST /jay/api/v1/identity/otp/send-email</pre>
     *
     * @param request the OTP request (email identifier)
     * @return 200 confirming the OTP was dispatched
     */
    @PostMapping("/otp/send-email")
    public ResponseEntity<ApiResponse<Void>> sendEmailOtp(
            @Valid @RequestBody OtpRequest request) {
        logger.info("POST /otp/send-email called for: {}", request.getIdentifier());
        identityService.sendEmailOtp(request);
        return ResponseEntity.ok(ApiResponse.success("OTP sent to email successfully"));
    }

    /**
     * Sends a one-time password (OTP) to the user's registered phone number via SMS.
     *
     * <pre>POST /jay/api/v1/identity/otp/send-sms</pre>
     *
     * @param request the OTP request (phone identifier)
     * @return 200 confirming the OTP was dispatched
     */
    @PostMapping("/otp/send-sms")
    public ResponseEntity<ApiResponse<Void>> sendSmsOtp(
            @Valid @RequestBody OtpRequest request) {
        logger.info("POST /otp/send-sms called for: {}", request.getIdentifier());
        identityService.sendSmsOtp(request);
        return ResponseEntity.ok(ApiResponse.success("OTP sent via SMS successfully"));
    }

    /**
     * Verifies an OTP code submitted by the user.
     *
     * <pre>POST /jay/api/v1/identity/otp/verify</pre>
     *
     * @param request the verify request (identifier + OTP code)
     * @return 200 if the OTP is valid, 400 if invalid or expired
     */
    @PostMapping("/otp/verify")
    public ResponseEntity<ApiResponse<Void>> verifyOtp(
            @Valid @RequestBody OtpVerifyRequest request) {
        logger.info("POST /otp/verify called for: {}", request.getIdentifier());
        identityService.verifyOtp(request);
        return ResponseEntity.ok(ApiResponse.success("OTP verified successfully"));
    }
}
