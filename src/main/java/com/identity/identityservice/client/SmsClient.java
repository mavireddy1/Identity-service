package com.identity.identityservice.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * Client for communicating with the downstream SMS Service.
 * Handles sending SMS messages such as OTP codes.
 */
@Component
public class SmsClient {

    private static final Logger logger = LoggerFactory.getLogger(SmsClient.class);

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private com.identity.identityservice.util.PasswordUtil passwordUtil;

    @Value("${sms.service.base-url:http://localhost:8082}")
    private String smsServiceBaseUrl;

    @Value("${sms.service.api-key:sms-api-key}")
    private String apiKey;

    @Value("${sms.service.sender-id:IDENTSVC}")
    private String senderId;

    /**
     * Sends an OTP code via SMS through the SMS microservice.
     *
     * @param phoneNumber the recipient's phone number (E.164 format)
     * @param otpCode     the OTP code to send
     */
    public void sendSmsOtp(String phoneNumber, String otpCode) {
        try {
            String url = smsServiceBaseUrl + "/sms/send";
            HttpHeaders headers = buildHeaders();
            Map<String, String> body = new HashMap<>();
            body.put("to", phoneNumber);
            body.put("senderId", senderId);
            body.put("message", buildOtpMessage(otpCode));

            HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                logger.info("SMS OTP sent successfully to {}", passwordUtil.maskPhone(phoneNumber));
            } else {
                logger.warn("SMS OTP send returned non-2xx status for {}", passwordUtil.maskPhone(phoneNumber));
            }
        } catch (Exception e) {
            logger.error("Failed to send SMS OTP to {}: {}", passwordUtil.maskPhone(phoneNumber), e.getMessage());
            throw new RuntimeException("Failed to send SMS OTP", e);
        }
    }

    private String buildOtpMessage(String otpCode) {
        return String.format("Your verification code is: %s. Valid for 10 minutes. Do not share with anyone.", otpCode);
    }

    private HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-API-Key", apiKey);
        return headers;
    }
}
