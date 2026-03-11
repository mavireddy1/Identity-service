package com.identity.identityservice.repository;

import com.identity.identityservice.model.OtpRecord;
import com.identity.identityservice.model.OtpRecord.OtpType;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory OTP repository backed by a ConcurrentHashMap.
 * Stores OTP records keyed by record ID.
 */
@Repository
public class OtpRepository {

    private final Map<String, OtpRecord> otpStore = new ConcurrentHashMap<>();

    public OtpRecord save(OtpRecord otpRecord) {
        otpStore.put(otpRecord.getId(), otpRecord);
        return otpRecord;
    }

    public Optional<OtpRecord> findById(String id) {
        return Optional.ofNullable(otpStore.get(id));
    }

    /**
     * Returns the most recent, unused, non-expired OTP for a given identifier and type.
     */
    public Optional<OtpRecord> findLatestValidOtp(String identifier, OtpType type) {
        return otpStore.values().stream()
                .filter(otp -> otp.getIdentifier().equals(identifier)
                        && otp.getType() == type
                        && !otp.isUsed()
                        && !otp.isExpired())
                .max((a, b) -> a.getCreatedAt().compareTo(b.getCreatedAt()));
    }

    public void deleteById(String id) {
        otpStore.remove(id);
    }

    /**
     * Removes all OTP records for a given identifier and type (cleanup after use).
     */
    public void deleteAllByIdentifierAndType(String identifier, OtpType type) {
        otpStore.entrySet().removeIf(entry ->
                entry.getValue().getIdentifier().equals(identifier)
                        && entry.getValue().getType() == type);
    }

    public int count() {
        return otpStore.size();
    }
}
