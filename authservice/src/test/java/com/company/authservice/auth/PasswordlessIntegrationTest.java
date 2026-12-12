package com.company.authservice.auth;

import com.company.authservice.shared.Data;
import com.company.authservice.shared.IntegrationTest;
import com.company.starter.otp.GenerateOtpRequest;
import com.company.starter.otp.Otp;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

class PasswordlessIntegrationTest extends IntegrationTest {
    private static final String USERNAME = "user";
    private static final String EMAIL = "user@mail.com";

    @ParameterizedTest
    @ValueSource(strings = {USERNAME, EMAIL, "USER", "USER@MAIL.COM"})
    void shouldGeneratePasswordlessOtpForVerifiedUser(final String login) {
        final var otpId = Assertions.assertThat(passwordless(new PasswordlessOtpRequest(login))).hasStatus(HttpStatus.OK).bodyJson().convertTo(UUID.class).actual();
        Assertions.assertThat(mongo.findAll(Otp.class)).singleElement().satisfies(otp -> {
            Assertions.assertThat(otp.getType()).isEqualTo(Data.OTP_TYPE);
            Assertions.assertThat(otp.getKey()).isEqualTo(otpKey(otpId, login.toLowerCase()));
            Assertions.assertThat(otp.getHash()).isNotBlank();
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"unknown", "unknown@mail.com", "service-account-authservice", Data.USERNAME, Data.EMAIL, "admin", "admin@mail.com"})
    void shouldNotGeneratePasswordlessOtpForUnknownOrUnverifiedOrAdminUser(final String login) {
        saveUnverifiedUser();
        Assertions.assertThat(passwordless(new PasswordlessOtpRequest(login))).hasStatus(HttpStatus.OK).bodyJson().convertTo(UUID.class).isNotNull();
        Assertions.assertThat(mongo.findAll(Otp.class)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {USERNAME, EMAIL, "USER"})
    void shouldAuthenticateOnceWithPasswordlessOtp(final String login) {
        final var request = new PasswordlessRequest(login, Data.OTP_ID, generateOtp(login.toLowerCase()));
        final var response = tokens(passwordless(request));
        Assertions.assertThat(mvc.get().uri("/auth").header("Authorization", "Bearer " + response.accessToken()).exchange()).hasStatus(HttpStatus.OK).bodyJson().extractingPath("$.claims.preferred_username").isEqualTo(USERNAME);
        Assertions.assertThat(passwordless(request)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldRejectPasswordlessOtpThatWasNotGenerated() {
        Assertions.assertThat(passwordless(new PasswordlessRequest(USERNAME, Data.OTP_ID, Data.OTP))).hasStatus(HttpStatus.UNAUTHORIZED);
        Assertions.assertThat(passwordless(new PasswordlessRequest("unknown", Data.OTP_ID, Data.OTP))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldRejectPasswordlessOtpGeneratedForAnotherUser() {
        Assertions.assertThat(passwordless(new PasswordlessRequest(USERNAME, Data.OTP_ID, generateOtp("another")))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldRejectIncorrectPasswordlessOtpAndLimitAttempts() {
        final var otp = generateOtp(USERNAME);
        final var incorrect = new PasswordlessRequest(USERNAME, Data.OTP_ID, otp.equals("0000000000") ? "1111111111" : "0000000000");
        IntStream.range(0, 3).forEach(_ -> Assertions.assertThat(passwordless(incorrect)).hasStatus(HttpStatus.UNAUTHORIZED));
        Assertions.assertThat(passwordless(new PasswordlessRequest(USERNAME, Data.OTP_ID, otp))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldUnlockUserWhenValidPasswordlessOtpFollowsTooManyFailedPasswordAttempts() {
        final var invalid = new AuthRequest(USERNAME, "invalid");
        IntStream.range(0, 5).forEach(_ -> Assertions.assertThat(auth(invalid)).hasStatus(HttpStatus.UNAUTHORIZED));
        Assertions.assertThat(auth(Data.USER_AUTH_REQUEST)).hasStatus(HttpStatus.UNAUTHORIZED);
        Assertions.assertThat(passwordless(new PasswordlessRequest(USERNAME, Data.OTP_ID, generateOtp(USERNAME)))).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldReturnUnauthorizedWhenUserIsNotVerified() {
        saveUnverifiedUser();
        Assertions.assertThat(passwordless(new PasswordlessRequest(Data.USERNAME, Data.OTP_ID, generateOtp(Data.USERNAME)))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @ParameterizedTest
    @ValueSource(strings = {"admin", "admin@mail.com"})
    void shouldReturnUnauthorizedWhenUserIsAdmin(final String login) {
        final var unknown = otpService.generate(new GenerateOtpRequest(Data.OTP_TYPE, Data.OTP_ID.toString()));
        Assertions.assertThat(passwordless(new PasswordlessRequest(login, Data.OTP_ID, unknown))).hasStatus(HttpStatus.UNAUTHORIZED);
        Assertions.assertThat(passwordless(new PasswordlessRequest(login, Data.OTP_ID, generateOtp(login)))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldKeepOtpWhenAnotherOneIsRequestedOrAttempted() {
        final var request = new PasswordlessRequest(USERNAME, Data.OTP_ID, generateOtp(USERNAME));
        final var another = Assertions.assertThat(passwordless(new PasswordlessOtpRequest(USERNAME))).hasStatus(HttpStatus.OK).bodyJson().convertTo(UUID.class).actual();
        IntStream.range(0, 3).forEach(_ -> Assertions.assertThat(passwordless(new PasswordlessRequest(USERNAME, another, "incorrect"))).hasStatus(HttpStatus.UNAUTHORIZED));
        Assertions.assertThat(passwordless(request)).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldReturnUnauthorizedWhenUserIsServiceAccount() {
        final var login = "service-account-authservice";
        Assertions.assertThat(passwordless(new PasswordlessRequest(login, Data.OTP_ID, generateOtp(login)))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @ParameterizedTest
    @MethodSource("invalidPasswordlessOtpRequests")
    void shouldRejectInvalidPasswordlessOtpRequests(final Map<String, String> request) {
        Assertions.assertThat(post("/auth/passwordless/otp", request)).hasStatus(HttpStatus.BAD_REQUEST);
        Assertions.assertThat(mongo.findAll(Otp.class)).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("invalidPasswordlessRequests")
    void shouldRejectInvalidPasswordlessRequests(final PasswordlessRequest request) {
        Assertions.assertThat(passwordless(request)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldRejectPasswordlessAuthenticationWithoutLoginField() {
        Assertions.assertThat(post("/auth/passwordless", Map.of("identifier", USERNAME, "otpId", Data.OTP_ID, "otp", Data.OTP))).hasStatus(HttpStatus.BAD_REQUEST);
    }

    private static Stream<Map<String, String>> invalidPasswordlessOtpRequests() {
        return Stream.of(Map.of(), Map.of("login", ""), Map.of("login", " "), Map.of("identifier", USERNAME), Map.of("username", USERNAME));
    }

    private static Stream<PasswordlessRequest> invalidPasswordlessRequests() {
        return Stream.of(new PasswordlessRequest(USERNAME, null, Data.OTP), new PasswordlessRequest(null, Data.OTP_ID, Data.OTP), new PasswordlessRequest("", Data.OTP_ID, Data.OTP), new PasswordlessRequest(USERNAME, Data.OTP_ID, null), new PasswordlessRequest(USERNAME, Data.OTP_ID, ""));
    }

    private String generateOtp(final String login) {
        return otpService.generate(new GenerateOtpRequest(Data.OTP_TYPE, otpKey(login)));
    }

    private MvcTestResult passwordless(final PasswordlessOtpRequest request) {
        return post("/auth/passwordless/otp", request);
    }

    private MvcTestResult passwordless(final PasswordlessRequest request) {
        return post("/auth/passwordless", request);
    }
}
