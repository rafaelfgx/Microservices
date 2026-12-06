package com.company.authservice.user;

import com.company.authservice.auth.AuthRequest;
import com.company.authservice.auth.PasswordlessRequest;
import com.company.authservice.auth.RefreshRequest;
import com.company.authservice.shared.Data;
import com.company.authservice.shared.IntegrationTest;
import com.company.starter.otp.GenerateOtpRequest;
import com.company.starter.otp.Otp;
import com.company.starter.otp.OtpService;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

class ResetPasswordIntegrationTest extends IntegrationTest {
    private static final String USERNAME = "admin";
    private static final String EMAIL = "admin@mail.com";
    private static final String NEW_PASSWORD = "newpassword";

    @Autowired
    MongoTemplate mongo;

    @Autowired
    OtpService otpService;

    @BeforeEach
    void removeOtps() {
        mongo.remove(new Query(), Otp.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {USERNAME, EMAIL, "ADMIN", "ADMIN@MAIL.COM"})
    void shouldGenerateResetPasswordOtpForVerifiedUser(final String login) {
        Assertions.assertThat(resetPassword(new ResetPasswordOtpRequest(login))).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(mongo.findAll(Otp.class)).singleElement().satisfies(otp -> {
            Assertions.assertThat(otp.getType()).isEqualTo(Data.RESET_PASSWORD_OTP_TYPE);
            Assertions.assertThat(otp.getKey()).isEqualTo(login.toLowerCase());
            Assertions.assertThat(otp.getHash()).isNotBlank();
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"unknown", "unknown@mail.com", "service-account-authservice", Data.USERNAME, Data.EMAIL})
    void shouldNotGenerateResetPasswordOtpForUnknownOrUnverifiedUser(final String login) {
        saveUnverifiedUser();
        Assertions.assertThat(resetPassword(new ResetPasswordOtpRequest(login))).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(mongo.findAll(Otp.class)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {USERNAME, EMAIL, "ADMIN"})
    void shouldResetPasswordOnceWithOtp(final String login) {
        final var request = new ResetPasswordRequest(login, generateOtp(login.toLowerCase()), NEW_PASSWORD);
        Assertions.assertThat(resetPassword(request)).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(auth(new AuthRequest(USERNAME, NEW_PASSWORD))).hasStatus(HttpStatus.OK);
        Assertions.assertThat(auth(Data.AUTH_REQUEST_VALID)).hasStatus(HttpStatus.UNAUTHORIZED);
        Assertions.assertThat(resetPassword(request)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldRevokeSessionsWhenPasswordIsReset() {
        final var refreshToken = tokens(auth(Data.AUTH_REQUEST_VALID)).refreshToken();
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(USERNAME, generateOtp(USERNAME), NEW_PASSWORD))).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(post("/auth/refresh", new RefreshRequest(refreshToken))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldRejectResetPasswordOtpThatWasNotGenerated() {
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(USERNAME, Data.OTP, NEW_PASSWORD))).hasStatus(HttpStatus.BAD_REQUEST);
        Assertions.assertThat(resetPassword(new ResetPasswordRequest("unknown", Data.OTP, NEW_PASSWORD))).hasStatus(HttpStatus.BAD_REQUEST);
        Assertions.assertThat(auth(Data.AUTH_REQUEST_VALID)).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldRejectOtpGeneratedForPasswordlessAuth() {
        final var otp = otpService.generate(new GenerateOtpRequest(Data.OTP_TYPE, USERNAME));
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(USERNAME, otp, NEW_PASSWORD))).hasStatus(HttpStatus.BAD_REQUEST);
        Assertions.assertThat(auth(Data.AUTH_REQUEST_VALID)).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldRejectResetPasswordOtpForPasswordlessAuth() {
        Assertions.assertThat(post("/auth/passwordless", new PasswordlessRequest(USERNAME, generateOtp(USERNAME)))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldRejectResetPasswordOtpGeneratedForAnotherUser() {
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(USERNAME, generateOtp("another"), NEW_PASSWORD))).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldRejectIncorrectResetPasswordOtpAndLimitAttempts() {
        final var otp = generateOtp(USERNAME);
        final var incorrect = new ResetPasswordRequest(USERNAME, otp.equals("0000000000") ? "1111111111" : "0000000000", NEW_PASSWORD);
        IntStream.range(0, 3).forEach(_ -> Assertions.assertThat(resetPassword(incorrect)).hasStatus(HttpStatus.BAD_REQUEST));
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(USERNAME, otp, NEW_PASSWORD))).hasStatus(HttpStatus.BAD_REQUEST);
        Assertions.assertThat(auth(Data.AUTH_REQUEST_VALID)).hasStatus(HttpStatus.OK);
    }

    @ParameterizedTest
    @ValueSource(strings = {Data.USERNAME, "service-account-authservice"})
    void shouldReturnUnauthorizedWhenUserIsNotVerifiedOrIsServiceAccount(final String login) {
        saveUnverifiedUser();
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(login, generateOtp(login), NEW_PASSWORD))).hasStatus(HttpStatus.UNAUTHORIZED);
        Assertions.assertThat(auth(new AuthRequest(login, NEW_PASSWORD))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @ParameterizedTest
    @MethodSource("invalidResetPasswordOtpRequests")
    void shouldRejectInvalidResetPasswordOtpRequests(final Map<String, String> request) {
        Assertions.assertThat(post("/users/reset/password/otp", request)).hasStatus(HttpStatus.BAD_REQUEST);
        Assertions.assertThat(mongo.findAll(Otp.class)).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("invalidResetPasswordRequests")
    void shouldRejectInvalidResetPasswordRequests(final ResetPasswordRequest request) {
        Assertions.assertThat(resetPassword(request)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    private static Stream<Map<String, String>> invalidResetPasswordOtpRequests() {
        return Stream.of(Map.of(), Map.of("login", ""), Map.of("login", " "), Map.of("username", USERNAME));
    }

    private static Stream<ResetPasswordRequest> invalidResetPasswordRequests() {
        return Stream.of(
            new ResetPasswordRequest(null, Data.OTP, NEW_PASSWORD),
            new ResetPasswordRequest("", Data.OTP, NEW_PASSWORD),
            new ResetPasswordRequest(USERNAME, null, NEW_PASSWORD),
            new ResetPasswordRequest(USERNAME, "", NEW_PASSWORD),
            new ResetPasswordRequest(USERNAME, Data.OTP, null),
            new ResetPasswordRequest(USERNAME, Data.OTP, "")
        );
    }

    private String generateOtp(final String login) {
        return otpService.generate(new GenerateOtpRequest(Data.RESET_PASSWORD_OTP_TYPE, login));
    }

    private void saveUnverifiedUser() {
        final var result = mvc.post().uri("/users").header("Authorization", bearerToken("authservice")).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Data.SAVE_USER_REQUEST)).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK);
    }

    private MvcTestResult resetPassword(final ResetPasswordOtpRequest request) {
        return post("/users/reset/password/otp", request);
    }

    private MvcTestResult resetPassword(final ResetPasswordRequest request) {
        return mvc.patch().uri("/users/reset/password").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request)).exchange();
    }
}
