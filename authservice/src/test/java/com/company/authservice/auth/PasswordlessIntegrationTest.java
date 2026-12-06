package com.company.authservice.auth;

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

class PasswordlessIntegrationTest extends IntegrationTest {
    private static final String USERNAME = "admin";
    private static final String EMAIL = "admin@mail.com";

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
    void shouldGeneratePasswordlessOtpForVerifiedUser(final String login) {
        Assertions.assertThat(passwordless(new PasswordlessOtpRequest(login))).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(mongo.findAll(Otp.class)).singleElement().satisfies(otp -> {
            Assertions.assertThat(otp.getType()).isEqualTo(Data.OTP_TYPE);
            Assertions.assertThat(otp.getKey()).isEqualTo(login.toLowerCase());
            Assertions.assertThat(otp.getHash()).isNotBlank();
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"unknown", "unknown@mail.com", "service-account-authservice", Data.USERNAME, Data.EMAIL})
    void shouldNotGeneratePasswordlessOtpForUnknownOrUnverifiedUser(final String login) {
        saveUnverifiedUser();
        Assertions.assertThat(passwordless(new PasswordlessOtpRequest(login))).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(mongo.findAll(Otp.class)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {USERNAME, EMAIL, "ADMIN"})
    void shouldAuthenticateOnceWithPasswordlessOtp(final String login) {
        final var request = new PasswordlessRequest(login, generateOtp(login.toLowerCase()));
        final var response = tokens(passwordless(request));
        Assertions.assertThat(mvc.get().uri("/auth").header("Authorization", "Bearer " + response.accessToken()).exchange()).hasStatus(HttpStatus.OK).bodyJson().extractingPath("$.claims.preferred_username").isEqualTo(USERNAME);
        Assertions.assertThat(passwordless(request)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldRejectPasswordlessOtpThatWasNotGenerated() {
        Assertions.assertThat(passwordless(new PasswordlessRequest(USERNAME, Data.OTP))).hasStatus(HttpStatus.UNAUTHORIZED);
        Assertions.assertThat(passwordless(new PasswordlessRequest("unknown", Data.OTP))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldRejectPasswordlessOtpGeneratedForAnotherUser() {
        Assertions.assertThat(passwordless(new PasswordlessRequest(USERNAME, generateOtp("another")))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldRejectIncorrectPasswordlessOtpAndLimitAttempts() {
        final var otp = generateOtp(USERNAME);
        final var incorrect = new PasswordlessRequest(USERNAME, otp.equals("0000000000") ? "1111111111" : "0000000000");
        IntStream.range(0, 3).forEach(_ -> Assertions.assertThat(passwordless(incorrect)).hasStatus(HttpStatus.UNAUTHORIZED));
        Assertions.assertThat(passwordless(new PasswordlessRequest(USERNAME, otp))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldReturnUnauthorizedWhenValidPasswordlessOtpFollowsTooManyFailedPasswordAttempts() {
        final var invalid = new AuthRequest(USERNAME, "invalid");
        IntStream.range(0, 5).forEach(_ -> Assertions.assertThat(auth(invalid)).hasStatus(HttpStatus.UNAUTHORIZED));
        Assertions.assertThat(passwordless(new PasswordlessRequest(USERNAME, generateOtp(USERNAME)))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldReturnUnauthorizedWhenUserIsNotVerified() {
        saveUnverifiedUser();
        Assertions.assertThat(passwordless(new PasswordlessRequest(Data.USERNAME, generateOtp(Data.USERNAME)))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldReturnUnauthorizedWhenUserIsServiceAccount() {
        final var login = "service-account-authservice";
        Assertions.assertThat(passwordless(new PasswordlessRequest(login, generateOtp(login)))).hasStatus(HttpStatus.UNAUTHORIZED);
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
        Assertions.assertThat(post("/auth/passwordless", Map.of("identifier", USERNAME, "otp", Data.OTP))).hasStatus(HttpStatus.BAD_REQUEST);
    }

    private static Stream<Map<String, String>> invalidPasswordlessOtpRequests() {
        return Stream.of(Map.of(), Map.of("login", ""), Map.of("login", " "), Map.of("identifier", USERNAME), Map.of("username", USERNAME));
    }

    private static Stream<PasswordlessRequest> invalidPasswordlessRequests() {
        return Stream.of(new PasswordlessRequest(null, Data.OTP), new PasswordlessRequest("", Data.OTP), new PasswordlessRequest(USERNAME, null), new PasswordlessRequest(USERNAME, ""));
    }

    private String generateOtp(final String login) {
        return otpService.generate(new GenerateOtpRequest(Data.OTP_TYPE, login));
    }

    private void saveUnverifiedUser() {
        final var result = mvc.post().uri("/users").header("Authorization", bearerToken("authservice")).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Data.SAVE_USER_REQUEST)).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK);
    }

    private MvcTestResult passwordless(final PasswordlessOtpRequest request) {
        return post("/auth/passwordless/otp", request);
    }

    private MvcTestResult passwordless(final PasswordlessRequest request) {
        return post("/auth/passwordless", request);
    }
}
