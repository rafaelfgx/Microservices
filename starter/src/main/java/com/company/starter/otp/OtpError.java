package com.company.starter.otp;

import com.company.starter.exception.ApplicationError;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum OtpError implements ApplicationError {
    INVALID_OTP(HttpStatus.BAD_REQUEST, "OTP is invalid or expired");

    private final HttpStatus status;
    private final String message;
}
