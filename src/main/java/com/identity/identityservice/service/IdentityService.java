package com.identity.identityservice.service;

import com.identity.identityservice.dto.LoginRequest;
import com.identity.identityservice.dto.LoginResponse;
import com.identity.identityservice.dto.OtpRequest;
import com.identity.identityservice.dto.OtpVerifyRequest;
import com.identity.identityservice.dto.ForgotPasswordRequest;
import com.identity.identityservice.dto.PasswordResetRequest;
import com.identity.identityservice.dto.RegisterRequest;

/**
 * Service interface defining all identity-related operations.
 */
public interface IdentityService {

    /**
     * Authenticates a user and returns a JWT access token upon success.
     *
     * @param request the login credentials
     * @return login response containing the JWT token and user details
     */
    LoginResponse login(LoginRequest request);

    /**
     * Registers a new user account.
     *
     * @param request the registration details
     * @return the ID of the newly created user
     */
    String register(RegisterRequest request);

    /**
     * Initiates the forgot-password flow by sending a reset link to the user's email.
     *
     * @param request the forgot-password request containing the user's email
     */
    void forgotPassword(ForgotPasswordRequest request);

    /**
     * Completes the password reset flow using the token received via email.
     *
     * @param request the reset request containing the token and new password
     */
    void resetPassword(PasswordResetRequest request);

    /**
     * Sends a one-time password (OTP) to the user's email address.
     *
     * @param request the OTP request containing the email identifier
     */
    void sendEmailOtp(OtpRequest request);

    /**
     * Sends a one-time password (OTP) to the user's phone number via SMS.
     *
     * @param request the OTP request containing the phone identifier
     */
    void sendSmsOtp(OtpRequest request);

    /**
     * Verifies an OTP code submitted by the user.
     *
     * @param request the verify request containing the identifier and OTP code
     * @return true if the OTP is valid and not yet expired
     */
    boolean verifyOtp(OtpVerifyRequest request);
}
