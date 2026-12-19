package com.company.starter.otp;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.stream.Collectors;

@ConditionalOnProperty("otp.enabled")
@Validated
@RequiredArgsConstructor
@Service
public class OtpService {
    private final SecureRandom random = new SecureRandom();
    private final PasswordEncoder encoder;
    private final OtpRepository repository;
    private final OtpProperties properties;

    public String generate(@Valid final GenerateOtpRequest request) {
        final var code = random.ints(properties.length(), 0, 10).mapToObj(String::valueOf).collect(Collectors.joining());
        repository.upsert(request.type(), request.key(), encoder.encode(code));
        return code;
    }

    public void validate(@Valid final ValidateOtpRequest request) {
        repository
            .consume(request.type(), request.key(), Instant.now().minus(properties.expiration()), properties.attempts())
            .filter(otp -> encoder.matches(request.otp(), otp.getHash()))
            .filter(otp -> repository.delete(otp.getId()))
            .orElseThrow(OtpError.INVALID_OTP::exception);
    }
}
