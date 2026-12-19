package com.company.authservice.auth;

import com.company.authservice.shared.Data;
import com.company.authservice.shared.IntegrationTest;
import com.company.starter.otp.GenerateOtpRequest;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class RefreshIntegrationTest extends IntegrationTest {
    @Test
    void shouldRefreshTokensWhenIssuedByPasswordAuthentication() {
        assertRefresh(tokens(auth(Data.AUTH_REQUEST_VALID)).refreshToken(), Data.AUTH_REQUEST_VALID.login());
    }

    @Test
    void shouldRefreshTokensWhenIssuedByPasswordlessAuthentication() {
        final var login = Data.USER_AUTH_REQUEST.login();
        final var otp = otpService.generate(new GenerateOtpRequest(Data.OTP_TYPE, otpKey(login)));
        assertRefresh(tokens(post("/auth/passwordless", new PasswordlessRequest(login, Data.OTP_ID, otp))).refreshToken(), login);
    }

    @Test
    void shouldRejectRefreshWhenTokenIsInvalid() {
        Assertions.assertThat(refresh(new RefreshRequest("invalid"))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldRejectRefreshWhenTokenIsAccessToken() {
        Assertions.assertThat(refresh(new RefreshRequest(tokens(auth(Data.AUTH_REQUEST_VALID)).accessToken()))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldRejectRefreshWhenTokenIsTampered() {
        final var refreshToken = tokens(auth(Data.AUTH_REQUEST_VALID)).refreshToken();
        final var separator = refreshToken.lastIndexOf('.');
        final var tampered = refreshToken.substring(0, separator + 1) + (refreshToken.charAt(separator + 1) == 'A' ? 'B' : 'A') + refreshToken.substring(separator + 2);
        Assertions.assertThat(refresh(new RefreshRequest(tampered))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void shouldRejectRefreshWhenTokenIsMissing(final String refreshToken) {
        Assertions.assertThat(refresh(new RefreshRequest(refreshToken))).hasStatus(HttpStatus.BAD_REQUEST);
    }

    private void assertRefresh(final String refreshToken, final String username) {
        final var response = tokens(refresh(new RefreshRequest(refreshToken)));
        assertUsername("Bearer " + response.accessToken(), username);
        Assertions.assertThat(refresh(new RefreshRequest(response.refreshToken()))).hasStatus(HttpStatus.OK);
    }

    private MvcTestResult refresh(final RefreshRequest request) {
        return post("/auth/refresh", request);
    }
}
