package com.company.notificationservice.shared;

import com.company.notificationservice.email.EmailEvent;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Map;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Data {
    public static final String EMAIL_TEMPLATE_NAME = "otp";
    public static final String EMAIL_RECIPIENT = "user@company.com";
    public static final String EMAIL_SENDER = "noreply@company.com";
    public static final String EMAIL_SUBJECT = "OTP";
    public static final String EMAIL_OTP = "123456";
    public static final Map<String, String> EMAIL_VARIABLES = Map.of("otp", EMAIL_OTP);

    public static final EmailEvent EMAIL_EVENT = new EmailEvent(EMAIL_TEMPLATE_NAME, EMAIL_RECIPIENT, EMAIL_VARIABLES);
}
