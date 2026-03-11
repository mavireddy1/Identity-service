package com.identity.identityservice.repository;

import com.identity.identityservice.model.OtpRecord;
import com.identity.identityservice.model.OtpRecord.OtpType;
import com.identity.identityservice.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepositoryTest {

    private UserRepository userRepository;
    private OtpRepository otpRepository;

    @BeforeEach
    void setUp() {
        userRepository = new UserRepository();
        otpRepository = new OtpRepository();

        User user = new User("u1", "alice", "alice@example.com", "+10000000001", "hash", "USER");
        userRepository.save(user);
    }

    // -------------------------------------------------------------------------
    // UserRepository tests
    // -------------------------------------------------------------------------

    @Test
    void findByUsername_found() {
        Optional<User> result = userRepository.findByUsername("alice");
        assertTrue(result.isPresent());
        assertEquals("alice", result.get().getUsername());
    }

    @Test
    void findByUsername_notFound() {
        Optional<User> result = userRepository.findByUsername("nobody");
        assertFalse(result.isPresent());
    }

    @Test
    void findByEmail_found() {
        Optional<User> result = userRepository.findByEmail("alice@example.com");
        assertTrue(result.isPresent());
    }

    @Test
    void findByUsernameOrEmail_byUsername() {
        Optional<User> result = userRepository.findByUsernameOrEmail("alice");
        assertTrue(result.isPresent());
    }

    @Test
    void findByUsernameOrEmail_byEmail() {
        Optional<User> result = userRepository.findByUsernameOrEmail("alice@example.com");
        assertTrue(result.isPresent());
    }

    @Test
    void existsByUsername_true() {
        assertTrue(userRepository.existsByUsername("alice"));
    }

    @Test
    void existsByUsername_false() {
        assertFalse(userRepository.existsByUsername("bob"));
    }

    @Test
    void existsByEmail_true() {
        assertTrue(userRepository.existsByEmail("alice@example.com"));
    }

    @Test
    void existsByPhone_true() {
        assertTrue(userRepository.existsByPhone("+10000000001"));
    }

    @Test
    void deleteById_removesUser() {
        userRepository.deleteById("u1");
        assertFalse(userRepository.findById("u1").isPresent());
    }

    @Test
    void count_returnsCorrectSize() {
        assertEquals(1, userRepository.count());
    }

    // -------------------------------------------------------------------------
    // OtpRepository tests
    // -------------------------------------------------------------------------

    @Test
    void saveAndFindById_otp() {
        OtpRecord otp = new OtpRecord("otp-1", "alice@example.com", OtpType.EMAIL, "123456", 10);
        otpRepository.save(otp);
        Optional<OtpRecord> found = otpRepository.findById("otp-1");
        assertTrue(found.isPresent());
        assertEquals("123456", found.get().getOtpCode());
    }

    @Test
    void findLatestValidOtp_returnsActiveOtp() {
        OtpRecord otp = new OtpRecord("otp-2", "+10000000001", OtpType.SMS, "654321", 10);
        otpRepository.save(otp);

        Optional<OtpRecord> found = otpRepository.findLatestValidOtp("+10000000001", OtpType.SMS);
        assertTrue(found.isPresent());
        assertEquals("654321", found.get().getOtpCode());
    }

    @Test
    void findLatestValidOtp_notFoundWhenUsed() {
        OtpRecord otp = new OtpRecord("otp-3", "alice@example.com", OtpType.EMAIL, "111111", 10);
        otp.setUsed(true);
        otpRepository.save(otp);

        Optional<OtpRecord> found = otpRepository.findLatestValidOtp("alice@example.com", OtpType.EMAIL);
        assertFalse(found.isPresent());
    }

    @Test
    void deleteAllByIdentifierAndType_removesMatchingRecords() {
        OtpRecord otp1 = new OtpRecord("otp-4", "alice@example.com", OtpType.EMAIL, "222222", 10);
        OtpRecord otp2 = new OtpRecord("otp-5", "alice@example.com", OtpType.EMAIL, "333333", 10);
        otpRepository.save(otp1);
        otpRepository.save(otp2);

        otpRepository.deleteAllByIdentifierAndType("alice@example.com", OtpType.EMAIL);

        assertFalse(otpRepository.findById("otp-4").isPresent());
        assertFalse(otpRepository.findById("otp-5").isPresent());
    }
}
