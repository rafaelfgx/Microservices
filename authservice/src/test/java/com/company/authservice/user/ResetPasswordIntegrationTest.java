package com.company.authservice.user;

import com.company.authservice.auth.AuthRequest;
import com.company.authservice.auth.PasswordlessRequest;
import com.company.authservice.auth.RefreshRequest;
import com.company.authservice.keycloak.KeycloakUser;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

class ResetPasswordIntegrationTest extends IntegrationTest {
    private static final String USERNAME = "user";
    private static final String EMAIL = "user@mail.com";
    private static final String NEW_PASSWORD = "N3wP@$$w0rd";

    @ParameterizedTest
    @ValueSource(strings = {USERNAME, EMAIL, "USER", "USER@MAIL.COM"})
    void shouldGenerateResetPasswordOtpForVerifiedUser(final String login) {
        final var otpId = Assertions.assertThat(resetPassword(new ResetPasswordOtpRequest(login))).hasStatus(HttpStatus.OK).bodyJson().convertTo(UUID.class).actual();
        Assertions.assertThat(mongo.findAll(Otp.class)).singleElement().satisfies(otp -> {
            Assertions.assertThat(otp.getType()).isEqualTo(Data.RESET_PASSWORD_OTP_TYPE);
            Assertions.assertThat(otp.getKey()).isEqualTo(otpKey(otpId, login.toLowerCase()));
            Assertions.assertThat(otp.getHash()).isNotBlank();
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"unknown", "unknown@mail.com", "service-account-authservice", Data.USERNAME, Data.EMAIL, "admin", "admin@mail.com"})
    void shouldNotGenerateResetPasswordOtpForUnknownOrUnverifiedOrAdminUser(final String login) {
        saveUnverifiedUser();
        Assertions.assertThat(resetPassword(new ResetPasswordOtpRequest(login))).hasStatus(HttpStatus.OK).bodyJson().convertTo(UUID.class).isNotNull();
        Assertions.assertThat(mongo.findAll(Otp.class)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {USERNAME, EMAIL, "USER"})
    void shouldResetPasswordOnceWithOtp(final String login) {
        final var request = new ResetPasswordRequest(login, Data.OTP_ID, generateOtp(login.toLowerCase()), NEW_PASSWORD);
        Assertions.assertThat(resetPassword(request)).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(auth(new AuthRequest(USERNAME, NEW_PASSWORD))).hasStatus(HttpStatus.OK);
        Assertions.assertThat(auth(Data.USER_AUTH_REQUEST)).hasStatus(HttpStatus.UNAUTHORIZED);
        Assertions.assertThat(resetPassword(request)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldUnlockUserWhenPasswordIsReset() {
        IntStream.range(0, 5).forEach(_ -> Assertions.assertThat(auth(new AuthRequest(USERNAME, "invalid"))).hasStatus(HttpStatus.UNAUTHORIZED));
        Assertions.assertThat(auth(Data.USER_AUTH_REQUEST)).hasStatus(HttpStatus.UNAUTHORIZED);
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(USERNAME, Data.OTP_ID, generateOtp(USERNAME), NEW_PASSWORD))).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(auth(new AuthRequest(USERNAME, NEW_PASSWORD))).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldRevokeSessionsWhenPasswordIsReset() {
        final var refreshToken = tokens(auth(Data.USER_AUTH_REQUEST)).refreshToken();
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(USERNAME, Data.OTP_ID, generateOtp(USERNAME), NEW_PASSWORD))).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(post("/auth/refresh", new RefreshRequest(refreshToken))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldRejectResetPasswordOtpThatWasNotGenerated() {
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(USERNAME, Data.OTP_ID, Data.OTP, NEW_PASSWORD))).hasStatus(HttpStatus.BAD_REQUEST);
        Assertions.assertThat(resetPassword(new ResetPasswordRequest("unknown", Data.OTP_ID, Data.OTP, NEW_PASSWORD))).hasStatus(HttpStatus.BAD_REQUEST);
        Assertions.assertThat(auth(Data.USER_AUTH_REQUEST)).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldRejectOtpGeneratedBeforeEmailUpdate() {
        final var otp = generateOtp(USERNAME);
        final var id = keycloakAdminClient.searchByUsername(USERNAME).getFirst().id();
        keycloakAdminClient.update(id, KeycloakUser.builder().email("changed@mail.com").emailVerified(true).build());
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(USERNAME, Data.OTP_ID, otp, NEW_PASSWORD))).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldRejectOtpGeneratedForPasswordlessAuth() {
        final var otp = otpService.generate(new GenerateOtpRequest(Data.OTP_TYPE, otpKey(USERNAME)));
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(USERNAME, Data.OTP_ID, otp, NEW_PASSWORD))).hasStatus(HttpStatus.BAD_REQUEST);
        Assertions.assertThat(auth(Data.USER_AUTH_REQUEST)).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldRejectResetPasswordOtpForPasswordlessAuth() {
        Assertions.assertThat(post("/auth/passwordless", new PasswordlessRequest(USERNAME, Data.OTP_ID, generateOtp(USERNAME)))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldRejectResetPasswordOtpGeneratedForAnotherUser() {
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(USERNAME, Data.OTP_ID, generateOtp("another"), NEW_PASSWORD))).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldRejectIncorrectResetPasswordOtpAndLimitAttempts() {
        final var otp = generateOtp(USERNAME);
        final var incorrect = new ResetPasswordRequest(USERNAME, Data.OTP_ID, otp.equals("0000000000") ? "1111111111" : "0000000000", NEW_PASSWORD);
        IntStream.range(0, 3).forEach(_ -> Assertions.assertThat(resetPassword(incorrect)).hasStatus(HttpStatus.BAD_REQUEST));
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(USERNAME, Data.OTP_ID, otp, NEW_PASSWORD))).hasStatus(HttpStatus.BAD_REQUEST);
        Assertions.assertThat(auth(Data.USER_AUTH_REQUEST)).hasStatus(HttpStatus.OK);
    }

    @ParameterizedTest
    @ValueSource(strings = {"admin", "admin@mail.com"})
    void shouldNotResetPasswordOfAdmin(final String login) {
        final var unknown = otpService.generate(new GenerateOtpRequest(Data.RESET_PASSWORD_OTP_TYPE, Data.OTP_ID.toString()));
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(login, Data.OTP_ID, unknown, NEW_PASSWORD))).hasStatus(HttpStatus.BAD_REQUEST);
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(login, Data.OTP_ID, generateOtp(login), NEW_PASSWORD))).hasStatus(HttpStatus.BAD_REQUEST);
        Assertions.assertThat(auth(Data.AUTH_REQUEST_VALID)).hasStatus(HttpStatus.OK);
    }

    @ParameterizedTest
    @ValueSource(strings = {Data.USERNAME, "service-account-authservice"})
    void shouldNotResetPasswordWhenUserIsNotVerifiedOrIsServiceAccount(final String login) {
        saveUnverifiedUser();
        Assertions.assertThat(resetPassword(new ResetPasswordRequest(login, Data.OTP_ID, generateOtp(login), NEW_PASSWORD))).hasStatus(HttpStatus.BAD_REQUEST);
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
            new ResetPasswordRequest(USERNAME, null, Data.OTP, NEW_PASSWORD),
            new ResetPasswordRequest(null, Data.OTP_ID, Data.OTP, NEW_PASSWORD),
            new ResetPasswordRequest("", Data.OTP_ID, Data.OTP, NEW_PASSWORD),
            new ResetPasswordRequest(USERNAME, Data.OTP_ID, null, NEW_PASSWORD),
            new ResetPasswordRequest(USERNAME, Data.OTP_ID, "", NEW_PASSWORD),
            new ResetPasswordRequest(USERNAME, Data.OTP_ID, Data.OTP, null),
            new ResetPasswordRequest(USERNAME, Data.OTP_ID, Data.OTP, "")
        );
    }

    private String generateOtp(final String login) {
        return otpService.generate(new GenerateOtpRequest(Data.RESET_PASSWORD_OTP_TYPE, otpKey(login)));
    }

    private MvcTestResult resetPassword(final ResetPasswordOtpRequest request) {
        return post("/users/reset/password/otp", request);
    }

    private MvcTestResult resetPassword(final ResetPasswordRequest request) {
        return mvc.patch().uri("/users/reset/password").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request)).exchange();
    }
}
